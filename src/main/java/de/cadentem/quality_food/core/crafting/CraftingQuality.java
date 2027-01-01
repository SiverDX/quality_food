package de.cadentem.quality_food.core.crafting;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.compat.Compat;
import de.cadentem.quality_food.compat.minecolonies.MineColoniesCompat;
import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Handles quality for crafting grid results <br><br>
 * If the player who uses the crafting grid can be determined the quality is rolled when the result is assembled (i.e. it is shown in the result slot) <br>
 * The roll is deterministic (seeded by the player, the result, the ingredient qualities and a per-player counter) - meaning re-arranging the grid or taking the result out and back in does not re-roll <br>
 * The counter only advances when the result is actually taken (i.e. the ingredients are consumed) <br><br>
 * If the player cannot be determined (e.g. shared crafting grids from storage mods) the quality is rolled when the result is taken
 */
public class CraftingQuality {
    private static final String DATA_KEY = QualityFood.MODID;
    private static final String SALT_KEY = "crafting_salt";
    private static final String COUNTERS_KEY = "crafting_counters";
    private static final int COUNTER_SLOTS = 256;

    /**
     * Recipes only know their holder (needed for the id) through the recipe manager - only accessed from the server thread <br>
     * Only the id is stored since the holder references the recipe (which would prevent the weak key from being removed)
     */
    private static final Map<Recipe<?>, Optional<ResourceLocation>> HOLDERS = new WeakHashMap<>();

    /** Called when a crafting recipe assembles its result */
    public static void onAssemble(final Recipe<?> recipe, final CraftingInput input, final ItemStack result) {
        MinecraftServer server = getServer();

        if (server == null || result.isEmpty()) {
            return;
        }

        RecipeHolder<?> holder = getHolder(recipe, server);
        List<ItemStack> ingredients = input.items();
        long signature = getSignature(result, ingredients);

        // Storage blocks and similar conversions retain the quality of their ingredients
        QualityUtils.handleConversion(result, ingredients, holder, server.registryAccess(), RandomSource.create(signature));

        if (QualityUtils.hasQuality(result) || ServerConfig.isNoQualityRecipe(holder, server.registryAccess())) {
            return;
        }

        ServerPlayer crafter = findCrafter(((CraftingInputExtension) input).quality_food$getContainer(), server);

        if (crafter == null) {
            // Will be rolled when the result is taken
            return;
        }

        QualityUtils.applyQuality(result, ingredients, crafter, server.registryAccess(), createRandom(crafter, signature));
    }

    /**
     * Called when the result of a crafting grid is taken (before the ingredients are consumed) <br>
     * Either advances the counter (the quality was already rolled when assembling) or rolls the quality
     */
    public static void onTake(final ItemStack result, final CraftingContainer container, @Nullable final RecipeHolder<?> recipe, final Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || recipe == null) {
            return;
        }

        if (findCrafter(container, serverPlayer.server) == serverPlayer) {
            advanceCounter(serverPlayer, getSignature(result, container.getItems()));
            return;
        }

        if (ServerConfig.isNoQualityRecipe(recipe, player.registryAccess())) {
            return;
        }

        QualityUtils.applyQuality(result, container.getItems(), player, player.registryAccess());
    }

    /** @return The player who exclusively uses the crafting grid (or null if it cannot be determined) */
    public static @Nullable ServerPlayer findCrafter(@Nullable final CraftingContainer container, final MinecraftServer server) {
        if (!(container instanceof CraftingMenuHolder holder)) {
            return null;
        }

        AbstractContainerMenu menu = holder.quality_food$getMenu();

        if (menu == null || isExcludedMenu(menu)) {
            return null;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu == menu || player.inventoryMenu == menu) {
                return player;
            }
        }

        return null;
    }

    /** @return The number of crafts which advanced the counters of the player */
    public static long getCraftCount(final ServerPlayer player) {
        return Arrays.stream(getData(player).getLongArray(COUNTERS_KEY)).sum();
    }

    /** Menus that show a crafting result without it being crafted (e.g. teaching a recipe) */
    private static boolean isExcludedMenu(final AbstractContainerMenu menu) {
        return Compat.Mod.MINECOLONIES.isLoaded() && MineColoniesCompat.isRecipeTeachingMenu(menu);
    }

    private static @Nullable RecipeHolder<?> getHolder(final Recipe<?> recipe, final MinecraftServer server) {
        Optional<ResourceLocation> id = HOLDERS.computeIfAbsent(recipe, key -> {
            for (RecipeHolder<?> holder : server.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                if (holder.value() == key) {
                    return Optional.of(holder.id());
                }
            }

            return Optional.empty();
        });

        return id.flatMap(key -> server.getRecipeManager().byKey(key)).orElse(null);
    }

    private static RandomSource createRandom(final ServerPlayer player, long signature) {
        CompoundTag data = getData(player);
        long counter = data.getLongArray(COUNTERS_KEY)[getCounterIndex(signature)];
        long seed = data.getLong(SALT_KEY);
        seed ^= signature * 0x9E3779B97F4A7C15L;
        seed ^= (counter + 1) * 0xC2B2AE3D27D4EB4FL;
        return RandomSource.create(seed);
    }

    private static void advanceCounter(final ServerPlayer player, long signature) {
        CompoundTag data = getData(player);
        long[] counters = data.getLongArray(COUNTERS_KEY);
        counters[getCounterIndex(signature)]++;
        data.putLongArray(COUNTERS_KEY, counters);
    }

    /** The signature only changes if the result or the qualities of the ingredients change (not their arrangement) */
    private static long getSignature(final ItemStack result, final List<ItemStack> ingredients) {
        return 31L * BuiltInRegistries.ITEM.getKey(result.getItem()).hashCode() + QualityUtils.countQualities(ingredients).hashCode();
    }

    private static int getCounterIndex(long signature) {
        return (int) Math.floorMod(signature, (long) COUNTER_SLOTS);
    }

    /** Stored in the persisted data (which is kept on death) */
    private static CompoundTag getData(final ServerPlayer player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag data = persisted.getCompound(DATA_KEY);

        if (!data.contains(SALT_KEY)) {
            // Makes sure the sequence differs between players and worlds
            data.putLong(SALT_KEY, player.getRandom().nextLong());
        }

        if (data.getLongArray(COUNTERS_KEY).length != COUNTER_SLOTS) {
            data.putLongArray(COUNTERS_KEY, new long[COUNTER_SLOTS]);
        }

        persisted.put(DATA_KEY, data);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return data;
    }

    /** Only the server thread may roll quality (the client result is replaced by the server anyway) */
    private static @Nullable MinecraftServer getServer() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (server == null || !server.isSameThread()) {
            return null;
        }

        return server;
    }

    /** Implemented (through mixins) by crafting containers which belong to a single menu */
    public interface CraftingMenuHolder {
        @Nullable AbstractContainerMenu quality_food$getMenu();
    }

    /** Implemented (through a mixin) by the crafting input to know the container it was created from */
    public interface CraftingInputExtension {
        @Nullable CraftingContainer quality_food$getContainer();

        void quality_food$setContainer(@Nullable CraftingContainer container);
    }
}
