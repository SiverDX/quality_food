package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.crafting.CraftingQuality;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Allows determining the player who uses the crafting grid */
@Mixin(TransientCraftingContainer.class)
public abstract class TransientCraftingContainerMixin implements CraftingQuality.CraftingMenuHolder {
    @Shadow @Final private AbstractContainerMenu menu;

    @Override
    public AbstractContainerMenu quality_food$getMenu() {
        return menu;
    }
}
