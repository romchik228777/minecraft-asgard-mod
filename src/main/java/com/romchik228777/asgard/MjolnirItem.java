package com.romchik228777.asgard;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

import java.util.List;

public class MjolnirItem extends Item {
    private static final String CHARGE_TAG = AsgardMod.MOD_ID + ".charge";
    private static final String BOOST_UNTIL_TAG = AsgardMod.MOD_ID + ".boost_until";
    private static final String LAST_LIGHTNING_TAG = AsgardMod.MOD_ID + ".last_lightning";
    private static final int MAX_CHARGE = 100;
    private static final int BOOST_DURATION_TICKS = 300;
    private static final int LIGHTNING_COOLDOWN_TICKS = 100;
    private static final DustParticleOptions CHARGE_PARTICLE = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.0F);

    public MjolnirItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                long now = level.getGameTime();
                CompoundTag data = player.getPersistentData();
                long lastLightning = data.contains(LAST_LIGHTNING_TAG)
                        ? data.getLong(LAST_LIGHTNING_TAG)
                        : now - LIGHTNING_COOLDOWN_TICKS;
                long remaining = LIGHTNING_COOLDOWN_TICKS - (now - lastLightning);
                if (remaining > 0) {
                    player.displayClientMessage(Component.translatable("message.minecraft_asgard.lightning_cooldown", remaining), true);
                } else {
                    player.getPersistentData().putLong(LAST_LIGHTNING_TAG, now);
                    LightningAbility.cast(level, player);
                }
            }
            return InteractionResultHolder.success(stack);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return MAX_CHARGE;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecraft_asgard.mjolnir.charge"));
        lines.add(Component.translatable("tooltip.minecraft_asgard.mjolnir.lightning"));
        lines.add(Component.translatable("tooltip.minecraft_asgard.mjolnir.boost"));
    }

    public static void tick(Player player) {
        if (player.level().isClientSide()) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        boolean charging = player.isUsingItem() && player.getUseItem().is(ModItems.MJOLNIR.get());
        int charge = data.getInt(CHARGE_TAG);

        if (charging) {
            charge++;
            if (charge >= MAX_CHARGE) {
                data.putInt(CHARGE_TAG, 0);
                data.putLong(BOOST_UNTIL_TAG, player.level().getGameTime() + BOOST_DURATION_TICKS);
                player.stopUsingItem();
                player.displayClientMessage(Component.translatable("message.minecraft_asgard.charged"), false);
                return;
            }

            data.putInt(CHARGE_TAG, charge);
            if (charge % 10 == 0) {
                player.displayClientMessage(Component.translatable("message.minecraft_asgard.charging", charge), true);
            }
            if (player.tickCount % 3 == 0 && player.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(CHARGE_PARTICLE, player.getX(), player.getY() + 1.2, player.getZ(), 2, 0.35, 0.35, 0.35, 0.0);
            }
        } else if (charge > 0 && !isBoostActive(player)) {
            data.putInt(CHARGE_TAG, Math.max(0, charge - 1));
        }
    }

    public static boolean isBoostActive(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(BOOST_UNTIL_TAG);
    }
}
