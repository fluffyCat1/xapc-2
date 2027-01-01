package com.xapc.client;

import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.enums.FadeType;

import java.util.Set;

/** Плавный переход для рук, головы и торса. body и ноги не смешиваются (иначе перекат крутится назад). */
public class ArmFadeModifier extends AbstractFadeModifier {
    private static final Set<String> SMOOTH_BONES =
            Set.of("right_arm", "left_arm", "right_item", "left_item", "aim_pivot",
                    "head", "torso");

    // true: body и ноги до конца перехода доигрывает старую анимацию, false: сразу берёт новую
    private final boolean holdBody;

    public ArmFadeModifier(int length, boolean holdBody) {
        super(length);
        this.holdBody = holdBody;
    }

    @Override
    protected float getAlpha(String boneName, float progress) {
        if (SMOOTH_BONES.contains(boneName)) {
            return (float) (0.5 - 0.5 * Math.cos(Math.PI * progress)); // мягкий старт и конец
        }
        return holdBody ? 0.0F : 1.0F;
    }

    @Override
    protected FadeType getFadeType() {
        return FadeType.FADE_IN;
    }
}
