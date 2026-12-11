import java.awt.*;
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

    // Horizontal camera offset in pixels. The world is drawn shifted left by
    // this amount so the player stays roughly centered as it moves right,
    // turning the panel into a side-scrolling viewport over a wider level.
    private double cameraX = 0;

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

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        // Shift the whole world left by the camera offset so the level scrolls
        g2.translate(-cameraX, 0);
        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw(g2, s.getX(), s.getY(), getWidth(), getHeight());
        }
    }

}


