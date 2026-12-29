package com.romchik228777.asgard;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;

public class PurpleVillagerClothingLayer extends RenderLayer<Villager, VillagerModel<Villager>> {
    private static final ResourceLocation WHITE_TEXTURE = new ResourceLocation(AsgardMod.MOD_ID, "textures/entity/white.png");

    public PurpleVillagerClothingLayer(RenderLayerParent<Villager, VillagerModel<Villager>> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Villager villager,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!AsgardQuestManager.isStrangeNpc(villager)) {
            return;
        }

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEXTURE));
        VillagerModel<Villager> model = getParentModel();
        renderPart(model.root().getChild("body"), poseStack, consumer, packedLight);
        renderPart(model.root().getChild("jacket"), poseStack, consumer, packedLight);
        renderPart(model.root().getChild("arms"), poseStack, consumer, packedLight);
        renderPart(model.root().getChild("right_leg"), poseStack, consumer, packedLight);
        renderPart(model.root().getChild("left_leg"), poseStack, consumer, packedLight);
    }

    private void renderPart(ModelPart part, PoseStack poseStack, VertexConsumer consumer, int packedLight) {
        float scaleX = part.xScale;
        float scaleY = part.yScale;
        float scaleZ = part.zScale;
        part.xScale = scaleX * 1.03F;
        part.yScale = scaleY * 1.03F;
        part.zScale = scaleZ * 1.03F;
        part.render(poseStack, consumer, packedLight, 0, 0.36F, 0.17F, 0.51F, 1.0F);
        part.xScale = scaleX;
        part.yScale = scaleY;
        part.zScale = scaleZ;
    }
}
