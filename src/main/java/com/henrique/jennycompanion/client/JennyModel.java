package com.henrique.jennycompanion.client;

import com.henrique.jennycompanion.JennyCompanionMod;
import com.henrique.jennycompanion.entity.JennyEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class JennyModel extends GeoModel<JennyEntity> {

    @Override
    public ResourceLocation getModelResource(JennyEntity animatable) {
        return new ResourceLocation(JennyCompanionMod.MOD_ID, "geo/jenny.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(JennyEntity animatable) {
        return new ResourceLocation(JennyCompanionMod.MOD_ID, "textures/entity/jenny.png");
    }

    @Override
    public ResourceLocation getAnimationResource(JennyEntity animatable) {
        return new ResourceLocation(JennyCompanionMod.MOD_ID, "animations/jenny.animation.json");
    }

    @Override
    public void setCustomAnimations(JennyEntity animatable, long instanceId, AnimationState<JennyEntity> state) {
        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            EntityModelData dados = state.getData(DataTickets.ENTITY_MODEL_DATA);
            head.setRotX(dados.headPitch() * Mth.DEG_TO_RAD);
            head.setRotY(dados.netHeadYaw() * Mth.DEG_TO_RAD);
        }
    }
}
