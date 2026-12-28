package dev.riftgun.scorched;

import dev.riftgun.scorched.worldgen.settlement.*;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.*;

public final class TradeMaps {
    private TradeMaps() {}

    static ItemStack lighthouse(ServerLevel level, BlockPos origin) {
        var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse("riftgun:chests/scorched/lighthouse_map"));
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, origin.getCenter())
            .create(LootContextParamSets.CHEST);
        return table.getRandomItems(params).stream().filter(item -> item.is(Items.FILLED_MAP))
            .findFirst().orElse(ItemStack.EMPTY);
    }

    public static ItemStack deadCity(net.minecraft.server.level.ServerPlayer player) {
        var level = player.serverLevel().getServer().getLevel(ScorchedWorld.KEY);
        if (level == null) return ItemStack.EMPTY;
        return deadCity(level, player.serverLevel() == level ? player.blockPosition() : BlockPos.ZERO);
    }

    static ItemStack deadCity(ServerLevel level, BlockPos origin) {
        var network = new Network(level.getSeed());
        var from = new Network.Point(origin.getX(), origin.getZ());
        int rx = Math.floorDiv(from.x(), Network.CITY_SPACING * 16);
        int rz = Math.floorDiv(from.z(), Network.CITY_SPACING * 16);
        var candidates = new ArrayList<Network.Point>();
        for (int x = rx - 12; x <= rx + 12; x++) {
            for (int z = rz - 12; z <= rz + 12; z++) {
                var p = Network.candidate(level.getSeed(), x, z, Network.CITY_SPACING, Network.CITY_SEPARATION, Network.CITY_SALT);
                if (ChamberPlan.stateFor(network.layout(p)) == ChamberPlan.State.DEAD
                        && level.getWorldBorder().isWithinBounds(new BlockPos(p.x(), 0, p.z()))) candidates.add(p);
            }
        }
        // Settlement variants share a structure ID. Confirm terrain acceptance and the actual entrance.
        candidates.sort(Comparator.comparingLong(from::distance2));
        for (var p : candidates) {
            var chunk = level.getChunk(p.x() >> 4, p.z() >> 4, ChunkStatus.STRUCTURE_STARTS);
            for (var start : chunk.getAllStarts().values()) {
                if (!(start.getStructure() instanceof SettlementStructure) || !start.isValid()) continue;
                for (var piece : start.getPieces()) {
                    if (!(piece instanceof ChamberPiece room) || room.plan().state != ChamberPlan.State.DEAD) continue;
                    var pos = room.getLocatorPosition();
                    if (!level.getWorldBorder().isWithinBounds(pos)) continue;
                    var map = MapItem.create(level, pos.getX(), pos.getZ(), (byte)2, true, true);
                    MapItem.renderBiomePreviewMap(level, map);
                    MapItemSavedData.addTargetDecoration(map, pos, "+", MapDecorationTypes.RED_X);
                    map.set(DataComponents.ITEM_NAME, Component.translatable("item.riftgun.dead_city_map"));
                    return map;
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
