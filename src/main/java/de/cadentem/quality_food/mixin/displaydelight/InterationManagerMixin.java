package de.cadentem.quality_food.mixin.displaydelight;

import com.jkvin114.displaydelight.events.InterationManager;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import de.cadentem.quality_food.capability.LevelData;
import de.cadentem.quality_food.compat.displaydelight.DisplayDelightCompat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the placed food items (incl. their quality) for the display block (see {@link DisplayDelightCompat}) <br>
 * Placing food as a block on the ground is handled through {@link de.cadentem.quality_food.mixin.BlockItemMixin}
 */
@Mixin(value = InterationManager.class, remap = false)
public abstract class InterationManagerMixin {
    @Inject(method = {"tryPlaceItemOnPlate", "tryPlaceItemOnSmallPlate"}, at = @At("HEAD"))
    private static void quality_food$capturePlacedItem(final Player player, final ServerLevel level, final BlockHitResult result, boolean isMainHand, final CallbackInfoReturnable<Boolean> callback, @Share("placed") final LocalRef<ItemStack> placed, @Share("previous") final LocalRef<BlockState> previous) {
        placed.set(player.getItemInHand(isMainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).copy());
        previous.set(level.getBlockState(result.getBlockPos()));
    }

    @Inject(method = {"tryPlaceItemOnPlate", "tryPlaceItemOnSmallPlate"}, at = @At("RETURN"))
    private static void quality_food$storePlacedItem(final Player player, final ServerLevel level, final BlockHitResult result, boolean isMainHand, final CallbackInfoReturnable<Boolean> callback, @Share("placed") final LocalRef<ItemStack> placed, @Share("previous") final LocalRef<BlockState> previous) {
        if (callback.getReturnValue()) {
            DisplayDelightCompat.onPlacedOnPlate(level, result.getBlockPos(), previous.get(), placed.get());
        }
    }

    /** The stored items are taken before the block changes (which would remove them) */
    @Inject(method = "tryTakeItemWithBareHand", at = @At("HEAD"))
    private static void quality_food$takeStoredItems(final Player player, final ServerLevel level, final BlockHitResult result, final CallbackInfoReturnable<Boolean> callback, @Share("stored") final LocalRef<List<ItemStack>> stored, @Share("extra") final LocalRef<List<ItemStack>> extra) {
        stored.set(LevelData.takeStoredItems(level, result.getBlockPos()));
        extra.set(new ArrayList<>());
    }

    @ModifyExpressionValue(method = "tryTakeItemWithBareHand", at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/ItemLike;I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack quality_food$applyStoredItems(final ItemStack taken, @Share("stored") final LocalRef<List<ItemStack>> stored, @Share("extra") final LocalRef<List<ItemStack>> extra) {
        return DisplayDelightCompat.takeItems(taken, stored.get(), extra.get());
    }

    @Inject(method = "tryTakeItemWithBareHand", at = @At("RETURN"))
    private static void quality_food$finishTake(final Player player, final ServerLevel level, final BlockHitResult result, final CallbackInfoReturnable<Boolean> callback, @Share("stored") final LocalRef<List<ItemStack>> stored, @Share("extra") final LocalRef<List<ItemStack>> extra) {
        DisplayDelightCompat.finishTake(level, result.getBlockPos(), player, stored.get(), extra.get());
    }
}
