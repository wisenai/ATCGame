import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;

public class ATCGame extends JPanel 
{
    //dimension
    int width;
    int height;
    int level;

    // main runway goes left to right
    int runwayY;
    int runwayLeft;
    int runwayRight;

    // angled runway for level 2 (second strip crosses the main one at an angle)
    int angX1;
    int angY1;
    int angX2;
    int angY2;
    // runway direction as a unit vector
    double angDirX;
    double angDirY;
    
    //arraylist of planes 

    ArrayList<Plane> planes = new ArrayList<Plane>();
    ArrayList<Boom> booms = new ArrayList<Boom>();
    ArrayList<Obstacle> obstacles = new ArrayList<Obstacle>();

    //default settings 
    Plane selectedPlane = null;
    int mouseX = 0;
    int mouseY = 0;
    int score = 0;
    int landedCount = 0;
    int crashedCount = 0;
    int frameCount = 0;
    int secondsPlayed = 0;
    int planeSpawnCounter = 0;
    int obstacleSpawnCounter = 0;
    boolean gameOver = false;
    boolean levelComplete = false;
    // how many seconds you play before each level ends (index = level, 0 = no goal, play until 6 crashes)
    int[] levelTimeGoals = {0, 30, 30, 30, 0};

    // wind for level 3 - pushes every plane a tiny bit each frame
    // it slowly changes direction by moving toward a new target vector
    double windX = 0;
    double windY = 0;
    double windTargetX = 0;
    double windTargetY = 0;
    double windPower = 0.35;
    int windShiftCounter = 0;

    // fuel for level 4 - every plane gets 25-35 seconds of fuel and crashes when it runs out
    int minFuelFrames = 1500;
    int extraFuelFrames = 600;

    //random number generator to spawn plane generation 
    Random rand = new Random();

    public void setupLevel(int gameLevel)
    {
        level = gameLevel;
        if (level >= 2)
        {
            width = 1104;
            height = 736;
            runwayY = 368;
            runwayLeft = 220;
            runwayRight = 884;
            // angled runway goes from lower-left to upper-right
            angX1 = 400;
            angY1 = 520;
            angX2 = 700;
            angY2 = 250;
            // normalize the runway vector so its length is 1
            double angDx = angX2 - angX1;
            double angDy = angY2 - angY1;
            double angLen = Math.sqrt(angDx * angDx + angDy * angDy);
            angDirX = angDx / angLen;
            angDirY = angDy / angLen;
        } else {
            width = 960;
            height = 640;
            runwayY = 320;
            runwayLeft = 200;
            runwayRight = 760;
            angX1 = 0;
            angY1 = 0;
            angX2 = 0;
            angY2 = 0;
            angDirX = 0;
            angDirY = 0;
        }

        // wind starts at a random angle in level 3 and up
        windX = 0;
        windY = 0;
        windTargetX = 0;
        windTargetY = 0;
        windShiftCounter = 0;
        if (level >= 3)
        {
            double startAngle = rand.nextDouble() * 2 * Math.PI;
            windX = Math.cos(startAngle) * windPower;
            windY = Math.sin(startAngle) * windPower;
            windTargetX = windX;
            windTargetY = windY;
        }

        setPreferredSize(new Dimension(width, height));
    }

    public ATCGame()
    {
        setupLevel(1);
        //timer from swing library, 16 milliseconds, 60 fps
        Timer timer = new Timer(16, new ActionListener() 
        {
            public void actionPerformed(ActionEvent e) 
            {
                updateGame();
                repaint();
            }
        });
        timer.start();
        
        //get user input
        addMouseListener(new MouseAdapter() 
        {
            public void mousePressed(MouseEvent e) 
            {
                handleClick(e.getX(), e.getY());
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() 
        {
            public void mouseMoved(MouseEvent e) 
            {
                mouseX = e.getX();
                mouseY = e.getY();
            }
        });
    }
    //click method
    public void handleClick(int clickX, int clickY) 
    {
        if (levelComplete)
        {
            startLevel(level + 1);
            return;
        }

        if (gameOver) 
        {
            resetGame();
            return;
        }

        if (selectedPlane == null) 
        {
            //when a click occurs and no plane selected
            //loop through all planes and check distance via distance formula 
            //if the plane is <20 pixels away from the click, it becomes selected
            for (int i = 0; i < planes.size(); i++) 
            {
                Plane p = planes.get(i);
                double dx = p.x - clickX;
                double dy = p.y - clickY;
                double dist = Math.sqrt(dx*dx + dy*dy);
                if (dist < 20) 
                {
                    selectedPlane = p;
                    //for debugging purposes
                    System.out.println("selected a plane");
                    return;
                }
            }
        } else {
            //already picked a plane so this click sets where it goes
            selectedPlane.targetX = clickX;
            selectedPlane.targetY = clickY;
            selectedPlane.hasTarget = true;
            selectedPlane = null;
        }
    }

    public void resetGame() 
    {
        //clear arrays and reset all variables
        planes.clear();
        booms.clear();
        obstacles.clear();
        score = 0;
        landedCount = 0;
        crashedCount = 0;
        frameCount = 0;
        selectedPlane = null;
        gameOver = false;
        levelComplete = false;
        secondsPlayed = 0;
        planeSpawnCounter = 0;
        obstacleSpawnCounter = 0;
    }

    public void startLevel(int newLevel)
    {
        setupLevel(newLevel);
        resetGame();
        JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(this);
        if (frame != null)
        {
            frame.setTitle("ATC - Level " + newLevel);
            frame.pack();
        }
    }

    public void spawnPlane() 
    {
        //plane spawning. first pick a side
        int side = rand.nextInt(4);
        double startX = 0;
        double startY = 0;
        double startVx = 0;
        double startVy = 0;
        //default speed
        double speed = 1.2 + secondsPlayed * 0.01;
        //remember top left is 0,0
        if (side == 0) 
        {
            // starts top, moving bottom
            startX = 40 + rand.nextInt(width - 80);
            startY = -20;
            //y velocity is positive, moves down
            startVy = speed;
        } else if (side == 1) {
            // starts right, moving left
            startX = width + 20;
            startY = 40 + rand.nextInt(height - 80);
            //x velocity is negative, moves to the left
            startVx = -speed;
        } else if (side == 2) {
            // starts bottom, moving up
            startX = 40 + rand.nextInt(width - 80);
            startY = height + 20;
            startVy = -speed;
        } else {
            // starts left, moving right
            startX = -20;
            startY = 40 + rand.nextInt(height - 80);
            startVx = speed;
        }
        Plane newPlane = new Plane(startX, startY, startVx, startVy);
        if (level >= 4)
        {
            newPlane.giveFuel(minFuelFrames + rand.nextInt(extraFuelFrames));
        }
        //add new plane to array list
        planes.add(newPlane);
    }

    public void updateGame() 
    {
        if (gameOver || levelComplete) 
        {
            return;
        }

        frameCount = frameCount + 1;
        
        // every 60 frames = 1 second
        if (frameCount % 60 == 0)
        {
            secondsPlayed = secondsPlayed + 1;
            score = score + 15;
        }

        // level 3+ wind shift - pick a new target every 4 seconds, drift toward it
        if (level >= 3)
        {
            windShiftCounter = windShiftCounter + 1;
            if (windShiftCounter >= 240)
            {
                windShiftCounter = 0;
                double newAngle = rand.nextDouble() * 2 * Math.PI;
                windTargetX = Math.cos(newAngle) * windPower;
                windTargetY = Math.sin(newAngle) * windPower;
            }
            // lerp toward the target wind vector
            windX = windX + (windTargetX - windX) * 0.02;
            windY = windY + (windTargetY - windY) * 0.02;
        }

        // no obstacles in level 1, they start in level 2
        if (level >= 2)
        {
            obstacleSpawnCounter = obstacleSpawnCounter + 1;
            int obstacleInterval = Math.max(60, 220 - secondsPlayed * 3);
            if (obstacleSpawnCounter >= obstacleInterval)
            {
                obstacleSpawnCounter = 0;
                spawnObstacle();
            }
        }

        // move obstacles and delete ones that left the screen
        ArrayList<Obstacle> obstaclesToRemove = new ArrayList<Obstacle>();
        for (int i = 0; i < obstacles.size(); i++)
        {
            Obstacle o = obstacles.get(i);
            o.update();
            if (o.x < -80 || o.x > width + 80 || o.y < -80 || o.y > height + 80)
            {
                obstaclesToRemove.add(o);
            }
        }
        for (int i = 0; i < obstaclesToRemove.size(); i++)
        {
            obstacles.remove(obstaclesToRemove.get(i));
        }

        // check if plane hit bird cloud or tornado
        checkObstacleCollisions();
        
        // spawn planes faster as game goes on
        planeSpawnCounter = planeSpawnCounter + 1;
        int planeInterval = Math.max(40, 150 - secondsPlayed * 2);
        if (planeSpawnCounter >= planeInterval)
        {
            planeSpawnCounter = 0;
            spawnPlane();
        }

        //removed planes on runway 
        ArrayList<Plane> planesToRemove = new ArrayList<Plane>();
        for (int i = 0; i < planes.size(); i++) 
        {
            Plane p = planes.get(i);
            p.speed = 1.4 + secondsPlayed * 0.01;
            p.update();

            // wind pushes the plane a little each frame (only level 3+)
            p.x = p.x + windX;
            p.y = p.y + windY;

            boolean landed = false;

            // level 1 and 2 - land on left/right ends of main runway (moving sideways)
            boolean inLeftZone = p.x > runwayLeft + 6 && p.x < runwayLeft + 24;
            boolean inRightZone = p.x > runwayRight - 24 && p.x < runwayRight - 6;
            boolean onMainRunway = (inLeftZone || inRightZone) && p.y > runwayY - 18 && p.y < runwayY + 18;
            boolean movingSideways = Math.abs(p.vx) > 0.8 && Math.abs(p.vy) < 0.5;
            if (onMainRunway && movingSideways)
            {
                landed = true;
            }

            // level 2+ - land on angled runway at either end, moving along it
            if (level >= 2)
            {
                double dx1 = p.x - angX1;
                double dy1 = p.y - angY1;
                double toEnd1 = Math.sqrt(dx1*dx1 + dy1*dy1);
                double dx2 = p.x - angX2;
                double dy2 = p.y - angY2;
                double toEnd2 = Math.sqrt(dx2*dx2 + dy2*dy2);
                boolean nearAngledEnd = toEnd1 < 22 || toEnd2 < 22;

                // dot product of velocity with runway direction = speed along runway
                // perpendicular dot product = sideways drift off the runway
                double along = p.vx * angDirX + p.vy * angDirY;
                double across = p.vx * (-angDirY) + p.vy * angDirX;
                boolean movingAlongAngled = Math.abs(along) > 0.8 && Math.abs(across) < 0.5;

                if (nearAngledEnd && movingAlongAngled)
                {
                    landed = true;
                }
            }

            if (landed) 
            {
                planesToRemove.add(p);
                booms.add(new Boom((int) p.x, (int) p.y, true));
                score = score + 150;
                landedCount = landedCount + 1;
            }
            // level 4 - out of fuel counts as a crash
            else if (p.outOfFuel())
            {
                planesToRemove.add(p);
                booms.add(new Boom((int) p.x, (int) p.y, false));
                crashedCount = crashedCount + 1;
                score = score - 200;
                if (score < 0)
                {
                    score = 0;
                }
                if (crashedCount >= 6)
                {
                    gameOver = true;
                }
            }
             //remove plane, but it goes off the screen. remove 25 from score 
            if (p.x < -40 || p.x > width + 40 || p.y < -40 || p.y > height + 40) 
            {
                planesToRemove.add(p);
                score = score - 30;
                if (score < 0) 
                {
                    score = 0;
                }
            }
        }
        //remove fom arraylist in order to preserve memory 
        for (int i = 0; i < planesToRemove.size(); i++) 
        {
            planes.remove(planesToRemove.get(i));
        }

        checkCrashes();

        ArrayList<Boom> boomsToRemove = new ArrayList<Boom>();
        for (int i = 0; i < booms.size(); i++) 
        {
            Boom b = booms.get(i);
            b.age = b.age + 1;
            //remove boom after 20
            if (b.age > 20) 
            {
                boomsToRemove.add(b);
            }
        }
        for (int i = 0; i < boomsToRemove.size(); i++) 
        {
            booms.remove(boomsToRemove.get(i));
        }

        // beat a level by surviving its time goal (last level has no goal)
        int timeGoal = levelTimeGoals[level];
        if (!gameOver && timeGoal > 0 && secondsPlayed >= timeGoal)
        {
            levelComplete = true;
        }
    }

    public void checkCrashes() 
    {
        for (int i = 0; i < planes.size(); i++) 
        {
            for (int j = i + 1; j < planes.size(); j++) 
            {
                //calculate distance between any 2 planes
                Plane a = planes.get(i);
                Plane b = planes.get(j);
                double dx = a.x - b.x;
                double dy = a.y - b.y;
                double dist = Math.sqrt(dx*dx + dy*dy);
                
                //if less than 18 pixels, crash. add a "false" boom
                if (dist < 18) 
                {
                    booms.add(new Boom((int) a.x, (int) a.y, false));
                    booms.add(new Boom((int) b.x, (int) b.y, false));
                    //remove crashed planes
                    planes.remove(j);
                    planes.remove(i);
                    crashedCount = crashedCount + 2;
                    //deduct score
                    score = score - 300;
                    if (score < 0) 
                    {
                        score = 0;
                    }
                    //ends game if crash count >6
                    if (crashedCount >= 6) 
                    {
                        gameOver = true;
                    }
                    return;
                }
            }
        }
    }

    
    public void spawnObstacle()
    {
        // random what spawns - bird is most common
        int roll = rand.nextInt(10);
        int kind;
        double speed;
        if (roll < 6)
        {
            kind = Obstacle.BIRD;
            speed = 2.0;
        } else if (roll < 9) {
            kind = Obstacle.CLOUD;
            speed = 0.4;
        } else {
            kind = Obstacle.TORNADO;
            speed = 0.3;
        }

        // spawn from edge of screen like planes do
        int side = rand.nextInt(4);
        double startX = 0;
        double startY = 0;
        double startVx = 0;
        double startVy = 0;

        if (side == 0)
        {
            startX = 40 + rand.nextInt(width - 80);
            startY = -40;
            startVy = speed;
        } else if (side == 1) {
            startX = width + 40;
            startY = 40 + rand.nextInt(height - 80);
            startVx = -speed;
        } else if (side == 2) {
            startX = 40 + rand.nextInt(width - 80);
            startY = height + 40;
            startVy = -speed;
        } else {
            startX = -40;
            startY = 40 + rand.nextInt(height - 80);
            startVx = speed;
        }
        obstacles.add(new Obstacle(startX, startY, startVx, startVy, kind));
    }

    public void checkObstacleCollisions()
    {
        ArrayList<Plane> planesToRemove = new ArrayList<Plane>();
        for (int i = 0; i < planes.size(); i++)
        {
            Plane p = planes.get(i);
            for (int j = 0; j < obstacles.size(); j++)
            {
                Obstacle o = obstacles.get(j);
                double dx = p.x - o.x;
                double dy = p.y - o.y;
                double dist = Math.sqrt(dx*dx + dy*dy);
                if (dist < o.radius + 8)
                {
                    planesToRemove.add(p);
                    booms.add(new Boom((int) p.x, (int) p.y, false));
                    crashedCount = crashedCount + 1;
                    score = score - 200;
                    if (score < 0)
                    {
                        score = 0;
                    }
                    if (crashedCount >= 6)
                    {
                        gameOver = true;
                    }
                    break;
                }
            }
        }
        for (int i = 0; i < planesToRemove.size(); i++)
        {
            planes.remove(planesToRemove.get(i));
        }
    }
    
    //plane design
    public void paintComponent(Graphics g) 
    {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        // bottom is setting green checkerboard (grass) background
        for (int row = 0; row < height; row = row + 32) 
        {
            for (int col = 0; col < width; col = col + 32) 
            {
                if (((row / 32) + (col / 32)) % 2 == 0)
                {
                    g2.setColor(new Color(108, 180, 88));
                } else {
                    g2.setColor(new Color(86, 162, 70));
                }
                g2.fillRect(col, row, 32, 32);
            }
        }
        //bottom is gray runway
        g2.setColor(new Color(140, 140, 140));
        g2.fillRect(runwayLeft, runwayY - 24, runwayRight - runwayLeft, 48);
        //bottom is the darker gray runway stuff
        g2.setColor(new Color(90, 90, 90));
        g2.fillRect(runwayLeft, runwayY - 24, runwayRight - runwayLeft, 3);
        g2.fillRect(runwayLeft, runwayY + 21, runwayRight - runwayLeft, 3);
        //bottom is the yellow middle line
        g2.setColor(new Color(255, 230, 80));
        for (int stripeX = runwayLeft + 30; stripeX < runwayRight - 30; stripeX = stripeX + 40) 
        {
            g2.fillRect(stripeX, runwayY - 3, 24, 6);
        }
        //bottom is the white stuff
        g2.setColor(Color.WHITE);
        g2.fillRect(runwayLeft + 6, runwayY - 18, 18, 3);
        g2.fillRect(runwayLeft + 6, runwayY - 11, 18, 3);
        g2.fillRect(runwayLeft + 6, runwayY - 4, 18, 3);
        g2.fillRect(runwayLeft + 6, runwayY + 3, 18, 3);
        g2.fillRect(runwayLeft + 6, runwayY + 10, 18, 3);
        g2.fillRect(runwayLeft + 6, runwayY + 17, 18, 3);
        g2.fillRect(runwayRight - 24, runwayY - 18, 18, 3);
        g2.fillRect(runwayRight - 24, runwayY - 11, 18, 3);
        g2.fillRect(runwayRight - 24, runwayY - 4, 18, 3);
        g2.fillRect(runwayRight - 24, runwayY + 3, 18, 3);
        g2.fillRect(runwayRight - 24, runwayY + 10, 18, 3);
        g2.fillRect(runwayRight - 24, runwayY + 17, 18, 3);

        // angled runway shows in level 2 and up
        if (level >= 2)
        {
            int midX = (angX1 + angX2) / 2;
            int midY = (angY1 + angY2) / 2;
            double angLen = Math.sqrt((angX2 - angX1) * (angX2 - angX1) + (angY2 - angY1) * (angY2 - angY1));
            double ang = Math.atan2(angY2 - angY1, angX2 - angX1);
            int halfLen = (int) (angLen / 2);

            g2.translate(midX, midY);
            g2.rotate(ang);

            g2.setColor(new Color(140, 140, 140));
            g2.fillRect(-halfLen, -24, (int) angLen, 48);
            g2.setColor(new Color(90, 90, 90));
            g2.fillRect(-halfLen, -24, (int) angLen, 3);
            g2.fillRect(-halfLen, 21, (int) angLen, 3);
            g2.setColor(new Color(255, 230, 80));
            for (int stripe = -halfLen + 30; stripe < halfLen - 30; stripe = stripe + 40)
            {
                g2.fillRect(stripe, -3, 24, 6);
            }
            g2.setColor(Color.WHITE);
            g2.fillRect(-halfLen + 6, -18, 18, 3);
            g2.fillRect(-halfLen + 6, -11, 18, 3);
            g2.fillRect(-halfLen + 6, -4, 18, 3);
            g2.fillRect(-halfLen + 6, 3, 18, 3);
            g2.fillRect(-halfLen + 6, 10, 18, 3);
            g2.fillRect(-halfLen + 6, 17, 18, 3);
            g2.fillRect(halfLen - 24, -18, 18, 3);
            g2.fillRect(halfLen - 24, -11, 18, 3);
            g2.fillRect(halfLen - 24, -4, 18, 3);
            g2.fillRect(halfLen - 24, 3, 18, 3);
            g2.fillRect(halfLen - 24, 10, 18, 3);
            g2.fillRect(halfLen - 24, 17, 18, 3);

            g2.rotate(-ang);
            g2.translate(-midX, -midY);
        }

        // draw birds clouds tornados first then planes on top
        for (int i = 0; i < obstacles.size(); i++)
        {
            obstacles.get(i).draw(g2);
        }
        
        for (int i = 0; i < planes.size(); i++) 
        {
            Plane p = planes.get(i);
            boolean isSelected = (p == selectedPlane);
            p.draw(g2, isSelected);
        }
        //bottom is the white dotted lines from the plane selected to wherever the mouse is
        if (selectedPlane != null) 
        {
            g2.setColor(Color.WHITE);
            for (int i = 0; i < 20; i = i + 2) 
            {
                double k = i / 20.0;
                int px = (int) (selectedPlane.x + (mouseX - selectedPlane.x) * k);
                int py = (int) (selectedPlane.y + (mouseY - selectedPlane.y) * k);
                g2.fillRect(px - 2, py - 2, 4, 4);
            }
        }
        //bottom is flashes
        for (int i = 0; i < booms.size(); i++) 
        {
            Boom b = booms.get(i);
            int size = 6 + b.age * 2;
            if (b.isLanding) 
            {
                g2.setColor(new Color(80, 230, 120));
            } else {
                g2.setColor(new Color(255, 120, 40));
            }
            g2.fillRect(b.x - size / 2, b.y - size / 2, size, size);
            g2.setColor(Color.WHITE);
            g2.fillRect(b.x - size / 4, b.y - size / 4, size / 2, size / 2);
        }
        //bottom code is the bar at the top with all the game scores data etc.
        g2.setColor(new Color(0, 0, 0, 200));
        g2.fillRect(0, 0, width, 36);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Monospaced", Font.BOLD, 20));
        g2.drawString("LV " + level, 12, 24);
        g2.drawString("SCORE " + score, 70, 24);
        if (levelTimeGoals[level] > 0)
        {
            g2.drawString("TIME " + secondsPlayed + "/" + levelTimeGoals[level], 230, 24);
        } else {
            g2.drawString("TIME " + secondsPlayed, 230, 24);
        }
        g2.drawString("LANDED " + landedCount, 410, 24);
        g2.drawString("CRASHED " + crashedCount + "/6", 550, 24);
        g2.drawString("PLANES " + planes.size(), 770, 24);

        // wind arrow in the corner (level 3+) - points where wind is blowing
        if (level >= 3)
        {
            int wx = width - 80;
            int wy = 18;
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Monospaced", Font.BOLD, 14));
            g2.drawString("WIND", wx - 40, 22);
            // atan2 gives the angle of the wind vector
            double ang = Math.atan2(windY, windX);
            g2.translate(wx, wy);
            g2.rotate(ang);
            g2.setColor(new Color(120, 200, 255));
            g2.fillRect(-14, -2, 22, 4);
            g2.fillRect(6, -6, 4, 4);
            g2.fillRect(8, -4, 4, 2);
            g2.fillRect(6, 2, 4, 4);
            g2.fillRect(8, 2, 4, 2);
            g2.rotate(-ang);
            g2.translate(-wx, -wy);
        }

        g2.setColor(new Color(0, 0, 0, 200));
        g2.fillRect(0, height - 32, width, 32);
        g2.setFont(new Font("Monospaced", Font.BOLD, 16));
        //bottom code is the instruction bar at the bottom
        String instructions;
        if (selectedPlane == null) 
        {
            instructions = "CLICK A PLANE TO SELECT IT";
            g2.setColor(Color.WHITE);
        } else 
        {
            if (level == 4)
            {
                instructions = "LAND LOW-FUEL PLANES FIRST - EMPTY TANK = CRASH";
            } else if (level == 3) {
                instructions = "WATCH THE WIND - IT PUSHES PLANES OFF COURSE";
            } else if (level == 2) {
                instructions = "LAND SIDEWAYS ON MAIN RUNWAY OR ALONG THE ANGLED RUNWAY";
            } else {
                instructions = "CLICK WHERE TO SEND IT - LAND SIDEWAYS ON THE RUNWAY";
            }
            g2.setColor(new Color(255, 230, 80));
        }
        g2.drawString(instructions, 12, height - 10);
        // level clear screen
        if (levelComplete)
        {
            g2.setColor(new Color(0, 0, 0, 200));
            g2.fillRect(0, 0, width, height);
            g2.setColor(new Color(80, 230, 120));
            g2.setFont(new Font("Monospaced", Font.BOLD, 48));
            g2.drawString("LEVEL " + level + " CLEAR!", width / 2 - 220, height / 2 - 20);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Monospaced", Font.BOLD, 22));
            if (level == 1)
            {
                g2.drawString("click to start level 2", width / 2 - 130, height / 2 + 40);
            } else if (level == 2) {
                g2.drawString("click to start level 3 (wind)", width / 2 - 180, height / 2 + 40);
            } else {
                g2.drawString("click to start level 4 (fuel)", width / 2 - 180, height / 2 + 40);
            }
        }

        //bottom code is the game over screen
        if (gameOver) 
        {
            g2.setColor(new Color(0, 0, 0, 200));
            g2.fillRect(0, 0, width, height);
            g2.setColor(new Color(255, 80, 80));
            g2.setFont(new Font("Monospaced", Font.BOLD, 64));
            g2.drawString("GAME OVER", width / 2 - 175, height / 2 - 20);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Monospaced", Font.BOLD, 22));
            g2.drawString("SCORE " + score + "   LANDED " + landedCount, width / 2 - 145, height / 2 + 30);
            g2.drawString("click to restart level " + level, width / 2 - 160, height / 2 + 70);
        }
    }

    public static void main(String[] args) 
    {
        JFrame frame = new JFrame("ATC - Level 1");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(new ATCGame());
        frame.pack();
        frame.setVisible(true);
    }
}