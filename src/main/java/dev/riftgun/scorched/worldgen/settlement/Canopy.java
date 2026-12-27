package dev.riftgun.scorched.worldgen.settlement;

/** Plant clusters share jittered centers across chunk boundaries. */
public final class Canopy {
    private Canopy() {}

    public static int length(ChamberPlan plan, int x, int z, int clearance) {
        if (clearance < 1) return 0;
        boolean dead = plan.state == ChamberPlan.State.DEAD;
        boolean wild = plan.state == ChamberPlan.State.ABANDONED;
        int scale = 9;
        int u = Math.floorDiv(x, scale), v = Math.floorDiv(z, scale);
        double distance = Math.hypot(x, z);
        double cover = dead ? 0.265 : wild ? 0.55 : 0.455 - 0.08 * distance / plan.radius;
        if (plan.city.declining) cover *= .80;
        if (!dead && distance <= plan.pool + 3) cover += 0.14;
        double strength = 0;
        for (int i = u - 1; i <= u + 1; i++) {
            for (int j = v - 1; j <= v + 1; j++) {
                double dx = x - scale * (i + 0.16 + 0.68 * plan.sample(i, j, 51));
                double dz = z - scale * (j + 0.16 + 0.68 * plan.sample(i, j, 52));
                double r = scale * cover * (0.82 + 0.36 * plan.sample(i, j, 53));
                strength = Math.max(strength, 1 - Math.sqrt(dx * dx + dz * dz) / r);
            }
        }
        if (strength == 0) return 0;
        int length = 2 + (int) (strength * 9 + plan.sample(x, z, 54) * 3);
        if (dead) {
            length = 3 + (int)(strength * 12 + plan.sample(x,z,55)*4);
            if (strength>.45 && plan.sample(x,z,56)<.19) length=clearance;
        }
        else if (wild) length *= 2;
        else if (strength > 0.65 && plan.sample(x, z, 55) < 0.18) length += 12;
        if (!dead && distance < plan.pool && plan.sample(x, z, 56) < 0.04) length = clearance;
        return Math.min(length, clearance);
    }
}
