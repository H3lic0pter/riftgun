package dev.riftgun.platform;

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
    static final Supplier<Block> STEEL = block("steel_plate", () -> new Block(metal()));
    static final Supplier<Block> RUST = block("rusted_steel_plate", () -> new Block(metal()));
    static final Supplier<Block> STRIPE = block("caution_plate", () -> new Block(metal()));
    static final Supplier<Block> GRATE = block("industrial_grate", () -> new Fixtures.Grate(metal().noOcclusion()));
    static final Supplier<Block> LAMP = block("industrial_lamp", () -> new Fixtures.Lamp(
        metal().noOcclusion().lightLevel(s -> Fixtures.Lamp.lit(s) ? 13 : 0)));
    static final Supplier<Block> BEACON = block("warning_beacon", () -> new Fixtures.Lamp(
        metal().noOcclusion().lightLevel(s -> Fixtures.Lamp.lit(s) ? 6 : 0)));
    static final Supplier<Block> DANGER = sign("corrosion_sign");

    private static Properties metal() {
        return Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(2.5F, 6);
    }

    private static Supplier<Block> sign(String name) {
        return block(name, () -> new Fixtures.Plaque(metal().noOcclusion()));
    }

    private static Supplier<Block> block(String name, Supplier<Block> factory) {
        var registered = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(registered.get(), new Item.Properties()));
        return registered;
    }

    public static List<Item> items() {
        return ITEMS.getEntries().stream().<Item>map(holder -> holder.get()).toList();
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private Industry() {}
}
