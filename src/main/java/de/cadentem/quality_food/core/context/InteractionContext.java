package de.cadentem.quality_food.core.context;

import de.cadentem.quality_food.core.attachments.AnimalData;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.core.codecs.QualityType;
import de.cadentem.quality_food.util.DropData;
import de.cadentem.quality_food.util.FoodUtils;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Tracks the block or animal a player is currently interacting with (right-click) <br>
 * This allows handling the results of the interaction without knowing how the specific block or animal implements it: <br>
 * <ul>
 *     <li>Harvested drops get the player context (for luck) and the state of the block before it was changed</li>
 *     <li>Items received from a quality block (e.g. feast servings, pie slices) get the quality of the block</li>
 *     <li>Items received from a block with stored cooking quality (e.g. serving the meal of a cooking pot) get the stored quality</li>
 *     <li>Eating from a quality block (e.g. cakes) gets the nutrition / saturation / effect bonus</li>
 *     <li>Items received from an animal (e.g. milk) roll quality with the potential of the animal</li>
 * </ul>
 */
public class InteractionContext {
    private static final ThreadLocal<InteractionContext> CURRENT = new ThreadLocal<>();

    private final Player player;
    private final @Nullable BlockPos position;
    private final @Nullable BlockState state;
    private final Quality blockQuality;
    private final @Nullable Animal animal;

    private InteractionContext(final Player player, @Nullable final BlockPos position, @Nullable final BlockState state, final Quality blockQuality, @Nullable final Animal animal) {
        this.player = player;
        this.position = position;
        this.state = state;
        this.blockQuality = blockQuality;
        this.animal = animal;
    }

    public static <T> T withBlock(final Player player, final Level level, final BlockPos position, final Supplier<T> interaction) {
        if (level.isClientSide()) {
            return interaction.get();
        }

        // Captured before the interaction since it may change or remove the block
        InteractionContext context = new InteractionContext(player, position.immutable(), level.getBlockState(position), LevelData.get(level, position), null);
        return run(context, interaction);
    }

    public static <T> T withEntity(final Player player, final Entity entity, final Supplier<T> interaction) {
        if (player.level().isClientSide() || !(entity instanceof Animal animal)) {
            return interaction.get();
        }

        return run(new InteractionContext(player, null, null, Quality.NONE, animal), interaction);
    }

    private static <T> T run(final InteractionContext context, final Supplier<T> interaction) {
        InteractionContext previous = CURRENT.get();
        CURRENT.set(context);

        try {
            return interaction.get();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static @Nullable InteractionContext get() {
        return CURRENT.get();
    }

    public Player player() {
        return player;
    }

    /** @return The player if they are interacting with something at the given position */
    public static @Nullable Player getPlayer(final BlockPos position) {
        InteractionContext context = CURRENT.get();

        if (context == null || !position.equals(context.position)) {
            return null;
        }

        return context.player;
    }

    /** @return The state of the block before the interaction happened */
    public static @Nullable BlockState getState(final BlockPos position) {
        InteractionContext context = CURRENT.get();

        if (context == null || !position.equals(context.position)) {
            return null;
        }

        return context.state;
    }

    /** Applies quality to an item the player receives through the interaction */
    public static void applyQuality(final ItemStack stack) {
        InteractionContext context = CURRENT.get();

        if (context == null || DropData.CURRENT.get() != null) {
            // Harvested drops are handled separately
            return;
        }

        if (!Utils.isValidItem(stack) || QualityUtils.hasQuality(stack)) {
            return;
        }

        if (context.animal != null) {
            QualityUtils.applyQuality(stack, context.player, AnimalData.getPotential(context.animal), context.player.registryAccess());
            return;
        }

        if (useCookingQuality(context, stack)) {
            return;
        }

        if (QualityUtils.isValidQuality(context.blockQuality)) {
            QualityUtils.applyQuality(stack, context.blockQuality);
        }
    }

    /**
     * Items received from a block which stored cooking quality (e.g. serving a meal from the cooking pot with a bowl) <br>
     * Only stored entries of the same item are used (meaning ingredients which are taken back are not affected)
     */
    private static boolean useCookingQuality(final InteractionContext context, final ItemStack stack) {
        if (context.position == null) {
            return false;
        }

        BlockEntity blockEntity = context.player.level().getBlockEntity(context.position);

        if (blockEntity == null) {
            return false;
        }

        return Utils.useQuality(blockEntity, stack, context.player);
    }

    /** @return The quality of the block the player is eating from (or {@link Quality#NONE}) */
    public static Quality getEatingQuality(final FoodData foodData) {
        InteractionContext context = CURRENT.get();

        if (context == null || context.player.getFoodData() != foodData) {
            return Quality.NONE;
        }

        return context.blockQuality;
    }

    public static int modifyNutrition(final FoodData foodData, int nutrition) {
        Quality quality = getEatingQuality(foodData);

        if (!QualityUtils.isValidQuality(quality)) {
            return nutrition;
        }

        return (int) (nutrition * quality.getType().value().nutritionMultiplier());
    }

    /** The saturation is the absolute value (not the modifier) - meaning it is affected by the nutrition multiplier as well (same as for food items) */
    public static float modifySaturation(final FoodData foodData, float saturation) {
        Quality quality = getEatingQuality(foodData);

        if (!QualityUtils.isValidQuality(quality)) {
            return saturation;
        }

        QualityType type = quality.getType().value();
        return (float) (saturation * type.nutritionMultiplier() * type.saturationMultiplier());
    }

    /** @return The modified effect (empty if the effect should not be applied) - effects not related to a quality block are returned as is */
    public static Optional<MobEffectInstance> modifyEffect(final Entity entity, final MobEffectInstance instance) {
        InteractionContext context = CURRENT.get();

        if (context == null || context.player != entity || !QualityUtils.isValidQuality(context.blockQuality)) {
            return Optional.of(instance);
        }

        return FoodUtils.modifyEffect(instance, context.blockQuality.getType().value());
    }
}
