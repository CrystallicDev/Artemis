package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.natsu.artemis.render.CustomModelRenderer;
import net.minecraft.entity.Entity;

@Mixin(Entity.class)
public abstract class EntityMixin {

    /** Entities with a JEM override get the render distance their index entry asks for. */
    @Inject(method = "shouldRender(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void artemis$customRenderRange(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        float range = CustomModelRenderer.renderRange(self);
        if (range <= 0.0F) {
            return;
        }
        double dx = self.x - x;
        double dy = self.y - y;
        double dz = self.z - z;
        cir.setReturnValue(dx * dx + dy * dy + dz * dz < (double) range * (double) range);
    }
}
