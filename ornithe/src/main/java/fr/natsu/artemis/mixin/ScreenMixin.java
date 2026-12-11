package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.inventory.InventoryInteraction;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;

/** Inventory (interaction) module: hides the tooltip of items tagged {@code lunar.hideItemTooltip}. */
@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Inject(
        method = "renderTooltip(Lnet/minecraft/item/ItemStack;II)V",
        at = @At("HEAD"), cancellable = true)
    private void artemis$hideTooltip(ItemStack stack, int x, int y, CallbackInfo ci) {
        if (InventoryInteraction.hideTooltip(stack)) {
            ci.cancel();
        }
    }
}
