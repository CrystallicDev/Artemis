package fr.natsu.artemis;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import fr.natsu.artemis.module.beam.BeamModule;
import fr.natsu.artemis.module.border.BorderModule;
import fr.natsu.artemis.module.coloredfire.ColoredFireModule;
import fr.natsu.artemis.module.cooldown.CooldownModule;
import fr.natsu.artemis.module.glow.GlowModule;
import fr.natsu.artemis.module.limb.LimbModule;
import fr.natsu.artemis.module.hologram.HologramModule;
import fr.natsu.artemis.module.marker.MarkerModule;
import fr.natsu.artemis.module.nametag.NametagModule;
import fr.natsu.artemis.module.notification.NotificationModule;
import fr.natsu.artemis.module.team.TeamModule;
import fr.natsu.artemis.module.vignette.VignetteModule;
import fr.natsu.artemis.module.waypoint.WaypointModule;
import fr.natsu.artemis.net.ApolloBridge;
import net.fabricmc.api.ClientModInitializer;

public final class ArtemisOrnithe implements ClientModInitializer {

    public static final Logger LOGGER = LogManager.getLogger("Artemis");

    @Override
    public void onInitializeClient() {
        ApolloBridge network = ApolloBridge.getInstance();
        GlowModule.register(network);
        WaypointModule.register(network);
        NametagModule.register(network);
        HologramModule.register(network);
        BeamModule.register(network);
        BorderModule.register(network);
        CooldownModule.register(network);
        TeamModule.register(network);
        VignetteModule.register(network);
        MarkerModule.register(network);
        NotificationModule.register(network);
        ColoredFireModule.register(network);
        LimbModule.register(network);
        LOGGER.info("[Artemis] Ornithe port initialised - 12 Apollo module states + bridge");
    }
}
