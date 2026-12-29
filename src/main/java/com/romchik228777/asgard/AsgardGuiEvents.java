package com.romchik228777.asgard;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AsgardMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AsgardGuiEvents {
    private AsgardGuiEvents() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        ItemStack mainHand = minecraft.player.getMainHandItem();
        ItemStack offHand = minecraft.player.getOffhandItem();
        boolean hammer = MjolnirItem.isHammer(mainHand) || MjolnirItem.isHammer(offHand)
                || MjolnirItem.getCharge(minecraft.player) > 0 || MjolnirItem.isBoostActive(minecraft.player);
        boolean loki = LokiAbilityManager.isUnlocked(minecraft.player);
        if (!hammer && !loki) {
            return;
        }

        int x = event.getWindow().getGuiScaledWidth() - 150;
        int y = 10;
        if (hammer) {
            event.getGuiGraphics().drawString(minecraft.font,
                    Component.translatable("gui.minecraft_asgard.charge", MjolnirItem.getCharge(minecraft.player)),
                    x, y, 0xFFFFFF, false);
            y += 12;
            if (MjolnirItem.isBoostActive(minecraft.player)) {
                event.getGuiGraphics().drawString(minecraft.font,
                        Component.translatable("gui.minecraft_asgard.boost"), x, y, 0x55FF55, false);
                y += 12;
            }
        }
        if (loki) {
            event.getGuiGraphics().drawString(minecraft.font,
                    Component.translatable("gui.minecraft_asgard.loki"), x, y, 0x55FF55, false);
        }
    }
}
