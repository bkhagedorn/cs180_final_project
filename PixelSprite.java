import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * PixelSprite class
 * A sprite class that reads an idle spritesheet and a movement spritesheet.
 * The idle image is a single frame shown while the player is standing still;
 * the movement image stacks its frames vertically and is cycled through while
 * the player is moving.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class PixelSprite implements Sprite {

    // Milliseconds each movement frame stays on screen; larger = slower.
    // Time-based so the speed is independent of how often draw() is called.
    private static final long MOVE_FRAME_MS = 1000;

    // Single frame shown while the player is not moving
    private final BufferedImage idleFrame;
    // Frames sliced from the vertical movement spritesheet (two-frame walk cycle)
    private final BufferedImage[] moveFrames;
    // x y coordinate
    private double x;
    private double y;
    // Index of the currently displayed movement frame
    private int frameIndex = 0;
    // Timestamp (ns) of the last walk-frame advance
    private long lastFrameTime = 0;
    // Position from the previous draw, used to detect movement
    private double lastX;
    private double lastY;
    // Horizontal facing: false = facing right (the default), true = facing left.
    // Set by the movement logic when a horizontal movement key is pressed.
    private boolean facingLeft = false;
    // Transparent padding along the bottom edge of the image (rows below the
    // lowest opaque pixel). Collision uses (height - bottomPadding) for feet.
    private final int bottomPadding;
    // Leftmost and rightmost opaque columns across ALL frames (idle + move).
    // Define the visible body's horizontal extent for collision overlap checks.
    private final int bodyLeft;
    private final int bodyRight;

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
     * PixelSprite constructor - takes the idle and movement image filenames,
     * reads the image files, slices the movement sheet into equal-height frames,
     * and stores the starting x and y values
     */
    public PixelSprite(String idleFilename, String moveFilename, int x, int y) {
        this.x = x;
        this.y = y;
        this.lastX = x;
        this.lastY = y;

        this.idleFrame = loadImage(idleFilename);
        BufferedImage moveSheet = loadImage(moveFilename);

        // The movement sheet stacks its frames vertically, so slice it into
        // strips the same height as one idle frame (one strip per frame).
        int frameHeight = idleFrame.getHeight();
        int frameCount = moveSheet.getHeight() / frameHeight;
        this.moveFrames = new BufferedImage[frameCount];
        for (int i = 0; i < frameCount; i++) {
            this.moveFrames[i] = moveSheet.getSubimage(0, i * frameHeight,
                    moveSheet.getWidth(), frameHeight);
        }

        // Compute the visible body's bounding box across the idle frame and
        // every movement frame. The art has transparent padding around it, so
        // collision code must use the opaque extent, not the full image box.
        // box[0]=minLeft, box[1]=maxRight, box[2]=lowestOpaqueRow.
        int[] box = { idleFrame.getWidth(), -1, -1 };
        computeBounds(idleFrame, box);
        for (BufferedImage f : moveFrames) {
            computeBounds(f, box);
        }
        this.bottomPadding = idleFrame.getHeight() - 1 - box[2];
        this.bodyLeft = box[0];
        this.bodyRight = box[1];
    }

    /*
     * Scans a single frame for its opaque pixels and tightens the running
     * bounding box (minLeft, maxRight, lowestOpaqueRow) passed by reference as
     * an int[]: [0]=minLeft, [1]=maxRight, [2]=lowestOpaqueRow.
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
                    if (y > box[2]) box[2] = y;
                }
            }
        }
    }

    /*
     * Overrides interface draw method
     * Plays the two-frame movement animation whenever the position changed
     * since the last draw, and the single-frame idle animation otherwise.
     */
    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        // A changed position between draws means the player is moving
        boolean moving = (xx != lastX) || (yy != lastY);

        BufferedImage current;
        if (moving) {
            // Advance the walk cycle only after MOVE_FRAME_MS real time has elapsed
            long now = System.nanoTime();
            if (this.lastFrameTime == 0) {
                this.lastFrameTime = now;
            }
            if (now - this.lastFrameTime >= MOVE_FRAME_MS * 1_000_000L) {
                this.lastFrameTime = now;
                this.frameIndex = (this.frameIndex + 1) % this.moveFrames.length;
            }
            current = this.moveFrames[this.frameIndex];
        } else {
            // Standing still: show the idle frame and rewind the walk cycle
            current = this.idleFrame;
            this.frameIndex = 0;
            this.lastFrameTime = 0;
        }

        // Convert to int for draw image
        int px = (int) xx;
        int py = (int) yy;

        // Draw the active frame at the x/y location at its native size. When the
        // player is facing left, mirror the frame horizontally so the default
        // right-facing art appears to look the other way.
        if (facingLeft) {
            Graphics2D flipped = (Graphics2D) g.create();
            AffineTransform at =
                    AffineTransform.getTranslateInstance(px + current.getWidth(), py);
            at.scale(-1, 1);
            flipped.drawImage(current, at, null);
            flipped.dispose();
        } else {
            g.drawImage(current, px, py, current.getWidth(), current.getHeight(), null);
        }

        // Update remembered position for the next draw
        this.x = xx;
        this.y = yy;
        this.lastX = xx;
        this.lastY = yy;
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

    // Method to set x value so the sprite can be moved (e.g. by a KeyListener)
    @Override
    public void setX(double x) {
        this.x = x;
    }

    // Method to set y value so the sprite can be moved (e.g. by a KeyListener)
    @Override
    public void setY(double y) {
        this.y = y;
    }

    // Method to get the sprite's pixel height (used for bottom-boundary collision)
    @Override
    public int getHeight() {
        return this.idleFrame != null ? this.idleFrame.getHeight() : 0;
    }

    // Method to get the sprite's pixel width (used for horizontal collision)
    @Override
    public int getWidth() {
        return this.idleFrame != null ? this.idleFrame.getWidth() : 0;
    }

    // Returns how many rows of transparent padding sit below the visible art.
    // The collision code subtracts this from the image box to get the y of the
    // sprite's actual feet.
    public int getBottomPadding() {
        return this.bottomPadding;
    }

    // Leftmost x (in world coords) of the visible body, accounting for facing.
    // The opaque pixels live in image columns [bodyLeft, bodyRight]; when facing
    // left the art is mirrored, so those columns map to [width-1-bodyRight,
    // width-1-bodyLeft]. The collision code uses this for overlap checks so the
    // transparent padding no longer counts as "touching" a platform edge.
    public double getBodyLeftWorld() {
        int w = getWidth();
        int col = facingLeft ? (w - 1 - bodyRight) : bodyLeft;
        return this.x + col;
    }

    // Rightmost x (in world coords) of the visible body, accounting for facing.
    public double getBodyRightWorld() {
        int w = getWidth();
        int col = facingLeft ? (w - 1 - bodyLeft) : bodyRight;
        return this.x + col;
    }

    /*
     * Draws a semi-transparent ghost copy of the player's current frame offset
     * by (offsetX, offsetY), used for the speed-boost afterimage trail. The
     * frame is chosen from the current animation state (moving vs idle) but
     * this method does NOT advance the walk cycle or mutate the position, so it
     * can be called multiple times per repaint without disturbing the real
     * sprite. When facing left the frame is mirrored to match the main draw.
     */
    public void drawAfterimage(Graphics2D g, double alpha, double offsetX, double offsetY) {
        if (alpha <= 0.0) {
            return;
        }
        // Show the movement frame while the position is changing, idle otherwise
        boolean moving = (this.x != lastX) || (this.y != lastY);
        BufferedImage current = moving
                ? this.moveFrames[this.frameIndex]
                : this.idleFrame;

        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                (float) Math.min(1.0, alpha)));

        int px = (int) (this.x + offsetX);
        int py = (int) (this.y + offsetY);

        if (facingLeft) {
            Graphics2D flipped = (Graphics2D) g.create();
            AffineTransform at =
                    AffineTransform.getTranslateInstance(px + current.getWidth(), py);
            at.scale(-1, 1);
            flipped.drawImage(current, at, null);
            flipped.dispose();
        } else {
            g.drawImage(current, px, py, current.getWidth(), current.getHeight(), null);
        }

        g.setComposite(old);
    }

    // Method to set the horizontal facing. Pass true to mirror the sprite so it
    // faces left; pass false for the default right-facing orientation.
    public void setFacingLeft(boolean facingLeft) {
        this.facingLeft = facingLeft;
    }

    // Method to read the current horizontal facing (true when facing left).
    // Used, for example, to decide which direction fired bullets should travel.
    public boolean isFacingLeft() {
        return this.facingLeft;
    }
}
