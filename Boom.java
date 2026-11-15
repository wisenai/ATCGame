import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;

class Boom 
{
    int x;
    int y;
    int age;
    boolean isLanding;    
    //true = green landing flash, false = orange flash = crash
    public Boom(int startX, int startY, boolean isLandingFlash) 
    {
        x = startX;
        y = startY;
        age = 0;
        isLanding = isLandingFlash;
    }
}