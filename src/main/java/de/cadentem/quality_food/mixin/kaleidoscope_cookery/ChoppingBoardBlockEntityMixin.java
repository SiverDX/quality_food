package de.cadentem.quality_food.mixin.kaleidoscope_cookery;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ChoppingBoardBlockEntity;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(ChoppingBoardBlockEntity.class)
public abstract class ChoppingBoardBlockEntityMixin {
    @Shadow
    private ItemStack currentCutStack;

    @Shadow
    private List<ItemStack> results;

    /**
     * The results are the list of the recipe - they are replaced with copies (otherwise the quality would be applied to the recipe itself) <br>
     * The put item is split off the held stack - which can leave the held stack empty (meaning its quality has to be taken from the split stack)
     */
    @Inject(method = "onPutItem", at = @At(value = "INVOKE", target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/blockentity/kitchen/ChoppingBoardBlockEntity;refresh()V", shift = At.Shift.BEFORE))
    private void quality_food$applyQuality(final Level level, final LivingEntity user, final ItemStack putOnItem, final CallbackInfoReturnable<Boolean> callback) {
        Quality quality = QualityUtils.getQuality(currentCutStack);

        if (!QualityUtils.isValidQuality(quality)) {
            return;
        }

        List<ItemStack> copies = new ArrayList<>(results.size());

        for (ItemStack result : results) {
            ItemStack copy = result.copy();
            QualityUtils.applyQuality(copy, quality);
            copies.add(copy);
        }

        results = copies;
    }
}
