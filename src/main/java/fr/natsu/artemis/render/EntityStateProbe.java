package fr.natsu.artemis.render;

import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import fr.natsu.artemis.Artemis;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityPig;

/**
 * Logs the GL state and entity data seen right before a living entity renders, to pin down which
 * mod corrupts the state when an entity shows up washed out or translucent. Pigs are always
 * sampled (the reported case); any other entity is logged only when its state looks abnormal.
 * Throttled hard so it is safe to leave in a played build.
 */
public final class EntityStateProbe {

    private static final long THROTTLE_MS = 3000L;
    private static final FloatBuffer COLOR = BufferUtils.createFloatBuffer(16);
    private static final Map<String, Long> LAST = new HashMap<>();

    private EntityStateProbe() {
    }

    public static void sample(EntityLivingBase entity) {
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean texture0 = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        COLOR.clear();
        GL11.glGetFloat(GL11.GL_CURRENT_COLOR, COLOR);
        float red = COLOR.get(0);
        float green = COLOR.get(1);
        float blue = COLOR.get(2);
        float alpha = COLOR.get(3);

        boolean oddColor = red < 0.95F || green < 0.95F || blue < 0.95F || alpha < 0.95F;
        boolean abnormal = blend || !lighting || !texture0 || oddColor || entity.isInvisible();
        boolean pig = entity instanceof EntityPig;
        if (!abnormal && !pig) {
            return;
        }

        String key = entity.getClass().getSimpleName() + "/" + (abnormal ? stateKey(blend, lighting, texture0, oddColor) : "ok");
        long now = System.currentTimeMillis();
        Long last = LAST.get(key);
        if (last != null && now - last < THROTTLE_MS) {
            return;
        }
        LAST.put(key, now);

        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        boolean texture1 = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);

        Artemis.LOGGER.info(
            "[EntityProbe] {} id={} health={} invisible={} hurtTime={} name='{}' | blend={} lighting={} tex0={} tex1={} color={},{},{},{} depthMask={} alphaTest={} light0={} colorMat={}",
            entity.getClass().getSimpleName(), entity.getEntityId(),
            entity.getHealth(), entity.isInvisible(), entity.hurtTime,
            entity.hasCustomName() ? entity.getCustomNameTag() : "",
            blend, lighting, texture0, texture1,
            red, green, blue, alpha,
            GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK), GL11.glIsEnabled(GL11.GL_ALPHA_TEST),
            GL11.glIsEnabled(GL11.GL_LIGHT0), GL11.glIsEnabled(GL11.GL_COLOR_MATERIAL));
    }

    private static String stateKey(boolean blend, boolean lighting, boolean texture0, boolean oddColor) {
        return (blend ? "B" : "") + (lighting ? "" : "L") + (texture0 ? "" : "T") + (oddColor ? "C" : "");
    }
}
