package src.game;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.awt.Point;

public class Movement {


    public Item[] inventory = new Item[120];
    private final Item[] checkpointItem = new Item[120];
    private Item checkpointHelmet = null;
    private Item checkpointChestplate = null;
    private Item checkpointPants = null;
    private Item checkpointBoots = null;
    public int selectedHotbarIndex = 0;

    public Item equippedHelmet = null;
    public Item equippedChestplate = null;
    public Item equippedPants = null;
    public Item equippedBoots = null;


    public ArrayList<Boss> bosses = new ArrayList<>();

    public GameObject lastTouchedTeleporter = null;



    //player
    private final int playerSize;
    private int spawnX;
    private int spawnY;
    private double playerX;
    private double playerY;
    private final int playerSpeed;
    private double velocityX = 0;
    private double velocityY = 0;
    private final double terminalVelocity = 20;
    private double currentVelocityX = 0.0;


    private double currentAttackAngle = 0.0;

    private boolean facingRight = true;


    public double playerMaxHealth = 100.0;
    public double playerCurrentHealth = 100.0;
    private int playerInvulnerabilityTimer = 0;
    public double playerRegeneration = 0.02;

    // Inputs 
    private boolean left, right, up, down, zoom, dash, reset;
    
    // Dashing
    private final int dashDuration = 10;
    private final int dashCooldown = 45;
    private int dashCounter = 0;
    private int dashCooldownCounter = 0;
    private boolean isDashing = false;
    private int dashDirectionX = 0;
    private int dashDirectionY = 0;
    private boolean dashAble = false;


    public ArrayList<ThrownProjectile> activeProjectiles = new ArrayList<>();

    // Jumping
    private final double initialJumpForce = -7.2;
    private final double holdJumpBoost = -0.9;
    private final int maxJumpHoldTime = 30;
    private int jumpCounter = 0;
    private boolean stoppedJumping = true;
    private boolean hasDoubleJumped = false;
    private boolean isJumping = false;
    private boolean isGrounded = false;
    private boolean isDroppingThrough = false;
    
    //ladder
    private boolean isOnLadder = false;
    private int ladderGraceFrames = 0;
    private final int maxLadderGrace = 6;

    //moving platforms
    public GameObject platformRidden = null;
    private double platformCarriageX = 0;
    private double platformCarriageY = 0;
    
    //deathcount
    private int deathCount = 0;
    private int respawnTimerFrames = 0;
    public boolean isDead = false;
    
    //world building
    private final int tileSize;
    private final int worldWidth;
    private final int worldHeight;

    
    //object + enemy tracking
    private final ArrayList<GameObject> objects;
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final java.util.HashSet<GameObject> savedCheckpointTriggeredObjects = new java.util.HashSet<>();
    private final java.util.HashSet<GameObject> sessionTriggeredObjects = new java.util.HashSet<>();

    //items
    public ArrayList<Item> worldItems = new ArrayList<>();
    // public ArrayList<Item> inventory = new ArrayList<>();
    // private final ArrayList<Item> checkpointInventory = new ArrayList<>();
    public Item equippedWeapon = null;
    private boolean pickUpKey = false;
    
    // FPS Tracking
    private int totalframes = 0;
    private int fps = 0;
    private long lastFrameCheck = System.nanoTime();
     
    public Movement(int tileSize, int worldWidth, int worldHeight, ArrayList<GameObject> objects, int startGridX, int startGridY, int speed){
        this.tileSize = tileSize;
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        this.objects = objects;
        this.playerSpeed = speed;
        this.playerSize = (int) (tileSize * 0.75);

        this.playerX = startGridX * tileSize;
        this.playerY = startGridY * tileSize;
    }
    
    //game loop
    public void update(int currentMap){
        totalframes++;
        if(System.nanoTime() - lastFrameCheck >= 1_000_000_000L){
            fps = totalframes;
            totalframes = 0;
            lastFrameCheck = System.nanoTime();
        }

        if(totalframes % 60 == 0 && !isDead){
            Item[] armors = {equippedHelmet, equippedChestplate, equippedPants, equippedBoots};
            for(Item armor : armors){
                if(armor != null && armor.getTotalEffects() != null){
                    double armorHealing = armor.getTotalEffects().getOrDefault(ItemRegistry.Effect.HEALING, 0.0);
                    if(armorHealing > 0){
                        playerCurrentHealth = Math.min(playerMaxHealth, playerCurrentHealth + armorHealing);
                    }
                }
            }
        }

        if(dashCooldownCounter > 0){
            dashCooldownCounter--;
        }

        if(!isOnLadder && ladderGraceFrames > 0){
            ladderGraceFrames--;
        }

        if(isDead){
            respawnTimerFrames++;
            if(respawnTimerFrames >= 15){
                isDead = false;
                respawnTimerFrames = 0;
                respawnPlayer(spawnX, spawnY);
            }
            currentVelocityX = 0;
            velocityY = 0;
            return;
        }

        move(currentMap);
        
        if(reset){
            triggerDeathSequence(currentMap);
            reset = false;
        }
        
    }
    
    //movement update
    private void jump(){
        if(isGrounded){
            hasDoubleJumped = false;
        }
        
        if(up && isGrounded){
            double platformDeltaY = 0;

            if(platformRidden != null){
                platformDeltaY = platformRidden.deltaY;
                this.velocityY += initialJumpForce + platformDeltaY;
                this.isGrounded = false;
                isJumping = true;
                jumpCounter = 0;
                stoppedJumping = false;
            }else{
                velocityY = initialJumpForce;
                isGrounded = false;
                isJumping = true;
                jumpCounter = 0;
                stoppedJumping = false;
            }
        }
        if(up && isJumping){
            if(jumpCounter < maxJumpHoldTime){
                if(hasDoubleJumped){
                    velocityY += holdJumpBoost * 0.9;
                }else{
                    velocityY += holdJumpBoost;
                }
                jumpCounter++;
            }else{
                isJumping = false;
            }
        }
        if(!up){
            stoppedJumping = true;
            isJumping = false;
            jumpCounter = 0;
        }
        if(up && !isJumping && !isGrounded && !hasDoubleJumped && stoppedJumping){
            hasDoubleJumped = true;
            velocityY = initialJumpForce * 0.75;
            isJumping = true;
            jumpCounter = 0;
        }
    }
    
    private void move(int currentMap){
        if(playerInvulnerabilityTimer > 0){
            playerInvulnerabilityTimer--;
        }


        if(isGrounded){
            hasDoubleJumped = false;
        }

        int currentDirX = 0;
        if(left != right){
            currentDirX = left ? -1 : 1;
            facingRight = !left;
        }

        // --- 1. UPDATE MOVING PLATFORMS *BEFORE* COLLISION CHECKS ---
        if(objects != null && !this.isDead){
            for(GameObject obj : objects){
                if(obj.mapID == currentMap){
                    obj.updateMovement((int)playerX, (int)playerY, playerSize);
                }
            }
        }
        if(enemies != null && !this.isDead){
            for(Enemy enemy : enemies){
                if(enemy.mapID == currentMap && !enemy.isDead){
                    boolean wasDead = enemy.isDead;
                    enemy.applyPlatformInteractions(objects, currentMap);
                    enemy.updateBurnEffect();
                    enemy.updateColdEffect();
                    if(enemy.currentHealth < enemy.maxHealth){
                        enemy.currentHealth = Math.min(enemy.maxHealth, enemy.currentHealth + enemy.regeneration);
                    }
                    if(!wasDead && enemy.isDead){
                        MapEditorWindow.instance.gameCanvas.spawnDeathParticles(enemy.x, enemy.y, enemy.width, enemy.height, enemy.getParticleColor());
                    }
                    enemy.aiTick(objects, playerX, playerY);
                }
            }
        }
        if(equippedWeapon != null && equippedWeapon.isAttacking){
            ArrayList<Point> atkPoints = equippedWeapon.activeAttackPoints;
            if(atkPoints == null || atkPoints.isEmpty()){
                equippedWeapon.isAttacking = false;
            }else{
                if(equippedWeapon.moveWithPlayer && atkPoints.size() > 2){

                    atkPoints.set(0, new Point((int) playerX, (int) playerY));
                    atkPoints.set(atkPoints.size() - 1, new Point((int) playerX, (int) playerY));

                    for(int i = 1; i < atkPoints.size() - 1; i++){
                        int origOffX = equippedWeapon.attackX.get(i - 1) - equippedWeapon.startX;
                        int origOffY = equippedWeapon.attackY.get(i - 1) - equippedWeapon.startY;
                        Point rotated = rotateOffset(origOffX, origOffY, currentAttackAngle, equippedWeapon.reverseDirection);
                        atkPoints.set(i, new Point((int) playerX + rotated.x, (int) playerY + rotated.y));
                    }
                }else{
                    atkPoints.set(atkPoints.size() - 1, new Point((int) playerX, (int) playerY));
                }

                int targetIdx = equippedWeapon.attackWaypointIndex;
                if(targetIdx < atkPoints.size() - 1){
                    Point p1 = atkPoints.get(targetIdx);
                    Point p2 = atkPoints.get(targetIdx + 1);

                    double speedVal = (targetIdx < equippedWeapon.speed.size()) ? equippedWeapon.speed.get(targetIdx) : 5.0;
                    boolean isSpd = (targetIdx < equippedWeapon.isSpeed.size()) ? equippedWeapon.isSpeed.get(targetIdx) : true;

                    double dist = Math.hypot(p2.x - p1.x, p2.y - p1.y);
                    if(dist < 1) dist = 1;

                    double progressIncrement = isSpd ? (speedVal / dist) : (1.0 / Math.max(1.0, speedVal));

                    equippedWeapon.attackProgress += progressIncrement;

                    if(equippedWeapon.attackProgress >= 1.0){
                        equippedWeapon.attackProgress = 0.0;
                        equippedWeapon.attackWaypointIndex++;
                        if(equippedWeapon.attackWaypointIndex >= atkPoints.size() - 1){
                            equippedWeapon.isAttacking = false;
                            equippedWeapon.attackWaypointIndex = 0;
                        }
                    }else{
                        double prog = equippedWeapon.attackProgress;
                        equippedWeapon.currentAttackX = p1.x + (p2.x - p1.x) * prog;
                        equippedWeapon.currentAttackY = p1.y + (p2.y - p1.y) * prog;
                    }
                }
                Rectangle weaponHitbox = equippedWeapon.getBounds();
                java.util.Set<Enemy> hitEnemiesThisTick = new java.util.HashSet<>();
                for(Enemy enemy : enemies){
                    if(enemy.mapID == currentMap && !enemy.isDead){
                        if(weaponHitbox.intersects(enemy.getBounds())){
                            if(equippedWeapon.effects == null || equippedWeapon.effects.isEmpty()) continue;

                            hitEnemiesThisTick.add(enemy);
                            double totalDamage = 0;
                            double fireDamage = 0;
                            double lightningDamage = 0;
                            int lightningBounces = 0;
                            double bounceDistance = 150.0;

                            for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : equippedWeapon.getTotalEffects().entrySet()){
                                if(entry.getKey().name().contains("DAMAGE")){
                                    totalDamage += entry.getValue();
                                }
                                switch(entry.getKey()){
                                    case COLD_DAMAGE:
                                        enemy.applyColdDamage();
                                        break;
                                    case FIRE_DAMAGE:
                                        fireDamage += entry.getValue();
                                        enemy.applyBurn(fireDamage * 0.03, 600);
                                        break;
                                    case LIGHTNING_DAMAGE:
                                        lightningDamage += entry.getValue();
                                        break;
                                    case LIGHTNING_BOUNCE:
                                        lightningBounces = entry.getValue().intValue();
                                        break;
                                    case LIGHTNING_BOUNCE_DISTANCE:
                                        bounceDistance = entry.getValue();
                                        break;
                                    default:
                                        break;
                                }
                            }
                            enemy.takeDamage(totalDamage);

                            if(lightningDamage > 0 && lightningBounces > 0){
                                Enemy currentSource = enemy;
                                java.util.Set<Enemy> bouncedEnemies = new java.util.HashSet<>();
                                bouncedEnemies.add(currentSource);

                                ArrayList<Point> lightningChainPoints = new ArrayList<>();
                                lightningChainPoints.add(new Point(currentSource.x + currentSource.width / 2, (currentSource.y - currentSource.height / 2)));


                                for(int b = 0; b < lightningBounces; b++){
                                    Enemy nextTarget = null;
                                    double minDst = bounceDistance + 1;
                                    for(Enemy candidate : enemies){
                                        if(candidate.mapID == currentMap && !candidate.isDead && !bouncedEnemies.contains(candidate)){
                                            double dist = Math.hypot((candidate.x + candidate.width / 2) - (currentSource.x + currentSource.width / 2),  (candidate.y - candidate.height/2) - (currentSource.y - currentSource.height / 2));
                                            if(dist <= bounceDistance && dist < minDst){
                                                minDst = dist;
                                                nextTarget = candidate;
                                            }
                                        }
                                    }
                                    if(nextTarget != null){
                                        bouncedEnemies.add(nextTarget);
                                        hitEnemiesThisTick.add(nextTarget);
                                        nextTarget.takeDamage(lightningDamage);

                                        lightningChainPoints.add(new Point(nextTarget.x + nextTarget.width/2, (nextTarget.y - nextTarget.height/2)));

                                        if(nextTarget.currentHealth <= 0){
                                            nextTarget.isDead = true;
                                        }
                                        currentSource = nextTarget;
                                    }else{
                                        break;
                                    }
                                }
                                if(MapEditorWindow.instance != null && MapEditorWindow.instance.gameCanvas != null && lightningChainPoints.size() > 1){
                                    MapEditorWindow.instance.gameCanvas.activeLightningEffects.add(new LightningEffect(lightningChainPoints));
                                }
                            }

                            if(enemy.currentHealth <= 0){
                                enemy.isDead = true;
                            }
                        }else{
                            enemy.canBeHit = true;
                        }
                    }
                }
                for(Boss boss : bosses){
                    if(boss.mapID == currentMap && !boss.isDead){
                        if(weaponHitbox.intersects(boss.getBounds())){
                            if(equippedWeapon.effects == null || equippedWeapon.effects.isEmpty()) continue;
                            if(boss.getBounds().intersects(weaponHitbox)){
                                double damage = 0;
                                for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : equippedWeapon.getTotalEffects().entrySet()){
                                    if(entry.getKey().name().contains("DAMAGE")){
                                        damage += entry.getValue();
                                    }
                                }
                                boss.takeDamage(damage);
                                if(boss.currentHealth <= 0){
                                    boss.isDead = true;
                                }
                            }
                        }
                    }
                }
            }
        }
        if(!activeProjectiles.isEmpty()){
            for(int i = activeProjectiles.size() - 1; i >= 0; i--){
                ThrownProjectile proj = activeProjectiles.get(i);
                proj.update();

                Rectangle projRect = new Rectangle((int) proj.x, (int) proj.y - proj.height, proj.width, proj.height);

                boolean hitSolid = false;
                for(GameObject obj : objects){
                    if(obj.mapID == currentMap && obj.type == GameObject.Type.solid){
                        Rectangle objRect = new Rectangle(obj.currentX, obj.currentY - obj.height, obj.width, obj.height);
                        if(projRect.intersects(objRect)){
                            hitSolid = true;
                            break;
                        }
                    }
                }

                boolean collided = hitSolid;

                Rectangle playerRect = new Rectangle((int)playerX, (int) playerY - playerSize, playerSize, playerSize);
                if(!collided && proj.timer > 5 && projRect.intersects(playerRect)){
                    applyItemEffectsToPlayer(proj.item, currentMap);
                    collided = true;
                }

                if(!collided){
                    for(Enemy enemy : enemies){
                        if(enemy.mapID == currentMap && !enemy.isDead){
                            Rectangle enemyRect = new Rectangle(enemy.x, enemy.y - enemy.height, enemy.width, enemy.height);
                            if(projRect.intersects(enemyRect)){
                                applyItemEffectsToEnemy(enemy, proj.item, 0, playerX, playerY);
                                collided = true;
                                break;
                            }
                        }
                    }
                }
                if(!collided && bosses != null){
                    for(Boss boss : bosses){
                        if(boss.mapID == currentMap && boss.currentHealth > 0){
                            if(proj.item.name.endsWith("_Projectile")) continue;
                            if(boss.getBounds().intersects(projRect)){
                                double damage = 0;
                                for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : proj.item.getTotalEffects().entrySet()){
                                    if(entry.getKey().name().contains("DAMAGE")){
                                        damage += entry.getValue();
                                    }
                                }
                                boss.takeDamage(damage);
                                collided = true;

                                if(boss.currentHealth <= 0){
                                    boss.isDead = true;
                                }
                                break;
                            }
                        }
                    }
                }

                if(hitSolid || proj.y > worldHeight || collided){
                    if(proj.item.type != Item.ItemType.WEAPON && !proj.item.name.endsWith("_Projectile")){
                        Item landedItem = proj.item;
                        landedItem.x = (int) proj.x;
                        landedItem.y = (int) proj.y;
                        landedItem.isInInventory = false;
                        landedItem.isEquipped = false;
                        landedItem.isAttacking = false;
                        worldItems.add(landedItem);
                    }
                    activeProjectiles.remove(i);
                }
            }
        }
        if(bosses != null && !this.isDead){
            for(Boss boss : bosses){
                if(boss.isDead) continue;
                boss.update(playerX, playerY, activeProjectiles);
                Rectangle playerRect = new Rectangle((int)playerX, (int) playerY - playerSize, playerSize, playerSize);
                if(playerRect.intersects(boss.getBounds())){
                    if(playerInvulnerabilityTimer <= 0){
                        double rawDamage = boss.damage;
                        double armorVal = getTotalArmorValue();
                        double mitigatedDamage = Math.max(1.0, rawDamage - armorVal);
                        playerCurrentHealth -= mitigatedDamage;
                        playerInvulnerabilityTimer = 15;
                        if(playerCurrentHealth <= 0){
                            triggerDeathSequence(currentMap);
                        }
                    }
                }
            }
        }

        if(!isDead && playerCurrentHealth < playerMaxHealth){
            playerCurrentHealth = Math.min(playerMaxHealth, playerCurrentHealth + playerRegeneration);
        }

        // --- DASH INPUT TRIGGER ---
        if(dash && !isDashing && dashCooldownCounter == 0 && dashAble){
            dashDirectionX = 0;

            if(currentDirX != 0){
                dashAble = false;
                isDashing = true;
                dashDirectionX = currentDirX;
                dashCounter = 0;
                dashCooldownCounter = dashCooldown;
                velocityY = 0;
            }
            dashDirectionY = 0;
            int currentDirY = 0;
            if(up != down) currentDirY = up ? -1 : 1;
            if(currentDirY != 0){
                dashAble = false;
                isDashing = true;
                dashDirectionY = currentDirY;
                dashCounter = 0;
                dashCooldownCounter = dashCooldown;
            }
        }

        // --- GRAVITY & JUMP PHYSICS ---
        if(!isDashing){
            if(!isGrounded && !isOnLadder){
                if(velocityY >= 0){
                    double velocityRatio = velocityY / terminalVelocity;
                    if(velocityRatio > 1.0) velocityRatio = 1.0;
                    double speedDampeningMultiplier = 1.0 - velocityRatio;
                    if(speedDampeningMultiplier < 0.05) speedDampeningMultiplier = 0.05;
                    velocityY += 0.8 * speedDampeningMultiplier;
                    if(velocityY > terminalVelocity){
                        velocityY = terminalVelocity;
                    }
                }else{
                    velocityY += 0.8;
                }
            }
            if(isOnLadder || ladderGraceFrames > 0){
                if(up && (left || right || ladderGraceFrames > 0)){
                    isOnLadder = false;
                    ladderGraceFrames = 0;
                    isGrounded = false;
                    isJumping = true;
                    jumpCounter = 0;
                    stoppedJumping = false;
                    hasDoubleJumped = false;
                    velocityY = initialJumpForce;
                    if(left != right){
                        velocityX = left ? -4.5 : 4.5;
                    }
                }
            }else{
                jump();
            }
        }else{
            dashCounter++;
            if(dashCounter >= dashDuration){
                isDashing = false;
            }
            int dashSpeed = 16;
            currentVelocityX = dashDirectionX * dashSpeed;
            if(dashDirectionY != 0){
                velocityY = dashDirectionY * (dashSpeed * 0.6);
            }
        }

        // --- HORIZONTAL SPEED & DIRECTION ---
        int directionX = 0;
        if(left != right){
            directionX = left ? -1 : 1;
        }

        int moveX = (int) Math.round(velocityX);
        int moveY = (int) Math.round(velocityY);

        if(isDashing){
            moveX = dashDirectionX * 16;
            moveY = dashDirectionY * 16;
            velocityX = moveX;
        }else{
            double speedMult = zoom ? 1.5 : 1.0;
            double targetTopSpeed = Math.abs(playerSpeed) * directionX * speedMult;
            double accelRate = isGrounded ? 0.8 : 0.6;
            double frictionRate = isGrounded ? 0.75 : 0.92;

            if(directionX != 0){
                if(directionX > 0){
                    velocityX += accelRate;
                    if(velocityX > targetTopSpeed) velocityX = targetTopSpeed;
                }else{
                    velocityX -= accelRate;
                    if(velocityX < targetTopSpeed) velocityX = targetTopSpeed;
                }
            }else{
                velocityX *= frictionRate;
                if(Math.abs(velocityX) < 0.1){
                    velocityX = 0;
                }
            }
            moveX = (int) Math.round(velocityX);
        }

        
        // --- PLATFORM SELECTION & RIDING ---
        GameObject bestPlatformMatch = null;
        for (GameObject obj : objects) {
            if (obj.mapID == currentMap && obj.move != GameObject.movement.never && !(obj.isTriggered && !obj.triggeredDisplay)) {
                if (obj.type == GameObject.Type.solid || obj.type == GameObject.Type.oneWay) {
                    int objTop = obj.currentY - obj.height;

                    int objDeltaY = (int) Math.round(obj.deltaY);
                    int scanDepth = Math.max(8, Math.abs(objDeltaY) + 6);

                    Rectangle dynamicFeetSensor = new Rectangle((int)playerX, (int)playerY - 2, playerSize, scanDepth + 2);
                    Rectangle platBounds = new Rectangle(obj.currentX, obj.currentY - obj.height, obj.width, obj.height);
                    
                    if (dynamicFeetSensor.intersects(platBounds)) {
                        if (playerY == (objTop - obj.deltaY)) {
                            if(bestPlatformMatch != null){
                            }
                            if (bestPlatformMatch == null || obj.deltaY < bestPlatformMatch.deltaY || (obj.deltaY == bestPlatformMatch.deltaY && Math.abs(obj.deltaX) > Math.abs(bestPlatformMatch.deltaX))) {
                                bestPlatformMatch = obj;
                            }
                        }
                    }
                }
            }
        }

        platformRidden = bestPlatformMatch;
        platformCarriageX = 0;
        platformCarriageY = 0;
        boolean standingOnPlatform = false;

        if(platformRidden != null){
            platformCarriageX = platformRidden.deltaX;
            platformCarriageY = platformRidden.deltaY;
            standingOnPlatform = true;
            isGrounded = true;
        }

        // --- ONE-WAY PLATFORM DROP-THROUGH ---
        boolean falling = (moveY > 0);
        Rectangle bodyBounds = new Rectangle((int)playerX, (int)playerY - playerSize, playerSize, playerSize);
        boolean embeddedInOneWay = false;
        for(GameObject obj : objects){
            if(obj.mapID == currentMap && obj.type == GameObject.Type.oneWay){
                Rectangle oneWayRect = new Rectangle(obj.currentX, obj.currentY - obj.height, obj.width, obj.height);
                if(bodyBounds.intersects(oneWayRect)){
                    embeddedInOneWay = true;
                    break;
                }
            }
        }
        if(!embeddedInOneWay){
            isDroppingThrough = false;
        }
        boolean allowOneWayCollision = falling && !down && !embeddedInOneWay && !isDroppingThrough;
        
        // --- MOVING PLATFORM CRUSH & PUSH RESOLUTION ---
        if(objects != null && !this.isDead){
            if(platformRidden != null){
                resolveSafePlatformPush(platformRidden, currentMap);
                if(this.isDead) return;
            }
            for(GameObject obj : objects){
                if(obj.mapID != currentMap || obj.type != GameObject.Type.solid || obj.move == GameObject.movement.never || (obj.isTriggered && !obj.triggeredDisplay)) continue;
                if(obj == platformRidden) continue;

                Rectangle pBounds = new Rectangle((int)playerX, (int)playerY - playerSize, playerSize, playerSize);
                int objTop = obj.currentY - obj.height;
                Rectangle platBounds = new Rectangle(obj.currentX, objTop, obj.width, obj.height);

                if(platBounds.intersects(pBounds)){
                    resolveSafePlatformPush(obj, currentMap);
                    if(this.isDead) return;
                }
            }
        }

        // --- HORIZONTAL MOVEMENT & PLATFORM CARRIAGE ---
        int totalMoveX = (int) (moveX);
        if(totalMoveX != 0 || platformCarriageX != 0 || true){
            double targetX = playerX + totalMoveX + platformCarriageX;
            if(targetX < 0) {
                targetX = 0;
                currentVelocityX = 0;
            }

            ArrayList<GameObject> hitsX = checkCornerCollision((int)playerX, (int)playerY, (int)targetX, (int)playerY, currentMap);
            final double currentPX = playerX;
            hitsX.sort((a, b) -> Integer.compare(Math.abs(a.currentX - (int)currentPX), Math.abs(b.currentX - (int)currentPX)));

            boolean collidedX = false;
            for (GameObject obj : hitsX) {
                if (obj.type == GameObject.Type.solid) {

                    if(standingOnPlatform && obj == platformRidden) { continue;}

                    int objLeft = obj.currentX;
                    int objRight = obj.currentX + obj.width;
                    int objTop = obj.currentY - obj.height;
                    int objBottom = obj.currentY;

                    boolean verticalOverlap = (playerY > objTop) && ((playerY - playerSize) < objBottom);
                    
                    if(verticalOverlap){
                        int distLeft = (int) (objLeft - (playerX + playerSize));
                        int distRight = (int) (objRight - playerX);
                        if(Math.abs(distLeft) < Math.abs(distRight)){
                            playerX = objLeft - playerSize;
                        }else{
                            playerX = objRight;
                        }
                        collidedX = true;
                        currentVelocityX = 0;
                        break;
                    }
                }
            }

            if(!collidedX){
                playerX = targetX;
            }
        }

        // --- VERTICAL MOVEMENT & PLATFORM CARRIAGE ---
        if(moveY != 0 || platformCarriageY != 0 || true) {
            int totalMoveY = (int)(moveY + platformCarriageY);
            double targetY = playerY + totalMoveY;
            if(targetY - playerSize < 0) {
                targetY = playerSize;
                jumpCounter = maxJumpHoldTime;
                isJumping = false;
                velocityY = 1;
            }

            ArrayList<GameObject> hitsY = checkCornerCollision((int)playerX, (int)playerY, (int)playerX, (int)targetY, currentMap);
            
            if(moveY >= 0 && standingOnPlatform && platformRidden != null && !hitsY.contains(platformRidden)){
                hitsY.add(platformRidden);
            }
            final double currentPY = playerY;
            hitsY.sort((a, b) -> Integer.compare(Math.abs((a.currentY - a.height) - (int)currentPY), Math.abs((b.currentY - b.height) - (int)currentPY)));

            boolean collidedY = false;
            for (GameObject obj : hitsY) {
                if(obj == platformRidden && moveY < 0) continue;
                if(standingOnPlatform && obj == platformRidden && moveY == 0) continue;

                int objTop = obj.currentY - obj.height;
                int objBottom = obj.currentY;

                if (obj.type == GameObject.Type.solid) {
                    if (moveY >= 0 || (obj == platformRidden && playerY <= objTop + 6)) {
                        playerY = objTop;
                        isGrounded = true;
                        dashAble = true;
                        hasDoubleJumped = false;
                    } else {
                        playerY = objBottom + playerSize;
                        isJumping = false; 
                    }
                    velocityY = 0;
                    collidedY = true;
                    break;
                }

                if (obj.type == GameObject.Type.oneWay && allowOneWayCollision) {
                    if (playerY <= objTop && (playerY + totalMoveY) >= objTop) { 
                        playerY = objTop;
                        dashAble = true;
                        isGrounded = true;
                        hasDoubleJumped = false;         
                        velocityY = 0;
                        collidedY = true;
                        break;
                    }
                }
            }

            if (!collidedY) {
                if (targetY > worldHeight) {
                    triggerDeathSequence(currentMap);
                    return;
                }
                playerY = targetY;
                if(!standingOnPlatform && platformCarriageY == 0){
                    isGrounded = false;
                }
            }
        }
        
        checkTriggerObjects((int)playerX, (int)playerY, currentMap);
        checkGroundStatus(currentMap);
    }

    //object movement
    private void resolveSafePlatformPush(GameObject movingPlatform, int currentMap){
        int playerLeft = (int) Math.round(playerX);
        int playerRight = (int) Math.round(playerX + playerSize);
        int playerBottom = (int) Math.round(playerY);
        int playerTop = (int) Math.round(playerY - playerSize);

        int prevLeft = (int) Math.round(movingPlatform.currentX - movingPlatform.deltaX);
        int left = (int) Math.round(movingPlatform.currentX);
        int prevRight = (int) Math.round(movingPlatform.currentX + movingPlatform.width - movingPlatform.deltaX);
        int right = (int) Math.round(movingPlatform.currentX + movingPlatform.width);
        
        int prevTop = (int) Math.round(movingPlatform.currentY - movingPlatform.height - movingPlatform.deltaY);
        int top = (int) Math.round(movingPlatform.currentY - movingPlatform.height);
        int prevBottom = (int) Math.round(movingPlatform.currentY - movingPlatform.deltaY);
        int bottom = (int) Math.round(movingPlatform.currentY);

        if(movingPlatform == platformRidden){
            if(movingPlatform.deltaY < 0){
                for(GameObject obj : objects){
                    if(obj.mapID != currentMap || obj.type != GameObject.Type.solid || movingPlatform == obj || (obj.isTriggered && !obj.triggeredDisplay)) continue;
                    int objLeft = (int) (obj.currentX);
                    int objRight = (int) (obj.currentX + obj.width);
                    int objBottomPrev = (int) (obj.currentY - obj.deltaY);
                    int objBottom = (int) (obj.currentY);
                    if(playerRight > objLeft && playerLeft < objRight){
                        if((prevTop - objBottomPrev >= playerSize) && (top - objBottom < playerSize)){
                            triggerDeathSequence(currentMap);
                            break;
                        }
                    }
                }
            }
        }else{
            for(GameObject obj : objects){
                if(obj.mapID != currentMap || obj.type != GameObject.Type.solid || movingPlatform == obj || (obj.isTriggered && !obj.triggeredDisplay)) continue;
                int prevLeftObj = (int) (obj.currentX - obj.deltaX);
                int leftObj = (int) (obj.currentX);
                int prevRightObj = (int) (obj.currentX + obj.width - obj.deltaX);
                int rightObj = (int) (obj.currentX + obj.width);
                int prevBottomObj = (int) (obj.currentY - obj.deltaY);
                int bottomObj = (int) (obj.currentY);
                int prevTopObj = (int) (obj.currentY - obj.height - obj.deltaY);
                int topObj = (int) (obj.currentY - obj.height);
                if(movingPlatform.deltaX > 0){
                    if(playerBottom > top && playerTop < bottom && playerBottom > topObj && playerTop < bottomObj){
                        if ((prevLeftObj - prevRight >= playerSize) && (leftObj - right < playerSize)) {
                            if (playerLeft >= prevRight && playerRight <= leftObj) {
                                triggerDeathSequence(currentMap);
                                break;
                            }
                        }
                    }
                }else if(movingPlatform.deltaX < 0){
                    if(playerBottom > top && playerTop < bottom && playerBottom > topObj && playerTop < bottomObj){
                        if ((prevLeft - prevRightObj >= playerSize) && (left - rightObj < playerSize)) {
                            if (playerLeft >= rightObj && playerRight <= prevLeft) {
                                triggerDeathSequence(currentMap);
                                break;
                            }
                        }
                    }
                }
                if(movingPlatform.deltaY > 0){
                    if (playerRight > left && playerLeft < right && playerRight > leftObj && playerLeft < rightObj) {
                        if ((prevTopObj - prevBottom >= playerSize) && (topObj - bottom < playerSize)) {
                            triggerDeathSequence(currentMap);
                            return;
                        }
                    }
                }
            }
        }
    }
    
    //collision checks
    private ArrayList<GameObject> checkCornerCollision(int startX, int startY, int endX, int endY, int currentMap){
        ArrayList<GameObject> objColliding = new ArrayList<>();
        
        int minX = Math.min(startX, endX);
        int maxX = Math.max(startX, endX) + playerSize;
        int minY = Math.min(startY - playerSize, endY - playerSize);
        int maxY = Math.max(startY, endY);
        
        Rectangle sweepBox = new Rectangle(minX, minY, maxX - minX, maxY - minY);

        for(GameObject obj : objects){
            if(obj.mapID != currentMap) continue;
            if(obj.isTriggered && !obj.triggeredDisplay) continue;

            int actualX = obj.currentX;
            int actualTop = obj.currentY - obj.height;

            Rectangle tile = new Rectangle(actualX, actualTop, obj.width, obj.height);

            if(sweepBox.intersects(tile)){
                objColliding.add(obj);
            }
        }

        return objColliding;
    }
    
    private boolean checkCollision(boolean checkOneWayPlatforms, int currentMap){
        Rectangle pBounds = new Rectangle((int)playerX, (int)(playerY - playerSize), playerSize, playerSize);
        for(GameObject obj : objects){
            if(obj.mapID != currentMap) continue;
            if(obj.isTriggered && !obj.triggeredDisplay) continue;

            int actualX = obj.currentX;
            int objTop = obj.currentY - obj.height;
            Rectangle oBounds = new Rectangle(actualX, objTop, obj.width, obj.height);

            if(pBounds.intersects(oBounds)){
                if(obj.type == GameObject.Type.solid){
                    return true;
                }
                if(checkOneWayPlatforms && obj.type == GameObject.Type.oneWay && !isDroppingThrough){
                    if(Math.abs(playerY - objTop) <= 2){
                        return true;
                    }
                }
            }
        }
        return false;
    }
        
    private void checkTriggerObjects(int checkX, int checkY, int currentMap){
        Rectangle playerBounds = new Rectangle(checkX, checkY - playerSize, playerSize, playerSize);
        isOnLadder = false;

        boolean touchingAnyTeleporter = false;

        for(GameObject obj : objects){
            if(obj.mapID != currentMap || (obj.isTriggered && !obj.triggeredDisplay)) continue;

            int actualX = obj.currentX;
            int objTop = obj.currentY - obj.height;
            Rectangle triggerBounds = new Rectangle(actualX, objTop, obj.width, obj.height);

            if(playerBounds.intersects(triggerBounds)){
                if(obj.type == GameObject.Type.death){
                    triggerDeathSequence(currentMap);
                    return;
                }
                if(obj.type == GameObject.Type.respawn || obj.type == GameObject.Type.spawnPoint){
                    spawnX = actualX;
                    spawnY = obj.currentY;
                    savedCheckpointTriggeredObjects.addAll(sessionTriggeredObjects);
                    for(int i = 0; i < inventory.length; i++){
                        checkpointItem[i] = inventory[i];
                    }
                    checkpointHelmet = equippedHelmet;
                    checkpointChestplate = equippedChestplate;
                    checkpointPants = equippedPants;
                    checkpointBoots = equippedBoots;
                }
                if(obj.type == GameObject.Type.ladder){
                    isOnLadder = true;
                    dashAble = true;
                    ladderGraceFrames = maxLadderGrace;
                    
                    if(!up && !down){
                        velocityY = 0;
                    }else{
                        velocityY = (up) ? -5 : 5;
                    }
                    isGrounded = false;
                }
                if(obj.type == GameObject.Type.win){
                    MapEditorWindow.win();
                }
                if(obj.type == GameObject.Type.trigger && obj.activatesChannel > 0){
                    if(!obj.isTriggered){
                        obj.isTriggered = true;
                        for(GameObject target : objects){
                            if(target.mapID == currentMap && target.triggeredBy == obj.activatesChannel){
                                target.isTriggered = true;
                                sessionTriggeredObjects.add(target);
                                sessionTriggeredObjects.add(obj);
                            }
                        }
                    }
                }
                if(obj.type == GameObject.Type.teleporter){
                    touchingAnyTeleporter = true;
                    if(lastTouchedTeleporter != obj){
                        GameObject targetTeleporter = null;
                        for(GameObject other : objects){
                            if(other != obj && other.mapID == currentMap && other.type == GameObject.Type.teleporter && other.activatesChannel == obj.activatesChannel){
                                targetTeleporter = other;
                                break;
                            }
                        }
                        if(targetTeleporter != null){
                            playerX = targetTeleporter.currentX;
                            playerY = targetTeleporter.currentY;
                            velocityY = 0;
                            velocityX = 0;
                            lastTouchedTeleporter = targetTeleporter;
                            break;
                        }
                    }
                }
            }
        }
        if(!touchingAnyTeleporter){
            lastTouchedTeleporter = null;
        }
        
        for(Enemy enemy : enemies){
            if(enemy.mapID != currentMap || enemy.isDead) continue;
            if(playerBounds.intersects(enemy.getBounds())){
                if(playerInvulnerabilityTimer <= 0){
                    double rawDamage = enemy.damage;
                    double armorVal = getTotalArmorValue();
                    double mitigatedDamage = Math.max(1.0, rawDamage - armorVal);
                    playerCurrentHealth -= mitigatedDamage;
                    playerInvulnerabilityTimer = 15;

                    if(playerCurrentHealth <= 0){
                        triggerDeathSequence(currentMap);
                    }
                }
            }
        }
    }
    
    private void checkGroundStatus(int currentMap){
        if(velocityY == 0 && !isDroppingThrough){
            playerY += 1;
            boolean standingOnSolid = checkCollision(false, currentMap);
            boolean standingOnOneWay = checkCollision(true, currentMap);
            playerY -= 1;
            if(standingOnSolid){
                isGrounded = true;
                dashAble = true;
            }else if(standingOnOneWay){
                if(down){
                    playerY += 2;
                    velocityY = 1;
                    isGrounded = false;
                    isDroppingThrough = true;
                }else{
                    isGrounded = true;
                    dashAble = true;
                }
            }else{
                isGrounded = false;
            }
        }
    }
    
    //player death handling
    public void respawnPlayer(int gridX, int gridY){
        this.playerX = spawnX;
        this.playerY = spawnY;
        this.velocityY = 0;
        this.isGrounded = false;
        this.dashAble = false;
        this.isJumping = false;
        this.isDroppingThrough = false;
        this.playerCurrentHealth = playerMaxHealth;
        for(Enemy enemy : enemies){
            enemy.resetToStart();
        }
    }
     
    private void triggerDeathSequence(int currentMap){
        if(!isDead){
            isDead = true;
            respawnTimerFrames = 0;
            deathCount++;
            for(Boss boss : bosses){
                if(boss.mapID == currentMap){
                    boss.resetToStart();
                }
            }
            if (objects != null) {
                for (GameObject obj : objects) {
                    if (obj.mapID == currentMap) {
                        if (obj.isTriggered && !savedCheckpointTriggeredObjects.contains(obj)) {
                            obj.isTriggered = false;
                        }
                        obj.timeElapsed = 0;
                        obj.currentX = obj.x;
                        obj.currentY = obj.y;
                        obj.resetToStart();
                    }
                }
            }
            sessionTriggeredObjects.clear();
            sessionTriggeredObjects.addAll(savedCheckpointTriggeredObjects);
            if(MapEditorWindow.instance != null && MapEditorWindow.instance.gameCanvas != null){
                MapEditorWindow.instance.gameCanvas.spawnDeathExplosion((int)this.playerX, (int)this.playerY - playerSize);
            }
            for(Enemy enemy : enemies){
                if(enemy.mapID == currentMap){
                    enemy.x = enemy.startX;
                    enemy.y = enemy.startY;
                    if(enemy instanceof FlyingEnemy){
                        FlyingEnemy fe = (FlyingEnemy) enemy;
                        fe.setAngle(0);
                    }
                    enemy.velY = 0;
                    enemy.isGrounded = false;
                }
            }
            for(int i = 0; i < inventory.length; i++){
                Item item = inventory[i];
                if(item != null){
                    boolean inCheckpoint = false;
                    for(Item cp : checkpointItem){
                        if(cp == item){
                            inCheckpoint = true;
                            break;
                        }
                    }
                    if(!inCheckpoint){
                        item.resetToStart();
                        worldItems.add(item);
                        inventory[i] = null;
                        if(item == equippedWeapon){
                            equippedWeapon = null;
                        }
                    }
                }
            }
            for(int i = 0; i < inventory.length; i++){
                inventory[i] = checkpointItem[i];
            }
            equippedHelmet = checkpointHelmet;
            equippedChestplate = checkpointChestplate;
            equippedPants = checkpointPants;
            equippedBoots = checkpointBoots;
            updateEquippedWeaponFromHotbar();
            for(ThrownProjectile proj : activeProjectiles){
                Item item = proj.item;
                if(item != null){
                    item.resetToStart();
                    worldItems.add(item);
                }
            }
            activeProjectiles.clear();
            for(Boss boss : bosses){
                boss.resetOnDeath();
            }
        }
    }

    //spawning
    public void setInitialSpawn(int x, int y){
        this.spawnX = x;
        this.spawnY = y;
        this.playerX = x;
        this.playerY = y;
        
        this.velocityY = 0;
        this.isGrounded = true;
        this.isDroppingThrough = false;
        this.hasDoubleJumped = false;
    }
    
    public void triggerWeaponAttack(){
        if(equippedWeapon != null && equippedWeapon.type == Item.ItemType.WEAPON){
            if(!equippedWeapon.isAttacking){
                equippedWeapon.isAttacking = true;
                equippedWeapon.isThrown = !equippedWeapon.moveWithPlayer;
                equippedWeapon.attackWaypointIndex = 0;
                equippedWeapon.attackProgress = 0.0;

                if(equippedWeapon.activeAttackPoints == null){
                    equippedWeapon.activeAttackPoints = new ArrayList<>();
                }
                equippedWeapon.activeAttackPoints.clear();
                equippedWeapon.activeAttackPoints.add(new Point((int) playerX, (int) playerY));
                
                if(equippedWeapon.reverseDirection){
                    int dirX = 0;
                    int dirY = 0;
                    if(left) dirX = -1;
                    else if(right) dirX = 1;
                    if(up) dirY = -1;
                    else if(down) dirY = 1;

                    if(dirX == 0 && dirY == 0){
                        dirX = facingRight ? 1 : -1;
                    }
                    currentAttackAngle = Math.atan2(dirY, dirX);
                }else{
                    currentAttackAngle = facingRight ? 0.0 : Math.PI;
                }

                if(equippedWeapon.attackX != null && !equippedWeapon.attackX.isEmpty()){
                    for(int i = 0; i < equippedWeapon.attackX.size(); i++){
                        int offX = equippedWeapon.attackX.get(i) - equippedWeapon.startX;
                        int offY = equippedWeapon.attackY.get(i) - equippedWeapon.startY;

                        Point rotated = rotateOffset(offX, offY, currentAttackAngle, equippedWeapon.reverseDirection);
                        equippedWeapon.activeAttackPoints.add(new Point((int) playerX + rotated.x, (int) playerY + rotated.y));
                    }
                }

                equippedWeapon.activeAttackPoints.add(new Point((int) playerX, (int) playerY));
                if(!equippedWeapon.activeAttackPoints.isEmpty()){
                    Point p = equippedWeapon.activeAttackPoints.get(0);
                    equippedWeapon.currentAttackX = p.x;
                    equippedWeapon.currentAttackY = p.y;
                }
            }
        }
    }

    private Point rotateOffset(int offX, int offY, double angle, boolean allow8Way){
        if(allow8Way){
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            int rotX = (int) Math.round(offX * cos - offY * sin);
            int rotY = (int) Math.round(offX * sin + offY * cos);
            return new Point(rotX, rotY);
        }else{
            return new Point(facingRight ? offX : -offX, offY);
        }
    }

    //inputs
    public void setLeft(boolean pressed) { this.left = pressed;}
    public void setRight(boolean pressed) { this.right = pressed;}
    public void setUp(boolean pressed) { this.up = pressed;}
    public void setDown(boolean pressed) { this.down = pressed;}
    public void setZoom(boolean pressed) { this.zoom = pressed;}
    public void setDash(boolean pressed) { this.dash = pressed;}
    public void setReset(boolean pressed) { this.reset = pressed;}

    //getters + setters
    public int getPlayerSize(){ return playerSize;}
    public int getPlayerX() { return (int)playerX;}
    public int getPlayerY() { return (int)playerY;}
    public double getVelocityY() { return velocityY;}
    public void setVelocityY(double val) { this.velocityY = val;}
    public boolean isGrounded() { return isGrounded;}
    public int getFps() { return fps;}
    public int getDeathCount(){ return this.deathCount;}
    public void setDeathCount(int num){ this.deathCount = num;}

    public void setPickUp(boolean pressed){
        if(pressed && !this.pickUpKey){
            checkItemPickup();
        }
        this.pickUpKey = pressed;
    }
    private void checkItemPickup(){
        Rectangle playerBounds = new Rectangle((int) playerX, (int) playerY - playerSize, playerSize, playerSize);
        for(int i = worldItems.size() - 1; i >= 0; i--){
            Item item = worldItems.get(i);
            if(!item.isInInventory && playerBounds.intersects(item.getBounds())){
                int freeSlot = -1;
                for(int s = 0; s < inventory.length; s++){
                    if(inventory[s] == null){
                    freeSlot = s;
                    break;
                    }
                }

                if(freeSlot != -1){
                    item.isInInventory = true;
                    inventory[freeSlot] = item;
                    worldItems.remove(i);
                    updateEquippedWeaponFromHotbar();
                    break;
                }
            }
        }
    }

    public void scrollHotbar(int direction){
        selectedHotbarIndex -= direction;
        if(selectedHotbarIndex < 0) selectedHotbarIndex = 9;
        if(selectedHotbarIndex > 9) selectedHotbarIndex = 0;
        updateEquippedWeaponFromHotbar();
    }

    public void updateEquippedWeaponFromHotbar(){
        Item activeItem = inventory[selectedHotbarIndex];
        if(activeItem != null && activeItem.type == Item.ItemType.WEAPON){
            if(equippedWeapon != null) equippedWeapon.isEquipped = false;
            activeItem.isEquipped = true;
            equippedWeapon = activeItem;
        }else{
            if(equippedWeapon != null){
                equippedWeapon.isEquipped = false;
                equippedWeapon = null;
            }
        }
    }

    public void triggerAttackOrThrow(){
        Item selectedItem = inventory[selectedHotbarIndex];
        if(selectedItem!= null && selectedItem.isProjectile){
            double spawnX = playerX + (playerSize / 2.0);
            double spawnY = playerY - (playerSize / 2.0);
            activeProjectiles.add(new ThrownProjectile(selectedItem, spawnX, spawnY, facingRight));

            if(selectedItem.type != Item.ItemType.WEAPON){
                inventory[selectedHotbarIndex] = null;
                updateEquippedWeaponFromHotbar();
            }
        }else if(equippedWeapon != null){
            triggerWeaponAttack();
        }
    }

    public void applyItemEffectsToPlayer(Item item, int currentMap){
        if(item.getTotalEffects() != null){
            for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : item.getTotalEffects().entrySet()){
                if(entry.getKey().name().contains("DAMAGE")){
                    playerCurrentHealth = Math.max(0, playerCurrentHealth - entry.getValue());
                    if(playerCurrentHealth <= 0) triggerDeathSequence(currentMap);
                }
                switch(entry.getKey()){
                    case HEALING:
                        playerCurrentHealth = Math.min(playerMaxHealth, playerCurrentHealth + entry.getValue());
                        break;
                    default: 
                        break;
                }
            }
        }
    }

    public void applyItemEffectsToEnemy(Enemy target, Item weapon, double baseDamage, double playerX, double playerY){
        if(target == null || target.currentHealth <= 0) return;

        double weaponDamage = 0;
        double fireDamage = 0;
        double lightningDamage = 0;
        int lightningBounces = 0;
        double bounceDistance = 150;

        if(weapon != null && weapon.getTotalEffects() != null){
            for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : weapon.getTotalEffects().entrySet()){
                if(entry.getKey().name().contains("DAMAGE")){
                    weaponDamage += entry.getValue();
                }
                switch(entry.getKey()){
                    case COLD_DAMAGE:
                        target.applyColdDamage();
                        break;
                    case FIRE_DAMAGE:
                        fireDamage += entry.getValue();
                        target.applyBurn(fireDamage * 0.03, 600);
                        break;
                    case LIGHTNING_DAMAGE:
                        lightningDamage += entry.getValue();
                        break;
                    case LIGHTNING_BOUNCE:
                        lightningBounces = entry.getValue().intValue();
                        break;
                    case LIGHTNING_BOUNCE_DISTANCE:
                        bounceDistance = entry.getValue();
                        break;
                    default:
                        break;
                }
            }
        }

        boolean isCrit = Math.random() < 0.15;
        double damageMultiplier = isCrit ? 1.5 : 1.0;
        double finalDamage = (baseDamage + weaponDamage) * damageMultiplier;

        target.takeDamage(finalDamage);
        target.canBeHit = true;

        if(lightningDamage > 0 && lightningBounces > 0){
            Enemy currentSource = target;
            java.util.Set<Enemy> bouncedEnemies = new java.util.HashSet<>();
            bouncedEnemies.add(currentSource);
            ArrayList<Point> lightningChainPoints = new ArrayList<>();
            lightningChainPoints.add(new Point(currentSource.x + currentSource.width / 2, currentSource.y - currentSource.height));
            for(int b = 0; b < lightningBounces; b++){
                Enemy nextTarget = null;
                double minDst = bounceDistance + 1;
                for(Enemy candidate : enemies){
                    if(candidate.mapID == target.mapID && !candidate.isDead && !bouncedEnemies.contains(candidate)){
                        double dist = Math.hypot((candidate.x + candidate.width / 2) - (currentSource.x + currentSource.width / 2), (candidate.y - candidate.height / 2) - (currentSource.y - currentSource.height / 2));
                        if(dist <= bounceDistance && dist < minDst){
                            minDst = dist;
                            nextTarget = candidate;
                        }
                    }
                }
                if(nextTarget != null){
                    bouncedEnemies.add(nextTarget);
                    nextTarget.takeDamage(lightningDamage);
                    lightningChainPoints.add(new Point(nextTarget.x + nextTarget.width / 2, nextTarget.y - nextTarget.height / 2));
                    if(nextTarget.currentHealth <= 0){
                        nextTarget.isDead = true;
                    }
                    currentSource = nextTarget;
                }else{
                    break;
                }
            }
            if(MapEditorWindow.instance != null && MapEditorWindow.instance.gameCanvas != null && lightningChainPoints.size() > 1){
                MapEditorWindow.instance.gameCanvas.activeLightningEffects.add(new LightningEffect(lightningChainPoints));
            }
        }
        if(target.currentHealth <= 0){
            target.isDead = true;
        }
    }

    public void equipArmor(Item item, int inventorySlotIndex){
        if(item == null) return;
        Item oldArmor = null;

        switch(item.type){
            case HELMET:
                oldArmor = equippedHelmet;
                equippedHelmet = item;
                break;
            case CHESTPLATE:
                oldArmor = equippedChestplate;
                equippedChestplate = item;
                break;
            case PANTS:
                oldArmor = equippedPants;
                equippedPants = item;
                break;
            case BOOTS:
                oldArmor = equippedBoots;
                equippedBoots = item;
                break;
            default:
                break;
        }

        item.isEquipped = true;
        inventory[inventorySlotIndex] = oldArmor;
        if(oldArmor != null){
            oldArmor.isEquipped = false;
        }
    }

    public void unequipArmor(Item.ItemType armorType, int targetInventorySlot){
        Item armorToUnequip = null;
        switch(armorType){
            case HELMET:
                armorToUnequip = equippedHelmet;
                equippedHelmet = null;
                break;
            case CHESTPLATE:
                armorToUnequip = equippedChestplate;
                equippedChestplate = null;
                break;
            case PANTS:
                armorToUnequip = equippedPants;
                equippedPants = null;
                break;
            case BOOTS:
                armorToUnequip = equippedBoots;
                equippedBoots = null;
                break;
            default:
                break;
        }

        if(armorToUnequip != null){
            armorToUnequip.isEquipped = false;
            inventory[targetInventorySlot] = armorToUnequip;
        }
    }

    public double getTotalArmorValue(){
        double totalArmor = 0;
        Item[] armors = {equippedHelmet, equippedChestplate, equippedPants, equippedBoots};
        for(Item armor : armors){
            if(armor != null){
                java.util.Map<ItemRegistry.Effect, Double> effects = armor.getTotalEffects();
                if(effects.containsKey(ItemRegistry.Effect.ARMOR)){
                    totalArmor += effects.get(ItemRegistry.Effect.ARMOR);
                }
            }
        }
        return totalArmor;
    }


    public void selectHotbarSlot(int index){
        if(index >= 0 && index < 10){
            this.selectedHotbarIndex = index;
            updateEquippedWeaponFromHotbar();
        }
    }

    public void resetTriggerTrackingState() {
        this.savedCheckpointTriggeredObjects.clear();
        this.sessionTriggeredObjects.clear();
    }
    public ArrayList<Enemy> getEnemies(){
        return this.enemies;
    }
}