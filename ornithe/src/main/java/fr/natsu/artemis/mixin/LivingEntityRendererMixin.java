package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.render.NametagRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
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
}
