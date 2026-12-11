package fr.natsu.artemis.render;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.platform.GLX;
import net.minecraft.client.render.platform.GlStateManager;

public final class GlowFramebuffer {

    private static final int GL_DEPTH_COMPONENT24 = 33190;
    private static final int GL_FRAMEBUFFER_BINDING = 36006;

    private final int width;
    private final int height;
    private int framebufferObject = -1;
    private int framebufferTexture = -1;
    private int depthBuffer = -1;

    public GlowFramebuffer(int width, int height) {
        this.width = width;
        this.height = height;
        this.create();
    }

    private void create() {
        this.framebufferObject = GLX.genFramebuffers();
        this.framebufferTexture = GlStateManager.genTextures();
        this.depthBuffer = GLX.genRenderbuffers();

        GlStateManager.bindTexture(this.framebufferTexture);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 10496.0F);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 10496.0F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, this.width, this.height, 0,
            GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);

        GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, this.framebufferObject);
        GLX.framebufferTexture2D(GLX.GL_FRAMEBUFFER, GLX.GL_COLOR_ATTACHMENT0,
            GL11.GL_TEXTURE_2D, this.framebufferTexture, 0);

        GLX.bindRenderbuffer(GLX.GL_RENDERBUFFER, this.depthBuffer);
        GLX.renderbufferStorage(GLX.GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, this.width, this.height);
        GLX.framebufferRenderbuffer(GLX.GL_FRAMEBUFFER, GLX.GL_DEPTH_ATTACHMENT,
            GLX.GL_RENDERBUFFER, this.depthBuffer);

        GlStateManager.bindTexture(0);
        GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, 0);
    }

    private int previousFramebuffer = -1;
    private final int[] previousViewport = new int[4];

    public void bindFramebuffer() {
        // Capture inconditionnelle du FBO et du viewport courants : sous OneClient, Polydium peut
        // rendre dans ses propres cibles, on restaure donc EXACTEMENT ce qu'on a trouve.
        this.previousFramebuffer = GL11.glGetInteger(GL_FRAMEBUFFER_BINDING);
        IntBuffer viewport = BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
        viewport.get(this.previousViewport, 0, 4);

        GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, this.framebufferObject);
        GL11.glViewport(0, 0, this.width, this.height);
        // TOUJOURS via GlStateManager : un glClearColor brut desynchronise son cache ; au frame suivant
        // GlStateManager.clearColor(couleur du ciel) est saute alors que GL est a noir -> ciel qui clignote.
        GlStateManager.viewport(0, 0, this.width, this.height);
        GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        // ET en brut : argentum (Polydium) change la couleur de clear hors du cache ; si le cache
        // croit deja etre a (0,0,0,0), l'appel au-dessus ne part pas et le FBO se viderait en NOIR
        // OPAQUE -> composite = ecran noir. Les deux appels gardent cache et GL reel alignes.
        GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        // Le clear lui-meme reste brut : si un cache de clear est actif ailleurs, le FBO ne serait
        // plus jamais vide -> contours qui s'accumulent sur tout l'ecran.
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
    }

    public void unbindFramebuffer() {
        if (this.previousFramebuffer >= 0) {
            GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, this.previousFramebuffer);
            GL11.glViewport(this.previousViewport[0], this.previousViewport[1],
                this.previousViewport[2], this.previousViewport[3]);
            this.previousFramebuffer = -1;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (GLX.useFramebufferObjects && mc.getRenderTarget() != null) {
            mc.getRenderTarget().bindWrite(true);
        } else {
            GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, 0);
            GlStateManager.viewport(0, 0, mc.width, mc.height);
        }
    }

    public int getFramebufferTexture() {
        return this.framebufferTexture;
    }

    public void cleanup() {
        if (this.depthBuffer > -1) {
            GLX.deleteRenderbuffers(this.depthBuffer);
            this.depthBuffer = -1;
        }
        if (this.framebufferTexture > -1) {
            GlStateManager.deleteTextures(this.framebufferTexture);
            this.framebufferTexture = -1;
        }
        if (this.framebufferObject > -1) {
            GLX.bindFramebuffer(GLX.GL_FRAMEBUFFER, 0);
            GLX.deleteFramebuffers(this.framebufferObject);
            this.framebufferObject = -1;
        }
    }
}
