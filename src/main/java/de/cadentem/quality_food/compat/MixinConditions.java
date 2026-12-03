package de.cadentem.quality_food.compat;

import net.minecraftforge.fml.loading.LoadingModList;

/** Must not reference any game classes since it's used while mixins are being initialized */
public class MixinConditions {
    /**
     * Mixins in a sub-package (e.g. 'farmersdelight.CookingPotBlockEntityMixin') are only applied if the mod with that id is loaded
     * @param mixinName The name relative to the mixin package (e.g. 'farmersdelight.CookingPotBlockEntityMixin' or 'client.GuiGraphicsMixin')
     */
    public static boolean shouldApply(final String mixinName) {
        String[] elements = mixinName.replace("client.", "").split("\\.");

        if (elements.length == 2) {
            return LoadingModList.get().getModFileById(elements[0]) != null;
        }

        return true;
    }
}
