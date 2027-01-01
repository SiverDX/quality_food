package de.cadentem.quality_food.mixin.herbalbrews;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import de.cadentem.quality_food.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.satisfy.herbalbrews.core.blocks.entity.TeaKettleBlockEntity;
import net.satisfy.herbalbrews.core.recipe.TeaKettleRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Mixin(TeaKettleBlockEntity.class)
public abstract class TeaKettleBlockEntityMixin extends BlockEntity {
    public TeaKettleBlockEntityMixin(final BlockEntityType<?> type, final BlockPos position, final BlockState state) {
        super(type, position, state);
    }

    @Inject(method = "craft", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V", shift = At.Shift.BEFORE))
    private void quality_food$storeIngredients(final TeaKettleRecipe recipe, final CallbackInfo callback, @Local(name = "inputStack") final ItemStack input, @Share("ingredients") final LocalRef<List<ItemStack>> ingredients) {
        if (!Utils.isValidItem(input)) {
            return;
        }

        if (ingredients.get() == null) {
            ingredients.set(new ArrayList<>());
        }

        // The input is shrunk afterward (a copy is needed since a single item would result in an empty stack without quality)
        ingredients.get().add(input.copyWithCount(1));
    }

    @ModifyVariable(method = "craft", at = @At(value = "STORE"), name = "recipeOutput")
    private ItemStack quality_food$incrementQuality(final ItemStack recipeOutput, final TeaKettleRecipe recipe, @Share("ingredients") final LocalRef<List<ItemStack>> ingredients) {
        Utils.incrementQuality(this, Objects.requireNonNullElse(ingredients.get(), List.of()), recipe.getResultItem());
        ingredients.set(null);
        return recipeOutput;
    }


}
