package fr.natsu.artemis.render;

import fr.natsu.artemis.module.model.ModelRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.BossBar;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;

public final class BossBarRenderer {

    private static final int BAR_WIDTH = 182;
    private static final int BAR_HEIGHT = 5;
    private static final int TEXTURE_HEIGHT = 10;
    private static final int NOTCH_COLOR = 0xFF000000;

    private BossBarRenderer() {
    }

    /** Replaces the vanilla boss bar when an override matches; returns true when handled. */
    public static boolean tryRender() {
        if (!ModelRegistry.hasBossBars()) {
            return false;
        }
        if (BossBar.name == null || BossBar.timer <= 0) {
            return false;
        }
        ModelRegistry.BossBarEntry entry = ModelRegistry.findForBossBar(BossBar.name);
        if (entry == null) {
            return false;
        }
        BossBar.timer--;
        render(entry);
        return true;
    }

    private static void render(ModelRegistry.BossBarEntry entry) {
        Minecraft mc = Minecraft.getInstance();
        Window window = new Window(mc);
        int centerX = window.getWidth() / 2;
        int x = centerX - BAR_WIDTH / 2;
        int y = entry.y;
        int filled = (int) (BossBar.health * (float) (BAR_WIDTH + 1));
        if (filled > BAR_WIDTH) {
            filled = BAR_WIDTH;
        }
        if (filled < 0) {
            filled = 0;
        }

        GlStateManager.enableBlend();
        if (entry.texturePath != null) {
            mc.getTextureManager().bind(ModelRegistry.resource(entry.texturePath));
            setColor(entry.color);
            GuiElement.drawTexture(x, y, 0.0F, 0.0F, BAR_WIDTH, BAR_HEIGHT,
                BAR_WIDTH, BAR_HEIGHT, BAR_WIDTH, TEXTURE_HEIGHT);
            if (filled > 0) {
                GuiElement.drawTexture(x, y, 0.0F, BAR_HEIGHT, filled, BAR_HEIGHT,
                    filled, BAR_HEIGHT, BAR_WIDTH, TEXTURE_HEIGHT);
            }
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            GuiElement.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, entry.backgroundColor);
            if (filled > 0) {
                GuiElement.fill(x, y, x + filled, y + BAR_HEIGHT, entry.color);
            }
        }

        if (entry.notches > 1) {
            for (int i = 1; i < entry.notches; i++) {
                int notchX = x + BAR_WIDTH * i / entry.notches;
                GuiElement.fill(notchX, y, notchX + 1, y + BAR_HEIGHT, NOTCH_COLOR);
            }
        }

        if (!entry.hideName) {
            TextRenderer font = mc.textRenderer;
            String name = BossBar.name;
            font.drawWithShadow(name, centerX - font.getWidth(name) / 2.0F,
                y - 10.0F, entry.textColor);
        }
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void setColor(int argb) {
        GlStateManager.color4f(((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F,
            (argb & 0xFF) / 255.0F, ((argb >>> 24) & 0xFF) / 255.0F);
    }
}
