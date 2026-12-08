package live.qsmc.quipt.paper.commands.executors;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import live.qsmc.quipt.paper.QuiptPlugin;
import live.qsmc.quipt.paper.assembler.AssemblerService;
import live.qsmc.quipt.paper.assembler.model.AssemblyResult;
import live.qsmc.quipt.paper.commands.PaperCommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

/**
 * Command handler for /quipt assembler.
 * Supports: generate, reload, and dry-run.
 */
public class AssemblerCommand extends PaperCommandExecutor {


    public AssemblerCommand(QuiptPlugin plugin) {
        super(plugin, "assembler");
    }

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> arguments() {
        return literal(name())
                .then(literal("generate")
                        .then(argument("id", StringArgumentType.string())
                                .then(argument("budget", IntegerArgumentType.integer(0))
                                        .then(literal("--dry-run")
                                                .then(argument("seed", LongArgumentType.longArg())
                                                        .executes(this::dryRunWithSeed))
                                                .executes(this::dryRunDefaultSeed))
                                        .then(argument("seed", LongArgumentType.longArg())
                                                .executes(this::generate))
                                        .executes(this::generate)))
                )
                .then(literal("reload")
                        .executes(this::reload));
    }

    private int generate(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        int budget = IntegerArgumentType.getInteger(context, "budget");
        long seed;
        try {
            seed = context.getArgument("seed", long.class);
        } catch (IllegalArgumentException e) {
            seed = 1; // Default value when omitted
        }
        CommandSender sender = context.getSource().getSender();

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can generate structures.");
            return 0;
        }

        sender.sendMessage("Generating structure: " + id + " (budget: " + budget + ", seed: " + seed + ")");

        CompletableFuture<AssemblyResult> future = AssemblerService.generate(id, budget, seed);
        AssemblerService.place(future, player.getLocation(),
                (result) -> {
                    sender.sendMessage("Generated " + result.getPieceCount() + " pieces (cost: " + result.getTotalCost() + ")");
                },
                (result, error) -> {
                    sender.sendMessage("Generation failed: " + error.getMessage());
                });

        return 1;
    }

    private int dryRunDefaultSeed(CommandContext<CommandSourceStack> context) {
        return dryRun(context, 0);
    }

    private int dryRunWithSeed(CommandContext<CommandSourceStack> context) {
        long seed = LongArgumentType.getLong(context, "seed");
        return dryRun(context, seed);
    }

    private int dryRun(CommandContext<CommandSourceStack> context, long seed) {
        String id = StringArgumentType.getString(context, "id");
        int budget = IntegerArgumentType.getInteger(context, "budget");
        CommandSender sender = context.getSource().getSender();

        sender.sendMessage("Dry run: " + id + " (budget: " + budget + ")"
                + (seed != 0 ? " (seed: " + seed + ")" : ""));

        AssemblerService.logDryRun(AssemblerService.generate(id, budget, seed), budget,
                (result) -> {
                    try {
                        AssemblerService.render(result);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    sender.sendMessage("Dry run complete: " + result.getPieceCount() + " pieces (cost: " + result.getTotalCost() + ")");
                    sender.sendMessage("Bounds: (" + result.getMinX() + "," + result.getMinY() + "," + result.getMinZ() + ") to (" +
                            result.getMaxX() + "," + result.getMaxY() + "," + result.getMaxZ() + ")");
                },
                (result, error) -> {
                    sender.sendMessage("Dry run failed: " + error.getMessage());
                });


        return 1;
    }

    private int reload(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.getSource().getSender();
        AssemblerService.reload();
        sender.sendMessage("Assembler definitions reloaded.");
        return 1;
    }
}
