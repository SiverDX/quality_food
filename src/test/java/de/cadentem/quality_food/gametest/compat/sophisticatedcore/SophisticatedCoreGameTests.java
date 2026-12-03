package de.cadentem.quality_food.gametest.compat.sophisticatedcore;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;

import java.util.List;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;

/** Sophisticated Core - compacting / uncompacting upgrades keep the quality (see the mixins in 'mixin/sophisticatedcore') */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class SophisticatedCoreGameTests {
    private static final String MODID = "sophisticatedcore";

    /** Compacting keeps the quality - the results are cached, meaning different qualities of the same item must not affect each other */
    @GameTest(template = EMPTY)
    public static void compactingKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        for (Quality quality : List.of(Quality.GOLD, Quality.IRON, Quality.NONE, Quality.DIAMOND)) {
            ItemStack wheat = quality == Quality.NONE ? new ItemStack(Items.WHEAT, 9) : withQuality(Items.WHEAT, 9, quality);
            ItemStack result = RecipeHelper.getCompactingResult(wheat, 3, 3).getResult();

            check(result.is(Items.HAY_BLOCK), "Expected a hay block but was [" + result + "]");
            checkQuality(result, quality, "Compacted hay block");
        }

        helper.succeed();
    }

    /** Uncompacting keeps the quality */
    @GameTest(template = EMPTY)
    public static void uncompactingKeepsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        for (Quality quality : List.of(Quality.DIAMOND, Quality.NONE, Quality.IRON)) {
            ItemStack hay = quality == Quality.NONE ? new ItemStack(Items.HAY_BLOCK) : withQuality(Items.HAY_BLOCK, 1, quality);
            ItemStack result = RecipeHelper.getUncompactingResult(hay).getResult();

            check(result.is(Items.WHEAT), "Expected wheat but was [" + result + "]");
            checkQuality(result, quality, "Uncompacted wheat");
        }

        helper.succeed();
    }
}
