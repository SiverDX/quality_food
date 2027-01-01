package de.cadentem.quality_food.gametest.vanilla;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.attachments.AnimalData;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.context.InteractionContext;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;

/** Player interactions with blocks and animals (see {@link InteractionContext}) */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class InteractionGameTests {
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Items received from a quality block (e.g. feast servings) get its quality */
    @GameTest(template = EMPTY)
    public static void receivedItemsGetBlockQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            BlockPos position = placeQualityBlock(helper, TestQuality.GOLD);
            ServerLevel level = helper.getLevel();

            ItemStack added = new ItemStack(Items.BREAD);
            ItemStack dropped = new ItemStack(Items.BREAD);

            InteractionContext.withBlock(player, level, position, () -> {
                player.getInventory().add(added);
                return new ItemEntity(level, position.getX(), position.getY(), position.getZ(), dropped);
            });

            // The added stack is moved into the inventory (meaning the passed stack is empty afterward)
            check(added.isEmpty(), "The bread was not added to the inventory");
            checkQuality(findInInventory(player, Items.BREAD), TestQuality.GOLD, "Item added to the inventory");
            checkQuality(dropped, TestQuality.GOLD, "Dropped item");
        });
    }

    /** Blocks without quality (and items outside an interaction) are not affected */
    @GameTest(template = EMPTY)
    public static void noQualityWithoutBlockQuality(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK, Blocks.CAKE);
            BlockPos position = helper.absolutePos(BLOCK);

            InteractionContext.withBlock(player, helper.getLevel(), position, () -> player.getInventory().add(new ItemStack(Items.BREAD)));
            checkQuality(findInInventory(player, Items.BREAD), TestQuality.NONE, "Item from a block without quality");
            player.getInventory().clearContent();

            placeQualityBlock(helper, TestQuality.GOLD);
            player.getInventory().add(new ItemStack(Items.BREAD));
            checkQuality(findInInventory(player, Items.BREAD), TestQuality.NONE, "Item added outside of an interaction");
        });
    }

    /** Harvested drops (bush reset to a lower age) get the quality and the bush keeps it */
    @GameTest(template = EMPTY)
    public static void harvestedDropsUseHarvestLogic(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            helper.setBlock(BLOCK, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
            BlockPos position = helper.absolutePos(BLOCK);
            ServerLevel level = helper.getLevel();
            LevelData.set(level, position, TestQuality.DIAMOND.create());

            ItemStack berries = new ItemStack(Items.SWEET_BERRIES);

            InteractionContext.withBlock(player, level, position, () -> {
                // Same order as the bush: drop first, then reset the age
                Block.popResource(level, position, berries);
                return level.setBlock(position, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_ALL);
            });

            checkQuality(berries, TestQuality.DIAMOND, "Harvested berries");
            checkQuality(LevelData.get(level, position), TestQuality.DIAMOND, "The bush lost its quality after being harvested");
        });
    }

    /** Eating from a quality block (e.g. cakes) grants the nutrition bonus */
    @GameTest(template = EMPTY)
    public static void eatingFromBlockGetsBonus(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            BlockPos position = placeQualityBlock(helper, TestQuality.GOLD);
            player.getFoodData().setFoodLevel(0);

            InteractionContext.withBlock(player, helper.getLevel(), position, () -> {
                player.getFoodData().eat(2, 0.1f);
                return null;
            });

            int expected = (int) (2 * TestQuality.GOLD.type().nutritionMultiplier());
            check(player.getFoodData().getFoodLevel() == expected, "Expected food level [" + expected + "] but was [" + player.getFoodData().getFoodLevel() + "]");

            player.getFoodData().setFoodLevel(0);
            player.getFoodData().eat(2, 0.1f);
            check(player.getFoodData().getFoodLevel() == 2, "Eating outside of an interaction should not be modified");
        });
    }

    /** Effects from eating a quality block are improved */
    @GameTest(template = EMPTY)
    public static void eatingFromBlockImprovesEffects(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            BlockPos position = placeQualityBlock(helper, TestQuality.GOLD);

            InteractionContext.withBlock(player, helper.getLevel(), position, () -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0)));

            MobEffectInstance expected = FoodUtils.modifyEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0), TestQuality.GOLD.type()).orElseThrow();
            MobEffectInstance effect = player.getEffect(MobEffects.REGENERATION);

            check(effect != null, "Effect was not applied");
            check(expected.getAmplifier() > 0 || expected.getDuration() > 100, "The quality does not improve the effect - the test is not meaningful");
            check(effect.getAmplifier() == expected.getAmplifier(), "Expected amplifier [" + expected.getAmplifier() + "] but was [" + effect.getAmplifier() + "]");
            check(effect.getDuration() == expected.getDuration(), "Expected duration [" + expected.getDuration() + "] but was [" + effect.getDuration() + "]");
        });
    }

    /** Feeding an animal quality food improves its potential */
    @GameTest(template = EMPTY)
    public static void feedingImprovesPotential(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Cow cow = helper.spawn(EntityType.COW, BLOCK.above());
            player.setItemInHand(InteractionHand.MAIN_HAND, withQuality(Items.WHEAT, 1, TestQuality.GOLD));

            cow.mobInteract(player, InteractionHand.MAIN_HAND);

            double expected = TestQuality.GOLD.type().potentialBonus();
            check(cow.isInLove(), "The cow was not fed");
            check(AnimalData.getPotential(cow) == expected, "Expected potential [" + expected + "] but was [" + AnimalData.getPotential(cow) + "]");
        });
    }

    /** Products received from an animal (e.g. filled buckets) roll quality with the potential of the animal */
    @GameTest(template = EMPTY)
    public static void animalProductsUsePotential(final GameTestHelper helper) {
        runWithPlayer(helper, player -> {
            Cow cow = helper.spawn(EntityType.COW, BLOCK.above());
            AnimalData data = AnimalData.get(cow);
            check(data != null, "The cow has no animal data");
            data.potential = 1;

            int withQuality = 0;

            for (int attempt = 0; attempt < 50; attempt++) {
                // Bread is used since milk buckets are not food by default
                ItemStack product = InteractionContext.withEntity(player, cow, () -> ItemUtils.createFilledResult(new ItemStack(Items.BUCKET), player, new ItemStack(Items.BREAD)));

                if (QualityUtils.hasQuality(product)) {
                    withQuality++;
                }
            }

            // With full potential the chance for at least iron is ~85% per attempt
            check(withQuality > 25, "Only [" + withQuality + "] of 50 products had quality");
        });
    }

    private static ItemStack findInInventory(final ServerPlayer player, final Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return player.getInventory().getItem(slot);
            }
        }

        throw new IllegalStateException("[" + item + "] is not in the inventory");
    }

    private static BlockPos placeQualityBlock(final GameTestHelper helper, final TestQuality quality) {
        helper.setBlock(BLOCK, Blocks.CAKE);
        BlockPos position = helper.absolutePos(BLOCK);
        LevelData.set(helper.getLevel(), position, quality.create());
        return position;
    }
}
