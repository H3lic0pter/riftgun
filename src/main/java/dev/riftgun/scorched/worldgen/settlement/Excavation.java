package dev.riftgun.scorched.worldgen.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class Excavation extends Structure {
    private static final MapCodec<Excavation> CODEC=RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i),Codec.intRange(0,4).fieldOf("kind").forGetter(e -> e.kind)).apply(i,Excavation::new));
    public static final StructureType<Excavation> TYPE=()->CODEC;
    public static final StructurePieceType PIECE=(context,tag)->new DigPiece(tag);
    private final int kind;

    private Excavation(StructureSettings settings,int kind) { super(settings); this.kind=kind; }
    @Override public StructureType<?> type() { return TYPE; }

    private static int gate(GenerationContext c,Network network,Network.Point pos) {
        var plan=new ChamberPlan(network.layout(pos));
        int floor=SiteSurvey.floor(c,pos.x(),pos.z(),plan);
        return floor< -46 ? Integer.MIN_VALUE : floor+plan.city.deck;
    }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x=c.chunkPos().getMiddleBlockX(),z=c.chunkPos().getMiddleBlockZ();
        // Skip expensive regional planning for generators that cannot contain a scorched biome.
        if (c.biomeSource().possibleBiomes().stream().noneMatch(c.validBiome())) return Optional.empty();
        var network=new Network(c.seed(),c.registryAccess());
        if(kind==3 || kind==4) {
            var corner=new Network.Point(x-8,z-8);
            var pieces=new ArrayList<DigPiece>();
            int cell=Network.cell(c.registryAccess(),kind);
            var routes=kind==3 ? network.routes(corner,cell-1) : network.mines(corner,cell-1);
            var gates=new java.util.HashMap<Network.Point,Integer>();
            java.util.function.Function<Network.Point,Integer> sample=pos->gate(c,network,pos);
            for(var route:routes) {
                int start=gates.computeIfAbsent(route.from(),sample);
                int end=gates.computeIfAbsent(route.to(),sample);
                if(start==Integer.MIN_VALUE || end==Integer.MIN_VALUE) continue;
                var segment=DigPiece.segment(corner,route,start,end,cell);
                if(segment!=null) pieces.add(segment);
            }
            return pieces.isEmpty() ? Optional.empty() : Optional.of(new GenerationStub(
                new BlockPos(x,0,z),builder->pieces.forEach(builder::addPiece)));
        }
        var style=switch (kind) {
            case 0 -> DigKind.RESERVOIR;
            case 1 -> DigKind.CAMP;
            default -> switch (c.random().nextInt(3)) {
                case 0 -> DigKind.REFUGE;
                case 1 -> DigKind.UNFINISHED;
                default -> DigKind.CRYPT;
            };
        };
        int radius=style.radius;
        var point=new Network.Point(x,z);
        if(kind!=0 && !network.clear(point,radius+3,kind==1)) return Optional.empty();
        if(kind!=0 && Math.abs(x)<=radius+18 && Math.abs(z)<=radius+18) return Optional.empty();
        int raw=c.chunkGenerator().getFirstOccupiedHeight(x,z+radius-1,Heightmap.Types.OCEAN_FLOOR_WG,
            c.heightAccessor(),c.randomState());
        int surface=dev.riftgun.scorched.OriginTerrain.surface(x,z+radius-1,raw);
        int floor=Math.min(-8,surface-46);
        if(floor< -39) return Optional.empty();
        var center=new BlockPos(x,floor,z);
        long seed=c.random().nextLong();
        return Optional.of(new GenerationStub(center,b->b.addPiece(new DigPiece(center,style,surface,seed))));
    }
}
