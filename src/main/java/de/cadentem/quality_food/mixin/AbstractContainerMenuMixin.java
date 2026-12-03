package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.cooking.CookingOutput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;

/** Apply stored cooking quality when taking items out of an output slot (for any menu) */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @WrapMethod(method = "doClick")
    private void quality_food$handleCookingQuality(int slotIndex, int button, final ClickType type, final Player player, final Operation<Void> original) {
        CookingOutput.handleClick((AbstractContainerMenu) (Object) this, slotIndex, button, type, player, () -> original.call(slotIndex, button, type, player));
    }
}
