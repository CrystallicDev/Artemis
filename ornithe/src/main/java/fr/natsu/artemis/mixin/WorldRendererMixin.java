package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.natsu.artemis.module.glow.GlowState;
import fr.natsu.artemis.render.CustomModelRenderer;
import net.minecraft.client.render.Culler;
import net.minecraft.client.render.PostChain;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Apollo glow rides vanilla 1.8.9's own entity outline pipeline (the spectator one, with the
 * entity_outline post chain), which argentum keeps optimized on OneClient: when a player glows,
 * the pass is forced on; the per-entity filtering and colors live in LivingEntityRendererMixin.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {

    private static final boolean ARTEMIS$GLOW_OFF = Boolean.getBoolean("artemis.glow.off");

    @Shadow private RenderTarget entityOutlineRenderTarget;
    @Shadow private PostChain entityOutline;

    @Inject(
        method = "renderEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/Culler;F)V",
        at = @At("HEAD"))
    private void artemis$beginEntityFrame(Entity camera, Culler culler, float tickDelta, CallbackInfo ci) {
        CustomModelRenderer.beginFrame();
    }

    /** JEM entities skipped by the chunk-based visibility are drawn before the block entities. */
    @Inject(
        method = "renderEntities(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/Culler;F)V",
        at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
            args = "ldc=blockentities"))
    private void artemis$renderMissedEntities(Entity camera, Culler culler, float tickDelta, CallbackInfo ci) {
        CustomModelRenderer.renderMissed(camera, culler, tickDelta);
    }

    @Inject(method = "shouldRenderEntityOutlines", at = @At("HEAD"), cancellable = true)
    private void artemis$glowOutlines(CallbackInfoReturnable<Boolean> cir) {
        if (ARTEMIS$GLOW_OFF) {
            return;
        }
        if (this.entityOutlineRenderTarget != null && this.entityOutline != null && !GlowState.isEmpty()) {
            cir.setReturnValue(true);
        }
    }
}
