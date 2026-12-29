package live.qsmc.quipt.minecraft.config.factories;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.objects.ConfigObject;
import live.qsmc.quipt.minecraft.MinecraftCoreModule;
import live.qsmc.quipt.minecraft.MinecraftIntegration;
import live.qsmc.quipt.minecraft.events.party.Party;
import org.json.JSONObject;

public class PartyFactory implements ConfigObject.Factory<Party> {

    @Override
    public Party createFromJson(QuiptIntegration integration, JSONObject json) {
        if (integration instanceof MinecraftIntegration<?, ?> mi && mi.instance() instanceof MinecraftCoreModule<?, ?> mc) {
            return ConfigObject.Factory.super.createFromJson(integration, json);
        }
        throw new IllegalArgumentException("QuiptIntegration must be an instance of MinecraftCoreModule to create Parties.");
    }
}
