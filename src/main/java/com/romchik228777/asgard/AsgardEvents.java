package com.romchik228777.asgard;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import java.util.UUID;

public final class AsgardEvents {
    private static final DustParticleOptions YELLOW_PARTICLE = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.0F);

    private AsgardEvents() {
    }

    @SubscribeEvent
    public static void onVillagerJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Villager villager)
                || event.getLevel().dimension() != Level.OVERWORLD) {
            return;
        }
        if (AsgardQuestManager.isStrangeNpc(villager)) {
            AsgardQuestManager.markStrangeNpc(villager);
            return;
        }

        boolean hasStrangeNpc = !event.getLevel().getEntitiesOfClass(Villager.class,
                villager.getBoundingBox().inflate(24.0), AsgardQuestManager::isStrangeNpc).isEmpty();
        if (!hasStrangeNpc) {
            AsgardQuestManager.markStrangeNpc(villager);
        }
    }

    @SubscribeEvent
    public static void onStrangeNpcTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || !villager.level().isClientSide()
                || !AsgardQuestManager.isStrangeNpc(villager) || villager.tickCount % 4 != 0) {
            return;
        }

        double x = villager.getX() + (villager.level().random.nextDouble() - 0.5) * 0.8;
        double y = villager.getY() + 1.0 + villager.level().random.nextDouble() * 0.8;
        double z = villager.getZ() + (villager.level().random.nextDouble() - 0.5) * 0.8;
        villager.level().addParticle(YELLOW_PARTICLE, x, y, z, 0.0, 0.02, 0.0);
    }

    @SubscribeEvent
    public static void onStrangeNpcInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof Villager villager)
                || !AsgardQuestManager.isStrangeNpc(villager)) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer player) {
            AsgardQuestManager.startAsgard(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        Player player = event.player;
        MjolnirItem.tick(player);
        LokiAbilityManager.tick(player);
        if (player instanceof ServerPlayer serverPlayer && AsgardQuestManager.isInThroneRoom(player.blockPosition())) {
            AsgardQuestManager.onEnterThroneRoom(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onQuestZombieDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Zombie zombie)
                || !zombie.getPersistentData().getBoolean(AsgardQuestManager.ASGARD_ZOMBIE_TAG)
                || !zombie.getPersistentData().hasUUID(AsgardQuestManager.ZOMBIE_OWNER_TAG)) {
            return;
        }

        UUID ownerId = zombie.getPersistentData().getUUID(AsgardQuestManager.ZOMBIE_OWNER_TAG);
        Entity killer = event.getSource().getEntity();
        if (killer instanceof ServerPlayer player && player.getUUID().equals(ownerId)) {
            AsgardQuestManager.onQuestZombieKilled(player);
            return;
        }

        if (zombie.getServer() != null) {
            ServerPlayer owner = zombie.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                AsgardQuestManager.fail(owner, Component.translatable("message.minecraft_asgard.zombie_lost"));
            }
        }
    }

    @SubscribeEvent
    public static void onGreenFlaskPickup(EntityItemPickupEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getItem().getItem().is(ModItems.GREEN_FLASK.get())
                && event.getEntity() instanceof ServerPlayer player) {
            LokiAbilityManager.unlock(player);
        }
    }

    @SubscribeEvent
    public static void onMjolnirToss(ItemTossEvent event) {
        LavaHammerManager.track(event.getEntity(), event.getPlayer());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            LavaHammerManager.tick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onChargedHit(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide() || !"player".equals(event.getSource().getMsgId())
                || !(event.getSource().getEntity() instanceof Player player)) {
            return;
        }

        ItemStack stack = player.getMainHandItem();
        if (!MjolnirItem.isHammer(stack) || !MjolnirItem.isBoostActive(player)) {
            return;
        }

        float multiplier = stack.is(ModItems.STORM_BREAKER.get()) ? 3.0F : 2.0F;
        event.setAmount(event.getAmount() * multiplier);
        if (event.getEntity().level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.END_ROD, event.getEntity().getX(), event.getEntity().getY() + 1.0,
                    event.getEntity().getZ(), 8, 0.4, 0.4, 0.4, 0.05);
        }
    }
}
