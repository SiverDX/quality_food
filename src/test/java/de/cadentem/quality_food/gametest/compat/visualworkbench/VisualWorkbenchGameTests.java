package de.cadentem.quality_food.gametest.compat.visualworkbench;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.core.crafting.CraftingQuality;
import fuzs.visualworkbench.world.inventory.ForwardingCraftingContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicReference;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.useOn;

/**
 * Visual Workbench - the crafting table stores its grid in a block entity which is shared between players <br>
 * Each player menu wraps it in a {@link ForwardingCraftingContainer} (see the mixin in 'mixin/visualworkbench')
 */
@GameTestHolder(QualityFood.MODID)
@PrefixGameTestTemplate(false)
public class VisualWorkbenchGameTests {
    private static final String MODID = "visualworkbench";
    private static final BlockPos TABLE = new BlockPos(2, 1, 2);

    /** Opening the crafting table (as a player) shows the rolled quality in the result slot and keeps it when taken */
    @GameTest(template = EMPTY)
    public static void craftingTableShowsQuality(final GameTestHelper helper) {
        requireMod(MODID);

        runWithPlayer(helper, (player, steps) -> {
            helper.setBlock(TABLE, Blocks.CRAFTING_TABLE);
            useOn(helper, player, TABLE, ItemStack.EMPTY);

            AbstractContainerMenu menu = player.containerMenu;
            check(menu != player.inventoryMenu, "The crafting table was not opened");
            check(menu.getSlot(1).container instanceof ForwardingCraftingContainer, "The crafting container is not the one of Visual Workbench but [" + menu.getSlot(1).container.getClass().getName() + "]");

            AtomicReference<ItemStack> preview = new AtomicReference<>();

            steps.then(() -> {
                for (int slot = 1; slot <= 3; slot++) {
                    menu.getSlot(slot).set(withQuality(Items.WHEAT, 1, Quality.GOLD));
                }
            });

            steps.then(() -> {
                preview.set(menu.getSlot(0).getItem().copy());
                check(preview.get().is(Items.BREAD), "Expected bread as preview but was [" + preview.get() + "]");
                checkMinQuality(preview.get(), Quality.GOLD, "Preview");

                long craftCount = CraftingQuality.getCraftCount(player);
                menu.clicked(0, 0, ClickType.PICKUP, player);

                check(ItemStack.isSameItemSameTags(menu.getCarried(), preview.get()), "Taken result [" + menu.getCarried().getTag() + "] differs from the preview [" + preview.get().getTag() + "]");
                check(CraftingQuality.getCraftCount(player) == craftCount + 1, "Counter did not advance");

                menu.setCarried(ItemStack.EMPTY);
                player.closeContainer();
            });
        });
    }
}
