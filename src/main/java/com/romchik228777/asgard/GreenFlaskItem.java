package com.romchik228777.asgard;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class GreenFlaskItem extends Item {
    public GreenFlaskItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer && !LokiAbilityManager.isUnlocked(player)) {
            LokiAbilityManager.unlock(serverPlayer);
        } else {
            LokiAbilityManager.use(player, hand);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecraft_asgard.green_flask.rewind"));
        lines.add(Component.translatable("tooltip.minecraft_asgard.green_flask.stop"));
        lines.add(Component.translatable("tooltip.minecraft_asgard.green_flask.clones"));
    }
}
