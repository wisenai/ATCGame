import java.awt.*;

class Obstacle
{
    // 0 = bird  2 = cloud  3 = tornado (i skipped 1 on accident)
    static final int BIRD = 0;
    static final int CLOUD = 2;
    static final int TORNADO = 3;

    double x;
    double y;
    double vx;
    double vy;
    int type;
    int radius;
    int age;        // only used for bird wing flap

    public Obstacle(double startX, double startY, double startVx, double startVy, int kind)
    {
        x = startX;
        y = startY;
        vx = startVx;
        vy = startVy;
        type = kind;
        age = 0;

        if (kind == BIRD)          radius = 6;
        else if (kind == CLOUD)    radius = 30;
        else if (kind == TORNADO)  radius = 16;
    }

    public void update()
    {
        age = age + 1;
        x = x + vx;
        y = y + vy;
    }

    public void draw(Graphics2D g2)
    {
        int cx = (int) x;
        int cy = (int) y;

        if (type == BIRD)
        {
            // bird wings flap up and down
            int flap = (age / 6) % 2;
            g2.setColor(new Color(35, 35, 35));
            if (flap == 0)
            {
                g2.fillRect(cx - 6, cy - 1, 5, 2);
                g2.fillRect(cx + 1, cy - 1, 5, 2);
            } else {
                g2.fillRect(cx - 6, cy - 2, 5, 2);
                g2.fillRect(cx + 1, cy - 2, 5, 2);
            }
            g2.fillRect(cx - 1, cy - 1, 2, 2);
        }
        else if (type == CLOUD)
        {
            // storm cloud - just rectangles, doesnt change
            g2.setColor(new Color(100, 100, 120));
            g2.fillRect(cx - 30, cy - 12, 60, 22);
            g2.fillRect(cx - 22, cy - 20, 44, 30);
            g2.fillRect(cx - 14, cy - 24, 30, 36);
            g2.setColor(new Color(70, 70, 95));
            g2.fillRect(cx - 26, cy + 4, 50, 8);
            // lightning bolt always drawn the same way
            g2.setColor(Color.YELLOW);
            g2.fillRect(cx - 2, cy - 4, 3, 12);
            g2.fillRect(cx, cy + 6, 3, 6);
        }
        else if (type == TORNADO)
        {
            // tornado shape - gray bars stacked, doesnt move or animate
            g2.setColor(new Color(80, 80, 90));
            g2.fillRect(cx - 6, cy - 14, 12, 4);
            g2.setColor(new Color(90, 90, 100));
            g2.fillRect(cx - 9, cy - 8, 18, 4);
            g2.setColor(new Color(100, 100, 110));
            g2.fillRect(cx - 12, cy - 2, 24, 4);
            g2.setColor(new Color(110, 110, 120));
            g2.fillRect(cx - 14, cy + 4, 28, 4);
            g2.setColor(new Color(120, 120, 130));
            g2.fillRect(cx - 16, cy + 10, 32, 4);
        }
    }
}
