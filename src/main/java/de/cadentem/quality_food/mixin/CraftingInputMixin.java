package de.cadentem.quality_food.mixin;

import de.cadentem.quality_food.core.crafting.CraftingQuality;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingInput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** See {@link CraftingContainerMixin} */
@Mixin(CraftingInput.class)
public abstract class CraftingInputMixin implements CraftingQuality.CraftingInputExtension {
    @Unique private @Nullable CraftingContainer quality_food$container;

    @Override
    public @Nullable CraftingContainer quality_food$getContainer() {
        return quality_food$container;
    }

    @Override
    public void quality_food$setContainer(@Nullable final CraftingContainer container) {
        this.quality_food$container = container;
    }
}
