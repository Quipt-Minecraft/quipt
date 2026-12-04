package live.qsmc.quipt.paper.assembler.definition;

import java.util.List;

/**
 * A template pool and the single-template elements it contains.
 */
public record Pool(String id, String fallback, List<Element> elements) {
    public Pool {
        elements = elements == null ? List.of() : List.copyOf(elements);
    }

    public record Element(String roomKey, int weight) {
    }
}
