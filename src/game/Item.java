package src.game;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.awt.Point;
import java.util.Map;

public class Item {
    public enum ItemType{ WEAPON, CONSUMABLE, MISC, ENCHANTMENT, HELMET, CHESTPLATE, PANTS, BOOTS, NONE}

    public String name;
    public ItemType type;
    public Color color;
    public int startX, startY;
    public int x, y;
    public int width, height;
    public boolean isInInventory = false;
    public boolean isEquipped = false;
    public int mapID;
    public Map<ItemRegistry.Effect, Double> effects;
    public ArrayList<Item> appliedEnchantments = new ArrayList<>();
    public ArrayList<Integer> attackX, attackY;
    public ArrayList<Double> speed;
    public ArrayList<Boolean> isSpeed;

    public boolean isAttacking = false;
    public boolean isThrown = false;
    public int attackWaypointIndex = 0;
    public double attackProgress = 0.0;
    public double currentAttackX, currentAttackY;

    public boolean reverseDirection;
    public boolean moveWithPlayer;

    public boolean isProjectile = false;
    public double throwSpeed = 10.0;
    public double projectileGravity = 0.5;

    public ArrayList<Point> activeAttackPoints = new ArrayList<>();
    public int inventoryNumber = 0;

    public Item(String name, ItemType type, Color color, int x, int y, int width, int height, int mapID, Map<ItemRegistry.Effect, Double> effects, boolean reverse, 
        boolean moveWithPlayer, ArrayList<Integer> attackX, ArrayList<Integer> attackY, ArrayList<Double> speed, ArrayList<Boolean> isSpeed){
        this.name = name;
        this.type = type;
        this.color = color;
        this.startX = x;
        this.startY = y;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.mapID = mapID;
        this.effects = effects != null ? new java.util.LinkedHashMap<>(effects) : new java.util.LinkedHashMap<>();
        this.reverseDirection = reverse;
        this.moveWithPlayer = moveWithPlayer;
        this.attackX = attackX;
        this.attackY = attackY; 
        this.speed = speed;
        this.isSpeed = isSpeed;
    }

    public Map<ItemRegistry.Effect, Double> getTotalEffects(){
        Map<ItemRegistry.Effect, Double> total = new java.util.LinkedHashMap<>(effects);
        if(appliedEnchantments != null){
            for(Item ench : appliedEnchantments){
                if(ench.effects != null){
                    for(Map.Entry<ItemRegistry.Effect, Double> entry : ench.effects.entrySet()){
                        total.put(entry.getKey(), total.getOrDefault(entry.getKey(), 0.0) + entry.getValue());
                    }
                }
            }
        }
        if(MapEditorWindow.instance != null && MapEditorWindow.instance.gameCanvas != null && MapEditorWindow.instance.gameCanvas.getMovement() != null){
            Movement movement = MapEditorWindow.instance.gameCanvas.getMovement();
            Item[] equippedArmors = {movement.equippedHelmet, movement.equippedChestplate, movement.equippedPants, movement.equippedBoots};
            for(Item armor : equippedArmors){
                if(armor != null && armor.effects != null){
                    for(Map.Entry<ItemRegistry.Effect, Double> entry : armor.effects.entrySet()){
                        total.put(entry.getKey(), total.getOrDefault(entry.getKey(), 0.0) + entry.getValue());
                    }
                }
            }
        }
        return total;
    }

    public Rectangle getBounds(){
        if(isAttacking){
            return new Rectangle((int)currentAttackX, (int) currentAttackY - height, width, height);
        }
        return new Rectangle(x, y - height, width, height);
    }

    public void draw(Graphics2D g2){
        if (isInInventory && !isAttacking) return;

        int renderX = isAttacking ? (int) currentAttackX : x;
        int renderY = (isAttacking ? (int) currentAttackY : y) - height;

        g2.setColor(color);
        g2.fillRect(renderX, renderY, width, height);
        g2.setColor(Color.BLACK);
        g2.drawRect(renderX, renderY, width, height);
    }

    public void resetToStart(){
        this.x = this.startX;
        this.y = this.startY;
        this.isInInventory = false;
        this.isEquipped = false;
        this.isAttacking = false;
        this.attackWaypointIndex = 0;
        this.attackProgress = 0.0;
        this.inventoryNumber = 0;
        if(activeAttackPoints != null){
            activeAttackPoints.clear();
        }else{
            activeAttackPoints = new ArrayList<>();
        }
    }
}
