package de.cadentem.quality_food.mixin.tooltipoverhaul;

import de.cadentem.quality_food.util.OverlayUtils;
import de.cadentem.quality_food.util.QualityUtils;
import dev.xylonity.tooltipoverhaul.client.render.TooltipContext;
import dev.xylonity.tooltipoverhaul.client.util.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tooltip Overhaul renders the item of the tooltip (icon and preview) directly through the item renderer <br>
 * Meaning the quality icon (see {@link de.cadentem.quality_food.mixin.client.GuiGraphicsMixin}) has to be rendered here as well
 */
@Mixin(value = RenderUtils.class, remap = false)
public abstract class RenderUtilsMixin {
    @Inject(method = "renderItem", at = @At("TAIL"))
    private static void quality_food$renderIcon(final TooltipContext context, @Nullable final LivingEntity entity, @Nullable final Level level, final ItemStack stack, int seed, final CallbackInfo callback) {
        if (!QualityUtils.hasQuality(stack) || OverlayUtils.isOverlay(stack)) {
            return;
        }

        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, level, entity, seed);

        // The item is rendered in 3D (and may rotate) - a too high offset would separate the icon from the item
        float offset = 3 + (model.isGui3d() ? 7 : 0);

        context.getPose().pushPose();
        context.getPose().translate(0, 0, offset);
        RenderUtils.renderItem(context, entity, level, OverlayUtils.getOverlay(stack), seed);
        context.getPose().popPose();
    }
}
