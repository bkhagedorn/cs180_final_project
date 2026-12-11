import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import javax.swing.*;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;

    // The player sprite, remembered so it can be blinked during invincibility.
    private Sprite playerSprite;
    // True while the player is in its post-hit invincibility window; the
    // player sprite blinks on screen for the duration.
    private boolean invincible = false;

    // Horizontal camera offset in pixels. The world is drawn shifted left by
    // this amount so the player stays roughly centered as it moves right,
    // turning the panel into a side-scrolling viewport over a wider level.
    private double cameraX = 0;

    // Maximum hits the player can take before the game is lost
    private static final int MAX_PLAYER_HEALTH = 3;
    // Current health of the player; updated via setPlayerHealth from Main
    private int playerHealth = MAX_PLAYER_HEALTH;
    // Set to true once the player's health reaches 0; the HUD shows a game-over
    // overlay and the movement timer in Main stops advancing the player.
    private boolean gameOver = false;

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        setFocusable(true);
        setBackground(color);

        // Sets a basic time that calls repaint on a set interval
        new Timer(64, e -> {
            repaint();
        }).start();
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    // Method to remove a sprite from the game panel (e.g. a bullet that has
    // left the level and should no longer be drawn or tracked)
    public void removeSprite(Sprite s) {
        this.sprites.remove(s);
    }

    // Sets the horizontal camera offset used to scroll the world
    public void setCameraX(double cameraX) {
        this.cameraX = cameraX;
    }

    // Returns the current horizontal camera offset
    public double getCameraX() {
        return this.cameraX;
    }

    // Sets the player's current health (called from Main when the player takes damage).
    // Clamped to the range [0, MAX_PLAYER_HEALTH].
    public void setPlayerHealth(int health) {
        this.playerHealth = Math.max(0, Math.min(health, MAX_PLAYER_HEALTH));
    }

    // Returns the player's current health
    public int getPlayerHealth() {
        return this.playerHealth;
    }

    // Sets the game-over flag; when true, an overlay is drawn on top of the world.
    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    // Remembers the player sprite so paintComponent can blink it during i-frames.
    public void setPlayerSprite(Sprite playerSprite) {
        this.playerSprite = playerSprite;
    }

    // Sets the player's invincibility flag; while true the player blinks.
    public void setInvincible(boolean invincible) {
        this.invincible = invincible;
    }

    // Returns the player's invincibility flag.
    public boolean isInvincible() {
        return this.invincible;
    }

    // Returns whether the game is over
    public boolean isGameOver() {
        return this.gameOver;
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        // --- World layer (shifted by camera offset) ---
        g2.translate(-cameraX, 0);

        // While the player is invincible, blink it by skipping the draw on
        // alternating repaints (~6.25 Hz at a 64 ms timer), a classic i-frame cue.
        boolean skipPlayer = invincible
                && (System.nanoTime() / (64_000_000L) % 2L == 0L);

        for (Sprite s : sprites) {
            if (s == playerSprite && skipPlayer) {
                continue;
            }
            s.draw(g2, s.getX(), s.getY(), getWidth(), getHeight());
        }

        // --- HUD layer (screen space, not affected by camera scroll) ---
        g2.setTransform(new AffineTransform());
        drawHealthIndicator(g2);
        if (gameOver) {
            drawGameOver(g2);
        }
    }

    // Draws a centered "GAME OVER" message over a dimmed backdrop.
    private void drawGameOver(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 48));
        FontMetrics fm = g2.getFontMetrics();
        String msg = "GAME OVER";
        int x = (getWidth() - fm.stringWidth(msg)) / 2;
        int y = getHeight() / 2 + fm.getAscent() / 3;
        g2.drawString(msg, x, y);
    }

    // Draws the player's health as a row of heart icons in the top-right corner.
    // Filled red hearts represent remaining health; faded hearts represent lost health.
    private void drawHealthIndicator(Graphics2D g2) {
        final int margin = 16;
        final int pad = 8;

        g2.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();

        // Build the full "HP: ♥♥♥" string to measure total width
        StringBuilder sb = new StringBuilder("HP: ");
        for (int i = 0; i < MAX_PLAYER_HEALTH; i++) {
            sb.append("\u2665");
        }
        String fullStr = sb.toString();
        int strWidth = fm.stringWidth(fullStr);
        int strHeight = fm.getHeight();

        int bgX = getWidth() - strWidth - margin - pad;
        int bgY = margin;

        // Semi-transparent background pill for readability over any game art
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRoundRect(bgX, bgY, strWidth + pad * 2, strHeight + pad, 12, 12);

        // "HP:" label in white
        g2.setColor(Color.WHITE);
        int textX = bgX + pad;
        int textY = bgY + fm.getAscent();
        g2.drawString("HP: ", textX, textY);
        textX += fm.stringWidth("HP: ");

        // Hearts: red for remaining health, faded for lost health
        for (int i = 0; i < MAX_PLAYER_HEALTH; i++) {
            g2.setColor(i < playerHealth
                    ? new Color(220, 40, 60)
                    : new Color(255, 255, 255, 90));
            g2.drawString("\u2665", textX, textY);
            textX += fm.stringWidth("\u2665");
        }
    }

}


