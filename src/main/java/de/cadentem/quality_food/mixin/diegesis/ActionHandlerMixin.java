package de.cadentem.quality_food.mixin.diegesis;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import com.pockyl.diegesis.impl.action.ActionHandler;
import com.pockyl.diegesis.impl.action.StationAction;
import de.cadentem.quality_food.core.context.InteractionContext;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Diegesis turns menus into in-world stations (e.g. 'Hands-On Delight') - their actions are not handled through menu slots <br>
 * Actions on a station are treated as an interaction with its block (items the player receives get the stored cooking quality, see {@link InteractionContext})
 */
@Mixin(value = ActionHandler.class, remap = false)
public abstract class ActionHandlerMixin {
    @WrapMethod(method = "apply")
    private static boolean quality_food$trackInteraction(final StationContext station, final StationLogic logic, final Player player, final StationAction action, final Operation<Boolean> original) {
        if (station.heldHand().isPresent()) {
            // Stations held in the hand have no block
            return original.call(station, logic, player, action);
        }

        return InteractionContext.withBlock(player, station.level(), station.pos(), () -> original.call(station, logic, player, action));
    }
}
