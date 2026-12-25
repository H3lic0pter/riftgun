import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/** Run java tools/AcidSprites.java <directory containing both lava PNGs and their .mcmeta files>. */
class AcidSprites {
    private static final Path OUTPUT = Path.of("src/main/resources/assets/riftgun/textures/block");
    // Fixed luminance stops across both animations. Per-frame normalization would cause flicker.
    private static final int[] STOPS = {80, 92, 100, 108, 125, 140, 229};
    private static final int[] PALETTE = {
        0x319B22, 0x47B126, 0x58C628, 0x68D928, 0x7DE736, 0x9AF444, 0xC1FF58
    };

    static int recolor(int pixel) {
        int r = pixel >>> 16 & 255, g = pixel >>> 8 & 255, b = pixel & 255;
        int gray = (2126 * r + 7152 * g + 722 * b + 5000) / 10000;
        int hi = 1;
        while (hi < STOPS.length - 1 && gray > STOPS[hi]) hi++;
        int lo = hi - 1;
        double t = Math.clamp((gray - STOPS[lo]) / (double) (STOPS[hi] - STOPS[lo]), 0, 1);
        int result = pixel & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = PALETTE[lo] >>> shift & 255;
            int z = PALETTE[hi] >>> shift & 255;
            result |= (int) Math.round(a + t * (z - a)) << shift;
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Pass the directory containing the lava sprites");
        Path source = Path.of(args[0]);
        for (String kind : new String[]{"still", "flow"}) {
            String file = "lava_" + kind + ".png";
            if (!Files.isRegularFile(source.resolve(file)) || !Files.isRegularFile(source.resolve(file + ".mcmeta"))) {
                throw new IllegalArgumentException("Missing " + file + " or its animation metadata");
            }
        }
        for (String kind : new String[]{"still", "flow"}) {
            String file = "lava_" + kind + ".png";
            String target = "acid_" + kind + ".png";
            var input = ImageIO.read(source.resolve(file).toFile());
            var output = new BufferedImage(input.getWidth(), input.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < input.getHeight(); y++) {
                for (int x = 0; x < input.getWidth(); x++) {
                    output.setRGB(x, y, recolor(input.getRGB(x, y)));
                }
            }
            ImageIO.write(output, "png", OUTPUT.resolve(target).toFile());
            Files.copy(source.resolve(file + ".mcmeta"), OUTPUT.resolve(target + ".mcmeta"),
                StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
