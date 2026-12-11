package fr.natsu.artemis.render;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import fr.natsu.artemis.module.model.JemModel;
import fr.natsu.artemis.module.model.ModelAnimator;
import fr.natsu.artemis.module.model.ModelRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Culler;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.LivingEntity;

public final class CustomModelRenderer {

    private static final float MODEL_OFFSET_Y = -1.5078125F;
    private static final float DEFAULT_RENDER_DISTANCE = 256.0F;

    private static final Map<Entity, Float> RENDER_RANGE = new WeakHashMap<Entity, Float>();

    private static final Set<Entity> RENDERED_FRAME = Collections.newSetFromMap(new WeakHashMap<Entity, Boolean>());

    private static int lastScanTick = Integer.MIN_VALUE;

    private CustomModelRenderer() {
    }

    public static void beginFrame() {
        RENDERED_FRAME.clear();
        ModelRegistry.ensureLoaded();
        if (ModelRegistry.isEmpty()) {
            if (!RENDER_RANGE.isEmpty()) {
                RENDER_RANGE.clear();
            }
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.world == null || mc.player == null) {
            return;
        }
        int tick = mc.player.ticks;
        if (tick == lastScanTick) {
            return;
        }
        lastScanTick = tick;
        RENDER_RANGE.clear();
        for (Entity entity : mc.world.entities) {
            ModelRegistry.Entry entry = ModelRegistry.findForEntity(entity);
            if (entry == null) {
                continue;
            }
            if (entry.ignoreCull) {
                entity.ignoreCameraFrustum = true;
            }
            float distance = entry.renderDistance > 0.0F ? entry.renderDistance
                : (entry.ignoreCull ? DEFAULT_RENDER_DISTANCE : 0.0F);
            if (distance > 0.0F) {
                RENDER_RANGE.put(entity, Float.valueOf(distance));
            }
        }
    }

    /** Entities whose vanilla render was skipped by the chunk-based visibility still get drawn. */
    public static void renderMissed(Entity viewer, Culler culler, float tickDelta) {
        if (RENDER_RANGE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        Entity camera = mc.getCamera();
        if (camera == null) {
            return;
        }
        double camX = camera.prevX + (camera.x - camera.prevX) * (double) tickDelta;
        double camY = camera.prevY + (camera.y - camera.prevY) * (double) tickDelta;
        double camZ = camera.prevZ + (camera.z - camera.prevZ) * (double) tickDelta;

        for (Map.Entry<Entity, Float> entry : RENDER_RANGE.entrySet()) {
            Entity entity = entry.getKey();
            if (entity == viewer || entity.removed || RENDERED_FRAME.contains(entity)) {
                continue;
            }
            double dx = entity.x - camX;
            double dy = entity.y - camY;
            double dz = entity.z - camZ;
            float range = entry.getValue().floatValue();
            if (dx * dx + dy * dy + dz * dz >= (double) range * (double) range) {
                continue;
            }
            if (!entity.ignoreCameraFrustum && culler != null && !culler.isVisible(entity.getShape())) {
                continue;
            }
            dispatcher.render(entity, tickDelta);
        }
    }

    public static float renderRange(Entity entity) {
        Float range = RENDER_RANGE.get(entity);
        return range == null ? 0.0F : range.floatValue();
    }

    /** Replaces the vanilla living render by the configured JEM model; returns true when handled. */
    public static boolean tryRender(LivingEntity entity, double x, double y, double z, float tickDelta) {
        if (ModelRegistry.isEmpty()) {
            return false;
        }
        ModelRegistry.Entry entry = ModelRegistry.findForEntity(entity);
        if (entry == null) {
            return false;
        }
        JemModel model = ModelRegistry.getModel(entry);
        if (model == null) {
            return false;
        }

        RENDERED_FRAME.add(entity);

        model.resetAnimation();
        if (!entry.animations.isEmpty()) {
            float limbSpeed = entity.lastWalkAnimationSpeed
                + (entity.walkAnimationSpeed - entity.lastWalkAnimationSpeed) * tickDelta;
            float limbSwing = entity.walkAnimationProgress - entity.walkAnimationSpeed * (1.0F - tickDelta);
            if (entity.isBaby()) {
                limbSwing *= 3.0F;
            }
            ModelAnimator.apply(model, entry.animations, (entity.ticks + tickDelta) / 20.0D,
                limbSwing, limbSpeed);
        }
        render(entity, model, entry.scale, x, y, z, tickDelta);
        return true;
    }

    private static void render(LivingEntity entity, JemModel model, float scale,
                               double x, double y, double z, float tickDelta) {
        float yaw = entity.lastBodyYaw + (entity.bodyYaw - entity.lastBodyYaw) * tickDelta;

        GlStateManager.pushMatrix();
        GlStateManager.translated(x, y, z);
        GlStateManager.rotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.scalef(-1.0F, -1.0F, 1.0F);
        if (scale != 1.0F) {
            GlStateManager.scalef(scale, scale, scale);
        }
        GlStateManager.translatef(0.0F, MODEL_OFFSET_Y, 0.0F);

        model.render();

        GlStateManager.disableRescaleNormal();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
    }
}
