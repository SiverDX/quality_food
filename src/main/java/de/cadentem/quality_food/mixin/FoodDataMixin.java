package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Apply the nutrition / saturation bonus when eating from a quality block (e.g. cakes) - 'add' is used by both 'eat' variants */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @ModifyVariable(method = "add", at = @At("HEAD"), argsOnly = true)
    private int quality_food$modifyNutrition(int nutrition) {
        return InteractionContext.modifyNutrition((FoodData) (Object) this, nutrition);
    }

    @ModifyVariable(method = "add", at = @At("HEAD"), argsOnly = true)
    private float quality_food$modifySaturation(float saturation) {
        return InteractionContext.modifySaturation((FoodData) (Object) this, saturation);
    }
}
