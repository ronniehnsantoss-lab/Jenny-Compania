package com.henrique.jennycompanion;

import com.henrique.jennycompanion.chat.JennyChatHandler;
import com.henrique.jennycompanion.entity.JennyEntity;
import com.henrique.jennycompanion.registry.ModEntities;
import com.henrique.jennycompanion.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import software.bernie.geckolib.GeckoLib;

@Mod(JennyCompanionMod.MOD_ID)
public class JennyCompanionMod {

    public static final String MOD_ID = "jennycompanion";

    public JennyCompanionMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        GeckoLib.initialize();
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);

        modBus.addListener(this::registrarAtributos);
        modBus.addListener(this::preencherAbasCriativas);
        MinecraftForge.EVENT_BUS.register(new JennyChatHandler());
    }

    private void registrarAtributos(EntityAttributeCreationEvent event) {
        event.put(ModEntities.JENNY.get(), JennyEntity.createAttributes().build());
    }

    private void preencherAbasCriativas(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.JENNY_SPAWN_EGG);
        }
    }
}
