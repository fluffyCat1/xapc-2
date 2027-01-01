package com.xapc.mixin;

import com.xapc.utils.GrenadesAbstractClass;
import com.xapc.utils.MeleeWeaponsAbstractClass;
import com.xapc.utils.WeaponClickContext;
import com.xapc.utils.WeaponsAbstractClass;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public class WeaponSlotLockMixin {

    private static boolean xapc$isLockedItem(ItemStack stack) {
        return stack.getItem() instanceof WeaponsAbstractClass
                || stack.getItem() instanceof MeleeWeaponsAbstractClass
                || stack.getItem() instanceof GrenadesAbstractClass;
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void xapc$blockPickup(Player player, CallbackInfoReturnable<Boolean> cir) {
        Slot self = (Slot)(Object)this;
        if (!player.isCreative() && xapc$isLockedItem(self.getItem())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void xapc$blockPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Player player = WeaponClickContext.CURRENT_PLAYER.get();
        if (player != null && player.isCreative()) return;
        if (xapc$isLockedItem(stack)) {
            cir.setReturnValue(false);
        }
    }
}