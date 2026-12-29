package dev.riftgun.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;

final class ReleaseCandidateIdentitySourceTest {
    private static final String RELEASE_VERSION = "0.3.0-rc.1";

    @Test
    void bothNodesPackageTheReleaseCandidateVersion() throws IOException {
        for (String file : List.of("gradle.properties", "versions/1.21.1/gradle.properties",
                "versions/26.1.2/gradle.properties")) {
            Properties properties = new Properties();
            try (var reader = Files.newBufferedReader(Path.of(file))) {
                properties.load(reader);
            }
            assertEquals(RELEASE_VERSION, properties.getProperty("mod_version"), file);
        }
        assertContains("build.gradle.kts", "inputs.properties(metadata)");
        try (var stream = getClass().getResourceAsStream("/META-INF/neoforge.mods.toml")) {
            if (stream == null) throw new IllegalStateException("Missing NeoForge metadata");
            String metadata = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(metadata.lines().anyMatch(("version = \"" + RELEASE_VERSION + "\"")::equals), metadata);
        }
    }

    @Test
    void bothNodesRegisterTheSameNetworkProtocol() throws IOException {
        assertContains("src/main/java/dev/riftgun/core/network/RiftNetwork.java", "PROTOCOL = \"4\"");
        for (String version : List.of("1.21.1", "26.1.2")) {
            String root = "versions/" + version + "/src/main/java/dev/riftgun/";
            for (String path : List.of("network/NeoForgeNetworkAdapter.java", "scorched/relic/NightSky.java")) {
                assertContains(root + path, "event.registrar(RiftNetwork.PROTOCOL)");
            }
        }
        assertContains("README.md", "`" + RELEASE_VERSION + "` uses network protocol `4`");
    }

    @Test
    void publishedReleaseNotesKeepTheirOriginalProtocol() throws IOException {
        assertContains("docs/release-notes/1.21.1-v0.2.1-r1.md", "Network protocol: `2`");
        assertContains("docs/release-notes/26.1.2-v0.2.1-r1.md", "Network protocol: `2`");
    }

    @Test
    void releaseNotesAndModernJeiFloorMatchTheRelease() throws IOException {
        assertTrue(Files.isRegularFile(Path.of(
            "docs/release-notes/1.21.1-v0.2.1-r1.md")));
        assertTrue(Files.isRegularFile(Path.of(
            "docs/release-notes/26.1.2-v0.2.1-r1.md")));
        assertFalse(Files.exists(Path.of(
            "docs/release-notes/1.21.1-v0.2.0-r1.md")));
        assertFalse(Files.exists(Path.of(
            "docs/release-notes/26.1.2-v0.2.0-r1.md")));
        for (String version : List.of("1.21.1", "26.1.2")) {
            String notes = "docs/release-notes/" + version + "-v0.2.2-r2.md";
            assertContains(notes, "riftgun-" + version + "-v0.2.2-r2.jar");
            assertContains(notes, "Network protocol: `3`");
            assertContains(notes, "Public Addon API: `1.2.0`");
        }
        assertContains("versions/26.1.2/src/main/resources/META-INF/neoforge.mods.toml",
            "versionRange = \"[29.29.0.76,)\"");
    }

    @Test
    void optionalClientRuntimeDependenciesCannotEnterServerRuns() throws IOException {
        String build = Files.readString(Path.of("build.gradle.kts"));
        assertFalse(build.contains(
            "configurations.runtimeOnly.get().extendsFrom(optionalClientRuntimeOnly)"));
        assertTrue(build.contains(
            "additionalRuntimeClasspathConfiguration.extendsFrom(optionalClientRuntimeOnly)"));
    }

    private static void assertContains(String path, String expected) throws IOException {
        assertTrue(Files.readString(Path.of(path)).contains(expected), path);
    }
}
