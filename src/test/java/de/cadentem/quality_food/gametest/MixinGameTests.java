package de.cadentem.quality_food.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.compat.MixinConditions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;

@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class MixinGameTests {
    private static final String CONFIG = QualityFood.MODID + ".mixins.json";
    private static final String MIXIN_ANNOTATION = "Lorg/spongepowered/asm/mixin/Mixin;";

    /**
     * Loads the target class of every (common) mixin whose mod is present <br>
     * A mixin which fails to apply (e.g. a changed method signature after a mod update) causes the class to fail loading
     */
    @GameTest(template = EMPTY)
    public static void allMixinsApply(final GameTestHelper helper) {
        JsonObject config = readConfig();
        String mixinPackage = config.get("package").getAsString();
        ClassLoader classLoader = QualityFood.class.getClassLoader();

        List<String> failures = new ArrayList<>();
        int checkedTargets = 0;

        for (JsonElement element : config.getAsJsonArray("mixins")) {
            String mixin = element.getAsString();

            if (!MixinConditions.shouldApply(mixin)) {
                continue;
            }

            for (String target : getTargets(classLoader, mixinPackage + "." + mixin)) {
                try {
                    Class.forName(target, false, classLoader);
                    checkedTargets++;
                } catch (Throwable throwable) {
                    failures.add("[" + mixin + "] -> [" + target + "]: " + throwable);
                }
            }
        }

        check(failures.isEmpty(), "Mixins failed to apply:\n" + String.join("\n", failures));
        check(checkedTargets > 0, "No mixin targets were checked");

        QualityFood.LOG.info("Verified [{}] mixin targets", checkedTargets);
        helper.succeed();
    }

    private static JsonObject readConfig() {
        try (InputStream stream = QualityFood.class.getClassLoader().getResourceAsStream(CONFIG)) {
            check(stream != null, "Mixin config [" + CONFIG + "] not found");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read the mixin config", exception);
        }
    }

    /** Reads the targets from the bytecode (mixin classes cannot be loaded) */
    private static List<String> getTargets(final ClassLoader classLoader, final String mixinClass) {
        List<String> targets = new ArrayList<>();

        try (InputStream stream = classLoader.getResourceAsStream(mixinClass.replace('.', '/') + ".class")) {
            check(stream != null, "Mixin class [" + mixinClass + "] not found");

            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_CODE);

            if (node.invisibleAnnotations == null) {
                return targets;
            }

            for (AnnotationNode annotation : node.invisibleAnnotations) {
                if (!MIXIN_ANNOTATION.equals(annotation.desc) || annotation.values == null) {
                    continue;
                }

                // Values are stored as [name, value, name, value, ...]
                for (int i = 0; i < annotation.values.size(); i += 2) {
                    String name = (String) annotation.values.get(i);
                    Object value = annotation.values.get(i + 1);

                    if (!(value instanceof List<?> list)) {
                        continue;
                    }

                    for (Object entry : list) {
                        if (name.equals("value") && entry instanceof Type type) {
                            targets.add(type.getClassName());
                        } else if (name.equals("targets") && entry instanceof String target) {
                            targets.add(target.replace('/', '.'));
                        }
                    }
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read mixin class [" + mixinClass + "]", exception);
        }

        return targets;
    }
}
