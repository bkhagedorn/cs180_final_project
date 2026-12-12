import java.awt.*;
import java.util.ArrayList;

/**
 * Stage class
 * Builds a single side-scrolling level for a given stage number. A level is
 * wider than the screen and always contains a continuous ground strip plus a
 * series of floating platforms for the player to jump on; the GamePanel scrolls
 * horizontally through the level's full width.
 *
 * <p>Stage 1 is fully designed: it features ground and floating platforms
 * populated by walking grunts, and it deliberately spawns no Mags. Its width is
 * sized so a player running right at the normal speed clears it in roughly 45
 * seconds (see {@link #STAGE_DURATION_SECONDS}). Stages 2 and 3 are reusable
 * placeholders that fall back to an evenly spaced platform layout; their
 * bespoke design (and Mag spawning) is implemented in later work.</p>
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class Stage {

    // Total number of stages in the game.
    public static final int TOTAL_STAGES = 3;

    // Target on-screen duration of stage 1, in seconds, used to derive its
    // width from the player's rightward speed.
    private static final int STAGE_DURATION_SECONDS = 45;

    // Player's rightward speed in pixels/second. Mirrors Main's movement
    // constants: MOVE_STEP (6 px) every MOVE_INTERVAL (16 ms) = 6000/16 px/s.
    // Kept here so the level width can be expressed directly in seconds.
    private static final double PLAYER_SPEED_PX_PER_SEC = 6.0 * 1000.0 / 16.0;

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

    // Width of a single ground-spike hazard cluster
    private static final int SPIKE_WIDTH = 48;

    // Height a single ground-spike cluster rises above the ground's top edge
    private static final int SPIKE_HEIGHT = 28;

    // Horizontal gap between successive spike clusters along the ground
    private static final int SPIKE_GAP = 220;

    // Width of the exit doorway drawn at the end of every level
    private static final int EXIT_WIDTH = 80;

    // Height of the exit doorway drawn at the end of every level
    private static final int EXIT_HEIGHT = 140;

    // Horizontal gap between the exit's right edge and the level's right edge,
    // so the doorway sits just inside the end of the level rather than flush
    // against it.
    private static final int EXIT_RIGHT_INSET = 40;

    // The 1-based stage number this instance represents
    private final int stageNumber;

    // Total width of the level in world pixels (wider than the screen so it scrolls)
    private final int levelWidth;

    // Height reference the platform layout was designed against
    private final int levelHeight;

    // All platforms that make up the level (including the ground strip)
    private final ArrayList<Platform> platforms;

    // The floating (jumpable) platforms only, in level order. The ground strip
    // is excluded so platform-bound enemies (e.g. Mags) spawn on these.
    private final ArrayList<Platform> floatingPlatforms;

    // Whether walking grunts spawn during this stage
    private final boolean spawnGrunts;

    // Whether Mags spawn during this stage
    private final boolean spawnMags;

    // The exit doorway that ends this level, standing on the ground near the
    // right edge of the level.
    private final Exit exit;

    // Ground-spike hazards placed along the top of the ground strip. Spikes are
    // only populated for the third stage; every other stage leaves this empty.
    private final ArrayList<Spike> spikes;

    /*
     * Stage constructor - builds the level for the given 1-based stage number at
     * the given on-screen height. Stage 1 is hand-laid-out; later stages fall
     * back to an evenly spaced platform band. Every stage is the same length,
     * derived so it runs about STAGE_DURATION_SECONDS at normal speed.
     */
    public Stage(int stageNumber, int levelHeight) {
        this.stageNumber = Math.max(1, stageNumber);
        this.levelHeight = levelHeight;
        this.platforms = new ArrayList<>();
        this.floatingPlatforms = new ArrayList<>();
        this.spikes = new ArrayList<>();

        // Per-stage spawn policy. Stage 1 features grunts only (no Mags); later
        // stages will enable Mags as they are implemented.
        this.spawnGrunts = true;
        this.spawnMags = this.stageNumber >= 2;

        // Every stage is the same length: a duration-scaled traversal so each
        // runs about STAGE_DURATION_SECONDS (45s) at the player's normal speed.
        this.levelWidth = (int) (STAGE_DURATION_SECONDS * PLAYER_SPEED_PX_PER_SEC);

        // The ground spans the whole level along the bottom edge. It is kept
        // continuous so ground-locked grunts always have a surface to walk on.
        platforms.add(new Platform(0, levelHeight - GROUND_THICKNESS,
                levelWidth, GROUND_THICKNESS, GROUND_COLOR));

        // The exit doorway stands on the ground near the right edge of every
        // level. Its base rests on the ground's top edge, and it sits just
        // inside the level's right boundary (see EXIT_RIGHT_INSET) so the
        // player walks into it to finish the stage.
        int groundTop = levelHeight - GROUND_THICKNESS;
        int exitX = levelWidth - EXIT_RIGHT_INSET - EXIT_WIDTH;
        int exitY = groundTop - EXIT_HEIGHT;
        this.exit = new Exit(exitX, exitY, EXIT_WIDTH, EXIT_HEIGHT);

        if (this.stageNumber == 1) {
            buildStageOnePlatforms();
        } else {
            buildDefaultPlatforms();
        }

        // Ground spikes are a hazard unique to the third stage. They are placed
        // only there, so stages 1 and 2 keep an empty spike list.
        if (this.stageNumber == 3) {
            buildSpikes(groundTop);
        }
    }

    /*
     * Populates the third stage with ground-spike hazards. A cluster is placed
     * at regular horizontal gaps along the top of the ground strip, leaving the
     * start of the level and the area around the exit clear so the player has
     * room to get going and to reach the doorway. Positions are deterministic so
     * the layout is identical every playthrough.
     */
    private void buildSpikes(int groundTop) {
        // Leave a clear runway at the start and a clear landing near the exit.
        int x = SPIKE_GAP * 2;
        int safeEnd = levelWidth - EXIT_RIGHT_INSET - EXIT_WIDTH - SPIKE_GAP;
        while (x + SPIKE_WIDTH < safeEnd) {
            spikes.add(new Spike(x, groundTop - SPIKE_HEIGHT,
                    SPIKE_WIDTH, SPIKE_HEIGHT));
            x += SPIKE_GAP;
        }
    }

    /*
     * Stage 1 layout. A varied, hand-tuned run of floating platforms across the
     * level's width. The horizontal spacing, platform width, and height band all
     * change from platform to platform so the player must alternate short hops
     * and long jumps between a low, mid, and high band while advancing right.
     * Spacing and sizes are deterministic (derived from the platform index) so
     * the stage is identical every playthrough.
     */
    private void buildStageOnePlatforms() {
        // Three height bands, measured down from the top (ground is ~levelHeight).
        final int lowBand = levelHeight - 130;
        final int midBand = levelHeight - 250;
        final int highBand = levelHeight - 360;
        final int[] bands = {lowBand, midBand, highBand};

        // Cycle pattern for which band the next platform sits in.
        final int[] bandPattern = {0, 1, 2, 1, 0, 2, 1};
        // Cycle pattern for each platform's width.
        final int[] widthPattern = {160, 110, 130, 190, 120, 100, 150};
        // Cycle pattern for the gap to the next platform's start.
        final int[] gapPattern = {300, 260, 320, 240, 340, 280, 300};

        // Start the first platform a little into the level so the player has
        // room to get going on the ground before the first jump.
        int x = 360;
        int i = 0;
        while (true) {
            int width = widthPattern[i % widthPattern.length];
            if (x + width >= levelWidth - 60) {
                break;
            }
            int y = bands[bandPattern[i % bandPattern.length]];
            Platform fp = new Platform(x, y, width, PLATFORM_HEIGHT, PLATFORM_COLOR);
            platforms.add(fp);
            floatingPlatforms.add(fp);

            x += gapPattern[i % gapPattern.length];
            i++;
        }
    }

    /*
     * Populates a placeholder level with evenly spaced floating platforms.
     * Platforms are placed at regular horizontal gaps and alternate between a
     * low and a high band. Used for the not-yet-designed later stages.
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

    // Returns the 1-based stage number this instance represents
    public int getStageNumber() {
        return this.stageNumber;
    }

    // Returns true if there is a stage after this one
    public boolean hasNextStage() {
        return this.stageNumber < TOTAL_STAGES;
    }

    // Returns true if walking grunts should spawn during this stage
    public boolean hasGruntSpawns() {
        return this.spawnGrunts;
    }

    // Returns true if Mags should spawn during this stage
    public boolean hasMagSpawns() {
        return this.spawnMags;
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

    // Returns the exit doorway sprite for this level. GamePanel draws it and
    // Main uses its bounds to detect when the player has reached it.
    public Exit getExit() {
        return this.exit;
    }

    // Returns the list of ground-spike hazards for this level. The list is empty
    // for every stage except the third. Main adds them to the panel for drawing
    // and uses their bounds to damage the player on contact.
    public ArrayList<Spike> getSpikes() {
        return this.spikes;
    }

    // Returns true if ground spikes are present in this stage (only the third).
    public boolean hasSpikes() {
        return !this.spikes.isEmpty();
    }
}
