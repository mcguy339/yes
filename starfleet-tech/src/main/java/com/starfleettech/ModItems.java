package com.starfleettech;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, StarfleetTech.MOD_ID);

    public static final RegistryObject<Item> TRICORDER =
            ITEMS.register("tricorder", () -> new TricorderItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> PHASER =
            ITEMS.register("phaser", () -> new PhaserItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> PDA =
            ITEMS.register("pda", () -> new PdaItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> DILITHIUM_CRYSTAL =
            ITEMS.register("dilithium_crystal", () -> new Item(new Item.Properties()));
}
