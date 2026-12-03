package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Apply quality to items received through an interaction (Forge helper which does not use the player inventory 'add' method) */
@Mixin(value = ItemHandlerHelper.class, remap = false)
public abstract class ItemHandlerHelperMixin {
    @Inject(method = "giveItemToPlayer(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V", at = @At("HEAD"))
    private static void quality_food$applyQuality(final Player player, final ItemStack stack, int preferredSlot, final CallbackInfo callback) {
        InteractionContext.applyQuality(stack);
    }
}
