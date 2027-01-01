package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.attachments.AnimalData;
import de.cadentem.quality_food.core.context.InteractionContext;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apply quality to items produced by animals (e.g. laid eggs) - drops on death are handled by the loot modifier */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V", shift = At.Shift.BEFORE))
    private void quality_food$applyQuality(final ItemStack stack, float offsetY, final CallbackInfoReturnable<ItemEntity> callback) {
        //noinspection ConstantValue -> condition is not always true
        if (!((Object) this instanceof Animal animal) || animal.isDeadOrDying() || animal.level().isClientSide()) {
            return;
        }

        InteractionContext context = InteractionContext.get();
        Player player = context != null ? context.player() : null;
        QualityUtils.applyQuality(stack, player, AnimalData.getPotential(animal), animal.registryAccess());
    }
}
