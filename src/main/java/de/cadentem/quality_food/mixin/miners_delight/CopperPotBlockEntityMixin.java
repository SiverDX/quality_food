package de.cadentem.quality_food.mixin.miners_delight;

import com.sammy.minersdelight.content.block.copper_pot.CopperPotBlockEntity;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

/** Store the quality of the ingredients (it's applied when the result is taken out, see {@link de.cadentem.quality_food.core.cooking.CookingOutput}) */
@Mixin(value = CopperPotBlockEntity.class, remap = false)
public abstract class CopperPotBlockEntityMixin {
    @Shadow @Final private ItemStackHandler inventory;

    @ModifyVariable(method = "processCooking", at = @At(value = "STORE"), name = "resultStack", remap = false)
    private ItemStack quality_food$incrementQuality(final ItemStack resultStack, final CookingPotRecipe recipe, final CopperPotBlockEntity cookingPot) {
        //noinspection DataFlowIssue -> level cannot be null here
        Utils.incrementQuality(cookingPot, Utils.collectIngredients(inventory, () -> 4), recipe.getResultItem(cookingPot.getLevel().registryAccess()));
        return resultStack;
    }
}
