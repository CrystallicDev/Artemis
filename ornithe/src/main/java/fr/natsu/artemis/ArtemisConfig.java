package fr.natsu.artemis;

/**
 * Cooldown HUD placement, same defaults as the Forge mod. The /artemis config screen is not
 * ported yet, so these stay at Lunar's stock position for now.
 */
public final class ArtemisConfig {

    public enum CooldownDirection {
        RIGHT, LEFT, DOWN, UP;
    }

    public static float cooldownX = 0.5F;
    public static float cooldownY = 0.72F;
    public static CooldownDirection cooldownDirection = CooldownDirection.RIGHT;

    private ArtemisConfig() {
    }
}
