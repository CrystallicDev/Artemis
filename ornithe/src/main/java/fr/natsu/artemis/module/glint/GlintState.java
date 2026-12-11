package fr.natsu.artemis.module.glint;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;

/**
 * Reads an item's glint color, following the Lunar Client / Apollo convention: the server puts a
 * {@code lunar.glint} NBT tag on the item, an ARGB color, which travels with the item through the
 * normal Minecraft packets. No Apollo message handling is needed.
 */
public final class GlintState {

    public static final String LUNAR_TAG = "lunar";

    public static final String GLINT_KEY = "glint";

    private GlintState() {
    }

    public static boolean hasGlint(ItemStack stack) {
        if (stack == null || !stack.hasNbt()) {
            return false;
        }
        NbtCompound tag = stack.getNbt();
        return tag.contains(LUNAR_TAG) && tag.getCompound(LUNAR_TAG).contains(GLINT_KEY);
    }

    public static int glintArgb(ItemStack stack) {
        return stack.getNbt().getCompound(LUNAR_TAG).getInt(GLINT_KEY);
    }
}
