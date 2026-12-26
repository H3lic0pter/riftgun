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
    public static void main(String[] args) throws Exception {
        String[] names={"stone_cabinet","berry_table","juice_press","ore_sorter"};
        for(int i=0;i<4;i++) {
            pixels=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
            int accent=new int[]{0xe3bd67,0xa4c05d,0xffb936,0xc47752}[i];
            rect(0,0,16,16,0x514f54);
            rect(0,0,16,2,0xb7b2a6);
            rect(0,14,16,2,0x807b7a);
            rect(1,2,2,12,0x999592);
            rect(13,2,2,12,0x999592);
            if(i==0) for(int y:new int[]{3,9}) {
                rect(4,y,8,4,0x878482);
                rect(7,y+1,2,1,accent);
            }
            if(i==1) for(int n=0;n<3;n++) {
                rect(5+2*n,2,1,4+2*n,accent);
                rect(5+2*n,6+2*n,2,2,0xffbc32);
            }
            if(i==2) {
                rect(7,2,2,5,0xb2a79c);
                rect(4,6,8,2,0x999592);
                rect(5,10,6,2,accent);
                rect(7,8,2,2,accent);
            }
            if(i==3) for(int j=0;j<3;j++) for(int x=0;x<3;x++)
                rect(4+x*3,4+j*3,2,2,(j+x)%2==0 ? accent : 0xbfb6a4);
            save("block/"+names[i]);
        }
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
        save("entity/villager/baby/scorched");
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
