package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.inventory.InventoryInteraction;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.inventory.slot.InventorySlot;

/**
 * Inventory (interaction) module: inside a container GUI, handles items tagged {@code lunar.*}. It
 * cancels the click (action fired / unclickable) and hides the slot highlight when asked.
 */
@Mixin(InventoryMenuScreen.class)
public abstract class InventoryMenuScreenMixin {

    @Shadow private InventorySlot hoveredSlot;

    @Shadow protected abstract void fillGradient(int left, int top, int right, int bottom,
            int startColor, int endColor);

    @Inject(
        method = "clickSlot(Lnet/minecraft/inventory/slot/InventorySlot;III)V",
        at = @At("HEAD"), cancellable = true)
    private void artemis$inventoryClick(InventorySlot slot, int slotId, int button, int type, CallbackInfo ci) {
        if (slot != null && slot.hasItem() && InventoryInteraction.handleClick(slot.getItem())) {
            ci.cancel();
        }
    }

    @Redirect(
        method = "render(IIF)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/game/inventory/InventoryMenuScreen;fillGradient(IIIIII)V"))
    private void artemis$slotHighlight(InventoryMenuScreen self, int left, int top, int right, int bottom,
            int startColor, int endColor) {
        if (this.hoveredSlot != null && this.hoveredSlot.hasItem()
            && InventoryInteraction.hideHighlight(this.hoveredSlot.getItem())) {
            return;
        }
        this.fillGradient(left, top, right, bottom, startColor, endColor);
    }
}
