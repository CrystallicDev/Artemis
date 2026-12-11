package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.limb.LimbState;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.client.render.model.entity.PlayerModel;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;

/**
 * Hides a player's body parts (Limb module): before the model is drawn the hidden parts (base +
 * wear layer) are turned invisible, then restored afterwards.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    private static boolean[] artemis$saved;

    @Inject(method = "render(Lnet/minecraft/entity/Entity;FFFFFF)V", at = @At("HEAD"))
    private void artemis$hideParts(Entity entity, float limbSwing, float limbSwingAmount, float age,
            float yaw, float pitch, float scale, CallbackInfo ci) {
        artemis$saved = null;
        if (!(entity instanceof PlayerEntity)) {
            return;
        }
        int mask = LimbState.maskOrZero(entity.getUuid());
        if (mask == 0) {
            return;
        }

        ModelPart[] parts = artemis$parts();
        artemis$saved = new boolean[parts.length];
        for (int i = 0; i < parts.length; i++) {
            artemis$saved[i] = parts[i].visible;
        }

        artemis$hide(parts, mask, LimbState.HEAD, 0, 1);
        artemis$hide(parts, mask, LimbState.TORSO, 2, 3);
        artemis$hide(parts, mask, LimbState.LEFT_ARM, 4, 5);
        artemis$hide(parts, mask, LimbState.RIGHT_ARM, 6, 7);
        artemis$hide(parts, mask, LimbState.LEFT_LEG, 8, 9);
        artemis$hide(parts, mask, LimbState.RIGHT_LEG, 10, 11);
    }

    @Inject(method = "render(Lnet/minecraft/entity/Entity;FFFFFF)V", at = @At("RETURN"))
    private void artemis$restoreParts(Entity entity, float limbSwing, float limbSwingAmount, float age,
            float yaw, float pitch, float scale, CallbackInfo ci) {
        if (artemis$saved == null) {
            return;
        }
        ModelPart[] parts = artemis$parts();
        for (int i = 0; i < parts.length && i < artemis$saved.length; i++) {
            parts[i].visible = artemis$saved[i];
        }
        artemis$saved = null;
    }

    private static void artemis$hide(ModelPart[] parts, int mask, int bodyPart, int base, int wear) {
        if ((mask & LimbState.bit(bodyPart)) != 0) {
            parts[base].visible = false;
            parts[wear].visible = false;
        }
    }

    private ModelPart[] artemis$parts() {
        PlayerModel model = (PlayerModel) (Object) this;
        return new ModelPart[] {
            model.head, model.hat,
            model.body, model.jacket,
            model.leftArm, model.leftSleeve,
            model.rightArm, model.rightSleeve,
            model.leftLeg, model.leftPants,
            model.rightLeg, model.rightPants
        };
    }
}
