package com.romchik228777.asgard;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LokiAbilityManager {
    public static final String UNLOCKED_TAG = AsgardMod.MOD_ID + ".loki_unlocked";

    private static final String SAVED_X_TAG = AsgardMod.MOD_ID + ".loki_saved_x";
    private static final String SAVED_Y_TAG = AsgardMod.MOD_ID + ".loki_saved_y";
    private static final String SAVED_Z_TAG = AsgardMod.MOD_ID + ".loki_saved_z";
    private static final String SAVED_HEALTH_TAG = AsgardMod.MOD_ID + ".loki_saved_health";
    private static final String SAVED_DIM_TAG = AsgardMod.MOD_ID + ".loki_saved_dim";
    private static final String REWIND_COOLDOWN_TAG = AsgardMod.MOD_ID + ".loki_rewind_cooldown";
    private static final String STOP_COOLDOWN_TAG = AsgardMod.MOD_ID + ".loki_stop_cooldown";
    private static final String CLONE_COOLDOWN_TAG = AsgardMod.MOD_ID + ".loki_clone_cooldown";
    private static final Map<UUID, FrozenEntry> FROZEN = new ConcurrentHashMap<>();
    private static final List<CloneEntry> CLONES = new CopyOnWriteArrayList<>();

    private LokiAbilityManager() {
    }

    public static boolean isUnlocked(Player player) {
        return player.getPersistentData().getBoolean(UNLOCKED_TAG);
    }

    public static void unlock(ServerPlayer player) {
        player.getPersistentData().putBoolean(UNLOCKED_TAG, true);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_unlocked"), false);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_controls"), false);
    }

    public static void use(Player player, InteractionHand hand) {
        if (player.level().isClientSide() || !isUnlocked(player)) {
            return;
        }
        if (hand == InteractionHand.OFF_HAND) {
            spawnClones(player);
        } else if (player.isShiftKeyDown()) {
            stopTime(player);
        } else {
            rewindTime(player);
        }
    }

    public static void tick(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        if (isUnlocked(player) && player.tickCount % 100 == 0) {
            saveSnapshot(player);
        }

        long now = player.level().getGameTime();
        FROZEN.entrySet().removeIf(entry -> {
            FrozenEntry value = entry.getValue();
            if (value.expire <= now || value.mob.isRemoved() || !value.mob.isAlive()) {
                if (!value.mob.isRemoved()) {
                    value.mob.setNoAi(value.previousNoAi);
                }
                return true;
            }
            return false;
        });
        CLONES.removeIf(entry -> {
            if (entry.expire <= now || entry.clone.isRemoved()) {
                entry.clone.discard();
                return true;
            }
            return false;
        });
    }

    private static long remainingCooldown(CompoundTag data, String key, long now, int cooldown) {
        long last = data.contains(key) ? data.getLong(key) : now - cooldown;
        return cooldown - (now - last);
    }

    private static void saveSnapshot(Player player) {
        CompoundTag data = player.getPersistentData();
        data.putDouble(SAVED_X_TAG, player.getX());
        data.putDouble(SAVED_Y_TAG, player.getY());
        data.putDouble(SAVED_Z_TAG, player.getZ());
        data.putFloat(SAVED_HEALTH_TAG, player.getHealth());
        data.putString(SAVED_DIM_TAG, player.level().dimension().location().toString());
    }

    private static void rewindTime(Player player) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        long remaining = remainingCooldown(data, REWIND_COOLDOWN_TAG, now, 200);
        if (remaining > 0) {
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_cooldown", remaining), true);
            return;
        }
        if (!data.contains(SAVED_X_TAG)
                || !data.getString(SAVED_DIM_TAG).equals(player.level().dimension().location().toString())) {
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_no_snapshot"), true);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.teleportTo(data.getDouble(SAVED_X_TAG), data.getDouble(SAVED_Y_TAG), data.getDouble(SAVED_Z_TAG));
            player.setHealth(Math.min(data.getFloat(SAVED_HEALTH_TAG), player.getMaxHealth()));
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            data.putLong(REWIND_COOLDOWN_TAG, now);
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_rewind"), false);
        }
    }

    private static void stopTime(Player player) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        long remaining = remainingCooldown(data, STOP_COOLDOWN_TAG, now, 400);
        if (remaining > 0) {
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_cooldown", remaining), true);
            return;
        }

        AABB area = player.getBoundingBox().inflate(16.0);
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, area, mob -> mob.isAlive())) {
            if (!FROZEN.containsKey(mob.getUUID())) {
                FROZEN.put(mob.getUUID(), new FrozenEntry(mob, mob.isNoAi(), now + 100));
                mob.setNoAi(true);
                mob.setDeltaMovement(Vec3.ZERO);
            }
        }
        data.putLong(STOP_COOLDOWN_TAG, now);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_time_stop"), false);
    }

    private static void spawnClones(Player player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        long now = level.getGameTime();
        long remaining = remainingCooldown(data, CLONE_COOLDOWN_TAG, now, 600);
        if (remaining > 0) {
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_cooldown", remaining), true);
            return;
        }

        for (int i = 0; i < 2; i++) {
            FakePlayer clone = new FakePlayer(level, player.getGameProfile());
            clone.moveTo(player.getX() + (i == 0 ? 1.5 : -1.5), player.getY(), player.getZ() + 1.0,
                    player.getYRot(), player.getXRot());
            clone.getInventory().replaceWith(player.getInventory());
            clone.setCustomName(Component.translatable("entity.minecraft_asgard.loki_clone").withStyle(ChatFormatting.GREEN));
            clone.setCustomNameVisible(true);
            if (level.addFreshEntity(clone)) {
                CLONES.add(new CloneEntry(clone, now + 200));
            }
        }
        data.putLong(CLONE_COOLDOWN_TAG, now);
        player.displayClientMessage(Component.translatable("message.minecraft_asgard.loki_clones"), false);
    }

    private static class FrozenEntry {
        private final Mob mob;
        private final boolean previousNoAi;
        private final long expire;

        private FrozenEntry(Mob mob, boolean previousNoAi, long expire) {
            this.mob = mob;
            this.previousNoAi = previousNoAi;
            this.expire = expire;
        }
    }

    private static class CloneEntry {
        private final ServerPlayer clone;
        private final long expire;

        private CloneEntry(ServerPlayer clone, long expire) {
            this.clone = clone;
            this.expire = expire;
        }
    }
}
