import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

// Run from the repository root with java tools/StudioAssets.java to pack the art/studio atlases.
class StudioAssets {
    static final File RES = new File("app/src/main/resources");
    static final String[] CLASSICS = "plant candles crystal hourglass globe bookend teapot potions owl dragon lamp cactus skull terrarium".split(" ");
    static final String[] ORNAMENTS = "vixen teacat reader wizard cottage armillary gramophone phone crescent ship typewriter snowball orchid bust copper rubies".split(" ");
    static final String[] VIEWS = {"castle", "beacon", "grove", "alpine"};
    static final String[] HOURS = {"dawn", "day", "dusk", "night"};

    static BufferedImage scale(BufferedImage source, int w, int h) {
        var image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        g.drawImage(source.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        g.dispose();
        return image;
    }
    static void pack(BufferedImage img, String name) throws IOException {
        ImageIO.write(img, "png", new File(RES, name + "@2x.png"));
        ImageIO.write(scale(img, img.getWidth()/2, img.getHeight()/2), "png", new File(RES, name + ".png"));
    }
    static void ornaments(String file, String[] names, int[] xs, int[] ys, boolean tight) throws IOException {
        var sheet = ImageIO.read(new File("art/studio", file));
        if (xs[4] != sheet.getWidth() || ys[4] != sheet.getHeight() || !sheet.getColorModel().hasAlpha())
            throw new IOException("Unexpected atlas size or missing transparency in " + file);
        for (int i=0; i<names.length; i++) {
            int row = i/4, col = i%4;
            int x = xs[col], y = ys[row];
            var tile = sheet.getSubimage(x,y,xs[col+1]-x,ys[row+1]-y);
            var bounds = new Rectangle(-1,-1);
            for (int u=0;u<tile.getWidth();u++) for(int v=0;v<tile.getHeight();v++)
                if ((tile.getRGB(u,v) >>> 24) > 90) bounds.add(u,v);
            if (bounds.isEmpty() || bounds.x == 0 || bounds.y == 0 ||
                    bounds.x + bounds.width >= tile.getWidth()-1 || bounds.y + bounds.height >= tile.getHeight()-1)
                throw new IOException("Empty or clipped ornament " + names[i]);
            var cut = tile.getSubimage(bounds.x,bounds.y,bounds.width+1,bounds.height+1);
            // The original fourteen slots have different aspect ratios. Keep the image tight
            // so that Compose can fit each to its original space without repacking the books.
            double factor = Math.min((tight ? 156.0 : 120.0)/cut.getWidth(), (tight ? 216.0 : 164.0)/cut.getHeight());
            int w = (int)Math.round(cut.getWidth()*factor), h = (int)Math.round(cut.getHeight()*factor);
            var card = new BufferedImage(tight ? w + w%2 : 120, tight ? h + h%2 : 164, BufferedImage.TYPE_INT_ARGB);
            var g = card.createGraphics();
            g.drawImage(scale(cut,w,h),(card.getWidth()-w)/2,card.getHeight()-h,null);
            g.dispose();
            pack(card, "shelf/"+names[i]);
        }
    }

    public static void main(String[] args) throws Exception {
        ornaments("classics.png", CLASSICS, new int[]{0,313,627,941,1254}, new int[]{0,313,627,941,1254}, true);
        ornaments("orn.png", ORNAMENTS, new int[]{0,309,628,935,1254}, new int[]{0,311,623,921,1254}, false);
        var views = ImageIO.read(new File("art/studio/views.png"));
        int side = views.getWidth();
        for (int r=0;r<4;r++) for (int c=0;c<4;c++) {
            var tile = views.getSubimage(c*side/4+3,r*side/4+3,side/4-6,side/4-6);
            var frame = ImageIO.read(new File(RES, "room/window_moon_"+(c==3?"night":"day")+"@2x.png"));
            var g = frame.createGraphics();
            g.drawImage(scale(tile,52,54),20,33,null);
            g.dispose();
            pack(frame, "room/window_"+VIEWS[r]+"_"+HOURS[c]);
        }
    }
}