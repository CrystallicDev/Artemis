package fr.natsu.artemis.module.inventory;

import java.net.URI;

import fr.natsu.artemis.ArtemisOrnithe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.game.ChatScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

/**
 * Lunar's Inventory module: the server tags items with NBT ({@code tag.lunar.*}) to drive
 * client-side interaction inside GUIs.
 *
 * <p>Supported keys: {@code unclickable} (bool), {@code openUrl} (string), {@code runCommand}
 * (string), {@code suggestCommand} (string), {@code copyToClipboard} (string),
 * {@code hideItemTooltip} (bool), {@code hideSlotHighlight} (bool).</p>
 */
public final class InventoryInteraction {

    private static final String LUNAR = "lunar";

    private InventoryInteraction() {
    }

    private static NbtCompound lunar(ItemStack stack) {
        if (stack == null || !stack.hasNbt()) {
            return null;
        }
        NbtCompound tag = stack.getNbt();
        return tag.contains(LUNAR) ? tag.getCompound(LUNAR) : null;
    }

    public static boolean hideTooltip(ItemStack stack) {
        NbtCompound lunar = lunar(stack);
        return lunar != null && lunar.getBoolean("hideItemTooltip");
    }

    public static boolean hideHighlight(ItemStack stack) {
        NbtCompound lunar = lunar(stack);
        return lunar != null && lunar.getBoolean("hideSlotHighlight");
    }

    public static boolean handleClick(ItemStack stack) {
        NbtCompound lunar = lunar(stack);
        if (lunar == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean acted = false;
        if (lunar.contains("copyToClipboard")) {
            Screen.setClipboard(lunar.getString("copyToClipboard"));
            acted = true;
        }
        if (lunar.contains("runCommand") && mc.player != null) {
            mc.player.sendChat(lunar.getString("runCommand"));
            acted = true;
        }
        if (lunar.contains("suggestCommand")) {
            mc.openScreen(new ChatScreen(lunar.getString("suggestCommand")));
            acted = true;
        }
        if (lunar.contains("openUrl")) {
            openUrl(mc, lunar.getString("openUrl"));
            acted = true;
        }
        return acted || lunar.getBoolean("unclickable");
    }

    private static void openUrl(Minecraft mc, String url) {
        if (!mc.options.chatLinks) {
            return;
        }
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                return;
            }
            Class<?> desktop = Class.forName("java.awt.Desktop");
            Object instance = desktop.getMethod("getDesktop").invoke(null);
            desktop.getMethod("browse", URI.class).invoke(instance, uri);
        } catch (Throwable t) {
            ArtemisOrnithe.LOGGER.warn("[Inventory] could not open URL: {}", t.toString());
        }
    }
}
