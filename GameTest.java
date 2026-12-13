import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * GameTest class
 * A suite of JUnit 5 unit tests for the core game logic that can be exercised
 * without spinning up the full Swing window or the movement timer. The tests
 * cover the five required areas:
 *   - movement   (Bullet and Grunt position updates)
 *   - shooting   (bullet direction/travel)
 *   - winning and losing (GamePanel victory + health/game-over flags)
 *   - enemies    (Grunt walk directions and Mag health)
 *   - abilities  (slow-bubble speed multiplier, timestop freeze, invincibility)
 *
 * The classes under test are package-private, so this test lives in the default
 * package alongside them.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class GameTest {

    // --- MOVEMENT ---

    /*
     * A bullet with a positive horizontal velocity travels to the right: each
     * move() tick adds its velocity to its x. This is the basic movement contract
     * the player's shots and the camera-independent projectiles rely on.
     */
    @Test
    void testBulletMovesRightEachTick() {
        Bullet b = new Bullet(100, 50, 14, 12, 6, Color.ORANGE);
        b.move();
        assertEquals(114, b.getX(), 0.0001, "right-moving bullet advances by its velocity");
        b.move();
        assertEquals(128, b.getX(), 0.0001, "second tick advances the bullet again");
    }

    /*
     * A bullet fired left (negative velocity) travels in the opposite direction,
     * decreasing x each tick. This mirrors how the player's facing determines the
     * bullet's trajectory when Space is pressed.
     */
    @Test
    void testBulletMovesLeftEachTick() {
        Bullet b = new Bullet(100, 50, -14, 12, 6, Color.ORANGE);
        b.move();
        assertEquals(86, b.getX(), 0.0001, "left-moving bullet decreases x by its speed");
    }

    // --- SHOOTING ---

    /*
     * A bullet fired from the player keeps a constant vertical position while it
     * travels horizontally, and the bullet is one shot wide/tall as configured.
     * The projectile should not drift vertically over multiple ticks.
     */
    @Test
    void testBulletTravelsHorizontallyWithoutDrift() {
        Bullet b = new Bullet(0, 33, 14, 12, 6, Color.ORANGE);
        for (int i = 0; i < 5; i++) {
            b.move();
        }
        assertEquals(70, b.getX(), 0.0001, "five ticks move the bullet 5 * 14 px right");
        assertEquals(33, b.getY(), 0.0001, "bullet never changes height while flying");
        assertEquals(12, b.getWidth(), "bullet width is the configured size");
        assertEquals(6, b.getHeight(), "bullet height is the configured size");
    }

    // --- ENEMIES ---

    /*
     * A left-facing grunt walks toward the left edge (x decreases by its walk
     * speed per tick) while a right-facing grunt walks toward the right edge (x
     * increases). This is the grunt's core enemy-movement behavior in the level.
     */
    @Test
    void testGruntWalksInItsFacingDirection() {
        Grunt left = new Grunt(500, 500, false);
        double afterLeft = left.move(1.0);
        assertTrue(afterLeft < 500, "left-facing grunt moves left (x decreases)");
        assertEquals(500 - Grunt.getWalkSpeed(), afterLeft, 0.0001,
                "left-facing grunt moves exactly one walk speed per full tick");

        Grunt right = new Grunt(10, 500, true);
        double afterRight = right.move(1.0);
        assertTrue(afterRight > 10, "right-facing grunt moves right (x increases)");
        assertEquals(10 + Grunt.getWalkSpeed(), afterRight, 0.0001,
                "right-facing grunt moves exactly one walk speed per full tick");
    }

    /*
     * A mag takes three bullet hits before it is defeated. The first two hits
     * return false (it survives) and the third returns true, matching the
     * "mag is tougher than a grunt" rule in the gameplay loop.
     */
    @Test
    void testMagRequiresThreeHitsToDefeat() {
        Platform p = new Platform(0, 300, 200, 20, Color.GRAY);
        Mag m = new Mag(p);
        assertFalse(m.hit(), "first hit does not defeat the mag");
        assertFalse(m.hit(), "second hit does not defeat the mag");
        assertTrue(m.hit(), "third hit defeats the mag");
    }

    // --- ABILITIES ---

    /*
     * The slow-bubble ability passes a 0.5 speed multiplier to enemies, so a
     * grunt inside the bubble should cover half the distance it would at full
     * speed. The timestop ability passes 0, freezing the grunt in place.
     */
    @Test
    void testSlowBubbleHalvesAndTimestopFreezesGrunt() {
        Grunt slowed = new Grunt(400, 500, false);
        double afterSlow = slowed.move(0.5);
        assertEquals(400 - Grunt.getWalkSpeed() * 0.5, afterSlow, 0.0001,
                "slow bubble (0.5x) halves the grunt's step distance");

        Grunt frozen = new Grunt(400, 500, false);
        double afterStop = frozen.move(0);
        assertEquals(400, afterStop, 0.0001,
                "timestop (0x) leaves the grunt's position unchanged");
    }

    /*
     * After taking a hit the player becomes invincible for a window (so it is not
     * drained instantly). The GamePanel must store and report this flag.
     */
    @Test
    void testInvincibilityFlagRoundTrips() {
        GamePanel panel = new GamePanel(Color.WHITE);
        assertFalse(panel.isInvincible(), "player starts not invincible");
        panel.setInvincible(true);
        assertTrue(panel.isInvincible(), "setting invincibility is reflected by the getter");
        panel.setInvincible(false);
        assertFalse(panel.isInvincible(), "clearing invincibility is reflected by the getter");
    }

    /*
     * The timestop ultimate charges one step per enemy defeated up to a fixed
     * cap (TIMESTOP_CHARGE_REQUIRED). setTimestopCharge clamps values to the
     * range [0, required] so the HUD bar never overflows, and the active flag
     * reads back false by default until the ability fires.
     */
    @Test
    void testTimestopChargeIsClampedToRange() {
        GamePanel panel = new GamePanel(Color.WHITE);
        panel.setTimestopCharge(GamePanel.TIMESTOP_CHARGE_REQUIRED + 50);
        assertEquals(GamePanel.TIMESTOP_CHARGE_REQUIRED, panel.getTimestopCharge(),
                "charge is clamped to the maximum required value");
        panel.setTimestopCharge(-10);
        assertEquals(0, panel.getTimestopCharge(), "charge is clamped to a minimum of zero");
        assertFalse(panel.isTimestopActive(), "timestop is inactive until activated");
    }

    // --- WINNING AND LOSING ---

    /*
     * Losing is driven by the player's health. setPlayerHealth clamps the value
     * to the range [0, MAX_PLAYER_HEALTH], and dropping health to zero together
     * with setGameOver(true) marks the run as lost.
     */
    @Test
    void testHealthClampedAndGameOverReflectsLoss() {
        GamePanel panel = new GamePanel(Color.WHITE);
        assertEquals(3, panel.getPlayerHealth(), "player starts with full health");

        panel.setPlayerHealth(99);
        assertEquals(3, panel.getPlayerHealth(), "health is clamped to the maximum");

        panel.setPlayerHealth(-5);
        assertEquals(0, panel.getPlayerHealth(), "health is clamped to a minimum of zero");

        assertFalse(panel.isGameOver(), "game is not over while the player has health");
        panel.setGameOver(true);
        assertTrue(panel.isGameOver(), "setting the game-over flag reports a loss");
    }

    /*
     * Winning is reported through the victory flag once the player clears the
     * final stage. It is independent of the game-over flag, so a victory overlay
     * and a loss overlay are never both asserted as the default state.
     */
    @Test
    void testVictoryFlagReflectsWin() {
        GamePanel panel = new GamePanel(Color.WHITE);
        assertFalse(panel.isVictory(), "the game is not won at the start");
        panel.setVictory(true);
        assertTrue(panel.isVictory(), "setting the victory flag reports a win");
        assertNotEquals(panel.isVictory(), panel.isGameOver(),
                "a fresh win should not also be flagged as a loss");
    }
}
