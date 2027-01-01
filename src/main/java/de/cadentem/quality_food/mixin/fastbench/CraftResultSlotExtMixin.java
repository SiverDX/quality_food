package de.cadentem.quality_food.mixin.fastbench;

import de.cadentem.quality_food.core.crafting.CraftingQuality;
import dev.shadowsoffire.fastbench.util.CraftResultSlotExt;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fast Workbench overrides 'checkTakeAchievements' without calling the vanilla method (see {@link de.cadentem.quality_food.mixin.ResultSlotMixin}) */
@Mixin(CraftResultSlotExt.class)
public abstract class CraftResultSlotExtMixin extends ResultSlot {
    public CraftResultSlotExtMixin(final Player player, final CraftingContainer craftSlots, final Container container, int slot, int x, int y) {
        super(player, craftSlots, container, slot, x, y);
    }

    @Inject(method = "checkTakeAchievements", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;onCraftedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;I)V", shift = At.Shift.AFTER))
    private void quality_food$handleQuality(final ItemStack stack, final CallbackInfo callback) {
        ResultSlotAccess access = (ResultSlotAccess) this;
        Player player = access.quality_food$getPlayer();

        if (player.level().isClientSide() || !(container instanceof RecipeCraftingHolder holder)) {
            return;
        }

        CraftingQuality.onTake(stack, access.quality_food$getCraftSlots(), holder.getRecipeUsed(), player);
    }
}