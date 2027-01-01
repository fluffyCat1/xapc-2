package com.xapc.client.render;

import com.geckolib.renderer.GeoEntityRenderer;
import com.xapc.entity.CharacterEntity;
import com.xapc.entity.GenericGrenadeEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class CharacterRenderer extends GeoEntityRenderer<CharacterEntity, EntityRenderState> {
    public CharacterRenderer(EntityRendererProvider.Context context) {
        super(context, new CharacterGeoModel());
        this.shadowRadius = 0.15F;
    }
}

