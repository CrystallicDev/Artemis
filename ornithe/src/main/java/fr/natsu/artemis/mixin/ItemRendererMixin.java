package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.glint.GlintState;
import fr.natsu.artemis.module.model.ModelRegistry;
import fr.natsu.artemis.render.JemItemRenderer;
import net.minecraft.client.render.entity.ItemRenderer;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.item.ItemStack;

/**
 * Colors the enchantment glint of items from the {@code lunar.glint} NBT tag: the vanilla glint is
 * the grayscale glint texture tinted by the purple constant passed to {@code render(model, color)},
 * so swapping that constant for the tag's ARGB is the whole feature.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

    private static ItemStack artemis$glintStack;

    @Shadow
    protected abstract void render(BakedModel model, int color);

    @Inject(
        method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/block/BakedModel;)V",
        at = @At("HEAD"), cancellable = true)
    private void artemis$captureStack(ItemStack stack, BakedModel model, CallbackInfo ci) {
        artemis$glintStack = stack;
        if (stack != null && ModelRegistry.hasItems() && JemItemRenderer.renderHeld(stack)) {
            ci.cancel();
        }
    }

    @Redirect(
        method = "renderEnchantmentGlint(Lnet/minecraft/client/render/model/block/BakedModel;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/ItemRenderer;render(Lnet/minecraft/client/render/model/block/BakedModel;I)V"))
    private void artemis$tintGlint(ItemRenderer self, BakedModel model, int color) {
        ItemStack stack = artemis$glintStack;
        if (stack != null && GlintState.hasGlint(stack)) {
            color = GlintState.glintArgb(stack);
        }
        this.render(model, color);
    }
}
