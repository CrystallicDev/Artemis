package fr.natsu.artemis;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;

/**
 * Re-tries loading Artemis pack textures after a resource reload. When a pack is disabled,
 * vanilla's {@link TextureManager} fails to load the texture and pins the shared missing-texture
 * object for that location; a later reload no-ops on the pinned entry and {@code bindTexture}
 * never retries, so re-enabling the pack leaves models with the purple/black checkerboard
 * forever. Every location Artemis binds is tracked here and the pinned ones are reloaded.
 */
public final class PackTextures {

    private static final Set<ResourceLocation> TRACKED = ConcurrentHashMap.newKeySet();

    private PackTextures() {
    }

    public static ResourceLocation track(ResourceLocation location) {
        TRACKED.add(location);
        return location;
    }

    public static void refresh() {
        TextureManager manager = Minecraft.getMinecraft().getTextureManager();
        int retried = 0;
        for (ResourceLocation location : TRACKED) {
            ITextureObject existing = manager.getTexture(location);
            if (existing != TextureUtil.missingTexture) {
                continue;
            }
            manager.loadTexture(location, new SimpleTexture(location));
            retried++;
        }
        if (retried > 0) {
            Artemis.LOGGER.info("[Pack] re-tried {} texture(s) pinned to the missing texture", retried);
        }
    }
}
