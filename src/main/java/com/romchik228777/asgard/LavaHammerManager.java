package com.romchik228777.asgard;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LavaHammerManager {
    private static final Map<UUID, TrackedThrow> TRACKED = new ConcurrentHashMap<>();

    private LavaHammerManager() {
    }

    public static void track(ItemEntity item, Player player) {
        if (item.level().isClientSide() || !item.getItem().is(ModItems.MJOLNIR.get())
                || !(item.level() instanceof ServerLevel level)) {
            return;
        }
        TRACKED.put(item.getUUID(), new TrackedThrow(level, player.getUUID()));
    }

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, TrackedThrow> entry : TRACKED.entrySet()) {
            TrackedThrow tracked = entry.getValue();
            Entity entity = tracked.level().getEntity(entry.getKey());
            if (entity instanceof ItemEntity item && item.getItem().is(ModItems.MJOLNIR.get())) {
                if (isInLava(item)) {
                    double x = item.getX();
                    double y = item.getY();
                    double z = item.getZ();
                    item.discard();
                    giveGromsekira(tracked.level(), tracked.thrower(), x, y, z);
                    TRACKED.remove(entry.getKey());
                }
            } else {
                TRACKED.remove(entry.getKey());
            }
        }
    }

    private static boolean isInLava(ItemEntity item) {
        BlockPos pos = item.blockPosition();
        return item.level().getFluidState(pos).is(FluidTags.LAVA)
                || item.level().getFluidState(pos.below()).is(FluidTags.LAVA);
    }

    private static void giveGromsekira(ServerLevel level, UUID thrower, double x, double y, double z) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(thrower);
        ItemStack stack = new ItemStack(ModItems.STORM_BREAKER.get());
        if (player != null) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.gromsekira_obtained"), false);
        } else {
            ItemEntity drop = new ItemEntity(level, x, y, z, stack);
            drop.setUnlimitedLifetime();
            level.addFreshEntity(drop);
        }
    }

    private record TrackedThrow(ServerLevel level, UUID thrower) {
    }
}
