import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.*;

/**
 * Main class
 * Creates the SwingUtilities invoke later
 * Initializes the GamePanel object and adds sprites
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public class Main {

    // Number of pixels the player sprite moves per movement tick
    private static final int MOVE_STEP = 6;

    // Interval (ms) between movement ticks; matches smooth continuous motion
    private static final int MOVE_INTERVAL = 16;

    // Downward acceleration applied to the player's vertical velocity each tick
    private static final double GRAVITY = 0.5;

    // Maximum downward speed (pixels/tick) so the player doesn't accelerate forever
    private static final double TERMINAL_VELOCITY = 12;

    // Upward velocity given to the player when it jumps (negative = up)
    private static final double JUMP_VELOCITY = -15;

    // Horizontal distance a bullet travels each tick (pixels/tick)
    private static final int BULLET_SPEED = 14;

    // Bullet dimensions in pixels (small, fast projectile)
    private static final int BULLET_WIDTH = 12;

    private static final int BULLET_HEIGHT = 6;

    // On-screen viewport dimensions in pixels; the panel is sized to match
    private static final int VIEW_WIDTH = 800;

    private static final int VIEW_HEIGHT = 600;

    // Total world width of the default test stage; wider than the viewport so
    // the level scrolls horizontally as the player moves right
    private static final int LEVEL_WIDTH = 3200;

    // Maximum number of hits the player can take before losing the game
    private static final int MAX_PLAYER_HEALTH = 3;

    // Movement ticks between grunt spawns; a new grunt walks in from the
    // right edge of the viewport every interval
    private static final int GRUNT_SPAWN_INTERVAL = 250;

    // Movement ticks between mag spawns; a new mag appears on a random
    // off-screen floating platform every interval
    private static final int MAG_SPAWN_INTERVAL = 400;

    // How long (ms) the player is invincible after taking a hit; during this
    // window enemies cannot damage the player again.
    private static final int INVINCIBILITY_MS = 1000;

    // Number of movement ticks the player stays invincible after a hit.
    private static final int INVINCIBILITY_TICKS = INVINCIBILITY_MS / MOVE_INTERVAL;

    // Multiplier applied to the player's horizontal speed during a boost
    private static final double SPEED_BOOST_MULTIPLIER = 1.5;

    // How long (ms) the speed boost lasts once activated
    private static final int SPEED_BOOST_DURATION_MS = 5000;

    // Number of movement ticks the boost remains active
    private static final int SPEED_BOOST_DURATION_TICKS = SPEED_BOOST_DURATION_MS / MOVE_INTERVAL;

    // How long (ms) the player must wait after a boost ends before reusing it
    private static final int SPEED_BOOST_COOLDOWN_MS = 10000;

    // Number of movement ticks before the boost can be activated again
    private static final int SPEED_BOOST_COOLDOWN_TICKS = SPEED_BOOST_COOLDOWN_MS / MOVE_INTERVAL;

    // Multiplier applied to enemy speed while inside the slow bubble (0.5x)
    private static final double SLOW_MULTIPLIER = 0.5;

    // How long (ms) the slow bubble lasts once activated
    private static final int SLOW_DURATION_MS = 5000;

    // Number of movement ticks the slow bubble remains active
    private static final int SLOW_DURATION_TICKS = SLOW_DURATION_MS / MOVE_INTERVAL;

    // How long (ms) the player must wait after the slow bubble ends before reusing it
    private static final int SLOW_COOLDOWN_MS = 10000;

    // Number of movement ticks before the slow bubble can be activated again
    private static final int SLOW_COOLDOWN_TICKS = SLOW_COOLDOWN_MS / MOVE_INTERVAL;

    // How long (ms) the timestop ultimate freezes the world once activated
    private static final int TIMESTOP_DURATION_MS = 5000;

    // Number of movement ticks the timestop remains active
    private static final int TIMESTOP_DURATION_TICKS = TIMESTOP_DURATION_MS / MOVE_INTERVAL;

    // How long (ms) the player must wait after a timestop ends before it can
    // begin charging again.
    private static final int TIMESTOP_COOLDOWN_MS = 10000;

    // Number of movement ticks before the timestop can start being charged again
    private static final int TIMESTOP_COOLDOWN_TICKS = TIMESTOP_COOLDOWN_MS / MOVE_INTERVAL;

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Applies one hit to the player: decrements the shared health counter,
     * pushes it to the panel for the HUD, grants a second of invincibility,
     * and flags the game over once the player has taken MAX_PLAYER_HEALTH
     * hits. Called by collision logic when an enemy touches the player.
     */
    private static void takePlayerHit(GamePanel panel, int[] playerHealth, int[] invincibleTicks) {
        if (panel.isGameOver()) {
            return;
        }
        playerHealth[0]--;
        panel.setPlayerHealth(playerHealth[0]);
        // Grant a second of invincibility frames so the player is not drained
        // instantly while in contact with an enemy.
        invincibleTicks[0] = INVINCIBILITY_TICKS;
        if (playerHealth[0] <= 0) {
            panel.setGameOver(true);
        }
        panel.repaint();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel
     * Adds sprites to the GamePanel
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Sprite Example");

            GamePanel panel = new GamePanel(Color.WHITE);
            // The panel must be exactly the viewport size so the world height
            // used to lay out platforms matches the height the level is drawn in.
            panel.setPreferredSize(new Dimension(VIEW_WIDTH, VIEW_HEIGHT));

            // Build the default test stage and add its platforms (ground plus
            // floating jump platforms) before the player so the player draws on top.
            Stage stage = new Stage(LEVEL_WIDTH, VIEW_HEIGHT);
            for (Platform p : stage.getPlatforms()) {
                panel.addSprite(p);
            }

            // Add the player PixelSprite to the GamePanel
            // Courtesy of Veronica Choulga
            // The idle sheet is shown while standing still; the move sheet's
            // frames are cycled while the player is moving.
            PixelSprite player = new PixelSprite("player_idle.png", "player_move.png", 100, 100);
            panel.addSprite(player);
            // Remember the player so the panel can blink it during i-frames.
            panel.setPlayerSprite(player);

            // Live bullets in the world. The KeyListener adds one on each
            // initial space press; the movement timer advances and removes them.
            java.util.List<Bullet> bullets = new java.util.ArrayList<>();

            // Live grunts in the world. Spawned by the movement timer from the
            // right edge of the viewport; advanced and removed there too.
            java.util.List<Grunt> grunts = new java.util.ArrayList<>();

            // Live mags in the world. Spawned by the movement timer on random
            // off-screen floating platforms; advanced and removed there too.
            java.util.List<Mag> mags = new java.util.ArrayList<>();

            // Shared random for mag platform selection
            java.util.Random rand = new java.util.Random();

            // Tick counters for enemy spawning, stored in one-element arrays so
            // the movement lambda can mutate them (they must be effectively final).
            final int[] gruntTimer = {0};
            final int[] magTimer = {0};

            // Player health. Stored in a one-element array so the movement
            // timer and the takePlayerHit helper can both mutate it.
            final int[] playerHealth = {MAX_PLAYER_HEALTH};
            panel.setPlayerHealth(playerHealth[0]);

            // Player invincibility-frame countdown in ticks; decremented each
            // movement tick and reset to INVINCIBILITY_TICKS whenever the
            // player takes a hit. Stored in a one-element array so the timer
            // and takePlayerHit can both mutate it.
            final int[] invincibleTicks = {0};

            // Tracks whether the space bar is currently held so that only the
            // initial press fires a bullet (repeated auto-presses are ignored).
            // Stored in a one-element array so the inner classes can mutate it.
            final boolean[] spaceHeld = {false};

            // Remaining ticks of the speed boost; while > 0 the player moves at
            // SPEED_BOOST_MULTIPLIER. Decrement in the movement timer.
            final int[] boostTicks = {0};

            // Remaining ticks of the post-boost cooldown; while > 0 the boost
            // cannot be reactivated. Decrement in the movement timer.
            final int[] cooldownTicks = {0};

            // Tracks whether the Z key is currently held so that only the
            // initial press triggers a boost (auto-repeat is suppressed).
            final boolean[] zHeld = {false};

            // Remaining ticks of the slow bubble; while > 0, enemies within the
            // bubble's radius move at SLOW_MULTIPLIER. Decrement in the timer.
            final int[] slowTicks = {0};

            // Remaining ticks of the post-slow cooldown; while > 0 the slow
            // bubble cannot be reactivated. Decrement in the movement timer.
            final int[] slowCooldownTicks = {0};

            // Tracks whether the X key is currently held so that only the
            // initial press triggers the slow bubble (auto-repeat suppressed).
            final boolean[] xHeld = {false};

            // Current timestop charge: number of enemies defeated since the last
            // activation. Must reach TIMESTOP_CHARGE_REQUIRED before it can be
            // used, and is reset to 0 when the ability fires.
            final int[] timestopCharge = {0};

            // Remaining ticks of the timestop freeze; while > 0 every non-player
            // sprite is frozen in place. Decrement in the movement timer.
            final int[] timestopTicks = {0};

            // Remaining ticks of the post-timestop cooldown; while > 0 the
            // ability cannot begin charging again. Decrement in the timer.
            final int[] timestopCooldownTicks = {0};

            // Tracks whether the C key is currently held so that only the
            // initial press triggers timestop (auto-repeat suppressed).
            final boolean[] cHeld = {false};

            // Track which arrow keys are currently held down so movement is
            // continuous and not limited by the OS keyboard auto-repeat delay.
            java.util.Set<Integer> heldKeys = new java.util.HashSet<>();

            // KeyListener records arrow key presses/releases in heldKeys
            panel.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int code = e.getKeyCode();
                    // On the title screen, Enter starts the game and swallows the
                    // key press so it isn't treated as gameplay input.
                    if (!panel.isStarted()) {
                        if (code == KeyEvent.VK_ENTER) {
                            panel.setStarted(true);
                        }
                        return;
                    }
                    if (panel.isGameOver()) {
                        return;
                    }
                    if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_RIGHT
                            || code == KeyEvent.VK_UP || code == KeyEvent.VK_DOWN) {
                        heldKeys.add(code);
                    }
                    // Fire on the space bar's initial press only. While a key is
                    // held, the OS keyboard auto-repeat fires repeated keyPressed
                    // events; the spaceHeld flag suppresses those so one button
                    // down produces exactly one bullet.
                    if (code == KeyEvent.VK_SPACE && !spaceHeld[0]) {
                        spaceHeld[0] = true;
                        // Bullets travel in the direction the player last faced.
                        double bulletVelocity = player.isFacingLeft()
                                ? -BULLET_SPEED : BULLET_SPEED;
                        double bulletX = player.isFacingLeft()
                                ? player.getX() - BULLET_WIDTH + 80
                                : player.getX() + player.getWidth() - 80;
                        double bulletY = player.getY() + player.getHeight() / 2.0
                                - BULLET_HEIGHT / 2.0 + 15;
                        bullets.add(new Bullet(bulletX, bulletY, bulletVelocity,
                                BULLET_WIDTH, BULLET_HEIGHT, Color.ORANGE));
                        panel.addSprite(bullets.get(bullets.size() - 1));
                    }

                    // Activate the speed boost on the Z key's initial press only,
                    // but only when no boost is already active and the cooldown
                    // has expired. Auto-repeat presses are suppressed by zHeld.
                    if (code == KeyEvent.VK_Z && !zHeld[0]) {
                        zHeld[0] = true;
                        if (boostTicks[0] <= 0 && cooldownTicks[0] <= 0) {
                            boostTicks[0] = SPEED_BOOST_DURATION_TICKS;
                        }
                    }

                    // Activate the slow bubble on the X key's initial press only,
                    // but only when no slow is already active and the cooldown has
                    // expired. Auto-repeat presses are suppressed by xHeld.
                    if (code == KeyEvent.VK_X && !xHeld[0]) {
                        xHeld[0] = true;
                        if (slowTicks[0] <= 0 && slowCooldownTicks[0] <= 0) {
                            slowTicks[0] = SLOW_DURATION_TICKS;
                        }
                    }

                    // Activate the timestop ultimate on the C key's initial press
                    // only, and only when the charge is full (TIMESTOP_CHARGE_REQUIRED
                    // enemies defeated), no timestop is active, and the cooldown has
                    // expired. Activating consumes the charge. Auto-repeat suppressed.
                    if (code == KeyEvent.VK_C && !cHeld[0]) {
                        cHeld[0] = true;
                        if (timestopTicks[0] <= 0 && timestopCooldownTicks[0] <= 0
                                && timestopCharge[0] >= GamePanel.TIMESTOP_CHARGE_REQUIRED) {
                            timestopTicks[0] = TIMESTOP_DURATION_TICKS;
                            timestopCharge[0] = 0;
                        }
                    }
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    heldKeys.remove(e.getKeyCode());
                    // Clear the flag so the next space press fires again.
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                        spaceHeld[0] = false;
                    }
                    // Clear the flag so the next Z press can activate again.
                    if (e.getKeyCode() == KeyEvent.VK_Z) {
                        zHeld[0] = false;
                    }
                    // Clear the flag so the next X press can activate again.
                    if (e.getKeyCode() == KeyEvent.VK_X) {
                        xHeld[0] = false;
                    }
                    // Clear the flag so the next C press can activate again.
                    if (e.getKeyCode() == KeyEvent.VK_C) {
                        cHeld[0] = false;
                    }
                }
            });

            // Player's current vertical velocity due to gravity/jumps. Stored in a
            // one-element array so the movement lambda can mutate it (it must be
            // effectively final). Positive values move the sprite downward.
            final double[] velocityY = {0};

            // Movement timer: each tick, move the player once for every held
            // arrow key, then apply gravity. Horizontal movement is direct; vertical
            // movement is governed by velocity so the player accelerates downward and
            // can jump. This gives smooth, immediate motion while a key is held.
            new Timer(MOVE_INTERVAL, e -> {
                // Before the game starts (title screen) or once it's over, stop
                // advancing the world entirely.
                if (!panel.isStarted() || panel.isGameOver()) {
                    return;
                }

                // Count down the player's invincibility frames each tick and
                // keep the panel's flag in sync so the player can blink.
                if (invincibleTicks[0] > 0) {
                    invincibleTicks[0]--;
                }
                panel.setInvincible(invincibleTicks[0] > 0);

                // Speed-boost lifecycle: count down the active boost. When the
                // boost expires, start the cooldown. When the cooldown expires
                // the boost can be activated again. Push the state to the panel
                // so its HUD indicator stays in sync.
                if (boostTicks[0] > 0) {
                    boostTicks[0]--;
                    if (boostTicks[0] == 0) {
                        cooldownTicks[0] = SPEED_BOOST_COOLDOWN_TICKS;
                    }
                } else if (cooldownTicks[0] > 0) {
                    cooldownTicks[0]--;
                }
                panel.setBoostActive(boostTicks[0] > 0);
                panel.setBoostReady(boostTicks[0] <= 0 && cooldownTicks[0] <= 0);

                // Slow-bubble lifecycle: count down the active bubble. When it
                // expires, start the cooldown. When the cooldown expires the
                // bubble can be activated again. Push the state to the panel so
                // the bubble overlay and its HUD indicator stay in sync.
                if (slowTicks[0] > 0) {
                    slowTicks[0]--;
                    if (slowTicks[0] == 0) {
                        slowCooldownTicks[0] = SLOW_COOLDOWN_TICKS;
                    }
                } else if (slowCooldownTicks[0] > 0) {
                    slowCooldownTicks[0]--;
                }
                panel.setSlowActive(slowTicks[0] > 0);
                panel.setSlowReady(slowTicks[0] <= 0 && slowCooldownTicks[0] <= 0);

                // Timestop-ultimate lifecycle: count down the active freeze. When
                // it expires, start the cooldown; when the cooldown expires the
                // ability can begin charging again (kill-based charge is gated on
                // the cooldown further down). While active, timestopOn is true and
                // the enemy loops below stop moving and stop damaging the player.
                // Push state to the panel so the on-screen freeze tint and the
                // charge/cooldown HUD stay in sync.
                if (timestopTicks[0] > 0) {
                    timestopTicks[0]--;
                    if (timestopTicks[0] == 0) {
                        timestopCooldownTicks[0] = TIMESTOP_COOLDOWN_TICKS;
                    }
                } else if (timestopCooldownTicks[0] > 0) {
                    timestopCooldownTicks[0]--;
                }
                final boolean timestopOn = timestopTicks[0] > 0;
                panel.setTimestopActive(timestopOn);
                panel.setTimestopCharge(timestopCharge[0]);
                panel.setTimestopReady(timestopCharge[0]
                        >= GamePanel.TIMESTOP_CHARGE_REQUIRED
                        && !timestopOn && timestopCooldownTicks[0] <= 0);

                // Freeze/unfreeze enemy walk-cycle animations so they visually
                // stop with the rest of the world during the timestop.
                for (Grunt g : grunts) {
                    g.setPaused(timestopOn);
                }
                for (Mag m : mags) {
                    m.setPaused(timestopOn);
                }

                // Bullet lifecycle: advance each bullet one tick, and remove any
                // that have traveled past the level's horizontal bounds. Iterate
                // in reverse so removing from the list is safe while looping.
                for (int i = bullets.size() - 1; i >= 0; i--) {
                    Bullet b = bullets.get(i);
                    // Bullets are intentionally NOT frozen by the timestop
                    // ultimate: they keep traveling while enemies are stopped,
                    // letting the player shoot during the freeze window.
                    b.move();
                    if (b.getX() < -BULLET_WIDTH || b.getX() > stage.getLevelWidth()) {
                        panel.removeSprite(b);
                        bullets.remove(i);
                    }
                }

                // While the boost is active, the player's horizontal step size
                // is multiplied so movement is faster during the window.
                double moveStep = boostTicks[0] > 0
                        ? MOVE_STEP * SPEED_BOOST_MULTIPLIER : MOVE_STEP;

                if (heldKeys.contains(KeyEvent.VK_LEFT)) {
                    player.setX(player.getX() - moveStep);
                    // Facing follows the last horizontal movement key pressed
                    player.setFacingLeft(true);
                }
                if (heldKeys.contains(KeyEvent.VK_RIGHT)) {
                    player.setX(player.getX() + moveStep);
                    player.setFacingLeft(false);
                }

                // Keep the player inside the world's horizontal bounds so it
                // can't walk off the left edge or past the end of the level.
                double px = Math.max(0,
                        Math.min(player.getX(), stage.getLevelWidth() - player.getWidth()));
                player.setX(px);

                // The visible feet sit bottomPadding rows above the image box
                // bottom (the art has transparent padding), so collision uses the
                // visual height instead of the full box height.
                int feetH = player.getHeight() - player.getBottomPadding();
                // Likewise the visible body is narrower than the image box and its
                // left/right extent shifts with facing. Use the opaque bounds so
                // horizontal overlap (and "standing on") matches what's on screen.
                double bodyL = player.getBodyLeftWorld();
                double bodyR = player.getBodyRightWorld();

                // A player is "standing on" a platform when its visible feet rest
                // on that platform's top edge while horizontally overlapping it.
                // This is true for the ground strip and every floating platform.
                boolean onGround = false;
                for (Platform p : stage.getPlatforms()) {
                    boolean overlapX = bodyR > p.getX() && bodyL < p.getX() + p.getWidth();
                    boolean resting = Math.abs((player.getY() + feetH) - p.getY()) < 1.0;
                    if (overlapX && resting) {
                        onGround = true;
                        break;
                    }
                }

                // The UP arrow performs a jump, but only when the player is
                // standing on a surface, so jumps can't be chained mid-air.
                if (heldKeys.contains(KeyEvent.VK_UP) && onGround) {
                    velocityY[0] = JUMP_VELOCITY;
                }

                // Apply gravity: accelerate downward, capped at terminal velocity.
                velocityY[0] = Math.min(velocityY[0] + GRAVITY, TERMINAL_VELOCITY);

                // Integrate velocity into position.
                double newY = player.getY() + velocityY[0];

                // One-way platform collision: a falling player lands on the top
                // edge of any platform it crosses this tick, but passes through
                // platforms when moving upward (jumping) or from below.
                if (velocityY[0] >= 0) {
                    double oldBottom = player.getY() + feetH;
                    double newBottom = newY + feetH;
                    for (Platform p : stage.getPlatforms()) {
                        boolean overlapX = bodyR > p.getX() && bodyL < p.getX() + p.getWidth();
                        // Crossed (or reached) the platform's top edge this tick.
                        if (overlapX && oldBottom <= p.getY() && newBottom >= p.getY()) {
                            newY = p.getY() - feetH;
                            velocityY[0] = 0;
                        }
                    }
                }

                // Clamp vertical position to the top of the level so the player
                // can't fly above the screen. The bottom is handled by the ground
                // platform, so there is no separate floor clamp here.
                if (newY < 0) {
                    newY = 0;
                    velocityY[0] = 0;
                }
                player.setY(newY);

                // Grunt spawning: every GRUNT_SPAWN_INTERVAL ticks, a new grunt
                // walks in from the right edge of the current viewport.
                gruntTimer[0]++;
                if (gruntTimer[0] >= GRUNT_SPAWN_INTERVAL) {
                    gruntTimer[0] = 0;
                    double spawnX = panel.getCameraX() + VIEW_WIDTH;
                    Grunt g = new Grunt(spawnX, stage.getGroundY());
                    grunts.add(g);
                    panel.addSprite(g);
                }

                // While the slow bubble is active, its center tracks the
                // player's visible body; enemies whose center falls within the
                // bubble radius move at SLOW_MULTIPLIER this tick. The radius
                // matches GamePanel.SLOW_BUBBLE_RADIUS so the drawn circle and
                // the slowed area line up.
                boolean bubbleOn = slowTicks[0] > 0;
                double bubbleCx = player.getX() + player.getWidth() / 2.0;
                double bubbleCy = player.getY() + feetH / 2.0;
                double bubbleR2 = (double) GamePanel.SLOW_BUBBLE_RADIUS
                        * GamePanel.SLOW_BUBBLE_RADIUS;

                // Grunt lifecycle: advance each grunt one tick to the left and
                // remove any that have walked off the left edge of the level.
                // On first contact with the player, a grunt deals one hit.
                // Iterate in reverse so removing from the list is safe.
                for (int i = grunts.size() - 1; i >= 0; i--) {
                    Grunt g = grunts.get(i);
                    double gruntMult = 1.0;
                    if (bubbleOn) {
                        double gx = g.getX() + g.getWidth() / 2.0 - bubbleCx;
                        double gy = g.getY() + g.getHeight() / 2.0 - bubbleCy;
                        if (gx * gx + gy * gy <= bubbleR2) {
                            gruntMult = SLOW_MULTIPLIER;
                        }
                    }
                    // Timestop freezes all non-player motion: a zero multiplier
                    // leaves the grunt's position unchanged this tick.
                    if (timestopOn) {
                        gruntMult = 0;
                    }
                    g.move(gruntMult);
                    if (g.getBodyRightWorld() < 0) {
                        panel.removeSprite(g);
                        grunts.remove(i);
                        continue;
                    }
                    // A grunt can hurt the player multiple times, but only
                    // while the player is not in its invincibility window and
                    // the world is not frozen by the timestop ultimate.
                    double pTop = player.getY();
                    double pBottom = player.getY() + feetH;
                    boolean overlapX = g.getBodyRightWorld() > bodyL
                            && g.getBodyLeftWorld() < bodyR;
                    boolean overlapY = g.getBodyBottomWorld() > pTop
                            && g.getBodyTopWorld() < pBottom;
                    if (overlapX && overlapY && invincibleTicks[0] <= 0
                            && !timestopOn) {
                        takePlayerHit(panel, playerHealth, invincibleTicks);
                    }
                }

                // Mag spawning: every MAG_SPAWN_INTERVAL ticks, pick a random
                // floating platform that is currently off screen and spawn a
                // mag on it. The mag is not visible to the player at first.
                magTimer[0]++;
                if (magTimer[0] >= MAG_SPAWN_INTERVAL) {
                    magTimer[0] = 0;
                    double camL = panel.getCameraX();
                    double camR = camL + VIEW_WIDTH;
                    // Collect floating platforms fully off screen
                    java.util.List<Platform> candidates = new java.util.ArrayList<>();
                    for (Platform p : stage.getFloatingPlatforms()) {
                        boolean offLeft = p.getX() + p.getWidth() < camL;
                        boolean offRight = p.getX() > camR;
                        if (offLeft || offRight) {
                            candidates.add(p);
                        }
                    }
                    if (!candidates.isEmpty()) {
                        Platform plat = candidates.get(
                                rand.nextInt(candidates.size()));
                        Mag m = new Mag(plat);
                        mags.add(m);
                        panel.addSprite(m);
                    }
                }

                // Mag lifecycle: advance each mag one tick along its platform
                // (it turns around at the edges). On first contact with the
                // player, a mag deals one hit. Iterate in reverse so removing
                // from the list is safe.
                for (int i = mags.size() - 1; i >= 0; i--) {
                    Mag m = mags.get(i);
                    double magMult = 1.0;
                    if (bubbleOn) {
                        double mx = m.getX() + m.getWidth() / 2.0 - bubbleCx;
                        double my = m.getY() + m.getHeight() / 2.0 - bubbleCy;
                        if (mx * mx + my * my <= bubbleR2) {
                            magMult = SLOW_MULTIPLIER;
                        }
                    }
                    // Timestop freezes all non-player motion: a zero multiplier
                    // leaves the mag's position unchanged this tick.
                    if (timestopOn) {
                        magMult = 0;
                    }
                    m.move(magMult);
                    // A mag can hurt the player multiple times, but only
                    // while the player is not in its invincibility window and
                    // the world is not frozen by the timestop ultimate.
                    double pTop = player.getY();
                    double pBottom = player.getY() + feetH;
                    boolean overlapX = m.getBodyRightWorld() > bodyL
                            && m.getBodyLeftWorld() < bodyR;
                    boolean overlapY = m.getBodyBottomWorld() > pTop
                            && m.getBodyTopWorld() < pBottom;
                    if (overlapX && overlapY && invincibleTicks[0] <= 0
                            && !timestopOn) {
                        takePlayerHit(panel, playerHealth, invincibleTicks);
                    }
                }

                // Bullet vs grunt collision: a grunt dies in one shot. When a
                // bullet's rectangle overlaps a grunt's visible body, the grunt
                // is defeated and the bullet is consumed (it can only hit once).
                for (int i = bullets.size() - 1; i >= 0; i--) {
                    Bullet b = bullets.get(i);
                    double bL = b.getX();
                    double bR = b.getX() + b.getWidth();
                    double bT = b.getY();
                    double bB = b.getY() + b.getHeight();
                    boolean bulletConsumed = false;

                    // Grunt check first: a grunt dies in one shot.
                    for (int j = grunts.size() - 1; j >= 0; j--) {
                        Grunt g = grunts.get(j);
                        boolean overlapX = bR > g.getBodyLeftWorld()
                                && bL < g.getBodyRightWorld();
                        boolean overlapY = bB > g.getBodyTopWorld()
                                && bT < g.getBodyBottomWorld();
                        if (overlapX && overlapY) {
                            // Grunt defeated: remove it from the world and list
                            panel.removeSprite(g);
                            grunts.remove(j);
                            // Defeating an enemy charges the timestop ultimate by
                            // one. Charging only accrues once the post-use cooldown
                            // has fully expired and no timestop is running.
                            if (!timestopOn && timestopCooldownTicks[0] <= 0) {
                                timestopCharge[0] = Math.min(timestopCharge[0] + 1,
                                        GamePanel.TIMESTOP_CHARGE_REQUIRED);
                            }
                            // Bullet consumed: it can only hit once
                            panel.removeSprite(b);
                            bullets.remove(i);
                            bulletConsumed = true;
                            break;
                        }
                    }

                    // If the bullet was not consumed by a grunt, check mags.
                    // A mag survives up to 2 hits and is defeated on the 3rd;
                    // the bullet is always consumed on contact.
                    if (!bulletConsumed) {
                        for (int j = mags.size() - 1; j >= 0; j--) {
                            Mag m = mags.get(j);
                            boolean overlapX = bR > m.getBodyLeftWorld()
                                    && bL < m.getBodyRightWorld();
                            boolean overlapY = bB > m.getBodyTopWorld()
                                    && bT < m.getBodyBottomWorld();
                            if (overlapX && overlapY) {
                                if (m.hit()) {
                                    // Mag defeated: remove it from the world and list
                                    panel.removeSprite(m);
                                    mags.remove(j);
                                    // Defeating an enemy charges the timestop
                                    // ultimate by one. Charging only accrues once
                                    // the post-use cooldown has fully expired and
                                    // no timestop is running.
                                    if (!timestopOn
                                            && timestopCooldownTicks[0] <= 0) {
                                        timestopCharge[0] = Math.min(
                                                timestopCharge[0] + 1,
                                                GamePanel.TIMESTOP_CHARGE_REQUIRED);
                                    }
                                }
                                // Bullet consumed: it can only hit once
                                panel.removeSprite(b);
                                bullets.remove(i);
                                break;
                            }
                        }
                    }
                }

                // Scroll the camera so the player stays centered horizontally,
                // clamped to the world so we never show past the level edges.
                double cameraX = px + player.getWidth() / 2.0 - VIEW_WIDTH / 2.0;
                cameraX = Math.max(0, Math.min(cameraX, stage.getLevelWidth() - VIEW_WIDTH));
                panel.setCameraX(cameraX);

                panel.repaint();
            }).start();

            // Set up the frame parameters and make visible. pack() sizes the
            // window so the panel's content area is exactly the preferred
            // viewport size, which must match the world height the Stage used.
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            // Give the panel keyboard focus so it receives key events
            panel.requestFocusInWindow();
        });
    }
}