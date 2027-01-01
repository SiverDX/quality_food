package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.crafting.CraftingQuality;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Called before the ingredients are consumed (not using the crafting event since other mods may not fire it) */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin extends Slot {
    @Shadow @Final private Player player;
    @Shadow @Final private CraftingContainer craftSlots;

    public ResultSlotMixin(final Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    @Inject(method = "checkTakeAchievements", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;onCraftedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;I)V", shift = At.Shift.AFTER))
    private void quality_food$handleQuality(final ItemStack stack, final CallbackInfo callback) {
        if (player.level().isClientSide() || !(container instanceof RecipeCraftingHolder holder)) {
            return;
        }

        CraftingQuality.onTake(stack, craftSlots, holder.getRecipeUsed(), player);
    }
}
