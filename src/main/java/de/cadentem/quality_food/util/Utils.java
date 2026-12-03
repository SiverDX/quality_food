package de.cadentem.quality_food.util;

import de.cadentem.quality_food.capability.BlockDataProvider;
import de.cadentem.quality_food.compat.Compat;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.core.cooking.CookingParticles;
import de.cadentem.quality_food.data.QFBlockTags;
import de.cadentem.quality_food.data.QFItemTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.ribs.vintagedelight.block.custom.CheeseMoldBlock;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import vectorwing.farmersdelight.common.block.PieBlock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;

public class Utils {
    public static boolean isValidItem(final ItemStack stack) {
        return isValidItem(stack, true);
    }

    public static boolean isValidItem(final ItemStack stack, boolean checkBlock) {
        if (stack.isEmpty()) {
            return false;
        }

        if (stack.is(QFItemTags.BLACKLIST)) {
            return false;
        }

        FoodProperties properties = stack.getFoodProperties(null);

        if (properties != null && (properties.getNutrition() > 0 || properties.getSaturationModifier() > 0)) {
            return true;
        }

        if (checkBlock && stack.getItem() instanceof BlockItem blockItem && isValidBlock(blockItem.getBlock())) {
            return true;
        }

        return stack.is(QFItemTags.MATERIAL_WHITELIST);
    }

    public static boolean isValidBlock(final BlockState state) {
        return isValidBlock(state, true);
    }

    /** Blocks that should not store quality themselves */
    @SuppressWarnings("RedundantIfStatement") // ignore for clarity
    public static boolean isBlockException(final BlockState state) {
        if (Compat.Mod.VINTAGEDELIGHT.isLoaded() && state.getBlock() instanceof CheeseMoldBlock) {
            return true;
        }

        return false;
    }

    public static boolean isValidBlock(final BlockState state, boolean checkItem) {
        if (state.is(QFBlockTags.QUALITY_BLOCKS)) {
            return true;
        } else if (checkItem) {
            return isValidItem(state.getBlock().asItem().getDefaultInstance(), false);
        }

        return false;
    }

    public static boolean isValidBlock(final Block block) {
        return isValidBlock(block, true);
    }

    @SuppressWarnings("deprecation") // ignore for clarity
    public static boolean isValidBlock(final Block block, boolean checkItem) {
        if (block.builtInRegistryHolder().is(QFBlockTags.QUALITY_BLOCKS)) {
            return true;
        }

        if (Compat.Mod.FARMERSDELIGHT.isLoaded() && block instanceof PieBlock) {
            return true;
        }

        if (checkItem) {
            return isValidItem(block.asItem().getDefaultInstance(), false);
        }

        return false;
    }

    public static void sendParticles(final ServerLevel serverLevel, final BlockEntity blockEntity, final BlockPos position) {
        int tickOffset = serverLevel.getRandom().nextInt(-3, 3);

        if (serverLevel.getGameTime() % (10 + tickOffset) == 0) {

        }
    }

    /**
     * Collects quality-applicable items from the given inventory
     * @param maxSlotCheck To determine up to which slot the items should be considered
     */
    public static Collection<ItemStack> collectIngredients(final Container container, final Supplier<Integer> maxSlotCheck) {
        return collectIngredients(container::getItem, maxSlotCheck);
    }

    /**
     * Collects quality-applicable items from the given inventory
     * @param maxSlotCheck To determine up to which slot the items should be considered
     */
    public static Collection<ItemStack> collectIngredients(final ItemStackHandler handler, final Supplier<Integer> maxSlotCheck) {
        return collectIngredients(handler::getStackInSlot, maxSlotCheck);
    }

    private static Collection<ItemStack> collectIngredients(final Function<Integer, ItemStack> itemSupplier, final Supplier<Integer> maxSlotCheck) {
        List<ItemStack> ingredients = new ArrayList<>();

        for (int slot = 0; slot < maxSlotCheck.get(); slot++) {
            ItemStack ingredient = itemSupplier.apply(slot);

            if (!Utils.isValidItem(ingredient)) {
                continue;
            }

            ingredients.add(ingredient);
        }

        return ingredients;
    }

    /**
     * Collects the cooking bonus from the ingredients and the lowest quality type present </br>
     * This is then added to the cooking queue which will be used to apply the cooking bonus / quality to the result item
     */
    public static void incrementQuality(final BlockEntity blockEntity, @Unmodifiable final Collection<ItemStack> ingredients, @Unmodifiable final ItemStack result) {
        if (blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide() || ingredients.isEmpty() || !Utils.isValidItem(result)) {
            return;
        }

        BlockDataProvider.getCapability(blockEntity).ifPresent(data -> {
            Set<Quality> qualities = new TreeSet<>(Comparator.comparingInt(Quality::level));
            double qualityBonus = 0;

            for (ItemStack ingredient : ingredients) {
                Quality quality = QualityUtils.getQuality(ingredient);

                if (quality != Quality.NONE) {
                    qualityBonus += QualityUtils.getCookingBonus(quality) / ingredients.size();
                }

                qualities.add(quality);
            }

            for (int i = 0; i < result.getCount(); i++) {
                data.addQualityEntry(qualities.stream().findFirst().orElse(Quality.NONE), qualityBonus, result.getItem());
            }

            blockEntity.setChanged();
            CookingParticles.track(blockEntity);
        });
    }

    /**
     * Applies the stored cooking quality to the (taken out) result
     * @return 'true' if stored cooking entries were used
     */
    public static boolean useQuality(final BlockEntity block, final ItemStack stack, @Nullable final Player player) {
        boolean used = BlockDataProvider.getCapability(block).map(data -> data.useQuality(stack, player)).orElse(false);

        if (used) {
            block.setChanged();
        }

        return used;
    }
}
