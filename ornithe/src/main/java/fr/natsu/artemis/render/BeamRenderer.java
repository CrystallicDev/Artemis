package fr.natsu.artemis.render;

import org.lwjgl.opengl.GL11;

import fr.natsu.artemis.module.beam.BeamState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;

public final class BeamRenderer {

    private static final int BEAM_HEIGHT = 256;
    private static final float CORE_HALF_WIDTH = 0.15F;
    private static final float HALO_HALF_WIDTH = 0.35F;
    private static final float CORE_ALPHA = 0.60F;
    private static final float HALO_ALPHA = 0.15F;

    private BeamRenderer() {
    }

    public static void render() {
        if (BeamState.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || mc.getCamera() == null) {
            return;
        }

        double camX = mc.getEntityRenderDispatcher().cameraX;
        double camY = mc.getEntityRenderDispatcher().cameraY;
        double camZ = mc.getEntityRenderDispatcher().cameraZ;

        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);
        GlStateManager.disableDepthTest();

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (BeamState.Beam beam : BeamState.all()) {
            addBeam(buffer, beam, camX, camY, camZ);
        }
        tesselator.end();

        GlStateManager.enableDepthTest();
        GlStateManager.depthMask(true);
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void addBeam(BufferBuilder buffer, BeamState.Beam beam,
                                double camX, double camY, double camZ) {
        float r = ((beam.argb >> 16) & 0xFF) / 255.0F;
        float g = ((beam.argb >> 8) & 0xFF) / 255.0F;
        float b = (beam.argb & 0xFF) / 255.0F;
        double cx = beam.x + 0.5D - camX;
        double cy = beam.y - camY;
        double cz = beam.z + 0.5D - camZ;

        crossedQuads(buffer, cx, cy, cz, CORE_HALF_WIDTH, r, g, b, CORE_ALPHA);
        crossedQuads(buffer, cx, cy, cz, HALO_HALF_WIDTH, r, g, b, HALO_ALPHA);
    }

    private static void crossedQuads(BufferBuilder buffer, double cx, double cy, double cz, float halfWidth,
                                     float r, float g, float b, float a) {
        double top = cy + BEAM_HEIGHT;
        buffer.vertex(cx - halfWidth, cy, cz).color(r, g, b, a).nextVertex();
        buffer.vertex(cx + halfWidth, cy, cz).color(r, g, b, a).nextVertex();
        buffer.vertex(cx + halfWidth, top, cz).color(r, g, b, a).nextVertex();
        buffer.vertex(cx - halfWidth, top, cz).color(r, g, b, a).nextVertex();
        buffer.vertex(cx, cy, cz - halfWidth).color(r, g, b, a).nextVertex();
        buffer.vertex(cx, cy, cz + halfWidth).color(r, g, b, a).nextVertex();
        buffer.vertex(cx, top, cz + halfWidth).color(r, g, b, a).nextVertex();
        buffer.vertex(cx, top, cz - halfWidth).color(r, g, b, a).nextVertex();
    }
}
