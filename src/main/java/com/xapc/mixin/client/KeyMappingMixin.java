package com.xapc.mixin.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyMapping.class)
public class KeyMappingMixin {

    // Ссылаемся на приватное финальное поле name из оригинального класса KeyMapping
    @Shadow
    private String name;

    @Inject(method = "getTranslatedKeyMessage", at = @At("HEAD"), cancellable = true)
    private void onGetTranslatedKeyMessage(CallbackInfoReturnable<Component> cir) {
        // Проверяем идентификатор клавиши спринта по её названию в реестре игры
        if ("key.sprint".equals(this.name)) {

            // Возвращаем любой кастомный текст (например, красный "ОТКЛЮЧЕНО")
            cir.setReturnValue(Component.literal("§cИДИ НАХУЙ"));

            // Отменяем дальнейшее выполнение метода, чтобы игра не перезаписала значение
            cir.cancel();
        }
    }

    // клавиша приседания теперь делает перекат, поэтому игра не должна видеть её нажатой
    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void xapc$noSneak(CallbackInfoReturnable<Boolean> cir) {
        if (!"key.sneak".equals(this.name)) return;

        LocalPlayer player = Minecraft.getInstance().player;
        // в полёте и на транспорте Shift работает как обычно (спуск и высадка)
        if (player != null && !player.isSpectator() && !player.getAbilities().flying && !player.isPassenger()) {
            cir.setReturnValue(false);
        }
    }
}
