package live.qsmc.quipt.paper;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.config.factories.ConfigStringFactory;
import live.qsmc.quipt.core.config.factories.GenericFactory;
import live.qsmc.quipt.core.data.annotations.Nullable;
import live.qsmc.quipt.core.data.registries.Registries;
import live.qsmc.quipt.minecraft.MinecraftCoreModule;
import live.qsmc.quipt.minecraft.commands.executors.QuiptCommand;
import live.qsmc.quipt.minecraft.commands.executors.WebhookCommand;
import live.qsmc.quipt.minecraft.config.factories.PartyFactory;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import live.qsmc.quipt.minecraft.config.files.ResourceConfig;
import live.qsmc.quipt.minecraft.events.party.Party;
import live.qsmc.quipt.minecraft.server.ResourcePackHandler;
import live.qsmc.quipt.minecraft.utils.chat.MessageUtils;
import live.qsmc.quipt.paper.api.players.PaperPlayers;
import live.qsmc.quipt.paper.assembler.AssemblerService;
import live.qsmc.quipt.paper.commands.PaperCommandExecutor;
import live.qsmc.quipt.paper.commands.executors.*;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemType;

import java.util.function.Supplier;

import static net.kyori.adventure.text.Component.text;

public class QuiptPaper extends QuiptPlugin implements MinecraftCoreModule<QuiptPlugin.PaperIntegration, PaperPlayers> {


    private ResourcePackHandler packHandler = null;

    private static QuiptPaper instance = null;

    private PaperPlayers players = null;
    private final Supplier<PaperPlayers> playerManager = PaperPlayers::new;
    private PartyConfig parties = null;

    @Nullable
    public static QuiptPaper instance() {
        return instance;
    }


    @Override
    public void enable() {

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

        MessageUtils.register(
                "quipt.party.create",
                text("Party created with ID: [0]")
        );

        MessageUtils.register(
                "quipt.party.join",
                text("You have joined party [0].", NamedTextColor.GREEN)
        );

        MessageUtils.register(
                "quipt.party.leave",
                text("You have left [0] party.", NamedTextColor.RED)
        );

        MessageUtils.save();

        if (integration().configs().config(ResourceConfig.class) == null)
            integration().configs().register(ResourceConfig.class);
        ResourceConfig config = integration().configs().config(ResourceConfig.class);
        if (config != null && config.enabled) {
            packHandler().start();
        }

        integration().logger().log("Paper", "QuiptPaper for Paper enabled!");

        parties();
    }

    @Override
    public void commands() {
        new PaperCommandExecutor.Builder(new PaperCommonCommandExecutor<>(this, QuiptCommand.class, "quipt")).register();
        new PaperCommandExecutor.Builder(new PaperCommonCommandExecutor<>(this, WebhookCommand.class, "webhook")).register();
        new PaperCommandExecutor.Builder(new PartyCommand(this)).register();
        AssemblerService.initialize(this);
        new PaperCommandExecutor.Builder(new AssemblerCommand(this)).register();
    }

    @Override
    public void listeners() {

    }

    public ResourcePackHandler packHandler() {
        if (packHandler == null) {
            integration.logger().log("ResourcePackHandler", "Initializing Resource Pack Handler...");
            packHandler = new ResourcePackHandler(Quipt.INSTANCE.server(), integration);
            Quipt.INSTANCE.server().handler().handle("resources", packHandler, "resources/*");
//            packHandler.setUrl(resourceConfig.repo_url);
        }
        return packHandler;
    }

    public PaperPlayers players() {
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
            integration().configs().factory(new PartyFactory());
            parties = integration().configs().register(PartyConfig.class);
        }
        return parties;
    }

}
