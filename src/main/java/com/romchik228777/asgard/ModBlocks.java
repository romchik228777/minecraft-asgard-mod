package com.romchik228777.asgard;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AsgardMod.MOD_ID);
    public static final RegistryObject<Block> MJOLNIR_BLOCK = BLOCKS.register("mjolnir",
            () -> new Block(BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.METAL)));
    public static final RegistryObject<Block> STORM_BREAKER_BLOCK = BLOCKS.register("gromsekira",
            () -> new Block(BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.METAL)));
    public static final RegistryObject<Block> SECRET_PORTAL_BLOCK = BLOCKS.register("secret_portal",
            () -> new SecretPortalBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.GLASS)));

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
