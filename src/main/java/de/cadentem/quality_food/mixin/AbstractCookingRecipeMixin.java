package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.cooking.CookingOutput;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Cooked items keep the quality of their ingredient (campfire, stoves and similar blocks of other mods) <br>
 * Blocks which store the cooking quality (e.g. furnaces) are skipped - otherwise their results would no longer stack
 */
@Mixin(AbstractCookingRecipe.class)
public abstract class AbstractCookingRecipeMixin {
    @ModifyReturnValue(method = "assemble(Lnet/minecraft/world/item/crafting/SingleRecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private ItemStack quality_food$retainQuality(final ItemStack result, @Local(argsOnly = true) final SingleRecipeInput input) {
        if (CookingOutput.isStoringQuality()) {
            return result;
        }

        QualityUtils.retainQuality(result, List.of(input.item()));
        return result;
    }
}
