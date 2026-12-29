package com.romchik228777.asgard;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
    private static final int FLOOR_Y = 250;
    private static final int PLAYER_Y = 251;
    private static final int ROOM_MIN = -8;
    private static final int ROOM_MAX = 8;

    private AsgardQuestManager() {
    }

    public static boolean isStrangeNpc(Villager villager) {
        return villager.getPersistentData().getBoolean(STRANGE_NPC_TAG);
    }

    public static void markStrangeNpc(Villager villager) {
        villager.getPersistentData().putBoolean(STRANGE_NPC_TAG, true);
        villager.setCustomName(Component.translatable("entity.minecraft_asgard.strange_npc"));
        villager.setCustomNameVisible(true);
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
        buildThroneRoom(level);
        player.teleportTo(level, 0.5, PLAYER_Y, 6.5, 180.0F, 0.0F);
        player.fallDistance = 0.0F;
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.teleported"), false);
    }

    public static boolean isInThroneRoom(BlockPos pos) {
        return pos.getX() >= ROOM_MIN && pos.getX() <= ROOM_MAX
                && pos.getZ() >= ROOM_MIN && pos.getZ() <= ROOM_MAX
                && pos.getY() >= FLOOR_Y && pos.getY() <= FLOOR_Y + 6;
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

        zombie.moveTo(0.5, PLAYER_Y, -4.5);
        zombie.setCustomName(Component.translatable("entity.minecraft_asgard.asgard_zombie"));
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
        AABB roomArea = new AABB(-16, FLOOR_Y - 10, -16, 16, FLOOR_Y + 20, 16);
        for (Zombie zombie : level.getEntitiesOfClass(Zombie.class, roomArea, entity ->
                entity.getPersistentData().getBoolean(ASGARD_ZOMBIE_TAG)
                        && entity.getPersistentData().hasUUID(ZOMBIE_OWNER_TAG)
                        && entity.getPersistentData().getUUID(ZOMBIE_OWNER_TAG).equals(owner))) {
            zombie.discard();
        }
    }

    private static void buildThroneRoom(ServerLevel level) {
        for (int x = ROOM_MIN; x <= ROOM_MAX; x++) {
            for (int z = ROOM_MIN; z <= ROOM_MAX; z++) {
                level.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.OBSIDIAN.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x, FLOOR_Y + 5, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 4; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 4; y++) {
            for (int x = ROOM_MIN; x <= ROOM_MAX; x++) {
                setWall(level, x, y, ROOM_MIN);
                setWall(level, x, y, ROOM_MAX);
            }
            for (int z = ROOM_MIN + 1; z < ROOM_MAX; z++) {
                setWall(level, ROOM_MIN, y, z);
                setWall(level, ROOM_MAX, y, z);
            }
        }

        level.setBlock(new BlockPos(0, FLOOR_Y + 1, -7), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        level.setBlock(new BlockPos(0, FLOOR_Y + 2, -7), Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        level.setBlock(new BlockPos(0, FLOOR_Y + 5, 0), Blocks.SEA_LANTERN.defaultBlockState(), 3);
    }

    private static void setWall(ServerLevel level, int x, int y, int z) {
        BlockState state = x == 0 && z == ROOM_MAX && y <= FLOOR_Y + 2
                ? Blocks.AIR.defaultBlockState()
                : Blocks.STONE_BRICKS.defaultBlockState();
        level.setBlock(new BlockPos(x, y, z), state, 3);
    }
}
