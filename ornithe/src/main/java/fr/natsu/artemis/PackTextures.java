package fr.natsu.artemis;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.texture.SimpleTexture;
import net.minecraft.client.render.texture.Texture;
import net.minecraft.client.render.texture.TextureManager;
import net.minecraft.client.render.texture.TextureUtil;
import net.minecraft.resource.Identifier;

/**
 * Re-tries loading Artemis pack textures after a resource reload. When a pack is disabled,
 * vanilla's {@link TextureManager} fails to load the texture and pins the shared missing-texture
 * object for that location; a later reload no-ops on the pinned entry and {@code bind} never
 * retries, so re-enabling the pack leaves models with the purple/black checkerboard forever.
 * Every location Artemis binds is tracked here and the pinned ones are reloaded.
 */
public final class PackTextures {

    private static final Set<Identifier> TRACKED = ConcurrentHashMap.newKeySet();

    private PackTextures() {
    }

    public static Identifier track(Identifier location) {
        TRACKED.add(location);
        return location;
    }

    public static void refresh() {
        TextureManager manager = Minecraft.getInstance().getTextureManager();
        int retried = 0;
        for (Identifier location : TRACKED) {
            Texture existing = manager.get(location);
            if (existing != TextureUtil.MISSING_TEXTURE) {
                continue;
            }
            manager.register(location, new SimpleTexture(location));
            retried++;
        }
        if (retried > 0) {
            ArtemisOrnithe.LOGGER.info("[Pack] re-tried {} texture(s) pinned to the missing texture", retried);
        }
    }
}
