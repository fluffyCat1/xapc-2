package com.xapc.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.FadeType;

/** Плавный переход всех костей. Обороты body на 360° не прокручиваются назад. */
public class ArmFadeModifier extends AbstractFadeModifier {
    private static final float FULL_TURN = (float) (Math.PI * 2);

    private float usedAlpha;

    public ArmFadeModifier(int length) {
        super(length);
    }

    @Override
    public void get3DTransform(PlayerAnimBone bone) {
        if (!"body".equals(bone.name) || transitionAnimation == null) {
            super.get3DTransform(bone);
            return;
        }

        // старая поза body: после кувырка там 360°, а это то же самое, что 0°
        PlayerAnimBone old = new PlayerAnimBone(bone);
        transitionAnimation.get3DTransform(old);

        usedAlpha = -1.0F;
        super.get3DTransform(bone);
        if (usedAlpha < 0.0F) return; // переход уже закончился

        float weight = 1.0F - usedAlpha;
        bone.rotation.x += fullTurns(old.rotation.x) * weight;
        bone.rotation.y += fullTurns(old.rotation.y) * weight;
        bone.rotation.z += fullTurns(old.rotation.z) * weight;
    }

    // поправка, убирающая целые обороты из угла
    private static float fullTurns(float angle) {
        return -Math.round(angle / FULL_TURN) * FULL_TURN;
    }

    @Override
    protected float getAlpha(String boneName, float progress) {
        usedAlpha = (float) (0.5 - 0.5 * Math.cos(Math.PI * progress)); // мягкий старт и конец
        return usedAlpha;
    }

    @Override
    protected FadeType getFadeType() {
        return FadeType.FADE_IN;
    }
}
