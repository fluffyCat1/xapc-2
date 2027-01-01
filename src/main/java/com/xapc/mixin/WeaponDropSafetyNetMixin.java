package com.xapc.mixin;

import com.xapc.utils.GrenadesAbstractClass;
import com.xapc.utils.MeleeWeaponsAbstractClass;
import com.xapc.utils.WeaponsAbstractClass;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class WeaponDropSafetyNetMixin {

    @Inject(
            method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true
    )
    private void xapc$returnWeaponInsteadOfDrop(ItemStack itemStack, boolean randomly, boolean thrownFromHand, CallbackInfoReturnable<ItemEntity> cir) {
        boolean isLockedItem = itemStack.getItem() instanceof WeaponsAbstractClass
                || itemStack.getItem() instanceof MeleeWeaponsAbstractClass
                || itemStack.getItem() instanceof GrenadesAbstractClass;


        if (!isLockedItem) return;

        LivingEntity self = (LivingEntity)(Object)this;
        if (!(self instanceof Player player)) {
            return;
        }
        if (player.isCreative()) {
            return;
        }

        boolean added = player.getInventory().add(itemStack);

        if (added) {
            cir.setReturnValue(null);
        }
    }
}