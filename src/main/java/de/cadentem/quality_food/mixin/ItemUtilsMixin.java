package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apply quality to filled containers received through an interaction (e.g. milking a cow) */
@Mixin(ItemUtils.class)
public abstract class ItemUtilsMixin {
    @Inject(method = "createFilledResult(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"))
    private static void quality_food$applyQuality(final ItemStack used, final Player player, final ItemStack filled, boolean preventDuplicates, final CallbackInfoReturnable<ItemStack> callback) {
        InteractionContext.applyQuality(filled);
    }
}
