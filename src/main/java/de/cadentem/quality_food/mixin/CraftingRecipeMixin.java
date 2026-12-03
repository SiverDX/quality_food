package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.crafting.CraftingQuality;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Apply quality when the crafting result is created (the container contains the actual ingredients) <br>
 * Covers every crafting grid which uses these recipe types (vanilla, crafting terminals, backpacks, auto crafters, ...)
 */
@Mixin({ShapedRecipe.class, ShapelessRecipe.class})
public abstract class CraftingRecipeMixin {
    @ModifyReturnValue(method = "assemble(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private ItemStack quality_food$applyQuality(final ItemStack result, @Local(argsOnly = true) final CraftingContainer container) {
        CraftingQuality.onAssemble((Recipe<?>) this, container, result);
        return result;
    }
}
