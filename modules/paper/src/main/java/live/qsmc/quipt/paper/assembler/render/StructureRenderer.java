package live.qsmc.quipt.paper.assembler.render;

import live.qsmc.quipt.paper.assembler.model.AssemblyResult;
import live.qsmc.quipt.paper.assembler.model.PlacedPiece;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Merges all pieces of an assembly into a single structure template.
 */
public class StructureRenderer {

    private static final Logger log = LoggerFactory.getLogger(StructureRenderer.class);

    /**
     * Applies a mirror and rotation to a palette entry ({@code Name} + {@code Properties}).
     */
    public interface StateTransformer {
        Map<String, Object> transform(Map<String, Object> state, Mirror mirror, StructureRotation rotation);
    }

    private final Function<String, Map<String, Object>> templates;
    private final StateTransformer transformer;

    /**
     * @param templates   resolves a room key to its structure NBT, or null if it is unavailable
     * @param transformer mirrors and rotates block states
     */
    public StructureRenderer(Function<String, Map<String, Object>> templates, StateTransformer transformer) {
        this.templates = templates;
        this.transformer = transformer;
    }

    /**
     * Build the NBT of one structure containing every piece of the assembly.
     * Later pieces overwrite earlier ones where they share a block position.
     */
    public Map<String, Object> render(AssemblyResult assembly) {
        Map<String, Map<String, Object>> templateCache = new HashMap<>();
        Map<String, Integer> paletteIndex = new HashMap<>();
        List<Object> palette = new ArrayList<>();
        Map<List<Integer>, Map<String, Object>> blocks = new LinkedHashMap<>();
        List<Object> entities = new ArrayList<>();
        Object dataVersion = null;

        for (PlacedPiece piece : assembly.getPieces()) {
            Map<String, Object> template = templateCache.computeIfAbsent(piece.roomKey(), templates);
            if (template == null) {
                log.warn("Failed to load structure: {}", piece.roomKey());
                continue;
            }
            if (dataVersion == null) {
                dataVersion = template.get("DataVersion");
            }

            Mirror mirror = piece.mirror();
            StructureRotation rotation = piece.rotation();
            Location placement = piece.getLocation(null, new Location(null, 0, 0, 0));
            int originX = placement.getBlockX() - assembly.getMinX();
            int originY = placement.getBlockY() - assembly.getMinY();
            int originZ = placement.getBlockZ() - assembly.getMinZ();

            List<?> piecePalette = palette(template);
            int[] remap = new int[piecePalette.size()];
            java.util.Arrays.fill(remap, -1);

            for (Object value : list(template.get("blocks"))) {
                Map<String, Object> block = compound(value);
                int[] pos = ints(block.get("pos"));
                if (pos == null || pos.length < 3 || !(block.get("state") instanceof Integer state)
                        || state < 0 || state >= remap.length) {
                    continue;
                }
                if (remap[state] < 0) {
                    Map<String, Object> transformed = transformer.transform(compound(piecePalette.get(state)), mirror, rotation);
                    remap[state] = paletteIndex.computeIfAbsent(stateKey(transformed), key -> {
                        palette.add(transformed);
                        return palette.size() - 1;
                    });
                }

                int[] local = transform(pos[0], pos[1], pos[2], mirror, rotation);
                List<Integer> position = List.of(local[0] + originX, local[1] + originY, local[2] + originZ);
                Map<String, Object> merged = new LinkedHashMap<>();
                merged.put("pos", position);
                merged.put("state", remap[state]);
                if (block.containsKey("nbt")) {
                    merged.put("nbt", block.get("nbt"));
                }
                blocks.put(position, merged);
            }

            for (Object value : list(template.get("entities"))) {
                Map<String, Object> entity = compound(value);
                List<?> pos = list(entity.get("pos"));
                int[] blockPos = ints(entity.get("blockPos"));
                if (pos.size() < 3 || blockPos == null || blockPos.length < 3) {
                    continue;
                }
                double[] local = transform(number(pos.get(0)), number(pos.get(1)), number(pos.get(2)), mirror, rotation);
                int[] localBlock = transform(blockPos[0], blockPos[1], blockPos[2], mirror, rotation);
                Map<String, Object> merged = new LinkedHashMap<>();
                merged.put("pos", List.of(local[0] + originX, local[1] + originY, local[2] + originZ));
                merged.put("blockPos", List.of(localBlock[0] + originX, localBlock[1] + originY, localBlock[2] + originZ));
                if (entity.get("nbt") instanceof Map) {
                    merged.put("nbt", rotateEntity(compound(entity.get("nbt")), mirror, rotation));
                }
                entities.add(merged);
            }
        }

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("size", List.of(
                assembly.getMaxX() - assembly.getMinX(),
                assembly.getMaxY() - assembly.getMinY(),
                assembly.getMaxZ() - assembly.getMinZ()));
        root.put("entities", entities);
        root.put("blocks", new ArrayList<Object>(blocks.values()));
        root.put("palette", palette);
        if (dataVersion != null) {
            root.put("DataVersion", dataVersion);
        }
        return root;
    }

    /**
     * Transform a block position the same way the vanilla structure template does (pivot at the origin).
     */
    static int[] transform(int x, int y, int z, Mirror mirror, StructureRotation rotation) {
        if (mirror == Mirror.LEFT_RIGHT) {
            z = -z;
        } else if (mirror == Mirror.FRONT_BACK) {
            x = -x;
        }
        return switch (rotation) {
            case NONE -> new int[]{x, y, z};
            case CLOCKWISE_90 -> new int[]{-z, y, x};
            case CLOCKWISE_180 -> new int[]{-x, y, -z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, y, -x};
        };
    }

    /**
     * Transform an entity position the same way the vanilla structure template does (pivot at the origin).
     */
    static double[] transform(double x, double y, double z, Mirror mirror, StructureRotation rotation) {
        if (mirror == Mirror.LEFT_RIGHT) {
            z = 1.0 - z;
        } else if (mirror == Mirror.FRONT_BACK) {
            x = 1.0 - x;
        }
        return switch (rotation) {
            case NONE -> new double[]{x, y, z};
            case CLOCKWISE_90 -> new double[]{1.0 - z, y, x};
            case CLOCKWISE_180 -> new double[]{1.0 - x, y, 1.0 - z};
            case COUNTERCLOCKWISE_90 -> new double[]{z, y, 1.0 - x};
        };
    }

    private static Map<String, Object> rotateEntity(Map<String, Object> nbt, Mirror mirror, StructureRotation rotation) {
        List<?> entityRotation = list(nbt.get("Rotation"));
        if ((mirror == Mirror.NONE && rotation == StructureRotation.NONE)
                || entityRotation.size() < 2 || !(entityRotation.get(0) instanceof Float yaw)) {
            return nbt;
        }
        float rotated = switch (rotation) {
            case NONE -> yaw;
            case CLOCKWISE_90 -> yaw + 90.0f;
            case CLOCKWISE_180 -> yaw + 180.0f;
            case COUNTERCLOCKWISE_90 -> yaw + 270.0f;
        };
        float mirrored = switch (mirror) {
            case NONE -> yaw;
            case LEFT_RIGHT -> -yaw;
            case FRONT_BACK -> 180.0f - yaw;
        };
        Map<String, Object> copy = new LinkedHashMap<>(nbt);
        copy.put("Rotation", List.of(rotated + mirrored - yaw, entityRotation.get(1)));
        return copy;
    }

    /**
     * State transformer backed by the server's block data implementation.
     */
    public static Map<String, Object> bukkitTransform(Map<String, Object> state, Mirror mirror, StructureRotation rotation) {
        Map<String, Object> properties = stateProperties(state);
        if ((mirror == Mirror.NONE && rotation == StructureRotation.NONE) || properties.isEmpty()) {
            return state;
        }
        try {
            StringBuilder builder = new StringBuilder(stateName(state)).append('[');
            boolean first = true;
            for (Map.Entry<String, Object> property : properties.entrySet()) {
                if (!first) {
                    builder.append(',');
                }
                builder.append(property.getKey()).append('=').append(property.getValue());
                first = false;
            }
            BlockData data = Bukkit.createBlockData(builder.append(']').toString());
            data.mirror(mirror);
            data.rotate(rotation);
            return parseState(data.getAsString(), usesModernStateKeys(state));
        } catch (Exception e) {
            log.warn("Failed to transform block state {}: {}", stateName(state), e.getMessage());
            return state;
        }
    }

    /**
     * Parse a block state string such as {@code minecraft:oak_stairs[facing=east,half=bottom]}.
     */
    static Map<String, Object> parseState(String blockData) {
        return parseState(blockData, false);
    }

    static Map<String, Object> parseState(String blockData, boolean modern) {
        Map<String, Object> state = new LinkedHashMap<>();
        String nameKey = modern ? "id" : "Name";
        String propertiesKey = modern ? "properties" : "Properties";
        int bracket = blockData.indexOf('[');
        if (bracket < 0) {
            state.put(nameKey, blockData);
            return state;
        }
        state.put(nameKey, blockData.substring(0, bracket));
        Map<String, Object> properties = new LinkedHashMap<>();
        for (String property : blockData.substring(bracket + 1, blockData.lastIndexOf(']')).split(",")) {
            int equals = property.indexOf('=');
            if (equals > 0) {
                properties.put(property.substring(0, equals), property.substring(equals + 1));
            }
        }
        if (!properties.isEmpty()) {
            state.put(propertiesKey, properties);
        }
        return state;
    }

    private static String stateKey(Map<String, Object> state) {
        return stateName(state) + new TreeMap<>(stateProperties(state)).toString();
    }

    private static String stateName(Map<String, Object> state) {
        Object name = state.containsKey("Name") ? state.get("Name") : state.get("id");
        return String.valueOf(name);
    }

    private static Map<String, Object> stateProperties(Map<String, Object> state) {
        Object properties = state.containsKey("Properties") ? state.get("Properties") : state.get("properties");
        return compound(properties);
    }

    private static boolean usesModernStateKeys(Map<String, Object> state) {
        return state.containsKey("id") || state.containsKey("properties");
    }

    private static List<?> palette(Map<String, Object> template) {
        List<?> palette = list(template.get("palette"));
        if (palette.isEmpty()) {
            List<?> palettes = list(template.get("palettes"));
            if (!palettes.isEmpty()) {
                return list(palettes.get(0));
            }
        }
        return palette;
    }

    private static List<?> list(Object value) {
        return value instanceof List<?> list ? list : List.of();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> compound(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private static double number(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }

    private static int[] ints(Object value) {
        if (value instanceof int[] array) {
            return array;
        }
        if (value instanceof List<?> list) {
            int[] array = new int[list.size()];
            for (int i = 0; i < array.length; i++) {
                if (!(list.get(i) instanceof Number number)) {
                    return null;
                }
                array[i] = number.intValue();
            }
            return array;
        }
        return null;
    }
}
