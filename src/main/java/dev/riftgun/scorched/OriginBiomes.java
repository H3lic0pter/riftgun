package dev.riftgun.scorched;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Restrict the override to this dimension. Coordinates from the biome sampler are quart positions. */
public final class OriginBiomes extends BiomeSource {
    public static final MapCodec<OriginBiomes> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        BiomeSource.CODEC.fieldOf("delegate").forGetter(b->b.delegate),
        Biome.CODEC.fieldOf("desert").forGetter(b->b.desert)
    ).apply(i,OriginBiomes::new));
    private final BiomeSource delegate;
    private final Holder<Biome> desert;

    private OriginBiomes(BiomeSource delegate,Holder<Biome> desert) {
        this.delegate=delegate;
        this.desert=desert;
    }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(delegate.possibleBiomes().stream(),Stream.of(desert));
    }
    @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler sampler) {
        if (Math.abs(x)<64 && Math.abs(z)<64 && desertAt(x*4,z*4)) return desert;
        return delegate.getNoiseBiome(x,y,z,sampler);
    }

    static boolean desertAt(int x,int z) {
        double edge=182+23*Math.sin(x*.034+z*.019)+15*Math.cos(z*.061-x*.013);
        return x*x+z*z<edge*edge;
    }
}
