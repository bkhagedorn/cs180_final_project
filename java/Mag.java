import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Mag class
 * A platform-patrolling enemy. A mag spawns on a floating platform and walks
 * back and forth along its top surface, turning around when it reaches an
 * edge. It takes three bullet hits to defeat. Like the grunt, a mag deals one
 * point of damage to the player on first contact.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Mag implements Sprite {

    // Milliseconds each walk frame stays on screen; matches the other enemies.
    private static final long WALK_FRAME_MS = 1000;

    // Horizontal speed in pixels/tick along the platform
    private static final double WALK_SPEED = 2;

    // Bullet hits required to defeat a mag
    private static final int MAX_HEALTH = 3;

    // Frames sliced from the vertical walk-cycle spritesheet
    private final BufferedImage[] walkFrames;
    // x y coordinate (top-left of the image box, in world coordinates)
    private double x;
    private double y;
    // Index of the currently displayed walk frame
    private int frameIndex = 0;
    // Timestamp (ns) of the last walk-frame advance
    private long lastFrameTime = 0;
    // The platform this mag patrols; its top edge is the mag's walking surface
    private final Platform platform;
    // Transparent padding along the bottom edge of the image
    private final int bottomPadding;
    // Topmost, leftmost, and rightmost opaque rows/columns across ALL frames
    private final int bodyTop;
    private final int bodyLeft;
    private final int bodyRight;
    // Patrol direction: +1 walks right, -1 walks left
    private int direction = 1;
    // Horizontal facing: false = facing right (the default), true = facing left
    private boolean facingLeft = false;
    // Remaining hits the mag can take before being defeated
    private int health = MAX_HEALTH;
    // When true the mag's walk-cycle animation is frozen (the timestop
    // ultimate). The game loop also stops advancing its position while paused.
    private boolean paused = false;

    /*
     * Reads an image file and returns it, exiting loudly if the file is missing
     */
    private static BufferedImage loadImage(String filename) {
        try {
            return ImageIO.read(new File(filename));
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /*
     * Mag constructor - reads the walk-cycle sheet, slices it into equal
     * frames, and places the mag at the center of the given platform. The
     * mag's visible feet are anchored to the platform's top edge.
     */
    public Mag(Platform platform) {
        this.platform = platform;

        BufferedImage sheet = loadImage("mag.png");

        // The sheet stacks its frames vertically in two equal halves
        int frameHeight = sheet.getHeight() / 2;
        this.walkFrames = new BufferedImage[2];
        for (int i = 0; i < 2; i++) {
            this.walkFrames[i] = sheet.getSubimage(0, i * frameHeight,
                    sheet.getWidth(), frameHeight);
        }

        // Compute the visible body's bounding box across every frame so
        // collision code uses the opaque extent, not the full image box.
        // box[0]=minLeft, box[1]=maxRight, box[2]=minTop, box[3]=lowestOpaqueRow.
        int[] box = { walkFrames[0].getWidth(), -1, walkFrames[0].getHeight(), -1 };
        for (BufferedImage f : walkFrames) {
            computeBounds(f, box);
        }
        this.bottomPadding = frameHeight - 1 - box[3];
        this.bodyTop = box[2];
        this.bodyLeft = box[0];
        this.bodyRight = box[1];

        // Spawn at the platform's horizontal center, feet on the top edge
        this.x = platform.getX() + (platform.getWidth() - this.walkFrames[0].getWidth()) / 2.0;
        this.y = platform.getY() - (frameHeight - this.bottomPadding);
    }

    /*
     * Scans a single frame for its opaque pixels and tightens the running
     * bounding box passed by reference as an int[]:
     * [0]=minLeft, [1]=maxRight, [2]=minTop, [3]=lowestOpaqueRow.
     */
    private static void computeBounds(BufferedImage img, int[] box) {
        if (img == null) {
            return;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                    if (x < box[0]) box[0] = x;
                    if (x > box[1]) box[1] = x;
                    if (y < box[2]) box[2] = y;
                    if (y > box[3]) box[3] = y;
                }
            }
        }
    }

    /*
     * Advances the mag one tick along its platform. When the visible body
     * reaches either edge of the platform, the mag flips direction (and
     * facing) and walks back the other way.
     *
     * speedMultiplier scales the walk distance this tick. The player's
     * slow-bubble ability passes 0.5 to halve the mag's speed while it is
     * inside the bubble; the normal case passes 1.0 for full speed.
     */
    public void move(double speedMultiplier) {
        double nextX = this.x + WALK_SPEED * speedMultiplier * this.direction;

        // Would the body cross a platform edge? If so, clamp to the edge and
        // turn around.
        double platLeft = this.platform.getX();
        double platRight = this.platform.getX() + this.platform.getWidth();
        if (this.direction > 0
                && nextX + bodyRight >= platRight) {
            this.x = platRight - bodyRight;
            this.direction = -1;
            this.facingLeft = true;
        } else if (this.direction < 0
                && nextX + bodyLeft <= platLeft) {
            this.x = platLeft - bodyLeft;
            this.direction = 1;
            this.facingLeft = false;
        } else {
            this.x = nextX;
        }
    }

    // Horizontal speed of the mag, for the game loop
    public static double getWalkSpeed() {
        return WALK_SPEED;
    }

    // Freezes (true) or unfreezes (false) the mag's walk-cycle animation. The
    // timestop ultimate sets this while active so the sprite stops in place.
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    /*
     * Applies one bullet hit to the mag and returns true if the hit defeats
     * it (health reached 0), false if it survives.
     */
    public boolean hit() {
        this.health--;
        return this.health <= 0;
    }

    /*
     * Overrides interface draw method
     * The mag is always walking, so the two-frame walk cycle is cycled on a
     * time basis. When the mag faces left the frame is mirrored horizontally.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        // Advance the walk cycle only after WALK_FRAME_MS real time has elapsed.
        // While paused (timestop), the animation is frozen on the current frame.
        long now = System.nanoTime();
        if (!this.paused) {
            if (this.lastFrameTime == 0) {
                this.lastFrameTime = now;
            }
            if (now - this.lastFrameTime >= WALK_FRAME_MS * 1_000_000L) {
                this.lastFrameTime = now;
                this.frameIndex = (this.frameIndex + 1) % this.walkFrames.length;
            }
        }

        BufferedImage current = this.walkFrames[this.frameIndex];
        int px = (int) xx;
        int py = (int) yy;

        if (this.facingLeft) {
            Graphics2D flipped = (Graphics2D) g.create();
            AffineTransform at =
                    AffineTransform.getTranslateInstance(px + current.getWidth(), py);
            at.scale(-1, 1);
            flipped.drawImage(current, at, null);
            flipped.dispose();
        } else {
            g.drawImage(current, px, py, current.getWidth(), current.getHeight(), null);
        }

        // Keep the stored position in sync with what was drawn
        this.x = xx;
        this.y = yy;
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

    // Method to set y value (required by the interface; the platform anchor
    // is set by the constructor)
    @Override
    public void setY(double y) {
        this.y = y;
    }

    // Method to get the sprite's pixel height (full image box)
    @Override
    public int getHeight() {
        return this.walkFrames[0] != null ? this.walkFrames[0].getHeight() : 0;
    }

    // Method to get the sprite's pixel width
    @Override
    public int getWidth() {
        return this.walkFrames[0] != null ? this.walkFrames[0].getWidth() : 0;
    }

    // Returns how many rows of transparent padding sit below the visible art.
    public int getBottomPadding() {
        return this.bottomPadding;
    }

    // Topmost y (in world coords) of the visible body, for collision checks.
    public double getBodyTopWorld() {
        return this.y + bodyTop;
    }

    // Bottommost y (in world coords) of the visible body, for collision checks.
    public double getBodyBottomWorld() {
        return this.y + (getHeight() - 1 - bottomPadding);
    }

    // Leftmost x (in world coords) of the visible body, for collision checks.
    public double getBodyLeftWorld() {
        return this.x + bodyLeft;
    }

    // Rightmost x (in world coords) of the visible body, for collision checks.
    public double getBodyRightWorld() {
        return this.x + bodyRight;
    }
}
