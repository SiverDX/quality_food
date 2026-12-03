package de.cadentem.quality_food.gametest;

import com.mojang.authlib.GameProfile;
import de.cadentem.quality_food.capability.BlockData;
import de.cadentem.quality_food.capability.BlockDataProvider;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Shared helpers for the game tests (run them with the 'runGameTestServer' gradle task) */
public class TestUtils {
    /** Empty 8x8x8 structure (see 'data/quality_food/structures/empty.nbt') */
    public static final String EMPTY = "empty";

    public static ItemStack withQuality(final ItemLike item, int count, final Quality quality) {
        ItemStack stack = new ItemStack(item, count);
        QualityUtils.applyQuality(stack, quality);
        check(QualityUtils.getQuality(stack) == quality, "Could not apply quality [" + quality + "] to [" + stack + "]");
        return stack;
    }

    public static void check(boolean condition, final String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    public static void checkQuality(final ItemStack stack, final Quality expected, final String context) {
        Quality actual = QualityUtils.getQuality(stack);
        check(actual == expected, context + " - expected quality [" + expected + "] but was [" + actual + "] for [" + stack + "] " + stack.getTag());
    }

    public static void checkMinQuality(final ItemStack stack, final Quality minimum, final String context) {
        Quality actual = QualityUtils.getQuality(stack);
        check(actual.level() >= minimum.level(), context + " - expected at least quality [" + minimum + "] but was [" + actual + "] for [" + stack + "]");
    }

    /**
     * Runs the test with a server player who is part of the player list (removed afterward) <br>
     * Not using {@link GameTestHelper#makeMockServerPlayerInLevel()} since it fails on Forge (the mocked connection has no network channel)
     */
    public static void runWithPlayer(final GameTestHelper helper, final Consumer<ServerPlayer> test) {
        runWithPlayer(helper, (player, steps) -> steps.then(() -> test.accept(player)));
    }

    /** Variant for tests with multiple steps which run one tick apart (see {@link TestSteps}) */
    public static void runWithPlayer(final GameTestHelper helper, final BiConsumer<ServerPlayer, TestSteps> test) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "quality_food_test"));
        player.setPos(helper.absoluteVec(Vec3.ZERO));

        List<ServerPlayer> players = getPlayers(helper);
        players.add(player);

        TestSteps steps = new TestSteps();

        try {
            test.accept(player, steps);
        } catch (RuntimeException | Error exception) {
            players.remove(player);
            throw exception;
        }

        steps.run(helper, () -> players.remove(player));
    }

    /** 'getPlayers' returns an unmodifiable view */
    private static List<ServerPlayer> getPlayers(final GameTestHelper helper) {
        List<ServerPlayer> players = ObfuscationReflectionHelper.getPrivateValue(PlayerList.class, helper.getLevel().getServer().getPlayerList(), "f_11196_");
        check(players != null, "Could not access the player list");
        return players;
    }

    /** Opens a crafting table menu for the player */
    public static CraftingMenu openCraftingTable(final GameTestHelper helper, final ServerPlayer player) {
        BlockPos position = new BlockPos(1, 1, 1);
        helper.setBlock(position, Blocks.CRAFTING_TABLE);

        CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(position)));
        player.containerMenu = menu;
        return menu;
    }

    public static double getQueueSize(final BlockEntity blockEntity) {
        return BlockDataProvider.getCapability(blockEntity).map(BlockData::getQueueSize).orElse(-1d);
    }

    public static int count(final Inventory inventory, final Item item) {
        int count = 0;

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);

            if (stack.is(item)) {
                count += stack.getCount();
            }
        }

        return count;
    }

    /** Every stack of the item in the inventory has at least the given quality */
    public static void checkMinQuality(final Inventory inventory, final Item item, final Quality minimum, final String context) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);

            if (stack.is(item)) {
                checkMinQuality(stack, minimum, context + " (inventory slot " + slot + ")");
            }
        }
    }
}
