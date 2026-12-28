package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Immutable local coordinates, independent of chunk order. The central terrace is y=0. */
public final class ChamberPlan {
    public enum Size { SMALL, MEDIUM, LARGE }
    public enum State { THRIVING, DECLINING, ABANDONED, DEAD }
    public record Column(int floor, int roof) {}
    private record Disc(double x, double z, double radius) {
        double distance(int dx, int dz) { return Math.hypot(dx - x, dz - z); }
    }

    public final long seed;
    public final Size size;
    public final State state;
    public final int radius, height, tiers, step, pool;
    private final List<Disc> lobes = new ArrayList<>();
    private final List<Disc> pillars = new ArrayList<>();
    private final double angle;
    public final CityPlan city;

    // Share derived data across chunk workers, without charging unbuilt network candidates.
    record Details(CabinetPlan cabinets, java.util.Set<RuinDamage.Point> debris) {}
    private Details details;
    synchronized Details details() {
        if (details==null) details=new Details(CabinetPlan.of(this),java.util.Set.copyOf(RuinDamage.street(this)));
        return details;
    }

    private static State rollState(Random rng) {
        int roll = rng.nextInt(100);
        return roll < 70 ? State.THRIVING : roll < 90 ? State.DECLINING : roll < 97 ? State.ABANDONED : State.DEAD;
    }

    /** Preview the two layout draws without constructing plots for every map candidate. */
    public static State stateFor(long seed) {
        Random rng = new Random(seed);
        rng.nextInt(100); // size
        return rollState(rng);
    }

    public ChamberPlan(long seed) { this(seed,null,null,null); }

    // Only the editor supplies overrides. Consume the normal random draws in either case.
    public ChamberPlan(long seed,Size forcedSize,State forcedState,CityPlan.Layout forcedLayout) {
        this.seed = seed;
        Random rng = new Random(seed);
        int roll = rng.nextInt(100);
        size = forcedSize!=null ? forcedSize : roll < 45 ? Size.SMALL : roll < 85 ? Size.MEDIUM : Size.LARGE;
        State rolled = rollState(rng);
        state = forcedState!=null ? forcedState : rolled;
        int wings, columns;
        switch (size) {
            case SMALL -> {
                radius = rng.nextInt(24, 39);
                height = rng.nextInt(20, 33);
                tiers = 2;
                pool = rng.nextInt(3, 6);
                wings = rng.nextInt(2);
                columns = rng.nextInt(3);
            }
            case MEDIUM -> {
                radius = rng.nextInt(40, 65);
                height = rng.nextInt(32, 51);
                tiers = 3;
                pool = rng.nextInt(5, 10);
                wings = rng.nextInt(1, 3);
                columns = rng.nextInt(2, 6);
            }
            default -> {
                radius = rng.nextInt(70, 105);
                height = rng.nextInt(50, 73);
                tiers = rng.nextInt(3, 6);
                pool = rng.nextInt(9, 16);
                wings = rng.nextInt(2, 6);
                columns = rng.nextInt(4, 11);
            }
        }
        step = rng.nextInt(4, 8);
        city = new CityPlan(this,forcedLayout);
        angle = rng.nextDouble() * Math.PI * 2;
        for (int i = 0; i < wings; i++) {
            double a = angle + i * Math.PI * 2 / wings;
            double r = radius * (0.22 + rng.nextDouble() * 0.12);
            lobes.add(new Disc(Math.cos(a) * (radius - r), Math.sin(a) * (radius - r), r));
        }
        if(city.layout==CityPlan.Layout.PILLARS) {
            for(int sx:new int[]{-1,1}) for(int sz:new int[]{-1,1})
                pillars.add(new Disc(sx*city.pier,sz*city.pier,city.pierRadius));
            return;
        }
        // Reserve both axes for the main avenues and the stepped aqueduct.
        for (int i = 0; i < 500 && pillars.size() < columns; i++) {
            int x = rng.nextInt(-radius, radius), z = rng.nextInt(-radius, radius);
            int r = rng.nextInt(2, Math.min(8, radius / 12 + 2));
            if (Math.min(Math.abs(x), Math.abs(z)) <= r + 4 || Math.hypot(x, z) > radius * 0.73
                    || Math.hypot(x, z) < pool + r + 5) continue;
            if (city.layout==CityPlan.Layout.CANYON && Math.abs(Math.abs(x)-city.bridge)<=r+2 && i<450) continue;
            if (city.reserved(x, z, r) && i < 450) continue;
            if (pillars.stream().noneMatch(p -> p.distance(x, z) < p.radius + r + 5))
                pillars.add(new Disc(x, z, r));
        }
    }

    public int pillarCount() { return pillars.size(); }

    public double sample(int x, int z, int salt) {
        long n = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ salt;
        n = (n ^ (n >>> 30)) * 0xBF58476D1CE4E5B9L;
        n = (n ^ (n >>> 27)) * 0x94D049BB133111EBL;
        return ((n ^ (n >>> 31)) >>> 11) * 0x1.0p-53;
    }

    private double noise(int x, int z, int scale, int salt) {
        int u = Math.floorDiv(x, scale), v = Math.floorDiv(z, scale);
        double a = Math.floorMod(x, scale) / (double) scale, b = Math.floorMod(z, scale) / (double) scale;
        return (1 - b) * ((1 - a) * sample(u, v, salt) + a * sample(u + 1, v, salt))
            + b * ((1 - a) * sample(u, v + 1, salt) + a * sample(u + 1, v + 1, salt));
    }

    /** Solid rock returns null. Each exposed column has a solid floor and ceiling. */
    public Column column(int x, int z) {
        double d = Math.hypot(x, z);
        if (d > radius) return null;
        double waviness = noise(x, z, 9, 41) - 0.5;
        double edge = radius * (0.88 + 0.045 * Math.sin(3 * Math.atan2(z, x) + angle)
            + 0.09 * waviness);
        double dome = 1 - (d * d) / (edge * edge);
        for (Disc cave : lobes) {
            double u = cave.distance(x, z) / cave.radius;
            dome = Math.max(dome, (1 - u * u) * 0.60);
        }
        if (dome <= 0) return null;
        double terrace = d / radius + waviness * 0.10;
        int floor = step * Math.clamp((int) ((terrace - 0.24) * tiers / 0.76 + 0.5), 0, tiers - 1);
        int roof = Math.min(height, (int) (height * (0.36 + 0.64 * Math.sqrt(dome))
            + 3 * waviness + 2 * noise(x, z, 4, 67) - 1));
        if (city.layout==CityPlan.Layout.CANYON) {
            // Two vertical quarry faces border an east-west ravine.
            floor=Math.abs(z)<=pool+2 ? 0 : city.deck;
        } else if (city.layout==CityPlan.Layout.TERRACES && d>pool+2) {
            int terraceLevel=Math.clamp((z+radius/4)/(radius/4),0,tiers-1);
            floor=Math.max(0,Math.min(roof-6,terraceLevel*step));
        } else if (city.layout==CityPlan.Layout.TWIN) {
            // Leave a natural rib between the two rooms. Carve a vaulted central
            // opening for the aqueduct and two narrower passages for the streets.
            int band=Math.abs(z-pool-3);
            if (band<=2) {
                int a=Math.abs(x);
                if (a<=5) roof=Math.min(roof,(tiers-1)*step+11-a);
                else if (Math.abs(a-city.ring)<=city.half+1) roof=Math.min(roof,city.deck+7);
                else return null;
            }
        }
        for (Disc pillar : pillars) {
            double gap = pillar.distance(x, z) - pillar.radius + waviness;
            if (gap < 0) return null;
            if (gap < 3) {
                floor += (int) ((3 - gap) * 1.5);
                roof -= (int) ((3 - gap) * 2);
            }
        }
        return roof - floor < 5 ? null : new Column(floor, roof);
    }
}
