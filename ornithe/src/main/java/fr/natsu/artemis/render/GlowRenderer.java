package fr.natsu.artemis.render;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import fr.natsu.artemis.ArtemisOrnithe;
import fr.natsu.artemis.module.glow.GlowState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;

/**
 * Apollo glow, same two passes as the Forge mod: the glowing players are re-rendered flat-colored
 * into an offscreen framebuffer (solid render), then a Sobel shader extracts and composites the
 * outline over the world. Both run at the world-last anchor, under the hand and the HUD.
 */
public final class GlowRenderer {

    private static OutlineShader outlineShader;
    private static GlowFramebuffer outlineFramebuffer;
    private static boolean shaderFailed;

    public static boolean isRenderingOutline = false;

    private static final boolean DISABLED = Boolean.getBoolean("artemis.glow.off");
    private static final boolean FORCED = Boolean.getBoolean("artemis.glow.force");

    private static Boolean swansong;
    private static boolean foundOneToRender = false;
    private static int lastWidth = 0;
    private static int lastHeight = 0;

    private GlowRenderer() {
    }

    private static void ensureInitialised() {
        Minecraft mc = Minecraft.getInstance();

        if (outlineShader == null && !shaderFailed) {
            try {
                outlineShader = new OutlineShader(
                    "shaders/program/outline_vertex.vsh",
                    "shaders/program/outline_fragment.fsh");
            } catch (Exception e) {
                shaderFailed = true;
                ArtemisOrnithe.LOGGER.error("[Glow] could not load the outline shader", e);
                return;
            }
        }

        if (outlineFramebuffer == null || mc.width != lastWidth || mc.height != lastHeight) {
            if (outlineFramebuffer != null) {
                outlineFramebuffer.cleanup();
            }
            outlineFramebuffer = new GlowFramebuffer(mc.width, mc.height);
            lastWidth = mc.width;
            lastHeight = mc.height;
        }
    }

    private static boolean isReady() {
        return outlineShader != null && outlineFramebuffer != null;
    }

    public static void render(float tickDelta) {
        if (DISABLED || !glCompatible()) {
            return;
        }
        renderEntitiesToFramebuffer(tickDelta);
        displayFramebuffer();
    }

    /**
     * The outline pass needs real legacy GL: under swansong (cera's shader engine, OneClient), the
     * world lives in its G-buffers, entity draws are deferred into its state graph and our Sobel
     * composite would paint an opaque quad into its pipeline (verified: full black screen). Until
     * the glow is reimplemented against that pipeline, it stays off when swansong is present.
     */
    private static boolean glCompatible() {
        if (swansong == null) {
            boolean present;
            try {
                Class.forName("com.ventooth.swansong.shader.ShaderEngine", false,
                    GlowRenderer.class.getClassLoader());
                present = true;
            } catch (Throwable t) {
                present = false;
            }
            swansong = present;
            if (present && !FORCED) {
                ArtemisOrnithe.LOGGER.info(
                    "[Glow] swansong (cera) detected: Apollo glow disabled on this GL pipeline");
            }
        }
        return !swansong || FORCED;
    }

    private static void renderEntitiesToFramebuffer(float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || GlowState.isEmpty()) {
            return;
        }

        ensureInitialised();
        if (!isReady()) {
            return;
        }

        GlStateManager.depthFunc(519);
        GlStateManager.disableFog();
        outlineFramebuffer.bindFramebuffer();
        Lighting.turnOff();
        mc.getEntityRenderDispatcher().setSolidRender(true);
        isRenderingOutline = true;

        for (Entity entity : mc.world.entities) {
            if (shouldRenderEntity(mc, entity)) {
                foundOneToRender = true;
                mc.getEntityRenderDispatcher().render(entity, tickDelta);
            }
        }

        mc.getEntityRenderDispatcher().setSolidRender(false);
        isRenderingOutline = false;
        Lighting.turnOn();
        GlStateManager.depthMask(false);

        GlStateManager.enableLighting();
        GlStateManager.depthMask(true);

        outlineFramebuffer.unbindFramebuffer();

        GlStateManager.enableFog();
        GlStateManager.disableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.enableColorMaterial();
        GlStateManager.depthFunc(515);
        GlStateManager.enableDepthTest();
        GlStateManager.enableAlphaTest();
    }

    private static boolean shouldRenderEntity(Minecraft mc, Entity entity) {
        if (!(entity instanceof PlayerEntity)) {
            return false;
        }
        if (entity == mc.getCamera() && mc.options.perspective == 0) {
            return false;
        }
        PlayerEntity player = (PlayerEntity) entity;
        if (player.isSpectator() || player.isInvisible()) {
            return false;
        }
        return GlowState.isGlowing(player.getUuid());
    }

    private static void displayFramebuffer() {
        if (!foundOneToRender || !isReady()) {
            foundOneToRender = false;
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0, mc.width, mc.height, 0, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_FOG);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // Polydium garde parfois un programme lie entre deux passes : on restaure le SIEN, pas 0.
        int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        outlineShader.bind();
        GL20.glUniform1i(outlineShader.getUniform("texture"), 0);
        int resolutionUniform = outlineShader.getUniform("resolution");
        if (resolutionUniform != -1) {
            GL20.glUniform2f(resolutionUniform, (float) mc.width, (float) mc.height);
        }

        renderFullscreenQuad(outlineFramebuffer.getFramebufferTexture());

        GL20.glUseProgram(previousProgram);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();
        GL11.glPopAttrib();

        foundOneToRender = false;

    }

    private static void renderFullscreenQuad(int textureId) {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.width;
        int height = mc.height;

        GL11.glViewport(0, 0, width, height);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, width, height, 0, -1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);

        // Appel brut volontaire : on est entre glPushAttrib/glPopAttrib. Un GlStateManager.color ici mettrait
        // son cache a blanc alors que glPopAttrib restaurera l'ancienne couleur GL -> desynchronisation durable.
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 1);
        GL11.glVertex2f(0, 0);
        GL11.glTexCoord2f(1, 1);
        GL11.glVertex2f(width, 0);
        GL11.glTexCoord2f(1, 0);
        GL11.glVertex2f(width, height);
        GL11.glTexCoord2f(0, 0);
        GL11.glVertex2f(0, height);
        GL11.glEnd();

        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);

        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }
}
