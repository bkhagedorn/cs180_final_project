import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Grunt class
 * A basic walking enemy. A grunt spawns from either side of the level and walks
 * horizontally at a constant speed (leftward when it enters from the right edge,
 * rightward when it enters from the left edge), always on the ground (it never
 * uses the floating platforms). Its sprite is a two-frame vertical walk-cycle
 * sheet that art-faces left; rightward grunts are drawn mirrored so they appear
 * to walk in their direction of travel.
 * A grunt deals one point of damage to the player when the two first touch.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Grunt implements Sprite {

    // Milliseconds each walk frame stays on screen; matches the player's pace.
    private static final long WALK_FRAME_MS = 1000;

    // Horizontal speed in pixels/tick; always positive. The sign applied to it
    // each move() call is chosen by the grunt's facing direction.
    private static final double WALK_SPEED = 3;

    // True when the grunt walks toward the right (spawned on the left edge);
    // false when it walks toward the left (spawned on the right edge).
    private final boolean facingRight;
    // Width (pixels) of a single walk frame, used to mirror the collision
    // bounds when the sprite is drawn flipped for a right-facing grunt.
    private final int frameWidth;

    // Frames sliced from the vertical walk-cycle spritesheet
    private final BufferedImage[] walkFrames;
    // x y coordinate (top-left of the image box, in world coordinates)
    private double x;
    private double y;
    // Index of the currently displayed walk frame
    private int frameIndex = 0;
    // Timestamp (ns) of the last walk-frame advance
    private long lastFrameTime = 0;
    // Transparent padding along the bottom edge of the image (rows below the
    // lowest opaque pixel). Collision uses (height - bottomPadding) for feet.
    private final int bottomPadding;
    // Topmost, leftmost, and rightmost opaque rows/columns across ALL frames.
    private final int bodyTop;
    private final int bodyLeft;
    private final int bodyRight;
    // When true the grunt's walk-cycle animation is frozen (the timestop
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
     * Grunt constructor - reads the walk-cycle sheet, slices it into equal
     * frames, and places the grunt on the ground at the given world x.
     * groundY is the top edge of the ground strip; the grunt's visible feet
     * are anchored there so it walks along the ground, never on platforms.
     * This overload walks leftward (the original behavior) for callers that
     * do not care about facing.
     */
    public Grunt(double x, int groundY) {
        this(x, groundY, false);
    }

    /*
     * Grunt constructor with explicit facing. When facingRight is true the
     * grunt walks toward the right (spawned on the left edge of the viewport)
     * and its sprite is drawn mirrored so it appears to move in its direction
     * of travel; when false it walks leftward as before.
     */
    public Grunt(double x, int groundY, boolean facingRight) {
        BufferedImage sheet = loadImage("grunt.png");
        this.x = x;
        this.facingRight = facingRight;

        // The sheet stacks its frames vertically in two equal halves
        int frameHeight = sheet.getHeight() / 2;
        this.frameWidth = sheet.getWidth();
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

        // Anchor the feet (lowest opaque row) to the ground's top edge
        this.y = groundY - (frameHeight - this.bottomPadding);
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
     * Advances the grunt one tick along its facing direction and returns its
     * new x. Left-facing grunts move toward the left edge; right-facing grunts
     * move toward the right edge. The game loop uses the return value (and the
     * body-bounds getters) to test whether the grunt has walked off the level.
     *
     * speedMultiplier scales the walk distance this tick. The player's
     * slow-bubble ability passes 0.5 to halve the grunt's speed while it is
     * inside the bubble; the normal case passes 1.0 for full speed; timestop
     * passes 0 to freeze it in place.
     */
    public double move(double speedMultiplier) {
        if (this.facingRight) {
            this.x += WALK_SPEED * speedMultiplier;
        } else {
            this.x -= WALK_SPEED * speedMultiplier;
        }
        return this.x;
    }

    // True when this grunt walks toward the right (spawned on the left edge).
    public boolean isFacingRight() {
        return this.facingRight;
    }

    // Horizontal speed of the grunt, for the game loop
    public static double getWalkSpeed() {
        return WALK_SPEED;
    }

    // Freezes (true) or unfreezes (false) the grunt's walk-cycle animation. The
    // timestop ultimate sets this while active so the sprite stops in place.
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    /*
     * Overrides interface draw method
     * The grunt is always walking, so the two-frame walk cycle is cycled on a
     * time basis. The art faces left by default. For a right-facing grunt the
     * frame is drawn horizontally mirrored (about the center of the sprite box)
     * so it visually walks in its direction of travel. The mirror is done with
     * a temporary Graphics2D translate/scale so the sprite stays anchored at
     * (xx, yy) and other drawing state is untouched.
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
        if (this.facingRight) {
            Graphics2D gFlip = (Graphics2D) g.create();
            gFlip.translate(px + current.getWidth(), py);
            gFlip.scale(-1, 1);
            gFlip.drawImage(current, 0, 0,
                    current.getWidth(), current.getHeight(), null);
            gFlip.dispose();
        } else {
            g.drawImage(current, px, py,
                    current.getWidth(), current.getHeight(), null);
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

    // Method to set y value (required by the interface; ground-locking is
    // handled by the constructor, so this is only used for adjustments)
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
    // A right-facing grunt is drawn mirrored, so the opaque body shifts to the
    // opposite side of the sprite box; we remap the offsets to match the flip.
    public double getBodyLeftWorld() {
        int left = this.facingRight
                ? (this.frameWidth - 1 - this.bodyRight) : this.bodyLeft;
        return this.x + left;
    }

    // Rightmost x (in world coords) of the visible body, for collision checks.
    // Mirror-symmetric to getBodyLeftWorld for right-facing grunts.
    public double getBodyRightWorld() {
        int right = this.facingRight
                ? (this.frameWidth - 1 - this.bodyLeft) : this.bodyRight;
        return this.x + right;
    }
}
