package com.romchik228777.asgard;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class GromsekiraItem extends MjolnirItem {
    public GromsekiraItem(Block block) {
        super(block);
    }

    @Override
    protected void castLightning(Level level, Player player) {
        LightningAbility.castStorm(level, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.minecraft_asgard.gromsekira.charge"));
        lines.add(Component.translatable("tooltip.minecraft_asgard.gromsekira.lightning"));
        lines.add(Component.translatable("tooltip.minecraft_asgard.gromsekira.boost"));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 40;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }
}
