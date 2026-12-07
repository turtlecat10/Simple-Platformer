package src.game;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;

public class Graphics extends JPanel implements ActionListener {


    public String keyUp = "UP";
    public String keyDown = "DOWN";
    public String keyLeft = "LEFT";
    public String keyRight = "RIGHT";
    public String keyZoom = "Z";
    public String keyDash = "X";
    public String keyReset = "R";
    public String keyPickup = "C";
    public String keyInventory = "E";
    public String keyAttack = "F";


    private double editorZoom = 1.0;

    public final int tileSize = 48;
    public static final int screenWidth = 1536;
    public static final int screenHeight = 864;
    public static final int worldWidth = 2880;
    public static final int worldHeight = 200 * 48;
    public final int playerSize = (int) (tileSize * 0.75);

    private int startGridX = 2;
    private int startGridY = 5;
    private int speed = 8;

    private int cameraX = 0;
    private int cameraY = 0;
    public int getCameraX(){ return this.cameraX;}
    public int getCameraY(){return this.cameraY;}
    public void setCameraX(int x){ this.cameraX = x;}
    public void setCameraY(int y){ this.cameraY = y;}

    public Rectangle lastIndicatorBounds = null;

    private int currentMap = 1;
    private ArrayList<GameObject> gameObjects;
    private boolean isEditorMode = true;
    private final Display display;
    private final Movement movement;
    private final Timer gameTimer;

    private final java.util.ArrayList<DeathParticle> deathParticles = new java.util.ArrayList<>();
    public final java.util.ArrayList<Enemy> activeEnemies = new java.util.ArrayList<>();
    private ArrayList<Particle> activeParticles = new ArrayList<>();
    public final ArrayList<LightningEffect> activeLightningEffects = new ArrayList<>();


    public final int virtualWidth = 1920;
    public final int virtualHeight = 1080;

    public Graphics(){
        Dimension canvasSize = new Dimension(screenWidth, screenHeight);
        this.setPreferredSize(canvasSize);
        this.setMinimumSize(canvasSize);
        this.setMaximumSize(canvasSize);
        this.setSize(canvasSize);

        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);

        this.gameObjects = new ArrayList<>();
        this.display = new Display(tileSize,screenWidth,screenHeight);

        this.movement = new Movement(tileSize, worldWidth, worldHeight, gameObjects, startGridX, startGridY, speed);

        setupKeyBindings();
        loadLevel(1);

        this.addMouseWheelListener(e ->{
            if(isEditorMode){
                double oldZoom = editorZoom;
                double zoomFactor = e.getPreciseWheelRotation() < 0 ? 1.15 : 0.85;
                editorZoom = Math.max(0.1, Math.min(10.0, editorZoom * zoomFactor));

                int panelWidth = getWidth();
                int panelHeight = getHeight();
                double scaleX1 = (double) panelWidth / virtualWidth;
                double scaleY1 = (double) panelHeight / virtualHeight;
                double scale1 = Math.min(scaleX1, scaleY1);

                int offsetX = (int) ((panelWidth - (virtualWidth * scale1)) / 2);
                int offsetY = (int) ((panelHeight - (virtualHeight * scale1)) / 2);

                int mouseX = e.getX();
                int mouseY = e.getY();

                double worldX = cameraX + (mouseX - offsetX) / (scale1 * oldZoom);
                double worldY = cameraY + (mouseY - offsetY) / (scale1 * oldZoom);

                cameraX = (int) (worldX - (mouseX - offsetX) / (scale1 * editorZoom));
                cameraY = (int) (worldY - (mouseY - offsetY) / (scale1 * editorZoom));

                if(cameraX < 0) cameraX = 0;
                if(cameraY < 0) cameraY = 0;

                Container parent = getTopLevelAncestor();
                if(parent instanceof MapEditorWindow){
                    ((MapEditorWindow) parent).updateZoomLabel();
                }
                repaint();
            }else{
                if(movement != null){
                    int notches = e.getWheelRotation();
                    movement.scrollHotbar(notches);
                    repaint();
                }
            }
        });

        this.gameTimer = new Timer(14, this);
        if(!isEditorMode){
            this.gameTimer.start();
        }
    }
    
    public void loadLevel(int mapID){
        this.currentMap = mapID;
        boolean found = false;

        for(GameObject obj : gameObjects){
            if(obj.mapID == currentMap && obj.type == GameObject.Type.spawnPoint){
                found = true;
                movement.setInitialSpawn(obj.x, obj.y);
                break;
            }
        }
        if(!found){
            movement.setInitialSpawn(0,0);
        }
        repaint();
    }
    
    public void setEditorMode(boolean status){
        this.isEditorMode = status;
        if(status){
            this.gameTimer.stop();
        }else{
            this.gameTimer.start();
        }
        repaint();
    }
        
    private void centerCameraOnPLayer(){
        int targetCamX = movement.getPlayerX() - (screenWidth / 2) + (playerSize / 2);
        int targetCamY = movement.getPlayerY() - (screenHeight / 2) + (playerSize / 2);

        if(targetCamX < 0) targetCamX = 0;
        if(targetCamY < 0) targetCamY = 0;

        this.cameraX = targetCamX;
        this.cameraY = targetCamY;
    }
    
    @Override 
    public void actionPerformed(ActionEvent e){
        if(!isEditorMode){
            movement.update(currentMap);
            centerCameraOnPLayer();
            repaint();
        }
    }

    public void setupKeyBindings(){
        InputMap im = this.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = this.getActionMap();
        im.clear();
        am.clear();

        // --- LEFT ARROW ---
        im.put(KeyStroke.getKeyStroke(keyLeft), "pLeft");
        am.put("pLeft", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                if (isEditorMode) {
                    Container parent = getTopLevelAncestor();
                    if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamLeft(true);
                } else {
                    movement.setLeft(true);
                }
            }
        });
        im.put(KeyStroke.getKeyStroke("released " + keyLeft), "rLeft");
        am.put("rLeft", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                Container parent = getTopLevelAncestor();
                if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamLeft(false);
                movement.setLeft(false);
            } 
        });

        // --- RIGHT ARROW ---
        im.put(KeyStroke.getKeyStroke(keyRight), "pRight");
        am.put("pRight", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                if (isEditorMode) {
                    Container parent = getTopLevelAncestor();
                    if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamRight(true);
                } else {
                    movement.setRight(true);
                }
            }
        });
        im.put(KeyStroke.getKeyStroke("released "+ keyRight), "rRight");
        am.put("rRight", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                Container parent = getTopLevelAncestor();
                if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamRight(false);
                movement.setRight(false);
            } 
        });

        // --- UP ARROW ---
        im.put(KeyStroke.getKeyStroke(keyUp), "pUp");
        am.put("pUp", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                if (isEditorMode) {
                    Container parent = getTopLevelAncestor();
                    if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamUp(true);
                } else {
                    movement.setUp(true);
                }
            }
        });
        im.put(KeyStroke.getKeyStroke("released " + keyUp), "rUp");
        am.put("rUp", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                Container parent = getTopLevelAncestor();
                if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamUp(false);
                movement.setUp(false);
            } 
        });

        // --- DOWN ARROW ---
        im.put(KeyStroke.getKeyStroke(keyDown), "pDown");
        am.put("pDown", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                if (isEditorMode) {
                    Container parent = getTopLevelAncestor();
                    if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamDown(true);
                } else {
                    movement.setDown(true);
                }
            }
        });
        im.put(KeyStroke.getKeyStroke("released " + keyDown), "rDown");
        am.put("rDown", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                Container parent = getTopLevelAncestor();
                if (parent instanceof MapEditorWindow) ((MapEditorWindow)parent).setCamDown(false);
                movement.setDown(false);
            } 
        });

        // --- CORE MODIFIERS ---
        im.put(KeyStroke.getKeyStroke(keyZoom), "pShift");
        am.put("pShift", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                movement.setZoom(true);
            }
        });
        im.put(KeyStroke.getKeyStroke("released " + keyZoom), "rShift");
        am.put("rShift", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                movement.setZoom(false);
            }
        });
        
        im.put(KeyStroke.getKeyStroke(keyDash), "pX");
        am.put("pX", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                movement.setDash(true);
            }
        });
        im.put(KeyStroke.getKeyStroke("released " + keyDash), "rX");
        am.put("rX", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                movement.setDash(false);
            }
        });

        im.put(KeyStroke.getKeyStroke(keyReset), "pR");
        am.put("pR", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                movement.setReset(true);
            }
        });
        im.put(KeyStroke.getKeyStroke("released " + keyReset), "rR");
        am.put("rR", new AbstractAction() {
            public void actionPerformed(ActionEvent e){
                movement.setReset(false);
            }
        });
        
        im.put(KeyStroke.getKeyStroke("ESCAPE"), "clearEditorSelection");
        am.put("clearEditorSelection", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Container parent = getTopLevelAncestor();
                if (parent instanceof MapEditorWindow) {
                    ((MapEditorWindow)parent).clearSelectionPoints();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke(keyPickup), "pPickup");
        am.put("pPickup", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                if(isEditorMode) return;
                movement.setPickUp(true);
            }
        });

        im.put(KeyStroke.getKeyStroke("released " + keyPickup), "rPickup");
        am.put("rPickup", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                movement.setPickUp(false);
            }
        });

        im.put(KeyStroke.getKeyStroke(keyInventory), "pInventory");
        am.put("pInventory", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                if(isEditorMode) return;
                Container parent = getTopLevelAncestor();
                if(parent instanceof MapEditorWindow){
                    ((MapEditorWindow)parent).openInventoryWindow();
                }
            }
        });
        
        im.put(KeyStroke.getKeyStroke(keyAttack), "pAttack");
        am.put("pAttack", new AbstractAction(){
            public void actionPerformed(ActionEvent e){
                if(isEditorMode) return;
                if(movement != null && movement.equippedWeapon != null){
                    movement.triggerAttackOrThrow();
                }
            }
        });
    
    }

    @Override
    protected void paintComponent(java.awt.Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        drawLevelCanvas(g2, currentMap, true, getWidth(), getHeight());

        java.awt.geom.AffineTransform oldTransform = g2.getTransform();
        double scaleX = (double) getWidth() / virtualWidth;
        double scaleY = (double) getHeight() / virtualHeight;
        double scale = Math.min(scaleX, scaleY);
        int offsetX = (int) ((getWidth() - (virtualWidth * scale)) / 2);
        int offsetY = (int) ((getHeight() - (virtualHeight * scale)) / 2);
    
        double effectiveScale = scale * editorZoom;
        g2.translate(offsetX, offsetY);
        g2.scale(effectiveScale, effectiveScale);
        g2.translate(-this.cameraX, -this.cameraY);

        for(int i = deathParticles.size() - 1; i >= 0; i--){
            DeathParticle p = deathParticles.get(i);
            p.update();
            if(p.alpha <= 0){
                deathParticles.remove(i);
                continue;
            }
            g2.setColor(new Color(255, (int)(Math.random() * 100), 0, p.alpha));
            g2.fillRect((int)p.x, (int)p.y, p.size, p.size);
        }

        g2.setTransform(oldTransform);

        Object selectedTarget = null;

        if(MapEditorWindow.instance != null){
            if(MapEditorWindow.instance.getPropertyEditingObject() != null){
                selectedTarget = MapEditorWindow.instance.getPropertyEditingObject();
            }else if(MapEditorWindow.instance.getSelectedEnemy() != null){
                selectedTarget = MapEditorWindow.instance.getSelectedEnemy();
            }else if(MapEditorWindow.instance.getSelectedItem() != null){
                selectedTarget = MapEditorWindow.instance.getSelectedItem();
            }
        }


        if(this.isEditorMode && selectedTarget != null){
            int targetX = 0, targetY = 0, targetW = 36, targetH = 36;
            Color indicatorColor = Color.GRAY;

            if(selectedTarget instanceof GameObject){
                GameObject obj = (GameObject) selectedTarget;
                if(obj.mapID == currentMap){
                    targetX = obj.x;
                    targetY = obj.y - obj.height;
                    targetW = obj.width;
                    targetW = obj.width;
                    targetH = obj.height;

                    switch(obj.type){
                        case solid: indicatorColor = Color.GREEN; break;
                        case oneWay: indicatorColor = new Color(147, 112, 219); break;
                        case death: indicatorColor = Color.RED; break;
                        case respawn: indicatorColor = Color.BLUE; break;
                        case spawnPoint: indicatorColor = Color.YELLOW; break;
                        case ladder: indicatorColor = new Color(150, 75, 0); break;
                        case win: indicatorColor = new Color(212, 175, 55); break;
                        case trigger: indicatorColor = Color.ORANGE; break;
                        case teleporter: indicatorColor = Color.CYAN; break;
                        default: indicatorColor = Color.GRAY; break;
                    }
                }
            }else if(selectedTarget instanceof Enemy){
                Enemy en = (Enemy) selectedTarget;
                if(en.mapID == currentMap){
                    targetX = en.x;
                    targetY = en.y - en.height;
                    targetW = en.width;
                    targetH = en.height;
                    indicatorColor = en.getParticleColor();
                }
            }else if(selectedTarget instanceof Item){
                Item it = (Item) selectedTarget;
                if(it.mapID == currentMap){
                    targetX = it.x;
                    targetY = it.y - it.height;
                    targetW = it.width;
                    targetH = it.height;
                    indicatorColor = it.color != null ? it.color : Color.YELLOW;
                }
            }

            int centerX = targetX + targetW / 2;
            int centerY = targetY + targetH / 2;

            int viewWidth = (int) (virtualWidth / editorZoom);
            int viewHeight = (int) (virtualHeight / editorZoom);

            boolean isOffScreen = (targetX + targetW < cameraX) || targetX > cameraX + viewWidth || targetY + targetH < cameraY || targetY > cameraY + viewHeight;

            if(isOffScreen){
                int screenCamCenterX = cameraX + (int) viewWidth / 2;
                int screenCamCenterY = cameraY + (int) viewHeight / 2;

                double dx = centerX - screenCamCenterX;
                double dy = centerY - screenCamCenterY;
                double angle = Math.atan2(dy, dx);
                int dist = (int) Math.hypot(dx, dy);

                int margin = 50;
                int minX = cameraX + margin;
                int maxX = cameraX + (int) viewWidth - 240 - margin;
                int minY = cameraY + margin;
                int maxY = cameraY + (int) viewHeight - margin;

                double scaleX1 = (dx != 0) ? (dx > 0 ? (maxX - screenCamCenterX) / dx : (minX - screenCamCenterX) / dx) : Double.MAX_VALUE;
                double scaleY1 = (dy != 0) ? (dy > 0 ? (maxY - screenCamCenterY) / dy : (minY - screenCamCenterY) / dy) : Double.MAX_VALUE;
                double scaleFactor = Math.min(scaleX1, scaleY1);

                int arrowX = screenCamCenterX + (int) (dx * scaleFactor);
                int arrowY = screenCamCenterY + (int) (dy * scaleFactor);

                arrowX = Math.max(minX, Math.min(maxX, arrowX));
                arrowY = Math.max(minY, Math.min(maxY, arrowY));

                double panelScaleX = (double) getWidth() / virtualWidth;
                double panelScaleY = (double) getHeight() / virtualHeight;
                double panelScale = Math.min(panelScaleX, panelScaleY);
                double effectiveScale1 = panelScale * editorZoom;

                int panelOffsetX = (int) ((getWidth() - (virtualWidth * panelScale)) / 2);
                int panelOffsetY = (int) ((getHeight() - (virtualHeight * panelScale)) / 2);

                int screenArrowX = panelOffsetX + (int)((arrowX - cameraX) * effectiveScale1);
                int screenArrowY = panelOffsetY + (int)((arrowY - cameraY) * effectiveScale1);

                java.awt.geom.AffineTransform savedTransform = g2.getTransform();
                g2.translate(screenArrowX, screenArrowY);
                g2.rotate(angle);

                g2.setColor(indicatorColor);
                g2.setStroke(new java.awt.BasicStroke(2.5f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));

                g2.drawLine(16, 0, 6, -6);
                g2.drawLine(16, 0, 6, 6);
                g2.drawLine(-12, 0, 16, 0);
                g2.drawLine(-12, 0, -18, -6);
                g2.drawLine(-14, 0, -20, 0);
                g2.drawLine(-12, 0, -18, 6);

                g2.setTransform(savedTransform);

                String distStr = dist + "px";
                g2.setFont(new Font("Arial", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                int strW = fm.stringWidth(distStr);

                g2.setColor(new Color(0, 0, 0, 200));
                g2.fillRect(screenArrowX - strW / 2 - 4, screenArrowY + 16, strW + 8, 20);
                g2.setColor(Color.YELLOW);
                g2.drawString(distStr, screenArrowX - strW / 2, screenArrowY + 30);

                lastIndicatorBounds = new Rectangle(screenArrowX - strW / 2 - 4, screenArrowY + 16, strW + 8, 20);
            }else{
                lastIndicatorBounds = null;
            }
        }else{
            lastIndicatorBounds = null;
        }

        g2.setFont(new Font("Arial", Font.BOLD, 14));

        if (isEditorMode) {
            g2.setColor(Color.GREEN);
            g2.drawString(String.format("✏ MAP CANVAS EDITOR ACTIVE [Cam: %d, %d]", this.cameraX, this.cameraY), 15, 25);
        } else {
            if(movement != null){
                g2.setColor(new Color(0, 0, 0, 160));
                g2.fillRect(8, 8, 120, 24);
                g2.setColor(Color.BLACK);
                g2.drawRect(8, 8, 120, 24);

                g2.setColor(Color.RED);
                g2.drawString(String.format("Deaths: %d", movement.getDeathCount()), 15, 25);
            }
        }
        
        if(!isEditorMode && movement != null){
            int slotSize = 48;
            int hotbarWidth = 10 * slotSize;
            int hotbarX = (getWidth() - hotbarWidth) / 2;
            int hotbarY = getHeight() - 70;

            g2.setColor(new Color(0, 0, 0, 180));
            g2.fillRect(hotbarX - 4, hotbarY - 4, hotbarWidth + 8, slotSize + 8);

            for(int i = 0; i < 10; i++){
                int sx = hotbarX + (i * slotSize);
                int sy = hotbarY;

                g2.setColor(new Color(50, 50, 50));
                g2.fillRect(sx, sy, slotSize, slotSize);
                // g2.setStroke(new BasicStroke(i == movement.selectedHotbarIndex ? 3f : 1.5f));
                // g2.drawRect(sx, sy, slotSize, slotSize);

                Item item = movement.inventory[i];
                if(item != null){
                    g2.setColor(item.color != null ? item.color : Color.WHITE);
                    g2.fillRect(sx + 8, sy + 8, slotSize - 16, slotSize - 16);
                }
                g2.setColor(i == movement.selectedHotbarIndex ? Color.YELLOW : Color.DARK_GRAY);
                g2.setStroke(new BasicStroke(i == movement.selectedHotbarIndex ? 2.5f : 1.0f));
                g2.drawRect(sx, sy, slotSize - 1, slotSize - 1);
            }
        }

        g2.dispose();
    }
    
    public void spawnDeathExplosion(int x, int y){
        int particleCount = 35;
        for(int i = 0; i < particleCount; i++){
            deathParticles.add(new DeathParticle(x + (getPlayerSize() / 2), y + getPlayerSize() / 2));
        }
    }

    public void spawnDeathParticles(int x, int y, int width, int height, Color color){
        double centerX = x + width / 2.0;
        double centerY = y - height / 2.0;
        for(int i = 0; i < 18; i++){
            activeParticles.add(new Particle(centerX, centerY, color));
        }
    }

    public void updateAndRenderParticles(Graphics2D g2){
        for(int i = activeParticles.size() - 1; i >= 0; i--){
            Particle p = activeParticles.get(i);
            p.update();
            p.draw(g2);
            if(p.life <= 0){
                activeParticles.remove(i);
            }
        }
    }

    public void drawLevelCanvas(Graphics2D g2, int mapID, boolean drawPlayer, int panelWidth, int panelHeight){
        java.awt.geom.AffineTransform oldTransform = g2.getTransform();

        double scaleX = (double) panelWidth / virtualWidth;
        double scaleY = (double) panelHeight / virtualHeight;
        double scale = Math.min(scaleX, scaleY);


        int offsetX = (int) ((panelWidth - virtualWidth * scale)) / 2;
        int offsetY = (int) ((panelHeight - virtualHeight * scale)) / 2;

        double effectiveScale = scale * editorZoom;
        g2.translate(offsetX, offsetY);
        g2.scale(effectiveScale, effectiveScale);
        g2.translate(-this.cameraX, -this.cameraY);

        if(gameObjects != null){
            for(GameObject obj : gameObjects){
                if(obj.mapID != mapID) continue;
                if(obj.isTriggered && !obj.triggeredDisplay) continue;

                int renderX = obj.currentX;
                int renderY = obj.currentY - obj.height; // Convert bottom-left Y to top-left Y for rendering

                switch(obj.type){
                    case solid: g2.setColor(Color.GREEN); break;
                    case oneWay: g2.setColor(new Color(147, 112, 219)); break;
                    case death: g2.setColor(Color.RED); break;
                    case respawn: g2.setColor(Color.BLUE); break;
                    case spawnPoint: g2.setColor(Color.YELLOW); break;
                    case ladder: g2.setColor(new Color(150, 75, 0)); break;
                    case win: g2.setColor(new Color(212, 175, 55)); break;
                    case trigger: g2.setColor(Color.ORANGE); break;
                    case teleporter: g2.setColor(Color.CYAN); break;
                    default: g2.setColor(Color.GRAY); break;
                }
                g2.fillRect(renderX, renderY, obj.width, obj.height);
                g2.setColor(Color.black);
                g2.drawRect(renderX, renderY, obj.width, obj.height);
            }
        }
        
        if(movement != null && movement.getEnemies() != null){
            for(Enemy enemy : movement.getEnemies()){
                if(enemy.mapID == mapID && enemy.isDead){
                    updateAndRenderParticles(g2);
                }
                if(enemy.mapID == mapID && !enemy.isDead){
                    enemy.draw(g2);

                    Enemy currentSelected = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.getSelectedEnemy() : null;
                    if(enemy == currentSelected && isEditorMode){
                        Stroke oldStroke = g2.getStroke();
                        g2.setColor(Color.CYAN);
                        g2.setStroke(new java.awt.BasicStroke(4.0f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0.0f));
                        g2.drawRect(enemy.x, enemy.y - enemy.height, enemy.width, enemy.height);
                        g2.setStroke(oldStroke);
                    }
                    if(enemy.currentHealth < enemy.maxHealth){
                        int barWidth = enemy.width;
                        int barHeight = 6;
                        int barX = enemy.x;
                        int barY = enemy.y - enemy.height - 10;

                        g2.setColor(Color.GRAY);
                        g2.fillRect(barX, barY, barWidth, barHeight);

                        double healthPercent = Math.max(0.0, enemy.currentHealth / enemy.maxHealth);
                        int currentBarWidth = (int) (barWidth * healthPercent);

                        g2.setColor(Color.RED);
                        g2.fillRect(barX, barY, currentBarWidth, barHeight);

                        g2.setColor(Color.BLACK);
                        g2.drawRect(barX, barY, barWidth, barHeight);
                    }
                }
            }
        }
        
        if(movement != null && movement.worldItems != null){
            for(Item item : movement.worldItems){
                if(item.mapID == mapID && (!item.isInInventory || item.isEquipped)){
                    item.draw(g2);
                    Item currentSelected = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.getSelectedItem() : null;
                    if(item == currentSelected && isEditorMode){
                        Stroke oldStroke = g2.getStroke();
                        g2.setColor(Color.CYAN);
                        g2.setStroke(new java.awt.BasicStroke(2.0f));
                        g2.drawRect(item.x, item.y - item.height, item.width, item.height);
                        g2.setStroke(oldStroke);
                        renderSelectedItemProjectilePath(g2, item);
                        if(item.type == Item.ItemType.WEAPON){
                            renderselectedItemAttackPath(g2, item);
                        }
                        
                    }
                }
            }
        }
        if(movement != null && movement.equippedWeapon != null && movement.equippedWeapon.isAttacking){
            movement.equippedWeapon.draw(g2);
        }

        if(movement != null && movement.bosses != null){
            for(Boss boss : movement.bosses){
                if(boss.mapID == mapID && !boss.isDead){
                    boss.draw(g2);
                    Boss currentSelected = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.getSelectedBoss() : null;
                    if(boss == currentSelected && isEditorMode){
                        Stroke oldStroke = g2.getStroke();
                        g2.setColor(Color.CYAN);
                        g2.setStroke(new java.awt.BasicStroke(4.0f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 10.f, new float[]{4f}, 0.0f));
                        g2.drawRect(boss.x, boss.y - boss.height, boss.width, boss.height);
                        g2.setStroke(oldStroke);
                    }
                }
            }
        }
        Boss selectedBoss = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.getSelectedBoss() : null;
        if(selectedBoss != null && selectedBoss.mapID == mapID && isEditorMode){
            if(selectedBoss.currentPhaseIndex>= 0 && selectedBoss.currentPhaseIndex < selectedBoss.phases.size()){
                BossPhase activePhase = selectedBoss.phases.get(selectedBoss.currentPhaseIndex);
                if(activePhase.movementType == BossPhase.MovementType.WAYPOINTS && !activePhase.pathX.isEmpty()){
                    ArrayList<Point> points = new ArrayList<>();
                    points.add(new Point(selectedBoss.x, selectedBoss.y));
                    for(int i = 0; i < activePhase.pathX.size(); i++){
                        points.add(new Point(activePhase.pathX.get(i), activePhase.pathY.get(i)));
                    }
                    points.add(new Point(selectedBoss.x, selectedBoss.y));

                    g2.setStroke(new java.awt.BasicStroke(2.5f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 10.f, new float[]{6f}, 0f));

                    for(int i = 0; i < points.size() - 1; i ++){
                        Point p1 = points.get(i);
                        Point p2 = points.get(i + 1);

                        int p1CenterX = p1.x + selectedBoss.width / 2;
                        int p1CenterY = p1.y - selectedBoss.height / 2;
                        int p2CenterX = p2.x + selectedBoss.width / 2;
                        int p2CenterY = p2.y - selectedBoss.height / 2;

                        if(i == points.size() - 2){
                            g2.setColor(new Color(255, 0, 255, 180));
                        }else{
                            g2.setColor(Color.MAGENTA);
                        }
                        g2.drawLine(p1CenterX, p1CenterY, p2CenterX, p2CenterY);

                        double val = (i < activePhase.pathSpeed.size()) ? activePhase.pathSpeed.get(i) : 2.0;
                        boolean isSpd = (i < activePhase.pathSpeedIsSpeed.size()) ? activePhase.pathSpeedIsSpeed.get(i) : true;
                        String labelText = val + (isSpd ? " px/f" : " frames");

                        int midX = (p1CenterX + p2CenterX) / 2;
                        int midY = (p1CenterY + p2CenterY) / 2 - 10;

                        g2.setFont(new Font("Arial", Font.BOLD, 11));
                        FontMetrics fm = g2.getFontMetrics();
                        int textWidth = fm.stringWidth(labelText);

                        g2.setColor(new Color(0, 0, 0, 180));
                        g2.fillRect(midX - textWidth / 2 - 3, midY - fm.getHeight() + 2, textWidth + 6, fm.getHeight());
                        g2.setColor(Color.CYAN);
                        g2.drawString(labelText, midX - textWidth / 2, midY);

                        if(i < activePhase.pathX.size()){
                            int renderTopY = p2.y - selectedBoss.height;
                            g2.setColor(new Color(200, 0, 200, 120));
                            g2.fillRect(p2.x, renderTopY, selectedBoss.width, selectedBoss.height);
                            g2.setColor(Color.YELLOW);
                            g2.drawRect(p2.x, renderTopY, selectedBoss.width, selectedBoss.height);
                        }
                    }




                    g2.setColor(new Color(255, 0, 255, 180));
                    g2.setStroke(new java.awt.BasicStroke(2.0f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0.0f));

                    int prevX = selectedBoss.x + selectedBoss.width / 2;
                    int prevY = (selectedBoss.y - selectedBoss.height /  2);
                    
                    for(int i = 0; i < activePhase.pathX.size(); i++){
                        int wx = activePhase.pathX.get(i) + selectedBoss.width / 2;
                        int wy = (activePhase.pathY.get(i) - selectedBoss.height / 2);
                        g2.drawLine(prevX, prevY, wx, wy);
                        g2.drawRect(activePhase.pathX.get(i), activePhase.pathY.get(i) - selectedBoss.height, selectedBoss.width, selectedBoss.height);
                        prevX = wx;
                        prevY = wy;
                    }
                }
            }
        }

        if(movement != null && movement.activeProjectiles != null){
            for(ThrownProjectile proj : movement.activeProjectiles){
                proj.draw(g2);
            }
        }

        for(int i = activeLightningEffects.size() -1; i >= 0; i--){
            LightningEffect lf = activeLightningEffects.get(i);
            lf.alphaFrames--;
            if(lf.alphaFrames <= 0){
                activeLightningEffects.remove(i);
                continue;
            }
            float opacity = (float) lf.alphaFrames / 60.0f;
            Stroke oldStroke = g2.getStroke();
            g2.setColor(new Color(0, 150, 255, (int)(opacity*255)));
            g2.setStroke(new java.awt.BasicStroke(2.0f));

            for(int p = 0; p <lf.points.size() - 1; p++){
                Point p1 = lf.points.get(p);
                Point p2 = lf.points.get(p + 1);

                int midX = (p1.x + p2.x) / 2 + (int) ((Math.random() - 0.5) * 16);
                int midY = (p1.y + p2.y) / 2 + (int) ((Math.random() - 0.5) * 16);

                g2.drawLine(p1.x, p1.y, midX, midY);
                g2.drawLine(midX, midY, p2.x, p2.y);
            }
            g2.setStroke(oldStroke);
        }


        Enemy currentSelected = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.getSelectedEnemy() : null;
        if(currentSelected != null && currentSelected.hasPathfinding && this.isEditorMode && currentSelected instanceof FlyingEnemy){
            FlyingEnemy fe = (FlyingEnemy) currentSelected;

            g2.setColor(new Color(0, 191, 255, 150));
            g2.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0.0f));

            double simX = fe.x;
            double simY = fe.y;

            Point prevPt = new Point((int) simX + fe.width / 2, (int) simY - fe.height / 2);

            for(int frame = 0; frame < 300; frame += 1){
                double dx = getMovement().getPlayerX() - simX;
                double dy = getMovement().getPlayerY() - simY;
                double dist = Math.hypot(dx, dy);
                if(dist> 1){
                    simX += (dx / dist) * Math.abs(fe.getXSpeed() * 15) * 0.5;
                    simY += (dy / dist) * Math.abs(fe.getYSpeed() * 15) * 0.5;
                }
                Point nextPt = new Point((int) simX + fe.width / 2, (int) simY - fe.height / 2);
                g2.drawLine(prevPt.x, prevPt.y, nextPt.x, nextPt.y);
                prevPt = nextPt;
            }
            


        }else if(this.isEditorMode && currentSelected instanceof FlyingEnemy && currentSelected.mapID == mapID){
            FlyingEnemy fe = (FlyingEnemy) currentSelected;

            g2.setColor(new Color(0, 191, 255, 150));
            g2.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0.0f));

            int prevX = -1;
            int prevY = -1;

            for(int t = 0; t <= 300; t += 1){
                double simAngle = fe.getAngle() + t;

                double targetX = fe.getHomeX() + Math.sin(simAngle * fe.getXSpeed()) * fe.getXRange();
                double targetY = fe.getHomeY() + Math.cos(simAngle * fe.getYSpeed()) * fe.getYRange();

                int currX = (int) Math.round(targetX) + (fe.width / 2);
                int currY = (int) Math.round(targetY) - (fe.height / 2);

                if(prevX != -1 && prevY != -1){
                    g2.drawLine(prevX, prevY, currX, currY);
                }
                prevX = currX;
                prevY = currY;
            }
        }


        if(drawPlayer && movement != null){
            if(!movement.isDead){
                g2.setColor(Color.WHITE);
                g2.fillRect(movement.getPlayerX(), movement.getPlayerY() - playerSize, playerSize, playerSize);
                g2.setColor(Color.BLUE);
                g2.drawRect(movement.getPlayerX(), movement.getPlayerY() - playerSize, playerSize, playerSize);

                int barWidth = playerSize;
                int barHeight = 6;
                int barX = movement.getPlayerX();
                int barY = movement.getPlayerY() - playerSize - 10;

                g2.setColor(Color.GRAY);
                g2.fillRect(barX, barY, barWidth, barHeight);

                double healthPercent = Math.max(0.0, movement.playerCurrentHealth / movement.playerMaxHealth);
                int currentBarWidth = (int) (barWidth * healthPercent);
                g2.setColor(Color.RED);

                g2.fillRect(barX, barY, currentBarWidth, barHeight);

                g2.setColor(Color.BLACK);
                g2.drawRect(barX, barY, barWidth, barHeight);
            }
        }

        if (this.isEditorMode && drawPlayer) {
            g2.setStroke(new java.awt.BasicStroke(1.0f));
            g2.setColor(new Color(255, 255, 255, 30));

            int viewWidth = (int) (virtualWidth / editorZoom);
            int viewHeight = (int) (virtualHeight / editorZoom);

            int startGridX = (cameraX / tileSize) * tileSize - tileSize;
            int endGridX = cameraX + viewWidth + tileSize * 2;
            int startGridY = (cameraY / tileSize) * tileSize - tileSize;
            int endGridY = cameraY + viewHeight + tileSize * 2;

            for (int x = startGridX; x < endGridX; x += tileSize) {
                g2.drawLine(x, cameraY, x, cameraY + viewHeight + tileSize);
            }
            
            for (int y = startGridY; y < endGridY; y += tileSize) {
                g2.drawLine(cameraX, y, cameraX + viewWidth + tileSize, y);
            }

            java.awt.Point anchor = MapEditorWindow.instance.getBottomLeftCorner();
            java.awt.Point hover = MapEditorWindow.instance.getCurrentHoverPoint();
            GameObject.Type brush = MapEditorWindow.instance.getActiveBrushType();
            if (anchor != null && hover != null && brush != null) {
                int previewX, previewY, previewWidth, previewHeight;
                if(!MapEditorWindow.instance.getFreePlace()){
                    int cellX = Math.floorDiv(hover.x, tileSize);
                    int cellY = Math.floorDiv(hover.y, tileSize);
                    
                    boolean leftOfStart = (cellX * tileSize) < anchor.x;
                    boolean aboveStart = (cellY * tileSize) < (anchor.y - tileSize);

                    int targetMinX = leftOfStart ? (cellX * tileSize) : anchor.x;
                    int targetMaxX = leftOfStart ? anchor.x : ((cellX + 1) * tileSize);
                    
                    int targetMinY = aboveStart ? (cellY * tileSize) : (anchor.y - tileSize);
                    int targetMaxY = aboveStart ? anchor.y : ((cellY + 1) * tileSize);

                    previewX = targetMinX;
                    previewY = targetMaxY; // top-left for rendering rectangle
                    previewWidth = targetMaxX - targetMinX;
                    previewHeight = targetMaxY - targetMinY;
                }else{
                    previewX = Math.min(anchor.x, hover.x);
                    int rawMinY = Math.min(anchor.y, hover.y);
                    int rawMaxY = Math.max(anchor.y, hover.y);
                    previewY = rawMaxY;
                    previewWidth = Math.abs(hover.x - anchor.x);
                    previewHeight = Math.abs(hover.y - anchor.y);
                }

                if (previewWidth == 0) previewWidth = tileSize;
                if (previewHeight == 0) previewHeight = tileSize;

                Color previewColor;
                switch (brush) {
                    case solid: previewColor = Color.GREEN; break;
                    case oneWay: previewColor = new Color(147, 112, 219); break;
                    case death: previewColor = Color.RED; break;
                    case respawn: previewColor = Color.BLUE; break;
                    case spawnPoint: previewColor = Color.YELLOW; break;
                    case ladder: previewColor = new Color(150, 75, 0); break;
                    case win: previewColor = new Color(212, 175, 55); break;
                    case trigger: previewColor = Color.ORANGE; break;
                    case teleporter: previewColor = Color.CYAN; break;
                    default: previewColor = Color.GRAY; break;
                }

                int renderPreviewY = previewY - previewHeight;
                g2.setColor(new Color(previewColor.getRed(), previewColor.getGreen(), previewColor.getBlue(), 100));
                g2.fillRect(previewX, renderPreviewY, previewWidth, previewHeight);

                g2.setColor(previewColor);
                g2.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0.0f));
                g2.drawRect(previewX, renderPreviewY, previewWidth, previewHeight);
            }
        }

        int activeChannel = MapEditorWindow.instance.getHighlightedBroadcastChannel();
        GameObject activeTriggerObj = MapEditorWindow.instance.getPropertyEditingObject();
        GameObject editingObj = MapEditorWindow.instance.getPropertyEditingObject();

        if(this.isEditorMode && activeChannel > 0 && activeTriggerObj != null && activeTriggerObj.mapID == mapID){
            int triggerCenterX = activeTriggerObj.x + (activeTriggerObj.width / 2);
            int triggerCenterY = (activeTriggerObj.y - activeTriggerObj.height) + (activeTriggerObj.height / 2);

            for (GameObject obj : gameObjects) {
                if (obj.mapID == mapID && obj.triggeredBy == activeChannel) {
                    int objTopY = obj.y - obj.height;
                    g2.setColor(new Color(0, 255, 255, 60));
                    g2.fillRect(obj.x, objTopY, obj.width, obj.height);
                    
                    g2.setColor(Color.CYAN);
                    g2.setStroke(new java.awt.BasicStroke(2.0f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0.0f));
                    g2.drawRect(obj.x, objTopY, obj.width, obj.height);

                    int targetCenterX = obj.x + (obj.width / 2);
                    int targetCenterY = objTopY + (obj.height / 2);

                    g2.setStroke(new java.awt.BasicStroke(1.5f));
                    g2.drawLine(triggerCenterX, triggerCenterY, targetCenterX, targetCenterY);
                    g2.fillOval(targetCenterX - 4, targetCenterY - 4, 8, 8);
                }
            }
        }

        if(MapEditorWindow.instance != null && isEditorMode){
            GameObject selectedObj = MapEditorWindow.instance.getPropertyEditingObject();
            if(selectedObj != null && selectedObj.mapID == mapID){
                renderSelectedObjectPath(g2, selectedObj, false);
                renderSelectedObjectPath(g2, selectedObj, true);
            }
        }

        GameObject activeEditingBlock = MapEditorWindow.instance.getPropertyEditingObject();
        Point pathCursor = MapEditorWindow.instance.getPathHoverPoint();
        
        if (this.isEditorMode && activeEditingBlock != null && pathCursor != null && activeEditingBlock.mapID == mapID) {
            String modeName = MapEditorWindow.instance.getCurrentPathClickModeName();
            
            int origCenterX = activeEditingBlock.x + (activeEditingBlock.width / 2);
            int origCenterY = (activeEditingBlock.y - activeEditingBlock.height) + (activeEditingBlock.height / 2);
            int trigStartCenterX = activeEditingBlock.triggeredX + (activeEditingBlock.width / 2);
            int trigStartCenterY = (activeEditingBlock.triggeredY - activeEditingBlock.height) + (activeEditingBlock.height / 2);
            int trigOscEndCenterX = activeEditingBlock.triggerMoveX + (activeEditingBlock.width / 2);
            int trigOscEndCenterY = (activeEditingBlock.triggerMoveY - activeEditingBlock.height) + (activeEditingBlock.height / 2);

            int cursorCenterX = pathCursor.x + (activeEditingBlock.width / 2);
            int cursorCenterY = (pathCursor.y - activeEditingBlock.height) + (activeEditingBlock.height / 2);

            Color hoverPreviewColor = Color.WHITE;
            String previewLabel = "";

            if (modeName.equals("OSCILLATION")) {
                hoverPreviewColor = new Color(138, 43, 226);
                previewLabel = "Always Oscillation Target";
                g2.drawLine(origCenterX, origCenterY, cursorCenterX, cursorCenterY);
            } else if (modeName.equals("TRIGGERED_MOVE")) {
                hoverPreviewColor = Color.ORANGE;
                previewLabel = "Triggered Move Destination";
                g2.drawLine(origCenterX, origCenterY, cursorCenterX, cursorCenterY);

                boolean hasTrigOscEnd = (activeEditingBlock.triggerMoveX != activeEditingBlock.x || activeEditingBlock.triggerMoveY != activeEditingBlock.y) && (activeEditingBlock.triggerMoveX != 0);
                if(hasTrigOscEnd){
                    g2.setColor(Color.CYAN);
                    g2.drawLine(cursorCenterX, cursorCenterY, trigOscEndCenterX, trigOscEndCenterY);
                }
            } else if (modeName.equals("OSCILLATE_AFTER_TRIGGER")) {
                hoverPreviewColor = Color.CYAN;
                previewLabel = "Post-Trigger Oscillation Target";
                boolean hasTrigStart = (activeEditingBlock.triggeredX != activeEditingBlock.x || activeEditingBlock.triggeredY != activeEditingBlock.y) && (activeEditingBlock.triggeredX != 0);
                if(hasTrigStart){
                    g2.drawLine(trigStartCenterX, trigStartCenterY, cursorCenterX, cursorCenterY);
                }else{
                    g2.drawLine(origCenterX, origCenterY, cursorCenterX, cursorCenterY);
                }
            }

            int cursorTopY = pathCursor.y - activeEditingBlock.height;
            g2.setColor(new Color(hoverPreviewColor.getRed(), hoverPreviewColor.getGreen(), hoverPreviewColor.getBlue(), 60));
            g2.fillRect(pathCursor.x, cursorTopY, activeEditingBlock.width, activeEditingBlock.height);

            g2.setColor(hoverPreviewColor);
            g2.setStroke(new java.awt.BasicStroke(2.0f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{5f}, 0.0f));
            g2.drawRect(pathCursor.x, cursorTopY, activeEditingBlock.width, activeEditingBlock.height);
            
            g2.setFont(new Font("Arial", Font.BOLD, 11));
            g2.setColor(Color.BLACK);
            g2.drawString(previewLabel, pathCursor.x + 2, cursorTopY - 4);
            g2.setColor(hoverPreviewColor);
            g2.drawString(previewLabel, pathCursor.x + 1, cursorTopY - 5);
        }
        
        g2.setTransform(oldTransform);
    }

    private void renderSelectedObjectPath(Graphics2D g2, GameObject obj, boolean triggered){
        ArrayList<Integer> px = triggered ? obj.triggeredPathX : obj.pathX;
        ArrayList<Integer> py = triggered ? obj.triggeredPathY : obj.pathY;
        ArrayList<Double> pSpd = triggered ? obj.triggeredPathSpeed : obj.pathSpeed;
        ArrayList<Boolean> pIsSpd = triggered ? obj.triggeredPathSpeedIsSpeed : obj.pathSpeedIsSpeed;

        int startX = triggered ? obj.triggeredX : obj.currentX;
        int startY = triggered ? obj.triggeredY : obj.currentY;
        Color startBoxColor = triggered ? Color.YELLOW : Color.WHITE;

        int renderStartTopY = startY - obj.height;
        g2.setColor(new Color(startBoxColor.getRed(), startBoxColor.getGreen(), startBoxColor.getBlue(), 90));
        g2.fillRect(startX, renderStartTopY, obj.width, obj.height);
        g2.setColor(startBoxColor);
        g2.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{2f}, 0f));
        g2.drawRect(startX, renderStartTopY, obj.width, obj.height);
         
        if(px == null || px.isEmpty()) return;

        ArrayList<Point> points = new ArrayList<>();
        points.add(new Point(startX, startY));
        for(int i = 0; i < px.size(); i++){
            points.add(new Point(px.get(i), py.get(i)));
        }

        
        int activeIndex = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.selectedWaypointIndex : -1;

        Color objColor;
        switch(obj.type){
            case solid: objColor = Color.GREEN; break;
            case oneWay: objColor = new Color(147, 112, 219); break;
            case death: objColor = Color.RED; break;
            case respawn: objColor = Color.BLUE; break;
            case spawnPoint: objColor = Color.YELLOW; break;
            case ladder: objColor = new Color(150, 75, 0); break;
            case win: objColor = new Color(212, 175, 55); break;
            case trigger: objColor = Color.ORANGE; break;
            case teleporter: objColor = Color.CYAN; break;
            default: objColor = Color.GRAY; break;
        }

        for(int i = 0; i < points.size() - 1; i++){
            Point p1 = points.get(i);
            Point p2 = points.get(i + 1);

            int p1CenterX = p1.x + obj.width / 2;
            int p1CenterY = (p1.y - obj.height) + obj.height / 2;
            int p2CenterX = p2.x + obj.width / 2;
            int p2CenterY = (p2.y - obj.height) + obj.height / 2;

            g2.setColor(Color.MAGENTA);
            g2.setStroke(new java.awt.BasicStroke(3f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{8f}, 0f));
            g2.drawLine(p1CenterX, p1CenterY, p2CenterX, p2CenterY);

            g2.setColor(startBoxColor);
            g2.setStroke(new java.awt.BasicStroke(1.5f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0f));
            g2.drawLine(p1CenterX, p1CenterY, p2CenterX, p2CenterY);

            double val = (i < pSpd.size()) ? pSpd.get(i) : 2.0;
            boolean isSpd = (i < pIsSpd.size()) ? pIsSpd.get(i) : true;
            String labelText = val + (isSpd ? " px/f" : " frames");

            int midX = (p1CenterX + p2CenterX) / 2;
            int midY = (p1CenterY + p2CenterY) / 2 - 10;

            g2.setFont(new Font("Arial", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            int textWidth = fm.stringWidth(labelText);

            g2.setColor(new Color(0, 0, 0, 180));
            g2.fillRect(midX - textWidth / 2 - 3, midY - fm.getHeight() + 2, textWidth + 6, fm.getHeight());
            g2.setColor(Color.CYAN);
            g2.drawString(labelText, midX - textWidth / 2, midY);

            int waypointIdx = i;
            int renderTopY = p2.y - obj.height;
            g2.setColor(new Color(objColor.getRed(), objColor.getGreen(), objColor.getBlue(), 120));
            g2.fillRect(p2.x, renderTopY, obj.width, obj.height);

            boolean isThisWaypointActive = (waypointIdx == activeIndex && triggered == MapEditorWindow.instance.selectedWaypointIsTriggered);

            if (isThisWaypointActive) {
                g2.setColor(Color.CYAN);
                g2.setStroke(new java.awt.BasicStroke(4.5f));
            } else {
                g2.setColor(startBoxColor);
                g2.setStroke(new java.awt.BasicStroke(4.5f));
            }
            g2.drawRect(p2.x, renderTopY, obj.width, obj.height);
        }
    }

    private void renderselectedItemAttackPath(Graphics2D g2, Item item){
        if(item.attackX == null || item.attackX.isEmpty() || item.isProjectile) return;

        ArrayList<Point> points = new ArrayList<>();

        points.add(new Point(item.x, item.y));
        for(int i = 0; i < item.attackX.size(); i++){
            points.add(new Point(item.attackX.get(i), item.attackY.get(i)));
        }

        points.add(new Point(item.x, item.y));

        int activeWaypointIdx = (MapEditorWindow.instance != null) ? MapEditorWindow.instance.selectedItemWaypointIndex : -1;

        for(int i = 0; i < points.size() - 1; i++){
            Point p1 = points.get(i);
            Point p2 = points.get(i + 1);

            int p1CenterX = p1.x + item.width / 2;
            int p1CenterY = p1.y - item.height / 2;
            int p2CenterX = p2.x + item.width / 2;
            int p2CenterY = p2.y - item.height / 2;

            if(i == points.size() - 2){
                g2.setColor(Color.ORANGE);
            }else{
                g2.setColor(Color.MAGENTA);
            }
            Stroke oldStroke = g2.getStroke();
            g2.setStroke(new java.awt.BasicStroke(2.5f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{6f}, 0f));
            g2.drawLine(p1CenterX, p1CenterY, p2CenterX, p2CenterY);

            double val = (i < item.speed.size()) ? item.speed.get(i) : 2.0;
            boolean isSpd = (i < item.isSpeed.size()) ? item.isSpeed.get(i) : true;
            String labelText = val + (isSpd ? " px/f" : " frames");

            int midX = (p1CenterX + p2CenterX) / 2;
            int midY = (p1CenterY + p2CenterY) / 2 - 10;

            g2.setFont(new Font("Arial", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            int textWidth = fm.stringWidth(labelText);

            g2.setColor(new Color(0, 0, 0, 180));
            g2.fillRect(midX - textWidth / 2 - 3, midY - fm.getHeight() + 2, textWidth + 6, fm.getHeight());
            g2.setColor(Color.CYAN);
            g2.drawString(labelText, midX - textWidth / 2, midY);

            if(i < item.attackX.size()){
                int renderTopY = p2.y - item.height;
                g2.setColor(new Color(item.color.getRed(), item.color.getGreen(), item.color.getBlue(), 120));
                g2.fillRect(p2.x, renderTopY, item.width, item.height);

                if(i == activeWaypointIdx){
                    g2.setColor(Color.CYAN);
                    g2.setStroke(new java.awt.BasicStroke(4.0f));
                }else{
                    g2.setColor(Color.YELLOW);
                    g2.setStroke(new java.awt.BasicStroke(2.0f));
                }
                g2.drawRect(p2.x, renderTopY, item.width, item.height);
            }
            g2.setStroke(oldStroke);
        }
    }

    private void renderSelectedItemProjectilePath(Graphics2D g2, Item item){
        if(!item.isProjectile) return;

        Stroke oldStroke = g2.getStroke();

        g2.setColor(new Color(255, 165, 0, 180));
        g2.setStroke(new java.awt.BasicStroke(2.0f, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_MITER, 1.0f, new float[]{4f}, 0f));

        double simX = item.x + item.width / 2;
        double simY = item.y - item.height / 2;
        double vx = item.throwSpeed;
        double vy = -item.throwSpeed * 0.4;
        double gravity = item.projectileGravity;

        Point prevPt = new Point((int) simX, (int) simY);

        for(int t = 0; t < 300; t++){
            simX += vx;
            simY += vy;
            vy += gravity;

            Point nextPt = new Point((int) simX, (int) simY);
            g2.drawLine(prevPt.x, prevPt.y, nextPt.x, nextPt.y);
            prevPt = nextPt;
        }

        g2.setStroke(oldStroke);
    }

    public int getTileSize(){return this.tileSize;}
    public int getPlayerSize() {return (int) (this.tileSize * 0.75);}
    public ArrayList<GameObject> getGameObjects(){return this.gameObjects;}
    public boolean getOriginalEditorModeStatus(){return this.isEditorMode;}
    public boolean isEditorMode(){return this.isEditorMode;}
    public Movement getMovement(){ return this.movement; }
    public int getCurrentMap(){return currentMap;}
    public double getEditorZoom(){return this.editorZoom;}
    public void setEditorZoom(double zoom){ this.editorZoom = Math.max(0.1, Math.min(zoom, 10.0));}
}