package com.romchik228777.asgard;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class LightningAbility {
    private static final double RANGE = 48.0;

    private LightningAbility() {
    }

    public static void cast(Level level, Player player) {
        if (level.isClientSide()) {
            return;
        }

        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(RANGE));
        LivingEntity target = findTarget(level, player, start, end);
        BlockPos targetPos = target != null ? target.blockPosition() : findBlockTarget(player, end);
        LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);

        if (lightning == null) {
            return;
        }

        lightning.moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5);
        if (player instanceof ServerPlayer serverPlayer) {
            lightning.setCause(serverPlayer);
        }
        level.addFreshEntity(lightning);
    }

    public static void castStorm(Level level, Player player) {
        cast(level, player);
        if (level.isClientSide()) {
            return;
        }

        BlockPos center = BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(24.0)));
        for (int offset : new int[]{-2, 2}) {
            LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
            if (lightning == null) {
                continue;
            }
            lightning.moveTo(center.getX() + offset + 0.5, center.getY(), center.getZ() + 0.5);
            if (player instanceof ServerPlayer serverPlayer) {
                lightning.setCause(serverPlayer);
            }
            level.addFreshEntity(lightning);
        }
    }

    private static LivingEntity findTarget(Level level, Player player, Vec3 start, Vec3 end) {
        Vec3 direction = end.subtract(start).normalize();
        AABB searchArea = player.getBoundingBox().expandTowards(direction.scale(RANGE)).inflate(2.0);
        LivingEntity closest = null;
        double closestDistance = Double.MAX_VALUE;

        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, searchArea, candidate -> candidate != player && candidate.isAlive())) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.25).clip(start, end);
            if (hit.isPresent()) {
                double distance = start.distanceToSqr(hit.get());
                if (distance < closestDistance) {
                    closestDistance = distance;
                    closest = entity;
                }
            }
        }

        return closest;
    }

    private static BlockPos findBlockTarget(Player player, Vec3 end) {
        HitResult hit = player.pick(RANGE, 0.0F, false);
        if (hit instanceof BlockHitResult blockHit) {
            return blockHit.getBlockPos();
        }
        return BlockPos.containing(end);
    }
}
