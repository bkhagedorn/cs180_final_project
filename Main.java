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

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Applies one hit to the player: decrements the shared health counter,
     * pushes it to the panel for the HUD, and flags the game over once the
     * player has taken MAX_PLAYER_HEALTH hits. Called by collision logic
     * (e.g. when an enemy touches the player).
     */
    private static void takePlayerHit(GamePanel panel, int[] playerHealth) {
        if (panel.isGameOver()) {
            return;
        }
        playerHealth[0]--;
        panel.setPlayerHealth(playerHealth[0]);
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

            // Live bullets in the world. The KeyListener adds one on each
            // initial space press; the movement timer advances and removes them.
            java.util.List<Bullet> bullets = new java.util.ArrayList<>();

            // Player health. Stored in a one-element array so the movement
            // timer and the takePlayerHit helper can both mutate it.
            final int[] playerHealth = {MAX_PLAYER_HEALTH};
            panel.setPlayerHealth(playerHealth[0]);

            // Tracks whether the space bar is currently held so that only the
            // initial press fires a bullet (repeated auto-presses are ignored).
            // Stored in a one-element array so the inner classes can mutate it.
            final boolean[] spaceHeld = {false};

            // Track which arrow keys are currently held down so movement is
            // continuous and not limited by the OS keyboard auto-repeat delay.
            java.util.Set<Integer> heldKeys = new java.util.HashSet<>();

            // KeyListener records arrow key presses/releases in heldKeys
            panel.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int code = e.getKeyCode();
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
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    heldKeys.remove(e.getKeyCode());
                    // Clear the flag so the next space press fires again.
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                        spaceHeld[0] = false;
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
                // Once the game is over, stop advancing the world entirely.
                if (panel.isGameOver()) {
                    return;
                }

                // Bullet lifecycle: advance each bullet one tick, and remove any
                // that have traveled past the level's horizontal bounds. Iterate
                // in reverse so removing from the list is safe while looping.
                for (int i = bullets.size() - 1; i >= 0; i--) {
                    Bullet b = bullets.get(i);
                    b.move();
                    if (b.getX() < -BULLET_WIDTH || b.getX() > stage.getLevelWidth()) {
                        panel.removeSprite(b);
                        bullets.remove(i);
                    }
                }

                if (heldKeys.contains(KeyEvent.VK_LEFT)) {
                    player.setX(player.getX() - MOVE_STEP);
                    // Facing follows the last horizontal movement key pressed
                    player.setFacingLeft(true);
                }
                if (heldKeys.contains(KeyEvent.VK_RIGHT)) {
                    player.setX(player.getX() + MOVE_STEP);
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