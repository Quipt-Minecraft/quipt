package live.qsmc.quipt.paper.assembler.loader;

import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.data.registries.Registries;
import live.qsmc.quipt.core.data.registries.Registry;
import live.qsmc.quipt.paper.assembler.definition.AssemblerDefinition;
import live.qsmc.quipt.paper.assembler.definition.Pool;
import live.qsmc.quipt.paper.assembler.model.ParsedRoom;
import live.qsmc.quipt.paper.assembler.parser.RoomParser;
import org.bukkit.Bukkit;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Loads assembler definitions, template pools, and only the NBT structures
 * referenced by those definitions.
 */
public class AssemblerDefinitionLoader {

    private static final Logger log = LoggerFactory.getLogger(AssemblerDefinitionLoader.class);

    private final RoomParser roomParser;
    private final Registry<ParsedRoom> roomCache;
    private final Registry<AssemblerDefinition> definitionCache;
    private final Registry<Pool> poolCache;

    public AssemblerDefinitionLoader(QuiptIntegration integration) {
        this.roomParser = new RoomParser();
        roomCache =     Registries.register(integration.name() + ":assembler_rooms", (id, value) -> null);
        definitionCache = Registries.register(integration.name() + ":assembler_definitions", (id, value) -> null);
        poolCache = Registries.register(integration.name() + ":assembler_pools", (id, value) -> null);
    }

    /**
     * Reload definitions, pools, and referenced rooms from datapacks.
     */
    public void reload() {
        roomCache.clear();
        definitionCache.clear();
        poolCache.clear();

        scanDatapackFolders();

        log.info("Loaded {} assembler definitions, {} template pools, and {} rooms",
                definitionCache.size(), poolCache.size(), roomCache.size());
    }

    /**
     * Scan world datapack folders for definitions and rooms.
     */
    private void scanDatapackFolders() {
        File worldFolder = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName());
        File datapacksDir = new File(worldFolder, "datapacks");
        List<File> dataDirs = new ArrayList<>();
        File[] packs = datapacksDir.listFiles(File::isDirectory);
        if (packs != null) {
            for (File pack : packs) {
                File dataDir = new File(pack, "data");
                if (dataDir.isDirectory()) {
                    dataDirs.add(dataDir);
                    scanDataDirectory(dataDir);
                }
            }
        }

        for (AssemblerDefinition definition : definitionCache.registry().values()) {
            for (String roomKey : definition.roomCosts().keySet()) {
                String[] parts = roomKey.split(":", 2);
                if (parts.length != 2) {
                    log.warn("Ignoring invalid room id in definition {}: {}", definition.id(), roomKey);
                    continue;
                }

                File structureFile = findStructureFile(dataDirs, parts[0], parts[1]);
                if (structureFile != null) {
                    parseStructureFile(roomKey, structureFile);
                } else {
                    log.warn("Structure referenced by {} was not found: {}", definition.id(), roomKey);
                }
            }
        }
    }

    /**
     * Scan a data directory for all namespaces.
     */
    private void scanDataDirectory(File dataDir) {
        File[] namespaces = dataDir.listFiles();
        if (namespaces == null) {
            return;
        }

        for (File ns : namespaces) {
            if (!ns.isDirectory()) {
                continue;
            }

            String namespace = ns.getName();

            // Scan for assembler definitions
            File assemblerDir = new File(ns, "quipt_assembler");
            if (assemblerDir.isDirectory()) {
                File[] jsonFiles = assemblerDir.listFiles((dir, name) -> name.endsWith(".json"));
                if (jsonFiles != null) {
                    for (File jsonFile : jsonFiles) {
                        parseDefinitionFile(namespace, jsonFile);
                    }
                }
            }

            scanPoolDirectory(namespace, new File(ns, "worldgen/template_pool"));
        }

    }

    static File findStructureFile(Collection<File> dataDirs, String namespace, String structurePath) {
        for (File dataDir : dataDirs) {
            File structureRoot = new File(dataDir, namespace + "/structure");
            File structureFile = new File(structureRoot, structurePath + ".nbt");
            if (structureFile.isFile()) {
                return structureFile;
            }
        }
        return null;
    }

    private void scanPoolDirectory(String namespace, File poolRoot) {
        if (!poolRoot.isDirectory()) {
            return;
        }

        scanPoolDirectory(namespace, poolRoot, poolRoot);
    }

    private void scanPoolDirectory(String namespace, File poolRoot, File directory) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }

        for (File file : files) {
            if (file.isDirectory()) {
                scanPoolDirectory(namespace, poolRoot, file);
            } else if (file.isFile() && file.getName().endsWith(".json")) {
                parsePoolFile(namespace, poolRoot, file);
            }
        }
    }

    private void parsePoolFile(String namespace, File poolRoot, File file) {
        String pathId = resourceKey(namespace, poolRoot.toPath(), file.toPath(), ".json");
        try {
            JSONObject json = new JSONObject(java.nio.file.Files.readString(file.toPath(), StandardCharsets.UTF_8));
            String poolId = json.optString("name", pathId);
            if (poolId.isBlank()) {
                poolId = pathId;
            }
            String fallback = json.optString("fallback", "minecraft:empty");
            List<Pool.Element> elements = new java.util.ArrayList<>();
            if (json.has("elements")) {
                for (Object value : json.getJSONArray("elements")) {
                    JSONObject entry = (JSONObject) value;
                    JSONObject element = entry.getJSONObject("element");
                    if (!"minecraft:single_pool_element".equals(element.optString("element_type"))) {
                        continue;
                    }
                    String roomKey = element.optString("location", "");
                    int weight = entry.optInt("weight", 1);
                    if (!roomKey.isBlank() && weight > 0) {
                        elements.add(new Pool.Element(roomKey, weight));
                    }
                }
            }
            poolCache.register(poolId, new Pool(poolId, fallback, elements));
        } catch (Exception e) {
            log.error("Failed to parse template pool {}: {}", pathId, e.getMessage());
        }
    }

    static String structureKey(String namespace, java.nio.file.Path structureRoot,
                               java.nio.file.Path structureFile) {
        return resourceKey(namespace, structureRoot, structureFile, ".nbt");
    }

    private static String resourceKey(String namespace, java.nio.file.Path resourceRoot,
                                      java.nio.file.Path resourceFile, String extension) {
        String relativePath = resourceRoot.relativize(resourceFile).toString()
                .replace(File.separatorChar, '/');
        return namespace + ":" + relativePath.substring(0, relativePath.length() - extension.length());
    }

    /**
     * Parse an assembler definition JSON file.
     */
    private void parseDefinitionFile(String namespace, File file) {
        String id = file.getName().replace(".json", "");
        String fullId = namespace + ":" + id;

        try {
            JSONObject json = new JSONObject(java.nio.file.Files.readString(file.toPath(), StandardCharsets.UTF_8));
            String templatePool = json.getString("template_pool");
            String startPiece = json.getString("start_piece");
            JSONObject roomsJson = json.getJSONObject("rooms");
            Map<String, Integer> roomCosts = new HashMap<>();
            for (String key : roomsJson.keySet()) {
                int cost = roomsJson.getInt(key);
                if (cost < 0) {
                    throw new IllegalArgumentException("Room cost cannot be negative: " + key);
                }
                roomCosts.put(key, cost);
            }

            AssemblerDefinition definition = new AssemblerDefinition(fullId, templatePool, startPiece, roomCosts);
            definitionCache.register(fullId, definition);
            log.debug("Loaded assembler definition: {} from {}", fullId, file.getAbsolutePath());

        } catch (Exception e) {
            log.error("Failed to parse assembler definition {}: {}", fullId, e.getMessage());
        }
    }

    /**
     * Parse a structure .nbt file.
     */
    private void parseStructureFile(String structureKey, File file) {
        ParsedRoom room = roomParser.parse(structureKey, file);
        if (room != null) {
            roomCache.register(structureKey, room);
            log.debug("Loaded room: {} from {} ({} connectors)",
                    structureKey, file.getAbsolutePath(), room.connectors().size());
        }
    }

    /**
     * Get a cached room by key.
     */
    public Optional<ParsedRoom> getRoom(String key) {
        return roomCache.get(key);
    }

    /**
     * Get a cached definition by ID.
     */
    public Optional<AssemblerDefinition> getDefinition(String id) {
        return definitionCache.get(id);
    }

    /**
     * Get all cached rooms.
     */
    public Map<String, ParsedRoom> getRooms() {
        return Collections.unmodifiableMap(roomCache.toMap());
    }

    public Optional<Pool> getPool(String id) {
        return poolCache.get(id);
    }

    public Map<String, Pool> getPools() {
        return Collections.unmodifiableMap(poolCache.toMap());
    }

    /**
     * Get all cached definitions.
     */
    public Map<String, AssemblerDefinition> getDefinitions() {
        return Collections.unmodifiableMap(definitionCache.toMap());
    }
}
