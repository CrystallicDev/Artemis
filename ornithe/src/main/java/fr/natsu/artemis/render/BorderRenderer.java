package fr.natsu.artemis.render;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import fr.natsu.artemis.module.border.BorderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.resource.Identifier;

public final class BorderRenderer {

    private static final Identifier FORCEFIELD = new Identifier("textures/misc/forcefield.png");

    private BorderRenderer() {
    }

    public static void render() {
        if (BorderState.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || mc.getCamera() == null) {
            return;
        }

        double camX = mc.getEntityRenderDispatcher().cameraX;
        double camY = mc.getEntityRenderDispatcher().cameraY;
        double camZ = mc.getEntityRenderDispatcher().cameraZ;
        double renderDistance = mc.options.viewDistance * 16.0D;
        float scroll = (float) (System.currentTimeMillis() % 3000L) / 3000.0F;

        GlStateManager.activeTexture(GL13.GL_TEXTURE0);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO);
        mc.getTextureManager().bind(FORCEFIELD);
        GlStateManager.depthMask(false);
        GlStateManager.polygonOffset(-3.0F, -3.0F);
        GlStateManager.enablePolygonOffset();
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.enableAlphaTest();
        GlStateManager.disableCull();

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();
        for (BorderState.Border border : BorderState.all()) {
            double[] b = border.bounds();
            int argb = border.argb;
            int alpha = (argb >>> 24) & 0xFF;
            GlStateManager.color4f(((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F,
                (argb & 0xFF) / 255.0F, alpha == 0 ? 1.0F : alpha / 255.0F);

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX);
            wallAlongX(buffer, b[1], b[0], b[2], camX, camY, camZ, renderDistance, scroll);
            wallAlongX(buffer, b[3], b[0], b[2], camX, camY, camZ, renderDistance, scroll);
            wallAlongZ(buffer, b[0], b[1], b[3], camX, camY, camZ, renderDistance, scroll);
            wallAlongZ(buffer, b[2], b[1], b[3], camX, camY, camZ, renderDistance, scroll);
            tesselator.end();
        }

        GlStateManager.enableCull();
        GlStateManager.polygonOffset(0.0F, 0.0F);
        GlStateManager.disablePolygonOffset();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void wallAlongX(BufferBuilder buffer, double z, double x0, double x1,
                                   double camX, double camY, double camZ,
                                   double renderDistance, float scroll) {
        double lo = Math.max(x0, camX - renderDistance);
        double hi = Math.min(x1, camX + renderDistance);
        double topY = 256.0D - camY;
        double botY = -camY;
        double wz = z - camZ;
        float u = 0.0F;
        for (double x = lo; x < hi; x += 1.0D, u += 0.5F) {
            double seg = Math.min(1.0D, hi - x);
            float uSeg = (float) (seg * 0.5D);
            double wx0 = x - camX;
            double wx1 = x + seg - camX;
            buffer.vertex(wx0, topY, wz).texture(scroll + u, scroll).nextVertex();
            buffer.vertex(wx1, topY, wz).texture(scroll + u + uSeg, scroll).nextVertex();
            buffer.vertex(wx1, botY, wz).texture(scroll + u + uSeg, scroll + 128.0F).nextVertex();
            buffer.vertex(wx0, botY, wz).texture(scroll + u, scroll + 128.0F).nextVertex();
        }
    }

    private static void wallAlongZ(BufferBuilder buffer, double x, double z0, double z1,
                                   double camX, double camY, double camZ,
                                   double renderDistance, float scroll) {
        double lo = Math.max(z0, camZ - renderDistance);
        double hi = Math.min(z1, camZ + renderDistance);
        double topY = 256.0D - camY;
        double botY = -camY;
        double wx = x - camX;
        float u = 0.0F;
        for (double z = lo; z < hi; z += 1.0D, u += 0.5F) {
            double seg = Math.min(1.0D, hi - z);
            float uSeg = (float) (seg * 0.5D);
            double wz0 = z - camZ;
            double wz1 = z + seg - camZ;
            buffer.vertex(wx, topY, wz0).texture(scroll + u, scroll).nextVertex();
            buffer.vertex(wx, topY, wz1).texture(scroll + u + uSeg, scroll).nextVertex();
            buffer.vertex(wx, botY, wz1).texture(scroll + u + uSeg, scroll + 128.0F).nextVertex();
            buffer.vertex(wx, botY, wz0).texture(scroll + u, scroll + 128.0F).nextVertex();
        }
    }
}
