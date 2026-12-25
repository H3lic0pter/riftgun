package dev.riftgun.acid;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.function.ToDoubleFunction;

/** Shared server/client cone. Each ray stores an axial distance in 1/40-block units. */
public final class MistCone {
    public static final double LENGTH = 6;
    private static final double SLOPE = Math.tan(Math.toRadians(20));
    private static final int SECTORS = 16;
    private static final int RAYS = 1 + 2 * SECTORS;
    private static final int UNITS = 40;
    private final Vec3 origin, axis, right, up;
    private final double[] depths = new double[RAYS];
    private final Vec3[] ends = new Vec3[RAYS];

    public MistCone(Vec3 origin, Vec3 direction, ToDoubleFunction<Vec3> unobstructedFraction) {
        this.origin = origin;
        axis = direction.normalize();
        right = Math.abs(axis.y) > 0.99 ? axis.cross(new Vec3(1, 0, 0)).normalize()
            : axis.cross(new Vec3(0, 1, 0)).normalize();
        up = axis.cross(right);
        for (int i = 0; i < RAYS; i++) {
            double radius = i == 0 ? 0 : i <= SECTORS ? 0.5 : 1;
            Vec3 ray = point(LENGTH, radius, (i - 1) * (2 * Math.PI / SECTORS)).subtract(origin);
            double fraction = Math.clamp(unobstructedFraction.applyAsDouble(origin.add(ray)), 0, 1);
            depths[i] = Math.floor(fraction * LENGTH * UNITS) / UNITS;
            ends[i] = ray.scale(depths[i] / LENGTH);
        }
    }

    public String encode() {
        byte[] data = new byte[RAYS];
        for (int i = 0; i < RAYS; i++) data[i] = (byte) Math.round(depths[i] * UNITS);
        return java.util.Base64.getEncoder().encodeToString(data);
    }

    public static MistCone decode(Vec3 origin, Vec3 direction, String encoded) {
        byte[] data = java.util.Base64.getDecoder().decode(encoded);
        var indices = java.util.stream.IntStream.range(0, RAYS).iterator();
        return new MistCone(origin, direction, ignored ->
            (Byte.toUnsignedInt(data[indices.nextInt()]) + 0.001) / (UNITS * LENGTH));
    }

    public Vec3 point(double distance, double radius, double angle) {
        double r = distance * SLOPE * radius;
        return origin.add(axis.scale(distance)).add(right.scale(Math.cos(angle) * r))
            .add(up.scale(Math.sin(angle) * r));
    }

    public boolean contains(Vec3 point, double length) {
        Vec3 delta = point.subtract(origin);
        double t = delta.dot(axis);
        if (t < 0 || t > length) return false;
        double r2 = delta.lengthSqr() - t * t;
        double limit = t * t * SLOPE * SLOPE;
        if (r2 > limit + 1e-9) return false;
        if (r2 <= limit / 16) return t <= depths[0];
        return t <= rayDepth(r2 > limit * 0.5625, Math.atan2(delta.dot(up), delta.dot(right)));
    }

    /** Clip a visual ray to the same blocker used by the hit test. Radius is a fraction of cone width. */
    public double reach(double length, double radius, double angle) {
        return Math.min(length, radius <= 0.25 ? depths[0] : rayDepth(radius > 0.75, angle));
    }

    private double rayDepth(boolean outer, double angle) {
        int sector = Math.floorMod((int) Math.round(angle * SECTORS / Math.TAU), SECTORS);
        return depths[1 + sector + (outer ? SECTORS : 0)];
    }

    public AABB bounds(double length) {
        return new AABB(origin, origin.add(axis.scale(length))).inflate(length * SLOPE);
    }

    public boolean hits(AABB box, double length) {
        if (box.contains(origin) || contains(box.getCenter(), length)) return true;
        for (double x : new double[]{box.minX, box.maxX}) {
            for (double y : new double[]{box.minY, box.maxY}) {
                if (contains(new Vec3(x, y, box.minZ), length) || contains(new Vec3(x, y, box.maxZ), length)) return true;
            }
        }
        // Also handle large targets enclosing a ray, with all corners outside the cone.
        for (int i = 0; i < RAYS; i++) {
            if (depths[i] <= 0) continue;
            Vec3 end = origin.add(ends[i].scale(Math.min(1, length / depths[i])));
            if (box.clip(origin, end).isPresent()) return true;
        }
        return false;
    }
}
