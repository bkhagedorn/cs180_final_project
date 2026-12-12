import java.awt.*;

/**
 * Bullet class
 * A small, fast-moving Sprite fired by the player. A bullet travels in a
 * straight horizontal line (left or right) until the game loop removes it
 * once it leaves the level bounds.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Bullet implements Sprite {

    // Top-left corner position in world coordinates
    private double x;
    private double y;
    // Horizontal speed in pixels/tick; negative travels left, positive travels right
    private final double velocityX;
    // Pixel dimensions of the bullet rectangle
    private final int width;
    private final int height;
    // Fill color used to render the bullet
    private final Color color;

    /*
     * Bullet constructor - stores the spawn position, horizontal velocity,
     * size, and color of the bullet
     */
    public Bullet(double x, double y, double velocityX, int width, int height, Color color) {
        this.x = x;
        this.y = y;
        this.velocityX = velocityX;
        this.width = width;
        this.height = height;
        this.color = color;
    }

    /*
     * Overrides interface draw method
     * Fills a solid rectangle at the bullet's world position. The GamePanel
     * applies the camera translation, so the bullet scrolls with the level.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        g.setColor(color);
        g.fillRect((int) xx, (int) yy, this.width, this.height);
    }

    // Advance the bullet one tick along its horizontal path
    public void move() {
        this.x += this.velocityX;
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

    // Method to set x value (required by the interface)
    @Override
    public void setX(double x) {
        this.x = x;
    }

    // Method to set y value (required by the interface)
    @Override
    public void setY(double y) {
        this.y = y;
    }

    // Method to get the bullet's pixel height
    @Override
    public int getHeight() {
        return this.height;
    }

    // Method to get the bullet's pixel width
    @Override
    public int getWidth() {
        return this.width;
    }
}
