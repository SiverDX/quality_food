package de.cadentem.quality_food.gametest.compat;

import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.withQualityIfValid;

/** Helpers for machines of other mods (recipe selection and access to internals which are normally driven by ticking / rotation / heat) */
public class MachineTestUtils {
    /** @return The first recipe of the type whose result can have quality and which matches the filter */
    public static <T extends Recipe<?>> T findRecipe(final GameTestHelper helper, final String type, final Predicate<T> filter) {
        RecipeType<?> recipeType = ForgeRegistries.RECIPE_TYPES.getValue(new ResourceLocation(type));
        check(recipeType != null, "Recipe type [" + type + "] does not exist");
        return findRecipe(helper, recipeType, filter);
    }

    /** Variant for recipe types which are not registered */
    @SuppressWarnings("unchecked")
    public static <T extends Recipe<?>> T findRecipe(final GameTestHelper helper, final RecipeType<?> recipeType, final Predicate<T> filter) {
        for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() != recipeType) {
                continue;
            }

            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());

            if (!Utils.isValidItem(result) || recipe.getIngredients().isEmpty()) {
                continue;
            }

            if (filter.test((T) recipe)) {
                return (T) recipe;
            }
        }

        throw new IllegalStateException("No recipe of type [" + recipeType + "] with a quality result found");
    }

    /** @return One stack per ingredient (with the quality if the item supports it) */
    public static List<ItemStack> createIngredients(final Recipe<?> recipe, final Quality quality) {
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

    public static void fill(final Container container, int firstSlot, final List<ItemStack> stacks) {
        for (int index = 0; index < stacks.size(); index++) {
            container.setItem(firstSlot + index, stacks.get(index));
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

    public static Object invoke(final Object object, final String name, final Class<?>[] parameterTypes, final Object... arguments) throws ReflectiveOperationException {
        Method method = object.getClass().getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method.invoke(object, arguments);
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
