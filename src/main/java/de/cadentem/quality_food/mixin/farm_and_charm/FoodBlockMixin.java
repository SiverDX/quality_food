package de.cadentem.quality_food.mixin.farm_and_charm;

import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.satisfy.foundation.food.FoodBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Modify food properties */
@Mixin(FoodBlock.class)
public abstract class FoodBlockMixin {
    @ModifyVariable(method = "tryEat", at = @At(value = "STORE"), name = "stack")
    private ItemStack quality_food$applyQuality(final ItemStack stack, @Local(argsOnly = true) final LevelAccessor level, @Local(argsOnly = true) final BlockPos position) {
        Quality quality = LevelData.get(level, position);

        if (quality.level() > 0) {
            QualityUtils.applyQuality(stack, quality);
        }

        return stack;
    }
}
