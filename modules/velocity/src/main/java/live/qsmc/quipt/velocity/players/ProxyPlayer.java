package live.qsmc.quipt.velocity.players;

import com.velocitypowered.api.proxy.Player;
import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.json.JSONObject;

import java.util.UUID;

public class ProxyPlayer extends MinecraftPlayer<Player> {


    public ProxyPlayer(Player audience) {
        super(audience);
    }

    @Deprecated
    public ProxyPlayer(JSONObject json) {
        super(json);
    }

    public ProxyPlayer(UUID uuid) {
        super(uuid);
    }

    @Override
    public void teleport(MinecraftPlayer<Player> target) {

    }

    @Override
    public Component name() {
        return null;
    }

    @Override
    public String getName() {
        return "";
    }

    @Override
    public void sendMessage(Component text) {

    }
}
