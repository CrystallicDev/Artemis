package fr.natsu.artemis.mixin;

import org.lwjgl.opengl.GL13;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.natsu.artemis.module.glow.GlowState;
import fr.natsu.artemis.render.GlowRenderer;
import fr.natsu.artemis.render.NametagRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.living.LivingEntity;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject(
        method = "renderNameTag(Lnet/minecraft/entity/living/LivingEntity;DDD)V",
        at = @At("HEAD"), cancellable = true)
    private void artemis$apolloNametag(LivingEntity entity, double x, double y, double z, CallbackInfo ci) {
        if (NametagRenderer.tryRender(entity, x, y, z)) {
            ci.cancel();
        }
    }

    @Inject(
        method = "renderLayers(Lnet/minecraft/entity/living/LivingEntity;FFFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void artemis$skipLayersInOutline(LivingEntity entity, float handSwing, float handSwingAmount,
            float tickDelta, float age, float yaw, float pitch, float scale, CallbackInfo ci) {
        if (GlowRenderer.isRenderingOutline) {
            ci.cancel();
        }
    }

    @Inject(
        method = "setupSolidState(Lnet/minecraft/entity/living/LivingEntity;)Z",
        at = @At("HEAD"), cancellable = true)
    private void artemis$glowColor(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!GlowRenderer.isRenderingOutline || !GlowState.isGlowing(entity.getUuid())) {
            return;
        }
        int rgb = GlowState.color(entity.getUuid()) & 0xFFFFFF;
        GlStateManager.disableLighting();
        GlStateManager.activeTexture(GL13.GL_TEXTURE0);
        GlStateManager.color4f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F,
            (rgb & 0xFF) / 255.0F, 1.0F);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GL13.GL_TEXTURE1);
        GlStateManager.disableTexture();
        GlStateManager.activeTexture(GL13.GL_TEXTURE0);
        cir.setReturnValue(true);
    }
}
