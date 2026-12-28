package dev.riftgun.scorched.worldgen.settlement;

import java.util.List;
import net.minecraft.core.BlockPos;

/** Saved piece IDs are independent of enum order, template dimensions and structure JSON kind. */
public enum DigKind {
    RESERVOIR(0, "sealed_reservoir", 21, 38, 11),
    CAMP(1, "survey_camp", 6, 6, 0),
    REFUGE(2, "refuge", 10, 6, 0),
    UNFINISHED(3, "unfinished", 23, 12, 0),
    CRYPT(4, "crypt", 13, 8, 0),
    PASSAGE(5, "stone_passage"),
    WORN_PASSAGE(6, null),
    DAMAGED_PASSAGE(7, null),
    BLOCKED_PASSAGE(8, null),
    MINE(9, "settlement_mine"),
    MINE_BRANCH(10, null),
    MINE_STAIRS(11, null);

    final int savedId, radius, height, anchorY;
    final String template;

    DigKind(int savedId, String template, int radius, int height, int anchorY) {
        this.savedId = savedId;
        this.template = template;
        this.radius = radius;
        this.height = height;
        this.anchorY = anchorY;
    }

    DigKind(int savedId, String template) {
        this(savedId, template, 0, 9, 2);
    }

    private static final List<DigKind> ALL = List.of(values());
    static final List<String> TEMPLATES = ALL.stream().map(k -> k.template)
        .filter(java.util.Objects::nonNull).toList();

    static DigKind saved(int id) {
        for (var k : ALL) if (k.savedId == id) return k;
        throw new IllegalArgumentException("Unknown excavation piece " + id);
    }

    static DigKind named(String name) {
        for (var k : ALL) if (name.equals(k.template)) return k;
        return null;
    }

    static DigKind route(int condition) {
        return switch (condition) {
            case 0 -> PASSAGE;
            case 1 -> WORN_PASSAGE;
            case 2 -> DAMAGED_PASSAGE;
            case 3 -> BLOCKED_PASSAGE;
            case 4 -> MINE;
            case 5 -> MINE_BRANCH;
            case 6 -> MINE_STAIRS;
            default -> throw new IllegalArgumentException("Unknown route condition " + condition);
        };
    }

    boolean passage() {
        return this == PASSAGE || this == WORN_PASSAGE || this == DAMAGED_PASSAGE || this == BLOCKED_PASSAGE;
    }

    boolean tunnel() {
        return passage() || this == MINE || this == MINE_BRANCH || this == MINE_STAIRS;
    }

    BlockPos size() {
        if (tunnel()) return new BlockPos(33, height, 7);
        int width = radius * 2 + 1;
        return new BlockPos(width, height, width);
    }
}
