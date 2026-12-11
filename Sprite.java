import java.awt.*;

/**
 * Interface Sprite
 * Default methods to implement 2d sprite objects
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public interface Sprite {

    // Draw method -> allows inheritors to call draw
    void draw(Graphics2D g, double x, double y, int frameW, int frameH);

    // Allows inheritors to have getX and Y methods
    double getX();

    double getY();

    // Allows inheritors to update their x and y position (e.g. for keyboard movement)
    void setX(double x);

    void setY(double y);

    // Allows inheritors to report their pixel height (e.g. for boundary collision)
    int getHeight();

    // Allows inheritors to report their pixel width (e.g. for side collision)
    int getWidth();
}

