package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.attachments.AnimalData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Improve the potential when feeding an animal (used by breeding, growing up and taming of most animals) */
@Mixin(Animal.class)
public abstract class AnimalMixin extends AgeableMob {
    protected AnimalMixin(final EntityType<? extends AgeableMob> type, final Level level) {
        super(type, level);
    }

    @Inject(method = "usePlayerItem", at = @At("HEAD"))
    private void quality_food$improvePotential(final Player player, final InteractionHand hand, final ItemStack food, final CallbackInfo callback) {
        AnimalData.feed(food, this);
    }
}
