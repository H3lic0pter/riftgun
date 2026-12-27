package dev.riftgun.client;

import dev.riftgun.core.nbt.Nbt;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.nbt.CompoundTag;

/** Client cache of server-resolved, addon-owned Dimension display names. */
public final class DimensionLabelState {
    private static volatile Map<String, String> labels = Map.of();
    private static volatile Map<String, String> catalogLabels = Map.of();
    private static volatile List<DimensionInfo> dimensions = List.of();

    private static volatile CompoundTag analysis = new CompoundTag();

    public static void disconnect() {
        analysis = new CompoundTag();
        adventures = new CompoundTag();
        dimensions = List.of();
        catalogLabels = labels = Map.of();
    }

    public static void setAnalysis(CompoundTag envelope) {
        analysis = Nbt.getCompound(envelope, "Recipes");
    }

    public static boolean validAnalysis(String recipe) {
        return analysis.contains(recipe);
    }

    private static volatile CompoundTag adventures = new CompoundTag();

    public static java.util.Set<String> adventureIds() {
//? if <1.21.11 {
        return adventures.getAllKeys();
//?} else {
        /*return adventures.keySet();
*///?}
    }

    public static CompoundTag adventure(String id) {
        return Nbt.getCompound(adventures, id);
    }

    public static synchronized void replace(CompoundTag envelope) {
        if (envelope.contains("Adventure")) adventures = Nbt.getCompound(envelope, "Adventure");
        Map<String, String> decoded = decode(envelope);
        // Full mutation snapshots intentionally omit the traversal catalog. Keep the
        // catalog obtained while opening the GUI until a later catalog replaces it.
        if (envelope.contains("Dimensions")) {
            dimensions = decodeDimensions(envelope);
            catalogLabels = decoded;
        }
        LinkedHashMap<String, String> merged = new LinkedHashMap<>(catalogLabels);
        merged.putAll(decoded);
        labels = Map.copyOf(merged);
    }

    public static synchronized void merge(CompoundTag envelope) {
        LinkedHashMap<String, String> merged = new LinkedHashMap<>(labels);
        merged.putAll(decode(envelope));
        labels = Map.copyOf(merged);
    }

    public static Optional<String> label(String dimensionId) {
        String label = labels.get(dimensionId);
        if (label == null && dev.riftgun.acid.CorrosiveSea.ID.equals(dimensionId)) {
            label = net.minecraft.network.chat.Component.translatable("dimension.riftgun.corrosive_sea").getString();
        }
        return Optional.ofNullable(label);
    }

    public static List<DimensionInfo> dimensions() {
        return dimensions;
    }

    private static Map<String, String> decode(CompoundTag envelope) {
        LinkedHashMap<String, String> decoded = new LinkedHashMap<>();
        for (var raw : Nbt.getList(envelope, "DimensionLabels")) {
            CompoundTag entry = (CompoundTag) raw;
            String id = Nbt.getString(entry, "Id");
            String label = Nbt.getString(entry, "Label");
            if (!id.isBlank() && !label.isBlank()) decoded.put(id, label);
        }
        return Map.copyOf(decoded);
    }

    private static List<DimensionInfo> decodeDimensions(CompoundTag envelope) {
        ArrayList<DimensionInfo> decoded = new ArrayList<>();
        for (var raw : Nbt.getList(envelope, "Dimensions")) {
            CompoundTag entry = (CompoundTag) raw;
            String id = Nbt.getString(entry, "Id");
            if (!id.isBlank()) decoded.add(new DimensionInfo(id, Nbt.getDouble(entry, "Scale"), Nbt.getBoolean(entry, "Locked")));
        }
        return List.copyOf(decoded);
    }

    public record DimensionInfo(String id, double coordinateScale, boolean locked) {
        public DimensionInfo(String id, double coordinateScale) { this(id, coordinateScale, false); }
    }

    private DimensionLabelState() {}
}
