package de.cadentem.quality_food.gametest;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.codecs.Quality;
import de.cadentem.quality_food.core.codecs.QualityType;
import de.cadentem.quality_food.registry.QFComponents;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Reference to one of the default quality types (see 'data/quality_food/quality_food/quality_types') <br>
 * Qualities are records which may contain rolled effects - meaning they are compared by their type
 */
public record TestQuality(ResourceLocation id) {
    public static final TestQuality NONE = new TestQuality(Quality.NONE.type());
    public static final TestQuality PLAYER_PLACED = new TestQuality(Quality.PLAYER_PLACED.type());
    public static final TestQuality IRON = new TestQuality(QualityFood.location("iron"));
    public static final TestQuality GOLD = new TestQuality(QualityFood.location("gold"));
    public static final TestQuality DIAMOND = new TestQuality(QualityFood.location("diamond"));

    public Holder<QualityType> holder() {
        if (isSpecial()) {
            return Holder.direct(QualityType.NONE);
        }

        return ServerLifecycleHooks.getCurrentServer().registryAccess().registryOrThrow(QFComponents.QUALITY_TYPE_REGISTRY).getHolderOrThrow(QFComponents.key(id));
    }

    public QualityType type() {
        return holder().value();
    }

    public int level() {
        if (this.equals(NONE)) {
            return Quality.NONE.level();
        }

        if (this.equals(PLAYER_PLACED)) {
            return Quality.PLAYER_PLACED.level();
        }

        return type().level();
    }

    /** @param stack Used to determine the applicable effects */
    public Quality create(final ItemStack stack) {
        if (this.equals(NONE)) {
            return Quality.NONE;
        }

        if (this.equals(PLAYER_PLACED)) {
            return Quality.PLAYER_PLACED;
        }

        return QualityType.createQuality(holder(), stack);
    }

    /** Quality for blocks (no effects) */
    public Quality create() {
        return create(ItemStack.EMPTY);
    }

    public boolean matches(final Quality quality) {
        return quality.type().equals(id);
    }

    public static TestQuality of(final Quality quality) {
        return new TestQuality(quality.type());
    }

    private boolean isSpecial() {
        return this.equals(NONE) || this.equals(PLAYER_PLACED);
    }

    @Override
    public String toString() {
        return id.getPath();
    }
}
