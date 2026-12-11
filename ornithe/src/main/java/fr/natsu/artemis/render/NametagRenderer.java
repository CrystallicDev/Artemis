package fr.natsu.artemis.render;

import java.util.List;

import org.lwjgl.opengl.GL11;

import fr.natsu.artemis.module.nametag.AdventureText;
import fr.natsu.artemis.module.nametag.NametagState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.player.PlayerEntity;

/**
 * Draws the Apollo nametags above players, replacing the vanilla nametag. Same two-pass scheme as
 * the Forge renderer: a faint pass without depth test (visible through walls, vanilla alpha 0x20),
 * then a depth-tested full pass.
 */
public final class NametagRenderer {

    private static final float TEXT_SCALE = 0.02666667F;
    private static final double MAX_RENDER_DIST_SQ = 4096.0D;

    private NametagRenderer() {
    }

    /** Renders the Apollo nametag if the player has one; true = the vanilla tag must be cancelled. */
    public static boolean tryRender(LivingEntity entity, double x, double y, double z) {
        if (!(entity instanceof PlayerEntity)) {
            return false;
        }
        PlayerEntity player = (PlayerEntity) entity;
        List<List<AdventureText.Run>> lines = NametagState.get(player.getUuid());
        if (lines == null || lines.isEmpty()) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && mc.options.perspective == 0) {
            return false;
        }
        if (mc.getCamera() == null || player.squaredDistanceTo(mc.getCamera()) > MAX_RENDER_DIST_SQ) {
            return false;
        }

        render(mc, player, lines, x, y, z);
        return true;
    }

    private static void render(Minecraft mc, PlayerEntity player, List<List<AdventureText.Run>> lines,
                               double x, double y, double z) {
        TextRenderer font = mc.textRenderer;

        float baseOffset = player.height + 0.5F;
        int lineHeight = font.fontHeight + 1;
        int count = lines.size();

        GL11.glPushMatrix();
        GL11.glTranslated(x, y + baseOffset, z);
        GL11.glNormal3f(0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-mc.getEntityRenderDispatcher().cameraYaw, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(mc.getEntityRenderDispatcher().cameraPitch, 1.0F, 0.0F, 0.0F);
        GL11.glScalef(-TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        for (int i = 0; i < count; i++) {
            List<AdventureText.Run> runs = lines.get(i);

            int width = 0;
            for (AdventureText.Run run : runs) {
                width += font.getWidth(run.display);
            }

            int lineY = -i * lineHeight;
            int startX = -width / 2;

            drawBackground(startX - 1, lineY - 1, startX + width + 1, lineY + font.fontHeight);

            int cursorX = startX;
            for (AdventureText.Run run : runs) {
                font.draw(run.display, cursorX, lineY, (run.rgb & 0xFFFFFF) | 0x20000000);
                cursorX += font.getWidth(run.display);
            }

            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            cursorX = startX;
            for (AdventureText.Run run : runs) {
                font.draw(run.display, cursorX, lineY, run.rgb);
                cursorX += font.getWidth(run.display);
            }
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
        }

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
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
