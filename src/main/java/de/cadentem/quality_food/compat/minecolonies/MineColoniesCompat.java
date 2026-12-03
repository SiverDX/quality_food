package de.cadentem.quality_food.compat.minecolonies;

import com.minecolonies.api.inventory.container.ContainerCrafting;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Separate class to only load MineColonies classes if the mod is present */
public class MineColoniesCompat {
    /** The result is only displayed to teach the recipe - it should not carry any quality */
    public static boolean isRecipeTeachingMenu(final AbstractContainerMenu menu) {
        return menu instanceof ContainerCrafting;
    }
}
