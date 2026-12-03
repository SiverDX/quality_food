package de.cadentem.quality_food.gametest.compat.fruitfulfun;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import snownee.fruits.block.FruitLeavesBlock;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.block;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.placeWithQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;

/** Fruitful Fun - fruits dropped by quality leaves get their quality (see the mixins in 'mixin/fruitfulfun') */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class FruitfulFunGameTests {
    private static final String MODID = "fruitfulfun";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    @GameTest(template = EMPTY)
    public static void droppedFruitGetsLeavesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        BlockPos position = placeWithQuality(helper, BLOCK, block("fruitfulfun:apple_leaves").defaultBlockState(), Quality.DIAMOND);

        ItemEntity fruit = FruitLeavesBlock.createItemEntity(helper.getLevel(), position, new ItemStack(Items.APPLE));
        checkQuality(fruit.getItem(), Quality.DIAMOND, "Dropped apple");

        fruit.discard();
        helper.succeed();
    }
}
