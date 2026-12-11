package fr.natsu.artemis.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import fr.natsu.artemis.module.waypoint.WaypointState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.entity.Entity;

/**
 * Draws the Apollo waypoints: a colored vertical beam (beacon) at the block, and a label (name +
 * distance) projected to the screen, clamped to the edge when the waypoint is off-screen. Called
 * at the end of the world pass, right before the hand, like Forge's RenderWorldLastEvent.
 */
public final class WaypointRenderer {

    private static final float BEAM_HALF_WIDTH = 0.15F;
    private static final float BEAM_HEIGHT = 300.0F;
    private static final float BEAM_ALPHA = 0.4F;
    private static final float EDGE_MARGIN = 16.0F;
    private static final double LABEL_HEIGHT = 1.6D;

    private WaypointRenderer() {
    }

    public static void render() {
        if (WaypointState.all().isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Entity viewer = mc.getCamera();
        if (viewer == null) {
            return;
        }

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        double camX = dispatcher.cameraX;
        double camY = dispatcher.cameraY;
        double camZ = dispatcher.cameraZ;
        Window window = new Window(mc);

        List<Object[]> labels = new ArrayList<>();
        for (WaypointState.Waypoint waypoint : WaypointState.all()) {
            if (waypoint.hidden) {
                continue;
            }
            double cx = waypoint.x + 0.5D - camX;
            double cy = waypoint.y - camY;
            double cz = waypoint.z + 0.5D - camZ;

            if (waypoint.showBeam) {
                renderBeam(cx, cy, cz, waypoint.colorArgb);
            }
            if (waypoint.highlightBlock) {
                renderBlockHighlight(waypoint.x - camX, waypoint.y - camY,
                    waypoint.z - camZ, waypoint.colorArgb, waypoint.lineWidth);
            }

            if (!waypoint.showText) {
                continue;
            }
            double[] screen = project(cx, cy + LABEL_HEIGHT, cz, window);
            if (screen != null) {
                int distance = (int) Math.round(viewer.distanceTo(
                    waypoint.x + 0.5D, waypoint.y, waypoint.z + 0.5D));
                labels.add(new Object[] {(int) screen[0], (int) screen[1], waypoint, distance});
            }
        }

        if (labels.isEmpty()) {
            return;
        }

        int screenWidth = window.getWidth();
        int screenHeight = window.getHeight();
        setupOverlay(window);
        TextRenderer font = mc.textRenderer;
        for (Object[] label : labels) {
            int x = (int) Math.max(EDGE_MARGIN, Math.min(screenWidth - EDGE_MARGIN, (Integer) label[0]));
            int y = (int) Math.max(EDGE_MARGIN, Math.min(screenHeight - EDGE_MARGIN, (Integer) label[1]));
            WaypointState.Waypoint waypoint = (WaypointState.Waypoint) label[2];
            int distance = (Integer) label[3];

            int nameColor = 0xFF000000 | (waypoint.colorArgb & 0xFFFFFF);
            font.drawWithShadow(waypoint.name, x - font.getWidth(waypoint.name) / 2.0F, y, nameColor);
            if (waypoint.showDistance) {
                String dist = "(" + distance + "m)";
                font.drawWithShadow(dist, x - font.getWidth(dist) / 2.0F, y + 10.0F, 0xFFFFFFFF);
            }
        }
        cleanupOverlay();
    }

    private static void renderBeam(double rx, double ry, double rz, int argb) {
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        GlStateManager.pushMatrix();
        GlStateManager.translated(rx, ry, rz);
        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.disableDepthTest();

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.vertex(-BEAM_HALF_WIDTH, 0.0D, 0.0D).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(BEAM_HALF_WIDTH, 0.0D, 0.0D).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(BEAM_HALF_WIDTH, BEAM_HEIGHT, 0.0D).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(-BEAM_HALF_WIDTH, BEAM_HEIGHT, 0.0D).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(0.0D, 0.0D, -BEAM_HALF_WIDTH).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(0.0D, 0.0D, BEAM_HALF_WIDTH).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(0.0D, BEAM_HEIGHT, BEAM_HALF_WIDTH).color(r, g, b, BEAM_ALPHA).nextVertex();
        buffer.vertex(0.0D, BEAM_HEIGHT, -BEAM_HALF_WIDTH).color(r, g, b, BEAM_ALPHA).nextVertex();
        tesselator.end();

        GlStateManager.enableDepthTest();
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private static void renderBlockHighlight(double rx, double ry, double rz, int argb, float lineWidth) {
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        GlStateManager.pushMatrix();
        GlStateManager.translated(rx, ry, rz);
        GlStateManager.disableTexture();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.disableDepthTest();
        GL11.glLineWidth(lineWidth <= 0.0F ? 2.0F : lineWidth);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormat.POSITION_COLOR);
        edge(buffer, 0, 0, 0, 1, 0, 0, r, g, b);
        edge(buffer, 1, 0, 0, 1, 0, 1, r, g, b);
        edge(buffer, 1, 0, 1, 0, 0, 1, r, g, b);
        edge(buffer, 0, 0, 1, 0, 0, 0, r, g, b);
        edge(buffer, 0, 1, 0, 1, 1, 0, r, g, b);
        edge(buffer, 1, 1, 0, 1, 1, 1, r, g, b);
        edge(buffer, 1, 1, 1, 0, 1, 1, r, g, b);
        edge(buffer, 0, 1, 1, 0, 1, 0, r, g, b);
        edge(buffer, 0, 0, 0, 0, 1, 0, r, g, b);
        edge(buffer, 1, 0, 0, 1, 1, 0, r, g, b);
        edge(buffer, 1, 0, 1, 1, 1, 1, r, g, b);
        edge(buffer, 0, 0, 1, 0, 1, 1, r, g, b);
        tesselator.end();

        GlStateManager.enableDepthTest();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture();
        GL11.glLineWidth(1.0F);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }

    private static void edge(BufferBuilder buffer, double x1, double y1, double z1,
                             double x2, double y2, double z2, float r, float g, float b) {
        buffer.vertex(x1, y1, z1).color(r, g, b, 1.0F).nextVertex();
        buffer.vertex(x2, y2, z2).color(r, g, b, 1.0F).nextVertex();
    }

    private static final FloatBuffer MODELVIEW_BUF = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION_BUF = BufferUtils.createFloatBuffer(16);
    private static final IntBuffer VIEWPORT_BUF = BufferUtils.createIntBuffer(16);
    private static final float[] MODELVIEW = new float[16];
    private static final float[] PROJECTION = new float[16];
    private static final int[] VIEWPORT = new int[4];

    private static double[] project(double x, double y, double z, Window window) {
        MODELVIEW_BUF.clear();
        PROJECTION_BUF.clear();
        VIEWPORT_BUF.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW_BUF);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION_BUF);
        GL11.glGetInteger(GL11.GL_VIEWPORT, VIEWPORT_BUF);
        MODELVIEW_BUF.get(MODELVIEW);
        PROJECTION_BUF.get(PROJECTION);
        VIEWPORT_BUF.get(VIEWPORT);

        float ex = MODELVIEW[0] * (float) x + MODELVIEW[4] * (float) y + MODELVIEW[8] * (float) z + MODELVIEW[12];
        float ey = MODELVIEW[1] * (float) x + MODELVIEW[5] * (float) y + MODELVIEW[9] * (float) z + MODELVIEW[13];
        float ez = MODELVIEW[2] * (float) x + MODELVIEW[6] * (float) y + MODELVIEW[10] * (float) z + MODELVIEW[14];
        float ew = MODELVIEW[3] * (float) x + MODELVIEW[7] * (float) y + MODELVIEW[11] * (float) z + MODELVIEW[15];

        float cx = PROJECTION[0] * ex + PROJECTION[4] * ey + PROJECTION[8] * ez + PROJECTION[12] * ew;
        float cy = PROJECTION[1] * ex + PROJECTION[5] * ey + PROJECTION[9] * ez + PROJECTION[13] * ew;
        float cw = PROJECTION[3] * ex + PROJECTION[7] * ey + PROJECTION[11] * ez + PROJECTION[15] * ew;

        if (cw <= 1.0E-4F) {
            return null;
        }

        float ndcX = cx / cw;
        float ndcY = cy / cw;
        float winX = VIEWPORT[0] + VIEWPORT[2] * (ndcX + 1.0F) / 2.0F;
        float winY = VIEWPORT[1] + VIEWPORT[3] * (ndcY + 1.0F) / 2.0F;

        double screenX = (winX / VIEWPORT[2]) * window.getWidth();
        double screenY = window.getHeight() - (winY / VIEWPORT[3]) * window.getHeight();
        return new double[] {screenX, screenY};
    }

    private static void setupOverlay(Window window) {
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0.0D, window.getWidth(), window.getHeight(), 0.0D, -1.0D, 1.0D);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GlStateManager.disableDepthTest();
        GlStateManager.disableLighting();
    }

    private static void cleanupOverlay() {
        GlStateManager.enableDepthTest();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();
    }
}
