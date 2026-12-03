package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.cooking.CookingOutput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Apply stored cooking quality when taking items out of an output slot (see {@link AbstractContainerMenuMixin}) */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType") // ignore
    @ModifyReturnValue(method = "tryRemove", at = @At("RETURN"))
    private Optional<ItemStack> quality_food$applyCookingQuality(final Optional<ItemStack> removed, @Local(argsOnly = true) final Player player) {
        removed.ifPresent(stack -> CookingOutput.onRemove((Slot) (Object) this, stack, player));
        return removed;
    }
}
