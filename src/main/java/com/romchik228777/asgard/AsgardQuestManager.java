package com.romchik228777.asgard;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

public final class AsgardQuestManager {
    public static final String STRANGE_NPC_TAG = AsgardMod.MOD_ID + ".strange_npc";
    public static final String ASGARD_ZOMBIE_TAG = AsgardMod.MOD_ID + ".asgard_zombie";
    public static final String ZOMBIE_OWNER_TAG = AsgardMod.MOD_ID + ".zombie_owner";

    private static final String TELEPORTED_TAG = AsgardMod.MOD_ID + ".teleported";
    private static final String ZONE_ENTERED_TAG = AsgardMod.MOD_ID + ".zone_entered";
    private static final String ZOMBIE_SPAWNED_TAG = AsgardMod.MOD_ID + ".zombie_spawned";
    private static final String REWARDED_TAG = AsgardMod.MOD_ID + ".rewarded";
    private static final int FLOOR_Y = 280;
    private static final int PLAYER_Y = 281;
    private static final int ROOM_MIN = -8;
    private static final int ROOM_MAX = 8;
    private static final int PALACE_MIN = -16;
    private static final int PALACE_MAX = 16;
    private static final int WALL_TOP = FLOOR_Y + 10;
    private static final int ROOF_Y = FLOOR_Y + 11;

    private AsgardQuestManager() {
    }

    public static boolean isStrangeNpc(Villager villager) {
        return villager.getPersistentData().getBoolean(STRANGE_NPC_TAG);
    }

    public static void markStrangeNpc(Villager villager) {
        villager.getPersistentData().putBoolean(STRANGE_NPC_TAG, true);
        villager.setCustomName(null);
        villager.setCustomNameVisible(false);
        villager.setNoAi(true);
        villager.setPersistenceRequired();
    }

    public static void startAsgard(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(REWARDED_TAG)) {
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.already_completed"), false);
            return;
        }

        data.putBoolean(TELEPORTED_TAG, true);
        data.putBoolean(ZONE_ENTERED_TAG, false);
        data.putBoolean(ZOMBIE_SPAWNED_TAG, false);

        ServerLevel level = player.getServer().getLevel(Level.OVERWORLD);
        clearQuestZombies(level, player.getUUID());
        buildPalace(level);
        player.teleportTo(level, 0.5, PLAYER_Y, 14.5, 180.0F, 0.0F);
        player.fallDistance = 0.0F;
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.teleported"), false);
    }

    public static boolean isInThroneRoom(BlockPos pos) {
        return pos.getX() >= ROOM_MIN && pos.getX() <= ROOM_MAX
                && pos.getZ() >= ROOM_MIN && pos.getZ() <= ROOM_MAX
                && pos.getY() >= FLOOR_Y && pos.getY() <= FLOOR_Y + 10;
    }

    public static void onEnterThroneRoom(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.getBoolean(TELEPORTED_TAG) || data.getBoolean(ZONE_ENTERED_TAG)) {
            return;
        }

        data.putBoolean(ZONE_ENTERED_TAG, true);
        sendRules(player);
        spawnZombie(player);
    }

    public static void onQuestZombieKilled(ServerPlayer player) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            fail(player, Component.translatable("message.minecraft_asgard.wrong_hand"));
            return;
        }

        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(REWARDED_TAG)) {
            return;
        }

        data.putBoolean(REWARDED_TAG, true);
        data.putBoolean(ZOMBIE_SPAWNED_TAG, false);
        ItemStack mjolnir = new ItemStack(ModItems.MJOLNIR.get());
        if (!player.getInventory().add(mjolnir)) {
            player.drop(mjolnir, false);
        }
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.rewarded"), false);
    }

    public static void fail(ServerPlayer player, Component reason) {
        player.displayClientMessage(reason, false);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.retry"), false);
    }

    private static void sendRules(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.rules_title"), false);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.rule_hands"), false);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.rule_no_items"), false);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.rule_reward"), false);
    }

    private static void spawnZombie(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(ZOMBIE_SPAWNED_TAG) || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) {
            return;
        }

        zombie.moveTo(0.5, PLAYER_Y, 2.5);
        zombie.setCustomName(Component.translatable("entity.minecraft_asgard.asgard_zombie").withStyle(ChatFormatting.YELLOW));
        zombie.setCustomNameVisible(true);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        zombie.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        zombie.getPersistentData().putBoolean(ASGARD_ZOMBIE_TAG, true);
        zombie.getPersistentData().putUUID(ZOMBIE_OWNER_TAG, player.getUUID());

        if (level.addFreshEntity(zombie)) {
            data.putBoolean(ZOMBIE_SPAWNED_TAG, true);
        }
    }

    private static void clearQuestZombies(ServerLevel level, UUID owner) {
        AABB roomArea = new AABB(PALACE_MIN - 2, FLOOR_Y - 10, PALACE_MIN - 2,
                PALACE_MAX + 2, FLOOR_Y + 25, PALACE_MAX + 2);
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, roomArea, entity ->
                entity.getPersistentData().getBoolean(ASGARD_ZOMBIE_TAG)
                        && entity.getPersistentData().hasUUID(ZOMBIE_OWNER_TAG)
                        && entity.getPersistentData().getUUID(ZOMBIE_OWNER_TAG).equals(owner))) {
            zombie.discard();
        }
    }

    private static void buildPalace(ServerLevel level) {
        clearOldRoom(level);
        for (int x = PALACE_MIN; x <= PALACE_MAX; x++) {
            for (int z = PALACE_MIN; z <= PALACE_MAX; z++) {
                level.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.OBSIDIAN.defaultBlockState(), 2);
                for (int y = FLOOR_Y + 1; y <= ROOF_Y; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
                level.setBlock(new BlockPos(x, ROOF_Y, z), Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
            }
        }
        buildOuterWalls(level);
        buildThroneRoom(level);
        buildEntranceHall(level);
        buildTowers(level);
        buildCentralRoof(level);
        buildDecorations(level);
    }

    private static void clearOldRoom(ServerLevel level) {
        for (int x = ROOM_MIN; x <= ROOM_MAX; x++) {
            for (int z = ROOM_MIN; z <= ROOM_MAX; z++) {
                for (int y = 250; y <= 256; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void buildOuterWalls(ServerLevel level) {
        for (int y = FLOOR_Y + 1; y <= WALL_TOP; y++) {
            for (int x = PALACE_MIN; x <= PALACE_MAX; x++) {
                setOuterWall(level, x, y, PALACE_MIN);
                setOuterWall(level, x, y, PALACE_MAX);
            }
            for (int z = PALACE_MIN + 1; z < PALACE_MAX; z++) {
                setOuterWall(level, PALACE_MIN, y, z);
                setOuterWall(level, PALACE_MAX, y, z);
            }
        }
    }

    private static void setOuterWall(ServerLevel level, int x, int y, int z) {
        BlockState state;
        if (z == PALACE_MAX && x == 0 && y <= FLOOR_Y + 3) {
            state = Blocks.AIR.defaultBlockState();
        } else if (y == WALL_TOP) {
            state = Blocks.GOLD_BLOCK.defaultBlockState();
        } else if (y == FLOOR_Y + 1) {
            state = Blocks.OBSIDIAN.defaultBlockState();
        } else if (y >= FLOOR_Y + 4 && y <= FLOOR_Y + 7 && (x % 4 == 0 || z % 4 == 0)) {
            state = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        } else {
            state = Blocks.STONE_BRICKS.defaultBlockState();
        }
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    private static void buildThroneRoom(ServerLevel level) {
        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 8; y++) {
            for (int x = ROOM_MIN; x <= ROOM_MAX; x++) {
                setInnerWall(level, x, y, ROOM_MIN);
                setInnerWall(level, x, y, ROOM_MAX);
            }
            for (int z = ROOM_MIN + 1; z < ROOM_MAX; z++) {
                setInnerWall(level, ROOM_MIN, y, z);
                setInnerWall(level, ROOM_MAX, y, z);
            }
        }
        for (int x = ROOM_MIN; x <= ROOM_MAX; x++) {
            for (int z = ROOM_MIN; z <= ROOM_MAX; z++) {
                level.setBlock(new BlockPos(x, FLOOR_Y + 9, z), Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
            }
        }
        level.setBlock(new BlockPos(0, FLOOR_Y + 9, 0), Blocks.SEA_LANTERN.defaultBlockState(), 2);
    }

    private static void setInnerWall(ServerLevel level, int x, int y, int z) {
        BlockState state;
        if (z == ROOM_MAX && x == 0 && y <= FLOOR_Y + 3) {
            state = Blocks.AIR.defaultBlockState();
        } else if (y == FLOOR_Y + 8) {
            state = Blocks.GOLD_BLOCK.defaultBlockState();
        } else if (y >= FLOOR_Y + 4 && y <= FLOOR_Y + 6 && (x % 4 == 0 || z % 4 == 0)) {
            state = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        } else {
            state = Blocks.STONE_BRICKS.defaultBlockState();
        }
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    private static void buildEntranceHall(ServerLevel level) {
        for (int z = 10; z <= 14; z += 4) {
            for (int x : new int[]{-4, 4}) {
                for (int y = FLOOR_Y + 1; y <= WALL_TOP; y++) {
                    BlockState state = y == WALL_TOP
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), state, 2);
                }
                level.setBlock(new BlockPos(x, ROOF_Y, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
            }
        }
    }

    private static void buildTowers(ServerLevel level) {
        for (int x : new int[]{PALACE_MIN + 2, PALACE_MAX - 2}) {
            for (int z : new int[]{PALACE_MIN + 2, PALACE_MAX - 2}) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 13; y++) {
                            level.setBlock(new BlockPos(x + dx, y, z + dz), Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
                        }
                    }
                }
                for (int layer = 0; layer < 3; layer++) {
                    int radius = 2 - layer;
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            level.setBlock(new BlockPos(x + dx, FLOOR_Y + 14 + layer, z + dz),
                                    Blocks.DARK_PRISMARINE.defaultBlockState(), 2);
                        }
                    }
                }
                level.setBlock(new BlockPos(x, FLOOR_Y + 17, z), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
            }
        }
    }

    private static void buildCentralRoof(ServerLevel level) {
        for (int layer = 0; layer < 5; layer++) {
            int radius = 8 - layer * 2;
            BlockState state = layer == 4
                    ? Blocks.GOLD_BLOCK.defaultBlockState()
                    : Blocks.DARK_PRISMARINE.defaultBlockState();
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    level.setBlock(new BlockPos(x, ROOF_Y + 1 + layer, z), state, 2);
                }
            }
        }
    }

    private static void buildDecorations(ServerLevel level) {
        for (int step = 0; step < 4; step++) {
            int z = -1 - step;
            int height = step + 1;
            for (int x = -3; x <= 3; x++) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + height; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                }
            }
            level.setBlock(new BlockPos(0, FLOOR_Y + 2 + step, z), Blocks.PURPLE_CARPET.defaultBlockState(), 2);
        }
        for (int z = -5; z >= -7; z--) {
            for (int x = -3; x <= 3; x++) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 4; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                }
            }
            level.setBlock(new BlockPos(0, FLOOR_Y + 5, z), Blocks.PURPLE_CARPET.defaultBlockState(), 2);
        }
        level.setBlock(new BlockPos(0, FLOOR_Y + 5, -6), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(new BlockPos(0, FLOOR_Y + 6, -6), Blocks.GOLD_BLOCK.defaultBlockState(), 2);
        level.setBlock(new BlockPos(0, FLOOR_Y + 5, -5), Blocks.PURPLE_WOOL.defaultBlockState(), 2);
        for (int z = 0; z <= 7; z++) {
            level.setBlock(new BlockPos(0, FLOOR_Y + 1, z), Blocks.PURPLE_CARPET.defaultBlockState(), 2);
        }
        for (int z : new int[]{-4, 0, 4}) {
            for (int x : new int[]{-5, 5}) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 8; y++) {
                    BlockState state = y == FLOOR_Y + 8
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), state, 2);
                }
            }
        }
        for (int z : new int[]{-4, 0, 4}) {
            for (int y = FLOOR_Y + 4; y <= FLOOR_Y + 6; y++) {
                level.setBlock(new BlockPos(ROOM_MIN + 1, y, z), Blocks.PURPLE_WOOL.defaultBlockState(), 2);
                level.setBlock(new BlockPos(ROOM_MAX - 1, y, z), Blocks.PURPLE_WOOL.defaultBlockState(), 2);
            }
        }
        level.setBlock(new BlockPos(0, ROOF_Y, 12), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(new BlockPos(0, ROOF_Y, -12), Blocks.SEA_LANTERN.defaultBlockState(), 2);
        level.setBlock(new BlockPos(PALACE_MAX, FLOOR_Y + 2, 12), ModBlocks.SECRET_PORTAL_BLOCK.get().defaultBlockState(), 2);
    }
}
