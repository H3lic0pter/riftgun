import dev.riftgun.scorched.worldgen.settlement.ChamberPlan;
import dev.riftgun.scorched.worldgen.settlement.CityPlan;
import dev.riftgun.scorched.worldgen.settlement.Network;
import java.nio.file.Files;
import java.nio.file.Path;

/** Writes an overhead plan from the actual generator, without Minecraft or a running server. */
class CityMap {
    public static void main(String[] args) throws Exception {
        long seed=345903;
        var point=Network.candidate(seed,2,0,Network.CITY_SPACING,Network.CITY_SEPARATION,Network.CITY_SALT);
        var p=new ChamberPlan(new Network(seed).layout(point));
        var city=p.city;
        var svg=new StringBuilder("<svg xmlns='http://www.w3.org/2000/svg' viewBox='-51 -52 102 104'>");
        svg.append("<rect x='-51' y='-52' width='102' height='104' fill='#131820'/>");
        String[] terrain={"#535950","#404948","#303c40","#2e383a","#263336"};
        for(int z=-p.radius;z<=p.radius;z++) for(int x=-p.radius;x<=p.radius;x++) {
            var col=p.column(x,z);
            int a=Math.abs(x);
            String color=col==null?null:terrain[Math.min(4,col.floor()/p.step)];
            if(city.street(x,z) || a<=city.half && z< -p.pool && z>=-city.ring-5) color="#ccc2aa";
            if(Math.hypot(x,z)<=p.pool || z==0 && a<=p.radius*.34 || a<=1 && z>0 && z<=city.ring) color="#f7b549";
            if(color!=null) svg.append("<path fill='"+color+"' d='M"+x+" "+z+"h1v1h-1z'/>");
        }
        String[] label={"居","农","仓","匠","炉","市","榨","矿","厅","殿"};
        for(var a:city.plots) {
            int x=a.x(0,3),z=a.z(0,3);
            String color=a.use()==CityPlan.Use.HOUSE?"#857871":a.use()==CityPlan.Use.FARM?"#719759":"#ac5b39";
            svg.append("<rect x='"+(x-3)+"' y='"+(z-3)+"' width='7' height='7' rx='.65' fill='"+color+"'><title>"
                +a.use()+" · "+(point.x()+x)+", "+(point.z()+z)+"</title></rect>");
            svg.append("<text text-anchor='middle' fill='white' font-size='3' x='"+(x+.5)+"' y='"+(z+1.5)+"'>"
                +label[a.use().ordinal()]+"</text>");
            svg.append("<rect x='"+a.x()+"' y='"+a.z()+"' width='1' height='1' fill='#fff4cd'/>");
        }
        svg.append("<text fill='#ffcc73' x='.5' y='"+(-city.ring-5)+"' font-size='3' text-anchor='middle'>入口 ↓</text>");
        svg.append("<text fill='#eee5d3' x='-47' y='-46' font-size='3.1'>灼境  /  繁荣聚落</text>");
        svg.append("<text fill='#eee5d3' x='-47' y='49' font-size='2.5'>345903    ·    X "+point.x()+"    Z "+point.z()
            +"    ·    "+city.homes+" 户    "+city.people+" 人    ·    北 ↑</text></svg>");
        Files.writeString(Path.of(args[0]),svg);
    }
}
