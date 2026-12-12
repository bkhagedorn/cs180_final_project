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

    // True while the speed-boost ability is active; the HUD shows a boost bar.
    private boolean boostActive = false;
    // True when the speed boost is available (not active, not on cooldown).
    private boolean boostReady = true;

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

    // Set to true once the player presses Enter on the title screen. While
    // false, the panel draws a title overlay and the world stays frozen.
    private boolean started = false;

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

    // Sets whether the speed boost is currently active (drives the HUD bar).
    public void setBoostActive(boolean boostActive) {
        this.boostActive = boostActive;
    }

    // Sets whether the speed boost is available (off cooldown, not active).
    public void setBoostReady(boolean boostReady) {
        this.boostReady = boostReady;
    }

    // Returns whether the game is over
    public boolean isGameOver() {
        return this.gameOver;
    }

    // Sets the started flag; while false a title screen is drawn and the
    // world is not advanced.
    public void setStarted(boolean started) {
        this.started = started;
    }

    // Returns whether the game has started (Enter pressed on the title screen).
    public boolean isStarted() {
        return this.started;
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        // Before the game starts, draw only the title screen over the world.
        if (!started) {
            drawTitleScreen(g2);
            return;
        }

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
        drawBoostIndicator(g2);
        if (gameOver) {
            drawGameOver(g2);
        }
    }

    // Draws the title screen: a full-panel gradient backdrop, the game name
    // "Spooter." centered, and a blinking "Press Enter to Start" prompt below.
    private void drawTitleScreen(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        GradientPaint bg = new GradientPaint(
                0, 0, new Color(20, 24, 82), w, h, new Color(74, 20, 110));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        // Game title, centered horizontally and slightly above vertical center.
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 72));
        FontMetrics tfm = g2.getFontMetrics();
        String title = "Spooter.";
        int titleX = (w - tfm.stringWidth(title)) / 2;
        int titleY = h / 2 - tfm.getDescent();
        g2.drawString(title, titleX, titleY);

        // Start prompt, centered below the title.
        g2.setFont(new Font("Arial", Font.PLAIN, 28));
        FontMetrics pfm = g2.getFontMetrics();
        String prompt = "Press Enter to Start";
        int promptX = (w - pfm.stringWidth(prompt)) / 2;
        int promptY = titleY + pfm.getHeight() + 24;
        g2.drawString(prompt, promptX, promptY);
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

    // Draws the speed-boost ability state in the top-left corner. When the
    // boost is active a bright yellow "BOOST!" label shows; when ready a
    // green "[Z] BOOST" label shows; during cooldown a gray label shows.
    private void drawBoostIndicator(Graphics2D g2) {
        final int margin = 16;
        final int pad = 8;

        g2.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();

        String label;
        Color accent;
        if (boostActive) {
            label = "\u26A1 BOOST!";
            accent = new Color(255, 210, 60);
        } else if (boostReady) {
            label = "[Z] BOOST";
            accent = new Color(90, 220, 120);
        } else {
            label = "[Z] COOLDOWN";
            accent = new Color(150, 150, 150);
        }

        int strWidth = fm.stringWidth(label);
        int strHeight = fm.getHeight();

        // Semi-transparent background pill for readability over any game art
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRoundRect(margin, margin, strWidth + pad * 2, strHeight + pad, 12, 12);

        g2.setColor(accent);
        g2.drawString(label, margin + pad, margin + pad / 2 + fm.getAscent());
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


