package fr.natsu.artemis;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import fr.natsu.artemis.module.glow.GlowModule;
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
        LOGGER.info("[Artemis] Ornithe port initialised - Glow/Waypoint/Nametag states + Apollo bridge");
    }
}
