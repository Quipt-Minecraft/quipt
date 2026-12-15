package live.qsmc.quipt.minecraft;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import live.qsmc.quipt.minecraft.api.PlayerManager;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import net.kyori.adventure.audience.Audience;

public interface MinecraftCoreModule<Q extends QuiptIntegration, M extends PlayerManager<? extends Audience, ? extends MinecraftPlayer<?>>> {

    Q integration();

    M players();

    PartyConfig parties();

}
