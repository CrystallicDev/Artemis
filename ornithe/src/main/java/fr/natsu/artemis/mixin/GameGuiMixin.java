package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.render.BossBarRenderer;
import fr.natsu.artemis.render.CooldownRenderer;
import fr.natsu.artemis.render.NotificationRenderer;
import fr.natsu.artemis.render.VignetteRenderer;
import net.minecraft.client.gui.GameGui;

/** End of the HUD render, where Forge fires RenderGameOverlayEvent.Post ALL. */
@Mixin(GameGui.class)
public abstract class GameGuiMixin {

    @Inject(method = "render(F)V", at = @At("TAIL"))
    private void artemis$renderHud(float tickDelta, CallbackInfo ci) {
        VignetteRenderer.render();
        CooldownRenderer.render();
        NotificationRenderer.render();
    }

    @Inject(method = "renderBossBars()V", at = @At("HEAD"), cancellable = true)
    private void artemis$customBossBar(CallbackInfo ci) {
        if (BossBarRenderer.tryRender()) {
            ci.cancel();
        }
    }
}
