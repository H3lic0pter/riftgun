import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Procedural 16px inlays and transparent clothing overlays on the villager UV layout. */
class StoneCitySprites {
    static BufferedImage pixels;
    static void rect(int x,int y,int w,int h,int color) {
        for(int j=y;j<y+h;j++) for(int i=x;i<x+w;i++)
            pixels.setRGB(i,j,0xff000000 | color-0x010101*((i*37+j*19+i*j)%12));
    }
    static void save(String name) throws Exception {
        Path path=Path.of("src/main/resources/assets/riftgun/textures/"+name+".png");
        Files.createDirectories(path.getParent());
        ImageIO.write(pixels,"png",path.toFile());
    }
    // BabyVillagerModel has a separate UV layout. Keep the face and wide hat rim clear.
    static void baby() throws Exception {
        pixels=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        int linen=0xeadabd, shade=0xcbb89b, band=0xa35435;
        rect(0,18,14,5,shade);
        rect(16,24,14,6,linen);
        rect(16,28,14,1,0x84452e);
        rect(20,28,1,1,0xe8af45);
        rect(16,29,14,1,shade);
        for (int x:new int[]{16,36}) {
            rect(x+2,15,2,2,linen);
            rect(x,17,8,3,linen);
            rect(x,20,8,1,band);
        }
        rect(0,25,16,1,shade);
        rect(0,27,16,1,0x644333);
        rect(7,30,8,7,0xd9b47c);
        rect(0,37,30,2,0xd0a16b);
        rect(0,39,30,1,band);
        rect(7,38,8,1,0xedcb94);
        rect(0,40,5,1,0xb77549);
        rect(16,40,14,1,0xb77549);
        rect(24,41,3,3,band);
        rect(25,43,3,2,0xd0a16b);
        save("entity/villager/baby/scorched");
    }

    public static void main(String[] args) throws Exception {
        if (args.length==1 && args[0].equals("baby")) { baby(); return; }
        // Workstation art is maintained by scorched-workstations.mjs.
        pixels=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        for(int x:new int[]{0,16}) {
            rect(x,28,x==0?16:24,12,0xded1b6);
            rect(x,35,x==0?16:24,3,0x53474a);
        }
        rect(0,44,24,18,0xcebfaa);
        rect(0,52,24,3,0x584845);
        rect(0,60,24,2,0xa75638);
        rect(9,52,3,3,0xe8af45);
        rect(40,20,24,12,0xcbbb9e);
        rect(40,27,24,2,0x944c39);
        rect(32,8,32,3,0xc38449);
        save("entity/villager/type/scorched");
        baby();
        String[] jobs={"berry_grower","juicer","miner"};
        for(int i=0;i<3;i++) {
            pixels=new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
            int c=new int[]{0x748345,0xad5432,0x5b6269}[i];
            rect(32,8,32,4,c);
            rect(7,45,6,7,c);
            rect(7,55,6,5,c);
            rect(9,47,2,2,0xffbe41);
            save("entity/villager/profession/"+jobs[i]);
        }
    }
}
