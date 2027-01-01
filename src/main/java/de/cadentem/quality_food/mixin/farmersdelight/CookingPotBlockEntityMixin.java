package de.cadentem.quality_food.mixin.farmersdelight;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.cadentem.quality_food.core.context.InteractionContext;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

/** Store the quality of the ingredients (it's applied when the result is taken out, see {@link de.cadentem.quality_food.core.cooking.CookingOutput}) */
@Mixin(value = CookingPotBlockEntity.class)
public abstract class CookingPotBlockEntityMixin {
    @Shadow @Final private ItemStackHandler inventory;


    /** Increment quality after cooking an item */
    @ModifyVariable(method = "processCooking", at = @At(value = "STORE"), name = "resultStack")
    private ItemStack quality_food$incrementQuality(final ItemStack resultStack, final RecipeHolder<CookingPotRecipe> recipe, final CookingPotBlockEntity cookingPot) {
        if (cookingPot.getLevel() != null) {
            Utils.incrementQuality(cookingPot, Utils.collectIngredients(inventory, () -> 6), recipe.value().getResultItem(cookingPot.getLevel().registryAccess()));
        }

        return resultStack;
    }

    /**
     * A single serving taken directly from the meal slot (right-click with a bowl, or other mods which serve the meal) <br>
     * This bypasses the output slot of the menu
     */
    @ModifyReturnValue(method = "useHeldItemOnMeal", at = @At("RETURN"))
    private ItemStack quality_food$applyQuality(final ItemStack serving) {
        if (serving.isEmpty()) {
            return serving;
        }

        InteractionContext context = InteractionContext.get();
        Player player = context != null ? context.player() : null;
        Utils.useQuality((CookingPotBlockEntity) (Object) this, serving, player);

        return serving;
    }
}
