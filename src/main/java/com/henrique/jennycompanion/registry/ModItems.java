package com.henrique.jennycompanion.registry;

import com.henrique.jennycompanion.JennyCompanionMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, JennyCompanionMod.MOD_ID);

    public static final RegistryObject<Item> JENNY_SPAWN_EGG = ITEMS.register("jenny_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.JENNY, 0xF2B5A0, 0xD94F8A, new Item.Properties()));

    private ModItems() {
    }
}
