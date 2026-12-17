import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;

/** Package the full-resolution shelf illustrations without the PNG paper-grain overhead. */
class ShelfWalls {
    public static void main(String[] args) throws Exception {
        File dir = new File("app/src/main/res/drawable-nodpi");
        dir.mkdirs();
        for (String name : new String[]{"dusk", "fern", "honey"}) {
            var source = ImageIO.read(new File("art/studio/walls/" + name + ".png"));
            var rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
            var g = rgb.createGraphics();
            g.drawImage(source, 0, 0, null);
            g.dispose();
            var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            try (var stream = ImageIO.createImageOutputStream(new File(dir, "shelf_" + name + ".jpg"))) {
                writer.setOutput(stream);
                var options = writer.getDefaultWriteParam();
                options.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                options.setCompressionQuality(0.9f);
                writer.write(null, new javax.imageio.IIOImage(rgb, null, null), options);
            } finally {
                writer.dispose();
            }
        }
    }
}
