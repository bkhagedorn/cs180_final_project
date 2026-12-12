import java.awt.*;
import java.awt.geom.GeneralPath;

/**
 * Spike class
 * A static, triangular ground hazard that damages the player on contact.
 * Spikes are placed along the top edge of the ground strip and are only built
 * into the third stage (see {@link Stage}). The sprite is a cluster of
 * upward-pointing metal triangles rising from the ground.
 *
 * <p>Like {@link Platform} and {@link Exit}, a spike is a non-moving sprite
 * placed in world coordinates and rendered by {@link GamePanel} through the
 * same camera translation, so it scrolls into view as the player advances.
 * Unlike a platform, it is lethal: overlapping its triangular body during a
 * movement tick costs the player one hit.</p>
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Spike implements Sprite {

    // Top-left corner of the spike's bounding box in world coordinates
    private double x;
    private double y;
    // Pixel dimensions of the bounding box the triangles are drawn within
    private final int width;
    private final int height;

    // Number of individual teeth drawn across the spike's width. A wider base
    // spreads more teeth so the hazard reads as a row of points.
    private static final int TOOTH_COUNT = 3;

    // Body color of the metal teeth and the darker outline used to make them
    // readable against the green ground strip.
    private static final Color SPIKE_COLOR = new Color(180, 184, 192);
    private static final Color SPIKE_OUTLINE = new Color(70, 72, 78);
    // Darker shadow color on each tooth's left flank for a little depth.
    private static final Color SPIKE_SHADOW = new Color(120, 124, 132);

    /*
     * Spike constructor - stores the world position (the bounding box's
     * top-left) and size. The base of the triangles sits on the box's bottom
     * edge (the ground's top), with the tips reaching up to the top edge.
     */
    public Spike(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /*
     * Overrides interface draw method.
     * Draws a row of {@link #TOOTH_COUNT} upward-pointing triangles filling the
     * bounding box, so the base of every tooth sits on the box's bottom edge
     * (the ground) and its tip reaches the top. The GamePanel applies the camera
     * translation, so drawing in world coordinates scrolls with the level.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int left = (int) xx;
        int top = (int) yy;
        int bottom = top + this.height;

        // Width of a single tooth's base.
        int toothW = this.width / TOOTH_COUNT;

        for (int i = 0; i < TOOTH_COUNT; i++) {
            int toothLeft = left + i * toothW;
            int tipX = toothLeft + toothW / 2;

            GeneralPath tooth = new GeneralPath();
            tooth.moveTo(toothLeft, bottom);
            tooth.lineTo(tipX, top);
            tooth.lineTo(toothLeft + toothW, bottom);
            tooth.closePath();

            g2.setColor(SPIKE_COLOR);
            g2.fill(tooth);
            // Shade the left half of each tooth for a bit of metallic depth.
            GeneralPath shadow = new GeneralPath();
            shadow.moveTo(toothLeft, bottom);
            shadow.lineTo(tipX, top);
            shadow.lineTo(tipX, bottom);
            shadow.closePath();
            g2.setColor(SPIKE_SHADOW);
            g2.fill(shadow);
            g2.setColor(SPIKE_OUTLINE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(tooth);
        }

        g2.dispose();
    }

    // Method to get x value for draw
    @Override
    public double getX() {
        return this.x;
    }

    // Method to get y value for draw
    @Override
    public double getY() {
        return this.y;
    }

    // Method to set x value (spikes are static, but required by the interface)
    @Override
    public void setX(double x) {
        this.x = x;
    }

    // Method to set y value (spikes are static, but required by the interface)
    @Override
    public void setY(double y) {
        this.y = y;
    }

    // Method to get the spike's pixel height (used for vertical collision)
    @Override
    public int getHeight() {
        return this.height;
    }

    // Method to get the spike's pixel width (used for horizontal overlap)
    @Override
    public int getWidth() {
        return this.width;
    }
}
