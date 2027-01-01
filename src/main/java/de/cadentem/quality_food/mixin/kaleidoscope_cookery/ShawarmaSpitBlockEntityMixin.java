package de.cadentem.quality_food.mixin.kaleidoscope_cookery;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ShawarmaSpitBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShawarmaSpitBlockEntity.class)
public abstract class ShawarmaSpitBlockEntityMixin {
    @Shadow
    public ItemStack cookingItem;

    @Shadow
    public ItemStack cookedItem;

    /** The put item is split off the held stack - which can leave the held stack empty (meaning its quality has to be taken from the split stack) */
    @ModifyReturnValue(method = "lambda$onPutCookingItem$0", at = @At("RETURN"))
    private Boolean quality_food$applyQuality(final Boolean original) {
        if (original) {
            QualityUtils.applyQuality(cookedItem, QualityUtils.getQuality(cookingItem));
        }

        return original;
    }
}
