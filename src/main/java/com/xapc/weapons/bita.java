package com.xapc.weapons;

import com.xapc.combat.HitscanSettings;
import com.xapc.sound.ModSounds;
import com.xapc.utils.MeleeWeaponsAbstractClass;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Бита. Обычный удар (attack) -> при повторном клике в окно комбо -> добивающий (attack2),
 * который бьёт сильнее.
 *
 * ВАЖНО: подставь свои реальные объекты под TODO ниже —
 * я не видел твой звуковой реестр (ModSounds/SoundEvents) и точный конструктор HitscanSettings,
 * поэтому тут заглушки под их сигнатуры, тебе нужно поправить импорты/вызовы под фактический API.
 */
public class bita extends MeleeWeaponsAbstractClass {

    // TODO: замени на реальные SoundEvent из своего реестра звуков (ModSounds.BITA_SWING и т.д.)
    private static final SoundEvent SWING_SOUND = ModSounds.HIT_MELEE;
    private static final SoundEvent HIT_SOUND = ModSounds.HITSOUND;

    private static final HitscanSettings HITSCAN_SETTINGS = HitscanSettings.builder()
            .range(2.5D)
            .raySize(0.5F)
            .damage(4.0F) // не используется напрямую (урон бьём через getMeleeDamage/getComboMeleeDamage), но задаём для консистентности
            .hitSound(HIT_SOUND)
            .build();

    public bita(Properties properties) {
        super(properties);
    }

    @Override
    public SoundEvent getSwingSound() {
        return SWING_SOUND;
    }

    @Override
    public SoundEvent getHitSound() {
        return HIT_SOUND;
    }

    @Override
    public float getSwingVolume() {
        return 1.0F;
    }

    @Override
    public float getSwingPitch() {
        return 1.0F;
    }

    @Override
    public float getMeleeDamage() {
        return 30.0F; // обычный удар
    }

    @Override
    public float getComboMeleeDamage() {
        return 30.5F; // добивающий удар комбо (attack2) бьёт сильнее
    }

    @Override
    public HitscanSettings getHitscanSettings() {
        return HITSCAN_SETTINGS;
    }

    @Override
    public double getKnockbackStrength() {
        return 0.8D;
    }

    @Override
    public int equipAnimationDurationTick() {
        return 10; // 0.5s * 20 tps, длина "equip" в JSON
    }

    @Override
    public int attackAnimationDurationTick() {
        return 10; // 0.5s * 20 tps, длина "attack" в JSON
    }

    @Override
    public int attack2AnimationDurationTick() {
        return 10; // 0.5s * 20 tps, длина "attack2" в JSON
    }

    @Override
    public int attackWindupTicks() {
        // "attack" резко замахивается на 0.1667-0.25s -> удар регистрируем в этой точке
        return 4;
    }

    @Override
    public int attack2WindupTicks() {
        // "attack2" замах чуть шире (0.1667-0.3333s), финальная фаза удара позже
        return 5;
    }

    @Override
    public int comboWindowTicks() {
        // окно комбо должно перекрывать длительность attack + небольшой запас на реакцию игрока
        return attackAnimationDurationTick() + 6;
    }

    @Override
    public Identifier getEquipAnimationId() {
        return Identifier.fromNamespaceAndPath("xapc", "bita_equip");
    }

    @Override
    public Identifier getIdleAnimationId() {
        return Identifier.fromNamespaceAndPath("xapc", "bita_idle");
    }

    @Override
    public Identifier getAttackAnimationId() {
        return Identifier.fromNamespaceAndPath("xapc", "bita_attack");
    }

    @Override
    public Identifier getAttack2AnimationId() {
        return Identifier.fromNamespaceAndPath("xapc", "bita_attack");
    }
}
