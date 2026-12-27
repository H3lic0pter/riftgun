package dev.riftgun.geology;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.flora.Flora;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** Runs once in local modifications, before landmarks and ground cover. */
final class AcidGeologyFeature extends Feature<NoneFeatureConfiguration> {
    AcidGeologyFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        new Survey(context.level(), context.origin()).generate();
        return true;
    }

    enum Region { ROCK, GRAVEL, SULFUR, CRYSTAL, ISLAND }

    static Region bed(double sample) {
        if (sample < -0.371) return Region.GRAVEL;
        if (sample > 0.753) return Region.CRYSTAL;
        if (sample > 0.510) return Region.SULFUR;
        return Region.ROCK;
    }

    // Growth order around the central block. Coordinates are mirrored and rotated per cell.
    private static final int[][] VEIN = {
        {13,13,11,13,13},
        {13, 7, 4, 9,13},
        {13, 3, 1, 5,13},
        {13,10, 2, 6,13},
        {13,13, 8,12,13}
    };

    // One deterministic deposit per selected cell. Place only its intersection
    // with the exposed surface, so a chunk boundary never cuts off a deposit.
    private static BlockState deposit(long seed, int x, int z, Region region) {
        int cx = Math.floorDiv(x, 6), cz = Math.floorDiv(z, 6);
        long bits = net.minecraft.util.Mth.getSeed(cx, (int)seed, cz) ^ (seed >>> 32);
        int roll = (int)(bits & 1023);
        boolean crystal = roll < (region == Region.CRYSTAL ? 870 : 24);
        // Leave the original rock in place on islands. Keep sulfur rolls unchanged.
        if (crystal && region == Region.ISLAND) return null;
        if (!crystal && roll >= (region == Region.SULFUR ? 860 : 150)) return null;
        int dx = Math.floorMod(x, 6)-2-(int)((bits >>> 10)&1);
        int dz = Math.floorMod(z, 6)-2-(int)((bits >>> 11)&1);
        if ((bits & 4096) != 0) { int tmp = dx; dx = dz; dz = tmp; }
        if ((bits & 8192) != 0) dz = -dz;
        if ((bits & 16384) != 0) dx = -dx;
        if (Math.abs(dx)>2 || Math.abs(dz)>2) return null;
        int rank = VEIN[dx+2][dz+2];
        int count = crystal ? 1+(int)((bits >>> 15)%5) : 4+(int)((bits >>> 15)%9);
        return rank > count ? null : crystal ? Geology.CRYSTAL.get().defaultBlockState() : Geology.SULFUR.get().defaultBlockState();
    }

    private static final class Survey {
        private static final int WATER = 63;
        private static final int RADIUS = 6, SIZE = 16 + 2*RADIUS;
        private final WorldGenLevel world;
        private final long seed;
        private final int x0, z0;
        private final SimplexNoise regions, detail;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private final BlockState rock = Geology.ROCK.get().defaultBlockState();
        private final BlockState porous = Geology.POROUS.get().defaultBlockState();
        private final BlockState gravel = Geology.GRAVEL.get().defaultBlockState();
        private final int[] relief = new int[SIZE*SIZE];

        Survey(WorldGenLevel world, BlockPos origin) {
            this.world = world;
            this.seed = world.getSeed();
            this.x0 = origin.getX();
            this.z0 = origin.getZ();
            regions = new SimplexNoise(RandomSource.create(seed ^ 0x42b78ab9245L));
            detail = new SimplexNoise(RandomSource.create(seed ^ 0x13cca7df829L));
        }

        private boolean terrain(int x, int y, int z) {
            var state = world.getBlockState(pos.set(x,y,z));
            return state == rock || state == porous || state == gravel || state.is(Blocks.DIRT)
                || state.is(Flora.SOIL.get()) || state.is(Geology.SULFUR.get()) || state.is(Geology.CRYSTAL.get());
        }

        void generate() {
            // Read only the original waterline and the four cells above it. The
            // shelf never reaches Y=64 and sky islands cannot affect this map.
            boolean anyLand = false, anySea = false;
            for (int j=0; j<SIZE; j++) for (int i=0; i<SIZE; i++) {
                int x=x0+i-RADIUS, z=z0+j-RADIUS;
                int y=WATER;
                while (y<68 && terrain(x,y+1,z)) y++;
                relief[i+j*SIZE]=y;
                if (y==WATER) anySea=true;
                else anyLand=true;
            }
            for (int x=x0; x<x0+16; x++) for (int z=z0; z<z0+16; z++) {
                double texture = detail.getValue(x/9.0, z/9.0);
                floor(x,z,texture);
                if (!anyLand) continue;
                int index = x-x0+RADIUS + (z-z0+RADIUS)*SIZE;
                int top = relief[index];
                boolean land = top>WATER;
                if (land) underside(x,z,texture);
                if (!anySea) continue;
                int nearest = 37, edge = index;
                for (int dz=-RADIUS; dz<=RADIUS; dz++) for (int dx=-RADIUS; dx<=RADIUS; dx++) {
                    int d = dx*dx+dz*dz;
                    if (d>=nearest) continue;
                    int other = index+dx+dz*SIZE;
                    if ((relief[other]>WATER) == land) continue;
                    nearest = d;
                    edge = other;
                }
                if (nearest > 36) continue;
                int distance = (int)Math.ceil(Math.sqrt(nearest));
                int coast = land ? index : edge;
                int sx = x0+coast%SIZE-RADIUS, sz = z0+coast/SIZE-RADIUS;
                double beach = regions.getValue(sx/54.0+113, sz/54.0-69);
                if (beach > 0.225 && relief[coast]<=65 && gentle(sx,sz)) {
                    if (!land) {
                        if (distance<=4) shelf(x,z,distance,texture);
                        continue;
                    }
                    if (distance<=Math.clamp(4+(int)Math.round(texture*3),2,6)) {
                        // Wrap the lip down to the shallow ledge. A one-block cap
                        // here would expose a horizontal stripe of dirt at Y=63.
                        sand(x,top,z,texture,distance==1 ? top-WATER+1 : 1);
                        continue;
                    }
                }
                if (land && distance<=3) cliff(x,z,distance,top,texture);
            }
        }

        private boolean gentle(int x, int z) {
            return !terrain(x+2,67,z) && !terrain(x-2,67,z) && !terrain(x,67,z+2) && !terrain(x,67,z-2);
        }

        // Floor and underside are monotone on their respective density bands.
        // Binary search avoids scanning through the acid column.
        private void floor(int x, int z, double noise) {
            int lo=7, hi=25;
            while (hi-lo>1) {
                int mid=(lo+hi)/2;
                if (world.getBlockState(pos.set(x,mid,z)) == rock) lo=mid;
                else hi=mid;
            }
            Region zone = bed(regions.getValue(x/86.0,z/86.0));
            if (zone==Region.GRAVEL) {
                sand(x,lo,z,noise,1);
                return;
            }
            var mineral = deposit(seed ^ 0x2cf671L,x,z,zone);
            if (mineral!=null) put(x,lo,z,mineral);
            else if (noise > -0.28) put(x,lo,z,porous);
        }

        private void underside(int x, int z, double noise) {
            int lo=35, hi=60;
            while (hi-lo>1) {
                int mid=(lo+hi)/2;
                if (terrain(x,mid,z)) hi=mid;
                else lo=mid;
            }
            var mineral = deposit(seed ^ 0x38b62cL,x,z,Region.ISLAND);
            if (mineral!=null) put(x,hi,z,mineral);
            else if (noise<0.48) put(x,hi,z,porous);
        }

        private void cliff(int x, int z, int distance, int top, double noise) {
            int depth = Math.clamp(2+(int)Math.round(noise*1.6),1,3);
            if (distance>depth) return;
            double band = detail.getValue(x/17.0+79,z/17.0);
            int upper = Math.min(top, Math.clamp(65+(int)Math.round(band*3)-distance+1,63,67));
            int lower = 54+(int)Math.round(noise*3)+distance;
            var mineral = deposit(seed ^ 0x61bb71L,x,z,Region.ISLAND);
            for (int y=upper; y>=lower; y--) {
                if (!terrain(x,y,z)) continue;
                if (y==upper && mineral!=null) put(x,y,z,mineral);
                else put(x,y,z,detail.getValue((x+y)/5.0, (z-y)/5.0)<-0.45 ? rock : porous);
            }
        }

        private void sand(int x, int top, int z, double noise, int minimum) {
            int depth = Math.clamp(2+(int)Math.round(noise*1.65),minimum,3);
            for (int y=top-depth+1; y<=top; y++) put(x,y,z,gravel);
        }

        private void shelf(int x, int z, int distance, double noise) {
            int top = WATER-Math.min(3,distance);
            int thickness = noise>0.3 ? 2 : 1;
            // Leave the channel under each island intact. Gravel always has a solid ledge.
            for (int y=54+distance; y<=top; y++) {
                if (world.getBlockState(pos.set(x,y,z)).is(AcidContent.BLOCK.get()))
                    put(x,y,z,y>top-thickness ? gravel : porous);
            }
        }

        private void put(int x, int y, int z, BlockState state) {
            // A neighboring chunk may already have scattered plants across this
            // border before our local modifications pass. Remove only our herbs.
            if (y>WATER && world.getBlockState(pos.set(x,y,z)).is(Flora.SOIL.get())) {
                var above = world.getBlockState(pos.set(x,y+1,z));
                if (above.is(Flora.SPROUT.get()) || above.is(Flora.FLOWER.get()) || above.is(Flora.MUSHROOM.get()))
                    world.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            }
            world.setBlock(pos.set(x,y,z),state,2);
        }
    }
}
