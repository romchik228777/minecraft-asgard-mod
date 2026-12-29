package com.romchik228777.asgard;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public class MjolnirItem extends BlockItem {
    private static final String CHARGE_TAG = AsgardMod.MOD_ID + ".charge";
    private static final String BOOST_UNTIL_TAG = AsgardMod.MOD_ID + ".boost_until";
    private static final String LAST_LIGHTNING_TAG = AsgardMod.MOD_ID + ".last_lightning";
    private static final int MAX_CHARGE = 60;
    private static final int BOOST_DURATION_TICKS = 600;
    private static final int LIGHTNING_COOLDOWN_TICKS = 100;
    private static final DustParticleOptions CHARGE_PARTICLE = new DustParticleOptions(new Vector3f(0.65F, 0.8F, 1.0F), 1.0F);

    public MjolnirItem(Block block) {
        super(block, new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            castLightningIfReady(level, player);
            return InteractionResultHolder.success(stack);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            castLightningIfReady(context.getLevel(), player);
        } else {
            player.startUsingItem(context.getHand());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        return InteractionResult.FAIL;
    }

    protected void castLightningIfReady(Level level, Player player) {
        if (level.isClientSide()) {
            return;
        }
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();
        long lastLightning = data.contains(LAST_LIGHTNING_TAG)
                ? data.getLong(LAST_LIGHTNING_TAG)
                : now - LIGHTNING_COOLDOWN_TICKS;
        long remaining = LIGHTNING_COOLDOWN_TICKS - (now - lastLightning);
        if (remaining > 0) {
            player.displayClientMessage(Component.translatable("message.minecraft_asgard.lightning_cooldown", remaining), true);
        } else {
            data.putLong(LAST_LIGHTNING_TAG, now);
            castLightning(level, player);
        }
    }

    protected void castLightning(Level level, Player player) {
        LightningAbility.cast(level, player);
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
        ItemStack useStack = player.getUseItem();
        boolean charging = player.isUsingItem() && isHammer(useStack);
        int maxCharge = useStack.is(ModItems.STORM_BREAKER.get()) ? 40 : MAX_CHARGE;
        int charge = data.getInt(CHARGE_TAG);

        if (charging) {
            charge++;
            if (charge >= maxCharge) {
                int boostDuration = useStack.is(ModItems.STORM_BREAKER.get()) ? 900 : BOOST_DURATION_TICKS;
                data.putInt(CHARGE_TAG, 0);
                data.putLong(BOOST_UNTIL_TAG, player.level().getGameTime() + boostDuration);
                player.stopUsingItem();
                player.displayClientMessage(Component.translatable("message.minecraft_asgard.charged"), false);
                return;
            }

            data.putInt(CHARGE_TAG, charge);
            if (charge % 10 == 0) {
                player.displayClientMessage(Component.translatable("message.minecraft_asgard.charging", charge), true);
            }
            if (player.level() instanceof ServerLevel serverLevel) {
                spawnChargeLightning(player, serverLevel);
            }
        } else if (charge > 0 && !isBoostActive(player) && player.tickCount % 4 == 0) {
            data.putInt(CHARGE_TAG, Math.max(0, charge - 1));
        }
    }

    public static boolean isHammer(ItemStack stack) {
        return stack.is(ModItems.MJOLNIR.get()) || stack.is(ModItems.STORM_BREAKER.get());
    }

    private static void spawnChargeLightning(Player player, ServerLevel level) {
        Vec3 hammer = player.getEyePosition().add(0.0, 0.35, 0.0).add(player.getLookAngle().scale(0.45));
        for (int i = 0; i < 3; i++) {
            double progress = ((player.tickCount + i * 8) % 24) / 24.0;
            double spread = 1.0 - progress;
            double x = hammer.x + (level.random.nextDouble() - 0.5) * 1.4 * spread;
            double z = hammer.z + (level.random.nextDouble() - 0.5) * 1.4 * spread;
            double y = hammer.y + 4.0 * (1.0 - progress);
            level.sendParticles(CHARGE_PARTICLE, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
            if (i == 0) {
                level.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    public static int getCharge(Player player) {
        return player.getPersistentData().getInt(CHARGE_TAG);
    }

    public static boolean isBoostActive(Player player) {
        return player.level().getGameTime() < player.getPersistentData().getLong(BOOST_UNTIL_TAG);
    }
}
