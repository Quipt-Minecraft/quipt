package live.qsmc.quipt.paper.api.players;

import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.json.JSONObject;

import java.util.UUID;

public class PaperPlayer extends MinecraftPlayer<Player> {

    public long last_seen;

    /**
     * @param json Raw data
     * @deprecated Use {@link #PaperPlayer(org.bukkit.entity.Player)} instead.
     */
    @Deprecated
    public PaperPlayer(JSONObject json) {
        super(json);
        super.metadata = json.optJSONObject("metadata", new JSONObject());
    }

    @Override
    public Component name() {
        return player().getPlayer().name();
    }

    @Override
    public String getName() {
        return player().getName();
    }

    public PaperPlayer(org.bukkit.entity.Player player) {
        super(player.getUniqueId());
        this.last_seen = System.currentTimeMillis();
    }

    public PaperPlayer(UUID uuid) {
        super(uuid);
    }

    @Override
    public void fromJson(JSONObject json) {
        super.fromJson(json);
    }

    @Override
    public UUID uuid() {
        return UUID.fromString(id);
    }

    @Override
    public void sendMessage(Component text) {
        Player player = player().getPlayer();
        if (player != null)
            player.sendMessage(text);
    }

    public long lastSeen() {
        return last_seen;
    }

    public OfflinePlayer player() {
        return Bukkit.getOfflinePlayer(UUID.fromString(id));
    }

//    @Override
//    public int getStatistic(MinecraftStat stat) {
//        return 0;
//    }

//    @Override
//    public int getStatistic(MinecraftStat stat, MinecraftMaterial material) {
//        return 0;
//    }

//    @Override
//    public int getStatistic(MinecraftStat stat, MinecraftEntityType entity) {
//        return 0;
//    }

    @Override
    public void teleport(MinecraftPlayer<Player> target) {
        //todo change return to TeleportRequest and set up Request system
        Player player = player().getPlayer();
        Player targetPlayer = ((PaperPlayer) target).player().getPlayer();
        if (player != null && targetPlayer != null) {
            player.teleport(targetPlayer);
        }
    }


}