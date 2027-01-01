package com.xapc.registry;

import com.xapc.Xapc;
import com.xapc.entity.CharacterEntity;
import com.xapc.entity.GenericGrenadeEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    public static final EntityType<GenericGrenadeEntity> GENERIC_GRENADE = register(
            "generic_grenade",
            EntityType.Builder.<GenericGrenadeEntity>of(GenericGrenadeEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final EntityType<CharacterEntity> CHARACTER = register(
            "character",
            EntityType.Builder.<CharacterEntity>of(CharacterEntity::new, MobCategory.MISC)
                    .sized(0.6F, 2.2F) // подгони под реальные размеры модели
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    private static <T extends Entity> EntityType<T> register(String path, EntityType.Builder<T> builder) {
        Identifier id = Identifier.fromNamespaceAndPath(Xapc.MOD_ID, path);
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(key));
    }

    public static void init() {}
}