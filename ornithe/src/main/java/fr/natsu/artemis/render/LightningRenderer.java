package fr.natsu.artemis.render;

import java.util.List;
import java.util.Random;

import fr.natsu.artemis.module.lightning.LightningState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.entity.Entity;

/**
 * Draws the Artemis colored lightning bolts ({@link LightningState}) at the world-last anchor.
 *
 * <p>Replicates vanilla lightning geometry (4 layers x 3 segments x 8 nodes) in POSITION_COLOR
 * with two colors: a core (inner, bright layers) and an outer glow. The bolt's seed freezes its
 * shape for its whole lifetime. Blending is additive for the glow and reset to the default
 * afterwards so it does not linger in the GlStateManager cache.</p>
 */
public final class LightningRenderer {

    private static final float[] LAYER_ALPHA = {0.8F, 0.6F, 0.4F, 0.3F};

    private LightningRenderer() {
    }

    public static void render(float tickDelta) {
        if (LightningState.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity viewer = mc.getCamera();
        if (viewer == null || mc.world == null) {
            return;
        }
        List<LightningState.Bolt> bolts = LightningState.active();
        if (bolts.isEmpty()) {
            return;
        }
        double camX = viewer.prevX + (viewer.x - viewer.prevX) * tickDelta;
        double camY = viewer.prevY + (viewer.y - viewer.prevY) * tickDelta;
        double camZ = viewer.prevZ + (viewer.z - viewer.prevZ) * tickDelta;
        long now = System.currentTimeMillis();

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();

        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 1, 1, 0);

        for (LightningState.Bolt bolt : bolts) {
            float alpha = bolt.alpha(now);
            if (alpha <= 0.0F) {
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translated(bolt.x - camX, bolt.y - camY, bolt.z - camZ);
            renderBolt(tesselator, buffer, bolt, alpha);
            GlStateManager.popMatrix();
        }

        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderBolt(Tesselator tesselator, BufferBuilder buffer,
            LightningState.Bolt bolt, float alpha) {
        double[] baseX = new double[8];
        double[] baseZ = new double[8];
        double d0 = 0.0D;
        double d1 = 0.0D;
        Random random = new Random(bolt.seed);
        for (int i = 7; i >= 0; --i) {
            baseX[i] = d0;
            baseZ[i] = d1;
            d0 += random.nextInt(11) - 5;
            d1 += random.nextInt(11) - 5;
        }

        for (int layer = 0; layer < 4; ++layer) {
            Random layerRandom = new Random(bolt.seed);
            for (int segmentType = 0; segmentType < 3; ++segmentType) {
                int segmentStart = segmentType > 0 ? 7 - segmentType : 7;
                int segmentEnd = segmentType > 0 ? segmentStart - 2 : 0;
                double offsetX = baseX[segmentStart] - d0;
                double offsetZ = baseZ[segmentStart] - d1;
                for (int segment = segmentStart; segment >= segmentEnd; --segment) {
                    double prevOffsetX = offsetX;
                    double prevOffsetZ = offsetZ;
                    if (segmentType == 0) {
                        offsetX += layerRandom.nextInt(11) - 5;
                        offsetZ += layerRandom.nextInt(11) - 5;
                    } else {
                        offsetX += layerRandom.nextInt(31) - 15;
                        offsetZ += layerRandom.nextInt(31) - 15;
                    }

                    float red = layer < 2 ? bolt.coreRed : bolt.mainRed;
                    float green = layer < 2 ? bolt.coreGreen : bolt.mainGreen;
                    float blue = layer < 2 ? bolt.coreBlue : bolt.mainBlue;
                    float layerAlpha = alpha * LAYER_ALPHA[layer];
                    double width1 = 0.1D + layer * 0.2D;
                    double width2 = 0.1D + layer * 0.2D;
                    if (segmentType == 0) {
                        width1 *= segment * 0.1D + 1.0D;
                        width2 *= (segment - 1) * 0.1D + 1.0D;
                    }

                    buffer.begin(5, DefaultVertexFormat.POSITION_COLOR);
                    for (int corner = 0; corner < 5; ++corner) {
                        double x1 = 0.5D - width1;
                        double z1 = 0.5D - width1;
                        double x2 = 0.5D - width2;
                        double z2 = 0.5D - width2;
                        if (corner == 1 || corner == 2) {
                            x1 += width1 * 2.0D;
                            x2 += width2 * 2.0D;
                        }
                        if (corner == 2 || corner == 3) {
                            z1 += width1 * 2.0D;
                            z2 += width2 * 2.0D;
                        }
                        buffer.vertex(x2 + offsetX, segment * 16, z2 + offsetZ)
                            .color(red, green, blue, layerAlpha).nextVertex();
                        buffer.vertex(x1 + prevOffsetX, (segment + 1) * 16, z1 + prevOffsetZ)
                            .color(red, green, blue, layerAlpha).nextVertex();
                    }
                    tesselator.end();
                }
            }
        }
    }
}
