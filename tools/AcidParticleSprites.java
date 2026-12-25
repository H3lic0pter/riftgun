import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Regenerate only the bubble. The drop texture is hand-edited. Run from the repository root. */
class AcidParticleSprites {
    public static void main(String[] args) throws Exception {
        File directory = new File("src/main/resources/assets/riftgun/textures/particle");
        directory.mkdirs();
        var bubble = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double u = (x - 7.5) / 8, v = (y - 7.5) / 8;
            double radius = Math.hypot(u, v);
            double glint = Math.hypot(u + 0.4, v + 0.45);
            double alpha = glint < 0.2 ? 1 : radius < 0.68 ? 0.15
                : radius < 0.87 ? 0.75 - v * 0.25 : 0;
            int opacity = Math.clamp(Math.round(255 * alpha), 0, 255);
            bubble.setRGB(x, y, opacity << 24 | 0xFFFFFF);
        }
        ImageIO.write(bubble, "png", new File(directory, "acid_bubble.png"));
    }
}
