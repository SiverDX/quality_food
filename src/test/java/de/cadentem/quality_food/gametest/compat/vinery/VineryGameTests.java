package de.cadentem.quality_food.gametest.compat.vinery;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.item;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;

/** Vinery - grape bushes are covered by the generic hooks (no mod specific mixins) */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class VineryGameTests {
    private static final String MODID = "vinery";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Harvesting grapes (right-click) drops them with quality (rolled - the quality of the bush increases the chances, gold guarantees at least iron) */
    @GameTest(template = EMPTY)
    public static void grapeHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            placeWithQuality(helper, BLOCK, fullyGrown(block("vinery:red_grape_bush").defaultBlockState()), TestQuality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            checkAllMinQuality(received(helper, player, item("vinery:red_grape")), TestQuality.IRON, "Harvested [vinery:red_grape]");
        });
    }
}
