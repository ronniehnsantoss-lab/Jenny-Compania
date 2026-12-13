package com.henrique.jennycompanion.registry;

import com.henrique.jennycompanion.JennyCompanionMod;
import com.henrique.jennycompanion.entity.JennyEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, JennyCompanionMod.MOD_ID);

    public static final RegistryObject<EntityType<JennyEntity>> JENNY = ENTITIES.register("jenny",
            () -> EntityType.Builder.of(JennyEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("jenny"));

    private ModEntities() {
    }
}
