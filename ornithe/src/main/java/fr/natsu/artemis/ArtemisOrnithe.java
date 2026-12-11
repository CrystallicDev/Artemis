package fr.natsu.artemis;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import fr.natsu.artemis.module.beam.BeamModule;
import fr.natsu.artemis.module.border.BorderModule;
import fr.natsu.artemis.module.glow.GlowModule;
import fr.natsu.artemis.module.hologram.HologramModule;
import fr.natsu.artemis.module.nametag.NametagModule;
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
        LOGGER.info("[Artemis] Ornithe port initialised - Glow/Waypoint/Nametag/Hologram/Beam/Border + Apollo bridge");
    }
}
