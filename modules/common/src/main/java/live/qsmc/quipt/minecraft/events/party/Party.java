package live.qsmc.quipt.minecraft.events.party;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.objects.ConfigMap;
import live.qsmc.quipt.core.config.objects.ConfigObject;
import live.qsmc.quipt.core.config.objects.ConfigString;
import live.qsmc.quipt.minecraft.MinecraftIntegration;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import live.qsmc.quipt.minecraft.utils.chat.MessageUtils;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import org.json.JSONObject;

import java.util.Optional;

public class Party extends ConfigObject {


    public ConfigMap<ConfigString> members;

    public Party(QuiptIntegration integration, JSONObject json) {
        this(integration);
        this.fromJson(json);
    }

    public Party(QuiptIntegration integration) {
        super(integration);
        members = new ConfigMap<>(integration);
    }

    public MinecraftIntegration<?,?,?,?,?> integration() {
        if(!(integration instanceof MinecraftIntegration))
            throw new IllegalStateException("Integration is not a MinecraftIntegration");
        return (MinecraftIntegration<?,?,?,?,?>) integration;
    }


    public void join(Audience player) {

        ConfigString packet = new ConfigString(integration(), player.get(Identity.UUID).orElseThrow().toString(), player.get(Identity.NAME).orElseThrow());

        PartyConfig config = integration().parties();
        Optional<Party> previousParty = config.get(player);
        previousParty.ifPresent(party -> party.leave(player));

        members.put(packet);
        config.save();
        player.sendMessage(MessageUtils.get("lastlife.party.join", this.id));
    }

    public void leave(Audience player) {
        ConfigString packet = new ConfigString(integration(), player.get(Identity.UUID).orElseThrow().toString(), player.get(Identity.NAME).orElseThrow());

        members.remove(packet);
        integration().parties().save();
        player.sendMessage(MessageUtils.get("lastlife.party.leave", this.id));

    }
}
