package live.qsmc.quipt.paper.assembler.planner;

import live.qsmc.quipt.paper.assembler.definition.AssemblerDefinition;
import live.qsmc.quipt.paper.assembler.definition.Pool;
import live.qsmc.quipt.paper.assembler.model.AssemblyResult;
import live.qsmc.quipt.paper.assembler.model.JigsawConnector;
import live.qsmc.quipt.paper.assembler.model.OpenConnector;
import live.qsmc.quipt.paper.assembler.model.ParsedRoom;
import live.qsmc.quipt.paper.assembler.model.PlacedPiece;
import org.bukkit.block.BlockFace;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * Plans a jigsaw assembly from template-pool JSON and structure connector metadata.
 */
public class AssemblerPlanner {

    private static final Logger log = LoggerFactory.getLogger(AssemblerPlanner.class);
    private static final int MAX_PIECES = 1000;

    private final Map<String, ParsedRoom> rooms;
    private final Map<String, Pool> pools;
    private final Random random;
    private final long seed;

    public AssemblerPlanner(Map<String, ParsedRoom> rooms, Map<String, Pool> pools, long seed) {
        this.rooms = rooms;
        this.pools = pools;
        this.seed = seed;
        this.random = new Random(seed);
    }

    public AssemblyResult plan(AssemblerDefinition definition, int budget) {
        if (budget < 0) {
            throw new IllegalArgumentException("Budget cannot be negative");
        }

        List<Candidate> starts = getCandidates(definition, definition.templatePool(), definition.startPiece(), budget,
                new HashSet<>());
        shuffleByWeight(starts);

        for (Candidate start : starts) {
            JigsawConnector startConnector = findConnector(start.room(), definition.startPiece());
            if (startConnector == null) {
                continue;
            }

            int spent = start.cost();
            List<PlacedPiece> pieces = new ArrayList<>();
            PlacedPiece startPiece = new PlacedPiece(
                    start.room().structureKey(), -startConnector.x(), -startConnector.y(), -startConnector.z(),
                    StructureRotation.NONE, Mirror.NONE, start.cost(),
                    start.room().width(), start.room().height(), start.room().length()
            );
            pieces.add(startPiece);

            Queue<OpenConnector> openConnectors = new LinkedList<>();
            addOpenConnectors(openConnectors, start.room(), startPiece, startConnector, 1);

            while (!openConnectors.isEmpty() && pieces.size() < MAX_PIECES) {
                OpenConnector connector = openConnectors.poll();
                ArrayList<Candidate> candidates = getCandidates(
                        definition, connector.pool(), connector.targetName(), budget - spent, new HashSet<>());
                shuffleByWeight(candidates);

                for (Candidate candidate : candidates) {
                    Placement placement = findPlacement(connector, candidate.room(), pieces);
                    if (placement == null) {
                        continue;
                    }

                    PlacedPiece piece = new PlacedPiece(
                            candidate.room().structureKey(), placement.x(), placement.y(), placement.z(),
                            placement.rotation(), placement.mirror(), candidate.cost(),
                            candidate.room().width(), candidate.room().height(), candidate.room().length()
                    );
                    pieces.add(piece);
                    spent += candidate.cost();
                    addOpenConnectors(openConnectors, candidate.room(), piece, placement.connector(), connector.depth() + 1);
                    break;
                }
            }

            if (spent <= budget) {
                log.info("Planned assembly: {} pieces, cost {}/{}", pieces.size(), spent, budget);
                return new AssemblyResult(pieces, spent, seed);
            }
        }

        log.warn("No start piece from pool {} matched {} within budget {}",
                definition.templatePool(), definition.startPiece(), budget);
        return null;
    }

    private ArrayList<Candidate> getCandidates(AssemblerDefinition definition, String poolId, String targetName,
                                          int remainingBudget, Set<String> visitedPools) {
        if (remainingBudget < 0 || !visitedPools.add(poolId)) {
            return new ArrayList<>();
        }

        Pool pool = pools.get(poolId);
        if (pool == null) {
            log.warn("Template pool not found: {}", poolId);
            return new ArrayList<>();
        }

        ArrayList<Candidate> candidates = new ArrayList<>();
        for (Pool.Element element : pool.elements()) {
            Integer cost = definition.getRoomCost(element.roomKey());
            ParsedRoom room = rooms.get(element.roomKey());
            if (cost == null || room == null || cost > remainingBudget) {
                continue;
            }
            if (findConnector(room, targetName) != null) {
                candidates.add(new Candidate(room, cost, element.weight()));
            }
        }

        if (!candidates.isEmpty() || pool.fallback() == null || pool.fallback().equals("minecraft:empty")) {
            return candidates;
        }
        return getCandidates(definition, pool.fallback(), targetName, remainingBudget, visitedPools);
    }

    private void shuffleByWeight(List<Candidate> candidates) {
        List<Candidate> weightedOrder = new ArrayList<>(candidates.size());
        while (!candidates.isEmpty()) {
            long totalWeight = candidates.stream().mapToLong(Candidate::weight).sum();
            long selectedWeight = random.nextLong(totalWeight);
            int selectedIndex = 0;
            for (; selectedIndex < candidates.size(); selectedIndex++) {
                selectedWeight -= candidates.get(selectedIndex).weight();
                if (selectedWeight < 0) {
                    break;
                }
            }
            weightedOrder.add(candidates.remove(selectedIndex));
        }
        candidates.addAll(weightedOrder);
    }

    private JigsawConnector findConnector(ParsedRoom room, String name) {
        return room.connectors().stream()
                .filter(connector -> connector.name().equals(name))
                .findFirst()
                .orElse(null);
    }

    private void addOpenConnectors(Queue<OpenConnector> openConnectors, ParsedRoom room, PlacedPiece piece,
                                  JigsawConnector usedConnector, int depth) {
        for (JigsawConnector connector : room.connectors()) {
            if (connector == usedConnector || connector.finalState()) {
                continue;
            }
            int[] position = transformPosition(connector.x(), connector.y(), connector.z(), room,
                    piece.rotation(), piece.mirror());
            BlockFace facing = transformFace(connector.facing(), piece.rotation(), piece.mirror());
            BlockFace top = transformFace(connector.top(), piece.rotation(), piece.mirror());
            openConnectors.add(new OpenConnector(
                    piece.worldX() + position[0], piece.worldY() + position[1],
                    piece.worldZ() + position[2], facing, top, connector.target(), depth, connector.pool(),
                    connector.joint()
            ));
        }
    }

    private Placement findPlacement(OpenConnector open, ParsedRoom room, List<PlacedPiece> pieces) {
        for (JigsawConnector connector : room.connectors()) {
            if (!connector.name().equals(open.targetName())) {
                continue;
            }

            for (StructureRotation rotation : StructureRotation.values()) {
                Mirror mirror = Mirror.NONE;
                BlockFace facing = transformFace(connector.facing(), rotation, mirror);
                if (facing != open.facing().getOppositeFace()) {
                    continue;
                }
                if ("aligned".equals(open.joint()) && Math.abs(open.facing().getModY()) == 1
                        && transformFace(connector.top(), rotation, mirror) != open.top()) {
                    continue;
                }

                int[] relative = transformPosition(connector.x(), connector.y(), connector.z(), room,
                        rotation, mirror);
                int[] direction = faceOffset(open.facing());
                int x = open.worldX() + direction[0] - relative[0];
                int y = open.worldY() + direction[1] - relative[1];
                int z = open.worldZ() + direction[2] - relative[2];
                int width = rotatedWidth(room, rotation);
                int length = rotatedLength(room, rotation);
                if (!hasCollision(x, y, z, width, room.height(), length, pieces)) {
                    return new Placement(x, y, z, rotation, mirror, connector);
                }
            }
        }
        return null;
    }

    private boolean hasCollision(int x, int y, int z, int width, int height, int length,
                                 List<PlacedPiece> pieces) {
        for (PlacedPiece piece : pieces) {
            int pieceWidth = piece.rotatedWidth();
            int pieceLength = piece.rotatedLength();
            if (x < piece.worldX() + pieceWidth && x + width > piece.worldX()
                    && y < piece.worldY() + piece.height() && y + height > piece.worldY()
                    && z < piece.worldZ() + pieceLength && z + length > piece.worldZ()) {
                return true;
            }
        }
        return false;
    }

    private int[] transformPosition(int x, int y, int z, ParsedRoom room,
                                    StructureRotation rotation, Mirror mirror) {
        if (mirror == Mirror.LEFT_RIGHT) {
            x = room.width() - 1 - x;
        } else if (mirror == Mirror.FRONT_BACK) {
            z = room.length() - 1 - z;
        }

        return switch (rotation) {
            case NONE -> new int[]{x, y, z};
            case CLOCKWISE_90 -> new int[]{room.length() - 1 - z, y, x};
            case CLOCKWISE_180 -> new int[]{room.width() - 1 - x, y, room.length() - 1 - z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, y, room.width() - 1 - x};
        };
    }

    private BlockFace transformFace(BlockFace face, StructureRotation rotation, Mirror mirror) {
        if (mirror == Mirror.LEFT_RIGHT) {
            if (face == BlockFace.EAST) face = BlockFace.WEST;
            else if (face == BlockFace.WEST) face = BlockFace.EAST;
        } else if (mirror == Mirror.FRONT_BACK) {
            if (face == BlockFace.NORTH) face = BlockFace.SOUTH;
            else if (face == BlockFace.SOUTH) face = BlockFace.NORTH;
        }

        return switch (rotation) {
            case NONE -> face;
            case CLOCKWISE_90 -> rotateClockwise(face);
            case CLOCKWISE_180 -> rotateClockwise(rotateClockwise(face));
            case COUNTERCLOCKWISE_90 -> rotateClockwise(rotateClockwise(rotateClockwise(face)));
        };
    }

    private BlockFace rotateClockwise(BlockFace face) {
        return switch (face) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            case WEST -> BlockFace.NORTH;
            default -> face;
        };
    }

    private int[] faceOffset(BlockFace face) {
        return switch (face) {
            case EAST -> new int[]{1, 0, 0};
            case WEST -> new int[]{-1, 0, 0};
            case UP -> new int[]{0, 1, 0};
            case DOWN -> new int[]{0, -1, 0};
            case SOUTH -> new int[]{0, 0, 1};
            case NORTH -> new int[]{0, 0, -1};
            default -> new int[]{0, 0, 0};
        };
    }

    private int rotatedWidth(ParsedRoom room, StructureRotation rotation) {
        return rotatedWidth(room.width(), room.length(), rotation);
    }

    private int rotatedLength(ParsedRoom room, StructureRotation rotation) {
        return rotatedLength(room.width(), room.length(), rotation);
    }

    private int rotatedWidth(int width, int length, StructureRotation rotation) {
        return rotation == StructureRotation.CLOCKWISE_90 || rotation == StructureRotation.COUNTERCLOCKWISE_90
                ? length : width;
    }

    private int rotatedLength(int width, int length, StructureRotation rotation) {
        return rotation == StructureRotation.CLOCKWISE_90 || rotation == StructureRotation.COUNTERCLOCKWISE_90
                ? width : length;
    }

    private record Candidate(ParsedRoom room, int cost, int weight) {
    }

    private record Placement(int x, int y, int z, StructureRotation rotation, Mirror mirror,
                             JigsawConnector connector) {
    }
}