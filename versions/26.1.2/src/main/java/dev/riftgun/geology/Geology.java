package dev.riftgun.geology;

import dev.riftgun.RiftGun;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Geology {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, RiftGun.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, RiftGun.MOD_ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, RiftGun.MOD_ID);

    public static final Supplier<Block> ROCK = rock("etchstone", MapColor.DEEPSLATE, 0);
    public static final Supplier<Block> POROUS = rock("porous_etchstone", MapColor.COLOR_GRAY, 0);
    public static final Supplier<Block> SULFUR = rock("sulfur_rock", MapColor.TERRACOTTA_YELLOW, 0);
    public static final Supplier<Block> CRYSTAL = rock("crystalline_etchstone", MapColor.PLANT, 4);
    public static final Supplier<Block> GRAVEL = block("acid_gravel", key ->
        new ColoredFallingBlock(new ColorRGBA(0xff747456), Properties.ofFullCopy(Blocks.GRAVEL).setId(key).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)));

    private static Supplier<Block> rock(String name, MapColor color, int light) {
        return block(name, key -> new Block(Properties.ofFullCopy(Blocks.STONE).setId(key).mapColor(color).lightLevel(s -> light)));
    }

    private static Supplier<Block> block(String name, java.util.function.Function<net.minecraft.resources.ResourceKey<Block>, Block> factory) {
        var block = BLOCKS.register(name, idKey -> factory.apply(net.minecraft.resources.ResourceKey.create(Registries.BLOCK, idKey)));
        ITEMS.register(name, key -> new BlockItem(block.get(), new Item.Properties()
            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, key)).useBlockDescriptionPrefix()));
        return block;
    }

    public static List<Item> items() {
        return ITEMS.getEntries().stream().<Item>map(holder -> holder.get()).toList();
    }

    public static void register(IEventBus bus) {
        FEATURES.register("acid_geology", AcidGeologyFeature::new);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
    }

    private Geology() {}
}
