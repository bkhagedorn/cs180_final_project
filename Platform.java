import java.awt.*;

/**
 * Platform class
 * A static, rectangular Sprite that the player can land on and jump from.
 * Platforms are one-way surfaces: the player collides with the top edge
 * while falling but can pass through from below or by walking off the sides.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Platform implements Sprite {

    // Top-left corner position in world coordinates
    private double x;
    private double y;
    // Pixel dimensions of the platform rectangle
    private final int width;
    private final int height;
    // Fill color used to render the platform
    private final Color color;

    /*
     * Platform constructor - stores the world position, size, and color of
     * the platform rectangle
     */
    public Platform(double x, double y, int width, int height, Color color) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = color;
    }

    /*
     * Overrides interface draw method
     * Fills a solid rectangle at the platform's world position. The GamePanel
     * applies the camera translation, so drawing in world coordinates scrolls
     * with the rest of the level.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        g.setColor(color);
        g.fillRect((int) xx, (int) yy, this.width, this.height);
        // Draw a thin lighter top edge so the landing surface is easy to see
        g.setColor(color.brighter());
        g.fillRect((int) xx, (int) yy, this.width, 4);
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

    // Method to set x value (platforms are static, but required by the interface)
    @Override
    public void setX(double x) {
        this.x = x;
    }

    // Method to set y value (platforms are static, but required by the interface)
    @Override
    public void setY(double y) {
        this.y = y;
    }

    // Method to get the platform's pixel height (used for vertical collision)
    @Override
    public int getHeight() {
        return this.height;
    }

    // Method to get the platform's pixel width (used for horizontal overlap)
    @Override
    public int getWidth() {
        return this.width;
    }
}
