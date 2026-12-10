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
    private static final int MOVE_STEP = 4;

    // Interval (ms) between movement ticks; matches smooth continuous motion
    private static final int MOVE_INTERVAL = 16;

    // Downward acceleration applied to the player's vertical velocity each tick
    private static final double GRAVITY = 0.5;

    // Maximum downward speed (pixels/tick) so the player doesn't accelerate forever
    private static final double TERMINAL_VELOCITY = 12;

    // Upward velocity given to the player when it jumps (negative = up)
    private static final double JUMP_VELOCITY = -15;

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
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

            // Add the player PixelSprite to the GamePanel
            // Courtesy of Veronica Choulga
            // The idle sheet is shown while standing still; the move sheet's
            // frames are cycled while the player is moving.
            PixelSprite player = new PixelSprite("player_idle.png", "player_move.png", 400, 100);
            panel.addSprite(player);

            // Track which arrow keys are currently held down so movement is
            // continuous and not limited by the OS keyboard auto-repeat delay.
            java.util.Set<Integer> heldKeys = new java.util.HashSet<>();

            // KeyListener records arrow key presses/releases in heldKeys
            panel.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int code = e.getKeyCode();
                    if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_RIGHT
                            || code == KeyEvent.VK_UP || code == KeyEvent.VK_DOWN) {
                        heldKeys.add(code);
                    }
                }

                @Override
                public void keyReleased(KeyEvent e) {
                    heldKeys.remove(e.getKeyCode());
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
                if (heldKeys.contains(KeyEvent.VK_LEFT)) {
                    player.setX(player.getX() - MOVE_STEP);
                    // Facing follows the last horizontal movement key pressed
                    player.setFacingLeft(true);
                }
                if (heldKeys.contains(KeyEvent.VK_RIGHT)) {
                    player.setX(player.getX() + MOVE_STEP);
                    player.setFacingLeft(false);
                }

                // The bottom-of-screen boundary. The player's y is the top-left
                // corner of the sprite, so the lowest y that keeps the whole sprite
                // on-screen is the panel height minus the sprite's own height.
                double ground = panel.getHeight() - player.getHeight();
                boolean onGround = player.getY() >= ground;

                // The UP arrow now performs a jump, but only when the player is
                // standing on the ground, so jumps can't be chained mid-air.
                if (heldKeys.contains(KeyEvent.VK_UP) && onGround) {
                    velocityY[0] = JUMP_VELOCITY;
                    onGround = false;
                }

                // Apply gravity: accelerate downward, capped at terminal velocity.
                velocityY[0] = Math.min(velocityY[0] + GRAVITY, TERMINAL_VELOCITY);

                // Integrate velocity into position.
                double newY = player.getY() + velocityY[0];

                // Collision with the ground: stop falling and zero the velocity.
                if (newY >= ground) {
                    newY = ground;
                    velocityY[0] = 0;
                }
                // Keep the player from flying above the top of the panel.
                else if (newY < 0) {
                    newY = 0;
                    velocityY[0] = 0;
                }
                player.setY(newY);

                panel.repaint();
            }).start();

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.setVisible(true);

            // Give the panel keyboard focus so it receives key events
            panel.requestFocusInWindow();
        });
    }
}