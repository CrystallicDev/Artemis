package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.coloredfire.ColoredFireState;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;

/**
 * Tints a player's flames with their Colored Fire color. Vanilla fire is drawn in POSITION_TEX
 * multiplied by {@code color4f(1,1,1,1)}, so that color is redirected when the player has one.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    private static int artemis$fireColor;

    @Inject(method = "renderOnFire(Lnet/minecraft/entity/Entity;DDDF)V", at = @At("HEAD"))
    private void artemis$captureFireColor(Entity entity, double x, double y, double z, float tickDelta,
            CallbackInfo ci) {
        artemis$fireColor = entity instanceof PlayerEntity
            ? ColoredFireState.colorOrZero(entity.getUuid())
            : 0;
    }

    @Redirect(
        method = "renderOnFire(Lnet/minecraft/entity/Entity;DDDF)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/platform/GlStateManager;color4f(FFFF)V"))
    private void artemis$tintFire(float r, float g, float b, float a) {
        if (artemis$fireColor != 0) {
            GlStateManager.color4f(
                ((artemis$fireColor >> 16) & 0xFF) / 255.0F,
                ((artemis$fireColor >> 8) & 0xFF) / 255.0F,
                (artemis$fireColor & 0xFF) / 255.0F,
                a);
        } else {
            GlStateManager.color4f(r, g, b, a);
        }
    }
}
