package de.cadentem.quality_food.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** Modify effects gained from eating a quality block */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @WrapMethod(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z")
    private boolean quality_food$modifyEffect(final MobEffectInstance instance, @Nullable final Entity source, final Operation<Boolean> original) {
        return InteractionContext.modifyEffect((Entity) (Object) this, instance)
                .map(effect -> original.call(effect, source))
                .orElse(false);
    }
}
