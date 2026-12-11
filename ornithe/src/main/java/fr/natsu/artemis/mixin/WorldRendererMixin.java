package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.natsu.artemis.module.glow.GlowState;
import net.minecraft.client.render.PostChain;
import net.minecraft.client.render.pipeline.RenderTarget;
import net.minecraft.client.render.world.WorldRenderer;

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
