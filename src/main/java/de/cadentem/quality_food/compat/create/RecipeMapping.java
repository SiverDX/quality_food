package de.cadentem.quality_food.compat.create;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;

public class RecipeMapping {
    /**
     * Create throws the {@link net.minecraft.world.item.crafting.RecipeHolder} away </br>
     * But it is needed to filter certain recipes
     */
    public static final HashMap<Recipe<?>, RecipeHolder<?>> RECIPES = new HashMap<>();

    /**
     * Recipes are usually mapped when Create looks them up (see {@link de.cadentem.quality_food.mixin.create.RecipeTrieFinderMixin}) <br>
     * Recipes which reach the basin in another way are looked up in the recipe manager (and cached)
     */
    public static @Nullable RecipeHolder<?> get(final Recipe<?> recipe, final RecipeManager manager) {
        RecipeHolder<?> holder = RECIPES.get(recipe);

        if (holder != null) {
            return holder;
        }

        for (RecipeHolder<?> candidate : manager.getRecipes()) {
            if (candidate.value() == recipe) {
                RECIPES.put(recipe, candidate);
                return candidate;
            }
        }

        return null;
    }
}
