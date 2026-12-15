package live.qsmc.quipt.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import live.qsmc.quipt.core.config.factories.ConfigStringFactory;
import live.qsmc.quipt.core.config.factories.GenericFactory;
import live.qsmc.quipt.minecraft.MinecraftCoreModule;
import live.qsmc.quipt.minecraft.commands.executors.QuiptCommand;
import live.qsmc.quipt.minecraft.commands.executors.WebhookCommand;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import live.qsmc.quipt.minecraft.events.party.Party;
import live.qsmc.quipt.velocity.commands.VelocityCommandExecutor;
import live.qsmc.quipt.velocity.commands.executors.VelocityCommonCommandExecutor;
import live.qsmc.quipt.velocity.players.ProxyPlayers;

import java.nio.file.Path;
import java.util.function.Supplier;


public class QuiptVelocity extends QuiptProxy implements MinecraftCoreModule<QuiptVelocity.VelocityIntegration, ProxyPlayers> {

    private ProxyPlayers players = null;
    private final Supplier<ProxyPlayers> playerManager = ProxyPlayers::new;
    private PartyConfig parties = null;


    @Inject
    public QuiptVelocity(ProxyServer server, @DataDirectory Path dataDirectory) {
        super(server, dataDirectory);
    }



    @Override
    public void enable() {
        new VelocityCommandExecutor.Builder(new VelocityCommonCommandExecutor<>(this, QuiptCommand.class, "vquipt")).register();
        new VelocityCommandExecutor.Builder(new VelocityCommonCommandExecutor<>(this, WebhookCommand.class, "vwebhook")).register();
    }

    public ProxyPlayers players() {
        if (players == null) {
            integration().logger().log("Players", "Initializing players...");
            players = playerManager.get();
        }
        return players;
    }

    public PartyConfig parties(){
        if(parties == null){
            integration().logger().log("Parties", "Initializing Party Handler...");
            players();
            integration().configs().factory(new ConfigStringFactory());
            integration().configs().factory(new GenericFactory<>(Party.class));
            parties = integration().configs().register(PartyConfig.class);
        }
        return parties;
    }
}
