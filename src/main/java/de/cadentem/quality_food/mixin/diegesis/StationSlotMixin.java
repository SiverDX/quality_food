package de.cadentem.quality_food.mixin.diegesis;

import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Items picked up from a station slot are put on the cursor directly (instead of being added to the inventory) <br>
 * Only the stack which is actually carried is handled - other takes pass copies (e.g. collecting all items merges them into the carried stack)
 */
@Mixin(targets = "com.pockyl.diegesis.impl.action.ActionHandler$StationSlot", remap = false)
public abstract class StationSlotMixin {
    @Shadow @Final private Player player;

    @Inject(method = "taken", at = @At("HEAD"))
    private void quality_food$applyQuality(final ItemStack stack, final CallbackInfo callback) {
        if (stack == player.inventoryMenu.getCarried()) {
            InteractionContext.applyQuality(stack);
        }
    }
}
