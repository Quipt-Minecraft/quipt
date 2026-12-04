package live.qsmc.quipt.paper.assembler.definition;

import java.util.Map;
import java.util.Objects;

/**
 * Pool-based jigsaw configuration and the costs of its eligible structure templates.
 */
public record AssemblerDefinition(String id, String templatePool, String startPiece, Map<String, Integer> roomCosts) {

    public AssemblerDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(templatePool, "templatePool");
        Objects.requireNonNull(startPiece, "startPiece");
        roomCosts = roomCosts == null ? Map.of() : Map.copyOf(roomCosts);
    }

    public Integer getRoomCost(String roomKey) {
        return roomCosts.get(roomKey);
    }
}
