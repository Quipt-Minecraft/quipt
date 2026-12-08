package live.qsmc.quipt.paper.assembler;

import live.qsmc.quipt.paper.QuiptPaper;
import live.qsmc.quipt.paper.QuiptPlugin;
import live.qsmc.quipt.paper.assembler.definition.AssemblerDefinition;
import live.qsmc.quipt.paper.assembler.loader.AssemblerDefinitionLoader;
import live.qsmc.quipt.paper.assembler.model.AssemblyResult;
import live.qsmc.quipt.paper.assembler.model.PlacedPiece;
import live.qsmc.quipt.paper.assembler.placer.StructurePlacer;
import live.qsmc.quipt.paper.assembler.planner.AssemblerPlanner;
import live.qsmc.quipt.paper.assembler.render.NbtIO;
import live.qsmc.quipt.paper.assembler.render.StructureRenderer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.structure.Structure;
import org.bukkit.structure.StructureManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;
import java.nio.file.Files;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Public API for the assembler.
 * Provides generate, reload, and dryRun methods.
 */
public class AssemblerService {

    private static final Logger log = LoggerFactory.getLogger(AssemblerService.class);
    private static QuiptPlugin plugin;
    private static AssemblerDefinitionLoader loader;
    private static StructurePlacer placer;

    //Utility Class
    private AssemblerService(){

    }

    public static void initialize(QuiptPlugin plugin) {
        AssemblerService.plugin = plugin;
        AssemblerService.loader = new AssemblerDefinitionLoader(plugin.integration());
        AssemblerService.placer = new StructurePlacer(plugin);
        // Initial load
        reload();
    }

    /**
     * Generate a structure at the given location.
     *
     * @param definitionId the assembler definition ID (e.g., "ns:dungeon")
     * @param budget maximum total room cost
     * @param seed the random seed (0 for random)
     * @return a CompletableFuture with the assembly result
     */
    public static CompletableFuture<AssemblyResult> generate(String definitionId, int budget, long seed) {
        CompletableFuture<AssemblyResult> future = new CompletableFuture<>();

        Optional<AssemblerDefinition> definitionOptional = loader.getDefinition(definitionId);
        if (definitionOptional.isEmpty()) {
            log.error("Assembler definition not found: {}", definitionId);
            future.completeExceptionally(new IllegalArgumentException("Definition not found: " + definitionId));
            return future;
        }
        if (budget < 0) {
            future.completeExceptionally(new IllegalArgumentException("Budget cannot be negative"));
            return future;
        }

        long actualSeed = seed == 0 ? System.currentTimeMillis() : seed;
        AssemblerPlanner planner = new AssemblerPlanner(loader.getRooms(), loader.getPools(), actualSeed);

        AssemblerDefinition definition = definitionOptional.get();
        AssemblyResult result = planner.plan(definition, budget);
        if (result == null) {
            log.warn("Planning failed for definition: {}", definitionId);
            future.completeExceptionally(new IllegalStateException("Planning failed"));
            return future;
        }

        future.complete(result);
        return future;
    }

    /**
     * Package all placed pieces of an assembly into one structure NBT file.
     * Must be called on the server thread.
     *
     * @param assembly the assembly result
     * @return the written file, in the plugin's "assembler" data folder
     * @throws IOException if the file cannot be written
     */
    public static File render(AssemblyResult assembly) throws IOException {
        File file = new File(plugin.getDataFolder(), "assembler/assembly_" + assembly.getSeed() + ".nbt");
        render(assembly, file);
        return file;
    }

    /**
     * Package all placed pieces of an assembly into one structure NBT file.
     * Must be called on the server thread.
     *
     * @param assembly the assembly result
     * @param file the file to write
     * @throws IOException if the file cannot be written
     */
    public static void render(AssemblyResult assembly, File file) throws IOException {
        StructureRenderer renderer = new StructureRenderer(AssemblerService::loadTemplate, StructureRenderer::bukkitTransform);
        Map<String, Object> nbt = renderer.render(assembly);

        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            Files.createDirectories(parent.toPath());
        }
        try (OutputStream out = Files.newOutputStream(file.toPath())) {
            NbtIO.write(nbt, out);
        }
        log.info("Rendered {} pieces to {}", assembly.getPieceCount(), file.getAbsolutePath());
    }

    private static Map<String, Object> loadTemplate(String roomKey) {
        NamespacedKey key = NamespacedKey.fromString(roomKey);
        if (key == null) {
            log.warn("Invalid room key: {}", roomKey);
            return null;
        }
        StructureManager manager = Bukkit.getStructureManager();
        Structure structure = manager.loadStructure(key);
        if (structure == null) {
            return null;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            manager.saveStructure(bytes, structure);
            return NbtIO.read(new ByteArrayInputStream(bytes.toByteArray()));
        } catch (IOException e) {
            log.error("Failed to read structure {}: {}", roomKey, e.getMessage());
            return null;
        }
    }

    public static void place(CompletableFuture<AssemblyResult> future, Location location, Consumer<AssemblyResult> success, BiConsumer<AssemblyResult, Throwable> failure){
        future.whenComplete((result, error) -> {
                    if (error != null) {
                        failure.accept(result, error);
                    } else {
                        placer.place(result, location);
                        success.accept(result);
                    }
        });
    }

    /**
     * Reload all assembler definitions and rooms.
     */
    public static void reload() {

        loader.reload();
        log.info("Assembler definitions reloaded: {} definitions, {} template pools, {} rooms",
                loader.getDefinitions().size(), loader.getPools().size(), loader.getRooms().size());
    }

    /**
     * Get the loader for access to cached data.
     */
    public static AssemblerDefinitionLoader getLoader() {
        return loader;
    }

    /**
     * Log the dry run results.
     */
    public static void logDryRun(CompletableFuture<AssemblyResult> future, int budget, Consumer<AssemblyResult> success, BiConsumer<AssemblyResult, Throwable> failure) {

        future.whenComplete((result, error) -> {
            if (error != null) {
                log.info("=== Dry Run Failed ===");
                failure.accept(result, error);
            } else {
                log.info("=== Dry Run Results ===");
                log.info("Pieces: {}", result.getPieceCount());
                log.info("Total cost: {}/{}", result.getTotalCost(), budget);
                log.info("Bounds: ({},{},{}) to ({},{},{})",
                        result.getMinX(), result.getMinY(), result.getMinZ(),
                        result.getMaxX(), result.getMaxY(), result.getMaxZ());
                log.info("Seed: {}", result.getSeed());
                for (PlacedPiece piece : result.getPieces()) {
                    log.info("  - {} at ({},{},{}) cost={}",
                            piece.roomKey(), piece.worldX(), piece.worldY(), piece.worldZ(), piece.cost());
                }
                log.info("=== End Dry Run ===");
                success.accept(result);

            }
        });
    }
}
