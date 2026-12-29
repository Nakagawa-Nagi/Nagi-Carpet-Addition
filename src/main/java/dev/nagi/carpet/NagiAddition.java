package dev.nagi.carpet;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import com.carpet.rof.ROFSettings;
import net.fabricmc.api.ModInitializer;
import net.minecraft.server.MinecraftServer;

import java.util.Map;

public final class NagiAddition implements ModInitializer, CarpetExtension {
    @Override
    public void onInitialize() {
        CarpetServer.manageExtension(this);
    }

    @Override
    public void onGameStarted() {
        CarpetServer.settingsManager.parseSettingsClass(NagiSettings.class);
        CarpetServer.settingsManager.parseSettingsClass(ROFSettings.class);
        CarpetServer.settingsManager.addRuleObserver((source, rule, value) -> {
            if ("nEnderPearlDropUnlimitedSpeed".equals(rule.name)
                    || "nEnderPearlDropPrecision".equals(rule.name)) {
                NagiSettings.dropRevision++;
            }
        });
    }

    @Override
    public void onTick(MinecraftServer server) {
        PearlTickets.maintainArrivals(server);
    }

    @Override
    public void onServerClosed(MinecraftServer server) {
        PearlTickets.clear();
    }

    @Override
    public String version() {
        return "nagi-carpet-addition";
    }

    @Override
    public Map<String, String> canHasTranslations(String lang) {
        return NagiTranslations.getTranslations(lang);
    }
}
