package de.cadentem.quality_food.mixin.displaydelight;

import com.jkvin114.displaydelight.block.AbstractItemBlock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.cadentem.quality_food.compat.displaydelight.DisplayDelightCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** The dropped food items are added after the loot table was rolled - they are replaced with the stored items (see {@link DisplayDelightCompat}) */
@Mixin(AbstractItemBlock.class)
public abstract class AbstractItemBlockMixin {
    @ModifyReturnValue(method = "getDrops", at = @At("RETURN"))
    private List<ItemStack> quality_food$applyStoredItems(final List<ItemStack> drops, @Local(argsOnly = true) final LootParams.Builder parameters) {
        Vec3 origin = parameters.getOptionalParameter(LootContextParams.ORIGIN);

        if (origin == null) {
            return drops;
        }

        return DisplayDelightCompat.applyStoredItems((AbstractItemBlock) (Object) this, drops, parameters.getLevel(), BlockPos.containing(origin));
    }
}
