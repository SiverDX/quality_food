package de.cadentem.quality_food.mixin.fastbench;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.shadowsoffire.fastbench.util.FastBenchUtil;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fast Workbench does not update the result if the recipe did not change and is a vanilla recipe (it assumes the result is always the same) <br>
 * Quality makes the result depend on the ingredients - meaning the result has to be updated if it differs (e.g. after changing the quality of an ingredient) <br>
 * The quality itself is applied when the recipe assembles the result (see {@link de.cadentem.quality_food.mixin.CraftingRecipeMixin})
 */
@Mixin(FastBenchUtil.class)
public abstract class FastBenchUtilMixin {
    @ModifyExpressionValue(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;isSpecial()Z"))
    private static boolean quality_food$updateChangedResult(boolean isSpecial, @Local(argsOnly = true) final ResultContainer resultSlots, @Local(name = "itemstack") final ItemStack result) {
        // Treating the recipe as special makes Fast Workbench compare the results and update it if they differ
        return isSpecial || !ItemStack.matches(result, resultSlots.getItem(0));
    }
}
