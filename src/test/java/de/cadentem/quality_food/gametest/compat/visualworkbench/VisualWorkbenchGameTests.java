package de.cadentem.quality_food.gametest.compat.visualworkbench;

import de.cadentem.quality_food.QualityFood;
import de.cadentem.quality_food.core.crafting.CraftingQuality;
import de.cadentem.quality_food.gametest.TestQuality;
import fuzs.visualworkbench.handler.BlockConversionHandler;
import fuzs.visualworkbench.world.inventory.VisualCraftingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.concurrent.atomic.AtomicReference;

import static de.cadentem.quality_food.gametest.TestUtils.EMPTY;
import static de.cadentem.quality_food.gametest.TestUtils.check;
import static de.cadentem.quality_food.gametest.TestUtils.checkMinQuality;
import static de.cadentem.quality_food.gametest.TestUtils.runWithPlayer;
import static de.cadentem.quality_food.gametest.TestUtils.withQuality;
import static de.cadentem.quality_food.gametest.compat.CompatTestUtils.requireMod;

/**
 * Visual Workbench - the crafting table stores its grid in a block entity which is shared between players <br>
 * Its menu extends the vanilla crafting menu (meaning no mod specific mixin is needed)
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
            // Visual Workbench replaces crafting tables with its own block (which has the block entity)
            helper.setBlock(TABLE, BlockConversionHandler.convertFromVanillaBlock(Blocks.CRAFTING_TABLE.defaultBlockState()));

            // Fake players cannot open menus - the menu is created the same way as when the table is used
            MenuProvider provider = helper.getBlockState(TABLE).getMenuProvider(helper.getLevel(), helper.absolutePos(TABLE));
            check(provider != null, "The crafting table has no menu provider");

            AbstractContainerMenu menu = provider.createMenu(1, player.getInventory(), player);
            check(menu != null, "The crafting table did not create a menu");
            player.containerMenu = menu;
            check(menu instanceof VisualCraftingMenu, "The crafting table menu is not the one of Visual Workbench but [" + menu.getClass().getName() + "]");

            AtomicReference<ItemStack> preview = new AtomicReference<>();

            steps.then(() -> {
                for (int slot = 1; slot <= 3; slot++) {
                    menu.getSlot(slot).set(withQuality(Items.WHEAT, 1, TestQuality.GOLD));
                }
            });

            steps.then(() -> {
                preview.set(menu.getSlot(0).getItem().copy());
                check(preview.get().is(Items.BREAD), "Expected bread as preview but was [" + preview.get() + "]");
                checkMinQuality(preview.get(), TestQuality.GOLD, "Preview");

                long craftCount = CraftingQuality.getCraftCount(player);
                menu.clicked(0, 0, ClickType.PICKUP, player);

                check(ItemStack.isSameItemSameComponents(menu.getCarried(), preview.get()), "Taken result [" + menu.getCarried().getComponentsPatch() + "] differs from the preview [" + preview.get().getComponentsPatch() + "]");
                check(CraftingQuality.getCraftCount(player) == craftCount + 1, "Counter did not advance");

                menu.setCarried(ItemStack.EMPTY);
                player.closeContainer();
            });
        });
    }
}
