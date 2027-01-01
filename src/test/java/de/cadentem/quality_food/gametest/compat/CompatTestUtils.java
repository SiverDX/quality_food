package de.cadentem.quality_food.gametest.compat;

import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static de.cadentem.quality_food.gametest.TestUtils.check;

/**
 * Helpers for the compatibility tests of other mods <br>
 * Blocks and items are looked up by their id (fails the test if the mod or entry is missing - meaning the mod has to be part of the game test runtime)
 */
public class CompatTestUtils {
    public static void requireMod(final String modid) {
        check(ModList.get().isLoaded(modid), "Mod [" + modid + "] is not loaded - add it to the runtime of the game test server (build.gradle)");
    }

    public static Block block(final String id) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        check(block != Blocks.AIR, "Block [" + id + "] does not exist");
        return block;
    }

    public static Item item(final String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        check(item != Items.AIR, "Item [" + id + "] does not exist");
        return item;
    }

    public static RecipeHolder<?> recipe(final GameTestHelper helper, final String id) {
        RecipeHolder<?> recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElse(null);
        check(recipe != null, "Recipe [" + id + "] does not exist");
        return recipe;
    }

    /** Applies the quality if the item supports it (ingredients like sugar or eggs may not) */
    public static ItemStack withQualityIfValid(final ItemStack stack, final TestQuality quality) {
        if (Utils.isValidItem(stack)) {
            QualityUtils.applyQuality(stack, quality.create(stack));
        }

        return stack;
    }

    /** Sets the highest value of the 'age' property (i.e. fully grown) */
    public static BlockState fullyGrown(final BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                int max = age.getPossibleValues().stream().max(Integer::compare).orElseThrow();
                return state.setValue(age, max);
            }
        }

        throw new IllegalStateException("Block [" + state + "] has no age property");
    }

    /** Places the block and stores the quality for its position (positions are re-used by other tests - meaning no quality is removed explicitly) */
    public static BlockPos placeWithQuality(final GameTestHelper helper, final BlockPos relative, final BlockState state, final TestQuality quality) {
        helper.setBlock(relative, state);
        BlockPos position = helper.absolutePos(relative);

        if (quality.equals(TestQuality.NONE)) {
            LevelData.remove(helper.getLevel(), position);
        } else {
            LevelData.set(helper.getLevel(), position, quality.create());
        }

        return position;
    }

    /** Uses the item (or the empty hand) on the block - the same way as a player clicking it */
    public static InteractionResult useOn(final GameTestHelper helper, final ServerPlayer player, final BlockPos relative, final ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);

        BlockPos position = helper.absolutePos(relative);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), Direction.UP, position, false);
        return player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND, hit);
    }

    /** @return Stacks of the item which the player received (inventory, carried item and dropped item entities of the test area) */
    public static List<ItemStack> received(final GameTestHelper helper, final ServerPlayer player, final Item item) {
        List<ItemStack> stacks = new ArrayList<>();
        Inventory inventory = player.getInventory();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(item)) {
                stacks.add(inventory.getItem(slot));
            }
        }

        if (player.containerMenu.getCarried().is(item)) {
            stacks.add(player.containerMenu.getCarried());
        }

        stacks.addAll(dropped(helper, item));
        return stacks;
    }

    /** @return Stacks of the item which are lying around in the test area */
    public static List<ItemStack> dropped(final GameTestHelper helper, final Item item) {
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
        List<ItemStack> stacks = new ArrayList<>();

        for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(item))) {
            stacks.add(entity.getItem());
        }

        return stacks;
    }

    /** Fails if no stack was received or one of them is below the quality */
    public static void checkAllMinQuality(final List<ItemStack> stacks, final TestQuality minimum, final String context) {
        check(!stacks.isEmpty(), context + " - nothing was received");

        for (ItemStack stack : stacks) {
            Quality actual = QualityUtils.getQuality(stack);
            check(actual.level() >= minimum.level(), context + " - expected at least quality [" + minimum + "] but was [" + TestQuality.of(actual) + "] for [" + stack + "]");
        }
    }

    /** Fails if no stack was received or one of them does not have the exact quality */
    public static void checkAllQuality(final List<ItemStack> stacks, final TestQuality expected, final String context) {
        check(!stacks.isEmpty(), context + " - nothing was received");

        for (ItemStack stack : stacks) {
            Quality actual = QualityUtils.getQuality(stack);
            check(expected.matches(actual), context + " - expected quality [" + expected + "] but was [" + TestQuality.of(actual) + "] for [" + stack + "]");
        }
    }

    /**
     * Eats from the block (empty hand) with an empty food bar
     * @return The gained food level
     */
    public static int eatFromBlock(final GameTestHelper helper, final ServerPlayer player, final BlockPos relative, final BlockState state, final TestQuality quality) {
        placeWithQuality(helper, relative, state, quality);
        player.getFoodData().setFoodLevel(0);

        useOn(helper, player, relative, ItemStack.EMPTY);

        int gained = player.getFoodData().getFoodLevel();
        check(gained > 0, "Nothing was eaten from [" + state + "]");
        return gained;
    }

    /**
     * Applies bone meal (the same way a player does) until the condition is met
     * @return Whether the condition was met
     */
    public static boolean boneMealUntil(final GameTestHelper helper, final ServerPlayer player, final BlockPos relative, final BooleanSupplier condition) {
        for (int attempt = 0; attempt < 50 && !condition.getAsBoolean(); attempt++) {
            BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), helper.getLevel(), helper.absolutePos(relative), player);
        }

        return condition.getAsBoolean();
    }

    /** @return The index of the first menu slot (not part of the player inventory) which contains the item */
    public static int findSlot(final AbstractContainerMenu menu, final Item item) {
        for (Slot slot : menu.slots) {
            if (!(slot.container instanceof Inventory) && slot.getItem().is(item)) {
                return slot.index;
            }
        }

        throw new IllegalStateException("No slot of menu [" + menu.getClass().getName() + "] contains [" + item + "]");
    }

    /** @return The index of the menu slot (not part of the player inventory) which shows the given slot of the block inventory */
    public static int findSlot(final AbstractContainerMenu menu, int inventorySlot) {
        for (Slot slot : menu.slots) {
            if (!(slot.container instanceof Inventory) && slot.getSlotIndex() == inventorySlot) {
                return slot.index;
            }
        }

        throw new IllegalStateException("Menu [" + menu.getClass().getName() + "] has no slot for the inventory slot [" + inventorySlot + "]");
    }
}
