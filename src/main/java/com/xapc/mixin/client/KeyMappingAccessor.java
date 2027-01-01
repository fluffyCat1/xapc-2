package com.xapc.mixin.client;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    /** Реальное состояние клавиши, даже если isDown() для игры возвращает false. */
    @Accessor("isDown")
    boolean xapc$isPhysicallyDown();
}
