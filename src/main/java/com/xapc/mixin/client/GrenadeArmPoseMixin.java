package com.xapc.mixin.client;

import com.xapc.utils.GrenadesAbstractClass;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class GrenadeArmPoseMixin {

    @Inject(method = "setupAnim", at = @At("HEAD"))
    private void xapc$forceEmptyArmPoseForGrenade(HumanoidRenderState state, CallbackInfo ci) {
        ItemStack rightItem = state.getUseItemStackForArm(HumanoidArm.RIGHT);
        if (rightItem != null && rightItem.getItem() instanceof GrenadesAbstractClass) {
            System.out.println("[grenade-armpose] forcing EMPTY, was=" + state.rightArmPose);
            state.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        }

        ItemStack leftItem = state.getUseItemStackForArm(HumanoidArm.LEFT);
        if (leftItem != null && leftItem.getItem() instanceof GrenadesAbstractClass) {
            state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        }
    }
}