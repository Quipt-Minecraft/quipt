package live.qsmc.quipt.paper.assembler.model;

import net.minecraft.world.phys.Vec3;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a placed piece in the assembly plan.
 * Contains room key, world position, rotation, mirror, and cost.
 */
public record PlacedPiece(String roomKey, int worldX, int worldY, int worldZ, StructureRotation rotation, Mirror mirror,
                          int cost, int width, int height, int length) {

    /**
     * Get the world location for placing this piece.
     */
    public Location getLocation(Location origin) {
        int[] placementOffset = placementOffset();
        return new Location(
                origin.getWorld(),
                origin.getX() + worldX + placementOffset[0],
                origin.getY() + worldY,
                origin.getZ() + worldZ + placementOffset[1]
        );
    }

    public List<Vector> getOccupiedPositions() {
        List<Vector> positions = new ArrayList<>();
        for(int x = 0; x < width; x++) {
            for(int y = 0; y < height; y++) {
                for(int z = 0; z < length; z++) {
                    positions.add(new Vector(x,y,z));
                }
            }
        }
        return positions;
    }

    private int[] placementOffset() {
        int x = 0;
        int z = 0;
        if (mirror == Mirror.LEFT_RIGHT) {
            z = length - 1;
        } else if (mirror == Mirror.FRONT_BACK) {
            x = width - 1;
        }

        return switch (rotation) {
            case NONE -> new int[]{x, z};
            case CLOCKWISE_90 -> new int[]{length - 1 - z, x};
            case CLOCKWISE_180 -> new int[]{width - 1 - x, length - 1 - z};
            case COUNTERCLOCKWISE_90 -> new int[]{z, width - 1 - x};
        };
    }

    public int rotatedWidth() {
        return rotation == StructureRotation.CLOCKWISE_90 || rotation == StructureRotation.COUNTERCLOCKWISE_90
                ? length : width;
    }

    public int rotatedLength() {
        return rotation == StructureRotation.CLOCKWISE_90 || rotation == StructureRotation.COUNTERCLOCKWISE_90
                ? width : length;
    }

    /**
     * Check if this piece's AABB overlaps with another piece.
     */
    public boolean overlaps(PlacedPiece other) {
        return worldX < other.worldX + other.rotatedWidth() && worldX + rotatedWidth() > other.worldX
                && worldY < other.worldY + other.height && worldY + height > other.worldY
                && worldZ < other.worldZ + other.rotatedLength() && worldZ + rotatedLength() > other.worldZ;
    }
}
