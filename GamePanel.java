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

    // The player sprite, remembered so it can be blinked during invincibility
    // and so the boost afterimage trail can read its facing.
    private PixelSprite playerSprite;
    // True while the player is in its post-hit invincibility window; the
    // player sprite blinks on screen for the duration.
    private boolean invincible = false;

    // Number of fading ghost copies drawn behind the player while boosting.
    private static final int BOOST_TRAIL_COUNT = 5;
    // Horizontal gap (pixels) between successive ghost copies.
    private static final int BOOST_TRAIL_SPACING = 12;
    // Opacity of the ghost copy nearest the player; later copies fade out.
    private static final float BOOST_TRAIL_MAX_ALPHA = 0.45f;

    // True while the speed-boost ability is active; the HUD shows a boost bar.
    private boolean boostActive = false;
    // True when the speed boost is available (not active, not on cooldown).
    private boolean boostReady = true;

    // True while the slow-bubble ability is active; the world shows a light
    // blue bubble around the player and the HUD shows the ability state.
    private boolean slowActive = false;
    // True when the slow bubble is available (not active, not on cooldown).
    private boolean slowReady = true;
    // Radius (pixels) of the slow bubble, also used as the ability's effect
    // radius so the drawn circle matches the area where enemies are slowed.
    public static final int SLOW_BUBBLE_RADIUS = 200;

    // Enemies defeated required to fully charge the timestop ultimate. The
    // charge increments on each enemy kill and must reach this value before
    // the ability can be activated with the C key.
    public static final int TIMESTOP_CHARGE_REQUIRED = 15;
    // Current timestop charge, 0..TIMESTOP_CHARGE_REQUIRED. Mirrored here from
    // Main so the HUD can show a progress bar; the gameplay truth lives in Main.
    private int timestopCharge = 0;
    // True while the timestop ultimate is active; the world is tinted and all
    // non-player sprites are frozen.
    private boolean timestopActive = false;
    // True when the timestop can be activated (fully charged, not active, not
    // on cooldown). Drives the HUD label color.
    private boolean timestopReady = false;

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

    // Set to true once the player has cleared the final stage; the HUD shows a
    // victory overlay and the movement timer in Main stops advancing the player.
    private boolean victory = false;

    // Set to true once the player presses Enter on the title screen. While
    // false, the panel draws a title overlay and the world stays frozen.
    private boolean started = false;

    // Monotonic start time for the play-time HUD timer, captured the moment the
    // player leaves the title screen (see setStarted) so the counter only runs
    // during actual play. Uses System.nanoTime() for a clock-immune source.
    private long playStartNanos = 0;
    // Elapsed play time (ms) frozen at the instant of game over, or -1 while the
    // timer is still running. Set in setGameOver so the counter stops once the
    // player stops playing rather than continuing to climb on the game-over screen.
    private long frozenPlayMillis = -1;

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

    // Removes every sprite from the panel. Used when transitioning between
    // stages so the old level's platforms and leftover enemies are cleared
    // before the next stage's sprites are added in the correct draw order.
    public void clearSprites() {
        this.sprites.clear();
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
    // On the transition into game over, the play-time timer is frozen at its
    // current value so the counter stops climbing while the overlay is shown.
    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
        if (gameOver && frozenPlayMillis < 0 && started) {
            frozenPlayMillis = System.nanoTime() - playStartNanos;
        }
    }

    // Remembers the player sprite so paintComponent can blink it during i-frames
    // and draw the boost afterimage trail behind it.
    public void setPlayerSprite(PixelSprite playerSprite) {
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

    // Sets whether the slow bubble is currently active (drives the bubble and
    // the HUD indicator).
    public void setSlowActive(boolean slowActive) {
        this.slowActive = slowActive;
    }

    // Sets whether the slow bubble is available (off cooldown, not active).
    public void setSlowReady(boolean slowReady) {
        this.slowReady = slowReady;
    }

    // Sets the current timestop charge (0..TIMESTOP_CHARGE_REQUIRED), mirrored
    // from Main so the HUD can render the charge bar. Clamped to the valid range.
    public void setTimestopCharge(int charge) {
        this.timestopCharge = Math.max(0,
                Math.min(charge, TIMESTOP_CHARGE_REQUIRED));
    }

    // Returns the current timestop charge.
    public int getTimestopCharge() {
        return this.timestopCharge;
    }

    // Sets whether the timestop ultimate is currently active (drives the
    // on-screen freeze tint and the HUD indicator).
    public void setTimestopActive(boolean timestopActive) {
        this.timestopActive = timestopActive;
    }

    // Sets whether the timestop can be activated (fully charged, off cooldown).
    public void setTimestopReady(boolean timestopReady) {
        this.timestopReady = timestopReady;
    }

    // Returns whether the timestop ultimate is currently active. Other game
    // logic (e.g. Main) does not rely on this, but it keeps the flag readable.
    public boolean isTimestopActive() {
        return this.timestopActive;
    }

    // Returns whether the game is over
    public boolean isGameOver() {
        return this.gameOver;
    }

    // Sets the victory flag; when true a "level complete / you win" overlay is
    // drawn on top of the world. Mirrors setGameOver but for the win state.
    public void setVictory(boolean victory) {
        this.victory = victory;
        // On the transition into victory, freeze the play-time timer just like
        // game over so the counter stops once the player has finished.
        if (victory && frozenPlayMillis < 0 && started) {
            frozenPlayMillis = System.nanoTime() - playStartNanos;
        }
    }

    // Returns whether the player has cleared the final stage
    public boolean isVictory() {
        return this.victory;
    }

    // Resets the play-time timer to zero and resumes counting, used when the
    // player restarts after a game over or victory so a fresh run begins with a
    // clean clock rather than the frozen value left from the previous run.
    public void resetPlayTimer() {
        this.playStartNanos = System.nanoTime();
        this.frozenPlayMillis = -1;
    }

    // Sets the started flag; while false a title screen is drawn and the
    // world is not advanced. On the transition into play, the play-time timer
    // starts counting from this moment so it only reflects actual gameplay.
    public void setStarted(boolean started) {
        // Capture the start time only on the first transition to "started".
        if (started && !this.started) {
            this.playStartNanos = System.nanoTime();
            this.frozenPlayMillis = -1;
        }
        this.started = started;
    }

    // Returns the elapsed play time in milliseconds since the game started, or
    // the frozen value once the game is over. Before the game has started there
    // is no meaningful duration, so this reports 0.
    public long getElapsedPlayMillis() {
        if (!started) {
            return 0;
        }
        if (frozenPlayMillis >= 0) {
            return frozenPlayMillis / 1_000_000L;
        }
        return (System.nanoTime() - playStartNanos) / 1_000_000L;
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
            if (s == playerSprite) {
                // While boosting, stream fading ghost copies behind the player to
                // visualize the speed. Drawn first so the real player sits on top.
                if (boostActive && playerSprite != null) {
                    drawBoostAfterimage(g2);
                }
                if (skipPlayer) {
                    continue;
                }
            }
            s.draw(g2, s.getX(), s.getY(), getWidth(), getHeight());
        }

        // Draw the slow-bubble overlay in world space, on top of the sprites,
        // so its radius visibly encloses the enemies it is slowing.
        if (slowActive && playerSprite != null) {
            drawSlowBubble(g2);
        }

        // --- HUD layer (screen space, not affected by camera scroll) ---
        g2.setTransform(new AffineTransform());
        // While the timestop ultimate is active, wash the whole viewport with a
        // cold tint and a glowing border to signal that the world is frozen.
        if (timestopActive) {
            drawTimestopOverlay(g2);
        }
        drawHealthIndicator(g2);
        drawBoostIndicator(g2);
        drawSlowIndicator(g2);
        drawTimestopIndicator(g2);
        drawTimer(g2);
        if (gameOver) {
            drawGameOver(g2);
        } else if (victory) {
            drawVictory(g2);
        }
    }

    // Draws a centered "YOU WIN" / final-stage-cleared message over a dimmed
    // backdrop, shown once the player has finished the last stage.
    private void drawVictory(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRect(0, 0, getWidth(), getHeight());

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 48));
        FontMetrics fm = g2.getFontMetrics();
        String msg = "YOU WIN!";
        int x = (getWidth() - fm.stringWidth(msg)) / 2;
        int y = getHeight() / 2 + fm.getAscent() / 3;
        g2.drawString(msg, x, y);

        // Restart prompt, centered just below the victory message.
        g2.setFont(new Font("Arial", Font.PLAIN, 28));
        FontMetrics pf = g2.getFontMetrics();
        String restart = "Press R to Restart";
        int rx = (getWidth() - pf.stringWidth(restart)) / 2;
        g2.drawString(restart, rx, y + pf.getHeight() + 12);
    }

    // Draws the title screen: a full-panel gradient backdrop, the game name
    // "Spooter.", the goal of the game (reaching the end of stage 3), a list of
    // the player's controls, and a "Press Enter to Start" prompt near the bottom.
    private void drawTitleScreen(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        int cx = w / 2;

        GradientPaint bg = new GradientPaint(
                0, 0, new Color(20, 24, 82), w, h, new Color(74, 20, 110));
        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        // Game title, centered horizontally near the top of the screen.
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Arial", Font.BOLD, 64));
        FontMetrics tfm = g2.getFontMetrics();
        int titleY = 60 + tfm.getAscent();
        drawCenteredText(g2, "Spooter.", cx, titleY);

        // Goal of the game, highlighted just beneath the title.
        g2.setFont(new Font("Arial", Font.BOLD, 24));
        FontMetrics gfm = g2.getFontMetrics();
        int goalY = titleY + gfm.getHeight() + 8;
        g2.setColor(new Color(255, 220, 120));
        drawCenteredText(g2, "Goal: Reach the end of Stage 3 to win!", cx, goalY);

        // Controls header.
        g2.setFont(new Font("Arial", Font.BOLD, 22));
        FontMetrics chfm = g2.getFontMetrics();
        int headerY = goalY + chfm.getHeight() + 18;
        g2.setColor(Color.WHITE);
        drawCenteredText(g2, "Controls", cx, headerY);

        // Control lines, listed as a centered block. Mirrors the key bindings
        // wired up in Main's KeyListener.
        String[] lines = {
            "\u2190 / \u2192   Move",
            "\u2191   Jump",
            "Space   Shoot",
            "Z   Speed Boost",
            "X   Slow Bubble",
            "C   Time Stop (charge by defeating 15 enemies)",
            "R   Restart (after Game Over or Victory)",
        };
        g2.setFont(new Font("Arial", Font.PLAIN, 20));
        FontMetrics lfm = g2.getFontMetrics();
        int lineY = headerY + lfm.getHeight() + 6;
        g2.setColor(new Color(220, 220, 230));
        for (String line : lines) {
            drawCenteredText(g2, line, cx, lineY);
            lineY += lfm.getHeight();
        }

        // Start prompt, centered near the bottom of the screen.
        g2.setFont(new Font("Arial", Font.BOLD, 28));
        g2.setColor(Color.WHITE);
        drawCenteredText(g2, "Press Enter to Start", cx, h - 40);
    }

    // Draws a single line of text horizontally centered on centerX, using the
    // caller's current font/color, with baselineY as the text baseline.
    private void drawCenteredText(Graphics2D g2, String text, int centerX, int baselineY) {
        FontMetrics fm = g2.getFontMetrics();
        int x = centerX - fm.stringWidth(text) / 2;
        g2.drawString(text, x, baselineY);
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

        // Restart prompt, centered just below the game-over message.
        g2.setFont(new Font("Arial", Font.PLAIN, 28));
        FontMetrics pf = g2.getFontMetrics();
        String restart = "Press R to Restart";
        int rx = (getWidth() - pf.stringWidth(restart)) / 2;
        g2.drawString(restart, rx, y + pf.getHeight() + 12);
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

    // Draws the light-blue slow bubble as a translucent filled circle with a
    // brighter rim, centered on the player's visible body in world space. Its
    // radius is SLOW_BUBBLE_RADIUS, matching the area where enemies are slowed.
    private void drawSlowBubble(Graphics2D g2) {
        // Center the bubble on the player's visible body, not the image box.
        double cx = playerSprite.getX() + playerSprite.getWidth() / 2.0;
        double cy = playerSprite.getY() + (playerSprite.getHeight()
                - playerSprite.getBottomPadding()) / 2.0;
        int r = SLOW_BUBBLE_RADIUS;

        Composite oldComp = g2.getComposite();
        // Soft translucent interior
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f));
        g2.setColor(new Color(120, 200, 255));
        g2.fillOval((int) (cx - r), (int) (cy - r), r * 2, r * 2);
        // Brighter rim outlining the radius
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
        g2.setColor(new Color(170, 225, 255));
        g2.setStroke(new BasicStroke(3f));
        g2.drawOval((int) (cx - r), (int) (cy - r), r * 2, r * 2);
        g2.setComposite(oldComp);
    }

    // Draws the slow-bubble ability state in the top-left corner, stacked below
    // the boost indicator. Active shows a blue "SLOW!" label; ready shows a
    // green "[X] SLOW"; during cooldown a gray label shows.
    private void drawSlowIndicator(Graphics2D g2) {
        final int margin = 16;
        final int pad = 8;
        // Stack this pill beneath the boost pill (which sits at the same margin).
        final int yOffset = 44;

        g2.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();

        String label;
        Color accent;
        if (slowActive) {
            label = "\u2744 SLOW!";
            accent = new Color(150, 215, 255);
        } else if (slowReady) {
            label = "[X] SLOW";
            accent = new Color(90, 220, 120);
        } else {
            label = "[X] COOLDOWN";
            accent = new Color(150, 150, 150);
        }

        int strWidth = fm.stringWidth(label);
        int strHeight = fm.getHeight();
        int top = margin + yOffset;

        // Semi-transparent background pill for readability over any game art
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRoundRect(margin, top, strWidth + pad * 2, strHeight + pad, 12, 12);

        g2.setColor(accent);
        g2.drawString(label, margin + pad, top + pad / 2 + fm.getAscent());
    }

    // Washes the whole viewport with a cold, desaturated tint and a glowing
    // edge-to-edge border while the timestop ultimate is active, so it is
    // unmistakable that the world (everything except the player) is frozen.
    // This always draws in screen space, independent of the camera scroll, and
    // fills the component's exact bounds so no part of the viewport is missed.
    private void drawTimestopOverlay(Graphics2D g2) {
        // Guarantee screen-space (identity) drawing so the tint maps 1:1 to the
        // viewport regardless of how the world layer left the transform.
        AffineTransform oldTx = g2.getTransform();
        g2.setTransform(new AffineTransform());

        // Use the precise component size (not the viewport constant) so the
        // tint still fully covers the window if it is ever resized.
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            g2.setTransform(oldTx);
            return;
        }

        Composite old = g2.getComposite();
        // Cold-blue wash across the entire viewport, strong enough to read as a
        // freeze effect over both bright sky and dark sprites.
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.32f));
        g2.setColor(new Color(140, 195, 255));
        g2.fillRect(0, 0, w, h);

        // Glowing border drawn flush with the true viewport edges. A thick outer
        // line plus a thinner bright inner line frame the whole screen edge to
        // edge so the freeze is clearly bounded on every side.
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.95f));
        g2.setStroke(new BasicStroke(8f));
        g2.setColor(new Color(120, 180, 255));
        g2.drawRect(0, 0, w - 1, h - 1);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(new Color(210, 238, 255));
        g2.drawRect(4, 4, w - 9, h - 9);

        g2.setComposite(old);
        g2.setTransform(oldTx);
    }

    // Draws the timestop ultimate's state in the top-left corner, stacked below
    // the slow indicator. While charging it shows a "[C]" progress bar toward
    // TIMESTOP_CHARGE_REQUIRED; when ready a green label invites activation;
    // while active a bright label shows; during cooldown a gray label shows.
    private void drawTimestopIndicator(Graphics2D g2) {
        final int margin = 16;
        final int pad = 8;
        // Stack this pill beneath the slow pill (which already stacks below boost).
        final int yOffset = 88;
        final int barWidth = 120;
        final int barHeight = 10;
        // Gap between the charge bar and its numeric readout ("12/15").
        final int readoutGap = 8;

        g2.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();

        String label;
        Color accent;
        boolean showBar = false;
        if (timestopActive) {
            label = "\u23F8 TIME STOP!";
            accent = new Color(190, 230, 255);
        } else if (timestopReady) {
            label = "[C] TIME STOP";
            accent = new Color(90, 220, 120);
        } else {
            // Not yet fully charged (there is no post-use cooldown).
            label = "[C] CHARGE";
            accent = new Color(150, 150, 150);
            showBar = true;
        }

        // Measure the small-font numeric readout up front so the pill can be
        // sized to contain the widest row (the bar + readout when charging).
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics smallFm = g2.getFontMetrics();
        String count = timestopCharge + "/" + TIMESTOP_CHARGE_REQUIRED;
        int readoutWidth = smallFm.stringWidth(count);

        int strWidth = fm.stringWidth(label);
        int strHeight = fm.getHeight();
        int top = margin + yOffset;

        // Row widths inside the pill; the background must fit the widest one so
        // nothing spills past the edge.
        int barRowWidth = showBar ? (barWidth + readoutGap + readoutWidth) : 0;
        int contentWidth = Math.max(strWidth, barRowWidth);

        // Semi-transparent background pill sized to its actual contents.
        int pillW = contentWidth + pad * 2;
        int pillH = strHeight + pad + (showBar ? barHeight + 6 : 0);
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRoundRect(margin, top, pillW, pillH, 12, 12);

        g2.setFont(new Font("Arial", Font.BOLD, 20));
        g2.setColor(accent);
        g2.drawString(label, margin + pad, top + pad / 2 + fm.getAscent());

        if (showBar) {
            int barX = margin + pad;
            int barY = top + pad / 2 + fm.getHeight() + 4;
            // Track
            g2.setColor(new Color(60, 60, 60));
            g2.fillRoundRect(barX, barY, barWidth, barHeight, 5, 5);
            // Fill proportional to current charge
            int filled = (int) Math.round((double) barWidth * timestopCharge
                    / TIMESTOP_CHARGE_REQUIRED);
            g2.setColor(new Color(190, 230, 255));
            g2.fillRoundRect(barX, barY, filled, barHeight, 5, 5);
            // Numeric readout like "12/15", vertically centered on the bar
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.setColor(Color.WHITE);
            g2.drawString(count, barX + barWidth + readoutGap,
                    barY + (barHeight - smallFm.getHeight()) / 2 + smallFm.getAscent());
        }
    }

    // Draws fading ghost copies of the player trailing behind it while the
    // speed boost is active. The trail streams opposite the facing direction
    // (the way the player is moving), with each successive ghost smaller and
    // more transparent for a motion-blur afterimage effect.
    private void drawBoostAfterimage(Graphics2D g2) {
        // Ghosts lag behind the facing direction: trailing left when moving
        // right, trailing right when moving left.
        double dir = playerSprite.isFacingLeft() ? 1 : -1;
        for (int i = 1; i <= BOOST_TRAIL_COUNT; i++) {
            double alpha = BOOST_TRAIL_MAX_ALPHA * (1.0 - (double) i / (BOOST_TRAIL_COUNT + 1));
            double offsetX = dir * BOOST_TRAIL_SPACING * i;
            playerSprite.drawAfterimage(g2, alpha, offsetX, 0);
        }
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

    // Draws the elapsed play time as a centered "MM:SS" pill at the top of the
    // screen. The timer only advances once the player has left the title screen
    // (see setStarted) and freezes when the game ends (see setGameOver), so it
    // always reflects how long the player has actually been playing.
    private void drawTimer(Graphics2D g2) {
        final int margin = 16;
        final int pad = 8;

        long totalSeconds = getElapsedPlayMillis() / 1000L;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        String label = String.format("\u23F1 %02d:%02d", minutes, seconds);

        g2.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics fm = g2.getFontMetrics();

        int strWidth = fm.stringWidth(label);
        int strHeight = fm.getHeight();
        int pillW = strWidth + pad * 2;
        int pillH = strHeight + pad;
        // Horizontally centered along the top edge, using the same top margin
        // as the other HUD pills.
        int x = (getWidth() - pillW) / 2;
        int y = margin;

        // Semi-transparent background pill for readability over any game art
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRoundRect(x, y, pillW, pillH, 12, 12);

        g2.setColor(Color.WHITE);
        g2.drawString(label, x + pad, y + pad / 2 + fm.getAscent());
    }

}


