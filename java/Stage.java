import java.awt.*;
import java.util.ArrayList;

/**
 * Stage class
 * Builds a default side-scrolling level used for testing. The level is wider
 * than the screen and contains the ground plus a series of occasional floating
 * platforms for the player to jump on. The GamePanel scrolls horizontally
 * through the level's full width.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Stage {

    // Total width of the level in world pixels (wider than the screen so it scrolls)
    private final int levelWidth;

    // Height reference the platform layout was designed against
    private final int levelHeight;

    // All platforms that make up the level (including the ground strip)
    private final ArrayList<Platform> platforms;

    // The floating (jumpable) platforms only, in level order. The ground strip
    // is excluded so platform-bound enemies (e.g. Mags) spawn on these.
    private final ArrayList<Platform> floatingPlatforms;

    // Thickness of the ground drawn along the bottom of the level
    private static final int GROUND_THICKNESS = 20;

    // Color of the solid ground strip
    private static final Color GROUND_COLOR = new Color(96, 128, 56);

    // Color of the floating platforms
    private static final Color PLATFORM_COLOR = new Color(150, 100, 60);

    // Default width of a single floating platform
    private static final int PLATFORM_WIDTH = 120;

    // Default height of a single floating platform
    private static final int PLATFORM_HEIGHT = 20;

    /*
     * Stage constructor - builds the default testing level for the given
     * on-screen height. Lays down a ground strip plus evenly spaced floating
     * platforms at varying heights across the level's width.
     */
    public Stage(int levelWidth, int levelHeight) {
        this.levelWidth = levelWidth;
        this.levelHeight = levelHeight;
        this.platforms = new ArrayList<>();
        this.floatingPlatforms = new ArrayList<>();

        // The ground spans the whole level along the bottom edge
        platforms.add(new Platform(0, levelHeight - GROUND_THICKNESS,
                levelWidth, GROUND_THICKNESS, GROUND_COLOR));

        buildDefaultPlatforms();
    }

    /*
     * Populates the level with occasional floating platforms. Platforms are
     * placed at regular horizontal gaps and alternate between a low and a high
     * band so the player has to jump up and down while moving right.
     */
    private void buildDefaultPlatforms() {
        // Horizontal distance between the start of one platform and the next
        final int gap = 280;

        // Heights measured down from the top; ground is near levelHeight
        final int lowBand = levelHeight - 140;
        final int highBand = levelHeight - 280;

        // Start the first platform a little into the level so the player has
        // room to get going on the ground before the first jump.
        int x = gap;
        boolean alternate = false;
        while (x + PLATFORM_WIDTH < levelWidth) {
            int y = alternate ? highBand : lowBand;
            Platform fp = new Platform(x, y, PLATFORM_WIDTH, PLATFORM_HEIGHT,
                    PLATFORM_COLOR);
            platforms.add(fp);
            floatingPlatforms.add(fp);
            alternate = !alternate;
            x += gap;
        }
    }

    // Returns the list of platforms (including the ground) for drawing/collision
    public ArrayList<Platform> getPlatforms() {
        return this.platforms;
    }

    // Returns only the floating platforms (ground strip excluded) for
    // platform-bound enemy spawning
    public ArrayList<Platform> getFloatingPlatforms() {
        return this.floatingPlatforms;
    }

    // Returns the total world width of the level
    public int getLevelWidth() {
        return this.levelWidth;
    }

    // Returns the world y of the ground's top edge. Ground-locked enemies anchor
    // their feet to this value so they walk along the ground strip (never on the
    // floating platforms).
    public int getGroundY() {
        return this.levelHeight - GROUND_THICKNESS;
    }
}
