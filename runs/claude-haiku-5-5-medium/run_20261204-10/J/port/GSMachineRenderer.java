package dev.galacticraftlegacy.galaxyspace.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineBlockEntity;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineKind;
import dev.galacticraftlegacy.galaxyspace.registry.GSBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 2.2.0 TileEntityHydroponicFarmRenderer.renderWheat: each farm module draws its crop as two pairs of crossing
 * double-sided quads (a hash shape) scaled 0.65 and shifted into the cell, using the stage sprite chosen by the base
 * (TileEntityHydroponicBase.checkBlock:303-312). Melon and pumpkin stems use the stem sprite tinted yellow.
 * The frame's upper half (OBJ group ferma_2) is part of the block model here. Visual acceptance is UI_NOT_TESTED.
 */
public final class GSMachineRenderer implements BlockEntityRenderer<GSMachineBlockEntity> {
    private static final double FACTOR = 0.65D;

    public GSMachineRenderer(BlockEntityRendererProvider.Context context) { }

    /** GSUtils.getBlockTexture(block, "_stage_" + meta) mapped onto the 1.20 block textures. */
    public static ResourceLocation sprite(Item seed, int stage) {
        if (seed == Items.WHEAT_SEEDS) return block("wheat_stage" + Math.min(stage, 7));
        if (seed == Items.CARROT) return block("carrots_stage" + Math.min(stage, 3));
        if (seed == Items.POTATO) return block("potatoes_stage" + Math.min(stage, 3));
        if (seed == Items.BEETROOT_SEEDS) return block("beetroots_stage" + Math.min(stage, 3));
        if (seed == Items.BROWN_MUSHROOM) return block("brown_mushroom");
        if (seed == Items.RED_MUSHROOM) return block("red_mushroom");
        return block("melon_stem");
    }

    private static boolean stem(Item seed) { return seed == Items.MELON_SEEDS || seed == Items.PUMPKIN_SEEDS; }

    private static ResourceLocation block(String name) { return ResourceLocation.fromNamespaceAndPath("minecraft", "block/" + name); }

    @Override
    public void render(GSMachineBlockEntity machine, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (machine.kind() != GSMachineKind.HYDROPONIC_BASE || machine.getLevel() == null) return;
        var atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        var consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
        for (int module = 0; module < 3; module++) {
            var above = machine.getBlockPos().above(module + 1);
            if (!machine.getLevel().getBlockState(above).is(GSBlocks.MACHINES.get(GSMachineKind.HYDROPONIC_FARM).get())) break;
            Item seed = machine.cropItem(module);
            if (seed == null || machine.cropStage(module) < 0) continue;
            pose.pushPose();
            pose.translate(0.0D, module + 1, 0.0D);
            pose.scale((float)FACTOR, (float)FACTOR, (float)FACTOR);
            pose.translate(0.8F, -0.45F, 0.8F);
            float[] tint = stem(seed) ? new float[]{1F, 1F, 0F} : new float[]{1F, 1F, 1F};
            crop(pose, consumer, atlas.getSprite(sprite(seed, machine.cropStage(module))), tint,
                LevelRenderer.getLightColor(machine.getLevel(), above), overlay);
            pose.popPose();
        }
    }

    private static void crop(PoseStack pose, VertexConsumer out, TextureAtlasSprite sprite, float[] tint, int light, int overlay) {
        double x = 0.0D / FACTOR - 0.5D, y = 0.65D / FACTOR, z = 0.0D / FACTOR - 0.5D;
        var last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f n = last.normal();
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        // Planes at x = +-0.25 spanning z +-0.5, then at z = +-0.25 spanning x +-0.5, each drawn in both directions.
        double xa = x + 0.5D - 0.25D, xb = x + 0.5D + 0.25D, za = z + 0.5D - 0.5D, zb = z + 0.5D + 0.5D;
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xa, y, za, xa, y, zb);
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xa, y, zb, xa, y, za);
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xb, y, zb, xb, y, za);
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xb, y, za, xb, y, zb);
        xa = x + 0.5D - 0.5D;
        xb = x + 0.5D + 0.5D;
        za = z + 0.5D - 0.25D;
        zb = z + 0.5D + 0.25D;
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xa, y, za, xb, y, za);
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xb, y, za, xa, y, za);
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xb, y, zb, xa, y, zb);
        quad(out, m, n, tint, light, overlay, u0, u1, v0, v1, xa, y, zb, xb, y, zb);
    }

    /** Top-left, bottom-left, bottom-right, top-right, as the 1.12 tessellator wrote them (y + 1 is the top edge). */
    private static void quad(VertexConsumer out, Matrix4f m, Matrix3f n, float[] c, int light, int overlay,
                             float u0, float u1, float v0, float v1, double x0, double y, double z0, double x1, double y1, double z1) {
        vertex(out, m, n, c, light, overlay, x0, y + 1.0D, z0, u0, v0);
        vertex(out, m, n, c, light, overlay, x0, y, z0, u0, v1);
        vertex(out, m, n, c, light, overlay, x1, y, z1, u1, v1);
        vertex(out, m, n, c, light, overlay, x1, y + 1.0D, z1, u1, v0);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, Matrix3f n, float[] c, int light, int overlay,
                               double x, double y, double z, float u, float v) {
        out.vertex(m, (float)x, (float)y, (float)z).color(c[0], c[1], c[2], 1.0F).uv(u, v)
            .overlayCoords(overlay).uv2(light).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
