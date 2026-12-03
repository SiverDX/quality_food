package de.cadentem.quality_food.gametest.compat.handsondelight;

import com.pockyl.diegesis.api.state.StationState;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.diegesis.impl.action.ActionHandler;
import com.pockyl.diegesis.impl.action.StationAction;
import com.pockyl.handson_delight.station.CookingPotStation;
import com.pockyl.handson_delight.station.PotLogic;
import com.pockyl.handson_delight.station.KegLogic;
import com.pockyl.handson_delight.station.KegStation;
import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.gametest.TestUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.ribs.vintagedelight.block.entity.FermentingJarBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.checkAllMinQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.received;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.farmersdelight.CookingPotTestUtils.cookTomatoSauce;
import static de.cadentem.quality_food.gametest.compat.farmersdelight.CookingPotTestUtils.tomatoSauce;
import static de.cadentem.quality_food.gametest.compat.vintagedelight.VintageDelightGameTests.fermentJar;
import static de.cadentem.quality_food.gametest.compat.vintagedelight.VintageDelightGameTests.getInventory;

/**
 * Hands-On Delight - the menus of Farmer's Delight become in-world stations (through 'Diegesis') <br>
 * Items are taken through station actions instead of menu slots (see the mixins in 'mixin/diegesis')
 */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class HandsOnDelightGameTests {
    private static final String MODID = "handson_delight";
    private static final String VINTAGE_DELIGHT = "vintagedelight";
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    /** Scooping the meal with the carried bowl (the filled bowl stays on the cursor) */
    @GameTest(template = EMPTY)
    public static void scoopingAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CookingPotBlockEntity pot = cookTomatoSauce(helper, BLOCK, false);
            Station station = new Station(helper, BLOCK);
            player.inventoryMenu.setCarried(new ItemStack(Items.BOWL));

            apply(station, player, new StationAction.Custom(CookingPotStation.ACTION_SCOOP, new CompoundTag()));

            check(player.inventoryMenu.getCarried().is(tomatoSauce()), "The meal was not scooped - carried [" + player.inventoryMenu.getCarried() + "]");
            checkMinQuality(player.inventoryMenu.getCarried(), Quality.GOLD, "Scooped tomato sauce");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }

    /** Scooping the meal with a bowl from the inventory (the filled bowl is added to the inventory) */
    @GameTest(template = EMPTY)
    public static void scoopingFromInventoryAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CookingPotBlockEntity pot = cookTomatoSauce(helper, BLOCK, false);
            Station station = new Station(helper, BLOCK);
            player.getInventory().setItem(5, new ItemStack(Items.BOWL));

            CompoundTag data = new CompoundTag();
            data.putBoolean(CookingPotStation.FROM_INVENTORY, true);
            apply(station, player, new StationAction.Custom(CookingPotStation.ACTION_SCOOP, data));

            checkAllMinQuality(received(helper, player, tomatoSauce()), Quality.GOLD, "Scooped tomato sauce");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }

    /** Picking up the served meal (the output slot of the pot) puts it on the cursor */
    @GameTest(template = EMPTY)
    public static void takingServedMealAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CookingPotBlockEntity pot = cookTomatoSauce(helper, BLOCK, true);
            Station station = new Station(helper, BLOCK);

            apply(station, player, new StationAction.Click(new StationAction.Target.Station(CookingPotStation.SERVED_SLOT), 0, StationAction.ClickKind.PICKUP));

            check(player.inventoryMenu.getCarried().is(tomatoSauce()), "The served meal was not taken - carried [" + player.inventoryMenu.getCarried() + "]");
            checkMinQuality(player.inventoryMenu.getCarried(), Quality.GOLD, "Served tomato sauce");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }

    /** Shift-clicking the served meal moves it into the inventory */
    @GameTest(template = EMPTY)
    public static void quickMovingServedMealAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, player -> {
            CookingPotBlockEntity pot = cookTomatoSauce(helper, BLOCK, true);
            Station station = new Station(helper, BLOCK);

            apply(station, player, new StationAction.Click(new StationAction.Target.Station(CookingPotStation.SERVED_SLOT), 0, StationAction.ClickKind.QUICK_MOVE));

            checkAllMinQuality(received(helper, player, tomatoSauce()), Quality.GOLD, "Served tomato sauce");
            check(pot.getInventory().getStackInSlot(CookingPotBlockEntity.OUTPUT_SLOT).isEmpty(), "The served meal is still in the pot");
            check(TestUtils.getQueueSize(pot) == 0, "The stored cooking entry was not used");
        });
    }

    /** Picking up the fermented result from the served slot of the jar station (Vintage Delight) */
    @GameTest(template = EMPTY)
    public static void takingFromFermentingJarAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);
        requireMod(VINTAGE_DELIGHT);

        runWithPlayer(helper, player -> {
            FermentingJarBlockEntity jar = fermentJar(helper, BLOCK);
            Item result = jarOutput(jar).getItem();
            Station station = new Station(helper, BLOCK, KegStation.JAR_TYPE, KegLogic::new);

            apply(station, player, new StationAction.Click(new StationAction.Target.Station(KegStation.SERVED_SLOT), 0, StationAction.ClickKind.PICKUP));

            check(player.inventoryMenu.getCarried().is(result), "The fermented result was not taken - carried [" + player.inventoryMenu.getCarried() + "]");
            checkMinQuality(player.inventoryMenu.getCarried(), Quality.GOLD, "Fermented result");
            check(TestUtils.getQueueSize(jar) == 0, "The stored cooking entry was not used");
        });
    }

    /** Shift-clicking the fermented result of the jar station moves it into the inventory */
    @GameTest(template = EMPTY)
    public static void quickMovingFromFermentingJarAppliesQuality(final GameTestHelper helper) {
        requireMod(MODID);
        requireMod(VINTAGE_DELIGHT);

        runWithPlayer(helper, player -> {
            FermentingJarBlockEntity jar = fermentJar(helper, BLOCK);
            Item result = jarOutput(jar).getItem();
            Station station = new Station(helper, BLOCK, KegStation.JAR_TYPE, KegLogic::new);

            apply(station, player, new StationAction.Click(new StationAction.Target.Station(KegStation.SERVED_SLOT), 0, StationAction.ClickKind.QUICK_MOVE));

            checkAllMinQuality(received(helper, player, result), Quality.GOLD, "Fermented result");
            check(jarOutput(jar).isEmpty(), "The fermented result is still in the jar");
            check(TestUtils.getQueueSize(jar) == 0, "The stored cooking entry was not used");
        });
    }

    private static ItemStack jarOutput(final FermentingJarBlockEntity jar) {
        return getInventory(jar).getStackInSlot(FermentingJarBlockEntity.FIRST_OUTPUT_SLOT);
    }

    /** Applies the action the same way as the server does when it receives it from the client */
    private static void apply(final Station station, final ServerPlayer player, final StationAction action) {
        check(ActionHandler.apply(station, station.logic(), player, action), "The station action [" + action + "] was not accepted");
    }

    /** A cooking pot station - the logic binds the station slots to the inventory of the pot */
    private static class Station implements StationContext {
        private final Level level;
        private final BlockPos position;
        private final StationState state;
        private final StationLogic logic;

        private final StationType type;

        private Station(final GameTestHelper helper, final BlockPos relative) {
            this(helper, relative, CookingPotStation.TYPE, PotLogic::new);
        }

        private Station(final GameTestHelper helper, final BlockPos relative, final StationType type, final Function<StationContext, StationLogic> logic) {
            this.type = type;
            level = helper.getLevel();
            position = helper.absolutePos(relative);
            state = new StationState(type.schema());
            this.logic = logic.apply(this);
        }

        public StationLogic logic() {
            return logic;
        }

        @Override
        public StationType type() {
            return type;
        }

        @Override
        public Level level() {
            return level;
        }

        @Override
        public BlockPos pos() {
            return position;
        }

        @Override
        public BlockState blockState() {
            return level.getBlockState(position);
        }

        @Override
        public Direction facing() {
            return Direction.NORTH;
        }

        @Override
        public StationState state() {
            return state;
        }

        @Override
        public Collection<? extends Player> users() {
            return List.of();
        }

        @Override
        public void effect(final ResourceLocation effect, final String node, final CompoundTag data) {
            // Visual effects are not relevant
        }
    }
}
