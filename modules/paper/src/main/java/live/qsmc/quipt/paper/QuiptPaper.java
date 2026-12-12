package live.qsmc.quipt.paper;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.data.annotations.Nullable;
import live.qsmc.quipt.core.data.registries.Registries;
import live.qsmc.quipt.minecraft.commands.executors.QuiptCommand;
import live.qsmc.quipt.minecraft.commands.executors.WebhookCommand;
import live.qsmc.quipt.minecraft.config.files.ResourceConfig;
import live.qsmc.quipt.minecraft.server.ResourcePackHandler;
import live.qsmc.quipt.minecraft.utils.chat.MessageUtils;
import live.qsmc.quipt.paper.api.players.PaperPlayers;
import live.qsmc.quipt.paper.assembler.AssemblerService;
import live.qsmc.quipt.paper.commands.PaperCommandExecutor;
import live.qsmc.quipt.paper.commands.executors.*;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemType;

import static net.kyori.adventure.text.Component.text;

public class QuiptPaper extends QuiptPlugin {


    private ResourcePackHandler packHandler = null;

    private static QuiptPaper instance = null;

    @Nullable
    public static QuiptPaper instance() {
        return instance;
    }


    @Override
    public void enable() {

        instance = this;


        if (integration().configs().config(ResourceConfig.class) == null)
            integration().configs().register(ResourceConfig.class);
        ResourceConfig config = integration().configs().config(ResourceConfig.class);
        if (config != null && config.enabled) {
            packHandler().start();
        }

        integration().logger().log("Paper", "QuiptPaper for Paper enabled!");

        integration().parties();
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

}
