package com.xapc.client.sound;

import com.xapc.sound.ModSounds; // подставь свой реальный класс с зарегистрированными звуками
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;

public class AirLoopSoundInstance extends AbstractTickableSoundInstance {

    private final LocalPlayer player;
    private boolean stopped = false;

    public AirLoopSoundInstance(LocalPlayer player) {
        super(ModSounds.AIR_CHELEST, SoundSource.PLAYERS, player.getRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 1.0f;
        this.pitch = 1.0f;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    @Override
    public void tick() {
        if (!player.isAlive() || player.onGround()) {
            this.stopped = true;
            return;
        }
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    @Override
    public boolean isStopped() {
        return stopped;
    }

    public void forceStop() {
        this.stopped = true;
    }
}