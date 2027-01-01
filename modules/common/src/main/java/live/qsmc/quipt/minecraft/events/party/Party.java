package live.qsmc.quipt.minecraft.events.party;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.objects.ConfigMap;
import live.qsmc.quipt.core.config.objects.ConfigObject;
import live.qsmc.quipt.core.config.objects.ConfigString;
import live.qsmc.quipt.minecraft.MinecraftCoreModule;
import live.qsmc.quipt.minecraft.MinecraftIntegration;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import live.qsmc.quipt.minecraft.utils.chat.MessageUtils;
import net.kyori.adventure.text.Component;
import org.json.JSONObject;

import java.util.Optional;

public class Party extends ConfigObject {


    private ConfigMap<ConfigString> members;

    public Party(MinecraftCoreModule<?, ?> module, JSONObject json) {
        this(module.integration());
        this.fromJson(json);
    }

    public Party(QuiptIntegration integration) {
        super(integration);
        members = new ConfigMap<>(integration);
    }

    public MinecraftIntegration<?, ?> integration() {
        if (!(integration instanceof MinecraftIntegration))
            throw new IllegalStateException("Integration is not a MinecraftIntegration");
        return (MinecraftIntegration<?, ?>) integration;
    }

    public ConfigMap<ConfigString> members() {
        return members;
    }


    public void join(MinecraftPlayer<?> player) {

        ConfigString packet = new ConfigString(integration(),
                player.uuid().toString(),
                player.getName());
        if (integration instanceof MinecraftIntegration<?, ?> mi && mi.instance() instanceof MinecraftCoreModule<?, ?> mc) {
            PartyConfig config = mc.parties();
            Optional<Party> previousParty = config.get(player);
            previousParty.ifPresent(party -> party.leave(player));

            members.put(packet);
            config.save();
            Component text = MessageUtils.get("quipt.party.join", this.id);
            player.sendMessage(text);
        }
    }

    public void leave(MinecraftPlayer<?> player) {
        if (integration instanceof MinecraftIntegration<?, ?> mi && mi.instance() instanceof MinecraftCoreModule<?, ?> mc) {
            ConfigString packet = new ConfigString(integration(), player.uuid().toString(), player.getName());

            members.remove(packet);
            mc.parties().save();
            player.sendMessage(MessageUtils.get("quipt.party.leave", this.id));
            return;
        }
        throw new IllegalStateException("Integration is not a MinecraftCoreModule");
    }

    @Override
    public JSONObject json() {
        JSONObject json = super.json();
        json.put("members", members.json());
        return json;
    }

    @Override
    public void fromJson(JSONObject json) {
        super.fromJson(json);
        if (members == null)
            members = new ConfigMap<>(integration());
        if (json.has("members"))
            members.fromJson(json.getJSONObject("members"));
    }
}
