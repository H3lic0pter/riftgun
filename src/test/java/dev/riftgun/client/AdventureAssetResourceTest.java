package dev.riftgun.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

final class AdventureAssetResourceTest {
    private static final String NODE = System.getProperty("riftgun.node");
    private static final Path ASSETS = Path.of(System.getProperty("riftgun.processedAssets"));

    @Test
    void assembledAssetsMatchEnabledGroupsAndVersionOverrides() throws IOException {
        Path version = Path.of("versions", NODE);
        Properties config = new Properties();
        try (var input = Files.newInputStream(version.resolve("gradle.properties"))) {
            config.load(input);
        }

        Map<Path, Path> expected = new HashMap<>();
        collect(expected, Path.of("src/main/resources/assets"), false);
        for (String group : config.getProperty("adventure_assets", "").split(",")) {
            if (!group.isBlank()) {
                collect(expected, Path.of("src/adventure", group.trim(), "assets"), false);
            }
        }
        collect(expected, version.resolve("src/main/resources/assets"), true);
        for (var entry : expected.entrySet()) {
            assertEquals(-1L, Files.mismatch(entry.getValue(), ASSETS.resolve(entry.getKey())),
                entry.getKey().toString());
        }
        try (var paths = Files.walk(ASSETS)) {
            assertEquals(expected.size(), paths.filter(Files::isRegularFile).count());
        }
    }

    private static void collect(Map<Path, Path> expected, Path root, boolean version) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                Path previous = expected.put(root.relativize(file), file);
                if (!version) {
                    assertNull(previous, () -> "Duplicate shared asset: " + file + " and " + previous);
                }
            }
        }
    }

    @Test
    void assembledModelAndParticleReferencesResolve() throws IOException {
        Path root = ASSETS.resolve("riftgun");
        try (var paths = Files.walk(root)) {
            for (Path file : paths.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                if (name.endsWith(".png.mcmeta")) {
                    assertTrue(Files.isRegularFile(file.resolveSibling(name.replace(".mcmeta", ""))),
                        () -> "Orphan metadata: " + file);
                }
                if (!name.endsWith(".json")) continue;
                switch (root.relativize(file).getName(0).toString()) {
                    case "blockstates", "models", "items", "particles" ->
                        checkReferences(file, JsonParser.parseString(Files.readString(file)), "");
                    default -> { }
                }
            }
        }
    }

    private static void checkReferences(Path source, JsonElement element, String key) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> checkReferences(source, child, key));
        } else if (element.isJsonObject()) {
            element.getAsJsonObject().entrySet().forEach(entry ->
                checkReferences(source, entry.getValue(), key.equals("textures") ? key : entry.getKey()));
        } else if (element.isJsonPrimitive() && element.getAsString().startsWith("riftgun:")) {
            String id = element.getAsString().substring("riftgun:".length());
            String target = switch (key) {
                case "model", "parent" -> "models/" + id + ".json";
                case "textures", "texture" -> source.startsWith(ASSETS.resolve("riftgun/particles"))
                    ? "textures/particle/" + id + ".png" : "textures/" + id + ".png";
                default -> null;
            };
            if (target != null) {
                assertTrue(Files.isRegularFile(ASSETS.resolve("riftgun").resolve(target)),
                    () -> source + " references missing " + target);
            }
        }
    }
}
