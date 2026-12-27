package dev.riftgun.adventure;

import dev.riftgun.adventure.AdventureAccess.Scope;
import dev.riftgun.data.PortalDataStore;
import dev.riftgun.module.PortalGunModules;
import dev.riftgun.module.PortalModules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder
@PrefixGameTestTemplate(false)
public class AdventureTest {
    @GameTest(template = "bastion/mobs/empty")
    public static void analyzer(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(0, 1, 0));
        level.setBlockAndUpdate(pos, Analyzer.BLOCK.get().defaultBlockState());
        var machine = (AnalyzerEntity) level.getBlockEntity(pos);
        var catalog = machine.options();
        for (int i = 0; i < 100; i++) {
            var other = new AnalyzerEntity(pos, level.getBlockState(pos));
            other.setLevel(level);
            helper.assertTrue(other.options() == catalog, "shared analysis catalog");
        }
        var recipe = catalog.getFirst().value();
        var id = recipe.dimension();
        helper.assertTrue(id.equals(ResourceLocation.parse("riftgun:corrosive_sea")), "default recipe");
        helper.assertTrue(machine.canPlaceItemThroughFace(3, Items.PAPER.getDefaultInstance(), Direction.NORTH)
            && !machine.canPlaceItemThroughFace(3, Items.PAPER.getDefaultInstance(), Direction.UP), "paper input");
        for (int i = 0; i < 4; i++) {
            var item = recipe.examples(i)[0].copy();
            helper.assertTrue(machine.canPlaceItemThroughFace(i, item, i == 3 ? Direction.EAST : Direction.UP), "slot " + i);
            machine.setItem(i, item);
        }
        for (int i = 0; i < 50; i++) AnalyzerEntity.tick(level, pos, level.getBlockState(pos), machine);
        helper.assertTrue(recipe.ticks() == 100 && machine.progress() == 50 && machine.getItem(4).isEmpty(), "halfway");
        var persisted = machine.saveWithoutMetadata(level.registryAccess());
        machine.loadWithComponents(persisted, level.registryAccess());
        for (int i = 0; i < 49; i++) AnalyzerEntity.tick(level, pos, level.getBlockState(pos), machine);
        helper.assertTrue(machine.progress() == 99 && machine.getItem(4).isEmpty(), "no early output");
        AnalyzerEntity.tick(level, pos, level.getBlockState(pos), machine);
        var note = machine.removeItem(4, 1);
        helper.assertTrue(AdventureNotes.special(note) && machine.isEmpty(), "single output and exact cost");
        helper.assertTrue(machine.canTakeItemThroughFace(4, note, Direction.DOWN)
            && !machine.canTakeItemThroughFace(4, note, Direction.NORTH), "output side");

        var player = new ServerPlayer(level.getServer(), level,
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "AccessTest"), ClientInformation.createDefault());
        player.connection = FakePlayerFactory.getMinecraft(level).connection;
        var gun = dev.riftgun.core.registry.RiftContent.PORTAL_GUN.get().getDefaultInstance();
        var modules = PortalGunModules.load(gun);
        modules.set(0, PortalModules.CREATIVE.item().get().getDefaultInstance());
        PortalGunModules.save(gun, modules);
        helper.assertTrue(AdventureAccess.canNavigate(player, gun, id), "creative module");
        helper.assertTrue(AdventureNotes.use(player, note) && !AdventureNotes.use(player, note), "one unlock");
        helper.assertTrue(!AdventureAccess.canNavigate(player, ItemStack.EMPTY, id), "other gun still locked");
        var data = PortalDataStore.load(player);
        var entry = data.destinations().stream().filter(d -> d.adventure()).findFirst().orElseThrow();
        data.replaceDestination(entry.withPinned(true));
        data.selectedDestinationId(entry.id());
        PortalDataStore.save(player, data);
        helper.assertTrue(dev.riftgun.core.nbt.Nbt.getList(data.save(), "Destinations").isEmpty(),
            "virtual destinations never persist");
        var legacy = dev.riftgun.data.PortalPlayerData.load(data.clientSnapshot(), java.util.Map.of(), AdventureNotes.entries(player));
        helper.assertTrue(legacy.destination(entry.id()).orElseThrow().pinned(), "legacy pin migration");
        data = PortalDataStore.load(player);
        helper.assertTrue(data.storedDestinationCount() == 0 && data.destination(data.selectedDestinationId())
            .orElseThrow().pinned(), "virtual pin");
        AdventureAccess.update(player.getPersistentData(), id, Scope.ENTRANCE, false);
        helper.assertTrue(PortalDataStore.load(player).selectedDestinationId() == null, "relock clears selection");
        helper.succeed();
    }

    @GameTest(template = "bastion/mobs/empty")
    public static void originIsland(GameTestHelper helper) {
        var sea = helper.getLevel().getServer().getLevel(dev.riftgun.acid.CorrosiveSea.KEY);
        var density = sea.getChunkSource().randomState().router().finalDensity();
        for (int x = -160; x <= 160; x += 8) for (int z = -160; z <= 160; z += 8) {
            int distance = x * x + z * z;
            if (distance <= 64 * 64) helper.assertTrue(density.compute(new SinglePointContext(x, 64, z)) > 0, "origin land");
            if (distance <= 160 * 160) helper.assertTrue(density.compute(new SinglePointContext(x, 156, z)) <= 0, "high island");
        }
        sea.getChunk(0, 0);
        BlockPos landing = null;
        for (int x = 0; x < 16 && landing == null; x++) for (int z = 0; z < 16 && landing == null; z++)
            landing = AdventureLanding.inspect(sea, x, z);
        helper.assertTrue(landing != null && landing.getY() >= 64, "safe ground");
        var previous = sea.getBlockState(landing);
        sea.setBlockAndUpdate(landing, dev.riftgun.acid.AcidContent.BLOCK.get().defaultBlockState());
        helper.assertTrue(AdventureLanding.inspect(sea, landing.getX(), landing.getZ()) == null, "reject acid");
        sea.setBlockAndUpdate(landing, previous);
        helper.succeed();
    }
}
