package com.xapc.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.enums.FadeType;

import java.util.Set;

/** Плавный переход только для рук. Тело, голова и ноги не смешиваются (иначе перекат крутится назад). */
public class ArmFadeModifier extends AbstractFadeModifier {
    private static final Set<String> ARM_BONES =
            Set.of("right_arm", "left_arm", "right_item", "left_item", "aim_pivot");

    // true: тело до конца перехода доигрывает старую анимацию, false: сразу берёт новую
    private final boolean holdBody;

    public ArmFadeModifier(int length, boolean holdBody) {
        super(length);
        this.holdBody = holdBody;
    }

    @Override
    protected float getAlpha(String boneName, float progress) {
        if (ARM_BONES.contains(boneName)) {
            return (float) (0.5 - 0.5 * Math.cos(Math.PI * progress)); // мягкий старт и конец
        }
        return holdBody ? 0.0F : 1.0F;
    }

    @Override
    protected FadeType getFadeType() {
        return FadeType.FADE_IN;
    }
}
