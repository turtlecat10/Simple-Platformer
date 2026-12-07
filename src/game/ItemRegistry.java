package src.game;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Map;

public enum ItemRegistry {
    NONE("NONE", Item.ItemType.NONE, null, 32, 32, Map.of(), false, false),
    SWORD("SWORD", Item.ItemType.WEAPON, Color.ORANGE, 32, 32, Map.of(Effect.DAMAGE, 10.0), true, true),
    POTION("POTION", Item.ItemType.CONSUMABLE, Color.RED, 24, 24, Map.of(Effect.HEALING, 50.0), false, false),
    COIN("COIN", Item.ItemType.MISC, Color.YELLOW, 20, 20, Map.of(Effect.VALUE, 10.0), false, false),
    GEM("GEM", Item.ItemType.MISC, Color.CYAN, 24, 24, Map.of(Effect.VALUE, 100.0), false, false);
    

    private final String displayName;
    private final Item.ItemType type;
    private final Color color;
    private final int width;
    private final int height;
    private final Map<Effect, Double> effects;
    private final Boolean reverse;
    private final Boolean moveWithPlayer;

    public enum Effect{
        DAMAGE, VALUE, DURABILITY, HEALING, FIRE_DAMAGE, COLD_DAMAGE, LIGHTNING_DAMAGE, LIGHTNING_BOUNCE, LIGHTNING_BOUNCE_DISTANCE, ARMOR;
    }

    ItemRegistry(String displayName, Item.ItemType type, Color color, int width, int height, Map<Effect, Double> effects, boolean reverse, boolean moveWithPlayer){
        this.displayName = displayName;
        this.type = type;
        this.color = color;
        this.width = width;
        this.height = height;
        this.effects = effects;
        this.reverse = reverse;
        this.moveWithPlayer = moveWithPlayer;
    }


    public String getDisplayName(){ return displayName;}

    public Item create(int x, int y, int mapID){
        return new Item(name(), type, color, x, y, width, height, mapID, new java.util.LinkedHashMap<>(effects), reverse, moveWithPlayer, new java.util.ArrayList<>(), new java.util.ArrayList<>(), new java.util.ArrayList<>(), new java.util.ArrayList<>());
    }

    public static String[] getDisplayChoices(){
        ArrayList<String> choices = new ArrayList<>();
        for(ItemRegistry r : values()){
            choices.add(r.getDisplayName());
        }
        return choices.toArray(new String[0]);
    }

    public static ItemRegistry fromDisplayName(String name){
        for(ItemRegistry r : values()){
            if(r.getDisplayName().equalsIgnoreCase(name)) return r;
        }
        return NONE;
    }

    public static Effect[] getEffects(){ return Effect.values();}
}
