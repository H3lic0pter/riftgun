import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Run from the repository root with java tools/ScorchedSunSprites.java. */
public final class ScorchedSunSprites {
    private static final int SIZE = 64;
    private static final int EDGE = 20;
    private static final int SIDE = SIZE - 2 * EDGE;

    private static int pixel(int x, int y, int phase) {
        int edge = Math.min(Math.min(x, y), Math.min(SIZE - 1 - x, SIZE - 1 - y)) - EDGE;
        if (edge >= 0) {
            // A square shadow enters from one side, then leaves through the opposite side.
            int covered = Math.min(phase, 8 - phase) * SIDE / 4;
            int offset = phase <= 4 ? x - EDGE : SIZE - 1 - EDGE - x;
            if (offset < covered) return 0xFF100D18;
            return switch (edge) {
                case 0 -> 0xFFFF992D;
                case 1 -> 0xFFFFB541;
                case 2, 3 -> 0xFFFFC956;
                default -> 0xFFFFDC7B;
            };
        }
        // Chebyshev distance preserves four crisp corners even in totality.
        int distance = -edge;
        if (phase == 4 && distance == 1) return 0xECFFCA78;
        double decay = phase == 4 ? 1.9 : 4.0;
        int alpha = (int) (180 * Math.exp((1 - distance) / decay));
        return (alpha << 24) | 0xFF983C;
    }

    private static void save(BufferedImage image, String version, String name) throws IOException {
        var path = Path.of("versions", version, "src/main/resources/assets/riftgun/textures/environment", name);
        Files.createDirectories(path.getParent());
        ImageIO.write(image, "png", path.toFile());
    }

    public static void main(String[] args) throws IOException {
        var atlas = new BufferedImage(SIZE * 4, SIZE * 2, BufferedImage.TYPE_INT_ARGB);
        for (int phase = 0; phase < 8; phase++) {
            var tile = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int color = pixel(x, y, phase);
                    tile.setRGB(x, y, color);
                    atlas.setRGB(phase % 4 * SIZE + x, phase / 4 * SIZE + y, color);
                }
            }
            save(tile, "26.1.2", "celestial/second_sun/" + phase + ".png");
        }
        save(atlas, "1.21.1", "second_sun.png");
    }
}
