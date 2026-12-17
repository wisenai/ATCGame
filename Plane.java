import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;

class Plane 
{
    double x;
    double y;
    double vx;
    double vy;
    double targetX;
    double targetY;
    boolean hasTarget;
    Color color;
    double speed = 1.4;
    // fuel is only used in level 4. fuelLeft counts down one per frame
    boolean hasFuel = false;
    int fuelLeft = 0;
    int fuelMax = 0;

    public Plane(double startX, double startY, double startVx, double startVy)
    {
        x = startX;
        y = startY;
        //velocity x and velocity y
        vx = startVx;
        vy = startVy;
        hasTarget = false;

        //random color selected
        Color[] colors = new Color[6];
        colors[0] = new Color(220, 60, 60); //red
        colors[1] = new Color(60, 130, 240); //blue
        colors[2] = new Color(240, 200, 50); //yellow
        colors[3] = new Color(170, 80, 220); //purple
        colors[4] = new Color(240, 130, 40); //orange
        colors[5] = new Color(60, 200, 200); //teal/aqua
        Random r = new Random();
        color = colors[r.nextInt(6)]; //picking random color out of these colors
    }

    public void giveFuel(int frames)
    {
        hasFuel = true;
        fuelLeft = frames;
        fuelMax = frames;
    }

    public boolean outOfFuel()
    {
        return hasFuel && fuelLeft <= 0;
    }

    public void update() 
    {
        if (hasFuel)
        {
            fuelLeft = fuelLeft - 1;
        }

        // if player clicked somewhere, move toward that spot
        if (hasTarget) 
        {
            double dx = targetX - x;
            double dy = targetY - y;
            double dist = Math.sqrt(dx*dx + dy*dy);
            if (dist < 6) 
            {
                // got there so stop
                hasTarget = false;
            } else {
                vx = (dx / dist) * speed;
                vy = (dy / dist) * speed;
            }
        }

        //update position by changing it by the velocity 
        x = x + vx;
        y = y + vy;
    }

    // draw plane - which way it points depends on vx and vy
    public void draw(Graphics2D g2, boolean isSelected) 
    {
        int cx = (int) x;
        int cy = (int) y;

        // white square if you clicked this plane
        if (isSelected) 
        {
            g2.setColor(Color.WHITE);
            g2.fillRect(cx - 16, cy - 16, 32, 32);
        }

        // see if plane is going more left/right or up/down
        String dir;
        if (Math.abs(vx) > Math.abs(vy)) 
        {
            if (vx >= 0) 
            {
                dir = "right";
            } else {
                dir = "left";
            }
        } else {
            if (vy >= 0) 
            {
                dir = "down";
            } else {
                dir = "up";
            }
        }

        // different rectangles for each direction

        if (dir.equals("right"))
        {
            g2.setColor(color);
            g2.fillRect(cx - 12, cy - 2, 24, 4);
            g2.fillRect(cx, cy - 11, 5, 23);
            g2.fillRect(cx - 9, cy - 5, 3, 11);
            g2.setColor(color.darker());
            g2.fillRect(cx + 8, cy - 2, 4, 4);
            g2.fillRect(cx - 12, cy - 1, 3, 2);
            g2.setColor(Color.BLACK);
            g2.fillRect(cx + 5, cy - 1, 3, 2);
        }
        if (dir.equals("left")) 
        {
            g2.setColor(color);
            g2.fillRect(cx - 12, cy - 2, 24, 4);
            g2.fillRect(cx - 5, cy - 11, 5, 23);
            g2.fillRect(cx + 6, cy - 5, 3, 11);
            g2.setColor(color.darker());
            g2.fillRect(cx - 12, cy - 2, 4, 4);
            g2.fillRect(cx + 9, cy - 1, 3, 2);
            g2.setColor(Color.BLACK);
            g2.fillRect(cx - 8, cy - 1, 3, 2);
        }
        if (dir.equals("down")) 
        {
            g2.setColor(color);
            g2.fillRect(cx - 2, cy - 12, 4, 24);
            g2.fillRect(cx - 11, cy, 23, 5);
            g2.fillRect(cx - 5, cy - 9, 11, 3);
            g2.setColor(color.darker());
            g2.fillRect(cx - 2, cy + 8, 4, 4);
            g2.fillRect(cx - 1, cy - 12, 2, 3);
            g2.setColor(Color.BLACK);
            g2.fillRect(cx - 1, cy + 5, 2, 3);
        }
        if (dir.equals("up")) 
        {
            g2.setColor(color);
            g2.fillRect(cx - 2, cy - 12, 4, 24);
            g2.fillRect(cx - 11, cy - 5, 23, 5);
            g2.fillRect(cx - 5, cy + 6, 11, 3);
            g2.setColor(color.darker());
            g2.fillRect(cx - 2, cy - 12, 4, 4);
            g2.fillRect(cx - 1, cy + 9, 2, 3);
            g2.setColor(Color.BLACK);
            g2.fillRect(cx - 1, cy - 8, 2, 3);
        }

        // fuel bar above the plane - green, then yellow, then blinking red when low
        if (hasFuel)
        {
            double fuelPart = Math.max(0, (double) fuelLeft / fuelMax);
            g2.setColor(Color.BLACK);
            g2.fillRect(cx - 13, cy - 21, 26, 6);
            if (fuelPart > 0.5)
            {
                g2.setColor(new Color(80, 230, 120));
            } else if (fuelPart > 0.25) {
                g2.setColor(new Color(255, 230, 80));
            } else if ((fuelLeft / 10) % 2 == 0) {
                g2.setColor(new Color(255, 60, 60));
            } else {
                g2.setColor(new Color(120, 20, 20));
            }
            g2.fillRect(cx - 12, cy - 20, (int) (24 * fuelPart), 4);
        }
    }
}
