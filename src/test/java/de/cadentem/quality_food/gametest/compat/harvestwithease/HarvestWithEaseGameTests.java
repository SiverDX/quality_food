package de.cadentem.quality_food.gametest.compat.harvestwithease;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.core.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.violetmoon.quark.content.tweaks.module.SimpleHarvestModule;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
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

    @GameTest(template = EMPTY)
    public static void rightClickHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        // Quark would otherwise handle the right-click harvest
        boolean quarkEnabled = SimpleHarvestModule.staticEnabled;
        SimpleHarvestModule.staticEnabled = false;

        try {
            runWithPlayer(helper, player -> {
                helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
                BlockPos position = placeWithQuality(helper, BLOCK, fullyGrown(Blocks.WHEAT.defaultBlockState()), Quality.GOLD);

                useOn(helper, player, BLOCK, ItemStack.EMPTY);

                check(helper.getBlockState(BLOCK).getValue(CropBlock.AGE) == 0, "The wheat was not harvested and replanted - it is [" + helper.getBlockState(BLOCK) + "]");
                checkAllMinQuality(received(helper, player, Items.WHEAT), Quality.IRON, "Harvested wheat");
                check(LevelData.get(helper.getLevel(), position) == Quality.GOLD, "The replanted wheat lost its quality");
            });
        } finally {
            SimpleHarvestModule.staticEnabled = quarkEnabled;
        }
    }
}
