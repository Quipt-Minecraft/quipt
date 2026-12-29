package live.qsmc.quipt.minecraft.config.files;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.Config;
import live.qsmc.quipt.core.config.ConfigTemplate;
import live.qsmc.quipt.core.config.ConfigValue;
import live.qsmc.quipt.core.config.objects.ConfigMap;
import live.qsmc.quipt.core.config.objects.ConfigString;
import live.qsmc.quipt.minecraft.MinecraftCoreModule;
import live.qsmc.quipt.minecraft.MinecraftIntegration;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import live.qsmc.quipt.minecraft.events.party.Party;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import org.json.JSONObject;

import java.io.File;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;

@ConfigTemplate(name = "party", ext = ConfigTemplate.Extension.JSON)
public class PartyConfig extends Config {

    @ConfigValue
    public ConfigMap<Party> parties;

    /**
     * Creates a new config file
     *
     * @param file        The file to save to
     * @param name        The name of the config
     * @param extension   The extension of the config
     * @param integration The plugin that owns this config
     */
    public PartyConfig(File file, String name, ConfigTemplate.Extension extension, QuiptIntegration integration) {
        super(file, name, extension, integration);
        parties = new ConfigMap<>(integration);
    }

    @Override
    public void update(Field versionField, int storedVersion) {

    }

    public Party create(String name) {
        if (parties.contains(name)) return get(name);
        JSONObject partyData = new JSONObject();
        partyData.put("id", name);
        partyData.put("members", new JSONObject());
        QuiptIntegration integration = integration();
        if (integration instanceof MinecraftIntegration<?,?> mi && mi.instance() instanceof MinecraftCoreModule<?,?> m){
            Party party = new Party(m, partyData);
            parties.put(party);
            save();
            return party;
        }
        return null;
    }

    public Party get(String name) {
        if (!parties.contains(name)) return null;
        return parties.get(name);
    }

    public Optional<Party> get(MinecraftPlayer<?> player) {
        ConfigString packet = new ConfigString(integration(), player.uuid().toString(), player.getName());

        for (Party party : parties.values()) {
            if (party.members().contains(packet)) {
                return Optional.of(party);
            }
        }
        return Optional.empty();
    }

    public void remove(Party party) {
        parties.remove(party.id());
        save();
    }
}