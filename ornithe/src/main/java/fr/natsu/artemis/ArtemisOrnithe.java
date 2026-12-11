package fr.natsu.artemis;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.fabricmc.api.ClientModInitializer;

public final class ArtemisOrnithe implements ClientModInitializer {

    public static final Logger LOGGER = LogManager.getLogger("Artemis");

    @Override
    public void onInitializeClient() {
        LOGGER.info("[Artemis] Ornithe port initialised - Apollo bridge for OneClient 1.8.9");
    }
}
