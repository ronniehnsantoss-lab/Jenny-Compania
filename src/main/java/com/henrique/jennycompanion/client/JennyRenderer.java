package com.henrique.jennycompanion.client;

import com.henrique.jennycompanion.entity.JennyEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class JennyRenderer extends GeoEntityRenderer<JennyEntity> {

    public JennyRenderer(EntityRendererProvider.Context context) {
        super(context, new JennyModel());
        this.shadowRadius = 0.4F;
    }
}
