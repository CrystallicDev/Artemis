package fr.natsu.artemis.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import fr.natsu.artemis.module.marker.MarkerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.entity.Entity;
import net.minecraft.resource.Identifier;

/**
 * Full render of the Apollo markers: an icon derived from the target (item, player head, or a
 * generic diamond) with info lines (description, owner, coordinates, distance) whose visibility
 * follows the marker's display conditions (HOVER = only when looked at).
 */
public final class MarkerRenderer {

    private static final double MARKER_HEIGHT = 0.5D;
    private static final float HOVER_RADIUS = 28.0F;
    private static final int LINE_HEIGHT = 10;

    private MarkerRenderer() {
    }

    public static void render() {
        if (MarkerState.all().isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Entity viewer = mc.getCamera();
        if (viewer == null) {
            return;
        }

        double camX = mc.getEntityRenderDispatcher().cameraX;
        double camY = mc.getEntityRenderDispatcher().cameraY;
        double camZ = mc.getEntityRenderDispatcher().cameraZ;
        Window window = new Window(mc);
        float centerX = window.getWidth() / 2.0F;
        float centerY = window.getHeight() / 2.0F;

        List<Object[]> visible = new ArrayList<>();
        for (MarkerState.Marker marker : MarkerState.all()) {
            double[] screen = project(
                marker.x - camX,
                marker.y + MARKER_HEIGHT - camY,
                marker.z - camZ,
                window);
            if (screen == null) {
                continue;
            }
            int distance = (int) Math.round(viewer.distanceTo(marker.x, marker.y, marker.z));
            boolean hovered = Math.hypot(screen[0] - centerX, screen[1] - centerY) < HOVER_RADIUS;
            visible.add(new Object[] {(int) screen[0], (int) screen[1], marker, distance, hovered});
        }

        if (visible.isEmpty()) {
            return;
        }

        setupOverlay(window);
        TextRenderer font = mc.textRenderer;
        for (Object[] entry : visible) {
            drawMarker(mc, font, (int) entry[0], (int) entry[1], (MarkerState.Marker) entry[2],
                (Integer) entry[3], (Boolean) entry[4]);
        }
        cleanupOverlay();
    }

    private static void drawMarker(Minecraft mc, TextRenderer font, int x, int y, MarkerState.Marker marker,
                                   int distance, boolean hovered) {
        int radius = Math.max(4, Math.round(5 * marker.scale));

        drawDiamond(x, y, radius + 1, 0xFF000000);
        drawDiamond(x, y, radius, opaque(marker.iconArgb));

        int lineY = y + radius + 4;
        if (shouldShow(marker.showDescription, hovered)) {
            lineY = drawDescriptionLine(mc, font, marker, x, lineY);
        }
        if (shouldShow(marker.showOwner, hovered) && !marker.ownerName.isEmpty()) {
            boolean head = marker.ownerDisplay == MarkerState.OWNER_HEAD;
            lineY = drawHeadNameLine(mc, font, head, marker.ownerName, marker.ownerName, x, lineY,
                0xFFFFFFFF, marker.textShadow);
        }
        if (shouldShow(marker.showCoordinates, hovered)) {
            String coords = (int) marker.x + ", " + (int) marker.y + ", " + (int) marker.z;
            lineY = drawLine(font, coords, x, lineY, 0xFFAAAAAA, marker.textShadow);
        }
        if (shouldShow(marker.showDistance, hovered)) {
            drawLine(font, "(" + distance + "m)", x, lineY, 0xFFFFFFFF, marker.textShadow);
        }
    }

    private static void drawDiamond(int cx, int cy, int radius, int argb) {
        for (int dy = -radius; dy <= radius; dy++) {
            int halfWidth = radius - Math.abs(dy);
            GuiElement.fill(cx - halfWidth, cy + dy, cx + halfWidth + 1, cy + dy + 1, argb);
        }
    }

    private static int drawDescriptionLine(Minecraft mc, TextRenderer font, MarkerState.Marker marker, int x, int y) {
        MarkerState.Target target = marker.target;
        int color = opaque(marker.iconArgb);
        switch (target.type) {
            case MarkerState.TARGET_PLAYER: {
                String name = target.playerName != null ? target.playerName : marker.id;
                return drawHeadNameLine(mc, font, true, target.playerName, name, x, y, color, marker.textShadow);
            }
            case MarkerState.TARGET_ITEM:
            case MarkerState.TARGET_BLOCK:
                if (target.item != null) {
                    return drawItemNameLine(mc, font, target.item, marker.id, x, y, color, marker.textShadow);
                }
                break;
            default:
                break;
        }
        return drawLine(font, marker.id, x, y, color, marker.textShadow);
    }

    private static int drawHeadNameLine(Minecraft mc, TextRenderer font, boolean showHead, String skinName,
                                        String text, int x, int y, int color, boolean shadow) {
        if (!showHead) {
            return drawLine(font, text, x, y, color, shadow);
        }
        int icon = font.fontHeight;
        int total = icon + 2 + font.getWidth(text);
        int startX = x - total / 2;
        drawPlayerHead(mc, skinName, startX, y, icon);
        drawText(font, text, startX + icon + 2, y, color, shadow);
        return y + LINE_HEIGHT;
    }

    private static int drawItemNameLine(Minecraft mc, TextRenderer font, net.minecraft.item.ItemStack stack,
                                        String text, int x, int y, int color, boolean shadow) {
        int icon = font.fontHeight + 2;
        int total = icon + 2 + font.getWidth(text);
        int startX = x - total / 2;
        drawItem(mc, stack, startX, y - 1, icon);
        drawText(font, text, startX + icon + 2, y, color, shadow);
        return y + LINE_HEIGHT;
    }

    private static void drawItem(Minecraft mc, net.minecraft.item.ItemStack stack, int x, int y, int size) {
        float scale = size / 16.0F;
        GlStateManager.pushMatrix();
        GlStateManager.translatef(x, y, 0.0F);
        GlStateManager.scalef(scale, scale, 1.0F);
        GlStateManager.enableDepthTest();
        GlStateManager.enableRescaleNormal();
        Lighting.turnOnGui();
        mc.getItemRenderer().renderGuiItem(stack, 0, 0);
        Lighting.turnOff();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepthTest();
        GlStateManager.popMatrix();
    }

    private static void drawPlayerHead(Minecraft mc, String name, int x, int y, int size) {
        Identifier skin = ClientPlayerEntity.getSkinTextureLocation(name == null ? "" : name);
        mc.getTextureManager().bind(skin);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GuiElement.drawTexture(x, y, 8.0F, 8.0F, 8, 8, size, size, 64.0F, 64.0F);
        GuiElement.drawTexture(x, y, 40.0F, 8.0F, 8, 8, size, size, 64.0F, 64.0F);
    }

    private static void drawText(TextRenderer font, String text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawWithShadow(text, x, y, color);
        } else {
            font.draw(text, x, y, color);
        }
    }

    private static int drawLine(TextRenderer font, String text, int x, int y, int color, boolean shadow) {
        float lineX = x - font.getWidth(text) / 2.0F;
        if (shadow) {
            font.drawWithShadow(text, lineX, y, color);
        } else {
            font.draw(text, (int) lineX, y, color);
        }
        return y + LINE_HEIGHT;
    }

    private static boolean shouldShow(int condition, boolean hovered) {
        if (condition == MarkerState.COND_ALWAYS) {
            return true;
        }
        if (condition == MarkerState.COND_NEVER) {
            return false;
        }
        return hovered;
    }

    private static int opaque(int argb) {
        return 0xFF000000 | (argb & 0xFFFFFF);
    }

    private static double[] project(double x, double y, double z, Window window) {
        FloatBuffer modelView = BufferUtils.createFloatBuffer(16);
        FloatBuffer projection = BufferUtils.createFloatBuffer(16);
        IntBuffer viewport = BufferUtils.createIntBuffer(16);
        FloatBuffer win = BufferUtils.createFloatBuffer(3);

        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelView);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);

        if (!GLU.gluProject((float) x, (float) y, (float) z, modelView, projection, viewport, win)) {
            return null;
        }
        float winZ = win.get(2);
        if (winZ < 0.0F || winZ > 1.0F) {
            return null;
        }

        double screenX = (win.get(0) / viewport.get(2)) * window.getWidth();
        double screenY = window.getHeight() - (win.get(1) / viewport.get(3)) * window.getHeight();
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
