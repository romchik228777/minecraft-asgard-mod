package com.romchik228777.asgard;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SecretLocationManager {
    private static final int SECRET_X = 1000;
    private static final int SECRET_Z = 1000;
    private static final int SECRET_TOP_Y = 100;

    private SecretLocationManager() {
    }

    public static void teleport(ServerPlayer player) {
        ServerLevel level = player.getServer().getLevel(Level.OVERWORLD);
        SecretLocationData data = SecretLocationData.get(level);
        if (!data.isBuilt()) {
            buildSecretLocation(level);
            data.setBuilt(true);
        }
        if (!data.isFlaskSpawned()) {
            spawnGreenFlask(level);
            data.setFlaskSpawned(true);
        }

        player.teleportTo(level, SECRET_X + 0.5, SECRET_TOP_Y + 1, SECRET_Z + 8.5, 180.0F, 0.0F);
        player.fallDistance = 0.0F;
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.secret_location"), false);
    }

    private static void buildSecretLocation(ServerLevel level) {
        for (int x = -6; x <= 6; x++) {
            for (int z = -10; z <= 10; z++) {
                for (int y = 89; y <= 106; y++) {
                    level.setBlock(new BlockPos(SECRET_X + x, y, SECRET_Z + z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        for (int i = 0; i <= 10; i++) {
            int y = SECRET_TOP_Y - i;
            int z = SECRET_Z + 8 - i;
            for (int x = -2; x <= 2; x++) {
                level.setBlock(new BlockPos(SECRET_X + x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(new BlockPos(SECRET_X + x, y + dy, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            for (int x : new int[]{-3, 3}) {
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(new BlockPos(SECRET_X + x, y + dy, z), Blocks.OBSIDIAN.defaultBlockState(), 2);
                }
            }
        }

        for (int x = -5; x <= 5; x++) {
            for (int z = SECRET_Z - 8; z <= SECRET_Z - 2; z++) {
                level.setBlock(new BlockPos(SECRET_X + x, 90, z), Blocks.OBSIDIAN.defaultBlockState(), 2);
                for (int y = 91; y <= 96; y++) {
                    level.setBlock(new BlockPos(SECRET_X + x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(SECRET_X + x, 97, z), Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
            }
        }

        for (int y = 91; y <= 96; y++) {
            for (int x = -5; x <= 5; x++) {
                BlockState backState = x % 4 == 0 && y == 94
                        ? Blocks.EMERALD_BLOCK.defaultBlockState()
                        : Blocks.OBSIDIAN.defaultBlockState();
                level.setBlock(new BlockPos(SECRET_X + x, y, SECRET_Z - 8), backState, 2);
                if (x < -2 || x > 2 || y > 94) {
                    level.setBlock(new BlockPos(SECRET_X + x, y, SECRET_Z - 2), Blocks.OBSIDIAN.defaultBlockState(), 2);
                }
            }
            for (int z = SECRET_Z - 7; z <= SECRET_Z - 3; z++) {
                level.setBlock(new BlockPos(SECRET_X - 5, y, z), Blocks.OBSIDIAN.defaultBlockState(), 2);
                level.setBlock(new BlockPos(SECRET_X + 5, y, z), Blocks.OBSIDIAN.defaultBlockState(), 2);
            }
        }

        level.setBlock(new BlockPos(SECRET_X, 97, SECRET_Z - 5), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(new BlockPos(SECRET_X, 91, SECRET_Z - 5), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(new BlockPos(SECRET_X, 92, SECRET_Z - 5), Blocks.EMERALD_BLOCK.defaultBlockState(), 2);
    }

    private static void spawnGreenFlask(ServerLevel level) {
        ItemEntity flask = new ItemEntity(level, SECRET_X + 0.5, 93.0, SECRET_Z - 5.5,
                new ItemStack(ModItems.GREEN_FLASK.get()));
        flask.setUnlimitedLifetime();
        level.addFreshEntity(flask);
    }
}
