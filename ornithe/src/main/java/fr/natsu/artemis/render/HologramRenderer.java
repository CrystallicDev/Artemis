package fr.natsu.artemis.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import fr.natsu.artemis.module.hologram.HologramState;
import fr.natsu.artemis.module.nametag.AdventureText.Run;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;

/**
 * Draws the Apollo holograms with Lunar's exact anchoring: the bottom line sits one block above
 * the location, lines stack upward by 0.25 block, blank lines keep their slot.
 */
public final class HologramRenderer {

    private static final float TEXT_SCALE = 0.02666667F;
    private static final float LINE_SPACING_PX = 0.25F / TEXT_SCALE;
    private static final double LUNAR_Y_OFFSET = 1.0D;
    private static final double MAX_RENDER_DIST_SQ = 16384.0D;

    private HologramRenderer() {
    }

    public static void render() {
        if (HologramState.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || mc.getCamera() == null) {
            return;
        }

        double camX = mc.getEntityRenderDispatcher().cameraX;
        double camY = mc.getEntityRenderDispatcher().cameraY;
        double camZ = mc.getEntityRenderDispatcher().cameraZ;
        TextRenderer font = mc.textRenderer;

        for (HologramState.Hologram hologram : HologramState.all()) {
            double dx = hologram.x - camX;
            double dy = hologram.y - camY;
            double dz = hologram.z - camZ;
            if (dx * dx + dy * dy + dz * dz > MAX_RENDER_DIST_SQ) {
                continue;
            }
            render(mc, font, hologram, dx, dy, dz);
        }
    }

    private static void render(Minecraft mc, TextRenderer font, HologramState.Hologram hologram,
                               double dx, double dy, double dz) {
        int count = hologram.lines.size();

        GL11.glPushMatrix();
        GL11.glTranslated(dx, dy + LUNAR_Y_OFFSET, dz);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-mc.getEntityRenderDispatcher().cameraYaw, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(mc.getEntityRenderDispatcher().cameraPitch, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (hologram.showThroughWalls) {
            GL11.glDisable(GL11.GL_DEPTH_TEST);
        }

        for (int i = 0; i < count; i++) {
            List<Run> runs = hologram.lines.get(i);
            if (runs.isEmpty()) {
                continue;
            }
            int width = 0;
            for (Run run : runs) {
                width += font.getWidth(run.display);
            }
            int lineY = Math.round((i - (count - 1)) * LINE_SPACING_PX);
            int startX = -width / 2;

            if (hologram.showBackground) {
                drawBackground(startX - 1, lineY - 1, startX + width + 1, lineY + font.fontHeight);
            }

            int cursorX = startX;
            for (Run run : runs) {
                if (hologram.showShadow) {
                    font.drawWithShadow(run.display, cursorX, lineY, 0xFF000000 | run.rgb);
                } else {
                    font.draw(run.display, cursorX, lineY, run.rgb);
                }
                cursorX += font.getWidth(run.display);
            }
        }

        if (hologram.showThroughWalls) {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    private static void drawBackground(int x1, int y1, int x2, int y2) {
        GlStateManager.disableTexture();
        GlStateManager.color4f(0.0F, 0.0F, 0.0F, 0.25F);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1, y2);
        GL11.glVertex2f(x2, y2);
        GL11.glVertex2f(x2, y1);
        GL11.glVertex2f(x1, y1);
        GL11.glEnd();
        GlStateManager.enableTexture();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
