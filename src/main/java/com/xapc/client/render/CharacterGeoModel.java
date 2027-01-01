package com.xapc.client.render;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.xapc.entity.CharacterEntity;
import net.minecraft.resources.Identifier;

public class CharacterGeoModel extends GeoModel<CharacterEntity> {

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath("xapc", "entity/character");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath("xapc", "textures/entity/character.png");
    }

    @Override
    public Identifier getAnimationResource(CharacterEntity animatable) {
        return Identifier.fromNamespaceAndPath("xapc", "entity/character");
    }
}