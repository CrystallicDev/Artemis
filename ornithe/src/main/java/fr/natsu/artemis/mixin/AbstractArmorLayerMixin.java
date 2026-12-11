package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.glint.GlintState;
import fr.natsu.artemis.module.limb.LimbState;
import fr.natsu.artemis.module.model.ModelRegistry;
import fr.natsu.artemis.render.JemItemRenderer;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.client.render.entity.layer.AbstractArmorLayer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.item.ItemStack;

/**
 * Colors the enchantment glint of WORN armor from the {@code lunar.glint} NBT tag. Every
 * {@code color4f} of {@code renderEnchantmentGlint} goes through the redirect, and only the purple
 * tint (non-grey arguments) is replaced, so the hook does not depend on call ordinals.
 */
@Mixin(AbstractArmorLayer.class)
public abstract class AbstractArmorLayerMixin {

    private static ItemStack artemis$glintStack;

    @Shadow
    public abstract ItemStack getArmor(LivingEntity entity, int slot);

    @Inject(
        method = "renderArmor(Lnet/minecraft/entity/living/LivingEntity;FFFFFFFI)V",
        at = @At("HEAD"), cancellable = true)
    private void artemis$captureStack(LivingEntity entity, float limbSwing, float limbSwingAmount,
            float tickDelta, float age, float yaw, float pitch, float scale, int slot, CallbackInfo ci) {
        ItemStack stack = this.getArmor(entity, slot);
        artemis$glintStack = stack;
        if (entity instanceof PlayerEntity
            && (LimbState.armorMaskOrZero(entity.getUuid()) & LimbState.bit(5 - slot)) != 0) {
            ci.cancel();
            return;
        }
        if (stack != null && ModelRegistry.hasItems() && JemItemRenderer.renderArmor(entity, stack, slot)) {
            ci.cancel();
        }
    }

    @Redirect(
        method = "renderEnchantmentGlint(Lnet/minecraft/entity/living/LivingEntity;Lnet/minecraft/client/render/model/Model;FFFFFFF)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/platform/GlStateManager;color4f(FFFF)V"))
    private void artemis$tintGlint(float r, float g, float b, float a) {
        ItemStack stack = artemis$glintStack;
        if (stack != null && GlintState.hasGlint(stack) && (r != g || g != b)) {
            int argb = GlintState.glintArgb(stack);
            float brightness = 0.76F;
            GlStateManager.color4f(
                (argb >> 16 & 0xFF) / 255.0F * brightness,
                (argb >> 8 & 0xFF) / 255.0F * brightness,
                (argb & 0xFF) / 255.0F * brightness,
                a);
            return;
        }
        GlStateManager.color4f(r, g, b, a);
    }
}
