package live.qsmc.quipt.minecraft;

import live.qsmc.quipt.core.data.Metadata;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.config.factories.GenericFactory;
import live.qsmc.quipt.minecraft.api.MinecraftPlayer;
import live.qsmc.quipt.minecraft.api.PlayerManager;
import live.qsmc.quipt.minecraft.config.files.PartyConfig;
import live.qsmc.quipt.minecraft.events.party.Party;
import live.qsmc.quipt.minecraft.utils.chat.MessageUtils;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.format.NamedTextColor;

import java.io.File;
import java.util.function.Function;
import java.util.function.Supplier;

import static net.kyori.adventure.text.Component.text;

public abstract class MinecraftIntegration<T, I, M extends PlayerManager<P, O>, P extends Audience, O extends MinecraftPlayer<P>> extends QuiptIntegration {

    private PartyConfig parties = null;
    private final Metadata metadata;
    private final String name;
    private final String id;
    private final String version;
    private final File folder;
    private final T instance;
    private M players = null;
    private final Supplier<M> playerManager;


    public MinecraftIntegration(Metadata metadata, T instance, Supplier<M> playerManager) {
        this.metadata = metadata;
        this.instance = instance;
        this.playerManager = playerManager;
        this.name = metadata.value("name", String.class);
        this.id = metadata.value("id", String.class);
        this.version = metadata.value("version", String.class);
        this.folder = metadata.value("folder", File.class);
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
    }

    public M players() {
        if (players == null) {
            logger().log("Players", "Initializing players...");
            players = playerManager.get();
        }
        return players;
    }

    public T instance() {
        return instance;
    }

    public String id() {
        return id;
    }

    public Metadata metadata() {
        return metadata;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String version() {
        return version;
    }

    @Override
    public File folder() {
        return folder;
    }



    public PartyConfig parties(){
        players();
        if(parties == null){
            logger().log("Parties", "Initializing Party Handler...");
            configs().factory(new GenericFactory<>(Party.class));
            parties = configs().register(PartyConfig.class);
        }
        return parties;
    }

    public abstract I identifier(String id);


    public abstract File addons();
}
