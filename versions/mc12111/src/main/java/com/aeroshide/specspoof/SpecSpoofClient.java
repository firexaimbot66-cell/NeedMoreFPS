package com.aeroshide.specspoof;

import com.aeroshide.specspoof.config.NeedMoreConfig;
import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;

public class SpecSpoofClient implements ClientModInitializer {
    public static final Logger LOG = LogManager.getLogger("NeedMoreFPS");
    public static final NeedMoreConfig config = new NeedMoreConfig(Path.of("config/NeedMoreFPS.json"));

    @Override
    public void onInitializeClient() {
    }
}
