package dev.riftgun.adventure.structure;

import dev.riftgun.adventure.entity.AcidSilverfish;
import dev.riftgun.adventure.entity.AcidDrowned;

import dev.riftgun.RiftGun;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Industry {
    private static final String ID = "acid_platform";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, RiftGun.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, RiftGun.MOD_ID);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, RiftGun.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, RiftGun.MOD_ID);

    static final Supplier<StructureType<AcidPlatform>> TYPE = TYPES.register(ID, () -> () -> AcidPlatform.CODEC);
    static final Supplier<StructurePieceType> PIECE = PIECES.register(ID, () -> AcidPlatform.Piece::new);
    static final Supplier<StructureType<AcidLabyrinth>> RUIN = TYPES.register("acid_labyrinth", () -> () -> AcidLabyrinth.CODEC);
    static final Supplier<StructurePieceType> RUIN_PIECE = PIECES.register("acid_labyrinth", () -> AcidLabyrinth.Piece::new);
    public static final Supplier<Block> BRICK = block("abyssal_bricks", key -> new Block(stone().setId(key)));
    static final Supplier<Block> TILE = block("abyssal_tiles", key -> new Block(stone().setId(key)));
    static final Supplier<Block> CARVED = block("chiseled_abyssal_bricks", key -> new Block(stone().setId(key)));
    static final Supplier<Block> LIGHT = block("luminous_abyssal_bricks", key -> new Block(stone().setId(key).lightLevel(s -> 9)));
    public static final Supplier<Block> NEST = block("infested_abyssal_bricks", key -> new AcidSilverfish.Nest(stone().setId(key)));
    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> MOBS =
        DeferredRegister.create(Registries.ENTITY_TYPE, RiftGun.MOD_ID);
    public static final Supplier<net.minecraft.world.entity.EntityType<AcidSilverfish>> FISH = MOBS.register("acid_silverfish",
        () -> net.minecraft.world.entity.EntityType.Builder.of(AcidSilverfish::new, net.minecraft.world.entity.MobCategory.MONSTER).notInPeaceful()
            .sized(0.4F,0.3F).clientTrackingRange(8).build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.parse("riftgun:acid_silverfish"))));
    public static final Supplier<net.minecraft.world.entity.EntityType<AcidDrowned>> DROWNED = MOBS.register("acid_drowned",
        () -> net.minecraft.world.entity.EntityType.Builder.of(AcidDrowned::new, net.minecraft.world.entity.MobCategory.MONSTER).notInPeaceful()
            .sized(0.6F,1.95F).eyeHeight(1.74F).clientTrackingRange(8).build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.parse("riftgun:acid_drowned"))));
    static {
        ITEMS.register("acid_drowned_spawn_egg", key -> new net.minecraft.world.item.SpawnEggItem(new Item.Properties()
            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, key)).spawnEgg(DROWNED.get())));
        ITEMS.register("acid_silverfish_spawn_egg", key -> new net.minecraft.world.item.SpawnEggItem(new Item.Properties()
            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, key)).spawnEgg(FISH.get())));
    }

    private static Properties stone() {
        return Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS).strength(15,1200).requiresCorrectToolForDrops();
    }

    static final Supplier<Block> STEEL = block("steel_plate", key -> new Block(metal().setId(key)));
    static final Supplier<Block> RUST = block("rusted_steel_plate", key -> new Block(metal().setId(key)));
    static final Supplier<Block> STRIPE = block("caution_plate", key -> new Block(metal().setId(key)));
    static final Supplier<Block> GRATE = block("industrial_grate", key -> new Fixtures.Grate(metal().setId(key).noOcclusion()));
    static final Supplier<Block> LAMP = block("industrial_lamp", key -> new Fixtures.Lamp(
        metal().setId(key).noOcclusion().lightLevel(s -> Fixtures.Lamp.lit(s) ? 13 : 0)));
    static final Supplier<Block> BEACON = block("warning_beacon", key -> new Fixtures.Lamp(
        metal().setId(key).noOcclusion().lightLevel(s -> Fixtures.Lamp.lit(s) ? 6 : 0)));
    static final Supplier<Block> DANGER = sign("corrosion_sign");

    private static Properties metal() {
        return Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.5F, 6);
    }

    private static Supplier<Block> sign(String name) {
        return block(name, key -> new Fixtures.Plaque(metal().setId(key).noOcclusion()));
    }

    private static Supplier<Block> block(String name, java.util.function.Function<net.minecraft.resources.ResourceKey<Block>, Block> factory) {
        var registered = BLOCKS.register(name, idKey -> factory.apply(net.minecraft.resources.ResourceKey.create(Registries.BLOCK, idKey)));
        ITEMS.register(name, key -> new BlockItem(registered.get(), new Item.Properties()
            .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, key)).useBlockDescriptionPrefix()));
        return registered;
    }

    public static List<Item> items() {
        return ITEMS.getEntries().stream().<Item>map(holder -> holder.get()).toList();
    }

    public static void register(IEventBus bus) {
        MOBS.register(bus);
        MapRegistration.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> {
            e.put(FISH.get(), AcidSilverfish.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE,12).build());
            e.put(DROWNED.get(),AcidDrowned.createAttributes().build());
        });
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private Industry() {}
}
