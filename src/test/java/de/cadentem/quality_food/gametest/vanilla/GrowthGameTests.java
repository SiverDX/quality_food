package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.core.context.GrowthContext;
import de.cadentem.quality_food.gametest.TestQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;

/** Plants which grow into additional blocks pass on their quality (see {@link GrowthContext}) */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class GrowthGameTests {
    private static final BlockPos SOURCE = new BlockPos(3, 1, 3);

    /** Directly adjacent blocks (e.g. melon next to the stem, sugar cane above) keep the quality */
    @GameTest(template = EMPTY)
    public static void adjacentBlockInheritsQuality(final GameTestHelper helper) {
        BlockPos grown = grow(helper, TestQuality.GOLD, SOURCE.east(), Blocks.MELON.defaultBlockState());
        checkQuality(helper, grown, TestQuality.GOLD);
        helper.succeed();
    }

    /** Spreading (non-adjacent) blocks either keep the quality or are one tier lower */
    @GameTest(template = EMPTY)
    public static void spreadBlockMayLoseQuality(final GameTestHelper helper) {
        BlockPos grown = grow(helper, TestQuality.GOLD, SOURCE.east(2).north(), Blocks.PUMPKIN.defaultBlockState());
        Quality quality = LevelData.get(helper.getLevel(), grown);
        check(TestQuality.GOLD.matches(quality) || TestQuality.IRON.matches(quality), "Expected gold or iron but was [" + TestQuality.of(quality) + "]");
        helper.succeed();
    }

    /** Player placed plants (without quality) pass nothing on - the grown block counts as naturally grown */
    @GameTest(template = EMPTY)
    public static void playerPlacedPassesNothing(final GameTestHelper helper) {
        BlockPos grown = grow(helper, TestQuality.PLAYER_PLACED, SOURCE.above(), Blocks.SUGAR_CANE.defaultBlockState());
        checkQuality(helper, grown, TestQuality.NONE);
        helper.succeed();
    }

    /** Natural plants have nothing to pass on */
    @GameTest(template = EMPTY)
    public static void naturalPlantPassesNothing(final GameTestHelper helper) {
        BlockPos grown = grow(helper, TestQuality.NONE, SOURCE.east(), Blocks.MELON.defaultBlockState());
        checkQuality(helper, grown, TestQuality.NONE);
        helper.succeed();
    }

    /** Blocks which cannot have quality are ignored */
    @GameTest(template = EMPTY)
    public static void invalidBlockIsIgnored(final GameTestHelper helper) {
        BlockPos grown = grow(helper, TestQuality.GOLD, SOURCE.east(), Blocks.STONE.defaultBlockState());
        checkQuality(helper, grown, TestQuality.NONE);
        helper.succeed();
    }

    /** Existing quality of the target is not overridden */
    @GameTest(template = EMPTY)
    public static void existingQualityIsKept(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos target = helper.absolutePos(SOURCE.east());
        helper.setBlock(SOURCE.east(), Blocks.PUMPKIN);
        LevelData.set(level, target, TestQuality.DIAMOND.create());

        // Replacing the block with another valid block keeps the stored quality
        BlockPos grown = grow(helper, TestQuality.IRON, SOURCE.east(), Blocks.MELON.defaultBlockState());
        checkQuality(helper, grown, TestQuality.DIAMOND);
        helper.succeed();
    }

    /** End-to-end: the random tick of sugar cane places a new block above (tracked through the block state mixin) */
    @GameTest(template = EMPTY)
    public static void sugarCaneGrowthInheritsQuality(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(SOURCE.below(), Blocks.SAND);
        helper.setBlock(SOURCE.below().east(), Blocks.WATER);

        BlockState cane = Blocks.SUGAR_CANE.defaultBlockState().setValue(SugarCaneBlock.AGE, 15);
        helper.setBlock(SOURCE, cane);
        LevelData.set(level, helper.absolutePos(SOURCE), TestQuality.DIAMOND.create());

        level.getBlockState(helper.absolutePos(SOURCE)).randomTick(level, helper.absolutePos(SOURCE), level.getRandom());

        check(helper.getBlockState(SOURCE.above()).is(Blocks.SUGAR_CANE), "Sugar cane did not grow");
        checkQuality(helper, helper.absolutePos(SOURCE.above()), TestQuality.DIAMOND);
        helper.succeed();
    }

    /**
     * End-to-end: blocks placed while bone meal is applied inherit the quality (tracked through the bone meal mixin) <br>
     * The bone meal event is fired within 'applyBonemeal' and stands in for a plant which places a block when fertilized
     */
    @GameTest(template = EMPTY)
    public static void boneMealGrowthInheritsQuality(final GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos source = helper.absolutePos(SOURCE);
        BlockPos target = helper.absolutePos(SOURCE.east());

        helper.setBlock(SOURCE, Blocks.MELON_STEM);
        LevelData.set(level, source, TestQuality.GOLD.create());

        Consumer<BonemealEvent> listener = event -> {
            if (event.getPos().equals(source)) {
                level.setBlock(target, Blocks.MELON.defaultBlockState(), Block.UPDATE_ALL);
                event.setSuccessful(true);
                event.setCanceled(true);
            }
        };

        NeoForge.EVENT_BUS.addListener(listener);

        try {
            BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, source, null);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }

        checkQuality(helper, target, TestQuality.GOLD);
        helper.succeed();
    }

    /** Places the block as if the source block grew it */
    private static BlockPos grow(final GameTestHelper helper, final TestQuality sourceQuality, final BlockPos relativeTarget, final BlockState grownState) {
        ServerLevel level = helper.getLevel();
        BlockPos source = helper.absolutePos(SOURCE);
        BlockPos target = helper.absolutePos(relativeTarget);

        helper.setBlock(SOURCE, Blocks.MELON_STEM);

        if (!sourceQuality.equals(TestQuality.NONE)) {
            LevelData.set(level, source, sourceQuality.create());
        }

        GrowthContext.run(level, source, () -> level.setBlock(target, grownState, Block.UPDATE_ALL));
        return target;
    }

    private static void checkQuality(final GameTestHelper helper, final BlockPos position, final TestQuality expected) {
        Quality actual = LevelData.get(helper.getLevel(), position);
        check(expected.matches(actual), "Expected quality [" + expected + "] at [" + position + "] but was [" + TestQuality.of(actual) + "]");
    }
}
