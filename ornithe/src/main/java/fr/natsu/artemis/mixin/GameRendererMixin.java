package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.render.BeamRenderer;
import fr.natsu.artemis.render.BorderRenderer;
import fr.natsu.artemis.render.HologramRenderer;
import fr.natsu.artemis.render.LightningRenderer;
import fr.natsu.artemis.render.MarkerRenderer;
import fr.natsu.artemis.render.TeamRenderer;
import fr.natsu.artemis.render.WaypointRenderer;
import net.minecraft.client.render.GameRenderer;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    /**
     * End of the world pass, right before the hand: the world matrices are still active, the same
     * spot Forge fires RenderWorldLastEvent from.
     */
    @Inject(
        method = "render(IFJ)V",
        at = @At(
            value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
            args = "ldc=hand"))
    private void artemis$renderWorldLast(int pass, float tickDelta, long endTime, CallbackInfo ci) {
        BeamRenderer.render();
        BorderRenderer.render();
        WaypointRenderer.render();
        MarkerRenderer.render();
        TeamRenderer.render(tickDelta);
        HologramRenderer.render();
        LightningRenderer.render(tickDelta);
    }
}
