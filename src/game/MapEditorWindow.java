package src.game;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Map;

public class MapEditorWindow extends JFrame{
    //saving


    private Boss draggedBoss = null;
    private boolean isDraggingBossWaypoint = false;
    private int activeDraggedBossWaypointIndex = -1;



    private Boss selectedBoss = null;
    private Boss propertyEditingBoss = null;
    private ArrayList<Boss> bosses = new ArrayList<>();
    private JComboBox<String> cmbBossTemplate = new JComboBox<>();

    //remove
    private final String externalSavePath = "src/levels.json";
    private final String externalEnemySavePath = "src/enemies.json";
    //remove

    //stuff
    public Graphics gameCanvas;
    private JPanel controlPanel;
    public static MapEditorWindow instance;

    //selected thing
    private GameObject selectedObject = null;
    private Enemy selectedEnemy = null;
    private enum BrushMode {OBJECT, ENEMY, ITEM, BOSS}
    private BrushMode activeBrushMode = BrushMode.OBJECT;

    //mouse point
    private Point bottomLeftCorner = null;
    private Point currentHoverPoint = null;
    private Point pathHoverPoint = null;

    //moving waypoints
    public int selectedWaypointIndex = -1;
    private boolean isDraggingWaypoint = false;
    private int activeDraggedWaypointIndex = -1;
    private boolean activeDraggedIsTriggered = false;

    //object editing
    private JTextField dialogTxtX, dialogTxtY, dialogTxtSpeedVal;
    private JComboBox<String> dialogCmbSpeedorTime;
    private JComboBox<String> dialogSegmentDropdown;
    private boolean isDraggingStartPos = false;
    private boolean isDraggingTriggeredStart = false;
    public boolean isEditingTriggeredPath = false;
    public boolean selectedWaypointIsTriggered = false;
    private GameObject propertyEditingObject = null;
    private JDialog propertyDialog = null;
    private JTextField txtTriggeredBy, txtActivatesChannel;
    private JToggleButton btnToggleDisplay;
    private GameObject.Type activeBrushType = GameObject.Type.solid;
    public int activeEditingMapID = 1;
    private int currentlyLoadedMapID = -1;
    private int highlightedBroadcastChannel = 0;


    private JComboBox<String> cmbEnemyTemplate = new JComboBox<>();
    private JComboBox<String> cmbObjectTemplate = new JComboBox<>();

    //sidebar
    private long lastSegmentClickTime = 0;
    private int lastClickedSegmentIdx = -1;
    private boolean lastClickedIsTriggeredPath = false;
    private JLabel lblX, lblY, lblWidth, lblHeight, lblBrush, lblSelectedInfo, lblFreePlace;
    private JTextField txtMapID;
    private JButton btnEditProperties;
    private JPanel mainContentCardContainer;
    private CardLayout windowLayoutSwitcher;
    private JPanel levelGridMenuPanel;

    //buttons
    private boolean freePlace;
    private JButton btnDelete = new JButton("delete");
    private JButton btnPlay = new JButton("Play");
    private JButton btnExit = new JButton("Exit to Editor");
    private JButton btnSave = new JButton("Save Level");
    private JButton btnLoad = new JButton("Load stage");
    private JButton btnFreePlace = new JButton("Free place");
    private JButton btnNew = new JButton("New map");
    private JButton btnSelectLevelMenu = new JButton("Browse Levels");
    private JButton btnExportLevel = new JButton("Export level");
    private JButton btnImportLevel = new JButton("Import level");
    JButton btnDeleteLevel = new JButton("Delete Level");
    JButton btnKeybinds = new JButton("Change Keybinds");

    //enemy editing
    private Enemy propertyEditingEnemy = null;
    private JDialog enemyProperty = null;
    private JTextField txtSpeed, txtWidth, txtHeight;
    private JComboBox<String> enemyTypeDropdown;
    private JOptionPane enemyTypes;
    private JTextField txtTimeLimit;
    private enum PathClickMode { NONE, OSCILLATION, TRIGGERED_MOVE, OSCILLATE_AFTER_TRIGGER}
    private PathClickMode currentPathClickMode = PathClickMode.NONE;
    private EnemyRegistry activeEnemyBrush = EnemyRegistry.NONE;
    private Enemy draggedEnemy = null;
    private int dragOffsetX = 0;
    private int dragOffsetY = 0;

    //resizing
    public enum ResizeMode{ NONE, LEFT, RIGHT, TOP, BOTTOM, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT}
    private ResizeMode currentResizeMode = ResizeMode.NONE;
    private ResizeMode currentHoverResizeMode = ResizeMode.NONE;
    private int resizeOriginalX = 0;
    private int resizeOriginalY = 0;
    private int resizeOriginalWidth = 0;
    private int resizeOriginalHeight = 0;
    private int resizeAnchorX = 0;
    private int resizeAnchorY = 0;

    //camera
    public int cameraX = 0;
    public int cameraY = 0;
    private final int cameraSpeed = 16;
    private boolean camLeft = false, camRight = false, camUp = false, camDown = false;
    private Timer editorCamTimer;
    private JLabel lblZoom;

    //items
    private Item selectedItem = null;
    private Item propertyEditingItem = null;
    private ItemRegistry activeItemBrush = ItemRegistry.NONE;
    private Item draggedItem = null;
    //remove
    private final String externalItemSavePath = "src/items.json";
    //remove
    public int selectedItemWaypointIndex = -1;
    private JComboBox<String> itemSegmentDropdown;
    private JTextField itemTxtWpX, itemTxtWpY, itemTxtSpeedVal;
    private JComboBox<String> itemCmbSpeedOrTime;
    private boolean isDraggingItemWaypoint = false;
    private int activeDraggedItemWaypointIndex = -1;
    private JComboBox<Item.ItemType> cmbItemType = new JComboBox<>(Item.ItemType.values());
    private JComboBox<String> cmbItemTemplate = new JComboBox<>();

    private ArrayList<String> undoStack = new ArrayList<>();
    private ArrayList<String> redoStack = new ArrayList<>();    

    public MapEditorWindow(){
        instance = this;

        setTitle("Platformer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        windowLayoutSwitcher = new CardLayout();
        mainContentCardContainer = new JPanel(windowLayoutSwitcher);

        gameCanvas = new Graphics();
        gameCanvas.setOpaque(true);

        levelGridMenuPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 15, 15));
        levelGridMenuPanel.setBackground(Color.DARK_GRAY);
        JScrollPane menuScrollPane = new JScrollPane(levelGridMenuPanel);
        menuScrollPane.setBorder(null);

        mainContentCardContainer.add(gameCanvas, "GAME_CANVAS");
        mainContentCardContainer.add(menuScrollPane, "LEVEL_MENU");

        add(mainContentCardContainer, BorderLayout.CENTER);

        createControlBar();
        setupEditorClickEngine();

        editorCamTimer = new Timer(14, e ->{
            if(gameCanvas != null && gameCanvas.getOriginalEditorModeStatus()) {
                int currentX = gameCanvas.getCameraX();
                int currentY = gameCanvas.getCameraY();

                double zoom = gameCanvas.getEditorZoom();
                int currentSpeed = (int) Math.round(cameraSpeed / zoom);
                if(currentSpeed < 1) currentSpeed = 1;

                if (camLeft)  currentX -= currentSpeed;
                if (camRight) currentX += currentSpeed;
                if (camUp)    currentY -= currentSpeed;
                if (camDown)  currentY += currentSpeed;

                if (currentX < 0) currentX = 0;
                if (currentY < 0) currentY = 0;
                
                gameCanvas.setCameraX(currentX);
                gameCanvas.setCameraY(currentY);
                gameCanvas.repaint();
            }
        });
        editorCamTimer.start();

        try{
            loadAllLevels();
            gameCanvas.loadLevel(activeEditingMapID);
            currentlyLoadedMapID = activeEditingMapID;
            if(gameCanvas.getMovement() != null){
                gameCanvas.getMovement().resetTriggerTrackingState();
            }
        }catch(Exception ex){}

        pack();
        setLocationRelativeTo(null);
        revalidate();
        repaint();
        setVisible(true); 
        gameCanvas.requestFocusInWindow();
    }
    
    //creating sidebar
    private void createControlBar(){
        controlPanel = new JPanel();
        controlPanel.setLayout(new BoxLayout(controlPanel, BoxLayout.Y_AXIS));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        controlPanel.setBackground(new Color(240, 240, 240));
        
        Dimension sideBarDimensions = new Dimension(240, 576);
        controlPanel.setPreferredSize(sideBarDimensions);
        controlPanel.setMinimumSize(sideBarDimensions);
        controlPanel.setMaximumSize(sideBarDimensions);

        lblBrush = new JLabel("Selected Brush: SOLID");
        lblBrush.setFont(new Font("Arial", Font.BOLD, 12));
        lblBrush.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        lblX = new JLabel("X Offset: --");
        lblX.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblY = new JLabel("Y Offset: --");
        lblY.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblWidth = new JLabel("Width Status: --");
        lblWidth.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblHeight = new JLabel("Height Status: --");
        lblHeight.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblSelectedInfo = new JLabel("Selection: none");
        lblSelectedInfo.setForeground(Color.BLUE);
        lblSelectedInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        lblFreePlace = new JLabel("Selection mode: Grid");
        lblFreePlace.setForeground(Color.BLUE);
        lblFreePlace.setAlignmentX(Component.LEFT_ALIGNMENT);

        controlPanel.add(lblBrush); controlPanel.add(Box.createVerticalStrut(5));
        controlPanel.add(lblX); controlPanel.add(lblY); controlPanel.add(lblWidth); controlPanel.add(lblHeight);
        controlPanel.add(Box.createVerticalStrut(15));
        controlPanel.add(lblSelectedInfo); controlPanel.add(Box.createVerticalStrut(5));
        controlPanel.add(lblFreePlace); controlPanel.add(Box.createVerticalStrut(15));

        String[] objectTypeNames = new String[GameObject.Type.values().length];
        for(int i = 0; i < GameObject.Type.values().length; i++){
            objectTypeNames[i] = GameObject.Type.values()[i].name();
        }
        JComboBox<String> cmbObjectType = new JComboBox<>(objectTypeNames);
        cmbObjectType.setMaximumSize(new Dimension(200, 32));
        cmbObjectType.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbObjectType.setSelectedItem(activeBrushType.name());
        cmbObjectType.addActionListener(e -> {
            String selected = (String) cmbObjectType.getSelectedItem();
            if(selected != null){
                activeBrushType = GameObject.Type.valueOf(selected);
                activeBrushMode = BrushMode.OBJECT;
                lblBrush.setText("Selected Brush: "+activeBrushType.name().toUpperCase());
            }
        });
        controlPanel.add(cmbObjectType);
        controlPanel.add(Box.createVerticalStrut(5));

        String[] enemyTypeNames = java.util.Arrays.copyOf(EnemyRegistry.getDisplayChoices(), EnemyRegistry.getDisplayChoices().length);
        JComboBox<String> cmbEnemyType = new JComboBox<>(enemyTypeNames);
        cmbEnemyType.setMaximumSize(new Dimension(98, 32));
        cmbEnemyType.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbEnemyType.setSelectedItem(activeEnemyBrush.getDisplayName());

        cmbEnemyTemplate.setMaximumSize(new Dimension(98, 32));
        cmbEnemyTemplate.setAlignmentX(Component.LEFT_ALIGNMENT);

        Runnable updateEnemyTemplates = () -> {
            cmbEnemyTemplate.removeAllItems();
            String selectedDisplay = (String) cmbEnemyType.getSelectedItem();
            EnemyRegistry selectedType = EnemyRegistry.fromDisplayName(selectedDisplay);
            java.util.List<String> templates = getTemplatesForEnemy(selectedType);
            for(String tName : templates){
                cmbEnemyTemplate.addItem(tName);
            }
        };

        cmbEnemyType.addActionListener(e -> {
            String selected = (String) cmbEnemyType.getSelectedItem();
            if(selected != null){
                activeBrushMode = BrushMode.ENEMY;
                activeEnemyBrush = EnemyRegistry.fromDisplayName(selected);
                updateEnemyTemplates.run();
                lblBrush.setText("Selected Brush: ENEMY [" + activeEnemyBrush.name() + "]");
            }
        });

        cmbEnemyTemplate.addActionListener(e -> {
            activeBrushMode = BrushMode.ENEMY;
            if(cmbEnemyTemplate.getSelectedItem() != null){
                lblBrush.setText("Selected Brush: ENEMY [" + cmbEnemyTemplate.getSelectedItem() + "]");
            }
        });
        updateEnemyTemplates.run();

        JPanel enemyComboRow = new JPanel(new GridLayout(1, 2, 4, 0));
        enemyComboRow.setBackground(new Color(240, 240, 240));
        enemyComboRow.setMaximumSize(new Dimension(200, 32));
        enemyComboRow.setMinimumSize(new Dimension(200, 32));
        enemyComboRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        enemyComboRow.add(cmbEnemyType);
        enemyComboRow.add(cmbEnemyTemplate);

        controlPanel.add(enemyComboRow);
        controlPanel.add(Box.createVerticalStrut(5));

        cmbItemTemplate.setMaximumSize(new Dimension(98, 32));
        cmbItemTemplate.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbItemType.setMaximumSize(new Dimension(98, 32));
        cmbItemType.setAlignmentX(Component.LEFT_ALIGNMENT);

        Runnable updateTemplates = () -> {
            cmbItemTemplate.removeAllItems();
            Item.ItemType selectedType = (Item.ItemType) cmbItemType.getSelectedItem();
            java.util.List<String> templates = getTemplatesForType(selectedType);
            for(String tName : templates){
                cmbItemTemplate.addItem(tName);
            }
        };

        cmbItemType.addActionListener(e -> {
            activeBrushMode = BrushMode.ITEM;
            updateTemplates.run();
            lblBrush.setText("Selected Brush: ITEM [" + cmbItemType.getSelectedItem() + "]");
        });

        cmbItemTemplate.addActionListener(e -> {
            activeBrushMode = BrushMode.ITEM;
            if(cmbItemTemplate.getSelectedItem() != null){
                lblBrush.setText("Selected Brush: ITEM [" + cmbItemTemplate.getSelectedItem() + "]");
            }
        });

        updateTemplates.run();
        JPanel comboRow = new JPanel(new GridLayout(1, 2, 4, 0));
        comboRow.setBackground(new Color(240, 240, 240));
        comboRow.setMaximumSize(new Dimension(200, 32));
        comboRow.setMinimumSize(new Dimension(200, 32));
        comboRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        comboRow.add(cmbItemType);
        comboRow.add(cmbItemTemplate);

        controlPanel.add(comboRow);
        controlPanel.add(Box.createVerticalStrut(5));

        cmbBossTemplate.setMaximumSize(new Dimension(98, 32));
        cmbBossTemplate.setAlignmentX(Component.LEFT_ALIGNMENT);
        Runnable updateBossTemplates = () -> {
            cmbBossTemplate.removeAllItems();
            java.util.List<String> templates = getBossTemplates();
            for(String tName : templates){
                cmbBossTemplate.addItem(tName);
            }
        };

        JComboBox<String> cmbBossDummyType = new JComboBox<>(new String[]{"BOSS"});
        cmbBossDummyType.setMaximumSize(new Dimension(98, 32));
        cmbBossDummyType.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbBossDummyType.addActionListener(e -> {
            activeBrushMode = BrushMode.BOSS;
            updateBossTemplates.run();
            lblBrush.setText("Selected Brush: BOSS");
        });
        cmbBossTemplate.addActionListener(e -> {
            activeBrushMode = BrushMode.BOSS;
            if(cmbBossTemplate.getSelectedItem() != null){
                lblBrush.setText("Selected Brush: BOSS [" + cmbBossTemplate.getSelectedItem() + "]");
            }
        });
        updateBossTemplates.run();

        JPanel bossComboRow = new JPanel(new GridLayout(1, 2, 4, 0));
        bossComboRow.setBackground(new Color(240, 240, 240));
        bossComboRow.setMaximumSize(new Dimension(200, 32));
        bossComboRow.setMinimumSize(new Dimension(200, 32));
        bossComboRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        bossComboRow.add(cmbBossDummyType);
        bossComboRow.add(cmbBossTemplate);
        controlPanel.add(bossComboRow);
        controlPanel.add(Box.createVerticalStrut(5));



        btnDelete.setMaximumSize(new Dimension(200,32));
        btnDelete.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnDelete.setEnabled(false);

        btnDelete.addActionListener(e -> {
            saveStateForUndo();
            if(selectedObject != null && gameCanvas.getGameObjects() != null){
                gameCanvas.getGameObjects().remove(selectedObject);
                selectedObject = null;
                propertyEditingObject = null;
            }
            if(selectedEnemy != null && gameCanvas.getMovement().getEnemies() != null){
                gameCanvas.getMovement().getEnemies().remove(selectedEnemy);
                selectedEnemy = null;
                propertyEditingEnemy = null;
            }
            if(selectedItem != null && gameCanvas.getMovement().worldItems != null){
                gameCanvas.getMovement().worldItems.remove(selectedItem);
                selectedItem = null;
                propertyEditingItem = null;
            }
            if(selectedBoss != null && gameCanvas.getMovement().bosses != null){
                gameCanvas.getMovement().bosses.remove(selectedBoss);
                selectedBoss = null;
                propertyEditingBoss = null;
            }
            lblSelectedInfo.setText("Selection: Delete");
            btnDelete.setEnabled(false);
            btnEditProperties.setEnabled(false);
            gameCanvas.repaint();
        });
        controlPanel.add(btnDelete);
        controlPanel.add(Box.createVerticalStrut(5));

        btnEditProperties = new JButton("edit object properties");
        btnEditProperties.setMaximumSize(new Dimension(200, 32));
        btnEditProperties.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnEditProperties.setEnabled(false);

        btnEditProperties.addActionListener(e -> {
            if(selectedObject != null){
                this.propertyEditingObject = selectedObject;
                showPropertyConfigDialog(selectedObject);
                gameCanvas.repaint();
            }else if(selectedEnemy != null){
                this.propertyEditingEnemy = selectedEnemy;
                showEnemyConfigDialog(propertyEditingEnemy);
                gameCanvas.repaint();
            }else if(selectedItem != null){
                this.propertyEditingItem = selectedItem;
                showItemConfigDialog(selectedItem);
                gameCanvas.repaint();
            }else if(selectedBoss != null){
                this.propertyEditingBoss = selectedBoss;
                showBossConfigDialog(propertyEditingBoss);
                gameCanvas.repaint();
            }
        });
        controlPanel.add(btnEditProperties);
        controlPanel.add(Box.createVerticalStrut(15));

        JPanel idPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        idPanel.setBackground(new Color(240, 240, 240));
        idPanel.setMaximumSize(new Dimension(200, 35));
        idPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        idPanel.add(new JLabel("Map ID: "));
        txtMapID = new JTextField("1", 4);
        idPanel.add(txtMapID);
        controlPanel.add(idPanel);

        controlPanel.add(Box.createVerticalStrut(15));

        lblZoom = new JLabel("Zoom: 100%");
        lblZoom.setForeground(new Color(0, 100, 200));
        lblZoom.setFont(new Font("Arial", Font.BOLD, 12));
        lblZoom.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblZoom.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblZoom.setToolTipText("Click to reset zoom to 100%");
        lblZoom.addMouseListener(new MouseAdapter() {
            @Override 
            public void mouseClicked(MouseEvent e){
                if(gameCanvas != null){
                    gameCanvas.setEditorZoom(1.0);
                    updateZoomLabel();
                    gameCanvas.repaint();
                }
            }
        });

        controlPanel.add(lblZoom);

        Dimension btnSize = new Dimension(200, 32);
        JButton[] actionButtons = {btnSave, btnPlay, btnExit, btnLoad, btnFreePlace, btnNew, btnSelectLevelMenu, btnExportLevel, btnImportLevel, btnDeleteLevel, btnKeybinds};
        for (JButton btn : actionButtons) {
            btn.setMaximumSize(btnSize);
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            controlPanel.add(btn);
            controlPanel.add(Box.createVerticalStrut(4));
        }
        btnExit.setEnabled(false);

        btnLoad.addActionListener(e -> {
            try {
                if (gameCanvas.getMovement() != null) {
                    gameCanvas.getMovement().resetTriggerTrackingState();
                }
                String mapText = txtMapID.getText().trim();
                activeEditingMapID = mapText.isEmpty() ? 1 : Math.max(1, Integer.parseInt(mapText));
                txtMapID.setText(String.valueOf(activeEditingMapID));
                loadLevelManual(activeEditingMapID);
                gameCanvas.loadLevel(activeEditingMapID);
                currentlyLoadedMapID = activeEditingMapID;
                JOptionPane.showMessageDialog(this, "Map " + activeEditingMapID + " loaded successfully!");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Error: Invalid Map ID format.");
            }
        });
        btnSave.addActionListener(e -> {
            try {
                if (gameCanvas.getMovement() != null) {
                    gameCanvas.getMovement().resetTriggerTrackingState();
                }
                String mapText = txtMapID.getText().trim();
                int targetSaveID = mapText.isEmpty() ? 1 : Math.max(1, Integer.parseInt(mapText));
                txtMapID.setText(String.valueOf(targetSaveID));

                if(currentlyLoadedMapID == -1){
                    JOptionPane.showMessageDialog(this, "ERROR: can't save, you must load a level to save", "Editor Safety Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if(targetSaveID != currentlyLoadedMapID){
                    JOptionPane.showMessageDialog(this, "ERROR: You are trying to save to Map ID " + targetSaveID + ", but you currently have Map ID " + currentlyLoadedMapID + " loaded", "Editor Safety Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                ArrayList<GameObject> liveObjects = gameCanvas.getGameObjects();
                if (liveObjects != null) {
                    for (GameObject obj : liveObjects) {
                        obj.isTriggered = false;
                    }
                }
                gameCanvas.repaint();

                activeEditingMapID = targetSaveID;
                saveLevelManual(activeEditingMapID);
                JOptionPane.showMessageDialog(this, "Level "+ activeEditingMapID +" changes successfully saved");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Error: Invalid numeric input format passed for Map ID");
            }
        });
        btnPlay.addActionListener(e->{
            try{
                gameCanvas.setEditorZoom(1.0);
                updateZoomLabel();

                String mapText = txtMapID.getText().trim();
                activeEditingMapID = mapText.isEmpty() ? 1 : Math.max(1, Integer.parseInt(mapText));
                txtMapID.setText(String.valueOf(activeEditingMapID));

                gameCanvas.setEditorMode(false);
                gameCanvas.loadLevel(activeEditingMapID);
                btnDelete.setEnabled(false);
                btnEditProperties.setEnabled(false);
                btnPlay.setEnabled(false);
                btnExit.setEnabled(true);
                btnSave.setEnabled(false);
                btnLoad.setEnabled(false);
                btnFreePlace.setEnabled(false);
                btnNew.setEnabled(false);
                btnSelectLevelMenu.setEnabled(false);
                selectedEnemy = null;
                selectedObject = null;
                selectedItem = null;
                selectedBoss = null;
                gameCanvas.getMovement().playerCurrentHealth = gameCanvas.getMovement().playerMaxHealth;
                for(Enemy enemy : gameCanvas.getMovement().getEnemies()){
                    enemy.burnDamagePerTick = 0;
                    enemy.burnTimerFrames = 0;
                    enemy.currentHealth = enemy.maxHealth;
                    if(enemy instanceof FlyingEnemy){
                        FlyingEnemy fe = (FlyingEnemy) enemy;
                        fe.setAngle(0);
                    }
                }
                gameCanvas.requestFocusInWindow();
                gameCanvas.getMovement().resetTriggerTrackingState();
            }catch (Exception ex){}
        });
        btnExit.addActionListener(e -> {
            if (gameCanvas.getMovement() != null) {
                gameCanvas.getMovement().resetTriggerTrackingState();

                Movement movement = gameCanvas.getMovement();

                if(movement.activeProjectiles != null){
                    for(ThrownProjectile proj : movement.activeProjectiles){
                        Item item = proj.item;
                        if(item != null){
                            item.resetToStart();
                            movement.worldItems.add(item);
                        }
                    }
                    movement.activeProjectiles.clear();
                }

                if(movement.inventory != null){
                    for(int i = 0; i < movement.inventory.length; i++){
                        Item invItem = movement.inventory[i];
                        if(invItem != null){
                            invItem.resetToStart();
                            movement.worldItems.add(invItem);
                            movement.inventory[i] = null;
                        }
                    }
                }
                if(movement.equippedWeapon != null){
                    movement.equippedWeapon = null;
                }
                movement.equippedHelmet = null;
                movement.equippedChestplate = null;
                movement.equippedPants = null;
                movement.equippedBoots = null;
            }
            gameCanvas.getMovement().setDeathCount(0);
            gameCanvas.setEditorMode(true);
            ArrayList<GameObject> allObjects = gameCanvas.getGameObjects();
            if(allObjects != null){
                for(GameObject obj : allObjects){
                    obj.isTriggered = false;
                    obj.timeElapsed = 0;
                    obj.currentX = obj.x;
                    obj.currentY = obj.y;
                    obj.lastX = obj.x;
                    obj.lastY = obj.y;
                    obj.deltaX = 0;
                    obj.deltaY = 0;
                    obj.resetToStart();
                }
            }
            ArrayList<Enemy> allEnemies = gameCanvas.getMovement().getEnemies();
            if(allEnemies != null){
                for(Enemy obj : allEnemies){
                    obj.resetToStart();
                    obj.currentHealth = obj.maxHealth;
                }
            }
            ArrayList<Boss> allBosses = gameCanvas.getMovement().bosses;
            if(allBosses != null){
                for(Boss boss : allBosses){
                    boss.resetToStart();
                }
            }
            btnPlay.setEnabled(true);
            btnExit.setEnabled(false);
            btnSave.setEnabled(true);
            btnLoad.setEnabled(true);
            btnFreePlace.setEnabled(true);
            btnNew.setEnabled(true);
            btnSelectLevelMenu.setEnabled(true);
            gameCanvas.repaint();
        });
        btnFreePlace.addActionListener(e -> {
            freePlace = !freePlace;
            if(freePlace){
                lblFreePlace.setText("Selection mode: Free Place");
            }else{
                lblFreePlace.setText("Selection mode: Grid");
            }
        });
        btnNew.addActionListener(e -> {
            int nextID = getNextUnusedMapID();
            activeEditingMapID = nextID;
            currentlyLoadedMapID = nextID;
            txtMapID.setText(String.valueOf(nextID));
            gameCanvas.setCameraX(0);
            gameCanvas.setCameraY(0);
            
            if(gameCanvas.getGameObjects() != null){
                gameCanvas.getGameObjects().removeIf(obj -> obj.mapID == activeEditingMapID);
            }
            if(gameCanvas.getMovement() != null){
                if(gameCanvas.getMovement().getEnemies() != null){
                    gameCanvas.getMovement().getEnemies().removeIf(en -> en.mapID == activeEditingMapID);
                }
                if(gameCanvas.getMovement().worldItems != null){
                    gameCanvas.getMovement().worldItems.removeIf(item -> item.mapID == activeEditingMapID);
                }
            }

            gameCanvas.loadLevel(activeEditingMapID);
            gameCanvas.repaint();
            JOptionPane.showMessageDialog(this, "New Map " + activeEditingMapID + " created successfully");
        });
        btnSelectLevelMenu.addActionListener(e -> {
            levelGridMenuPanel.removeAll();
            btnPlay.setEnabled(false);
            btnExit.setEnabled(false);
            btnSave.setEnabled(false);
            btnLoad.setEnabled(false);
            btnFreePlace.setEnabled(false);
            btnNew.setEnabled(false);

            java.util.Set<Integer> registeredMaps = new java.util.HashSet<>();
            if(gameCanvas.getGameObjects() != null){
                for(GameObject obj : gameCanvas.getGameObjects()){
                    registeredMaps.add(obj.mapID);
                }
            }
            if(registeredMaps.isEmpty()){
                registeredMaps.add(1);
            }
            for(int id : registeredMaps){
                LevelPreview preview = new LevelPreview(id, this, gameCanvas);
                levelGridMenuPanel.add(preview);
            }
            levelGridMenuPanel.revalidate();
            levelGridMenuPanel.repaint();

            windowLayoutSwitcher.show(mainContentCardContainer, "LEVEL_MENU");
        });
        btnExportLevel.addActionListener(e -> {
            openExportDialog();
        });
        btnImportLevel.addActionListener(e -> {
            openImportDialog();
        });
        btnDeleteLevel.addActionListener(e -> {
            saveStateForUndo();
            int choice = JOptionPane.showConfirmDialog(controlPanel, "Do you want to continue?", "Confirm Action", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if(choice == JOptionPane.YES_OPTION){
                propertyEditingEnemy = null;
                propertyEditingItem = null;
                propertyEditingObject = null;
                selectedEnemy = null;
                selectedItem = null;
                selectedObject = null;
                int currentMap = gameCanvas.getCurrentMap();
                gameCanvas.getGameObjects().removeIf(obj -> obj.mapID == currentMap);
                gameCanvas.getMovement().getEnemies().removeIf(enemy -> enemy.mapID == currentMap);
                gameCanvas.getMovement().worldItems.removeIf(item -> item.mapID == currentMap);
                gameCanvas.getMovement().bosses.removeIf(boss -> boss.mapID == currentMap);
                gameCanvas.repaint();
            }
        });
        btnKeybinds.addActionListener(e -> openKeybindsDialog());

        controlPanel.add(btnDeleteLevel);

        JScrollPane scrollPaneWrapper = new JScrollPane(controlPanel);
        scrollPaneWrapper.setPreferredSize(sideBarDimensions);
        scrollPaneWrapper.setMinimumSize(sideBarDimensions);
        scrollPaneWrapper.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, Color.LIGHT_GRAY));
        
        add(scrollPaneWrapper, BorderLayout.EAST);
    }
    
    private Point getTransformedGamePoint(MouseEvent e){
        int panelWidth = gameCanvas.getWidth();
        int panelHeight = gameCanvas.getHeight();
        int virtualWidth = gameCanvas.virtualWidth;
        int virtualHeight = gameCanvas.virtualHeight;

        double scaleX = (double) panelWidth / virtualWidth;
        double scaleY = (double) panelHeight / virtualHeight;
        double scale = Math.min(scaleX, scaleY);
        double effectiveScale = scale * gameCanvas.getEditorZoom();

        int offsetX = (int) ((panelWidth - (virtualWidth * scale)) / 2);
        int offsetY = (int) ((panelHeight - (virtualHeight * scale)) / 2);

        int virtualMouseX = (int) ((e.getX() - offsetX) / effectiveScale);
        int virtualMouseY = (int) ((e.getY() - offsetY) / effectiveScale);

        return new Point(virtualMouseX + gameCanvas.getCameraX(), virtualMouseY + gameCanvas.getCameraY());
    }
    
    //handling clicking
    private void setupEditorClickEngine(){
        if(gameCanvas == null) return;

        gameCanvas.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, KeyEvent.CTRL_DOWN_MASK), "UNDO_ACTION");
        gameCanvas.getActionMap().put("UNDO_ACTION", new AbstractAction() {
            @Override 
            public void actionPerformed(ActionEvent e){
                performUndo();
            }
        });

        gameCanvas.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, KeyEvent.CTRL_DOWN_MASK), "REDO_ACTION");
        gameCanvas.getActionMap().put("REDO_ACTION", new AbstractAction() {
            @Override 
            public void actionPerformed(ActionEvent e){
                performRedo();
            }
        });

        gameCanvas.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    bottomLeftCorner = null;
                    currentHoverPoint = null;
                    activeEnemyBrush = EnemyRegistry.NONE;
                    lblBrush.setText("selectedBrush: "+ activeBrushType.name());
                    gameCanvas.repaint();
                }

                int code = e.getKeyCode();
                if(code >= KeyEvent.VK_1 && code <= KeyEvent.VK_9){
                    gameCanvas.getMovement().selectHotbarSlot(code - KeyEvent.VK_1);
                    repaint();
                }else if(code == KeyEvent.VK_0){
                    gameCanvas.getMovement().selectHotbarSlot(9);
                    repaint();
                }
            }
        });

        gameCanvas.addMouseListener(new MouseAdapter(){
            @Override
            public void mousePressed(MouseEvent e){
                gameCanvas.requestFocusInWindow();
                Point gamePoint = getTransformedGamePoint(e);

                if (gameCanvas == null || !gameCanvas.isEditorMode()) return;
                int snapSize = gameCanvas.getTileSize();
                int snapX, snapY;
                if(!freePlace){
                    snapX = Math.floorDiv(gamePoint.x, snapSize) * snapSize;
                    snapY = Math.floorDiv(gamePoint.y, snapSize) * snapSize;
                }else{
                    snapX = gamePoint.x;
                    snapY = gamePoint.y;
                }



                if(gameCanvas.lastIndicatorBounds != null && gameCanvas.lastIndicatorBounds.contains(gamePoint)){
                    Object sel = selectedObject != null ? selectedObject : (selectedEnemy != null ? selectedEnemy : selectedItem);
                    if(sel != null){
                        int itemCenterX = 0, itemCenterY = 0;
                        if(sel instanceof GameObject){
                            GameObject o = (GameObject) sel;
                            itemCenterX = o.x + o.width / 2;
                            itemCenterY = (o.y - o.height / 2);
                        }else if(sel instanceof Enemy){
                            Enemy o = (Enemy) sel;
                            itemCenterX = o.x + o.width / 2;
                            itemCenterY = o.y - o.height / 2;
                        }else if(sel instanceof Item){
                            Item o = (Item) sel;
                            itemCenterX = o.x + o.width / 2;
                            itemCenterY = o.y - o.height / 2;
                        }else if(sel instanceof Boss){
                            Boss o = (Boss) sel;
                            itemCenterX = o.x + o.width / 2;
                            itemCenterY = o.y - o.height / 2;
                        }

                        int targetCamX = Math.round((itemCenterX - gameCanvas.virtualWidth / 2) / 16.0f) * 16;
                        int targetCamY = Math.round((itemCenterY - gameCanvas.virtualHeight / 2) / 16.0f) * 16;

                        if(targetCamX < 0) targetCamX = 0;
                        if(targetCamY < 0) targetCamY = 0;

                        gameCanvas.setCameraX(targetCamX);
                        gameCanvas.setCameraY(targetCamY);
                        gameCanvas.repaint();
                        return;
                    }
                }

                Object activeSelTarget = propertyEditingObject != null ? propertyEditingObject : (selectedObject != null ? selectedObject : (selectedEnemy != null ? selectedEnemy : (selectedItem != null ? selectedItem : selectedBoss)));
                if(activeSelTarget != null && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e))){
                    int tX = 0, tY = 0, tW = 0, tH = 0;
                    if(activeSelTarget instanceof GameObject){
                        GameObject obj = (GameObject) activeSelTarget;
                        if(activeEditingMapID == obj.mapID){
                            tX = obj.x; tY = obj.y - obj.height; tW = obj.width; tH = obj.height;
                        }
                    }else if(activeSelTarget instanceof Enemy){
                        Enemy en = (Enemy) activeSelTarget;
                        if(activeEditingMapID == en.mapID){
                            tX = en.x; tY = en.y - en.height; tW = en.width; tH = en.height;
                        }
                    }else if(activeSelTarget instanceof Item){
                        Item it = (Item) activeSelTarget;
                        if(activeEditingMapID == it.mapID){
                            tX = it.x; tY = it.y - it.height; tW = it.width; tH = it.height;
                        }
                    }else if(activeSelTarget instanceof Boss){
                        Boss bs = (Boss) activeSelTarget;
                        if(activeEditingMapID == bs.mapID){
                            tX = bs.x; tY = bs.y - bs.height; tW = bs.width; tH = bs.height;
                        }
                    }

                    int handleThreshold = 6;
                    Rectangle bounds = new Rectangle(tX+1, tY-1, tW+2, tH+2);
                    Rectangle innerBounds = new Rectangle(tX + handleThreshold, tY + handleThreshold, Math.max(1, tW - handleThreshold * 2), Math.max(1, tH - handleThreshold * 2));

                    if(bounds.contains(gamePoint) && !innerBounds.contains(gamePoint)){
                        saveStateForUndo();
                        boolean isLeft = Math.abs(gamePoint.x - tX) <= handleThreshold;
                        boolean isRight = Math.abs(gamePoint.x - (tX + tW)) <= handleThreshold;
                        boolean isTop = Math.abs(gamePoint.y - tY) <= handleThreshold;
                        boolean isBottom = Math.abs(gamePoint.y - (tY + tH)) <= handleThreshold;

                        if(isTop && isLeft) currentResizeMode = ResizeMode.TOP_LEFT;
                        else if(isTop && isRight) currentResizeMode = ResizeMode.TOP_RIGHT;
                        else if(isBottom && isLeft) currentResizeMode = ResizeMode.BOTTOM_LEFT;
                        else if(isBottom && isRight) currentResizeMode = ResizeMode.BOTTOM_RIGHT;
                        else if(isLeft) currentResizeMode = ResizeMode.LEFT;
                        else if(isRight) currentResizeMode = ResizeMode.RIGHT;
                        else if(isTop) currentResizeMode = ResizeMode.TOP;
                        else if(isBottom) currentResizeMode = ResizeMode.BOTTOM;

                        if(currentResizeMode != ResizeMode.NONE){
                            int left = tX;
                            int right = tX + tW;
                            int top = tY;
                            int bottom = tY + tH;

                            resizeAnchorX = (currentResizeMode == ResizeMode.LEFT || currentResizeMode == ResizeMode.TOP_LEFT || currentResizeMode == ResizeMode.BOTTOM_LEFT) ? right : left;
                            resizeAnchorY = (currentResizeMode == ResizeMode.TOP || currentResizeMode == ResizeMode.TOP_LEFT || currentResizeMode == ResizeMode.TOP_RIGHT) ? bottom : top;
                            gameCanvas.repaint();
                            return;
                        }
                    }
                }

                if (selectedObject != null && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e))) {
                    for(int pathType = 0; pathType < 2; pathType++){
                        boolean isTriggered = (pathType == 1);
                        ArrayList<Integer> px = isTriggered ? selectedObject.triggeredPathX : selectedObject.pathX;
                        ArrayList<Integer> py = isTriggered ? selectedObject.triggeredPathY : selectedObject.pathY;
                        ArrayList<Double> pSpd = isTriggered ? selectedObject.triggeredPathSpeed : selectedObject.pathSpeed;
                        ArrayList<Boolean> pIsSpd = isTriggered ? selectedObject.triggeredPathSpeedIsSpeed : selectedObject.pathSpeedIsSpeed;

                        if(px == null || px.isEmpty()) continue;

                        int startX = isTriggered ? selectedObject.triggeredX : selectedObject.currentX;
                        int startY = isTriggered ? selectedObject.triggeredY : selectedObject.currentY;

                        ArrayList<Point> points = new ArrayList<>();
                        points.add(new Point(startX, startY));
                        for(int i = 0; i < Math.min(px.size(), py.size()); i++){
                            points.add(new Point(px.get(i), py.get(i)));
                        }

                        for(int i = 0; i < points.size() - 1; i++){
                            Point p1 = points.get(i);
                            Point p2 = points.get(i+1);
                            
                            int p1CenterX = p1.x + selectedObject.width / 2;
                            int p1CenterY = (p1.y - selectedObject.height) + selectedObject.height / 2;
                            int p2CenterX = p2.x + selectedObject.width / 2;
                            int p2CenterY = (p2.y - selectedObject.height) + selectedObject.height / 2;

                            int midX = (p1CenterX + p2CenterX) / 2;
                            int midY = (p1CenterY + p2CenterY) / 2 - 10;

                            double val = (pSpd != null && i < pSpd.size()) ? pSpd.get(i) : 2.0;
                            boolean isSpd = (pIsSpd != null && i < pIsSpd.size()) ? pIsSpd.get(i) : true;
                            String labelText = val + (isSpd ? " px/f" : " frames");

                            int boxWidth = labelText.length() * 7 + 10;
                            int boxHeight = 16;
                            Rectangle labelRect = new Rectangle(midX - boxWidth / 2, midY - boxHeight + 2, boxWidth, boxHeight);

                            if(labelRect.contains(gamePoint)){
                                long now = System.currentTimeMillis();
                                if(now - lastSegmentClickTime <= 500 && lastClickedSegmentIdx == i && lastClickedIsTriggeredPath == isTriggered){
                                    while (pSpd.size() <= i) pSpd.add(2.0);
                                    while(pIsSpd.size() <= i) pIsSpd.add(true);

                                    int splitX = midX;
                                    if(gamePoint.x > splitX){
                                        boolean currentMode = pIsSpd.get(i);
                                        pIsSpd.set(i, !currentMode);
                                    }else{
                                        String response = JOptionPane.showInputDialog(MapEditorWindow.this, "Enter new Speed / Time value:", val);
                                        if(response != null && !response.trim().isEmpty()){
                                            try{
                                                double newVal = Double.parseDouble(response.trim());
                                                pSpd.set(i, newVal);
                                            }catch(NumberFormatException ex){
                                                JOptionPane.showMessageDialog(MapEditorWindow.this, "Invalid number format.");
                                            }
                                        }
                                    }
                                    updatePropertyDialogTextFields();
                                    gameCanvas.repaint();
                                    lastSegmentClickTime = 0;
                                    return;
                                }
                                lastSegmentClickTime = now;
                                lastClickedSegmentIdx = i;
                                lastClickedIsTriggeredPath = isTriggered;
                                return;
                            }
                        }
                    }

                    Rectangle startRect = new Rectangle(selectedObject.currentX, selectedObject.currentY - selectedObject.height, selectedObject.width, selectedObject.height);
                    if(startRect.contains(gamePoint)){
                        saveStateForUndo();
                        isDraggingStartPos = true;
                        isEditingTriggeredPath = false;
                        selectedWaypointIndex = -1;
                        dragOffsetX = gamePoint.x - selectedObject.currentX;
                        dragOffsetY = gamePoint.y - (selectedObject.currentY - selectedObject.height);
                        gameCanvas.repaint();
                        return;
                    }

                    Rectangle trigStartRect = new Rectangle(selectedObject.triggeredX, selectedObject.triggeredY - selectedObject.height, selectedObject.width, selectedObject.height);
                    if(trigStartRect.contains(gamePoint)){
                        saveStateForUndo();
                        isDraggingTriggeredStart = true;
                        isEditingTriggeredPath = true;
                        selectedWaypointIndex = -1;
                        dragOffsetX = gamePoint.x - selectedObject.triggeredX;
                        dragOffsetY = gamePoint.y - (selectedObject.triggeredY - selectedObject.height);
                        gameCanvas.repaint();
                        return;
                    }

                    // Check if clicking near an existing waypoint to drag it
                    int clickedIdx = -1;
                    boolean clickedTriggered = false;

                    for(int i = 0; i < selectedObject.pathX.size(); i++){
                        Rectangle wpRect = new Rectangle((int)selectedObject.pathX.get(i), selectedObject.pathY.get(i) - selectedObject.height, selectedObject.width, selectedObject.height);
                        if(wpRect.contains(gamePoint)){
                            clickedIdx = i;
                            clickedTriggered = false;
                            break;
                        }
                    }

                    if(clickedIdx == -1){
                        for(int i = 0; i < selectedObject.triggeredPathX.size(); i++){
                            Rectangle wpRect = new Rectangle(selectedObject.triggeredPathX.get(i), selectedObject.triggeredPathY.get(i) - selectedObject.height, selectedObject.width, selectedObject.height);
                            if(wpRect.contains(gamePoint)){
                                clickedIdx = i;
                                clickedTriggered = true;
                                break;
                            }
                        }
                    }


                    if (clickedIdx != -1) {
                        saveStateForUndo();
                        isDraggingWaypoint = true;
                        activeDraggedWaypointIndex = clickedIdx;
                        activeDraggedIsTriggered = clickedTriggered;
                        selectedWaypointIndex = clickedIdx;
                        selectedWaypointIsTriggered = clickedTriggered;
                        isEditingTriggeredPath = clickedTriggered;

                        ArrayList<Integer> px = clickedTriggered ? selectedObject.triggeredPathX : selectedObject.pathX;
                        ArrayList<Integer> py = clickedTriggered ? selectedObject.triggeredPathY : selectedObject.pathY;
                        dragOffsetX = gamePoint.x - px.get(clickedIdx);
                        dragOffsetY = gamePoint.y - (py.get(clickedIdx) - selectedObject.height);
                    } 
                    gameCanvas.repaint();
                    return;
                }

                if(selectedEnemy != null && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e))){
                    if(gameCanvas.getMovement() != null){
                        ArrayList<Enemy> enemies = gameCanvas.getMovement().getEnemies();
                        if(enemies != null){
                            for(int i = enemies.size() - 1; i >= 0; i--){
                                Enemy enemy = enemies.get(i);
                                int objTop = enemy.y - enemy.height;
                                if(enemy.mapID == activeEditingMapID && gamePoint.x >= enemy.x && gamePoint.x <= (enemy.x + enemy.width) && gamePoint.y >= objTop && gamePoint.y <= enemy.y){
                                    saveStateForUndo();
                                    draggedEnemy = enemy;
                                    selectedEnemy = enemy;
                                    dragOffsetX = gamePoint.x - enemy.x;
                                    dragOffsetY = gamePoint.y - objTop;
                                    btnDelete.setEnabled(true);
                                    btnEditProperties.setEnabled(true);
                                    gameCanvas.repaint();
                                    return;
                                }
                            }
                        }
                    }
                }

                if(selectedItem != null && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e))){
                    if(gameCanvas.getMovement().worldItems != null){
                        Item item = selectedItem;

                        if(item.attackX != null && !item.attackX.isEmpty() && item.mapID == activeEditingMapID){
                            ArrayList<Point> points = new ArrayList<>();
                            points.add(new Point(item.x, item.y));
                            for(int i = 0; i < item.attackX.size(); i++){
                                points.add(new Point(item.attackX.get(i), item.attackY.get(i)));
                            }
                            points.add(new Point(item.x, item.y));

                            for(int i = 0; i < points.size() - 1; i++){
                                Point p1 = points.get(i);
                                Point p2 = points.get(i + 1);

                                int p1CenterX = p1.x + item.width / 2;
                                int p1CenterY = p1.y - item.height / 2;
                                int p2CenterX = p2.x + item.width / 2;
                                int p2CenterY = p2.y - item.height / 2;

                                int midX = (p1CenterX + p2CenterX) / 2;
                                int midY = (p1CenterY + p2CenterY) / 2 - 10;

                                double val = (i < item.speed.size()) ? item.speed.get(i) : 2.0;
                                boolean isSpd = (i < item.isSpeed.size()) ? item.isSpeed.get(i) : true;
                                String labelText = val + (isSpd ? " px/f" : " frames");

                                int boxWidth = labelText.length() * 7 + 10;
                                int boxHeight = 16;
                                Rectangle labelRect = new Rectangle(midX - boxWidth / 2, midY - boxHeight + 2, boxWidth, boxHeight);

                                if(labelRect.contains(gamePoint)){long now = System.currentTimeMillis();
                                    if(now - lastSegmentClickTime <= 500 && lastClickedSegmentIdx == i && !lastClickedIsTriggeredPath){
                                        while(item.speed.size() <= i) item.speed.add(2.0);
                                        while(item.isSpeed.size() <= i) item.isSpeed.add(true);
                                    
                                        int splitX = midX;
                                        if(gamePoint.x > splitX){
                                            boolean currentMode = item.isSpeed.get(i);
                                            item.isSpeed.set(i, !currentMode);
                                        }else{
                                            String response = JOptionPane.showInputDialog(MapEditorWindow.this, "Enter new Speed / Time value:", val);
                                            if(response != null && !response.trim().isEmpty()){
                                                try{
                                                    double newVal = Double.parseDouble(response.trim());
                                                    item.speed.set(i, newVal);
                                                }catch(NumberFormatException ex){
                                                    JOptionPane.showMessageDialog(MapEditorWindow.this, "Invalid number format");
                                                }
                                            }
                                        }
                                        gameCanvas.repaint();
                                        lastSegmentClickTime = 0;
                                        return;
                                    }
                                    lastSegmentClickTime = now;
                                    lastClickedSegmentIdx = i;
                                    lastClickedIsTriggeredPath = false;
                                    return;
                                }
                            }
                        }


                        int objTop = item.y - item.height;
                        if(item.mapID == activeEditingMapID && gamePoint.x >=item.x && gamePoint.x <= (item.x + item.width) && gamePoint.y >= objTop && gamePoint.y <= item.y){
                            saveStateForUndo();
                            draggedItem = item;
                            dragOffsetX = gamePoint.x - item.x;
                            dragOffsetY = gamePoint.y - objTop;
                            gameCanvas.repaint();
                            return;
                        }
                        if(item.attackX != null && item.attackY != null && item.mapID == activeEditingMapID){
                            for(int i = 0; i < item.attackX.size(); i++){
                                int wpX = item.attackX.get(i);
                                int wpY = item.attackY.get(i);
                                Rectangle wpRect = new Rectangle(wpX, wpY - item.height, item.width, item.height);
                                if(wpRect.contains(gamePoint)){
                                    saveStateForUndo();
                                    isDraggingItemWaypoint = true;
                                    activeDraggedItemWaypointIndex = i;
                                    selectedItemWaypointIndex = i;
                                    dragOffsetX = gamePoint.x - wpX;
                                    dragOffsetY = gamePoint.y - (wpY - item.height);
                                    gameCanvas.repaint();
                                    return;
                                }
                            }
                        }
                    }
                }

                if(selectedBoss != null && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e))){
                    if(selectedBoss.mapID == activeEditingMapID && selectedBoss.currentPhaseIndex >= 0 && selectedBoss.currentPhaseIndex < selectedBoss.phases.size()){
                        BossPhase ap = selectedBoss.phases.get(selectedBoss.currentPhaseIndex);
                        if(ap.movementType == BossPhase.MovementType.WAYPOINTS){
                            ArrayList<Point> points = new ArrayList<>();
                            points.add(new Point(selectedBoss.x, selectedBoss.y));
                            for(int i = 0; i < ap.pathX.size(); i++){
                                points.add(new Point(ap.pathX.get(i), ap.pathY.get(i)));
                            }
                            points.add(new Point(selectedBoss.x, selectedBoss.y));

                            for(int i = 0; i < points.size() - 1; i++){
                                Point p1 = points.get(i);
                                Point p2 = points.get(i + 1);

                                int p1CenterX = p1.x + selectedBoss.width / 2;
                                int p1CenterY = p1.y - selectedBoss.height / 2;
                                int p2CenterX = p2.x + selectedBoss.width / 2;
                                int p2CenterY = p2.y - selectedBoss.height / 2;

                                int midX = (p1CenterX + p2CenterX) / 2;
                                int midY = (p1CenterY + p2CenterY) / 2 - 10;

                                double val = (i < ap.pathSpeed.size()) ? ap.pathSpeed.get(i) : 2.0;
                                boolean isSpd = (i < ap.pathSpeedIsSpeed.size()) ? ap.pathSpeedIsSpeed.get(i) : true;
                                String labelText = val + (isSpd ? " px/f" : " frames");

                                int boxWidth = labelText.length() * 7 + 10;
                                int boxHeight = 16;
                                Rectangle labelRect = new Rectangle(midX - boxWidth / 2, midY - boxHeight + 2, boxWidth, boxHeight);

                                if(labelRect.contains(gamePoint)){
                                    long now = System.currentTimeMillis();
                                    if(now - lastSegmentClickTime <= 500 && lastClickedSegmentIdx == i){
                                        while(ap.pathSpeed.size() <= i) ap.pathSpeed.add(2.0);
                                        while(ap.pathSpeedIsSpeed.size() <= i) ap.pathSpeedIsSpeed.add(true);

                                        int splitX = midX;
                                        if(gamePoint.x > splitX){
                                            boolean currentMode = ap.pathSpeedIsSpeed.get(i);
                                            ap.pathSpeedIsSpeed.set(i, !currentMode);
                                        }else{
                                            String response = JOptionPane.showInputDialog(MapEditorWindow.this, "Enter new Speed / Time value:", val);
                                            if(response != null && !response.trim().isEmpty()){
                                                try{
                                                    double newVal = Double.parseDouble(response.trim());
                                                    ap.pathSpeed.set(i, newVal);
                                                }catch(NumberFormatException ex){
                                                    JOptionPane.showMessageDialog(MapEditorWindow.this, "Invalid number format");
                                                }
                                            }
                                        }
                                        gameCanvas.repaint();
                                        lastSegmentClickTime = 0;
                                        return;
                                    }
                                    lastSegmentClickTime = now;
                                    lastClickedSegmentIdx = i;
                                    return;
                                }
                            }

                            for(int i = 0; i < ap.pathX.size(); i++){
                                Rectangle wpRect = new Rectangle(ap.pathX.get(i), ap.pathY.get(i) - selectedBoss.height, selectedBoss.width, selectedBoss.height);
                                if(wpRect.contains(gamePoint)){
                                    saveStateForUndo();
                                    isDraggingBossWaypoint = true;
                                    activeDraggedBossWaypointIndex = i;
                                    dragOffsetX = gamePoint.x - ap.pathX.get(i);
                                    dragOffsetY = gamePoint.y - (ap.pathY.get(i) - selectedBoss.height);
                                    gameCanvas.repaint();
                                    return;
                                }
                            }
                        }
                    }

                    Rectangle bsRect = new Rectangle(selectedBoss.x, selectedBoss.y - selectedBoss.height, selectedBoss.width, selectedBoss.height);
                    if(bsRect.contains(gamePoint)){
                        saveStateForUndo();
                        draggedBoss = selectedBoss;
                        dragOffsetX = gamePoint.x - selectedBoss.x;
                        dragOffsetY = gamePoint.y - (selectedBoss.y - selectedBoss.height);
                        gameCanvas.repaint();
                        return;
                    }
                }
                


                if(SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e)){
                    if(activeBrushMode == BrushMode.ITEM && cmbItemTemplate.getSelectedItem() != null && gameCanvas.getMovement() != null && selectedEnemy == null && selectedObject == null && selectedItem == null){
                        int placementY, placementX;
                        if(!freePlace){
                            int cellX = Math.floorDiv(gamePoint.x, snapSize);
                            int cellY = Math.floorDiv(gamePoint.y, snapSize);
                            placementX = cellX * snapSize;
                            placementY = (cellY + 1) * snapSize;
                        }else{
                            placementX = gamePoint.x;
                            placementY = gamePoint.y;
                        }
                        
                        Item.ItemType selType = (Item.ItemType) cmbItemType.getSelectedItem();
                        String selTemplate = (String) cmbItemTemplate.getSelectedItem();

                        saveStateForUndo();
                        Item newItem = createItemFromTemplate(selTemplate, selType, placementX, placementY, activeEditingMapID);
                        if(newItem != null){
                            gameCanvas.getMovement().worldItems.add(newItem);
                            selectedItem = newItem;
                            propertyEditingItem = selectedItem;
                            showItemConfigDialog(selectedItem);
                        }
                        lblBrush.setText("Selected Brush: ITEM [" + selTemplate + "]");
                        gameCanvas.repaint();
                        return;
                    }

                    if(activeBrushMode == BrushMode.ENEMY && gameCanvas.getMovement() != null && selectedEnemy == null && selectedObject == null && selectedItem == null){
                        int placementY, placementX;
                        if(!freePlace){
                            int cellX = Math.floorDiv(gamePoint.x, snapSize);
                            int cellY = Math.floorDiv(gamePoint.y, snapSize);
                            placementX = cellX * snapSize;
                            placementY = (cellY + 1) * snapSize;
                        }else{
                            placementX = gamePoint.x;
                            placementY = gamePoint.y;
                        }
                        ArrayList<Enemy> currentEnemyList = gameCanvas.getMovement().getEnemies();
                        String selEnemyTemplate = (String) cmbEnemyTemplate.getSelectedItem();
                        saveStateForUndo();
                        Enemy newEnemy = (selEnemyTemplate != null) ? 
                                createEnemyFromTemplate(selEnemyTemplate, placementX, placementY, activeEditingMapID)
                                : activeEnemyBrush.create(placementX, placementY, 36, 36, activeEditingMapID, 0);
                        if(newEnemy != null){
                            currentEnemyList.add(newEnemy);
                            selectedEnemy = newEnemy;
                            propertyEditingEnemy = selectedEnemy;
                            showEnemyConfigDialog(propertyEditingEnemy);
                            gameCanvas.repaint();
                        }
                        lblBrush.setText("Selected Brush: ENEMY [" + activeEnemyBrush.name().toUpperCase() + "]");
                        gameCanvas.repaint();
                        return;
                    } 

                    if(activeBrushMode == BrushMode.BOSS && cmbBossTemplate.getSelectedItem() != null && gameCanvas.getMovement() != null && selectedEnemy == null && selectedObject == null && selectedItem == null && selectedBoss == null){
                        int placementY, placementX;
                        if(!freePlace){
                            int cellX = Math.floorDiv(gamePoint.x, snapSize);
                            int cellY = Math.floorDiv(gamePoint.y, snapSize);
                            placementX = cellX * snapSize;
                            placementY = (cellY + 1) * snapSize;
                        }else{
                            placementX = gamePoint.x;
                            placementY = gamePoint.y;
                        }

                        String selTemplate = (String) cmbBossTemplate.getSelectedItem();
                        saveStateForUndo();
                        Boss newBoss = createBossFromTemplate(selTemplate, placementX, placementY, activeEditingMapID);
                        if(newBoss != null){
                            if(gameCanvas.getMovement().bosses == null) gameCanvas.getMovement().bosses = new ArrayList<>();
                            gameCanvas.getMovement().bosses.add(newBoss);
                            selectedBoss = newBoss;
                            showBossConfigDialog(newBoss);
                        }
                        gameCanvas.repaint();
                    }

                    if(bottomLeftCorner == null && activeBrushMode == BrushMode.OBJECT && selectedEnemy == null && selectedObject == null && selectedItem == null){
                        int finalX = freePlace ? snapX : Math.floorDiv(gamePoint.x, snapSize) * snapSize;
                        int finalY = freePlace ? snapY : ((Math.floorDiv(gamePoint.y, snapSize) + 1) * snapSize);
                        bottomLeftCorner = new Point(finalX, finalY);
                        lblX.setText("X Offset:" + snapX);

                        currentHoverPoint = new Point(gamePoint.x, gamePoint.y);
                        gameCanvas.repaint();
                    }else if (activeBrushMode == BrushMode.OBJECT && bottomLeftCorner != null){
                        try { activeEditingMapID = Integer.parseInt(txtMapID.getText().trim()); } catch (NumberFormatException ex) { activeEditingMapID = 1; }
                        
                        int realX, realY, realWidth, realHeight;
                        if(!freePlace){
                            int cellX = Math.floorDiv(gamePoint.x, snapSize);
                            int cellY = Math.floorDiv(gamePoint.y, snapSize);

                            boolean leftOfStart = (cellX * snapSize) < bottomLeftCorner.x;
                            boolean aboveStart = (cellY * snapSize) < bottomLeftCorner.y - snapSize;

                            int targetMinX = leftOfStart ? (cellX * snapSize) : bottomLeftCorner.x;
                            int targetMaxX = leftOfStart ? bottomLeftCorner.x : ((cellX + 1) * snapSize);

                            int targetMinY = aboveStart ? (cellY * snapSize) : (bottomLeftCorner.y - snapSize);
                            int targetMaxY = aboveStart ? bottomLeftCorner.y : ((cellY + 1) * snapSize);

                            realX = targetMinX;
                            realY = targetMaxY;
                            realWidth = Math.max(snapSize, targetMaxX - targetMinX);
                            realHeight = Math.max(snapSize, targetMaxY - targetMinY);
                        }else{
                            realX = Math.min(bottomLeftCorner.x, gamePoint.x);
                            realY = Math.max(bottomLeftCorner.y, gamePoint.y);
                            realWidth = Math.abs(gamePoint.x - bottomLeftCorner.x);
                            realHeight = Math.abs(gamePoint.y - bottomLeftCorner.y);
                            if(realWidth == 0) realWidth = 1;
                            if(realHeight == 0) realHeight = 1;
                        }
                        lblWidth.setText("Width Status: " + realWidth);
                        lblHeight.setText("Height Status: " + realHeight);
                        lblX.setText("X Offset: " + realX);
                        lblY.setText("Y Offset: " + realY);

                        if(gameCanvas.getGameObjects() != null){
                            saveStateForUndo();
                            GameObject newlyCreatedObject = new GameObject(realX, realY, realWidth, realHeight, activeBrushType, activeEditingMapID);
                            gameCanvas.getGameObjects().add(newlyCreatedObject);
                            showPropertyConfigDialog(newlyCreatedObject);
                        }

                        bottomLeftCorner = null;
                        currentHoverPoint = null; 
                        gameCanvas.repaint();
                    }
                }
                
                if(SwingUtilities.isMiddleMouseButton(e)){
                    propertyEditingItem = null;
                    selectedEnemy = null;
                    selectedItem = null;
                    propertyEditingEnemy = null;
                    selectedObject = null;
                    propertyEditingObject = null;
                    selectedBoss = null;
                    propertyEditingBoss = null;
                    highlightedBroadcastChannel = 0;

                    if(bottomLeftCorner != null){
                        bottomLeftCorner = null;
                        currentHoverPoint = null;
                        gameCanvas.repaint();
                        return;
                    }

                    btnDelete.setEnabled(false);
                    lblSelectedInfo.setText("Selection: None");
                    btnEditProperties.setEnabled(false);

                    highlightedBroadcastChannel = 0;

                    boolean foundSelection = false;

                    ArrayList<GameObject> allObjects = gameCanvas.getGameObjects();
                    if(allObjects != null && !foundSelection){
                        for(int i = allObjects.size() - 1; i >= 0; i--){
                            GameObject obj = allObjects.get(i);
                            try{
                                activeEditingMapID = Integer.parseInt(txtMapID.getText().trim());
                            }catch(Exception ex){
                                activeEditingMapID = 1;
                            }
                            int objTop = obj.y - obj.height;
                            if(obj.mapID == activeEditingMapID && gamePoint.x >= obj.x && gamePoint.x <= (obj.x + obj.width) && gamePoint.y >= objTop && gamePoint.y <= obj.y){
                                selectedObject = obj;

                                if(obj.type == GameObject.Type.trigger){
                                    highlightedBroadcastChannel = obj.activatesChannel;
                                }

                                activeBrushType = obj.type;
                                lblBrush.setText("Selected Brush: " + obj.type.name().toUpperCase());
                                lblSelectedInfo.setText(String.format("Selection: %s (%dx%d)", obj.type.name(), obj.width, obj.height));
                                lblWidth.setText("Width Status: " + obj.width);
                                lblHeight.setText("Height Status: " + obj.height);

                                btnDelete.setEnabled(true);
                                btnEditProperties.setEnabled(true);
                                foundSelection = true;
                                break;
                            }
                        }
                    }
                    ArrayList<Enemy> allEnemies = gameCanvas.getMovement().getEnemies();
                    if(allEnemies != null && !foundSelection){
                        for(int i = allEnemies.size() - 1; i >= 0; i--){
                            Enemy obj = allEnemies.get(i);
                            int objTop = obj.y - obj.height;
                            if(obj.mapID == activeEditingMapID && gamePoint.x >= obj.x && gamePoint.x <= (obj.x + obj.width) && gamePoint.y >= objTop && gamePoint.y <= obj.y){
                                selectedEnemy = obj;
                                lblSelectedInfo.setText(String.format("Selection: Enemy (%dx%d)", obj.width, obj.height));
                                lblWidth.setText("Width Status: " + obj.width);
                                lblHeight.setText("Height Status: " + obj.height);
                                btnDelete.setEnabled(true);
                                btnEditProperties.setEnabled(true);
                                foundSelection = true;
                                break;
                            }
                        }
                    }
                    ArrayList<Item> allItems = gameCanvas.getMovement().worldItems;
                    if(allItems != null && !foundSelection){
                        for(int i = allItems.size() - 1; i >= 0; i--){
                            Item obj = allItems.get(i);
                            int objTop = obj.y - obj.height;
                            if(obj.mapID == activeEditingMapID && gamePoint.x >= obj.x && gamePoint.x <= (obj.x + obj.width) && gamePoint.y >= objTop && gamePoint.y <= obj.y){
                                selectedItem = obj;
                                activeItemBrush = null;
                                activeEnemyBrush = EnemyRegistry.NONE;
                                lblSelectedInfo.setText(String.format("Selection: Item (%dx%d)", obj.width, obj.height));
                                lblWidth.setText("Width Status: " + obj.width);
                                lblHeight.setText("Height Status: " + obj.height);
                                btnDelete.setEnabled(true);
                                btnEditProperties.setEnabled(true);
                                foundSelection = true;
                                break;
                            }
                        }
                    }
                    ArrayList<Boss> allBosses = gameCanvas.getMovement().bosses;
                    if(allBosses != null && !foundSelection){
                        for(int i = allBosses.size() - 1; i >= 0; i--){
                            Boss boss = allBosses.get(i);
                            int objTop = boss.y - boss.height;
                            if(boss.mapID == activeEditingMapID && gamePoint.x >= boss.x && gamePoint.x <= (boss.x + boss.width) && gamePoint.y >= objTop && gamePoint.y <= boss.y){
                                selectedBoss = boss;
                                activeBrushMode = BrushMode.BOSS;
                                lblSelectedInfo.setText(String.format("Selection: Boss %s (%dx%d)", boss.name, boss.width, boss.height));
                                btnDelete.setEnabled(true);
                                btnEditProperties.setEnabled(true);
                                foundSelection = true;
                                break;
                            }
                        }
                    }
                    
                    gameCanvas.repaint();
                    return;
                }
            }
            @Override 
            public void mouseReleased(MouseEvent e){
                saveStateForUndo();
                draggedEnemy = null;
                draggedItem = null;
                isDraggingStartPos = false;
                isDraggingTriggeredStart = false;
                isDraggingItemWaypoint = false;
                activeDraggedItemWaypointIndex = -1;
                draggedBoss = null;
                isDraggingBossWaypoint = false;
                activeDraggedBossWaypointIndex = -1;
                currentResizeMode = ResizeMode.NONE;
                if(isDraggingWaypoint && propertyEditingObject != null){
                    isDraggingWaypoint = false;
                    if (propertyEditingObject != null && selectedWaypointIndex >= 0) {
                        updatePropertyDialogTextFields();
                    }
                    gameCanvas.repaint();
                }
            }
        });
        
        gameCanvas.addMouseMotionListener(new MouseMotionAdapter(){
            @Override 
            public void mouseDragged(MouseEvent e){
                Point gamePoint = getTransformedGamePoint(e);
                int snapSize = gameCanvas.getTileSize();

                // saveStateForUndo();

                Object target = propertyEditingObject != null ? propertyEditingObject : (selectedObject != null ? selectedObject : (selectedEnemy != null ? selectedEnemy : (selectedItem != null ? selectedItem : selectedBoss)));
                if(target != null && currentResizeMode != ResizeMode.NONE){
                    int newX = freePlace ? gamePoint.x : Math.round(gamePoint.x / (float) snapSize) * snapSize;
                    int newY = freePlace ? gamePoint.y : Math.round(gamePoint.y / (float) snapSize) * snapSize;

                    boolean resizeX = currentResizeMode != ResizeMode.TOP && currentResizeMode != ResizeMode.BOTTOM;
                    boolean resizeY = currentResizeMode != ResizeMode.LEFT && currentResizeMode != ResizeMode.RIGHT;
                    int currentX = 0;
                    int currentY = 0;
                    int currentW = 0;
                    int currentH = 0;

                    if(target instanceof GameObject){
                        GameObject obj = (GameObject) target;
                        currentX = obj.x;
                        currentY = obj.y;
                        currentW = obj.width;
                        currentH = obj.height;
                    }else if(target instanceof Enemy){
                        Enemy obj = (Enemy) target;
                        currentX = obj.x;
                        currentY = obj.y;
                        currentW = obj.width;
                        currentH = obj.height;
                    }else if(target instanceof Item){
                        Item obj = (Item) target;
                        currentX = obj.x;
                        currentY = obj.y;
                        currentW = obj.width;
                        currentH = obj.height;
                    }else if(target instanceof Boss){
                        Boss obj = (Boss) target;
                        currentX = obj.x;
                        currentY = obj.y;
                        currentW = obj.width;
                        currentH = obj.height;
                    }
                    
                    int newXPos = currentX;
                    int newWidth = currentW;

                    if(resizeX){
                        newXPos = Math.min(resizeAnchorX, newX);
                        newWidth = Math.abs(newX - resizeAnchorX);
                        int minW = freePlace ? 1 : snapSize;
                        if(newWidth < minW){
                            newWidth = minW;
                            newXPos = (newX < resizeAnchorX) ? resizeAnchorX - minW : resizeAnchorX;
                        }

                        boolean isLeft = newX < resizeAnchorX;
                        if(currentResizeMode == ResizeMode.LEFT || currentResizeMode == ResizeMode.RIGHT){
                            currentResizeMode = isLeft ? ResizeMode.LEFT : ResizeMode.RIGHT;
                        }else{
                            boolean isTop = (currentResizeMode == ResizeMode.TOP_LEFT || currentResizeMode == ResizeMode.TOP_RIGHT);
                            currentResizeMode = isTop ? (isLeft ? ResizeMode.TOP_LEFT : ResizeMode.TOP_RIGHT) : (isLeft ? ResizeMode.BOTTOM_LEFT : ResizeMode.BOTTOM_RIGHT);
                        }
                    }

                    int newBottomY = currentY;
                    int newHeight = currentH;
                    if(resizeY){
                        int newTopY = Math.min(resizeAnchorY, newY);
                        newHeight = Math.abs(newY - resizeAnchorY);
                        int minH = freePlace ? 1: snapSize;
                        if(newHeight < minH){
                            newHeight = minH;
                            newTopY = (newY < resizeAnchorY) ? resizeAnchorY - minH : resizeAnchorY;
                        }
                        newBottomY = newTopY + newHeight;

                        boolean isTop = newY < resizeAnchorY;
                        if(currentResizeMode == ResizeMode.TOP || currentResizeMode == ResizeMode.BOTTOM){
                            currentResizeMode = isTop ? ResizeMode.TOP : ResizeMode.BOTTOM;
                        }else{
                            boolean isLeft = (currentResizeMode == ResizeMode.TOP_LEFT || currentResizeMode == ResizeMode.BOTTOM_LEFT);
                            currentResizeMode = isTop ? (isLeft ? ResizeMode.TOP_LEFT : ResizeMode.TOP_RIGHT) : (isLeft ? ResizeMode.BOTTOM_LEFT : ResizeMode.BOTTOM_RIGHT);
                        }
                    }

                    if (target instanceof GameObject) {
                        GameObject obj = (GameObject) target;
                        obj.x = newXPos;
                        obj.y = newBottomY;
                        obj.width = newWidth;
                        obj.height = newHeight;
                        obj.currentX = newXPos;
                        obj.currentY = newBottomY;
                    } else if (target instanceof Enemy) {
                        Enemy en = (Enemy) target;
                        en.x = newXPos;
                        en.y = newBottomY;
                        en.startX = newXPos;
                        en.startY = newBottomY;
                        en.width = newWidth;
                        en.height = newHeight;
                    }else if(target instanceof Item){
                        Item it = (Item) target;
                        it.x = newXPos;
                        it.y = newBottomY;
                        it.startX = newXPos;
                        it.startY = newBottomY;
                        it.width = newWidth;
                        it.height = newHeight;
                    }else if(target instanceof Boss){
                        Boss bs = (Boss) target;
                        bs.x = newXPos;
                        bs.y = newBottomY;
                        bs.startX = newXPos;
                        bs.startY = newBottomY;
                        bs.width = newWidth;
                        bs.height = newHeight;
                    }
                    lblWidth.setText("Width Status: " + newWidth);
                    lblHeight.setText("Height Status: " + newHeight);
                    gameCanvas.repaint();
                    return;
                }
                
                if (selectedObject != null || propertyEditingObject != null) {
                    GameObject obj = propertyEditingObject != null ? propertyEditingObject : selectedObject;
                    int rawX = gamePoint.x - dragOffsetX;
                    int rawTopLeftY = gamePoint.y - dragOffsetY;
                    int newX = freePlace ? rawX : Math.round(rawX / (float) snapSize) * snapSize;
                    int newTopLeftY = freePlace ? rawTopLeftY : Math.round(rawTopLeftY / (float) snapSize) * snapSize;
                    int newY = newTopLeftY + obj.height;
                    if(isDraggingStartPos){
                        int deltaX = newX - obj.x;
                        int deltaY = newY - obj.y;
                        obj.x = newX;
                        obj.y = newY;
                        obj.currentX = newX;
                        obj.currentY = newY;

                        if(e.isControlDown()){
                            for(int i = 0; i < obj.pathX.size(); i++){
                                obj.pathX.set(i, obj.pathX.get(i) + deltaX);
                                obj.pathY.set(i, obj.pathY.get(i) + deltaY);
                            }
                        }

                        gameCanvas.repaint();
                        return;
                    }

                    if(isDraggingTriggeredStart){
                        int deltaX = newX - obj.triggeredX;
                        int deltaY = newY - obj.triggeredY;
                        obj.triggeredX = newX;
                        obj.triggeredY = newY;
                        if(e.isControlDown()){
                            for(int i = 0; i < obj.triggeredPathX.size(); i++){
                                obj.triggeredPathX.set(i, obj.triggeredPathX.get(i) + deltaX);
                                obj.triggeredPathY.set(i, obj.triggeredPathY.get(i) + deltaY);
                            }
                        }
                        gameCanvas.repaint();
                        return;
                    }

                    if(isDraggingWaypoint && activeDraggedWaypointIndex >= 0){
                        ArrayList<Integer> px = activeDraggedIsTriggered ? obj.triggeredPathX : obj.pathX;
                        ArrayList<Integer> py = activeDraggedIsTriggered ? obj.triggeredPathY : obj.pathY;

                        if (activeDraggedWaypointIndex < px.size()) {
                            int oldX = px.get(activeDraggedWaypointIndex);
                            int oldY = py.get(activeDraggedWaypointIndex);
                            int deltaX = newX - oldX;
                            int deltaY = newY - oldY;

                            px.set(activeDraggedWaypointIndex, newX);
                            py.set(activeDraggedWaypointIndex, newY);

                            if(e.isControlDown()){
                                if(!activeDraggedIsTriggered){
                                    obj.x += deltaX;
                                    obj.y += deltaY;
                                    obj.currentX += deltaX;
                                    obj.currentY += deltaY;
                                    for(int i = 0; i < obj.pathX.size(); i++){
                                        if(i != activeDraggedWaypointIndex){
                                            obj.pathX.set(i, obj.pathX.get(i) + deltaX);
                                            obj.pathY.set(i, obj.pathY.get(i) + deltaY);
                                        }
                                    }
                                }else{
                                    obj.triggeredX += deltaX;
                                    obj.triggeredY += deltaY;
                                    for(int i = 0; i < obj.pathX.size(); i++){
                                        if(i != activeDraggedWaypointIndex){
                                            obj.triggeredPathX.set(i, obj.triggeredPathX.get(i) + deltaX);
                                            obj.triggeredPathY.set(i, obj.triggeredPathY.get(i) + deltaY);
                                        }
                                    }
                                }
                            }

                            updatePropertyDialogTextFields();
                        }
                        gameCanvas.repaint();
                    }
                }else if(draggedEnemy != null){
                    int rawX = gamePoint.x - dragOffsetX;
                    int rawTopLeftY = gamePoint.y - dragOffsetY;
                    int newX = freePlace ? rawX : Math.round(rawX / (float) snapSize) * snapSize;
                    int newTopLeftY = freePlace ? rawTopLeftY : Math.round(rawTopLeftY / (float) snapSize) * snapSize;
                    int newY = newTopLeftY + draggedEnemy.height;

                    draggedEnemy.x = newX;
                    draggedEnemy.y = newY;
                    draggedEnemy.startX = newX;
                    draggedEnemy.startY = newY;
                    gameCanvas.repaint();
                }else if(selectedItem != null && activeDraggedItemWaypointIndex == -1 && (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e))){
                    Item it = selectedItem;
                    int rawX = gamePoint.x - dragOffsetX;
                    int rawTopLeftY = gamePoint.y - dragOffsetY;
                    int newX = freePlace ? rawX : Math.round(rawX / (float) snapSize) * snapSize;
                    int newTopLeftY = freePlace ? rawTopLeftY : Math.round(rawTopLeftY / (float) snapSize) * snapSize;
                    int newY = newTopLeftY + it.height;

                    int deltaX = newX - it.x;
                    int deltaY = newY - it.y;

                    it.x = newX;
                    it.y = newY;
                    it.startX = newX;
                    it.startY = newY;

                    if(e.isControlDown()){
                        for(int i = 0; i < it.attackX.size(); i++){
                            it.attackX.set(i, it.attackX.get(i) + deltaX);
                            it.attackY.set(i, it.attackY.get(i) + deltaY);
                        }
                    }
                    gameCanvas.repaint();
                    return;
                }else if(isDraggingItemWaypoint && activeDraggedItemWaypointIndex >= 0 && selectedItem != null){
                    Item it = selectedItem;
                    int rawX = gamePoint.x - dragOffsetX;
                    int rawTopLeftY = gamePoint.y - dragOffsetY;
                    int newX = freePlace ? rawX : Math.round(rawX / (float) snapSize) * snapSize;
                    int newTopLeftY = freePlace ? rawTopLeftY : Math.round(rawTopLeftY / (float) snapSize) * snapSize;
                    int newY = newTopLeftY + it.height;

                    int oldX = it.attackX.get(activeDraggedItemWaypointIndex);
                    int oldY = it.attackY.get(activeDraggedItemWaypointIndex);
                    int deltaX = newX - oldX;
                    int deltaY = newY - oldY;

                    it.attackX.set(activeDraggedItemWaypointIndex, newX);
                    it.attackY.set(activeDraggedItemWaypointIndex, newY);

                    if(e.isControlDown()){
                        it.x += deltaX;
                        it.y += deltaY;
                        it.startX += deltaX;
                        it.startY += deltaY;
                        for(int i = 0; i < it.attackX.size(); i++){
                            if(i != activeDraggedItemWaypointIndex){
                                it.attackX.set(i, it.attackX.get(i) + deltaX);
                                it.attackY.set(i, it.attackY.get(i) + deltaY);
                            }
                        }
                    }
                    gameCanvas.repaint();
                    return;
                }else if(draggedBoss != null){
                    int rawX = gamePoint.x - dragOffsetX;
                    int rawTopLeftY = gamePoint.y - dragOffsetY;
                    int newX = freePlace ? rawX : Math.round(rawX / (float) snapSize) * snapSize;
                    int newTopLeftY = freePlace ? rawTopLeftY : Math.round(rawTopLeftY / (float) snapSize) * snapSize;
                    int newY = newTopLeftY + draggedBoss.height;

                    draggedBoss.x = newX;
                    draggedBoss.y = newY;
                    draggedBoss.startX = newX;
                    draggedBoss.startY = newY;
                    gameCanvas.repaint();
                }else if(isDraggingBossWaypoint && activeDraggedBossWaypointIndex >= 0 && selectedBoss != null){
                    BossPhase ap = selectedBoss.phases.get(selectedBoss.currentPhaseIndex);
                    int rawX = gamePoint.x - dragOffsetX;
                    int rawTopLeftY = gamePoint.y - dragOffsetY;
                    int newX = freePlace ? rawX : Math.round(rawX / (float) snapSize) * snapSize;
                    int newTopLeftY = freePlace ? rawTopLeftY : Math.round(rawTopLeftY / (float) snapSize) * snapSize;
                    int newY = newTopLeftY + selectedBoss.height;

                    ap.pathX.set(activeDraggedBossWaypointIndex, newX);
                    ap.pathY.set(activeDraggedBossWaypointIndex, newY);
                    gameCanvas.repaint();
                    return;
                } 
            }

            @Override 
            public void mouseMoved(MouseEvent e){
                Point gamePoint = getTransformedGamePoint(e);
                int snapSize = gameCanvas.getTileSize();

                currentHoverResizeMode = ResizeMode.NONE;
                Object target= propertyEditingObject != null ? propertyEditingObject : (selectedObject != null ? selectedObject : (selectedEnemy != null ? selectedEnemy : (selectedItem != null ? selectedItem : selectedBoss)));
                if(target != null){
                    int tX = 0, tY = 0, tW = 0, tH = 0;
                    if(target instanceof GameObject){
                        GameObject o = (GameObject) target;
                        tX = o.x; tY = o.y - o.height; tW = o.width; tH = o.height;
                    }else if(target instanceof Enemy){
                        Enemy en = (Enemy) target;
                        tX = en.x; tY = en.y - en.height; tW = en.width; tH = en.height;
                    }else if(target instanceof Item){
                        Item it = (Item) target;
                        tX = it.x; tY = it.y - it.height; tW = it.width; tH = it.height;
                    }else if(target instanceof Boss){
                        Boss bs = (Boss) target;
                        tX = bs.x; tY = bs.y - bs.height; tW = bs.width; tH = bs.height;
                    }

                    int handleThresh = 6;
                    Rectangle bounds = new Rectangle(tX + 1, tY - 1, tW + 2, tH + 2);
                    Rectangle inner = new Rectangle(tX + handleThresh, tY + handleThresh, Math.max(1, tW - handleThresh * 2), Math.max(1, tH - handleThresh * 2));

                    if(bounds.contains(gamePoint) && !inner.contains(gamePoint)){
                        boolean isLeft = Math.abs(gamePoint.x - tX) <= handleThresh;
                        boolean isRight = Math.abs(gamePoint.x - (tX + tW)) <= handleThresh;
                        boolean isTop = Math.abs(gamePoint.y - tY) <= handleThresh;
                        boolean isBottom = Math.abs(gamePoint.y - (tY + tH)) <= handleThresh;

                        if (isTop && isLeft) currentHoverResizeMode = ResizeMode.TOP_LEFT;
                        else if (isTop && isRight) currentHoverResizeMode = ResizeMode.TOP_RIGHT;
                        else if (isBottom && isLeft) currentHoverResizeMode = ResizeMode.BOTTOM_LEFT;
                        else if (isBottom && isRight) currentHoverResizeMode = ResizeMode.BOTTOM_RIGHT;
                        else if (isLeft) currentHoverResizeMode = ResizeMode.LEFT;
                        else if (isRight) currentHoverResizeMode = ResizeMode.RIGHT;
                        else if (isTop) currentHoverResizeMode = ResizeMode.TOP;
                        else if (isBottom) currentHoverResizeMode = ResizeMode.BOTTOM;
                    }
                }
                if (currentHoverResizeMode != ResizeMode.NONE) {
                    switch (currentHoverResizeMode) {
                        
                        case TOP: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.N_RESIZE_CURSOR)); break;
                        case LEFT: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.W_RESIZE_CURSOR)); break;
                        case RIGHT: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)); break;
                        case BOTTOM: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR)); break;
                        case TOP_LEFT: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.NW_RESIZE_CURSOR)); break;
                        case TOP_RIGHT: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.NE_RESIZE_CURSOR)); break;
                        case BOTTOM_LEFT: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.SW_RESIZE_CURSOR)); break;
                        case BOTTOM_RIGHT: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR)); break;
                        default: gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR)); break;
                    }
                } else {
                    gameCanvas.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                }

                if(selectedObject != null && currentPathClickMode != PathClickMode.NONE){
                    pathHoverPoint = new Point(gamePoint.x, gamePoint.y);
                }else{
                    pathHoverPoint = null;
                }

                if(bottomLeftCorner != null){
                    currentHoverPoint = new Point(gamePoint.x, gamePoint.y);
                    int realWidth, realHeight;
                    if(!freePlace){
                        int cellX = Math.floorDiv(gamePoint.x, snapSize);
                        int cellY = Math.floorDiv(gamePoint.y, snapSize);
                        
                        boolean leftOfStart = (cellX * snapSize) < bottomLeftCorner.x;
                        boolean aboveStart = (cellY * snapSize) < (bottomLeftCorner.y - snapSize);

                        int targetMinX = leftOfStart ? (cellX * snapSize) : bottomLeftCorner.x;
                        int targetMaxX = leftOfStart ? bottomLeftCorner.x : ((cellX + 1) * snapSize);
                        
                        int targetMinY = aboveStart ? (cellY * snapSize) : (bottomLeftCorner.y - snapSize);
                        int targetMaxY = aboveStart ? bottomLeftCorner.y : ((cellY + 1) * snapSize);

                        realWidth = Math.max(snapSize, targetMaxX - targetMinX);
                        realHeight = Math.max(snapSize, targetMaxY - targetMinY);
                    } else {
                        realWidth = Math.abs(gamePoint.x - bottomLeftCorner.x);
                        realHeight = Math.abs(gamePoint.y - bottomLeftCorner.y);
                    }
                    lblWidth.setText("Width Status: " + (realWidth == 0 ? snapSize : realWidth));
                    lblHeight.setText("Height Status: " + (realHeight == 0 ? snapSize : realHeight));
                }
                gameCanvas.repaint();
            }
        });
    }

    //export
    private void openExportDialog(){
        JDialog exportDialog = new JDialog(this, "Export Level", true);
        exportDialog.setLayout(new FlowLayout());
        JButton btnPlainText = new JButton("Plaintext");
        JButton btnFile = new JButton("Export as file");

        btnPlainText.addActionListener(e -> {
            exportDialog.dispose();
            String json = generateExportJson();

            JDialog textDialog = new JDialog(this, "Export Plaintext", true);
            textDialog.setLayout(new BorderLayout());
            textDialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            JTextArea textArea = new JTextArea(json, 20, 50);
            textArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(textArea);

            JButton btnCopy = new JButton("Copy to Clipboard");
            btnCopy.addActionListener(ce -> {
                java.awt.datatransfer.StringSelection selection = new java.awt.datatransfer.StringSelection(json);
                java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
                JOptionPane.showMessageDialog(textDialog, "Copied to clipboard", "Success", JOptionPane.INFORMATION_MESSAGE);
            });
            JPanel bottomPanel = new JPanel();
            bottomPanel.add(btnCopy);

            textDialog.add(scrollPane, BorderLayout.CENTER);
            textDialog.add(bottomPanel, BorderLayout.SOUTH);
            textDialog.pack();
            textDialog.setLocationRelativeTo(this);
            textDialog.setVisible(true);
        });

        btnFile.addActionListener(e -> {
            exportDialog.dispose();
            String json = generateExportJson();
            JFileChooser fileChooser = new JFileChooser();
            if(fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION){
                java.io.File file = fileChooser.getSelectedFile();
                try(java.io.FileWriter writer = new java.io.FileWriter(file)){
                    writer.write(json);
                    JOptionPane.showMessageDialog(this, "Level  exported successfully to " + file.getAbsolutePath());
                }catch (IOException ex){
                    JOptionPane.showMessageDialog(this, "Error saving file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        exportDialog.add(btnPlainText);
        exportDialog.add(btnFile);
        exportDialog.pack();
        exportDialog.setLocationRelativeTo(this);
        exportDialog.setVisible(true);
    }

    //import
    private void openImportDialog(){
        JDialog importDialog = new JDialog(this, "Import Level", true);
        importDialog.setLayout(new FlowLayout());
        JButton btnPaste = new JButton("Paste PlainText");
        JButton btnFile = new JButton("Choose File");

        btnPaste.addActionListener(e -> {
            importDialog.dispose();
            JTextArea textArea = new JTextArea(15, 40);
            int result = JOptionPane.showConfirmDialog(this, new JScrollPane(textArea), "Paste Export Plaintext", JOptionPane.OK_CANCEL_OPTION);
            if(result == JOptionPane.OK_OPTION){
                processImportJson(textArea.getText());
            }
        });

        btnFile.addActionListener(e -> {
            importDialog.dispose();
            JFileChooser fileChooser = new JFileChooser();
            if(fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION){
                java.io.File file = fileChooser.getSelectedFile();
                try{
                    String content = new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                    processImportJson(content);
                }catch (IOException ex){
                    JOptionPane.showMessageDialog(this, "Error reading file: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        importDialog.add(btnPaste);
        importDialog.add(btnFile);
        importDialog.pack();
        importDialog.setLocationRelativeTo(this);
        importDialog.setVisible(true);
    }

    private Item createItemFromTemplate(String templateName, Item.ItemType type, int x, int y, int mapID){
        for(ItemRegistry reg : ItemRegistry.values()){
            Item temp = reg.create(x, y, mapID);
            if(temp.name.equalsIgnoreCase(templateName) && temp.type == type){
                return temp;
            }
        }

        java.io.File file = new java.io.File("src/savedObjects.json");
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null){
                    sb.append(line);
                }
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")){
                    content = content.substring(1, content.length() - 1).trim();
                }
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        String jsonBlock = "{" + p.replace("{", "").replace("}", "") + "}";
                        if(jsonBlock.contains("\"kind\":\"item\"") && jsonBlock.contains("\"name\":\"" + templateName + "\"") && jsonBlock.contains("\"type\":\"" + type.name() + "\"")){
                            int width = 32, height = 32;
                            String effectsStr = "";
                            Color color = Color.YELLOW;
                            boolean reverse = false;
                            boolean moveWithPlayer = false;
                            boolean isProjectile = false;
                            double throwSpeed  = 10.0;
                            double projectileGravity = 0.5;
                            ArrayList<Integer> relX = new ArrayList<>();
                            ArrayList<Integer> relY = new ArrayList<>();
                            ArrayList<Double> spd = new ArrayList<>();
                            ArrayList<Boolean> isSpd = new ArrayList<>();

                            String[] props = jsonBlock.replace("{","").replace("}","").split(",(?![^\\[]*\\])(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
                            for(String prop : props){
                                int colon = prop.indexOf(":");
                                if(colon == -1) continue;
                                String k = prop.substring(0, colon).replace("\"", "").trim();
                                String v = prop.substring(colon + 1).replace("\"", "").trim();
                                switch(k){
                                    case "width": width = Integer.parseInt(v); break;
                                    case "height": height = Integer.parseInt(v); break;
                                    case "effects": effectsStr = v.replace("\"", "").trim(); break;
                                    case "colorRGB": color = new Color(Integer.parseInt(v)); break;
                                    case "reverseDirection": reverse = Boolean.parseBoolean(v); break;
                                    case "moveWithPlayer": moveWithPlayer = Boolean.parseBoolean(v); break;
                                    case "isProjectile": isProjectile = Boolean.parseBoolean(v); break;
                                    case "throwSpeed": throwSpeed = Double.parseDouble(v); break;
                                    case "projectileGravity": projectileGravity = Double.parseDouble(v); break;
                                    case "attackX":
                                        if(!v.isEmpty() && !v.equals("[]")) for(String s : v.replace("[","").replace("]","").split(",")) if(!s.trim().isEmpty()) relX.add(Integer.parseInt(s.trim()));
                                        break;
                                    case "attackY":
                                        if(!v.isEmpty() && !v.equals("[]")) for(String s : v.replace("[","").replace("]","").split(",")) if(!s.trim().isEmpty()) relY.add(Integer.parseInt(s.trim()));
                                        break;
                                    case "speed":
                                        if(!v.isEmpty() && !v.equals("[]")) for(String s : v.replace("[","").replace("]","").split(",")) if(!s.trim().isEmpty()) spd.add(Double.parseDouble(s.trim()));
                                        break;
                                    case "isSpeed":
                                        if(!v.isEmpty() && !v.equals("[]")) for(String s : v.replace("[","").replace("]","").split(",")) if(!s.trim().isEmpty()) isSpd.add(Boolean.parseBoolean(s.trim()));
                                        break;
                                }
                            }
                            ArrayList<Integer> absAttackX = new ArrayList<>();
                            ArrayList<Integer> absAttackY = new ArrayList<>();
                            for(int i = 0; i < relX.size(); i++){
                                absAttackX.add(x + relX.get(i));
                                absAttackY.add(y + relY.get(i));
                            }
                            java.util.Map<ItemRegistry.Effect, Double> effectMap = parseEffects(effectsStr);
                            Item created = new Item(templateName, type, color, x, y, width, height, mapID, effectMap, reverse, moveWithPlayer, absAttackX, absAttackY, spd, isSpd);
                            created.isProjectile = isProjectile;
                            created.throwSpeed = throwSpeed;
                            created.projectileGravity = projectileGravity;
                            return created;
                        }
                    }
                }
            }catch(Exception ex){}
        }
        return new Item(templateName, type, Color.YELLOW, x, y, 32, 32, mapID, new java.util.LinkedHashMap<ItemRegistry.Effect, Double>(), false, false, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    //clearing points
    public void clearSelectionPoints() {
        this.bottomLeftCorner = null;
        this.selectedObject = null;
        this.selectedEnemy = null;
        this.selectedItem = null;
        if (this.btnDelete != null) this.btnDelete.setEnabled(false);
        if (this.gameCanvas != null) this.gameCanvas.repaint();
    }
    
    public void restoreGameView(){
        if(windowLayoutSwitcher != null && mainContentCardContainer != null){
            btnPlay.setEnabled(true);
            btnExit.setEnabled(false);
            btnSave.setEnabled(true);
            btnLoad.setEnabled(true);
            btnFreePlace.setEnabled(true);
            btnNew.setEnabled(true);
            windowLayoutSwitcher.show(mainContentCardContainer, "GAME_CANVAS");
            gameCanvas.requestFocusInWindow();
        }
    }
    
    //editing objects
    private void showPropertyConfigDialog(GameObject obj){
        this.propertyEditingObject = obj;
        this.isEditingTriggeredPath = false;
        JDialog propDialog = new JDialog(this, "Configure Object Path & Properties", false);
        propDialog.setLayout(new BorderLayout());
        propDialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        
        JPanel formPanel = new JPanel(new GridLayout(0, 2, 10, 10));

        final boolean[] editingTriggeredPath = {false};

        JCheckBox chkIsTriggered = new JCheckBox("Edit trigggered Path", editingTriggeredPath[0]);
        formPanel.add(new JLabel("Path Mode:"));
        formPanel.add(chkIsTriggered);

        formPanel.add(new JLabel("Triggered By Channel ID:"));
        JTextField txtTriggeredBy = new JTextField(String.valueOf(obj.triggeredBy));
        formPanel.add(txtTriggeredBy);

        formPanel.add(new JLabel("Activates Channel ID:"));
        JTextField txtActivatesChannel = new JTextField(String.valueOf(obj.activatesChannel));
        txtActivatesChannel.setEnabled(obj.type == GameObject.Type.trigger || obj.type == GameObject.Type.teleporter);
        formPanel.add(txtActivatesChannel);

        formPanel.add(new JLabel("Triggered Start X:"));
        JTextField txtTriggeredX = new JTextField(String.valueOf(obj.triggeredX));
        formPanel.add(txtTriggeredX);

        formPanel.add(new JLabel("Triggered Start Y:"));
        JTextField txtTriggeredY = new JTextField(String.valueOf(obj.triggeredY));
        formPanel.add(txtTriggeredY);

        dialogSegmentDropdown = new JComboBox<>();
        formPanel.add(new JLabel("Target Segment:"));
        formPanel.add(dialogSegmentDropdown);

        dialogTxtX = new JTextField();
        dialogTxtY = new JTextField();
        dialogTxtSpeedVal = new JTextField();
        dialogCmbSpeedorTime = new JComboBox<>(new String[]{"Speed (pixels/frame)", "Time (frames)"});
    
        formPanel.add(new JLabel("Waypoint X;"));
        formPanel.add(dialogTxtX);
        formPanel.add(new JLabel("Waypoint Y:"));
        formPanel.add(dialogTxtY);
        formPanel.add(new JLabel("Speed / Time Value:"));
        formPanel.add(dialogTxtSpeedVal);
        formPanel.add(new JLabel("Value Type:"));
        formPanel.add(dialogCmbSpeedorTime);

        formPanel.add(new JLabel("Movement Activation Condition:"));
        JButton btnCycleMoveCondition = new JButton(obj.move.name().toUpperCase());
        btnCycleMoveCondition.addActionListener(e -> {
            if(obj.move == GameObject.movement.never){
                obj.move = GameObject.movement.always;
            }else if(obj.move == GameObject.movement.always){
                obj.move = GameObject.movement.touch;
            }else if(obj.move == GameObject.movement.touch){
                obj.move = GameObject.movement.trigger;
            }else{
                obj.move = GameObject.movement.never;
            }
            btnCycleMoveCondition.setText(obj.move.name().toUpperCase());
        });
        formPanel.add(btnCycleMoveCondition);

        formPanel.add(new JLabel("Waypoint Return Style:"));
        JToggleButton btnReturnStyle = new JToggleButton(obj.returnReverse ? "Reverse Through Waypoints" : "Direct Return to Start", obj.returnReverse);
        btnReturnStyle.addActionListener(e -> {
            obj.returnReverse = btnReturnStyle.isSelected();
            btnReturnStyle.setText(obj.returnReverse ? "Reverse Through Waypoints" : "Direct Return to Start");
        });
        formPanel.add(btnReturnStyle);

        JButton btnAddPoint = new JButton("Add new Waypoint");
        JButton btnRemovePoint = new JButton("Remove current Waypoint");
        formPanel.add(btnAddPoint);
        formPanel.add(btnRemovePoint);

        Runnable[] refreshDropdowns = new Runnable[1];
        refreshDropdowns[0] = () -> {
            dialogSegmentDropdown.removeAllItems();
            boolean triggered = editingTriggeredPath[0];
            ArrayList<Integer> px = triggered ? obj.triggeredPathX : obj.pathX;

            for(int i = 0; i < px.size(); i++){
                int fromIdx = i;
                dialogSegmentDropdown.addItem("Segment " + (fromIdx + 1) + " (Point " + (i + 1) + ")");
            }
            if(px.isEmpty()){
                dialogSegmentDropdown.addItem("No Waypoints (Click Canvas to Add)");
            }
        };
        Runnable loadSelectedSegmentData = () -> {
            boolean triggered = editingTriggeredPath[0];
            ArrayList<Integer> px = triggered ? obj.triggeredPathX : obj.pathX;
            ArrayList<Integer> py = triggered ? obj.triggeredPathY : obj.pathY;
            ArrayList<Double> pSpd = triggered ? obj.triggeredPathSpeed : obj.pathSpeed;
            ArrayList<Boolean> pIsSpd = triggered ? obj.triggeredPathSpeedIsSpeed : obj.pathSpeedIsSpeed;

            int idx = dialogSegmentDropdown.getSelectedIndex();
            if(idx >= 0 && idx < px.size()){
                dialogTxtX.setText(String.valueOf(px.get(idx)));
                dialogTxtY.setText(String.valueOf(py.get(idx)));
                dialogTxtSpeedVal.setText(String.valueOf(idx < pSpd.size() ? pSpd.get(idx) : 2.0));
                boolean isSpeed = idx < pIsSpd.size() ? pIsSpd.get(idx) : true;
                dialogCmbSpeedorTime.setSelectedIndex(isSpeed ? 0 : 1);
                dialogTxtX.setEnabled(true);
                dialogTxtY.setEnabled(true);
                dialogTxtSpeedVal.setEnabled(true);
                dialogCmbSpeedorTime.setEnabled(true);
            }else{
                dialogTxtX.setText("");
                dialogTxtY.setText("");
                dialogTxtSpeedVal.setText("");
                dialogTxtY.setEnabled(false);
                dialogTxtY.setEnabled(false);
                dialogTxtSpeedVal.setEnabled(false);
                dialogCmbSpeedorTime.setEnabled(false);
            }
        };

        chkIsTriggered.addActionListener(e -> {
            editingTriggeredPath[0] = chkIsTriggered.isSelected();
            isEditingTriggeredPath = editingTriggeredPath[0];
            refreshDropdowns[0].run();
            loadSelectedSegmentData.run();
            gameCanvas.repaint();
        });

        dialogSegmentDropdown.addActionListener(e -> {
            if(dialogSegmentDropdown.getItemCount() > 0 && dialogSegmentDropdown.getSelectedIndex() != -1){
                selectedWaypointIndex = dialogSegmentDropdown.getSelectedIndex();
                loadSelectedSegmentData.run();
                gameCanvas.repaint();
            }
        });

        formPanel.add(new JLabel("Visible / Tangible When Triggered:"));
        JToggleButton btnToggleDisplay = new JToggleButton(obj.triggeredDisplay ? "TRUE (Stay Visible)" : "FALSE (Disappear / Intangible)", obj.triggeredDisplay);
        btnToggleDisplay.addActionListener(e -> {
            obj.triggeredDisplay = btnToggleDisplay.isSelected();
            btnToggleDisplay.setText(obj.triggeredDisplay ? "TRUE (Stay Visible)": "FALSE (Disappear / Intangible)");
        });
        formPanel.add(btnToggleDisplay);

        btnAddPoint.addActionListener(e -> {
            boolean triggered = editingTriggeredPath[0];
            ArrayList<Integer> px = triggered ? obj.triggeredPathX : obj.pathX;
            ArrayList<Integer> py = triggered ? obj.triggeredPathY : obj.pathY;
            ArrayList<Double> pSpd = triggered ? obj.triggeredPathSpeed : obj.pathSpeed;
            ArrayList<Boolean> pIsSpd = triggered ? obj.triggeredPathSpeedIsSpeed : obj.pathSpeedIsSpeed;

            int defaultX = px.isEmpty() ? obj.x + 100 : px.get(px.size() - 1) + 50;
            int defaultY = px.isEmpty() ? obj.y : px.get(px.size() - 1);

            px.add(defaultX);
            py.add(defaultY);
            pSpd.add(2.0);
            pIsSpd.add(true);

            refreshDropdowns[0].run();
            dialogSegmentDropdown.setSelectedIndex(px.size() - 1);
            selectedWaypointIndex = px.size() - 1;
            gameCanvas.repaint();
        });

        btnRemovePoint.addActionListener(e -> {
            boolean triggered = editingTriggeredPath[0];
            ArrayList<Integer> px = triggered ? obj.triggeredPathX : obj.pathX;
            ArrayList<Integer> py = triggered ? obj.triggeredPathY : obj.pathY;
            ArrayList<Double> pSpd = triggered ? obj.triggeredPathSpeed : obj.pathSpeed;
            ArrayList<Boolean> pIsSpd = triggered ? obj.triggeredPathSpeedIsSpeed : obj.pathSpeedIsSpeed;

            int idx = dialogSegmentDropdown.getSelectedIndex();
            if(idx >= 0 && idx < px.size()){
                px.remove(idx);
                py.remove(idx);
                if(idx < pSpd.size()) pSpd.remove(idx);
                if(idx < pIsSpd.size()) pIsSpd.remove(idx);

                refreshDropdowns[0].run();
                if(dialogSegmentDropdown.getItemCount() > 0) dialogSegmentDropdown.setSelectedIndex(Math.max(0, idx - 1));
                gameCanvas.repaint();
            }
        });

        refreshDropdowns[0].run();
        if(dialogSegmentDropdown.getItemCount() > 0) dialogSegmentDropdown.setSelectedIndex(0);

        JButton btnConfirm = new JButton("Confirm & Save Changes");
        btnConfirm.addActionListener(e -> {
            try{
                saveStateForUndo();
                obj.triggeredBy = Integer.parseInt(txtTriggeredBy.getText().trim());
                if (obj.type == GameObject.Type.trigger) {
                    obj.activatesChannel = Integer.parseInt(txtActivatesChannel.getText().trim());
                }
                obj.triggeredX = Integer.parseInt(txtTriggeredX.getText().trim());
                obj.triggeredY = Integer.parseInt(txtTriggeredY.getText().trim());

                int idx = dialogSegmentDropdown.getSelectedIndex();
                boolean triggered = editingTriggeredPath[0];
                // obj.isTriggered = triggered;

                ArrayList<Integer> px = triggered ? obj.triggeredPathX : obj.pathX;
                ArrayList<Integer> py = triggered ? obj.triggeredPathY : obj.pathY;
                ArrayList<Double> pSpd = triggered ? obj.triggeredPathSpeed : obj.pathSpeed;
                ArrayList<Boolean> pIsSpd = triggered ? obj.triggeredPathSpeedIsSpeed : obj.pathSpeedIsSpeed;

                if(idx >= 0 && idx < px.size() && !dialogTxtX.getText().isEmpty()){
                    px.set(idx, Integer.parseInt(dialogTxtX.getText().trim()));
                    py.set(idx, Integer.parseInt(dialogTxtY.getText().trim()));

                    while(pSpd.size() <= idx) pSpd.add(2.0);
                    while(pIsSpd.size() <= idx) pIsSpd.add(true);

                    pSpd.set(idx, Double.parseDouble(dialogTxtSpeedVal.getText().trim()));
                    pIsSpd.set(idx, dialogCmbSpeedorTime.getSelectedIndex() == 0);
                }
                selectedWaypointIndex = -1;
                propDialog.dispose();
                selectedObject = null;
                this.propertyEditingObject = null;
                btnEditProperties.setEnabled(false);
                btnDelete.setEnabled(false);
                gameCanvas.repaint();
            }catch (NumberFormatException ex){
                JOptionPane.showMessageDialog(propDialog, "Please enter valid numerical values.");
            }
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.add(btnConfirm);
        propDialog.add(formPanel, BorderLayout.CENTER);
        propDialog.add(bottomPanel, BorderLayout.SOUTH);
        propDialog.pack();
        propDialog.setLocationRelativeTo(this);
        propDialog.setVisible(true);
    }

    //editing enemies
    private void showEnemyConfigDialog(Enemy enemy){
        this.propertyEditingEnemy = enemy;
        
        enemyProperty = new JDialog(this, "Configure Enemy Properties", false);
        enemyProperty.setLayout(new BorderLayout());
        enemyProperty.getRootPane().setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel formPanel = new JPanel(new GridLayout(10, 2, 10, 10));

        formPanel.add(new JLabel("Speed"));
        double initialSpeed = enemy.baseSpeed;
        if(enemy instanceof FlyingEnemy){
            initialSpeed = ((FlyingEnemy) enemy).getXSpeed();
        }
        txtSpeed = new JTextField(String.valueOf(initialSpeed));
        formPanel.add(txtSpeed);

        formPanel.add(new JLabel("Size (width): "));
        txtWidth = new JTextField(String.valueOf(enemy.width));
        formPanel.add(txtWidth);

        formPanel.add(new JLabel("Size (height)"));
        txtHeight = new JTextField(String.valueOf(enemy.height));
        formPanel.add(txtHeight);

        formPanel.add(new JLabel("Max Health:"));
        JTextField txtMaxHealth = new JTextField(String.valueOf(enemy.maxHealth));
        formPanel.add(txtMaxHealth);

        formPanel.add(new JLabel("Regeneration:"));
        JTextField txtRegen = new JTextField(String.valueOf(enemy.regeneration));
        formPanel.add(txtRegen);

        formPanel.add(new JLabel("Enable Pathfinding:"));
        JCheckBox chkPathfinding = new JCheckBox("", enemy.hasPathfinding);
        formPanel.add(chkPathfinding);

        String[] choices = EnemyRegistry.getDisplayChoices();
        enemyTypeDropdown = new JComboBox<>(choices);

        for(EnemyRegistry reg : EnemyRegistry.values()){
            if(reg.name().equalsIgnoreCase(enemy.type)){
                enemyTypeDropdown.setSelectedItem(reg.getDisplayName());
                break;
            }
        }
        formPanel.add(new JLabel("Enemy Type"));
        formPanel.add(enemyTypeDropdown);

        JTextField txtDamage = new JTextField(propertyEditingEnemy != null ? String.valueOf(propertyEditingEnemy.damage) : "10", 10);
        formPanel.add(new JLabel("Damage:"));
        formPanel.add(txtDamage);

        JPanel flyingFieldsPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        flyingFieldsPanel.setBorder(BorderFactory.createTitledBorder("Flying Properties"));

        flyingFieldsPanel.add(new JLabel("X Range:"));
        JTextField txtXRange = new JTextField(enemy instanceof FlyingEnemy ? String.valueOf(((FlyingEnemy)enemy).getXRange()) : "64.0");
        flyingFieldsPanel.add(txtXRange);

        flyingFieldsPanel.add(new JLabel("Y Range:"));
        JTextField txtYRange = new JTextField(enemy instanceof FlyingEnemy ? String.valueOf(((FlyingEnemy)enemy).getYRange()) : "32.0");
        flyingFieldsPanel.add(txtYRange);

        JPanel conditionalPanelFlying = new JPanel(new BorderLayout());
        conditionalPanelFlying.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        conditionalPanelFlying.add(flyingFieldsPanel, BorderLayout.CENTER);

        conditionalPanelFlying.setVisible(enemy instanceof FlyingEnemy);

        enemyTypeDropdown.addActionListener(e -> {
            String selectedDisplayName = (String) enemyTypeDropdown.getSelectedItem();
            EnemyRegistry reg = EnemyRegistry.fromDisplayName(selectedDisplayName);
            boolean isFlying = (reg == EnemyRegistry.FLYING);
            conditionalPanelFlying.setVisible(isFlying);
            enemyProperty.pack();
        });
        
        JPanel jumpingFieldsPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        jumpingFieldsPanel.setBorder(BorderFactory.createTitledBorder("Jumping Properties"));

        jumpingFieldsPanel.add(new JLabel("Jump height:"));
        JTextField txtJumpHeight = new JTextField(enemy instanceof JumpingEnemy ? String.valueOf(((JumpingEnemy)enemy).getJumpHeight()) : "-15.5");
        jumpingFieldsPanel.add(txtJumpHeight);

        jumpingFieldsPanel.add(new JLabel("Min Jump Interval"));
        JTextField txtIntervalMin = new JTextField(enemy instanceof JumpingEnemy ? String.valueOf(((JumpingEnemy)enemy).getIntervalMin()) : "60");
        jumpingFieldsPanel.add(txtIntervalMin);

        jumpingFieldsPanel.add(new JLabel("Max Jump Interval"));
        JTextField txtIntervalMax = new JTextField(enemy instanceof JumpingEnemy ? String.valueOf(((JumpingEnemy)enemy).getIntervalMax()) : "180");
        jumpingFieldsPanel.add(txtIntervalMax);

        JPanel conditionalPanelJumping = new JPanel(new BorderLayout());
        conditionalPanelJumping.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        conditionalPanelJumping.add(jumpingFieldsPanel, BorderLayout.CENTER);

        conditionalPanelJumping.setVisible(enemy instanceof JumpingEnemy);

        enemyTypeDropdown.addActionListener(e -> {
            String selectedDisplayName = (String) enemyTypeDropdown.getSelectedItem();
            EnemyRegistry reg = EnemyRegistry.fromDisplayName(selectedDisplayName);
            boolean jumpingEnemy = (reg == EnemyRegistry.JUMPING);
            conditionalPanelJumping.setVisible(jumpingEnemy);
            enemyProperty.pack();
        });

        JPanel contentWrapper = new JPanel();
        contentWrapper.setLayout(new BoxLayout(contentWrapper, BoxLayout.Y_AXIS));
        contentWrapper.add(formPanel);
        contentWrapper.add(conditionalPanelFlying);
        contentWrapper.add(conditionalPanelJumping);

        JButton btnSaveEnemyTemplate = new JButton("Save as Template");
        btnSaveEnemyTemplate.addActionListener(e ->{
            String tName = JOptionPane.showInputDialog(enemyProperty, "Enter Enemy Template Name:");
            if(tName != null && !tName.trim().isEmpty()){
                saveEnemyTemplateManual(tName.trim(), enemy, "src/savedObjects.json");
                if(activeEnemyBrush != null && activeEnemyBrush.name().equalsIgnoreCase(enemy.type)){
                    cmbEnemyTemplate.addItem(tName.trim());
                }
                JOptionPane.showMessageDialog(enemyProperty, "Enemy template saved!");
            }
        });
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        bottomPanel.add(btnSaveEnemyTemplate);

        JButton confirm = new JButton("Confirm");
        confirm.addActionListener(e -> {
            double newDamage = (propertyEditingEnemy != null) ? propertyEditingEnemy.damage : 10;
            try{
                saveStateForUndo();
                double newVelX = Double.parseDouble(txtSpeed.getText().trim());
                int newWidth = Integer.parseInt(txtWidth.getText().trim());
                int newHeight = Integer.parseInt(txtHeight.getText().trim());
                double newMaxHealth = Double.parseDouble(txtMaxHealth.getText().trim());
                double newRegen = Double.parseDouble(txtRegen.getText().trim());
                boolean newPathfinding = chkPathfinding.isSelected();
                newDamage = Double.parseDouble(txtDamage.getText().trim());

                String selectedDisplayName = (String) enemyTypeDropdown.getSelectedItem();
                EnemyRegistry selectedRegistry = EnemyRegistry.fromDisplayName(selectedDisplayName);

                ArrayList<Enemy> enemiesList = gameCanvas.getMovement().getEnemies();
                int index = enemiesList.indexOf(propertyEditingEnemy);
                if(selectedRegistry != null && index != -1){
                    Enemy updatedEnemy = selectedRegistry.create(
                        propertyEditingEnemy.x,
                        propertyEditingEnemy.y,
                        newWidth,
                        newHeight,
                        propertyEditingEnemy.mapID,
                        newVelX
                    );
                    if(updatedEnemy != null){
                        updatedEnemy.hasPathfinding = newPathfinding;
                        updatedEnemy.maxHealth = newMaxHealth;
                        updatedEnemy.currentHealth = newMaxHealth;
                        updatedEnemy.regeneration = newRegen;
                        updatedEnemy.damage = newDamage;

                        if(updatedEnemy instanceof FlyingEnemy && conditionalPanelFlying.isVisible()){
                            try{
                                ((FlyingEnemy)updatedEnemy).setXRange(Double.parseDouble(txtXRange.getText().trim()));
                                ((FlyingEnemy)updatedEnemy).setYRange(Double.parseDouble(txtYRange.getText().trim()));
                            }catch (NumberFormatException ex){}
                        }
                        if(updatedEnemy instanceof JumpingEnemy && conditionalPanelJumping.isVisible()){
                            try{
                                ((JumpingEnemy)updatedEnemy).setJumpHeight(Double.parseDouble(txtJumpHeight.getText().trim()));
                                ((JumpingEnemy)updatedEnemy).setIntervalMax(Integer.parseInt(txtIntervalMax.getText().trim()));
                                ((JumpingEnemy)updatedEnemy).setIntervalMin(Integer.parseInt(txtIntervalMin.getText().trim()));
                            }catch(NumberFormatException ex){}
                        }
                        enemiesList.set(index, updatedEnemy);
                        selectedEnemy = updatedEnemy;
                    }
                }else if(propertyEditingEnemy != null){
                    propertyEditingEnemy.baseSpeed = newVelX;
                    propertyEditingEnemy.velX = newVelX;
                    propertyEditingEnemy.width = newWidth;
                    propertyEditingEnemy.height = newHeight;
                    propertyEditingEnemy.hasPathfinding = newPathfinding;
                    propertyEditingEnemy.maxHealth = newMaxHealth;
                    propertyEditingEnemy.currentHealth = newMaxHealth;
                    propertyEditingEnemy.regeneration = newRegen;
                    propertyEditingEnemy.damage = newDamage;
                    if(propertyEditingEnemy instanceof FlyingEnemy && conditionalPanelFlying.isVisible()){
                        try{
                            ((FlyingEnemy)propertyEditingEnemy).setXRange(Double.parseDouble(txtXRange.getText().trim()));
                            ((FlyingEnemy)propertyEditingEnemy).setYRange(Double.parseDouble(txtYRange.getText().trim()));
                        }catch (NumberFormatException ex){
                        }
                    }
                    if(propertyEditingEnemy instanceof JumpingEnemy && conditionalPanelJumping.isVisible()){
                        try{
                            ((JumpingEnemy)propertyEditingEnemy).setJumpHeight(Double.parseDouble(txtJumpHeight.getText().trim()));
                            ((JumpingEnemy)propertyEditingEnemy).setIntervalMax(Integer.parseInt(txtIntervalMax.getText().trim()));
                            ((JumpingEnemy)propertyEditingEnemy).setIntervalMin(Integer.parseInt(txtIntervalMin.getText().trim()));
                        }catch(NumberFormatException ex){}
                    }
                }

                selectedEnemy = null;
                this.propertyEditingEnemy = null;
                enemyProperty.dispose();
                btnDelete.setEnabled(false);
                btnEditProperties.setEnabled(false);
                gameCanvas.repaint();
            }catch (NumberFormatException ex){
                JOptionPane.showMessageDialog(enemyProperty, "Please verify all numerical text entries are clean integer values");
            }
        });
        
        bottomPanel.add(confirm);

        enemyProperty.add(contentWrapper, BorderLayout.CENTER);
        enemyProperty.add(bottomPanel, BorderLayout.SOUTH);

        enemyProperty.pack();
        enemyProperty.setLocationRelativeTo(this);
        enemyProperty.setVisible(true);
    }
    
    //editing items
    private void showItemConfigDialog(Item item){
        this.propertyEditingItem = item;
        JDialog itemDialog = new JDialog(this, "Configure Item Properties", false);
        itemDialog.setLayout(new BorderLayout());
        itemDialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel formPanel = new JPanel(new GridLayout(0, 2, 10, 10));

        formPanel.add(new JLabel("Item Name:"));
        JTextField txtName = new JTextField(item.name);
        formPanel.add(txtName);

        JTextField txtX = new JTextField(String.valueOf(item.x));
        formPanel.add(new JLabel("Position X:"));
        formPanel.add(txtX);

        formPanel.add(new JLabel("Position Y:"));
        JTextField txtY = new JTextField(String.valueOf(item.y));
        formPanel.add(txtY);

        formPanel.add(new JLabel("Width:"));
        JTextField txtWidth = new JTextField(String.valueOf(item.width));
        formPanel.add(txtWidth);

        formPanel.add(new JLabel("Height:"));
        JTextField txtHeight = new JTextField(String.valueOf(item.height));
        formPanel.add(txtHeight);

        formPanel.add(new JLabel("MapID:"));
        JTextField txtMapID = new JTextField(String.valueOf(item.mapID));
        formPanel.add(txtMapID);

        formPanel.add(new JLabel("Item Type:"));
        JComboBox<Item.ItemType> cmbType = new JComboBox<>(Item.ItemType.values());
        cmbType.setSelectedItem(item.type);
        formPanel.add(cmbType);

        formPanel.add(new JLabel("Color (RGB):"));
        JButton btnColor = new JButton("Choose Color");
        final Color[] chosenColor = {item.color};
        btnColor.setBackground(item.color);
        btnColor.addActionListener(ae -> {
            Color c = JColorChooser.showDialog(itemDialog, "Choose Item Color", chosenColor[0]);
            if(c != null){
                chosenColor[0] = c;
                btnColor.setBackground(c);
            }
        });
        formPanel.add(btnColor);

        JCheckBox chkMoveWithPlayer = new JCheckBox("Move With Player (Sword vs Projectile)", item.moveWithPlayer);
        formPanel.add(new JLabel("Movement Style:"));
        formPanel.add(chkMoveWithPlayer);


        JPanel effectsPanel = new JPanel(new BorderLayout(5, 5));
        effectsPanel.setBorder(BorderFactory.createTitledBorder("Item Effects Manager"));

        JPanel effectInputRow = new JPanel(new GridLayout(1, 4, 5, 0));
        //System.out
        JComboBox<ItemRegistry.Effect> cmbEffectType = new JComboBox<>(ItemRegistry.getEffects());
        JTextField txtEffectVal = new JTextField(5);
        JButton btnAddOrUpdateEffect = new JButton("Set Effect");
        JButton btnRemoveEffect = new JButton("Remove Selected");

        effectInputRow.add(cmbEffectType);
        effectInputRow.add(txtEffectVal);
        effectInputRow.add(btnAddOrUpdateEffect);
        effectInputRow.add(btnRemoveEffect);

        java.util.Map<ItemRegistry.Effect, Double> effectMap = new java.util.LinkedHashMap<>(item.effects  != null ? item.effects : new java.util.HashMap<>());

        DefaultListModel<String> effectListModel = new DefaultListModel<>();
        Runnable refreshEffectList = () -> {
            effectListModel.clear();
            for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : effectMap.entrySet()){
                effectListModel.addElement(entry.getKey().name() + " : " + entry.getValue());
            }
        };

        refreshEffectList.run();
        JList<String> lstEffects = new JList<>(effectListModel);
        JScrollPane effectScrollPane = new JScrollPane(lstEffects);
        effectScrollPane.setPreferredSize(new Dimension(200, 80));

        btnAddOrUpdateEffect.addActionListener(ae -> {
            ItemRegistry.Effect selectedType = (ItemRegistry.Effect) cmbEffectType.getSelectedItem();
            String val = txtEffectVal.getText().trim();
            if(!val.isEmpty()){
                try{
                    effectMap.put(selectedType, Double.parseDouble(val));
                    refreshEffectList.run();
                    txtEffectVal.setText("");
                }catch(NumberFormatException ex){
                    JOptionPane.showMessageDialog(itemDialog, "Please enter a valid numeric value.");
                }
            }else{
                JOptionPane.showMessageDialog(itemDialog, "Please enter a value for the effect.");
            }
        });

        btnRemoveEffect.addActionListener(ae -> {
            String selectedItemStr = lstEffects.getSelectedValue();
            if(selectedItemStr != null){
                String key = selectedItemStr.split(":")[0].trim();
                effectMap.remove(ItemRegistry.Effect.valueOf(key));
                refreshEffectList.run();
            }
        });

        lstEffects.addListSelectionListener(ae -> {
            if(!ae.getValueIsAdjusting()){
                String selectedItemStr = lstEffects.getSelectedValue();
                if(selectedItemStr != null){
                    String[] parts = selectedItemStr.split(":");
                    if(parts.length == 2){
                        cmbEffectType.setSelectedItem(parts[0].trim());
                        txtEffectVal.setText(parts[1].trim());
                    }
                }
            }
        });

        effectsPanel.add(effectInputRow, BorderLayout.NORTH);
        effectsPanel.add(effectScrollPane, BorderLayout.CENTER);


        JCheckBox chkIsProjectile = new JCheckBox("Use as Projectile");
        chkIsProjectile.setSelected(item.isProjectile);
        JTextField txtThrowSpeed = new JTextField(String.valueOf(item.throwSpeed), 5);
        JTextField txtGravity = new JTextField(String.valueOf(item.projectileGravity), 5);

        JPanel projectilePanel = new JPanel(new GridLayout(2, 2, 4, 4));
        projectilePanel.setBorder(BorderFactory.createTitledBorder("Projectile Physics"));
        projectilePanel.add(new JLabel("Throw Speed:"));
        projectilePanel.add(txtThrowSpeed);
        projectilePanel.add(new JLabel("Gravity:"));
        projectilePanel.add(txtGravity);

        JPanel waypointPanel = new JPanel(new GridLayout(0, 2, 4, 3));
        waypointPanel.setBorder(BorderFactory.createTitledBorder("Weapon Attack Waypoints"));

        itemSegmentDropdown = new JComboBox<>();
        waypointPanel.add(new JLabel("Attack waypoint:"));
        waypointPanel.add(itemSegmentDropdown);

        itemTxtWpX = new JTextField();
        itemTxtWpY = new JTextField();
        itemTxtSpeedVal = new JTextField();
        itemCmbSpeedOrTime = new JComboBox<>(new String[]{"Speed (pixels/frame)", "Time (frames)"});

        waypointPanel.add(new JLabel("Waypoint X:"));
        waypointPanel.add(itemTxtWpX);
        waypointPanel.add(new JLabel("Waypoint Y:"));
        waypointPanel.add(itemTxtWpY);
        waypointPanel.add(new JLabel("Segment Speed/Time:"));
        waypointPanel.add(itemTxtSpeedVal);
        waypointPanel.add(new JLabel("Value Type:"));
        waypointPanel.add(itemCmbSpeedOrTime);

        JButton btnAddWp = new JButton("Add Attack Waypoint");
        JButton btnRemWp = new JButton("Remove Waypoint");
        waypointPanel.add(btnAddWp);
        waypointPanel.add(btnRemWp);

        Runnable updateWaypointVisibility = () -> {
            boolean isWeapon = (cmbType.getSelectedItem().equals(Item.ItemType.WEAPON));
            waypointPanel.setVisible(isWeapon);
            itemDialog.pack();
            gameCanvas.repaint();
        };

        cmbType.addActionListener(e -> updateWaypointVisibility.run());

        Runnable refreshWpDropdown = () -> {
            itemSegmentDropdown.removeAllItems();
            for(int i = 0; i < item.attackX.size(); i++){
                itemSegmentDropdown.addItem("Attack Point " + (i + 1));
            }
            if(item.attackX.isEmpty()){
                itemSegmentDropdown.addItem("No attack Waypoints");
            }
        };

        Runnable loadWpData = () -> {
            int idx = itemSegmentDropdown.getSelectedIndex();
            if(idx >= 0 && idx < item.attackX.size()){
                itemTxtWpX.setText(String.valueOf(item.attackX.get(idx)));
                itemTxtWpY.setText(String.valueOf(item.attackY.get(idx)));
                double spd = (idx < item.speed.size()) ? item.speed.get(idx) : 2.0;
                boolean isSpd = (idx < item.isSpeed.size()) ? item.isSpeed.get(idx) : true;
                itemTxtSpeedVal.setText(String.valueOf(spd));
                itemCmbSpeedOrTime.setSelectedIndex(isSpd ? 0 : 1);
            }
        };

        btnAddWp.addActionListener(e -> {
            int defaultX = item.attackX.isEmpty() ? item.x + 40 : item.attackX.get(item.attackX.size() - 1) + 30;
            int defaultY = item.attackY.isEmpty() ? item.y : item.attackY.get(item.attackY.size() - 1);
            item.attackX.add(defaultX);
            item.attackY.add(defaultY);
            item.speed.add(2.0);
            item.isSpeed.add(true);
            refreshWpDropdown.run();
            itemSegmentDropdown.setSelectedIndex(item.attackX.size() - 1);
            gameCanvas.repaint();
        });

        btnRemWp.addActionListener(e -> {
            int idx = itemSegmentDropdown.getSelectedIndex();
            if(idx >= 0 && idx < item.attackX.size()){
                item.attackX.remove(idx);
                item.attackY.remove(idx);
                if(idx < item.speed.size()) item.speed.remove(idx);
                if(idx < item.isSpeed.size()) item.isSpeed.remove(idx);
                refreshWpDropdown.run();
                if(itemSegmentDropdown.getItemCount() > 0) itemSegmentDropdown.setSelectedIndex(Math.max(0, idx - 1));
                gameCanvas.repaint();
            }
        });

        JToggleButton btnReverseDirection = new JToggleButton("Reverse Direction on Face: " + (item.reverseDirection ? "ON" : "OFF"), item.reverseDirection);
        btnReverseDirection.addActionListener(e -> {
            item.reverseDirection = btnReverseDirection.isSelected();
            btnReverseDirection.setText("Reverse Direction on Face: " + (item.reverseDirection ? "ON" : "OFF"));
        });
        waypointPanel.add(new JLabel("Attack Facing Mode:"));
        waypointPanel.add(btnReverseDirection);


        itemSegmentDropdown.addActionListener(e -> {
            if(itemSegmentDropdown.getItemCount() > 0 && itemSegmentDropdown.getSelectedIndex() != -1){
                selectedItemWaypointIndex = itemSegmentDropdown.getSelectedIndex();
                loadWpData.run();
                gameCanvas.repaint();
            }
        });
        updateWaypointVisibility.run();
        refreshWpDropdown.run();
        if(itemSegmentDropdown.getItemCount() > 0) itemSegmentDropdown.setSelectedIndex(0);


        Runnable updateProjectileVisibility = () -> {
            boolean isProj = chkIsProjectile.isSelected();
            projectilePanel.setVisible(isProj);
            waypointPanel.setVisible(!isProj && cmbType.getSelectedItem().equals(Item.ItemType.WEAPON));
            itemDialog.pack();
        };
        chkIsProjectile.addActionListener(e -> updateProjectileVisibility.run());
        cmbType.addActionListener(e -> updateProjectileVisibility.run());
        updateProjectileVisibility.run();

        formPanel.add(chkIsProjectile);

        JPanel holdPanel = new JPanel();
        holdPanel.setLayout(new BoxLayout(holdPanel, BoxLayout.Y_AXIS));
        projectilePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        waypointPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        holdPanel.add(projectilePanel);
        holdPanel.add(Box.createVerticalStrut(4));
        holdPanel.add(waypointPanel);



        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(formPanel, BorderLayout.NORTH);
        centerPanel.add(effectsPanel, BorderLayout.CENTER);
        centerPanel.add(holdPanel, BorderLayout.SOUTH);

        JButton btnSaveTemplate = new JButton("Save as Template");
        btnSaveTemplate.addActionListener(e -> {
            try{
                item.name = txtName.getText().trim();
                item.width = Integer.parseInt(txtWidth.getText().trim());
                item.height = Integer.parseInt(txtHeight.getText().trim());
                item.type = (Item.ItemType) cmbType.getSelectedItem();
                item.color = chosenColor[0];
                item.effects = new java.util.LinkedHashMap<>(effectMap);

                saveItemTemplateManual(item, "src/savedObjects.json");
                JOptionPane.showMessageDialog(itemDialog, "Item template saved success");
            }catch (Exception ex){
                JOptionPane.showMessageDialog(itemDialog, "Error saving template: " + ex.getMessage());
            }
        });

        JButton btnRemoveTemplate = new JButton("Remove Template");
        btnRemoveTemplate.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(itemDialog, "Are you sure you want to delete template '" + item.name + "'?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
            if(confirm == JOptionPane.YES_OPTION){
                removeItemTemplateManual(item.name, "src/savedObjects.json");
                JOptionPane.showMessageDialog(itemDialog, "Template removed successfully.");
                itemDialog.dispose();
            }
        });

        JButton btnConfirm = new JButton("Confirm");
        btnConfirm.addActionListener(e -> {
            saveStateForUndo();
            try{
                item.name = txtName.getText().trim();
                item.x = Integer.parseInt(txtX.getText().trim());
                item.y = Integer.parseInt(txtY.getText().trim());
                item.startX = item.x;
                item.startY = item.y;
                item.width = Integer.parseInt(txtWidth.getText().trim());
                item.height = Integer.parseInt(txtHeight.getText().trim());
                item.mapID = Integer.parseInt(txtMapID.getText().trim());
                item.type = (Item.ItemType) cmbType.getSelectedItem();
                item.color = chosenColor[0];
                item.moveWithPlayer = chkMoveWithPlayer.isSelected();
                item.reverseDirection = btnReverseDirection.isSelected();

                item.effects = new java.util.LinkedHashMap<>(effectMap);

                item.isProjectile = chkIsProjectile.isSelected();
                item.throwSpeed = Double.parseDouble(txtThrowSpeed.getText().trim());
                item.projectileGravity = Double.parseDouble(txtGravity.getText().trim());


                int wpIdx = itemSegmentDropdown.getSelectedIndex();
                if(wpIdx >= 0 && wpIdx < item.attackX.size() && !itemTxtWpX.getText().isEmpty()){
                    item.attackX.set(wpIdx, Integer.parseInt(itemTxtWpX.getText().trim()));
                    item.attackY.set(wpIdx, Integer.parseInt(itemTxtWpY.getText().trim()));
                    while(item.speed.size() <= wpIdx) item.speed.add(2.0);
                    while(item.isSpeed.size() <= wpIdx) item.isSpeed.add(true);
                    item.speed.set(wpIdx, Double.parseDouble(itemTxtSpeedVal.getText().trim()));
                    item.isSpeed.set(wpIdx, itemCmbSpeedOrTime.getSelectedIndex() == 0);
                }

                propertyEditingItem = null;
                selectedItem = null;
                selectedItemWaypointIndex = -1;
                btnEditProperties.setEnabled(false);
                btnDelete.setEnabled(false);
                itemDialog.dispose();
                gameCanvas.repaint();
            }catch (NumberFormatException ex){
                JOptionPane.showMessageDialog(itemDialog, "Please enter valid numbers.");

            }
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.add(btnSaveTemplate);
        bottomPanel.add(btnRemoveTemplate);
        bottomPanel.add(btnConfirm);

        itemDialog.add(centerPanel, BorderLayout.CENTER);
        itemDialog.add(bottomPanel, BorderLayout.SOUTH);
        itemDialog.pack();
        itemDialog.setLocationRelativeTo(this);
        itemDialog.setVisible(true);
    }

    private void removeItemTemplateManual(String templateName, String filePath){
        java.io.File file = new java.io.File(filePath);
        if(!file.exists()) return;
        ArrayList<String> remainingTemplates = new ArrayList<>();
        try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
            StringBuilder sb = new StringBuilder();
            String line;
            while((line = reader.readLine()) != null) sb.append(line);
            String content = sb.toString().trim();
            if(content.startsWith("[") && content.endsWith("]")){
                content = content.substring(1, content.length() - 1).trim();
            }
            if(!content.isEmpty()){
                String[] parts = content.split("\\},\\s*\\{");
                for(String p : parts){
                    String block = "{" + p.replace("{", "").replace("}", "") + "}";
                    if(!block.contains("\"name\":\"" + templateName + "\"")){
                        remainingTemplates.add(block);
                    }
                }
            }
        }catch(Exception e){}

        try(java.io.FileWriter writer = new java.io.FileWriter(filePath)){
            writer.write("[\n");
            for(int i = 0; i < remainingTemplates.size(); i++){
                writer.write(" " + remainingTemplates.get(i));
                if(i < remainingTemplates.size() - 1) writer.write(",\n");
                else writer.write("\n");
            }
            writer.write("]");
        }catch(Exception e){}
    }
    
    private void saveItemTemplateManual(Item item, String filePath){
        java.io.File file = new java.io.File(filePath);
        ArrayList<String> existingTemplates = new ArrayList<>();

        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null){
                    sb.append(line);
                }
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")){
                    content = content.substring(1, content.length() - 1).trim();
                }
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        existingTemplates.add("{" + p.replace("{", "").replace("}", "") + "}");
                    }
                }
            }catch (Exception e){}
        }

        ArrayList<Integer> relX = new ArrayList<>();
        ArrayList<Integer> relY = new ArrayList<>();
        if(item.attackX != null && item.attackY != null){
            for(int i = 0; i < item.attackX.size(); i++){
                relX.add(item.attackX.get(i) - item.x);
                relY.add(item.attackY.get(i) - item.y);
            }
        }

        String jsonStr = String.format("{\"kind\":\"item\", \"name\":\"%s\", \"type\":\"%s\", \"colorRGB\":%d, \"width\":%d, \"height\":%d, \"effects\":\"%s\", \"attackX\":%s, \"attackY\":%s, \"speed\":%s, \"isSpeed\":%s, \"reverseDirection\":%b, \"moveWithPlayer\":%b, \"isProjectile\":%b, \"throwSpeed\":%.2f, \"projectileGravity\":%.2f}", item.name, item.type.name(), item.color.getRGB(), item.width, item.height, serializeEffects(item.effects), relX.toString(), relY.toString(), item.speed != null ? item.speed.toString() : "[]", item.isSpeed != null ? item.isSpeed.toString() : "[]", item.reverseDirection, item.moveWithPlayer, item.isProjectile, item.throwSpeed, item.projectileGravity);
        
        existingTemplates.add(jsonStr);

        try(java.io.FileWriter writer = new java.io.FileWriter(filePath)){
            writer.write("[\n");
            for(int i = 0; i < existingTemplates.size(); i++){
                writer.write(" " + existingTemplates.get(i));
                if(i < existingTemplates.size() - 1) writer.write(",\n");
                else writer.write("\n");
            }
            writer.write("]");
        }catch(java.io.IOException e){}
    }

    //for map button
    public int getNextUnusedMapID(){
        int id = 1;
        while(true){
            boolean occupied = false;
            if(gameCanvas.getGameObjects() != null){
                for(GameObject obj : gameCanvas.getGameObjects()){
                    if(obj.mapID == id){
                        occupied = true;
                        break;
                    }
                }
            }
            if(!occupied && gameCanvas.getMovement() != null && gameCanvas.getMovement().getEnemies() != null){
                for(Enemy e : gameCanvas.getMovement().getEnemies()){
                    if(e.mapID == id){
                        occupied = true;
                        break;
                    }
                }
            }
            if(!occupied && gameCanvas.getMovement().worldItems != null){
                for(Item i : gameCanvas.getMovement().worldItems){
                    if(i.mapID == id){
                        occupied = true;
                        break;
                    }
                }
            }
            if(!occupied){
                return id;
            }
            id++;
        }
    }
    
    public void updatePropertyDialogTextFields(){
        if (dialogTxtX != null && dialogTxtY != null && propertyEditingObject != null && selectedWaypointIndex >= 0) {
            boolean triggered = propertyEditingObject.isTriggered;
            ArrayList<Integer> px = triggered ? propertyEditingObject.triggeredPathX : propertyEditingObject.pathX;
            ArrayList<Integer> py = triggered ? propertyEditingObject.triggeredPathY : propertyEditingObject.pathY;
            if (selectedWaypointIndex < px.size()) {
                dialogTxtX.setText(String.valueOf(px.get(selectedWaypointIndex)));
                dialogTxtY.setText(String.valueOf(py.get(selectedWaypointIndex)));
            }
        }
    }


    public void openInventoryWindow(){
        JDialog inventoryDialog = new JDialog(this, "Inventory", true);
        inventoryDialog.setLayout(new BorderLayout());
        inventoryDialog.setSize(650, 750);

        Movement movement = gameCanvas.getMovement();

        JPanel mainInventoryPanel = new JPanel(new BorderLayout(10, 10));
        mainInventoryPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        mainInventoryPanel.setBackground(new Color(50, 50, 50));

        JPanel gridPanel = new JPanel(new GridLayout(12, 10, 4, 4));
        // gridPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        gridPanel.setBackground(new Color(50, 50, 50));
        
        JButton[] slotButtons = new JButton[120];
        final int[] heldSlotIndex = {-1};

        JPanel armorPanel = new JPanel(new GridLayout(4, 1, 4, 4));
        armorPanel.setBackground(new Color(40, 40, 40));
        armorPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.GRAY), "Armor", 0, 0, new Font("Arial", Font.BOLD, 12), Color.WHITE));

        Item.ItemType[] armorTypes = {Item.ItemType.HELMET, Item.ItemType.CHESTPLATE, Item.ItemType.PANTS, Item.ItemType.BOOTS};
        String[] armorLabels = {"Helmet", "Chest", "Pants", "Boots"};

        for(int a = 0; a < 4; a++){
            final Item.ItemType aType = armorTypes[a];
            JButton armorBtn = new JButton(armorLabels[a]);
            armorBtn.setPreferredSize(new Dimension(42, 42));
            armorBtn.setFocusPainted(false);

            Item currentArmor = null;
            if(aType == Item.ItemType.HELMET) currentArmor = movement.equippedHelmet;
            else if(aType == Item.ItemType.CHESTPLATE) currentArmor = movement.equippedChestplate;
            else if(aType == Item.ItemType.PANTS) currentArmor = movement.equippedPants;
            else if(aType == Item.ItemType.BOOTS) currentArmor = movement.equippedBoots;

            if(currentArmor != null){
                armorBtn.setBackground(currentArmor.color != null ? currentArmor.color : Color.WHITE);
                armorBtn.setToolTipText(currentArmor.name);
                armorBtn.setText("");
            }else{
                armorBtn.setBackground(new Color(60, 60, 60));
            }

            armorBtn.addActionListener(e -> {
                if(heldSlotIndex[0] != -1){
                    Item heldItem = movement.inventory[heldSlotIndex[0]];
                    if(heldItem != null && heldItem.type== aType){
                        movement.equipArmor(heldItem, heldSlotIndex[0]);
                        movement.inventory[heldSlotIndex[0]] = null;
                        heldSlotIndex[0] = -1;
                        inventoryDialog.dispose();
                        openInventoryWindow();
                    }
                }else{
                    int freeSlot = -1;
                    for(int s = 0; s < movement.inventory.length; s++){
                        if(movement.inventory[s] == null){
                            freeSlot = s;
                            break;
                        }
                    }
                    if(freeSlot != -1){
                        movement.unequipArmor(aType, freeSlot);
                        inventoryDialog.dispose();
                        openInventoryWindow();
                    }else{
                        JOptionPane.showMessageDialog(inventoryDialog, "Inentory is full");
                    }
                }
            });
            armorPanel.add(armorBtn);
        }

        JWindow hoverTooltip = new JWindow(inventoryDialog);
        hoverTooltip.setFocusableWindowState(false);
        final Item[] hoveredItemRef = {null};

        JComponent tooltipPanel = new JComponent() {
            @Override 
            protected void paintComponent(java.awt.Graphics g){
                super.paintComponent(g);
                Item item = hoveredItemRef[0];
                if(item == null) return;

                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(new Color(20, 20, 26, 240));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(110, 110, 140));
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);

                int y = 24;
                //name
                g2.setFont(new Font("Arial", Font.BOLD, 18));
                g2.setColor(item.color != null ? item.color : Color.WHITE);
                g2.drawString(item.name, 15, y);
                y += 22;

                g2.setFont(new Font("Arial", Font.PLAIN, 15));
                g2.setColor(Color.LIGHT_GRAY);
                g2.drawString("Type: " + item.type.name(), 15, y);
                y += 22;

                if(item.getTotalEffects() != null && !item.getTotalEffects().isEmpty()){
                    g2.setColor(new Color(255, 210, 110));
                    Map<ItemRegistry.Effect, Double> total = item.getTotalEffects();
                    for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : total.entrySet()){
                        ItemRegistry.Effect fx = entry.getKey();
                        double totalVal = entry.getValue();
                        double origVal = (item.effects != null) ? item.effects.getOrDefault(fx, 0.0) : 0.0;

                        String label = fx.name().replace("_", " ") + ": " + totalVal;
                        if(item.effects != null && totalVal != origVal){
                            label += " (" + origVal + ")";
                        }
                        g2.drawString(label, 15, y);
                        y += 20;
                    }
                }else{
                    g2.setColor(Color.GRAY);
                    g2.drawString("No special stats", 15, y);
                    y += 20;
                }
                if(item.type == Item.ItemType.WEAPON && item.attackX != null && !item.attackX.isEmpty()){
                    y += 6;
                    g2.setColor(Color.LIGHT_GRAY);
                    g2.drawString("Attack Path:", 15, y);
                    y += 8;

                    int boxX = 15, boxY = y, boxW = (getWidth() - 30), boxH = 95;
                    g2.setColor(new Color(35, 35, 45));
                    g2.fillRect(boxX, boxY, boxW, boxH);
                    g2.setColor(Color.DARK_GRAY);
                    g2.drawRect(boxX, boxY, boxW, boxH);

                    ArrayList<Point> pts = new ArrayList<>();
                    pts.add(new Point(0, 0));
                    int minX = 0, maxX = 0, minY = 0, maxY = 0;
                    for(int i = 0; i < item.attackX.size(); i++){
                        int rx = item.attackX.get(i) - item.startX;
                        int ry = item.attackY.get(i) - item.startY;
                        pts.add(new Point(rx, ry));
                        minX = Math.min(minX, rx);
                        maxX = Math.max(maxX, rx);
                        minY = Math.min(minY, ry);
                        maxY = Math.max(maxY, ry);
                    }
                    pts.add(new Point(0, 0));

                    double spanX = Math.max(1, maxX - minX);
                    double spanY = Math.max(1, maxY - minY);
                    double scale = Math.min((boxW - 30) / spanX, (boxH - 30) / spanY);

                    int offsetX = boxX + 15 + (int) ((boxW - 30 - spanX * scale) / 2) - (int) (minX * scale);
                    int offsetY = boxY + 15 + (int) ((boxH - 30 - spanY * scale) / 2) - (int) (minY * scale);

                    g2.setColor(Color.CYAN);
                    for(int i = 0; i < pts.size() - 1; i++){
                        int x1 = offsetX + (int) (pts.get(i).x * scale);
                        int y1 = offsetY + (int) (pts.get(i).y * scale);
                        int x2 = offsetX + (int) (pts.get(i + 1).x * scale);
                        int y2 = offsetY + (int) (pts.get(i + 1).y * scale);
                        g2.drawLine(x1, y1, x2, y2);
                    }

                    for(int i = 1; i < pts.size() - 1; i++){
                        int wx = offsetX + (int) (pts.get(i).x * scale);
                        int wy = offsetY + (int) (pts.get(i).y * scale);
                        g2.setColor(Color.ORANGE);
                        g2.fillOval(wx - 3, wy - 3, 7, 7);
                    }
                    g2.setColor(Color.GREEN);
                    g2.fillOval(offsetX - 4, offsetY - 4, 8, 8);
                }
            }
        };
        tooltipPanel.setOpaque(true);
        // tooltipPanel.setBackground(new Color(20, 20, 26, 240));
        hoverTooltip.add(tooltipPanel);

        

        ActionListener slotClickListener = e -> {
            JButton btn = (JButton) e.getSource();
            int slotIdx = (int) btn.getClientProperty("slotIndex");

            if(heldSlotIndex[0] == -1){
                if(movement.inventory[slotIdx] != null){
                    heldSlotIndex[0] = slotIdx;
                    slotButtons[slotIdx].setBorder(BorderFactory.createLineBorder(Color.CYAN, 3));
                }
            }else{
                int srcIdx = heldSlotIndex[0];
                Item srcItem = movement.inventory[srcIdx];

                if(srcItem != null && (srcItem.type == Item.ItemType.HELMET || srcItem.type == Item.ItemType.CHESTPLATE || srcItem.type == Item.ItemType.PANTS || srcItem.type == Item.ItemType.BOOTS)){
                    movement.equipArmor(srcItem, srcIdx);
                    movement.inventory[srcIdx] = null;
                    heldSlotIndex[0] = -1;
                    inventoryDialog.dispose();
                    openInventoryWindow();
                    return;
                }

                Item targetItem = movement.inventory[slotIdx];
                if(srcItem != null && srcItem.type == Item.ItemType.ENCHANTMENT && targetItem.type != Item.ItemType.ENCHANTMENT){
                    targetItem.appliedEnchantments.add(srcItem);
                    movement.inventory[srcIdx] = null;
                }else if(srcIdx != slotIdx){
                    Item temp = movement.inventory[srcIdx];
                    movement.inventory[srcIdx] = movement.inventory[slotIdx];
                    movement.inventory[slotIdx] = temp;
                }
                movement.updateEquippedWeaponFromHotbar();
                heldSlotIndex[0] = -1;
                inventoryDialog.dispose();
                openInventoryWindow();
            }
        };

        for(int i = 0; i < 120; i++){
            final int idx = i;
            JButton slotBtn = new JButton();
            slotBtn.putClientProperty("slotIndex", i);
            slotBtn.setPreferredSize(new Dimension(42, 42));
            slotBtn.setBackground(i < 10 ? new Color(90, 90, 90) : new Color(70, 70, 70));
            slotBtn.setFocusPainted(false);

            slotBtn.addMouseListener(new MouseAdapter(){
                @Override
                public void mousePressed(MouseEvent e){
                    if(SwingUtilities.isRightMouseButton(e)){
                        Item item = movement.inventory[idx];
                        if(item != null){
                            if(item.appliedEnchantments != null && !item.appliedEnchantments.isEmpty()){
                                String[] options = new String[item.appliedEnchantments.size()];
                                for(int k = 0; k < item.appliedEnchantments.size(); k++){
                                    options[k] = item.appliedEnchantments.get(k).name;
                                }
                                String chosen = (String) JOptionPane.showInputDialog(inventoryDialog, "Select enchatment tot ake off:", "Remove Enchantment", JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                                if(chosen != null){
                                    Item removed = null;
                                    for(Item ench : item.appliedEnchantments){
                                        if(ench.name.equals(chosen)){
                                            removed = ench;
                                            break;
                                        }
                                    }
                                    if(removed != null){
                                        item.appliedEnchantments.remove(removed);
                                        boolean placed = false;
                                        for(int s = 0; s < movement.inventory.length; s++){
                                            if(movement.inventory[s] == null){
                                                movement.inventory[s] = removed;
                                                placed = true;
                                                break;
                                            }
                                        }
                                        if(!placed){
                                            removed.x = (int) movement.getPlayerX();
                                            removed.y = (int) movement.getPlayerY();
                                            removed.isInInventory = false;
                                            movement.worldItems.add(removed);
                                        }
                                        inventoryDialog.dispose();
                                        openInventoryWindow();
                                    }
                                }
                            }else{
                                int choice = JOptionPane.showConfirmDialog(inventoryDialog, "Drop '" + item.name + "' into the world?", "Drop Item", JOptionPane.YES_NO_OPTION);
                                if(choice == JOptionPane.YES_OPTION){
                                    item.x = (int) movement.getPlayerX();
                                    item.y = (int) movement.getPlayerY();
                                    item.isInInventory = false;
                                    movement.worldItems.add(item);
                                    movement.inventory[idx] = null;
                                    movement.updateEquippedWeaponFromHotbar();
                                    inventoryDialog.dispose();
                                    openInventoryWindow();
                                }
                            }
                        }
                    }
                }
            });

            Item item = movement.inventory[i];
            if(item != null){
                slotBtn.setBackground(item.color != null ? item.color : Color.WHITE);
                // slotBtn.setToolTipText(item.name + " (" + item.type + ")");
            }

            MouseAdapter hoverTracker = new MouseAdapter(){
                private void updateTooltipPosition(MouseEvent e){
                    Item current = movement.inventory[idx];
                    if(current != null){
                        hoveredItemRef[0] = current;

                        int maxChars = current.name != null ? current.name.length() : 10;
                        if(current.type != null){
                            maxChars = Math.max(maxChars, ("Type: " + current.type.name()).length());
                        }
                        if(current.getTotalEffects() != null && !current.getTotalEffects().isEmpty()){
                            Map<ItemRegistry.Effect, Double> total = current.getTotalEffects();
                            for(java.util.Map.Entry<ItemRegistry.Effect, Double> entry : total.entrySet()){
                                ItemRegistry.Effect fx = entry.getKey();
                                double totalVal = entry.getValue();
                                double origVal = (current.effects != null) ? current.effects.getOrDefault(fx, 0.0) : 0.0;

                                String label = entry.getKey().name().replace("_", " ") + ": " + totalVal;
                                if(item.appliedEnchantments != null && !item.appliedEnchantments.isEmpty()){
                                    label += " (" + origVal + ")";
                                }
                                maxChars = Math.max(maxChars, label.length());
                            }
                        }else{
                            maxChars = Math.max(maxChars, "No special stats".length());
                        }

                        int dynamicWidth = Math.max(230, 30 + (maxChars * 9));

                        int effectLines = (current.getTotalEffects() != null && !current.getTotalEffects().isEmpty()) ? current.getTotalEffects().size() : 1;
                        boolean hasPath = current.type == Item.ItemType.WEAPON && current.attackX != null && !current.attackX.isEmpty();
                        int height = 70 + (effectLines * 22) + (hasPath ? 115 : 10);

                        hoverTooltip.setSize(dynamicWidth, height);
                        Point screenPt = e.getLocationOnScreen();
                        hoverTooltip.setLocation(screenPt.x + 14, screenPt.y + 14);
                        if(!hoverTooltip.isVisible()){
                            hoverTooltip.setVisible(true);
                        }
                        tooltipPanel.repaint();
                    }else{
                        // hoverTooltip.setVisible(false);
                    }
                }
                @Override 
                public void mouseEntered(MouseEvent e){
                    updateTooltipPosition(e);
                }
                @Override 
                public void mouseMoved(MouseEvent e){
                    updateTooltipPosition(e);
                }
                @Override 
                public void mouseExited(MouseEvent e){
                    hoverTooltip.setVisible(false);
                }
            };

            slotBtn.addActionListener(slotClickListener);
            slotBtn.addMouseMotionListener(hoverTracker);
            slotBtn.addMouseListener(hoverTracker);
            slotButtons[i] = slotBtn;
            gridPanel.add(slotBtn);
        }
        inventoryDialog.addWindowListener(new WindowAdapter(){
            @Override 
            public void windowClosed(WindowEvent e){
                hoverTooltip.dispose();
            }
        });
        JScrollPane scrollPane = new JScrollPane(gridPanel);
        mainInventoryPanel.add(armorPanel, BorderLayout.WEST);
        mainInventoryPanel.add(scrollPane, BorderLayout.CENTER);
        inventoryDialog.add(new JLabel(" Top 10 slots represent inventory", JLabel.CENTER), BorderLayout.NORTH);
        inventoryDialog.add(mainInventoryPanel, BorderLayout.CENTER);
        inventoryDialog.setLocationRelativeTo(this);
        inventoryDialog.setVisible(true);

    }

    //handling winning
    public static void win() {
        if (instance == null) return;
        instance.gameCanvas.setEditorMode(true);
        instance.gameCanvas.setCameraX(0);
        instance.gameCanvas.setCameraY(0);
        instance.btnPlay.setEnabled(true);
        instance.btnExit.setEnabled(false);
        JOptionPane.showMessageDialog(instance, "Level Complete! You Win!", "Victory!", JOptionPane.INFORMATION_MESSAGE);
    }
    
    public void updateZoomLabel(){
        if(lblZoom != null && gameCanvas != null){
            int percent = (int) Math.round(gameCanvas.getEditorZoom() * 100);
            lblZoom.setText("Zoom: " + percent + "%");
        }
    }

    private java.util.List<String> getTemplatesForType(Item.ItemType targetType){
        java.util.List<String> result = new java.util.ArrayList<>();

        for(ItemRegistry reg : ItemRegistry.values()){
            Item tempItem = reg.create(0, 0, 0);
            if(tempItem.type == targetType){
                result.add(tempItem.name);
            }
        }

        java.io.File file = new java.io.File("src/savedObjects.json");
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null){
                    sb.append(line);
                }
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")){
                    content = content.substring(1, content.length() - 1).trim();
                }
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        String jsonBlock = "{" + p.replace("{", "").replace("}", "") + "}";
                        if(jsonBlock.contains("\"kind\":\"item\"") && jsonBlock.contains("\"type\":\"" + targetType.name() + "\"")){
                            int nameIdx = jsonBlock.indexOf("\"name\":\"");
                            if(nameIdx != -1){
                                int start = nameIdx + 8;
                                int end = jsonBlock.indexOf("\"", start);
                                if(end != -1){
                                    String name = jsonBlock.substring(start, end);
                                    if(!result.contains(name)){
                                        result.add(name);
                                    }
                                }
                            }
                        }
                    }
                }

            }catch(IOException ex){}
        }
        if(result.isEmpty()){
            result.add("Default " + targetType.name());
        }
        return result;
    }
 
    private java.util.List<String> getTemplatesForEnemy(EnemyRegistry targetType){
        java.util.List<String> result = new java.util.ArrayList<>();

        if(targetType == null || targetType == EnemyRegistry.NONE){
            result.add(EnemyRegistry.NONE.getDisplayName());
            return result;
        }

        result.add(targetType.getDisplayName());

        java.io.File file = new java.io.File("src/savedObjects.json");
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null){
                    sb.append(line);
                }
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")){
                    content = content.substring(1, content.length() - 1).trim();
                }
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        String jsonBlock = "{" + p.replace("{", "").replace("}", "") + "}";
                        if(jsonBlock.contains("\"kind\":\"enemy\"")){
                            int nameIdx = jsonBlock.indexOf("\"name\":\"");
                            if(nameIdx != -1){
                                int start = nameIdx + 8;
                                int end = jsonBlock.indexOf("\"", start);
                                if(end != -1){
                                    String name = jsonBlock.substring(start, end);
                                    if(!result.contains(name)){
                                        result.add(name);
                                    }
                                }
                            }
                        }
                    }
                }
            }catch(IOException ex){}
        }

        return result;
    }

    private void saveEnemyTemplateManual(String templateName, Enemy e, String filePath){
        java.io.File file = new java.io.File(filePath);
        ArrayList<String> existingTemplates = new ArrayList<>();

        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null) sb.append(line);
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")){
                    content = content.substring(1, content.length() - 1).trim();
                }
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        existingTemplates.add("{" + p.replace("{", "").replace("}", "") + "}");
                    }
                }
            }catch(IOException ex){}
        }

        double initialSpeed = (e instanceof FlyingEnemy) ? ((FlyingEnemy) e).getXSpeed() : e.baseSpeed;
        String jsonStr;

        if(e instanceof FlyingEnemy){
            FlyingEnemy fe = (FlyingEnemy) e;
            jsonStr = String.format("{\"kind\":\"enemy\", \"name\":\"%s\", \"width\":%d, \"height\":%d, \"velX\":%.4f, \"xRange\":%.2f, \"yRange\":%.2f, \"maxHealth\":%.2f, \"regeneration\":%.2f, \"damage\":%.2f, \"hasPathfinding\":%b, \"type\":\"%s\"}",
                templateName, e.width, e.height, initialSpeed, fe.getXRange(), fe.getYRange(), e.maxHealth, e.regeneration, e.damage, e.hasPathfinding, e.type);
        }else if(e instanceof JumpingEnemy){
            JumpingEnemy je = (JumpingEnemy) e;
            jsonStr = String.format("{\"kind\":\"enemy\", \"name\":\"%s\", \"width\":%d, \"height\":%d, \"velX\":%.4f, \"jumpHeight\":%.4f, \"intervalMax\":%d, \"intervalMin\":%d, \"maxHealth\":%.2f, \"regeneration\":%.2f, \"damage\":%.2f, \"hasPathfinding\":%b, \"type\":\"%s\"}",
                templateName, e.width, e.height, initialSpeed, je.getJumpHeight(), je.getIntervalMax(), je.getIntervalMin(), e.maxHealth, e.regeneration, e.damage, e.hasPathfinding, e.type);
        }else{
            jsonStr = String.format("{\"kind\":\"enemy\", \"name\":\"%s\", \"width\":%d, \"height\":%d, \"velX\":%.4f, \"maxHealth\":%.2f, \"regeneration\":%.2f, \"damage\":%.2f, \"hasPathfinding\":%b, \"type\":\"%s\"}",
                templateName, e.width, e.height, initialSpeed, e.maxHealth, e.regeneration, e.damage, e.hasPathfinding, e.type);
        }

        existingTemplates.add(jsonStr);

        try(java.io.FileWriter writer = new java.io.FileWriter(filePath)){
            writer.write("[\n");
            for(int i = 0; i < existingTemplates.size(); i++){
                writer.write(" " + existingTemplates.get(i));
                if(i < existingTemplates.size() - 1) writer.write(",\n");
                else writer.write("\n");
            }
            writer.write("]");
        }catch(java.io.IOException ex){}
    }

    private Enemy createEnemyFromTemplate(String templateName, int x, int y, int mapID){
        EnemyRegistry reg = EnemyRegistry.fromDisplayName(templateName);
        if(reg != null && reg != EnemyRegistry.NONE){
            return reg.create(x, y, 36, 36, mapID, 0);
        }

        java.io.File file = new java.io.File("src/savedObjects.json");
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null) sb.append(line);
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")){
                    content = content.substring(1, content.length() - 1).trim();
                }
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        String jsonBlock = "{" + p.replace("{", "").replace("}", "") + "}";
                        if(jsonBlock.contains("\"kind\":\"enemy\"") && jsonBlock.contains("\"name\":\"" + templateName + "\"")){
                            int width = 36, height = 36, intervalMax = 180, intervalMin = 60;
                            double velX = 0.1, jumpHeight = -15.5, xRange = 64.0, yRange = 32.0;
                            double maxHealth = 100.0, regeneration = 0.02, damage = 10.0;
                            boolean hasPathfinding = false;
                            String type = "PATROL";

                            String[] props = jsonBlock.replace("{","").replace("}","").split(",");
                            for(String prop : props){
                                String[] kv = prop.split(":", 2);
                                if(kv.length != 2) continue;
                                String k = kv[0].replace("\"", "").trim();
                                String v = kv[1].replace("\"", "").trim();
                                switch(k){
                                    case "width": width = Integer.parseInt(v); break;
                                    case "height": height = Integer.parseInt(v); break;
                                    case "velX": velX = Double.parseDouble(v); break;
                                    case "xRange": xRange = Double.parseDouble(v); break;
                                    case "yRange": yRange = Double.parseDouble(v); break;
                                    case "damage": damage = Double.parseDouble(v); break;
                                    case "maxHealth": maxHealth = Double.parseDouble(v); break;
                                    case "regeneration": regeneration = Double.parseDouble(v); break;
                                    case "jumpHeight": jumpHeight = Double.parseDouble(v); break;
                                    case "intervalMin": intervalMin = Integer.parseInt(v); break;
                                    case "intervalMax": intervalMax = Integer.parseInt(v); break;
                                    case "hasPathfinding": hasPathfinding = Boolean.parseBoolean(v); break;
                                    case "type": type = v; break;
                                }
                            }
                            Enemy enemy = EnemyRegistry.createFromString(type, x, y, width, height, mapID, velX);
                            if(enemy != null){
                                enemy.hasPathfinding = hasPathfinding;
                                enemy.maxHealth = maxHealth;
                                enemy.currentHealth = maxHealth;
                                enemy.regeneration = regeneration;
                                enemy.damage = damage;
                                if(enemy instanceof FlyingEnemy){
                                    ((FlyingEnemy) enemy).setXRange(xRange);
                                    ((FlyingEnemy) enemy).setYRange(yRange);
                                }
                                if(enemy instanceof JumpingEnemy){
                                    ((JumpingEnemy) enemy).setJumpHeight(jumpHeight);
                                    ((JumpingEnemy) enemy).setIntervalMax(intervalMax);
                                    ((JumpingEnemy) enemy).setIntervalMin(intervalMin);
                                }
                                return enemy;
                            }
                        }
                    }
                }
            }catch(Exception ex){}
        }
        return null;
    }
 
    public void saveStateForUndo(){
        String currentState = generateExportJson();
        undoStack.add(currentState);
        redoStack.clear();
    }

    public void performUndo(){
        if(undoStack.isEmpty()) return;
        String currentState = generateExportJson();
        redoStack.add(currentState);
        String previousState = undoStack.remove(undoStack.size() - 1);
        loadStateFromJsonIntoActiveMap(previousState);
        clearSelectionPoints();
    }

    public void performRedo(){
        if(redoStack.isEmpty()) return;
        String currentState = generateExportJson();
        undoStack.add(currentState);
        String nextState = redoStack.remove(redoStack.size() - 1);
        loadStateFromJsonIntoActiveMap(nextState);
        clearSelectionPoints();
    }

    private void loadStateFromJsonIntoActiveMap(String jsonStringData){
        if(jsonStringData == null || jsonStringData.trim().isEmpty()) return;
        jsonStringData = jsonStringData.trim();
        if(jsonStringData.startsWith("[")) jsonStringData = jsonStringData.substring(1);
        if(jsonStringData.endsWith("]")) jsonStringData = jsonStringData.substring(0, jsonStringData.length() - 1);
        jsonStringData = jsonStringData.trim();

        int currentMap = activeEditingMapID;
        gameCanvas.getGameObjects().removeIf(obj -> obj.mapID == currentMap);
        gameCanvas.getMovement().getEnemies().removeIf(e -> e.mapID == currentMap);
        gameCanvas.getMovement().worldItems.removeIf(i -> i.mapID == currentMap);

        if(jsonStringData.isEmpty()){
            gameCanvas.loadLevel(currentMap);
            return;
        }

        processImportJsonIntoMap(jsonStringData, currentMap);
        gameCanvas.loadLevel(currentMap);
    }

    private void processImportJsonIntoMap(String jsonStringData, int targetMapID){
        processImportJsonIntoMap(jsonStringData, targetMapID, "object");
    }

    private void processImportJsonIntoMap(String jsonStringData, int targetMapID, String defaultKind){
        if(jsonStringData == null || jsonStringData.trim().isEmpty()) return;
        jsonStringData = jsonStringData.trim();
        if(jsonStringData.startsWith("[")) jsonStringData = jsonStringData.substring(1);
        if(jsonStringData.endsWith("]")) jsonStringData = jsonStringData.substring(0, jsonStringData.length() - 1);
        jsonStringData = jsonStringData.trim();
        if(jsonStringData.isEmpty()) return;

        String[] rawItems = jsonStringData.split("\\},\\s*\\{");

        for(String rawItem : rawItems){
            rawItem = rawItem.replace("{", "").replace("}", "").trim();
            if(rawItem.isEmpty()) continue;

            String kind = defaultKind;
            int itemMapID = targetMapID;
            
            String[] properties = rawItem.split(",(?![^\\[]*\\])(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
            for(String prop : properties){
                String[] kv = prop.split(":");
                if(kv.length == 2){
                    String key = kv[0].replace("\"", "").trim();
                    String val = kv[1].replace("\"", "").trim();
                    if(key.equals("kind")){
                        kind = val;
                    }else if(key.equals("mapID") && targetMapID == -1){
                        try{
                            itemMapID  = Integer.parseInt(val);
                        }catch(NumberFormatException e){}
                    }
                }
            }

            if(itemMapID == -1) itemMapID = 1;


            if(kind.equals("object")){
                int x = 0, y = 0, width = 0, height = 0;
                boolean isTriggered = false, triggeredDisplay = true;
                int triggeredX = -1, triggeredY = -1, triggeredBy = 0, activatesChannel = 0;
                int time = 0, timeElapsed = 0, moveX = 0, moveY = 0, triggerMoveX = 0, triggerMoveY = 0;
                GameObject.Type type = GameObject.Type.solid;
                GameObject.movement move = GameObject.movement.never;
                boolean returnReverse = false;

                ArrayList<Integer> pX = new ArrayList<>();
                ArrayList<Integer> pY = new ArrayList<>();
                ArrayList<Double> pSpd = new ArrayList<>();
                ArrayList<Boolean> pIsSpd = new ArrayList<>();

                ArrayList<Integer> tPX = new ArrayList<>();
                ArrayList<Integer> tPY = new ArrayList<>();
                ArrayList<Double> tPSpd = new ArrayList<>();
                ArrayList<Boolean> tPIsSpd = new ArrayList<>();

                for(String prop : properties){
                    int colonIdx = prop.indexOf(":");
                    if(colonIdx == -1) continue;
                    String key = prop.substring(0, colonIdx).replace("\"", "").trim();
                    String val = prop.substring(colonIdx + 1).replace("\"", "").trim();
                    switch(key){
                        case "x": x = Integer.parseInt(val); break;
                        case "y": y = Integer.parseInt(val); break;
                        case "width": width = Integer.parseInt(val); break;
                        case "height": height = Integer.parseInt(val); break;
                        case "type": type = GameObject.Type.valueOf(val); break;
                        case "isTriggered": isTriggered = Boolean.parseBoolean(val); break;
                        case "triggeredX": triggeredX = Integer.parseInt(val); break;
                        case "triggeredY": triggeredY = Integer.parseInt(val); break;
                        case "triggeredDisplay": triggeredDisplay = Boolean.parseBoolean(val); break;
                        case "triggeredBy": triggeredBy = Integer.parseInt(val); break;
                        case "activatesChannel": activatesChannel = Integer.parseInt(val); break;
                        case "time": time = Integer.parseInt(val); break;
                        case "timeElapsed": timeElapsed = Integer.parseInt(val); break;
                        case "move": move = GameObject.movement.valueOf(val); break;
                        case "returnReverse": returnReverse = Boolean.parseBoolean(val); break;
                        case "moveX": moveX = Integer.parseInt(val); break;
                        case "moveY": moveY = Integer.parseInt(val); break;
                        case "triggerMoveX": triggerMoveX = Integer.parseInt(val); break;
                        case "triggerMoveY": triggerMoveY = Integer.parseInt(val); break;
                        case "pathX":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) pX.add(Integer.parseInt(s.trim()));
                            break;
                        case "pathY":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) pY.add(Integer.parseInt(s.trim()));
                            break;
                        case "pathSpeed":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) pSpd.add(Double.parseDouble(s.trim()));
                            break;
                        case "pathSpeedIsSpeed":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) pIsSpd.add(Boolean.parseBoolean(s.trim()));
                            break;
                        case "triggeredPathX":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) tPX.add(Integer.parseInt(s.trim()));
                            break;
                        case "triggeredPathY":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) tPY.add(Integer.parseInt(s.trim()));
                            break;
                        case "triggeredPathSpeed":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) tPSpd.add(Double.parseDouble(s.trim()));
                            break;
                        case "triggeredPathSpeedIsSpeed":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) tPIsSpd.add(Boolean.parseBoolean(s.trim()));
                            break;
                    }
                }
                if (triggeredX == -1 && triggeredY == -1) { triggeredX = x; triggeredY = y; }
                if (moveX == 0 && moveY == 0) { moveX = x; moveY = y; }
                if (triggerMoveX == 0 && triggerMoveY == 0) { triggerMoveX = triggeredX; triggerMoveY = triggeredY; }

                if(gameCanvas.getGameObjects() != null){
                    gameCanvas.getGameObjects().add(new GameObject(x, y, width, height, type, itemMapID, isTriggered, triggeredX, triggeredY, triggeredDisplay, triggeredBy, activatesChannel, time, timeElapsed, move, returnReverse, moveX, moveY, triggerMoveX, triggerMoveY, x, y, pX, pY, pSpd, pIsSpd, tPX, tPY, tPSpd, tPIsSpd));
                }
            }else if(kind.equals("enemy")){
                int x = 0, y = 0, width = 36, height = 36;
                double velX = 0.1;
                double jumpHeight = -15.5;
                int intervalMax = 180, intervalMin = 60;
                double xRange = 64.0, yRange = 32.0;
                boolean hasPathfinding = false;
                String type = "PATROL";
                double maxHealth = 100.0, regeneration = 0.0, damage = 10.0;
                
                for(String prop : properties){
                    int colonIdx = prop.indexOf(":");
                    if(colonIdx == -1) continue;
                    String key = prop.substring(0, colonIdx).replace("\"", "").trim();
                    String val = prop.substring(colonIdx + 1).replace("\"", "").trim();
                    switch(key){
                        case "x": x = Integer.parseInt(val); break;
                        case "y": y = Integer.parseInt(val); break;
                        case "width": width = Integer.parseInt(val); break;
                        case "height": height = Integer.parseInt(val); break;
                        case "velX": velX = Double.parseDouble(val); break;
                        case "xRange": xRange = Double.parseDouble(val); break;
                        case "yRange": yRange = Double.parseDouble(val); break;
                        case "maxHealth": maxHealth = Double.parseDouble(val); break;
                        case "regeneration": regeneration = Double.parseDouble(val); break;
                        case "jumpHeight": jumpHeight = Double.parseDouble(val); break;
                        case "intervalMin": intervalMin = Integer.parseInt(val); break;
                        case "intervalMax": intervalMax = Integer.parseInt(val); break;
                        case "hasPathfinding": hasPathfinding = Boolean.parseBoolean(val); break;
                        case "damage": damage = Double.parseDouble(val); break;
                        case "type": type = val; break;
                    }
                }
                Enemy enemy = EnemyRegistry.createFromString(type, x, y, width, height, itemMapID, velX);
                if(enemy != null){
                    enemy.hasPathfinding = hasPathfinding;
                    enemy.maxHealth = maxHealth;
                    enemy.currentHealth = maxHealth;
                    enemy.regeneration = regeneration;
                    enemy.damage = damage;
                    if(enemy instanceof FlyingEnemy){
                        ((FlyingEnemy) enemy).setXRange(xRange);
                        ((FlyingEnemy) enemy).setYRange(yRange);
                    }
                    if(enemy instanceof JumpingEnemy){
                        ((JumpingEnemy) enemy).setJumpHeight(jumpHeight);
                        ((JumpingEnemy) enemy).setIntervalMax(intervalMax);
                        ((JumpingEnemy) enemy).setIntervalMin(intervalMin);
                    }
                    if(gameCanvas.getMovement() != null && gameCanvas.getMovement().getEnemies() != null){
                        gameCanvas.getMovement().getEnemies().add(enemy);
                    }
                }
            }else if(kind.equals("item")){
                int x = 0, y = 0, width = 32, height = 32;
                String name = "COIN", type = "MISC", effects = "";
                Color color = Color.YELLOW;
                Boolean reverse = false;
                Boolean moveWithPlayer = false;
                Boolean isProjectile=  false;
                double throwSpeed = 10.0;
                double projectileGravity = 0.5;

                ArrayList<Integer> attX = new ArrayList<>();
                ArrayList<Integer> attY = new ArrayList<>();
                ArrayList<Double> spd = new ArrayList<>();
                ArrayList<Boolean> isSpd = new ArrayList<>();

                for(String prop : properties){
                    int colonIdx = prop.indexOf(":");
                    if(colonIdx == -1) continue;
                    String key = prop.substring(0, colonIdx).replace("\"", "").trim();
                    String val = prop.substring(colonIdx + 1).replace("\"", "").trim();
                    switch(key){
                        case "x": x = Integer.parseInt(val); break;
                        case "y": y = Integer.parseInt(val); break;
                        case "width": width = Integer.parseInt(val); break;
                        case "height": height = Integer.parseInt(val); break;
                        case "name": name = val; break;
                        case "type": type = val; break;
                        case "effects": effects = val.replace("\"", "").trim(); break;
                        case "reverseDirection": reverse = Boolean.parseBoolean(val); break;
                        case "moveWithPlayer": moveWithPlayer = Boolean.parseBoolean(val); break;
                        case "isProjectile": isProjectile = Boolean.parseBoolean(val); break;
                        case "throwSpeed": throwSpeed = Double.parseDouble(val); break;
                        case "projectileGravity": projectileGravity = Double.parseDouble(val); break;
                        case "colorRGB": color = new Color(Integer.parseInt(val)); break;
                        case "attackX":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) attX.add(Integer.parseInt(s.trim()));
                            break;
                        case "attackY":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) attY.add(Integer.parseInt(s.trim()));
                            break;
                        case "speed":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) spd.add(Double.parseDouble(s.trim()));
                            break;
                        case "isSpeed":
                            if(!val.isEmpty() && !val.equals("[]")) for(String s : val.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) isSpd.add(Boolean.parseBoolean(s.trim()));
                            break;
                    }
                }
                Map<ItemRegistry.Effect, Double> effectsMap = parseEffects(effects);
                Item importedItem = new Item(name, Item.ItemType.valueOf(type), color, x, y, width, height, itemMapID, effectsMap, reverse, moveWithPlayer, attX, attY, spd, isSpd);
                importedItem.isProjectile = isProjectile;
                importedItem.throwSpeed = throwSpeed;
                importedItem.projectileGravity = projectileGravity;
                if(gameCanvas.getMovement() != null && gameCanvas.getMovement().worldItems != null){
                    gameCanvas.getMovement().worldItems.add(importedItem);
                }
            }else if(kind.equals("boss")){
                String name = "Boss";
                int x = 0, y = 0, width = 64, height = 64;
                double health = 500, damage = 15;
                int bx = 0, by = 0, bw = 600, bh = 600;
                String phasesStr = "";
                // Boss newBoss = null;
                for(String prop : properties){
                    int colonIdx = prop.indexOf(":");
                    if(colonIdx == -1) continue;
                    String key = prop.substring(0, colonIdx).replace("\"", "").trim();
                    String val = prop.substring(colonIdx + 1).replace("\"", "").trim();
                    switch(key){
                        case "name": name = val; break;
                        case "x": x = Integer.parseInt(val); break;
                        case "y": y = Integer.parseInt(val); break;
                        case "width": width = Integer.parseInt(val); break;
                        case "height": height = Integer.parseInt(val); break;
                        case "health": health = Double.parseDouble(val); break;
                        case "damage": damage = Double.parseDouble(val); break;
                        case "boundaryX": bx = Integer.parseInt(val); break;
                        case "boundaryY": by = Integer.parseInt(val); break;
                        case "boundaryW": bw = Integer.parseInt(val); break;
                        case "boundaryH": bh = Integer.parseInt(val); break;
                        case "phases": phasesStr = val; break;
                    }
                }
                Rectangle bRect = new Rectangle(bx, by, bw, bh);
                Boss boss = new Boss(name, x, y, width, height, health, damage, targetMapID, bRect);
                boss.phases.clear();
                
                if(!phasesStr.isEmpty() && !phasesStr.equals("[]")){
                    String trimmedPhases = phasesStr.replace("[", "").replace("]", "").trim();
                    String[] phaseBlocks = trimmedPhases.split("\\},\\s*\\{");
                    for(String pb : phaseBlocks){
                        String pBlock = "{" + pb.replace("{", "").replace("}", "") + "}";
                        double threshold = 1.0;
                        BossPhase.MovementType movType = BossPhase.MovementType.RUSH;
                        int delay = 60, count = 1, framesBetween = 5;
                        double angle = 0.0;
                        BossPhase.TargetType targetType = BossPhase.TargetType.PLAYER;
                        BossPhase.ProjectileType projType = BossPhase.ProjectileType.NO_GRAVITY;
                        String effect = "";
                        Double throwSpeed = 8.0;
                        ArrayList<Integer> absX = new ArrayList<>();
                        ArrayList<Integer> absY = new ArrayList<>();
                        ArrayList<Double> speed = new ArrayList<>();
                        ArrayList<Boolean> isSpeed = new ArrayList<>();

                        for(String pProp : pBlock.replace("{", "").replace("}", "").split(",(?![^\\[]*\\])(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")){
                            int colon = pProp.indexOf(":");
                            if(colon == -1) continue;
                            String pk = pProp.substring(0, colon).replace("\"", "").trim();
                            String pv = pProp.substring(colon + 1).replace("\"", "").trim();
                            switch(pk){
                                case "threshold": threshold = Double.parseDouble(pv); break;
                                case "movement": movType = BossPhase.MovementType.valueOf(pv); break;
                                case "delay": delay = Integer.parseInt(pv); break;
                                case "count": count = Integer.parseInt(pv); break;
                                case "angle": angle = Double.parseDouble(pv); break;
                                case "framesBetween": framesBetween = Integer.parseInt(pv); break;
                                case "target": targetType = BossPhase.TargetType.valueOf(pv); break;
                                case "projType": projType = BossPhase.ProjectileType.valueOf(pv); break;
                                case "effects": effect = pv; break;
                                case "projThrowSpeed": throwSpeed = Double.parseDouble(pv); break;
                                case "pathX":
                                    if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) absX.add(Integer.parseInt(s.trim()));
                                    break;
                                case "pathY":
                                    if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) absY.add(Integer.parseInt(s.trim()));
                                    break;
                                case "pathSpeed":
                                    if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) speed.add(Double.parseDouble(s.trim()));
                                    break;
                                case "pathSpeedIsSpeed":
                                    if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) isSpeed.add(Boolean.parseBoolean(s.trim()));
                                    break;
                            }
                        }
                        BossPhase bp = new BossPhase(threshold, movType, delay);
                        bp.projectileCount = count;
                        bp.angleBetweenProjectiles = angle;
                        bp.framesBetweenProjectiles = framesBetween;
                        bp.targetType = targetType;
                        bp.projectileType = projType;
                        bp.projectileEffects = parseEffects(effect);
                        bp.projectileThrowSpeed = throwSpeed;

                        bp.pathX = absX;
                        bp.pathY = absY;
                        bp.pathSpeed = speed;
                        bp.pathSpeedIsSpeed = isSpeed;
                        boss.phases.add(bp);
                    }
                }
                if(boss.phases.isEmpty()){
                    boss.phases.add(new BossPhase(1.0, BossPhase.MovementType.RUSH, 60));
                }
                if(gameCanvas.getMovement() != null && gameCanvas.getMovement().bosses != null){
                    gameCanvas.getMovement().bosses.add(boss);
                }
            }
        }
    }

    private void loadAllLevels(){
        migrateLegacyFiles();
        if(gameCanvas.getGameObjects() != null) gameCanvas.getGameObjects().clear();
        if(gameCanvas.getMovement() != null){
            gameCanvas.getMovement().getEnemies().clear();
            gameCanvas.getMovement().worldItems.clear();
        }

        java.io.File dir = new java.io.File("src");
        if(dir.exists() && dir.isDirectory()){
            java.io.File[] files = dir.listFiles((d, name) -> name.matches("level\\d+\\.json"));
            if(files != null){
                for(java.io.File file : files){
                    String name = file.getName();
                    try{
                        int mapID = Integer.parseInt(name.replaceAll("\\D+", ""));
                        String content = new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                        processImportJsonIntoMap(content, mapID);
                    }catch(Exception e){
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private String getLevelPath(int mapID){
        return "src/level" + mapID + ".json";
    }

    private String serializeLevelJson(int targetMapID){
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        boolean first = true;

        if(gameCanvas.getGameObjects() != null){
            for(GameObject obj : gameCanvas.getGameObjects()){
                if(obj.mapID == targetMapID){
                    if(!first) sb.append(",\n");
                    first = false;
                    String jsonStr = String.format("  {\"kind\":\"object\", \"x\":%d, \"y\":%d, \"width\":%d, \"height\":%d, \"type\":\"%s\", \"isTriggered\":%b, " +
                        "\"triggeredX\":%d, \"triggeredY\":%d, \"triggeredDisplay\":%b, \"triggeredBy\":%d, \"activatesChannel\":%d, " +
                        "\"time\":%d, \"timeElapsed\":%d, \"move\":\"%s\", \"returnReverse\":%b, \"moveX\":%d, \"moveY\":%d, \"triggerMoveX\":%d, \"triggerMoveY\":%d, " +
                        "\"pathX\":%s, \"pathY\":%s, \"pathSpeed\":%s, \"pathSpeedIsSpeed\":%s, " +
                        "\"triggeredPathX\":%s, \"triggeredPathY\":%s, \"triggeredPathSpeed\":%s, \"triggeredPathSpeedIsSpeed\":%s}", 
                        obj.x, obj.y, obj.width, obj.height, obj.type.name(), obj.isTriggered, 
                        obj.triggeredX, obj.triggeredY, obj.triggeredDisplay, obj.triggeredBy, obj.activatesChannel,
                        obj.time, obj.timeElapsed, obj.move.name(), obj.returnReverse, obj.moveX, obj.moveY, obj.triggerMoveX, obj.triggerMoveY,
                        obj.pathX.toString(), obj.pathY.toString(), obj.pathSpeed.toString(), obj.pathSpeedIsSpeed.toString(),
                        obj.triggeredPathX.toString(), obj.triggeredPathY.toString(), obj.triggeredPathSpeed.toString(), obj.triggeredPathSpeedIsSpeed.toString()
                    );
                    sb.append(jsonStr); 
                }
            }
        }
        if(gameCanvas.getMovement() != null && gameCanvas.getMovement().getEnemies() != null){
            for(Enemy e : gameCanvas.getMovement().getEnemies()){
                if(e.mapID == targetMapID){
                    if(!first) sb.append(",\n");
                    first = false;
                    double initialSpeed = (e instanceof FlyingEnemy) ? ((FlyingEnemy) e).getXSpeed() : e.baseSpeed;
                    String jsonStr;
                    if(e instanceof FlyingEnemy){
                        FlyingEnemy fe = (FlyingEnemy) e;
                        jsonStr = String.format("  {\"kind\":\"enemy\", \"x\":%d, \"y\":%d, \"width\":%d, \"height\":%d, \"velX\":%.4f, \"xRange\":%.2f, \"yRange\":%.2f, \"maxHealth\":%.2f, \"regeneration\":%.2f, \"hasPathfinding\":%b, \"damage\":%.2f, \"type\":\"%s\"}", 
                           e.startX, e.startY, e.width, e.height, initialSpeed, fe.getXRange(), fe.getYRange(), e.maxHealth, e.regeneration, e.hasPathfinding, e.damage, e.type);
                    } else if (e instanceof JumpingEnemy) {
                        JumpingEnemy je = (JumpingEnemy) e;
                        jsonStr = String.format("  {\"kind\":\"enemy\", \"x\":%d, \"y\":%d, \"width\":%d, \"height\":%d, \"velX\":%.4f, \"jumpHeight\":%.4f, \"intervalMax\":%d, \"intervalMin\":%d, \"maxHealth\":%.2f, \"regeneration\":%.2f, \"hasPathfinding\":%b, \"damage\":%.2f, \"type\":\"%s\"}", 
                           e.startX, e.startY, e.width, e.height, initialSpeed, je.getJumpHeight(), je.getIntervalMax(), je.getIntervalMin(), e.maxHealth, e.regeneration, e.hasPathfinding, e.damage, e.type);
                    } else {
                        jsonStr = String.format("  {\"kind\":\"enemy\", \"x\":%d, \"y\":%d, \"width\":%d, \"height\":%d, \"velX\":%.4f, \"maxHealth\":%.2f, \"regeneration\":%.2f, \"hasPathfinding\":%b, \"damage\":%.2f, \"type\":\"%s\"}", 
                           e.startX, e.startY, e.width, e.height, initialSpeed, e.maxHealth, e.regeneration, e.hasPathfinding, e.damage, e.type);
                    }
                    sb.append(jsonStr);
                }
            }
        }
        if(gameCanvas.getMovement() != null && gameCanvas.getMovement().worldItems != null){
            for(Item item : gameCanvas.getMovement().worldItems){
                if(item.mapID == targetMapID){
                    if(!first) sb.append(",\n");
                    first = false;
                    String jsonStr = String.format("  {\"kind\":\"item\", \"name\":\"%s\", \"type\":\"%s\", \"colorRGB\":%d, \"x\":%d, \"y\":%d, \"width\":%d, \"height\":%d, \"effects\":\"%s\", \"reverseDirection\":\"%b\", \"attackX\":%s, \"attackY\":%s, \"speed\":%s, \"isSpeed\":%s, \"moveWithPlayer\":%b, \"isProjectile\":%b, \"throwSpeed\":%.2f, \"projectileGravity\":%.2f}", 
                            item.name, item.type.name(), item.color.getRGB(), item.startX, item.startY, item.width, item.height, serializeEffects(item.effects), item.reverseDirection,
                            item.attackX != null ? item.attackX.toString() : "[]",
                            item.attackY != null ? item.attackY.toString() : "[]",
                            item.speed != null ? item.speed.toString() : "[]",
                            item.isSpeed != null ? item.isSpeed.toString() : "[]",
                            item.moveWithPlayer,
                            item.isProjectile, item.throwSpeed, item.projectileGravity);
                    sb.append(jsonStr);
                }
            }
        }
        if(gameCanvas.getMovement() != null && gameCanvas.getMovement().bosses != null){
            for(Boss b : gameCanvas.getMovement().bosses){
                if(b.mapID == targetMapID){
                    if(!first) sb.append(",\n");
                    first = false;
                    StringBuilder phasesJson = new StringBuilder("[");
                    for(int i = 0; i < b.phases.size(); i++){
                        BossPhase bp = b.phases.get(i);
                        if(i > 0) phasesJson.append(",");
                        phasesJson.append(String.format("{\"threshold\":%.2f, \"movement\":\"%s\", \"delay\":%d, \"count\":%d, \"angle\":%.2f, \"framesBetween\":%d, \"target\":\"%s\", \"projType\":\"%s\", \"effects\":\"%s\", \"projThrowSpeed\":\"%2f\", \"pathX\":%s, \"pathY\":%s, \"pathSpeed\":%s, \"pathSpeedIsSpeed\":%s}",
                                bp.healthPercentThreshold, bp.movementType.name(), bp.timingDelayFrames, bp.projectileCount, bp.angleBetweenProjectiles, bp.framesBetweenProjectiles, bp.targetType.name(), bp.projectileType.name(), serializeEffects(bp.projectileEffects), bp.projectileThrowSpeed,
                                bp.pathX.toString(), bp.pathY.toString(), bp.pathSpeed.toString(), bp.pathSpeedIsSpeed.toString()));
                    }
                    phasesJson.append("]");
                    String jsonStr = String.format("  {\"kind\":\"boss\", \"name\":\"%s\", \"x\":%d, \"y\":%d, \"width\":%d, \"height\":%d, \"health\":%.2f, \"damage\":%.2f, \"boundaryX\":%d, \"boundaryY\":%d, \"boundaryW\":%d, \"boundaryH\":%d, \"phases\":%s}",
                        b.name, b.startX, b.startY, b.width, b.height, b.maxHealth, b.damage, b.boundary.x, b.boundary.y, b.boundary.width, b.boundary.height, phasesJson.toString());
                    sb.append(jsonStr);
                }
            }
        }
        sb.append("\n]");
        return sb.toString();
    }

    private void saveLevelManual(int mapID){
        String jsonContent = serializeLevelJson(mapID);
        String filePath = getLevelPath(mapID);
        try(java.io.FileWriter writer = new java.io.FileWriter(filePath)){
            writer.write(jsonContent);
        }catch(java.io.IOException e){
            e.printStackTrace();
        }
    }

    private void loadLevelManual(int mapID){
        java.io.File file = new java.io.File(getLevelPath(mapID));

        if(!file.exists()){
            migrateLegacyFiles();
        }

        if(file.exists()){
            if(gameCanvas.getGameObjects() != null) gameCanvas.getGameObjects().removeIf(obj -> obj.mapID == mapID);
            if(gameCanvas.getMovement() != null){
                if(gameCanvas.getMovement().getEnemies() != null) gameCanvas.getMovement().getEnemies().removeIf(e -> e.mapID == mapID);
                if(gameCanvas.getMovement().worldItems != null) gameCanvas.getMovement().worldItems.removeIf(i -> i.mapID == mapID);
            }
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder content = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null){
                    content.append(line);
                }
                processImportJsonIntoMap(content.toString(), mapID);
            }catch(Exception e){}
        }
    }

    private void migrateLegacyFiles(){
        java.io.File legacyLevels = new java.io.File("src/levels.json");
        java.io.File legacyEnemies = new java.io.File("src/enemies.json");
        java.io.File legacyItems = new java.io.File("src/items.json");

        if(legacyLevels.exists() || legacyEnemies.exists() || legacyItems.exists()){
            if(legacyLevels.exists()){
                try{
                    String content = new String(java.nio.file.Files.readAllBytes(legacyLevels.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                    processImportJsonIntoMap(content, -1, "object");
                }catch(Exception e){ e.printStackTrace();}
            }
            if(legacyEnemies.exists()){
                try{
                    String content = new String(java.nio.file.Files.readAllBytes(legacyEnemies.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                    processImportJsonIntoMap(content, -1, "enemy");
                }catch(Exception e){ e.printStackTrace();}
            }
            if(legacyItems.exists()){
                try{
                    String content = new String(java.nio.file.Files.readAllBytes(legacyItems.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                    processImportJsonIntoMap(content, -1, "item");
                }catch(Exception e){ e.printStackTrace();}
            }

            java.util.Set<Integer> activeMaps = new java.util.HashSet<>();
            if(gameCanvas.getGameObjects() != null) for (GameObject o : gameCanvas.getGameObjects()) {
                activeMaps.add(o.mapID);
            }
            if(gameCanvas.getMovement() != null){
                if(gameCanvas.getMovement().getEnemies() != null) for (Enemy e : gameCanvas.getMovement().getEnemies()) activeMaps.add(e.mapID);
                if(gameCanvas.getMovement().worldItems != null) for (Item i : gameCanvas.getMovement().worldItems) activeMaps.add(i.mapID);
            }

            for(int mID : activeMaps){
                saveLevelManual(mID);
            }

            if(legacyLevels.exists()) legacyLevels.renameTo(new java.io.File("src/levels.json.bak"));
            if(legacyEnemies.exists()) legacyEnemies.renameTo(new java.io.File("src/enemies.json.bak"));
            if(legacyItems.exists()) legacyItems.renameTo(new java.io.File("src/items.json.bak"));

            // legacyLevels.delete();
            // legacyEnemies.delete();
            // legacyItems.delete();
            // System.out.println();
        }
    }

    private String generateExportJson(){
        return serializeLevelJson(activeEditingMapID);
    }

    private void processImportJson(String jsonStringData){
        if(jsonStringData == null || jsonStringData.trim().isEmpty()) return;
        processImportJsonIntoMap(jsonStringData, activeEditingMapID);
        gameCanvas.loadLevel(activeEditingMapID);
        gameCanvas.repaint();
    }

    private String serializeEffects(Map<ItemRegistry.Effect, Double> effectsMap){
        if(effectsMap == null || effectsMap.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int idx = 0;
        for(Map.Entry<ItemRegistry.Effect, Double> entry : effectsMap.entrySet()){
            if(idx > 0) sb.append(";");
            sb.append(entry.getKey().name()).append(":").append(entry.getValue());
            idx++;
        }
        return sb.toString();
    }

    private java.util.Map<ItemRegistry.Effect, Double> parseEffects(String effectsStr){
        java.util.Map<ItemRegistry.Effect, Double> map = new java.util.LinkedHashMap<>();
        if(effectsStr != null && !effectsStr.isEmpty() && !effectsStr.equals("null") && !effectsStr.equals("[]")){
            effectsStr = effectsStr.replace("\"", "").trim();
            String[] pairs = effectsStr.split("[,;]");
            for(String p : pairs){
                String[] kv = p.split(":");
                if(kv.length == 2){
                    try{
                        String keyName = kv[0].trim().toUpperCase();
                        double val = Double.parseDouble(kv[1].trim());
                        for(ItemRegistry.Effect fx : ItemRegistry.Effect.values()){
                            if(fx.name().equalsIgnoreCase(keyName)){
                                map.put(fx, val);
                                break;
                            }
                        }
                    }catch(Exception e){}
                }
            }
        }
        return map;
    }

    private void showBossConfigDialog(Boss boss){
        this.propertyEditingBoss = boss;
        JDialog bossDialog = new JDialog(this, "Configure Boss Properties", false);
        bossDialog.setLayout(new BorderLayout());
        bossDialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(15, 15, 15,15));

        JPanel formPanel = new JPanel(new GridLayout(0, 2, 10, 10));
        JTextField txtName = new JTextField(boss.name);
        JTextField txtHealth = new JTextField(String.valueOf(boss.maxHealth));
        JTextField txtDamage = new JTextField(String.valueOf(boss.damage));
        JTextField txtWidth = new JTextField(String.valueOf(boss.width));
        JTextField txtHeight = new JTextField(String.valueOf(boss.height));
        
        JTextField txtBoundX = new JTextField(String.valueOf(boss.boundary.x));
        JTextField txtBoundY = new JTextField(String.valueOf(boss.boundary.y));
        JTextField txtBoundW = new JTextField(String.valueOf(boss.boundary.width));
        JTextField txtBoundH = new JTextField(String.valueOf(boss.boundary.height));
        
        formPanel.add(new JLabel("Boss Name:")); formPanel.add(txtName);
        formPanel.add(new JLabel("Boss Health:")); formPanel.add(txtHealth);
        formPanel.add(new JLabel("Boss Damage:")); formPanel.add(txtDamage);
        formPanel.add(new JLabel("Boss Width:")); formPanel.add(txtWidth);
        formPanel.add(new JLabel("Boss Height")); formPanel.add(txtHeight);
        formPanel.add(new JLabel("Boundary X:")); formPanel.add(txtBoundX);
        formPanel.add(new JLabel("Boundary Y:")); formPanel.add(txtBoundY);
        formPanel.add(new JLabel("Boundary Width:")); formPanel.add(txtBoundW);
        formPanel.add(new JLabel("Boundary Height")); formPanel.add(txtBoundH);

        JButton btnPhaseEditor = new JButton("Edit Phases & Projectiles");
        btnPhaseEditor.addActionListener(e -> showBossPhasesDialog(boss));
        formPanel.add(new JLabel("Phases:")); formPanel.add(btnPhaseEditor);

        JButton btnSaveTemplate = new JButton("Save as Template");
        btnSaveTemplate.addActionListener(e -> {
            try{
                boss.name = txtName.getText().trim();
                boss.maxHealth = Double.parseDouble(txtHealth.getText().trim());
                boss.damage = Double.parseDouble(txtDamage.getText().trim());
                boss.width = Integer.parseInt(txtWidth.getText().trim());
                boss.height = Integer.parseInt(txtHeight.getText().trim());
                boss.boundary = new Rectangle(
                    Integer.parseInt(txtBoundX.getText().trim()),
                    Integer.parseInt(txtBoundY.getText().trim()),
                    Integer.parseInt(txtBoundW.getText().trim()),
                    Integer.parseInt(txtBoundH.getText().trim())
                );
                saveBossTemplateManual(boss, "src/savedObjects.json");
            }catch(NumberFormatException ignored){}
        });

        

        JButton btnConfirm = new JButton("Confirm");
        btnConfirm.addActionListener(e -> {
            saveStateForUndo();
            boss.name = txtName.getText().trim();
            boss.maxHealth = Double.parseDouble(txtHealth.getText().trim());
            boss.currentHealth = boss.maxHealth;
            boss.damage = Double.parseDouble(txtDamage.getText().trim());
            boss.width = Integer.parseInt(txtWidth.getText().trim());
            boss.height = Integer.parseInt(txtHeight.getText().trim());
            boss.boundary = new Rectangle(
                Integer.parseInt(txtBoundX.getText().trim()),
                Integer.parseInt(txtBoundY.getText().trim()),
                Integer.parseInt(txtBoundW.getText().trim()),
                Integer.parseInt(txtBoundH.getText().trim())
            );
            bossDialog.dispose();
            gameCanvas.repaint(); 
        });
        
        JPanel bottomPanel = new JPanel();
        bottomPanel.add(btnSaveTemplate);
        bottomPanel.add(btnConfirm);
        bossDialog.add(bottomPanel, BorderLayout.SOUTH);

        bossDialog.add(formPanel, BorderLayout.CENTER);
        // bossDialog.add(btnConfirm, BorderLayout.SOUTH);
        bossDialog.pack();
        bossDialog.setLocationRelativeTo(this);
        bossDialog.setVisible(true);
    }

    private void showBossPhasesDialog(Boss boss){
        JDialog phaseDialog = new JDialog(this, "Boss phases & Projectiles", true);
        phaseDialog.setLayout(new BorderLayout());
        phaseDialog.setSize(500, 600);

        DefaultListModel<String> phaseListModel = new DefaultListModel<>();
        for(int i = 0; i < boss.phases.size(); i++){
            phaseListModel.addElement("Phase " + (i + 1) + " (Threshold: " + boss.phases.get(i).healthPercentThreshold + ")");
        }
        JList<String> listPhases = new JList<>(phaseListModel);

        JPanel detailsPanel = new JPanel(new BorderLayout(5, 5));
        JPanel formGrid = new JPanel(new GridLayout(0, 2, 5, 5));


        JTextField txtThreshold = new JTextField();
        JComboBox<BossPhase.MovementType> cmbMovement = new JComboBox<>(BossPhase.MovementType.values());
        JTextField txtDelay = new JTextField();
        JTextField txtProjCount = new JTextField();
        JTextField txtAngle = new JTextField();
        JTextField txtFramesBetweenProj = new JTextField();
        JComboBox<BossPhase.TargetType> cmbTarget = new JComboBox<>(BossPhase.TargetType.values());
        JComboBox<BossPhase.ProjectileType> cmbProjType = new JComboBox<>(BossPhase.ProjectileType.values());
        JTextField txtThrowSpeed = new JTextField();

        formGrid.add(new JLabel("Health Threshold (0.0 - 1.0:")); formGrid.add(txtThreshold);
        formGrid.add(new JLabel("Movement Type:")); formGrid.add(cmbMovement);
        formGrid.add(new JLabel("Timing Delay (frames):")); formGrid.add(txtDelay);
        formGrid.add(new JLabel("Projectile Count:")); formGrid.add(txtProjCount);
        formGrid.add(new JLabel("Angle Between Projectiles (radians):")); formGrid.add(txtAngle);
        formGrid.add(new JLabel("Frames Between Projectiles:")); formGrid.add(txtFramesBetweenProj);
        formGrid.add(new JLabel("Target Type:")); formGrid.add(cmbTarget);
        formGrid.add(new JLabel("Projectile Type:")); formGrid.add(cmbProjType);
        formGrid.add(new JLabel("Projectile Throw Speed:")); formGrid.add(txtThrowSpeed);

        JButton btnEditWaypoints = new JButton("Edit Phase Waypoints");
        formGrid.add(new JLabel("Waypoints:")); formGrid.add(btnEditWaypoints);

        detailsPanel.add(formGrid, BorderLayout.NORTH);

        JPanel effectsPanel = new JPanel(new BorderLayout(5, 5));
        effectsPanel.setBorder(BorderFactory.createTitledBorder("Projectile Effects Manager"));

        JPanel effectInputRow = new JPanel(new GridLayout(1, 4, 5, 0));
        JComboBox<ItemRegistry.Effect> cmbEffectType = new JComboBox<>(ItemRegistry.getEffects());
        JTextField txtEffectVal = new JTextField(5);
        JButton btnAddOrUpdateEffect = new JButton("Set Effect");
        JButton btnRemoveEffect = new JButton("Remove Selected");

        effectInputRow.add(cmbEffectType);
        effectInputRow.add(txtEffectVal);
        effectInputRow.add(btnAddOrUpdateEffect);
        effectInputRow.add(btnRemoveEffect);

        DefaultListModel<String> effectListModel = new DefaultListModel<>();
        JList<String> lstEffects = new JList<>(effectListModel);
        JScrollPane effectScrollPane = new JScrollPane(lstEffects);
        effectScrollPane.setPreferredSize(new Dimension(200, 90));

        effectsPanel.add(effectInputRow, BorderLayout.NORTH);
        effectsPanel.add(effectScrollPane, BorderLayout.CENTER);

        detailsPanel.add(effectsPanel, BorderLayout.CENTER);


        final int[] lastSelectedIndex = {-1};
        final Map<ItemRegistry.Effect, Double>[] activePhaseEffects = new Map[]{new java.util.LinkedHashMap<>()};
        
        Runnable refreshEffectList = () -> {
            effectListModel.clear();
            if(activePhaseEffects[0] != null){
                for(Map.Entry<ItemRegistry.Effect, Double> entry : activePhaseEffects[0].entrySet()){
                    effectListModel.addElement(entry.getKey().name() + " : " + entry.getValue());
                }
            }
        };

        btnAddOrUpdateEffect.addActionListener(ae -> {
            ItemRegistry.Effect selectedType= (ItemRegistry.Effect) cmbEffectType.getSelectedItem();
            String val = txtEffectVal.getText().trim();
            if(!val.isEmpty() && activePhaseEffects[0] != null){
                try{
                    activePhaseEffects[0].put(selectedType, Double.parseDouble(val));
                    refreshEffectList.run();
                    txtEffectVal.setText("");
                }catch(NumberFormatException ignore){}
            }
        });

        btnRemoveEffect.addActionListener(ae -> {
            String selectedItemStr = lstEffects.getSelectedValue();
            if(selectedItemStr != null && activePhaseEffects[0] != null){
                String key = selectedItemStr.split(":")[0].trim();
                activePhaseEffects[0].remove(ItemRegistry.Effect.valueOf(key));
                refreshEffectList.run();
            }
        });

        java.util.function.Consumer<Integer> savePhaseData = (idx) -> {
            if(idx >= 0 && idx < boss.phases.size()){
                BossPhase bp = boss.phases.get(idx);
                try{
                    bp.healthPercentThreshold = Double.parseDouble(txtThreshold.getText().trim());
                    bp.movementType = (BossPhase.MovementType) cmbMovement.getSelectedItem();
                    bp.timingDelayFrames = Integer.parseInt(txtDelay.getText().trim());
                    bp.projectileCount = Integer.parseInt(txtProjCount.getText().trim());
                    bp.angleBetweenProjectiles = Double.parseDouble(txtAngle.getText().trim());
                    bp.framesBetweenProjectiles = Integer.parseInt(txtFramesBetweenProj.getText().trim());
                    bp.targetType = (BossPhase.TargetType) cmbTarget.getSelectedItem();
                    bp.projectileType = (BossPhase.ProjectileType) cmbProjType.getSelectedItem();
                    bp.projectileThrowSpeed = Double.parseDouble(txtThrowSpeed.getText().trim());
                    if(activePhaseEffects[0] != null){
                        bp.projectileEffects = new java.util.LinkedHashMap<>(activePhaseEffects[0]);
                    }
                }catch(NumberFormatException ignored){}
            }
        };

        listPhases.addListSelectionListener(e -> {
            if(e.getValueIsAdjusting()) return;
            int prevIdx = lastSelectedIndex[0];
            int newIdx = listPhases.getSelectedIndex();

            if(prevIdx != -1 && prevIdx < boss.phases.size()){
                savePhaseData.accept(prevIdx);
            }

            if(newIdx >= 0 && newIdx < boss.phases.size()){
                BossPhase bp = boss.phases.get(newIdx);
                txtThreshold.setText(String.valueOf(bp.healthPercentThreshold));
                cmbMovement.setSelectedItem(bp.movementType);
                txtDelay.setText(String.valueOf(bp.timingDelayFrames));
                txtProjCount.setText(String.valueOf(bp.projectileCount));
                txtAngle.setText(String.valueOf(bp.angleBetweenProjectiles));
                txtFramesBetweenProj.setText(String.valueOf(bp.framesBetweenProjectiles));
                cmbTarget.setSelectedItem(bp.targetType);
                cmbProjType.setSelectedItem(bp.projectileType);
                // txtProjEffects.setText(serializeEffects(bp.projectileEffects));

                activePhaseEffects[0] = new java.util.LinkedHashMap<>(bp.projectileEffects != null ? bp.projectileEffects : new java.util.HashMap<>());
                refreshEffectList.run();

                lastSelectedIndex[0] = newIdx;
                boss.currentPhaseIndex = newIdx;
                if(gameCanvas != null) gameCanvas.repaint();
            }
        });

        btnEditWaypoints.addActionListener(e -> {
            int idx = listPhases.getSelectedIndex();
            if(idx >= 0 && idx < boss.phases.size()){
                savePhaseData.accept(idx);
                showBossWaypointDialog(boss.phases.get(idx), phaseDialog);
            }
        });

        JButton btnAddPhase = new JButton("Add Phase");
        btnAddPhase.addActionListener(e ->{
            int idx = listPhases.getSelectedIndex();
            if(idx != -1) savePhaseData.accept(idx);

            BossPhase newBp = new BossPhase(0.5, BossPhase.MovementType.WAYPOINTS, 60);
            boss.phases.add(newBp);
            phaseListModel.addElement("Phase " + boss.phases.size());
            listPhases.setSelectedIndex(boss.phases.size() - 1);
        });

        JButton btnSavePhase = new JButton("Save Current Phase");
        btnSavePhase.addActionListener(e ->{
            int idx = listPhases.getSelectedIndex();
            if(idx >= 0 && idx < boss.phases.size()){
                savePhaseData.accept(idx);
                phaseDialog.dispose();
            }
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.add(btnAddPhase);
        bottomPanel.add(btnSavePhase);

        phaseDialog.add(new JScrollPane(listPhases), BorderLayout.WEST);
        phaseDialog.add(detailsPanel, BorderLayout.CENTER);
        phaseDialog.add(bottomPanel, BorderLayout.SOUTH);
        phaseDialog.setLocationRelativeTo(this);
        if(phaseListModel.getSize() > 0) listPhases.setSelectedIndex(0);
        phaseDialog.setVisible(true);
    }

    private void showBossWaypointDialog(BossPhase phase, Window parent){
        JDialog wpDialog = new JDialog(parent, "Phhase Waypoints", Dialog.ModalityType.APPLICATION_MODAL);
        wpDialog.setLayout(new BorderLayout());
        wpDialog.setSize(400, 400);

        DefaultListModel<String> wpModel = new DefaultListModel<>();
        for(int i = 0; i < phase.pathX.size(); i++){
            wpModel.addElement(String.format("Waypoint %d: (%d, %d)", i+ 1, phase.pathX.get(i), phase.pathY.get(i)));
        }
        JList<String> listWp = new JList<>(wpModel);

        JPanel editPanel = new JPanel(new GridLayout(0, 2, 5, 5));
        JTextField txtX = new JTextField();
        JTextField txtY = new JTextField();
        JTextField txtSpd = new JTextField();
        JComboBox<String> cmbIsSpd = new JComboBox<>(new String[]{"Speed (px/f)", "Time (frames)"});

        editPanel.add(new JLabel("X:")); editPanel.add(txtX);
        editPanel.add(new JLabel("Y:")); editPanel.add(txtY);
        editPanel.add(new JLabel("Speed/Time Val:")); editPanel.add(txtSpd);
        editPanel.add(new JLabel("Type:")); editPanel.add(cmbIsSpd);

        listWp.addListSelectionListener(e -> {
            int idx = listWp.getSelectedIndex();
            if(idx >= 0 && idx < phase.pathX.size()){
                txtX.setText(String.valueOf(phase.pathX.get(idx)));
                txtY.setText(String.valueOf(phase.pathY.get(idx)));
                txtSpd.setText(String.valueOf(phase.pathSpeed.get(idx)));
                cmbIsSpd.setSelectedIndex(phase.pathSpeedIsSpeed.get(idx) ? 0 : 1);
            }
        });

        JButton btnAdd = new JButton("Add Waypoint");
        btnAdd.addActionListener(e -> {
            phase.pathX.add(100);
            phase.pathY.add(100);
            phase.pathSpeed.add(2.0);
            phase.pathSpeedIsSpeed.add(true);
            wpModel.addElement(String.format("Waypoint %d: (100, 100)", phase.pathX.size()));
            listWp.setSelectedIndex(phase.pathX.size() - 1);
        });

        JButton btnRemove = new JButton("Remove Waypoint");
        btnRemove.addActionListener(e -> {
            int idx = listWp.getSelectedIndex();
            if(idx >= 0 && idx < phase.pathX.size()){
                phase.pathX.remove(idx);
                phase.pathY.remove(idx);
                if(idx < phase.pathSpeed.size()) phase.pathSpeed.remove(idx);
                if(idx < phase.pathSpeedIsSpeed.size()) phase.pathSpeedIsSpeed.remove(idx);
                wpModel.remove(idx);
                if(wpModel.getSize() > 0) listWp.setSelectedIndex(Math.max(0, idx - 1));
                gameCanvas.repaint();
            }
        });

        JButton btnSave = new JButton("Save Waypoint");
        btnSave.addActionListener(e -> {
            int idx = listWp.getSelectedIndex();
            if(idx >= 0 && idx < phase.pathX.size()){
                try{
                    phase.pathX.set(idx, Integer.parseInt(txtX.getText().trim()));
                    phase.pathY.set(idx, Integer.parseInt(txtY.getText().trim()));
                    phase.pathSpeed.set(idx, Double.parseDouble(txtSpd.getText().trim()));
                    phase.pathSpeedIsSpeed.set(idx, cmbIsSpd.getSelectedIndex() == 0);
                    wpModel.set(idx, String.format("Waypoint %d: (%d, %d)", idx + 1, phase.pathX.get(idx), phase.pathY.get(idx)));
                    phase.movementType = BossPhase.MovementType.WAYPOINTS;
                    gameCanvas.repaint();
                    wpDialog.dispose();
                }catch(NumberFormatException ignored){}
            }
        });

        JPanel bp = new JPanel();
        bp.add(btnAdd); bp.add(btnRemove); bp.add(btnSave);
        wpDialog.add(new JScrollPane(listWp), BorderLayout.WEST);
        wpDialog.add(editPanel, BorderLayout.CENTER);
        wpDialog.add(bp, BorderLayout.SOUTH);
        wpDialog.setLocationRelativeTo(parent);
        if(wpModel.getSize() > 0) listWp.setSelectedIndex(0);
        wpDialog.setVisible(true);
    }

    private java.util.List<String> getBossTemplates(){
        java.util.List<String> result = new java.util.ArrayList<>();
        result.add("Default Boss");

        java.io.File file = new java.io.File("src/savedObjects.json");
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null) sb.append(line);
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")) content = content.substring(1, content.length() - 1).trim();
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        String jsonBlock = "{" + p.replace("{", "").replace("}", "") + "}";
                        if(jsonBlock.contains("\"kind\":\"boss\"")){
                            int nameIdx = jsonBlock.indexOf("\"name\":\"");
                            if(nameIdx != -1){
                                int start = nameIdx + 8;
                                int end = jsonBlock.indexOf("\"", start);
                                if(end != -1){
                                    String name = jsonBlock.substring(start, end);
                                    if(!result.contains(name)) result.add(name);
                                }
                            }
                        }
                    }
                }
            }catch(IOException ignore){}
        }
        return result;
    }

    private void saveBossTemplateManual(Boss b, String filePath){
        java.io.File file = new java.io.File(filePath);
        ArrayList<String> existing = new ArrayList<>();
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null) sb.append(line);
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")) content = content.substring(1, content.length() - 1).trim();
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts) existing.add("{" + p.replace("{", "").replace("}", "") + "}");
                }
            }catch(IOException ignore){}
        }
        StringBuilder phasesJson = new StringBuilder("[");
        for(int i = 0; i < b.phases.size(); i++){
            BossPhase bp = b.phases.get(i);
            if(i > 0) phasesJson.append(",");
            ArrayList<Integer> relX = new ArrayList<>();
            ArrayList<Integer> relY = new ArrayList<>();
            for(int w = 0; w < bp.pathX.size(); w++){
                relX.add(bp.pathX.get(w) - b.x);
                relY.add(bp.pathY.get(w) - b.y);
            }
            phasesJson.append(String.format("{\"threshold\":%.2f, \"movement\":\"%s\", \"delay\":%d, \"count\":%d, \"angle\":%.2f, \"framesBetween\":%d, \"target\":\"%s\", \"projType\":\"%s\", \"effects\":\"%s\", \"effects\":\"%f2\", \"pathX\":%s, \"pathY\":%s, \"pathSpeed\":%s, \"pathSpeedIsSpeed\":%s}",
                    bp.healthPercentThreshold, bp.movementType.name(), bp.timingDelayFrames, bp.projectileCount, bp.angleBetweenProjectiles, bp.framesBetweenProjectiles, bp.targetType.name(), bp.projectileType.name(), serializeEffects(bp.projectileEffects), bp.projectileThrowSpeed,
                    relX.toString(), relY.toString(), bp.pathSpeed.toString(), bp.pathSpeedIsSpeed.toString()));
        }
        phasesJson.append("]");

        String jsonStr = String.format("{\"kind\":\"boss\", \"name\":\"%s\", \"width\":%d, \"height\":%d, \"health\":%.2f, \"damage\":%.2f, \"boundaryX\":%d, \"boundaryY\":%d, \"boundaryW\":%d, \"boundaryH\":%d, \"phases\":%s}",
                b.name, b.width, b.height, b.maxHealth, b.damage, b.boundary.x, b.boundary.y, b.boundary.width, b.boundary.height, phasesJson.toString());

        existing.add(jsonStr);

        try(java.io.FileWriter writer = new java.io.FileWriter(filePath)){
            writer.write("[\n");
            for(int i = 0; i < existing.size(); i++){
                writer.write(" " + existing.get(i));
                if(i < existing.size() -1) writer.write(",\n");
                else writer.write("\n");
            }
            writer.write("]");
        }catch(IOException ignored){}
    }

    private Boss createBossFromTemplate(String templateName, int x, int y, int mapID){
        if(templateName.equalsIgnoreCase("Default Boss")){
            Boss b = new Boss("Boss", x, y, 64, 64, 500, 15, mapID, new Rectangle(x - 300, y - 300, 600, 600));
            b.phases.add(new BossPhase(1.0, BossPhase.MovementType.RUSH, 60));
            return b;
        }

        java.io.File file = new java.io.File("src/savedObjects.json");
        if(file.exists()){
            try(java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))){
                StringBuilder sb = new StringBuilder();
                String line;
                while((line = reader.readLine()) != null) sb.append(line);
                String content = sb.toString().trim();
                if(content.startsWith("[") && content.endsWith("]")) content = content.substring(1, content.length() - 1);
                if(!content.isEmpty()){
                    String[] parts = content.split("\\},\\s*\\{");
                    for(String p : parts){
                        String jsonBlock = "{" + p.replace("{", "").replace("}", "") + "}";
                        if(jsonBlock.contains("\"kind\":\"boss\"") && jsonBlock.contains("\"name\":\"" + templateName + "\"")){
                            String name = templateName;
                            int width = 64, height = 64, bx = x - 300, by = y - 300, bw = 600, bh = 600;
                            double health = 500.0, damage = 15.0;
                            String phasesStr = "";

                            // Parse simple properties
                            for(String prop : jsonBlock.replace("{","").replace("}","").split(",(?![^\\[]*\\])(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")){
                                int colon = prop.indexOf(":");
                                if(colon == -1) continue;
                                String k = prop.substring(0, colon).replace("\"", "").trim();
                                String v = prop.substring(colon + 1).replace("\"", "").trim();
                                switch(k){
                                    case "width": width = Integer.parseInt(v); break;
                                    case "height": height = Integer.parseInt(v); break;
                                    case "health": health = Double.parseDouble(v); break;
                                    case "damage": damage = Double.parseDouble(v); break;
                                    case "boundaryX": bx = Integer.parseInt(v); break;
                                    case "boundaryY": by = Integer.parseInt(v); break;
                                    case "boundaryW": bw = Integer.parseInt(v); break;
                                    case "boundaryH": bh = Integer.parseInt(v); break;
                                    case "phases": phasesStr = v; break;
                                }
                            }

                            Rectangle bRect = new Rectangle(bx, by, bw, bh);
                            Boss boss = new Boss(name, x, y, width, height, health, damage, mapID, bRect);
                            boss.phases.clear();

                            if(!phasesStr.isEmpty() && !phasesStr.equals("[]")){
                                String trimmedPhases = phasesStr.replace("[", "").replace("]", "").trim();
                                String[] phaseBlocks = trimmedPhases.split("\\},\\s*\\{");
                                for(String pb : phaseBlocks){
                                    String pBlock = "{" + pb.replace("{", "").replace("}", "") + "}";
                                    double threshold = 1.0;
                                    BossPhase.MovementType movType = BossPhase.MovementType.RUSH;
                                    int delay = 60, count = 1, framesBetween = 5;
                                    double angle = 0.0;
                                    BossPhase.TargetType targetType = BossPhase.TargetType.PLAYER;
                                    BossPhase.ProjectileType projType = BossPhase.ProjectileType.NO_GRAVITY;
                                    String effect = "";
                                    Double throwSpeed = 8.0;
                                    ArrayList<Integer> relX = new ArrayList<>();
                                    ArrayList<Integer> relY = new ArrayList<>();
                                    ArrayList<Double> speed = new ArrayList<>();
                                    ArrayList<Boolean> isSpeed = new ArrayList<>();

                                    for(String pProp : pBlock.replace("{", "").replace("}", "").split(",(?![^\\[]*\\])(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")){
                                        int colon = pProp.indexOf(":");
                                        if(colon == -1) continue;
                                        String pk = pProp.substring(0, colon).replace("\"", "").trim();
                                        String pv = pProp.substring(colon + 1).replace("\"", "").trim();
                                        switch (pk){
                                            case "threshold": threshold = Double.parseDouble(pv); break;
                                            case "movement": movType = BossPhase.MovementType.valueOf(pv); break;
                                            case "delay": delay = Integer.parseInt(pv); break;
                                            case "count": count = Integer.parseInt(pv); break;
                                            case "angle": angle = Double.parseDouble(pv); break;
                                            case "framesBetween": framesBetween = Integer.parseInt(pv); break;
                                            case "target": targetType = BossPhase.TargetType.valueOf(pv); break;
                                            case "projType": projType = BossPhase.ProjectileType.valueOf(pv); break;
                                            case "effects": effect = pv; break;
                                            case "projThrowSpeed": throwSpeed = Double.parseDouble(pv); break;
                                            case "pathX":
                                                if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) relX.add(Integer.parseInt(s.trim()));
                                                break;
                                            case "pathY":
                                                if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) relY.add(Integer.parseInt(s.trim()));
                                                break;
                                            case "pathSpeed":
                                                if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) speed.add(Double.parseDouble(s.trim()));
                                                break;
                                            case "pathSpeedIsSpeed":
                                                if(!pv.isEmpty() && !pv.equals("[]")) for(String s : pv.replace("[", "").replace("]", "").split(",")) if(!s.trim().isEmpty()) isSpeed.add(Boolean.parseBoolean(s.trim()));
                                                break;
                                        }
                                    }
                                    BossPhase bp = new BossPhase(threshold, movType, delay);
                                    bp.projectileCount = count;
                                    bp.angleBetweenProjectiles = angle;
                                    bp.framesBetweenProjectiles = framesBetween;
                                    bp.targetType = targetType;
                                    bp.projectileType = projType;
                                    bp.projectileEffects = parseEffects(effect);
                                    bp.projectileThrowSpeed = throwSpeed;

                                    for(int i = 0; i < relX.size(); i++){
                                        bp.pathX.add(x + relX.get(i));
                                        bp.pathY.add(y + relY.get(i));
                                    }
                                    bp.pathSpeed = speed;
                                    bp.pathSpeedIsSpeed = isSpeed;

                                    boss.phases.add(bp);
                                }
                            }

                            if(boss.phases.isEmpty()){
                                boss.phases.add(new BossPhase(1.0, BossPhase.MovementType.RUSH, 60));
                            }
                            return boss;
                        }
                    }
                }
            }catch(IOException ignore){}
        }
        Boss defaultBoss = new Boss(templateName, x, y, 64, 64, 500.0, 15.0, mapID, new Rectangle(x - 300, y - 300, 600, 600));
        defaultBoss.phases.add(new BossPhase(1.0, BossPhase.MovementType.RUSH, 60));
        return defaultBoss;
    }

    private void openKeybindsDialog(){
        JDialog keybindDialog = new JDialog(this, "Configure Keybinds", true);
        keybindDialog.setLayout(new BorderLayout());
        keybindDialog.getRootPane().setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));

        final String[] keys = {
            gameCanvas.keyUp,
            gameCanvas.keyLeft,
            gameCanvas.keyDown,
            gameCanvas.keyRight,
            gameCanvas.keyPickup,
            gameCanvas.keyAttack,
            gameCanvas.keyInventory
        };

        String[] labels = {"Jump:", "Move Left:", "Move Down:", "Move Right:", "Pickup Item:", "Attack:", "Open Inventory:"};

        for(int i = 0; i < labels.length; i++){
            final int index = i;
            panel.add(new JLabel(labels[i]));

            JButton btn = new JButton(keys[index]);

            btn.addActionListener(e -> {
                btn.setText("> Press a key <");
                btn.requestFocusInWindow();

                KeyAdapter listener = new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent ke){
                        int keyCode = ke.getKeyCode();
                        if(keyCode != KeyEvent.VK_ESCAPE){
                            keys[index] = KeyEvent.getKeyText(keyCode).toUpperCase();
                            btn.setText(keys[index]);
                        }else{
                            btn.setText(keys[index]);
                        }
                        btn.removeKeyListener(this);
                    }
                };
                btn.addKeyListener(listener);
            });
            panel.add(btn);
        }

        JButton btnSaveKeys = new JButton("Save Keybinds");
        btnSaveKeys.addActionListener(ae -> {
            gameCanvas.keyUp = keys[0];
            gameCanvas.keyLeft = keys[1];
            gameCanvas.keyDown = keys[2];
            gameCanvas.keyRight = keys[3];
            gameCanvas.keyPickup = keys[4];
            gameCanvas.keyAttack = keys[5];
            gameCanvas.keyInventory = keys[6];

            gameCanvas.setupKeyBindings();
            JOptionPane.showMessageDialog(keybindDialog, "Keybinds updated");
            keybindDialog.dispose();
        });

        JPanel bottom = new JPanel();
        bottom.add(btnSaveKeys);
        keybindDialog.add(panel, BorderLayout.CENTER);
        keybindDialog.add(bottom, BorderLayout.SOUTH);
        keybindDialog.pack();
        keybindDialog.setLocationRelativeTo(this);
        keybindDialog.setVisible(true);
    }



    public void updateMapIDField(String text){ if(txtMapID != null) txtMapID.setText(text);}
    public void setCurrentlyLoadedMapID(int id){ this.currentlyLoadedMapID = id;}
    
    //camera
    public int getCameraX(){ return this.cameraX;}
    public int getCameraY(){ return this.cameraY;}
    public void setCamLeft(boolean state) { this.camLeft = state;}
    public void setCamRight(boolean state) { this.camRight = state;}
    public void setCamUp(boolean state) { this.camUp = state;}
    public void setCamDown(boolean state) { this.camDown = state;}

    //points
    public Point getBottomLeftCorner(){ return this.bottomLeftCorner;}
    public Point getCurrentHoverPoint(){ return this.currentHoverPoint;}
    public Point getPathHoverPoint() { return this.pathHoverPoint;}

    public boolean getFreePlace(){ return freePlace;}

    //object editing
    public GameObject.Type getActiveBrushType(){ return this.activeBrushType;}
    public GameObject getPropertyEditingObject(){ return this.selectedObject;}
    public int getHighlightedBroadcastChannel(){ return this.highlightedBroadcastChannel;}

    public String getCurrentPathClickModeName() { return this.currentPathClickMode.name();}
    public boolean isSettingPathMode() { return this.currentPathClickMode != PathClickMode.NONE;}

    public Enemy getSelectedEnemy(){ return this.selectedEnemy;}  
    public Item getSelectedItem(){ return this.selectedItem;}
    
    public ResizeMode getCurrentHoverResizeMode(){ return currentHoverResizeMode;}

    public Boss getSelectedBoss(){ return this.selectedBoss;}
}