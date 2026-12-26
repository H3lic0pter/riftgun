package dev.riftgun.scorched.worldgen.settlement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Each facade faces the ring. u runs along it, v points away from the plaza. */
public final class CityPlan {
    public enum Use { HOUSE, FARM, STORE, MASON, FORGE, MARKET, PRESS, MINE, HALL, SHRINE }
    public record Plot(int x, int z, int dx, int dz, Use use, int index) {
        public int x(int u, int v) { return x + u * dz + v * dx; }
        public int z(int u, int v) { return z - u * dx + v * dz; }
    }
    public final int ring, half, deck, homes, people;
    public final List<Plot> plots;
    public final boolean occupied;

    CityPlan(ChamberPlan p) {
        int size = p.size.ordinal();
        half = size == 2 ? 2 : 1;
        ring = Math.max(14, (int)(p.radius * .56));
        deck = Math.min((p.tiers - 1) * p.step, ring - half - p.pool - 3);
        occupied = p.state.ordinal() < 2;
        var rng = new Random(p.seed ^ 0x75534dL);
        var sites = new ArrayList<Plot>();
        for (int t = 7; t <= ring - 4; t += 8) {
            for (int side : new int[]{-1,1}) for (int sign : new int[]{-1,1}) {
                int edge = side * (ring + half + 1);
                sites.add(new Plot(edge, t*sign, side, 0, null, 0));
                sites.add(new Plot(t*sign, edge, 0, side, null, 0));
            }
        }
        Collections.shuffle(sites, rng);
        var uses = new ArrayList<>(List.of(Use.FARM, Use.STORE, Use.PRESS));
        if (size > 0) uses.addAll(List.of(Use.MASON, Use.FORGE, Use.MARKET, Use.MINE, Use.FARM));
        if (size == 2) uses.addAll(List.of(Use.HALL, Use.FARM, Use.MINE));
        if (size > 0 && sites.size() > uses.size() + (size == 1 ? 8 : 16)
                && rng.nextInt(size == 1 ? 10 : 2) == 0) uses.add(Use.SHRINE);
        int min = 4 << size;
        homes = Math.min(sites.size() - uses.size(), rng.nextInt(min, 2 * min + 1));
        int target = rng.nextInt(new int[]{6,12,30}[size], new int[]{13,26,61}[size]);
        people = !occupied ? 0 : p.state == ChamberPlan.State.DECLINING ? target / 3 : Math.min(homes*2-1, target);
        var result = new ArrayList<Plot>();
        for (int i = 0; i < homes + uses.size(); i++) {
            Plot a = sites.get(i);
            result.add(new Plot(a.x, a.z, a.dx, a.dz, i < homes ? Use.HOUSE : uses.get(i-homes), i));
        }
        plots = List.copyOf(result);
    }

    public boolean street(int x, int z) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        return r >= ring-half && r <= ring+half && (z < 0 || Math.abs(x) > 4);
    }

    boolean reserved(int x, int z, int margin) {
        int r = Math.max(Math.abs(x), Math.abs(z));
        return r >= ring-half-margin && r <= ring+half+7+margin;
    }
}
