package fr.natsu.artemis.render;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import fr.natsu.artemis.module.team.TeamState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.network.PlayerInfo;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Draws the TeamView markers Lunar-style: a small caret pointing down in the marker color above
 * each tagged teammate's head, visible through blocks, with the distance and, when aimed at, the
 * teammate's name.
 */
public final class TeamRenderer {

    private static final double MARKER_HEIGHT = 2.9D;
    private static final int ARROW_HEIGHT = 4;
    private static final int ARROW_THICKNESS = 1;
    private static final float ARROW_SLOPE = 1.0F;
    private static final double DISTANCE_TEXT_THRESHOLD = 50.0D;
    private static final double AIM_DOT_THRESHOLD = 0.99D;
    private static final int LABEL_ARGB = 0x78FFFFFF;

    private TeamRenderer() {
    }

    public static void render(float tickDelta) {
        List<TeamState.Member> members = TeamState.members();
        if (members.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Entity viewer = mc.getCamera();
        if (viewer == null || mc.player == null) {
            return;
        }

        double camX = mc.getEntityRenderDispatcher().cameraX;
        double camY = mc.getEntityRenderDispatcher().cameraY;
        double camZ = mc.getEntityRenderDispatcher().cameraZ;
        Window window = new Window(mc);

        Vec3d eye = viewer.getEyePosition(tickDelta);
        Vec3d look = viewer.getRotationVector(tickDelta);
        List<Marker> markers = new ArrayList<>();
        for (TeamState.Member member : members) {
            if (member.uuid.equals(mc.player.getUuid())) {
                continue;
            }

            double px = member.x;
            double py = member.y;
            double pz = member.z;
            PlayerEntity entity = findPlayer(mc, member.uuid);
            if (entity != null) {
                px = entity.prevX + (entity.x - entity.prevX) * tickDelta;
                py = entity.prevY + (entity.y - entity.prevY) * tickDelta;
                pz = entity.prevZ + (entity.z - entity.prevZ) * tickDelta;
            }

            double[] screen = project(
                px - camX,
                py + MARKER_HEIGHT - camY,
                pz - camZ,
                window);
            if (screen != null) {
                int argb = member.markerArgb;
                if ((argb >>> 24) == 0) {
                    argb |= 0xFF000000;
                }
                int distance = (int) Math.round(viewer.distanceTo(px, py, pz));
                Vec3d direction = new Vec3d(px - eye.x, py + MARKER_HEIGHT - eye.y,
                    pz - eye.z).normalize();
                boolean aimed = look.dot(direction) > AIM_DOT_THRESHOLD;
                markers.add(new Marker((int) screen[0], (int) screen[1], argb, distance,
                    aimed ? displayName(mc, member.uuid, entity) : null));
            }
        }

        if (markers.isEmpty()) {
            return;
        }

        setupOverlay(window);
        TextRenderer font = mc.textRenderer;
        for (Marker marker : markers) {
            drawArrow(marker.x, marker.y, marker.argb);
            if (marker.distance > DISTANCE_TEXT_THRESHOLD) {
                GlStateManager.enableBlend();
                GlStateManager.blendFuncSeparate(770, 771, 1, 0);
                String label = "(" + marker.distance + "m)";
                float labelY = marker.y + 2.0F;
                font.drawWithShadow(label, marker.x - font.getWidth(label) / 2.0F, labelY, LABEL_ARGB);
                if (marker.name != null) {
                    font.drawWithShadow(marker.name,
                        marker.x - font.getWidth(marker.name) / 2.0F,
                        labelY + font.fontHeight + 1, LABEL_ARGB);
                }
                GlStateManager.disableBlend();
            }
        }
        cleanupOverlay();
    }

    private static PlayerEntity findPlayer(Minecraft mc, UUID uuid) {
        if (mc.world == null) {
            return null;
        }
        for (PlayerEntity player : mc.world.players) {
            if (player.getUuid().equals(uuid)) {
                return player;
            }
        }
        return null;
    }

    private static final class Marker {
        final int x;
        final int y;
        final int argb;
        final int distance;
        final String name;

        Marker(int x, int y, int argb, int distance, String name) {
            this.x = x;
            this.y = y;
            this.argb = argb;
            this.distance = distance;
            this.name = name;
        }
    }

    private static String displayName(Minecraft mc, UUID uuid, PlayerEntity entity) {
        if (entity != null) {
            return entity.getDisplayName().getFormattedString();
        }
        if (mc.getNetworkHandler() == null) {
            return null;
        }
        PlayerInfo info = mc.getNetworkHandler().getOnlinePlayer(uuid);
        return info == null ? null : mc.gui.getPlayerTabOverlay().getDisplayName(info);
    }

    private static void drawArrow(int cx, int cy, int argb) {
        int top = cy - ARROW_HEIGHT;
        for (int row = 0; row < ARROW_HEIGHT; row++) {
            int offset = Math.round((ARROW_HEIGHT - 1 - row) * ARROW_SLOPE);
            int y = top + row;
            GuiElement.fill(cx - offset - ARROW_THICKNESS, y, cx - offset + ARROW_THICKNESS, y + 1, argb);
            GuiElement.fill(cx + offset - ARROW_THICKNESS, y, cx + offset + ARROW_THICKNESS, y + 1, argb);
        }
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
