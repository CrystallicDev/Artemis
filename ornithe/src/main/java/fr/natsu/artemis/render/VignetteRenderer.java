package fr.natsu.artemis.render;

import fr.natsu.artemis.module.vignette.VignetteState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.client.render.vertex.DefaultVertexFormat;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.resource.Identifier;

/**
 * Draws the Apollo vignette: a full-screen textured quad, tinted {@code (1,1,1,opacity)} with
 * normal alpha blending (the texture's alpha is kept, {@code opacity} scales the overlay).
 */
public final class VignetteRenderer {

    private VignetteRenderer() {
    }

    public static void render() {
        Identifier texture = VignetteState.texture();
        if (texture == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Window window = new Window(mc);
        int width = window.getWidth();
        int height = window.getHeight();

        GlStateManager.disableDepthTest();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlphaTest();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, VignetteState.opacity());
        mc.getTextureManager().bind(texture);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuffer();
        buffer.begin(7, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(0.0D, height, -90.0D).texture(0.0D, 1.0D).nextVertex();
        buffer.vertex(width, height, -90.0D).texture(1.0D, 1.0D).nextVertex();
        buffer.vertex(width, 0.0D, -90.0D).texture(1.0D, 0.0D).nextVertex();
        buffer.vertex(0.0D, 0.0D, -90.0D).texture(0.0D, 0.0D).nextVertex();
        tesselator.end();

        GlStateManager.depthMask(true);
        GlStateManager.enableDepthTest();
        GlStateManager.enableAlphaTest();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
