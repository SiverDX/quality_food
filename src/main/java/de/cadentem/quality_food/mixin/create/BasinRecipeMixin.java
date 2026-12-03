package de.cadentem.quality_food.mixin.create;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import de.cadentem.quality_food.core.recipe.RecipeQuality;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** The basin uses the recipe result directly - meaning the result has to be copied to not modify the recipe */
@Mixin(value = BasinRecipe.class, remap = false)
public abstract class BasinRecipeMixin {
    @ModifyArg(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 2))
    private static Object quality_food$applyQuality(final Object object, /* It's there, not an issue */ @Local(name = "remainderContainer") final CraftingContainer container, @Local(argsOnly = true) Recipe<?> recipe, @Local(argsOnly = true) BasinBlockEntity basin) {
        if (!(object instanceof ItemStack result)) {
            // Mixin cannot handle the generic parameter / type of the list
            return object;
        }

        return quality_food$copyWithQuality(result, container, recipe, basin);
    }

    @ModifyArg(method = "apply(Lcom/simibubi/create/content/processing/basin/BasinBlockEntity;Lnet/minecraft/world/item/crafting/Recipe;Z)Z", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
    private static Collection<Object> quality_food$applyQualityMultiple(@NotNull final Collection<Object> results, @Local(name = "remainderContainer") final CraftingContainer container, @Local(argsOnly = true) Recipe<?> recipe, @Local(argsOnly = true) BasinBlockEntity basin) {
        List<Object> modified = new ArrayList<>(results.size());

        for (Object object : results) {
            if (object instanceof ItemStack result) {
                modified.add(quality_food$copyWithQuality(result, container, recipe, basin));
            } else {
                // Mixin cannot handle the generic parameter / type of the list
                modified.add(object);
            }
        }

        return modified;
    }

    @Unique
    private static ItemStack quality_food$copyWithQuality(final ItemStack result, final CraftingContainer container, final Recipe<?> recipe, final BasinBlockEntity basin) {
        ItemStack copy = result.copy();
        RecipeQuality.apply(copy, container, recipe, basin.getLevel(), null);
        return copy;
    }
}
