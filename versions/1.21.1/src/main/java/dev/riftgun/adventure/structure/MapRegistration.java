package dev.riftgun.adventure.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.functions.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class MapRegistration {
    static final ResourceLocation ID=ResourceLocation.parse("riftgun:acid_labyrinth");
    static final DeferredRegister<LootItemFunctionType<?>> FUNCTIONS=DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE,"riftgun");
    static final DeferredRegister<MapDecorationType> SYMBOLS=DeferredRegister.create(Registries.MAP_DECORATION_TYPE,"riftgun");
    static final DeferredHolder<MapDecorationType,MapDecorationType> SYMBOL=SYMBOLS.register("acid_labyrinth",()->new MapDecorationType(ID,true,0xb6f542,true,true));
    static final java.util.function.Supplier<LootItemFunctionType<LabyrinthMap>> FUNCTION=FUNCTIONS.register(
        "labyrinth_map",()->new LootItemFunctionType<>(MapCodec.unit(LabyrinthMap::new)));

    static final java.util.function.Supplier<LootItemFunctionType<ScorchedMap>> SCORCHED=FUNCTIONS.register(
        "scorched_map",()->new LootItemFunctionType<>(ScorchedMap.CODEC));

    static void register(IEventBus bus) { FUNCTIONS.register(bus); SYMBOLS.register(bus); }
}
