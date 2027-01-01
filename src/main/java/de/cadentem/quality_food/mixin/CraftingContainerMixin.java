package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.cadentem.quality_food.core.crafting.CraftingQuality;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Recipes only receive the crafting input - it needs to know its container to determine the player who uses the crafting grid */
@Mixin(CraftingContainer.class)
public interface CraftingContainerMixin {
    @ModifyReturnValue(method = "asPositionedCraftInput", at = @At("RETURN"))
    private CraftingInput.Positioned quality_food$linkContainer(final CraftingInput.Positioned positioned) {
        // The empty input is a shared instance
        if (positioned.input() != CraftingInput.EMPTY) {
            ((CraftingQuality.CraftingInputExtension) positioned.input()).quality_food$setContainer((CraftingContainer) this);
        }

        return positioned;
    }
}
