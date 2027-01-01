package com.xapc.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
public class FoodDataNoHungerMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void xapc$cancelHungerTick(ServerPlayer player, CallbackInfo ci) {
        ci.cancel();
    }
}