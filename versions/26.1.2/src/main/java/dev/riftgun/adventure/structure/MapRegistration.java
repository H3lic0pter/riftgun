package dev.riftgun.adventure.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.functions.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class MapRegistration {
    static final Identifier ID=Identifier.parse("riftgun:acid_labyrinth");
    static final DeferredRegister<MapCodec<? extends LootItemFunction>> FUNCTIONS=DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE,"riftgun");
    static final DeferredRegister<MapDecorationType> SYMBOLS=DeferredRegister.create(Registries.MAP_DECORATION_TYPE,"riftgun");
    static final DeferredHolder<MapDecorationType,MapDecorationType> SYMBOL=SYMBOLS.register("acid_labyrinth",()->new MapDecorationType(ID,true,0xb6f542,true,true));
    static final java.util.function.Supplier<MapCodec<LabyrinthMap>> FUNCTION=FUNCTIONS.register(
        "labyrinth_map",()->MapCodec.unit(LabyrinthMap::new));

    static final java.util.function.Supplier<MapCodec<ScorchedMap>> SCORCHED=FUNCTIONS.register(
        "scorched_map",()->ScorchedMap.CODEC);

    static void register(IEventBus bus) { FUNCTIONS.register(bus); SYMBOLS.register(bus); }
}
