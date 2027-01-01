package de.cadentem.quality_food.gametest.compat.harvestwithease;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.compat.Compat;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.fullyGrown;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;

/** Harvest with Ease - right-click harvesting rolls the quality through its harvest event (see 'compat/harvestwithease') */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class HarvestWithEaseGameTests {
    private static final String MODID = "harvest_with_ease";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** The compatibility (harvest event listener) is only registered if the mod is detected */
    @GameTest(template = EMPTY)
    public static void compatibilityIsDetected(final GameTestHelper helper) {
        requireMod(MODID);
        check(Compat.Mod.HARVEST_WITH_EASE.isLoaded(), "Harvest with Ease is loaded but not detected by the compatibility");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void rightClickHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            BlockPos position = placeWithQuality(helper, BLOCK, fullyGrown(Blocks.WHEAT.defaultBlockState()), TestQuality.GOLD);

            useOn(helper, player, BLOCK, ItemStack.EMPTY);

            check(helper.getBlockState(BLOCK).getValue(CropBlock.AGE) == 0, "The wheat was not harvested and replanted - it is [" + helper.getBlockState(BLOCK) + "]");
            checkAllMinQuality(received(helper, player, Items.WHEAT), TestQuality.IRON, "Harvested wheat");
            checkQuality(LevelData.get(helper.getLevel(), position), TestQuality.GOLD, "The replanted wheat lost its quality");
        });
    }
}
