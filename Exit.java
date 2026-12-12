import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Exit class
 * A static, rectangular doorway sprite that marks the end of a level. The exit
 * is drawn as a black archway standing on the ground near the right edge of the
 * stage; when the player overlaps it, the stage is considered complete.
 *
 * <p>Like {@link Platform}, the exit is a non-moving sprite placed in world
 * coordinates and rendered by {@link GamePanel} through the same camera
 * translation, so it scrolls into view as the player advances right.</p>
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Exit implements Sprite {

    // Top-left corner position in world coordinates
    private double x;
    private double y;
    // Pixel dimensions of the doorway rectangle
    private final int width;
    private final int height;

    // Outer door-frame color (dark gray so the doorway reads against a black
    // background) and the inner opening color (pure black, the "exit" void).
    private static final Color FRAME_COLOR = new Color(40, 40, 40);
    private static final Color OPENING_COLOR = Color.BLACK;
    // Thickness of the visible frame border around the black opening.
    private static final int FRAME_THICKNESS = 8;
    // Horizontal corner radius giving the doorway its arched top.
    private static final int ARCH_RADIUS = 60;

    /*
     * Exit constructor - stores the world position and size of the doorway.
     */
    public Exit(double x, double y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /*
     * Overrides interface draw method.
     * Fills an arched doorway: a dark frame surrounding a pure-black opening.
     * The GamePanel applies the camera translation, so drawing in world
     * coordinates scrolls with the rest of the level.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int left = (int) xx;
        int top = (int) yy;

        // Outer frame: a rounded-top arch filled with the frame color.
        Shape outer = archShape(left, top, this.width, this.height, ARCH_RADIUS);
        g2.setColor(FRAME_COLOR);
        g2.fill(outer);

        // Inner opening: a smaller arch inset by the frame thickness, filled
        // black to read as the dark exit portal.
        Shape inner = archShape(
                left + FRAME_THICKNESS,
                top + FRAME_THICKNESS,
                this.width - FRAME_THICKNESS * 2,
                this.height - FRAME_THICKNESS,
                Math.max(0, ARCH_RADIUS - FRAME_THICKNESS));
        g2.setColor(OPENING_COLOR);
        g2.fill(inner);

        g2.dispose();
    }

    /*
     * Builds an arch (a rectangle with a rounded top): a full-width body with a
     * rounded cap on top, giving the doorway its arched silhouette.
     */
    private static Shape archShape(int left, int top, int w, int h, int arc) {
        Rectangle2D body = new Rectangle2D.Double(
                left, top + arc / 2.0, w, h - arc / 2.0);
        RoundRectangle2D cap = new RoundRectangle2D.Double(
                left, top, w, arc * 2, arc, arc);
        Area area = new Area(body);
        area.add(new Area(cap));
        return area;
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

    // Method to set x value (the exit is static, but required by the interface)
    @Override
    public void setX(double x) {
        this.x = x;
    }

    // Method to set y value (the exit is static, but required by the interface)
    @Override
    public void setY(double y) {
        this.y = y;
    }

    // Method to get the exit's pixel height (used for overlap collision)
    @Override
    public int getHeight() {
        return this.height;
    }

    // Method to get the exit's pixel width (used for overlap collision)
    @Override
    public int getWidth() {
        return this.width;
    }
}
