package live.qsmc.quipt.fabric.players;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.platform.modcommon.impl.server.ServerPlayerAudience;
import net.kyori.adventure.text.Component;
import org.json.JSONObject;

import java.util.UUID;

public class FabricPlayer extends MinecraftPlayer<ServerPlayerAudience> {


    public FabricPlayer(JSONObject json) {
        super(json);
    }

    @Deprecated
    public FabricPlayer(ServerPlayerAudience audience) {
        super(audience);
    }

    public FabricPlayer(UUID uuid) {
        super(uuid);
    }

    @Override
    public void teleport(MinecraftPlayer<ServerPlayerAudience> target) {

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
