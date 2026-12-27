package dev.riftgun.client.render;

import dev.riftgun.acid.CorrosiveSea;
import java.util.Properties;

/** Applies only when Iris reads a shader pack's dimension.properties. */
public final class IrisSeaLighting {
    private IrisSeaLighting() {}

    public static Properties withNetherLighting(Properties source) {
        String nether = null;
        for (String key : source.stringPropertyNames()) {
            if (!key.startsWith("dimension.")) continue;
            for (String id : source.getProperty(key).split("\\s+")) {
                if (CorrosiveSea.ID.equals(id)) return source;
                if ("minecraft:the_nether".equals(id) || "minecraft:nether".equals(id)) nether = key;
            }
        }
        if (nether == null) return source;

        // Preserve pack-owned properties and all existing mappings, including the wildcard.
        Properties copy = (Properties) source.clone();
        copy.setProperty(nether, source.getProperty(nether) + " " + CorrosiveSea.ID);
        return copy;
    }
}
