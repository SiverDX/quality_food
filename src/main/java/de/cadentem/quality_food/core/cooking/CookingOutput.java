package de.cadentem.quality_food.core.cooking;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.capability.BlockData;
import de.cadentem.quality_food.capability.BlockDataProvider;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Applies the stored cooking quality (see {@link de.cadentem.quality_food.capability.BlockData}) when a player takes items out of an output slot <br>
 * The block entity is determined through the slot container or the fields of the menu
 */
public class CookingOutput {
    private static final ThreadLocal<Click> CURRENT_CLICK = new ThreadLocal<>();

    private record Click(AbstractContainerMenu menu, ClickType type) { }

    private static final ClassValue<List<Field>> BLOCK_ENTITY_FIELDS = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(@NotNull final Class<?> type) {
            return findBlockEntityFields(type);
        }
    };

    /**
     * Wraps a slot click <br>
     * Actions which move the whole stack (shift-click, hotbar swap) get the quality applied before the item is moved <br>
     * Other actions are handled when the item is removed from the slot (see {@link CookingOutput#onRemove(Slot, ItemStack, Player)})
     */
    public static void handleClick(final AbstractContainerMenu menu, int slotIndex, int button, final ClickType type, final Player player, final Runnable click) {
        if (player.level().isClientSide()) {
            click.run();
            return;
        }

        Click previous = CURRENT_CLICK.get();
        CURRENT_CLICK.set(new Click(menu, type));

        try {
            WholeStackMove move = null;

            if (movesWholeStack(slotIndex, button, type, menu, player)) {
                move = WholeStackMove.apply(menu, menu.getSlot(slotIndex), player);
            }

            click.run();

            if (move != null) {
                move.restoreRemainder();
            }
        } finally {
            if (previous == null) {
                CURRENT_CLICK.remove();
            } else {
                CURRENT_CLICK.set(previous);
            }
        }
    }

    /** Called when an item is removed from a slot through a player interaction */
    public static void onRemove(final Slot slot, final ItemStack removed, final Player player) {
        Click click = CURRENT_CLICK.get();

        if (click == null || click.type() == ClickType.PICKUP_ALL) {
            // Collecting all items merges them into the carried stack (which would discard the applied quality)
            return;
        }

        applyQuality(click.menu(), slot, removed, player);
    }

    private static boolean movesWholeStack(int slotIndex, int button, final ClickType type, final AbstractContainerMenu menu, final Player player) {
        if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
            return false;
        }

        if (type == ClickType.QUICK_MOVE) {
            return true;
        }

        if (type == ClickType.SWAP) {
            // Output slots cannot receive the item of an occupied hotbar slot - meaning nothing would be moved
            return player.getInventory().getItem(button).isEmpty();
        }

        return false;
    }

    private static void applyQuality(final AbstractContainerMenu menu, final Slot slot, final ItemStack stack, final Player player) {
        BlockEntity blockEntity = getOutputBlockEntity(menu, slot, stack);

        if (blockEntity != null) {
            Utils.useQuality(blockEntity, stack, player);
        }
    }

    /** @return The block entity which may have stored cooking quality for the item of the (output) slot */
    private static @Nullable BlockEntity getOutputBlockEntity(final AbstractContainerMenu menu, final Slot slot, final ItemStack stack) {
        if (stack.isEmpty() || slot.container instanceof Inventory || slot.mayPlace(stack)) {
            // Only output slots are relevant
            return null;
        }

        return getBlockEntity(menu, slot);
    }

    /**
     * The quality is applied to the whole stack before it is moved <br>
     * Items which could not be moved (e.g. the inventory is nearly full) stay in the slot - they must not keep the applied quality
     * (otherwise items added to that slot later, e.g. by the cooking pot, would get the same quality)
     */
    private record WholeStackMove(Slot slot, BlockEntity blockEntity, CompoundTag queue, @Nullable CompoundTag originalTag, @Nullable CompoundTag appliedTag, int count) {
        static @Nullable WholeStackMove apply(final AbstractContainerMenu menu, final Slot slot, final Player player) {
            ItemStack stack = slot.getItem();
            BlockEntity blockEntity = getOutputBlockEntity(menu, slot, stack);

            if (blockEntity == null) {
                return null;
            }

            BlockData data = BlockDataProvider.getCapability(blockEntity).resolve().orElse(null);

            if (data == null) {
                return null;
            }

            CompoundTag queue = data.serializeNBT();
            CompoundTag originalTag = stack.getTag() != null ? stack.getTag().copy() : null;
            int count = stack.getCount();

            if (!Utils.useQuality(blockEntity, stack, player)) {
                return null;
            }

            CompoundTag appliedTag = stack.getTag() != null ? stack.getTag().copy() : null;
            return new WholeStackMove(slot, blockEntity, queue, originalTag, appliedTag, count);
        }

        /** Restores the stored entries for the items which were not moved and removes the applied quality from them */
        void restoreRemainder() {
            ItemStack remainder = slot.getItem();

            if (remainder.isEmpty() || !Objects.equals(remainder.getTag(), appliedTag)) {
                return;
            }

            int moved = Math.max(0, count - remainder.getCount());

            BlockDataProvider.getCapability(blockEntity).ifPresent(data -> {
                data.deserializeNBT(queue);
                data.removeEntries(remainder, moved);
            });

            remainder.setTag(originalTag != null ? originalTag.copy() : null);
            slot.setChanged();
            blockEntity.setChanged();
        }
    }

    private static @Nullable BlockEntity getBlockEntity(final AbstractContainerMenu menu, final Slot slot) {
        if (slot.container instanceof BlockEntity blockEntity) {
            return blockEntity;
        }

        for (Field field : BLOCK_ENTITY_FIELDS.get(menu.getClass())) {
            BlockEntity blockEntity = getBlockEntity(menu, field);

            if (blockEntity != null && BlockDataProvider.isValid(blockEntity)) {
                return blockEntity;
            }
        }

        return null;
    }

    private static @Nullable BlockEntity getBlockEntity(final AbstractContainerMenu menu, final Field field) {
        try {
            Object value = field.get(menu);

            if (value instanceof BlockEntity blockEntity) {
                return blockEntity;
            }

            if (value instanceof ContainerLevelAccess access) {
                return access.evaluate((level, position) -> Optional.ofNullable(level.getBlockEntity(position))).flatMap(entity -> entity).orElse(null);
            }
        } catch (IllegalAccessException exception) {
            QualityFood.LOG.debug("Could not access field [{}] of menu [{}]", field.getName(), menu.getClass().getName(), exception);
        }

        return null;
    }

    /** Fields of the menu which (may) reference the block entity the menu belongs to */
    private static List<Field> findBlockEntityFields(final Class<?> type) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = type;

        while (current != null && current != AbstractContainerMenu.class && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                if (!BlockEntity.class.isAssignableFrom(field.getType()) && !ContainerLevelAccess.class.isAssignableFrom(field.getType())) {
                    continue;
                }

                try {
                    field.setAccessible(true);
                    fields.add(field);
                } catch (RuntimeException exception) {
                    QualityFood.LOG.debug("Could not make field [{}] of menu [{}] accessible", field.getName(), type.getName(), exception);
                }
            }

            current = current.getSuperclass();
        }

        return List.copyOf(fields);
    }
}
