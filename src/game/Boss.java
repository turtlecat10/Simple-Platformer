package src.game;

import java.awt.*;
import java.util.ArrayList;

public class Boss {
    public String name;
    public int x, y, startX, startY;
    public int width, height;
    public double maxHealth, currentHealth;
    public double damage;
    public int mapID;
    public boolean isDead = false;

    public Rectangle boundary;

    public ArrayList<BossPhase> phases = new ArrayList<>();
    public int currentPhaseIndex = 0;
    private int actionTimer = 0;
    private int waypointIndex = 0;

    private int burstCountRemaining = 0;
    private int burstTimer = 0;
    private double cachedPlayerX, cachedPlayerY;

    public Boss(String name, int x, int y, int width, int height, double health, double damage, int mapID, Rectangle boundary){
        this.name = name;
        this.x = x;
        this.y = y;
        this.startX = x;
        this.startY = y;
        this.width = width;
        this.height = height;
        this.maxHealth = health;
        this.currentHealth = health;
        this.damage = damage;
        this.mapID = mapID;
        this.boundary = boundary != null ? boundary : new Rectangle(x - 500, y - 500, 1000, 1000);
    }
    public Rectangle getBounds(){
        return new Rectangle(x, y - height, width, height);
    }
    public void resetToStart(){
        this.isDead = false;
        this.x = startX;
        this.y = startY;
        this.currentHealth = maxHealth;
        this.currentPhaseIndex = 0;
        this.actionTimer = 0;
        this.waypointIndex = 0;
    }

    public void resetOnDeath(){
        this.isDead = false;
        double currentPercent = currentHealth / maxHealth;
        double bestThreshold = 1.0;
        int bestPhaseIndex = 0;
        
        double minDiff = Double.MAX_VALUE;
        boolean foundAbove = false;

        for(int i = 0; i < phases.size(); i++){
            double thresh = phases.get(i).healthPercentThreshold;
            if(thresh > currentPercent){
                double diff = thresh - currentPercent;
                if(diff < minDiff){
                    minDiff = diff;
                    bestThreshold = thresh;
                    bestPhaseIndex = i;
                    foundAbove = true;
                }
            }
        }

        if(!foundAbove){
            resetToStart();
            return;
        }

        this.currentHealth = maxHealth * bestThreshold;
        this.currentPhaseIndex = bestPhaseIndex;
        this.actionTimer = 0;
        this.waypointIndex = 0;
    }

    public void update(double playerX, double playerY, ArrayList<ThrownProjectile> activeProjectiles){
        if(boundary != null && !boundary.contains(playerX, playerY)){
            return;
        }
        if(isDead || currentHealth <= 0) return;
        double healthPercent = currentHealth / maxHealth;
        for(int i = 0; i < phases.size(); i++){
            if(healthPercent <= phases.get(i).healthPercentThreshold){
                if(currentPhaseIndex != i){
                    currentPhaseIndex = i;
                    actionTimer = 0;
                    waypointIndex = 0;
                }
            }
        }

        if(phases.isEmpty()) return;
        BossPhase phase = phases.get(currentPhaseIndex);

        if(burstCountRemaining > 0){
            burstTimer++;
            if(burstTimer >= Math.max(1, phase.framesBetweenProjectiles)){
                burstTimer = 0;
                fireSingleProjectile(phase, cachedPlayerX, cachedPlayerY, activeProjectiles, phase.projectileCount - burstCountRemaining);
                burstCountRemaining--;
            }
        }

        if(phase.movementType == BossPhase.MovementType.RUSH){
            double dx = playerX - x;
            double dy = playerY - y;
            double dist = Math.hypot(dx, dy);
            if(dist > 2){
                x += (int) ((dx / dist) * 2.5);
                y += (int) ((dy / dist) * 2.5);
            }
        }else if(phase.movementType == BossPhase.MovementType.WAYPOINTS && !phase.pathX.isEmpty()){
            int targetX = phase.pathX.get(waypointIndex);
            int targetY = phase.pathY.get(waypointIndex);
            double dx = targetX - x;
            double dy = targetY - y;
            double dist = Math.hypot(dx, dy);

            double spdVal = (waypointIndex < phase.pathSpeed.size()) ? phase.pathSpeed.get(waypointIndex) : 2.0;
            boolean isSpd = (waypointIndex < phase.pathSpeedIsSpeed.size()) ? phase.pathSpeedIsSpeed.get(waypointIndex) : true;

            double step = isSpd ? spdVal : (dist / Math.max(1.0, spdVal));

            if(dist <= step){
                x = targetX;
                y = targetY;
                waypointIndex = (waypointIndex + 1) % phase.pathX.size();
            }else{
                x += (int) ((dx / dist) * step);
                y += (int) ((dy / dist) * step);
            }
        }

        if(boundary != null){
            x = Math.max(boundary.x, Math.min(boundary.x + boundary.width - width, x));
            y = Math.max(boundary.y + height, Math.min(boundary.y + boundary.height, y));
        }

        actionTimer++;
        if(actionTimer >= phase.timingDelayFrames && burstCountRemaining == 0){
            actionTimer = 0;
            cachedPlayerX = playerX;
            cachedPlayerY = playerY;
            if(phase.projectileCount > 1){
                burstCountRemaining = phase.projectileCount;
                burstTimer = 0;
            }else{
                fireSingleProjectile(phase, playerX, playerY, activeProjectiles, 0);
            }
        }
    }

    private void fireSingleProjectile(BossPhase phase, double playerX, double playerY, ArrayList<ThrownProjectile> activeProjectiles, int index){
        double baseAngle = 0.0;
        double throwSpeed = phase.projectileThrowSpeed;
        double gravity = (phase.projectileType == BossPhase.ProjectileType.NO_GRAVITY) ? 0.0 : 0.5;

        double spawnCenterX = x + width / 2;
        double spawnCenterY = y - height / 2;

        if(phase.targetType == BossPhase.TargetType.PLAYER){
            if(phase.projectileType == BossPhase.ProjectileType.GRAVITY && gravity > 0){
                baseAngle = calculateGravityProjectileAngle(spawnCenterX, spawnCenterY, playerX + 18, playerY - 18, throwSpeed, gravity);
            }else{
                baseAngle = Math.atan2(playerY - spawnCenterY, playerX - spawnCenterX);
            }
        }

        double angleOffset = (index - phase.projectileCount / 2.0) * phase.angleBetweenProjectiles;
        double finalAngle = baseAngle + angleOffset;

        Item projItem = new Item(name + "_Projectile", Item.ItemType.MISC, Color.RED, x, y, 16, 16, mapID, phase.projectileEffects, false, false, null, null, null, null);
        projItem.isProjectile = true;
        projItem.throwSpeed = 8.0;
        projItem.projectileGravity = gravity;

        ThrownProjectile tp = new ThrownProjectile(projItem, spawnCenterX, spawnCenterY, finalAngle > -Math.PI / 2 && finalAngle < Math.PI / 2);
        tp.vx = Math.cos(finalAngle) * throwSpeed;
        tp.vy = Math.sin(finalAngle) * throwSpeed;
        activeProjectiles.add(tp);
    }

    private double calculateGravityProjectileAngle(double startX, double startY, double targetX, double targetY, double speed, double gravity){
        double dx = targetX - startX;
        double dy = targetY - startY;
        double g = gravity;
        double v2 = speed * speed;
        double root = v2 * v2 - g * (g * dx * dx - 2 * dy * v2);
        if(root < 0){
            return Math.atan2(dy, dx);
        }
        double angle = Math.atan((v2 - Math.sqrt(root)) / (g * dx));
        if(dx < 0){
            angle += Math.PI;
        }
        return angle;
    }

    public boolean updatePhaseThreshold(int phaseIndex, double newThreshold){
        for(int i = 0; i < phases.size(); i++){
            if(i != phaseIndex && Math.abs(phases.get(i).healthPercentThreshold = newThreshold) < 0.0001){
                return false;
            }
        }
        phases.get(phaseIndex).healthPercentThreshold = newThreshold;

        phases.sort((p1, p2) -> Double.compare(p2.healthPercentThreshold, p1.healthPercentThreshold));

        return true; 
    }

    public void takeDamage(double damageAmount){
        if(isDead || phases.isEmpty()) return;

        double oldHealth = currentHealth;
        double maxHealth = this.maxHealth;

        currentHealth -= damageAmount;
        if(currentHealth < 0) currentHealth = 0;

        double oldPercent = oldHealth / maxHealth;
        double newPercent = currentHealth / maxHealth;

        BossPhase activePhase = phases.get(currentPhaseIndex);
        double highestCrossedThreshold = -1;

        for(BossPhase phase : phases){
            if(phase.healthPercentThreshold <= oldPercent && phase.healthPercentThreshold > newPercent){
                if(phase.healthPercentThreshold > highestCrossedThreshold){
                    highestCrossedThreshold = phase.healthPercentThreshold;
                }
            }
        }

        if(highestCrossedThreshold != -1){
            currentHealth = (highestCrossedThreshold * maxHealth) - 0.001;
            if(currentHealth < 0) currentHealth = 0;
        }
    }
    
    public void draw(Graphics2D g2){
        int drawX = x;
        int drawY = y - height;

        if(boundary != null){
            g2.setColor(new Color(150, 0, 150, 40));
            g2.fillRect(boundary.x, boundary.y, boundary.width, boundary.height);
            g2.setColor(new Color(200, 0, 200, 120));
            g2.drawRect(boundary.x, boundary.y, boundary.width, boundary.height);
        }

        g2.setColor(new Color(200, 0, 200, 150));
        g2.fillRect(drawX, drawY, width, height);
        g2.setColor(Color.BLACK);
        g2.drawRect(drawX, drawY, width, height);

        g2.setColor(Color.DARK_GRAY);
        g2.fillRect(drawX, drawY - 14, width, 8);
        g2.setColor(Color.RED);
        g2.fillRect(drawX, drawY - 14, (int) (width * (currentHealth / maxHealth)), 8);
        g2.setColor(Color.WHITE);
        g2.drawRect(drawX, drawY - 14, width, 8);
        g2.drawString(name, drawX, drawY - 18);
    }
}
