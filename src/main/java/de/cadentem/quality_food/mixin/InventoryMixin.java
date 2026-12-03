package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apply quality to items received through an interaction (e.g. a feast serving) */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"))
    private void quality_food$applyQuality(int slot, final ItemStack stack, final CallbackInfoReturnable<Boolean> callback) {
        InteractionContext.applyQuality(stack);
    }
}
