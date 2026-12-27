package dev.riftgun.adventure;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import dev.riftgun.adventure.AdventureAccess.Scope;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

final class AdventureAccessTest {
    private static final ResourceLocation SEA = ResourceLocation.parse("riftgun:corrosive_sea");
    private static final ResourceLocation OTHER = ResourceLocation.parse("other:corrosive_sea");

    @Test
    void structureEdgesAndSearchBudgetsUseBothRadii() {
        try (var flags = org.mockito.Mockito.mockStatic(net.neoforged.neoforge.common.util.flag.FeatureFlagLoader.class)) {
            net.minecraft.SharedConstants.tryDetectVersion();
            net.minecraft.server.Bootstrap.bootStrap();
        }
        assertTrue(OriginIsland.excludesStructure(530, 0, 18));
        assertTrue(OriginIsland.excludesStructure(-530, -18, 18));
        assertFalse(OriginIsland.excludesStructure(531, 0, 18));
        assertFalse(OriginIsland.excludesStructure(400, 400, 18));
        var def = new AdventureDimensions.Definition(SEA, OTHER, 0, 0, 0, 64, 128);
        assertEquals(64, AdventureLanding.radius(def, 0, 1));
        assertEquals(128, AdventureLanding.radius(def, 1, 1));
        assertEquals(64, AdventureLanding.radius(def, 2, 5));
        assertEquals(128, AdventureLanding.radius(def, 3, 5));
    }

    @Test
    void independentFlagsSurviveCopyAndResetPreservesUnrelatedData() {
        var data = new CompoundTag();
        var persisted = new CompoundTag();
        persisted.putInt("riftgun:experienced_crises", 7);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        assertTrue(AdventureAccess.update(data, SEA, Scope.ENTRANCE, true));
        assertFalse(AdventureAccess.update(data, SEA, Scope.ENTRANCE, true));
        assertFalse(AdventureAccess.has(data, SEA, Scope.NAVIGATION));
        assertTrue(AdventureAccess.update(data, OTHER, Scope.NAVIGATION, true));

        var clone = new CompoundTag();
        clone.put(Player.PERSISTED_NBT_TAG, data.getCompound(Player.PERSISTED_NBT_TAG).copy());
        assertTrue(AdventureAccess.has(clone, SEA, Scope.ENTRANCE));
        assertTrue(AdventureAccess.has(clone, OTHER, Scope.NAVIGATION));
        assertFalse(AdventureAccess.has(clone, OTHER, Scope.ENTRANCE));
        assertTrue(AdventureAccess.update(clone, SEA, Scope.NAVIGATION, true));
        assertTrue(AdventureAccess.has(clone, SEA, Scope.BOTH));
        assertTrue(AdventureAccess.update(clone, SEA, Scope.ENTRANCE, false));
        assertTrue(AdventureAccess.has(clone, SEA, Scope.NAVIGATION));
        assertFalse(AdventureAccess.has(clone, SEA, Scope.ENTRANCE));
        AdventureAccess.reset(clone);
        assertFalse(AdventureAccess.has(clone, SEA, Scope.NAVIGATION));
        assertFalse(AdventureAccess.has(clone, OTHER, Scope.NAVIGATION));
        assertEquals(7, clone.getCompound(Player.PERSISTED_NBT_TAG).getInt("riftgun:experienced_crises"));
        assertTrue(AdventureAccess.has(data, SEA, Scope.ENTRANCE));
    }

    @Test
    void validateSearchBoundsAndStrategy() {
        var json = JsonParser.parseString("""
            {"dimension":"riftgun:corrosive_sea","icon":"riftgun:acid_bucket",
             "initial_destination":{"center_x":0,"center_z":0,"search_radius":64,
                "maximum_search_radius":128,"landing_strategy":"safe_ground"}}
            """).getAsJsonObject();
        var def = AdventureDimensions.parse(json);
        assertEquals(SEA, def.dimension());
        assertEquals(64, def.searchRadius());
        assertEquals(128, def.maximumSearchRadius());
        var initial = json.getAsJsonObject("initial_destination");
        for (int bad : new int[]{0, -1, 129}) {
            initial.addProperty("search_radius", bad);
            assertThrows(IllegalArgumentException.class, () -> AdventureDimensions.parse(json));
        }
        initial.remove("search_radius");
        assertNull(AdventureDimensions.parse(json).radius());
        initial.addProperty("landing_strategy", "unknown");
        assertThrows(IllegalArgumentException.class, () -> AdventureDimensions.parse(json));
    }
}
