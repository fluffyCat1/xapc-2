package com.xapc.mixin.client;

import com.xapc.combat.ShoulderView;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private Entity entity;

    @Shadow
    protected abstract void move(float forwards, float up, float left);

    // ванильная камера стоит в 4 блоках, подвигаем ближе
    @ModifyArg(method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0),
            index = 0)
    private float xapc$closerCamera(float backwards) {
        return Math.max(backwards, -ShoulderView.DISTANCE);
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void xapc$shoulderOffset(float partialTicks, CallbackInfo ci) {
        if (entity == null || Minecraft.getInstance().options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            return;
        }

        Vec3 from = ((Camera) (Object) this).position();
        Vec3 offset = ShoulderView.offset(entity.getViewYRot(partialTicks), entity.getViewXRot(partialTicks));

        // чтобы камера не заезжала в стену
        double scale = 1.0;
        HitResult hit = entity.level().clip(new ClipContext(from, from.add(offset.scale(1.2)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (hit.getType() != HitResult.Type.MISS) {
            scale = Math.min(1.0, from.distanceTo(hit.getLocation()) / (offset.length() * 1.2));
        }

        move(0.0F, (float) (ShoulderView.UP * scale), (float) (-ShoulderView.RIGHT * scale));
    }
}
