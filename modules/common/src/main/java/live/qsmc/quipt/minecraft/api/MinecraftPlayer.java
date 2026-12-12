package live.qsmc.quipt.minecraft.api;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.objects.ConfigObject;
import live.qsmc.quipt.core.data.Metadata;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.Component;
import org.json.JSONObject;

import java.util.UUID;

public abstract class MinecraftPlayer<A extends Audience> extends ConfigObject {

    public JSONObject metadata = new JSONObject();

    public MinecraftPlayer(UUID uuid) {
        super(Quipt.INSTANCE);
        super.id = uuid.toString();
    }

    @Deprecated
    public MinecraftPlayer(A audience) {
        this(audience.get(Identity.UUID).orElseThrow());
    }

    @Deprecated
    public MinecraftPlayer(JSONObject json) {
        super(Quipt.INSTANCE, json);
        if(json.has("metadata")){
            this.metadata = json.getJSONObject("metadata");
        }
    }


//    public abstract int getStatistic(MinecraftStat stat);
//    public abstract int getStatistic(MinecraftStat stat, MinecraftMaterial material);
//    public abstract int getStatistic(MinecraftStat stat, MinecraftEntityType entity);
    public abstract void teleport(MinecraftPlayer<A> target);


    public abstract Component name();

    public abstract String getName();

    public UUID uuid(){
        return UUID.fromString(id);
    }

    public abstract void sendMessage(Component text);

}
