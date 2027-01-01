package de.cadentem.quality_food.mixin.miners_delight;

import com.sammy.minersdelight.content.block.copper_pot.CopperPotBlockEntity;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

@Mixin(value = CopperPotBlockEntity.class, remap = false)
public abstract class CopperPotBlockEntityMixin {
    @Shadow @Final private ItemStackHandler inventory;


    /** Increment quality after cooking an item */
    @ModifyVariable(method = "processCooking", at = @At(value = "STORE"), name = "resultStack")
    private ItemStack quality_food$incrementQuality(final ItemStack resultStack, final RecipeHolder<CookingPotRecipe> recipe, final CopperPotBlockEntity cookingPot) {
        if (cookingPot.getLevel() != null) {
            Utils.incrementQuality(cookingPot, Utils.collectIngredients(inventory, () -> 4), recipe.value().getResultItem(cookingPot.getLevel().registryAccess()));
        }

        return resultStack;
    }
}
