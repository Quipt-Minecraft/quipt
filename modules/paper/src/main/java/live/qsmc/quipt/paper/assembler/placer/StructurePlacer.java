package live.qsmc.quipt.paper.assembler.placer;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import live.qsmc.quipt.paper.QuiptPaper;
import live.qsmc.quipt.paper.assembler.model.AssemblyResult;
import live.qsmc.quipt.paper.assembler.model.PlacedPiece;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JigsawBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.CraftJigsaw;
import org.bukkit.craftbukkit.util.CraftLocation;
import org.bukkit.util.Vector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/**
 * Places planned pieces in the world, in batches per tick.
 */
public class StructurePlacer {

    private static final Logger log = LoggerFactory.getLogger(StructurePlacer.class);

    private final org.bukkit.plugin.java.JavaPlugin plugin;
    private final int piecesPerTick;

    public StructurePlacer(org.bukkit.plugin.java.JavaPlugin plugin) {
        this(plugin, 8);
    }

    public StructurePlacer(org.bukkit.plugin.java.JavaPlugin plugin, int piecesPerTick) {
        this.plugin = plugin;
        this.piecesPerTick = piecesPerTick;
    }

    /**
     * Place all pieces from the assembly result in the world.
     *
     * @param result the assembly result
     * @param origin the origin location in the world
     * @return a CompletableFuture that completes when all pieces are placed
     */
    public CompletableFuture<AssemblyResult> place(AssemblyResult result, Location origin) {
        CompletableFuture<AssemblyResult> future = new CompletableFuture<>();
        List<PlacedPiece> pieces = result.getPieces();
        World world = origin.getWorld();

        if (pieces.isEmpty()) {
            future.complete(result);
            return future;
        }

        log.info("Placing {} pieces at ({}, {}, {})", pieces.size(),
                origin.getX(), origin.getY(), origin.getZ());

        // Start batch placement
        placeBatch(result, origin, pieces, 0, future);

        return future;
    }

    /**
     * Place a batch of pieces, scheduling the next batch if needed.
     */
    private void placeBatch(AssemblyResult result, Location origin,
                            List<PlacedPiece> pieces, int index,
                            CompletableFuture<AssemblyResult> future) {
        World world = origin.getWorld();
        org.bukkit.structure.StructureManager manager = org.bukkit.Bukkit.getStructureManager();
        Random random = new Random(result.getSeed());

        int end = Math.min(index + piecesPerTick, pieces.size());

        for (int i = index; i < end; i++) {
            PlacedPiece piece = pieces.get(i);

            // Parse the room key into namespace:key
            String[] parts = piece.roomKey().split(":", 2);
            if (parts.length != 2) {
                log.warn("Invalid room key: {}", piece.roomKey());
                continue;
            }

            NamespacedKey key = new NamespacedKey(parts[0], parts[1]);

            // Load the structure

            org.bukkit.structure.Structure structure = manager.loadStructure(key);
            if (structure == null) {
                log.warn("Failed to load structure: {}", piece.roomKey());
                continue;
            }


            // Calculate placement location
            Location location = piece.getLocation(origin);

            // Ensure chunk is loaded
            Chunk chunk = location.getChunk();
            if (!chunk.isLoaded()) {
                chunk.load();
            }

            // Convert rotation/mirror enums
            StructureRotation rotation = piece.rotation();
            Mirror mirror = piece.mirror();

            // Place the structure
            try {

                int palette = random.nextInt(structure.getPaletteCount());

                structure.place(location, false, rotation, mirror, palette, 1.0f, random);

                Bukkit.getScheduler().runTaskLater(QuiptPaper.instance(), () -> {
                    for(Vector vec : piece.getOccupiedPositions()){
                        Location loc = location.clone().add(vec);
                        org.bukkit.block.Block block = world.getBlockAt(loc);
                        if (block.getState() instanceof CraftJigsaw craftJigsaw) {
                            try {
                                innerJigsaw(craftJigsaw);
                            } catch (CommandSyntaxException e) {
                                throw new RuntimeException(e);
                            }
                        }
                    }
                }, 5 * 20);

            } catch (Exception e) {
                log.error("Failed to place structure {} at ({}, {}, {}): {}",
                        piece.roomKey(), location.getX(), location.getY(), location.getZ(),
                        e.getMessage());
            }
        }

        if (end < pieces.size()) {
            // Schedule next batch on next tick
            Bukkit.getScheduler().runTaskLater(
                    plugin,
                    () -> placeBatch(result, origin, pieces, end, future),
                    1L
            );
        } else {
            // All pieces placed
            log.info("Finished placing {} pieces", pieces.size());
            future.complete(result);
        }
    }

    public void innerJigsaw(CraftJigsaw craftJigsaw) throws CommandSyntaxException {
        JigsawBlockEntity jigsaw = craftJigsaw.getBlockEntity();
        String rawBlockData = jigsaw.getFinalState();
        Location location = craftJigsaw.getLocation();

        ServerLevel level = ((CraftWorld) location.getWorld()).getHandle();
        BlockPos pos = CraftLocation.toBlockPos(location);

        // 1. Parse "id[properties]{nbt}"
        StringReader reader = new StringReader(rawBlockData);
        BlockStateParser.BlockResult result = BlockStateParser.parseForBlock(
                level.registryAccess().lookupOrThrow(Registries.BLOCK), reader, true);
        if (reader.canRead()) {
            throw new IllegalArgumentException("Trailing data: " + reader.getRemaining());
        }

        // 2. Place the block, which creates the block entity if it has one
        BlockState state = result.blockState(); // NMS BlockState, not Bukkit's
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);

        // 3. Apply the NBT, if there was any
        CompoundTag nbt = result.nbt();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (nbt != null && blockEntity != null) {
            blockEntity.loadWithComponents(
                    TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), nbt));
            blockEntity.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }
}
