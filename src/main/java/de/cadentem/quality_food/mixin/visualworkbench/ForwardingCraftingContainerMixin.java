package de.cadentem.quality_food.mixin.visualworkbench;

import de.cadentem.quality_food.core.crafting.CraftingQuality;
import fuzs.visualworkbench.world.inventory.ForwardingCraftingContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Allows determining the player who uses the crafting grid */
@Mixin(value = ForwardingCraftingContainer.class, remap = false)
public abstract class ForwardingCraftingContainerMixin implements CraftingQuality.CraftingMenuHolder {
    @Shadow @Final private AbstractContainerMenu menu;

    @Override
    public AbstractContainerMenu quality_food$getMenu() {
        return menu;
    }
}
