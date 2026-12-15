package live.qsmc.quipt.fabric;

import live.qsmc.quipt.core.config.factories.ConfigStringFactory;
import live.qsmc.quipt.core.config.factories.GenericFactory;
import live.qsmc.quipt.fabric.commands.executors.FabricCommonCommandExecutor;
import live.qsmc.quipt.fabric.players.FabricPlayers;
import live.qsmc.quipt.minecraft.MinecraftCoreModule;
import live.qsmc.quipt.minecraft.commands.executors.QuiptCommand;
import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.data.annotations.Nullable;
import live.qsmc.quipt.fabric.commands.FabricCommandExecutor;
import live.qsmc.quipt.fabric.net.PluginMessageEvent;
import live.qsmc.quipt.fabric.net.PluginMessagePacket;
import live.qsmc.quipt.fabric.listener.FabricLifecycleListener;
import live.qsmc.quipt.minecraft.commands.executors.WebhookCommand;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import live.qsmc.quipt.minecraft.events.party.Party;
import live.qsmc.quipt.minecraft.server.ResourcePackHandler;
import live.qsmc.quipt.minecraft.utils.chat.MessageUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

import static net.kyori.adventure.text.Component.text;

public class QuiptFabric extends QuiptMod implements ServerPlayNetworking.PlayPayloadHandler<PluginMessagePacket>, MinecraftCoreModule<QuiptFabric.FabricIntegration, FabricPlayers> {

    private static QuiptFabric instance = null;

    private ResourcePackHandler packHandler = null;

    public static Identifier BUNGEE_CHANNEL = Identifier.fromNamespaceAndPath("bungeecord", "main");

    private FabricPlayers players = null;
    private final Supplier<FabricPlayers> playerManager = FabricPlayers::new;
    private PartyConfig parties = null;

    @Nullable
    public static QuiptFabric instance() {
        return instance;
    }

    @Override
    public void onInitialize() {

        instance = this;
        MessageUtils.init();
        MessageUtils.register(
            "cmd.update.usage",
            text("Usage: /update <group> <plugin> <build> <artifact>"));

        MessageUtils.register(
            "cmd.webhook.usage",
            text("Usage: /webhook <add|remove> <webhook> <url>"));

        MessageUtils.register(
            "cmd.account.usage",
            text("Usage: /account help"));

        MessageUtils.register(
            "cmd.account.help.usage",
            text("--------[Set up your Quipt Account]--------", NamedTextColor.GREEN)
                .appendNewline()
                .append(text("If you already have an account:", NamedTextColor.WHITE))
                .appendNewline()
                .append(text("    - You can run ", NamedTextColor.WHITE))
                .append(text("/account link <username> <password>", NamedTextColor.GRAY))
                .append(text(" to link your server to your Quipt account. OR", NamedTextColor.WHITE))
                .appendNewline()
                .append(text("    - You can run ", NamedTextColor.WHITE))
                .append(text("/account token <access_token>", NamedTextColor.GRAY))
                .append(text(" to limit what permissions this server has access to.", NamedTextColor.WHITE))
                .appendNewline()
                .appendNewline()
                .append(text("If you don't have an account yet:", NamedTextColor.WHITE))
                .appendNewline()
                .append(text("    - First run ", NamedTextColor.WHITE))
                .append(text("/account register <username> <password> <email>", NamedTextColor.GRAY))
                .appendNewline()
                .append(text("    - Then check your email for a verification link. You may need to check in your spam folder.", NamedTextColor.WHITE))
                .appendNewline()
                .append(text("    - After verifying your email, you can link your account using the command above.", NamedTextColor.WHITE))
                .appendNewline()
                .append(text("---------------------------------------", NamedTextColor.GREEN)));

        MessageUtils.register(
            "cmd.account.register.usage",
            text("Usage: /account register <username> <password> <email>"));


        MessageUtils.register(
            "quipt.account.register.success",
            text("Account registration has started. Please check your email for a verification link."));

        MessageUtils.register(
            "quipt.dump.success",
            "{\"color\":\"dark_green\",\"extra\":[{\"color\":\"green\",\"text\":\" has been uploaded successfully.\"},\"\\n\",{\"color\":\"green\",\"text\":\"Click \"},{\"color\":\"yellow\",\"click_event\":{\"action\":\"open_url\",\"url\":\"[1]\"},\"text\":\"here\"},{\"color\":\"green\",\"text\":\" to download.\"}],\"text\":\"[0]\"}");

        MessageUtils.register(
            "cmd.quipt.usage",
            text("Usage: /quipt <list|help>"));

        MessageUtils.save();
        //Load Quipt itself
        initialize(FabricLoader.getInstance().getModContainer("quipt").get());
//        new FabricCommandExecutor.Builder(new UpdateCommand(this)).register();
        new FabricCommandExecutor.Builder(new FabricCommonCommandExecutor<>(this, QuiptCommand.class, "quipt")).register();
        new FabricCommandExecutor.Builder(new FabricCommonCommandExecutor<>(this, WebhookCommand.class, "webhooks")).register();
        //Load other Quipt mods
        FabricLoader.getInstance().getEntrypointContainers("quipt", QuiptMod.class)
                .forEach(container -> container.getEntrypoint().run(container));
//        PayloadTypeRegistry.clientboundPlay().register(PluginMessagePacket.CHANNEL_ID, PluginMessagePacket.CODEC);
//        PayloadTypeRegistry.serverboundPlay().register(PluginMessagePacket.CHANNEL_ID, PluginMessagePacket.CODEC);

//        ServerPlayNetworking.registerGlobalReceiver(PluginMessagePacket.CHANNEL_ID, this);

        // Register server lifecycle listener for graceful shutdown
        ServerLifecycleEvents.SERVER_STOPPING.register(new FabricLifecycleListener());


    }

    @Override
    public void receive(PluginMessagePacket payload, ServerPlayNetworking.Context context) {
        PluginMessageEvent.EVENT.invoker().onReceive(payload, context);
    }

    public ResourcePackHandler packHandler() {
        if(packHandler == null){
            integration.logger().log("ResourcePackHandler", "Initializing Resource Pack Handler...");
            packHandler = new ResourcePackHandler(Quipt.INSTANCE.server(), integration);
            Quipt.INSTANCE.server().handler().handle("resources", packHandler, "resources/*");
//            packHandler.setUrl(resourceConfig.repo_url);
        }
        return packHandler;
    }

    public FabricPlayers players() {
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


