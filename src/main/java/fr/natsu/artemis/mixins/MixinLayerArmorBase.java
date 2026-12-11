package fr.natsu.artemis.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.glint.GlintState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

/**
 * Colors the enchantment glint of WORN armor from the {@code lunar.glint} NBT tag, matching what
 * {@code MixinRenderItem} does for item form. Works on both the vanilla and the OptiFine/Lunar
 * shape of the class: every {@code color(FFFF)} of {@code renderGlint} goes through the redirect,
 * and only the purple tint (non-grey arguments) is replaced.
 */
@Mixin(LayerArmorBase.class)
public abstract class MixinLayerArmorBase {

    private static ItemStack artemis$glintStack;

    @Inject(method = "renderLayer", at = @At("HEAD"))
    private void artemis$captureStack(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale,
            int slot, CallbackInfo ci) {
        artemis$glintStack = entity.getCurrentArmor(slot - 1);
    }

    @Redirect(
        method = "renderGlint",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GlStateManager;color(FFFF)V"))
    private void artemis$tintGlint(float r, float g, float b, float a) {
        ItemStack stack = artemis$glintStack;
        if (stack != null && GlintState.hasArmorGlint(stack) && (r != g || g != b)) {
            int argb = GlintState.glintArgb(stack);
            float brightness = 0.76F;
            GlStateManager.color(
                (argb >> 16 & 0xFF) / 255.0F * brightness,
                (argb >> 8 & 0xFF) / 255.0F * brightness,
                (argb & 0xFF) / 255.0F * brightness,
                a);
            return;
        }
        GlStateManager.color(r, g, b, a);
    }
}
