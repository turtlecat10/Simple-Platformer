package src.game;

import java.awt.*;

public class ThrownProjectile {
    public Item item;
    public double x, y;
    public double vx, vy;
    public double gravity;
    public int width, height;
    public boolean facingRight;
    public int mapID;
    public int timer;

    public ThrownProjectile(Item item, double startX, double startY, boolean facingRight){
        this.item = item;
        this.x = startX;
        this.y = startY;
        this.width = item.width;
        this.height = item.height;
        this.mapID = item.mapID;
        this.gravity = item.projectileGravity;
        double speed = item.throwSpeed;
        this.vx = facingRight ? speed : -speed;
        this.vy = -speed * 0.4;
        this.facingRight = facingRight;
        this.timer = 0;
    }

    public void update(){
        x += vx;
        y += vy;
        vy += gravity;
        timer++;
    }
    public void draw(Graphics2D g2, int cameraX, int cameraY){
        int drawX = (int) x - cameraX;
        int drawY = (int) y - height - cameraY;
        g2.setColor(item.color != null ? item.color : Color.YELLOW);
        g2.fillRect(drawX, drawY, width, height);
        g2.setColor(Color.BLACK);
        g2.drawRect(drawX, drawY, width, height);
    }
}
