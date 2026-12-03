package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.context.GrowthContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Track plants growing through bone meal (see {@link GrowthContext}) <br>
 * Forge routes player usage, dispensers and the deprecated 'growCrop' through 'applyBonemeal'
 */
@Mixin(BoneMealItem.class)
public abstract class BoneMealItemMixin {
    @WrapMethod(method = "applyBonemeal", remap = false)
    private static boolean quality_food$trackGrowth(final ItemStack stack, final Level level, final BlockPos position, final Player player, final Operation<Boolean> original) {
        return GrowthContext.run(level, position, () -> original.call(stack, level, position, player));
    }
}
