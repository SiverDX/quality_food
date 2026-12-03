package de.cadentem.quality_food.core.recipe;

import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Entry point for recipe types which are not covered by the generic hooks <br>
 * (crafting recipes, see {@link de.cadentem.quality_food.core.crafting.CraftingQuality} / cooking recipes, see {@link de.cadentem.quality_food.mixin.AbstractCookingRecipeMixin}) <br><br>
 * Compatibility mixins for custom recipe types (e.g. Create's basin) only need to provide the actual ingredients and the result
 */
public class RecipeQuality {
    /**
     * Storage conversions (and configured recipes) keep the quality of the ingredients <br>
     * Other recipes roll the quality based on the ingredients (unless configured otherwise)
     */
    public static void apply(final ItemStack result, final Container ingredients, @Nullable final Recipe<?> recipe, final Level level, @Nullable final Player player) {
        QualityUtils.handleConversion(result, ingredients, recipe, level);

        if (QualityUtils.hasQuality(result) || ServerConfig.isNoQualityRecipe(recipe, level)) {
            return;
        }

        QualityUtils.applyQuality(result, Utils.collectIngredients(ingredients, ingredients::getContainerSize), player);
    }

    /** For processing which turns a single input into results (e.g. milling, sawing, fan processing) */
    public static void apply(final ItemStack result, final ItemStack input, @Nullable final Player player) {
        QualityUtils.applyQuality(result, List.of(input), player);
    }
}
