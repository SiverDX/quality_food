package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.capability.BlockDataProvider;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Cooked items keep the quality of their ingredient (campfire, stoves and similar blocks of other mods) <br>
 * Blocks which store the cooking quality (e.g. furnaces) are skipped - otherwise their results would no longer stack
 */
@Mixin(AbstractCookingRecipe.class)
public abstract class AbstractCookingRecipeMixin {
    @ModifyReturnValue(method = "assemble", at = @At("RETURN"))
    private ItemStack quality_food$retainQuality(final ItemStack result, @Local(argsOnly = true) final Container container) {
        if (container instanceof BlockEntity blockEntity && BlockDataProvider.isValid(blockEntity)) {
            return result;
        }

        QualityUtils.retainQuality(result, container);
        return result;
    }
}
