package com.romchik228777.asgard;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AsgardMod.MOD_ID);
    public static final RegistryObject<Item> MJOLNIR = ITEMS.register("mjolnir",
            () -> new MjolnirItem(ModBlocks.MJOLNIR_BLOCK.get()));
    public static final RegistryObject<Item> STORM_BREAKER = ITEMS.register("gromsekira",
            () -> new GromsekiraItem(ModBlocks.STORM_BREAKER_BLOCK.get()));
    public static final RegistryObject<Item> THOR_HELMET = ITEMS.register("thor_helmet",
            () -> new ArmorItem(ThorArmorMaterial.THOR, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> THOR_CHESTPLATE = ITEMS.register("thor_chestplate",
            () -> new ArmorItem(ThorArmorMaterial.THOR, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> THOR_LEGGINGS = ITEMS.register("thor_leggings",
            () -> new ArmorItem(ThorArmorMaterial.THOR, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> THOR_BOOTS = ITEMS.register("thor_boots",
            () -> new ArmorItem(ThorArmorMaterial.THOR, ArmorItem.Type.BOOTS, new Item.Properties()));
    public static final RegistryObject<Item> GREEN_FLASK = ITEMS.register("green_flask",
            () -> new GreenFlaskItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
