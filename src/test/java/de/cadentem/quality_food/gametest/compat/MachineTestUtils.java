package de.cadentem.quality_food.gametest.compat;

import de.cadentem.quality_food.gametest.TestQuality;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.withQualityIfValid;

/** Helpers for machines of other mods (recipe selection and access to internals which are normally driven by ticking / rotation / heat) */
public class MachineTestUtils {
    /** @return The first recipe of the type whose result can have quality and which matches the filter */
    @SuppressWarnings("unchecked")
    public static <T extends Recipe<?>> RecipeHolder<T> findRecipe(final GameTestHelper helper, final RecipeType<?> recipeType, final Predicate<T> filter) {
        for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes()) {
            Recipe<?> recipe = holder.value();

            if (recipe.getType() != recipeType) {
                continue;
            }

            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());

            if (!Utils.isValidItem(result) || recipe.getIngredients().isEmpty()) {
                continue;
            }

            if (filter.test((T) recipe)) {
                return (RecipeHolder<T>) holder;
            }
        }

        throw new IllegalStateException("No recipe of type [" + recipeType + "] with a quality result found");
    }

    /** @return One stack per ingredient (with the quality if the item supports it) */
    public static List<ItemStack> createIngredients(final Recipe<?> recipe, final TestQuality quality) {
        List<ItemStack> stacks = new ArrayList<>();

        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }

            stacks.add(withQualityIfValid(ingredient.getItems()[0].copy(), quality));
        }

        return stacks;
    }

    /** @return Whether all ingredients can have quality (so that the lowest ingredient quality is known) */
    public static boolean allIngredientsValid(final Recipe<?> recipe) {
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (!ingredient.isEmpty() && !Utils.isValidItem(ingredient.getItems()[0])) {
                return false;
            }
        }

        return true;
    }

    public static void fill(final IItemHandlerModifiable handler, int firstSlot, final List<ItemStack> stacks) {
        for (int index = 0; index < stacks.size(); index++) {
            handler.setStackInSlot(firstSlot + index, stacks.get(index));
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T getField(final Object object, final String name) throws ReflectiveOperationException {
        Field field = findField(object.getClass(), name);
        return (T) field.get(object);
    }

    public static void setField(final Object object, final String name, final Object value) throws ReflectiveOperationException {
        findField(object.getClass(), name).set(object, value);
    }

    private static Field findField(final Class<?> type, final String name) throws NoSuchFieldException {
        Class<?> current = type;

        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }

        throw new NoSuchFieldException("Field [" + name + "] does not exist in [" + type.getName() + "]");
    }
}
