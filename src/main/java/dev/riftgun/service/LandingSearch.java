package dev.riftgun.service;

import dev.riftgun.adventure.AdventureDimensions;
import dev.riftgun.adventure.AdventureLanding;
import dev.riftgun.core.config.RiftConfig;
import dev.riftgun.data.Destination;
import dev.riftgun.data.PortalPlayerData;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Candidate sampling and inspection only. The manager owns all chunk leases. */
sealed interface LandingSearch {
    record Column(int x, int z) {}

    /** A rejected sample consumes an attempt without acquiring a chunk ticket. */
    @org.jetbrains.annotations.Nullable Column sample(ServerLevel level, double cx, double cz, int attempts, RiftConfig.RandomRiftConfig config);
    @org.jetbrains.annotations.Nullable BlockPos inspect(ServerLevel level, int x, int z);

    record Entrance(AdventureDimensions.Definition definition) implements LandingSearch {
        @Override public Column sample(ServerLevel level, double cx, double cz, int attempts, RiftConfig.RandomRiftConfig config) {
            if (definition.sheltered() && attempts < Math.max(1,config.maximumAttempts()/2)) {
                int range = attempts < Math.max(1,config.maximumAttempts()/4) ? 3 : 8;
                int x=definition.centerX()+Random.RANDOM.nextInt(2*range+1)-range;
                int z=definition.centerZ()+Random.RANDOM.nextInt(2*range+1)-range;
                if (!level.getWorldBorder().isWithinBounds(x+.5,z+.5)) return null;
                return new Column(x,z);
            }
            int radius = AdventureLanding.radius(definition, attempts, config.maximumAttempts());
            var point = RandomRiftGeometry.sample(0, radius, Random.RANDOM::nextDouble);
            int x = (int) Math.floor(cx + point.x());
            int z = (int) Math.floor(cz + point.z());
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz;
            if (dx * dx + dz * dz > (double) radius * radius
                    || !level.getWorldBorder().isWithinBounds(x + 0.5, z + 0.5)
                    || !Level.isInSpawnableBounds(new BlockPos(x, 0, z))) return null;
            return new Column(x, z);
        }

        @Override public BlockPos inspect(ServerLevel level, int x, int z) {
            if (definition.sheltered()) {
                var shade=AdventureLanding.inspectShade(level,x,z);
                if (shade!=null || (Math.abs(x-definition.centerX())<=9 && Math.abs(z-definition.centerZ())<=9))
                    return shade;
            }
            return AdventureLanding.inspect(level, x, z);
        }
    }

    enum Random implements LandingSearch {
        INSTANCE;
        private static final int CEILING_BEDROCK_MARGIN = 8;
        private static final RandomSource RANDOM = RandomSource.create();
        private static final UUID SEARCH_PROBE_ID = new UUID(0L, 0L);
        private static final VanillaDestinationSafetyInspector SAFETY_INSPECTOR = new VanillaDestinationSafetyInspector();

        @Override public Column sample(ServerLevel level, double cx, double cz, int attempts, RiftConfig.RandomRiftConfig config) {
            var offset = RandomRiftGeometry.sample(config.innerRadius(), config.outerRadius(), RANDOM::nextDouble);
            var border = level.getWorldBorder();
            return new Column(coordinate(cx + offset.x(), border.getMinX(), border.getMaxX()),
                coordinate(cz + offset.z(), border.getMinZ(), border.getMaxZ()));
        }

        private static int coordinate(double value, double min, double max) {
            return (int) Math.floor(Math.max(min + 1, Math.min(max - 1, value)));
        }

        @Override
        public BlockPos inspect(ServerLevel level, int x, int z) {
            int minimumBuildHeight = RandomRiftManager.minimumBuildHeight(level);
            int maximumBuildHeight = RandomRiftManager.maximumBuildHeight(level);
            boolean ceilingDimension = level.dimensionType().hasCeiling();
            int searchCeiling = RandomRiftSearchPolicy.searchCeiling(ceilingDimension, minimumBuildHeight,
                level.dimensionType().logicalHeight(), maximumBuildHeight);
            int top = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                searchCeiling - 2);
            boolean sea = level.dimension().equals(dev.riftgun.acid.CorrosiveSea.KEY);
            // Level#getSeaLevel returns a fixed 63 on 1.21.1, even in custom dimensions.
            boolean overAcid = sea && top == level.getChunkSource().getGenerator().getSeaLevel()
                && level.getBlockState(new BlockPos(x, top - 1, z)).is(dev.riftgun.acid.AcidContent.BLOCK.get());
            if (overAcid) top += 3;
            // Never search through the sea or below a floating island.
            int bottom = sea ? top : minimumBuildHeight + 1;
            for (int y = top; y >= bottom; y--) {
                BlockPos feet = new BlockPos(x, y, z);
                BlockPos support = feet.below();
                if (ceilingDimension
                    && support.getY() >= searchCeiling - CEILING_BEDROCK_MARGIN
                    && level.getBlockState(support).is(Blocks.BEDROCK)) continue;
                Destination probe = new Destination(SEARCH_PROBE_ID, "", PortalPlayerData.DEFAULT_GROUP_ID,
                    level.dimension(), x + 0.5, y, z + 0.5, 0.0F, 0L, 0L, false);
                SafetyReport report = SAFETY_INSPECTOR.inspect(level, probe);
                if (report.safe() || (overAcid && report.flags() == SafetyReport.NO_SUPPORT)) return feet;
            }
            return null;
        }
    }
}
