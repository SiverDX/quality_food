package de.cadentem.quality_food.gametest.compat.quark;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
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

/** Quark - simple harvest (right-click to harvest and replant) rolls the quality with the harvest context (see the mixin in 'mixin/quark') */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class QuarkGameTests {
    private static final String MODID = "quark";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    @GameTest(template = EMPTY)
    public static void simpleHarvestGetsQuality(final GameTestHelper helper) {
        requireMod(MODID);
        check(SimpleHarvestModule.staticEnabled, "The simple harvest module of Quark is disabled");

        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK.below(), Blocks.FARMLAND);
            BlockPos position = placeWithQuality(helper, BLOCK, fullyGrown(Blocks.WHEAT.defaultBlockState()), Quality.GOLD);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            check(SimpleHarvestModule.tryHarvestOrClickCrop(helper.getLevel(), position, player, InteractionHand.MAIN_HAND, false), "The wheat was not harvested");

            checkAllMinQuality(received(helper, player, Items.WHEAT), Quality.IRON, "Harvested wheat");
        });
    }
}
