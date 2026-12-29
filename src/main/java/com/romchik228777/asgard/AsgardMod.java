package com.romchik228777.asgard;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(AsgardMod.MOD_ID)
public final class AsgardMod {
    public static final String MOD_ID = "minecraft_asgard";

    public AsgardMod() {
        ModBlocks.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModItems.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(AsgardEvents.class);
    }
}
