package src.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class BossPhase {
    public double healthPercentThreshold;
    public enum MovementType {WAYPOINTS, RUSH}
    public MovementType movementType;
    public int timingDelayFrames;

    public ArrayList<Integer> pathX = new ArrayList<>();
    public ArrayList<Integer> pathY = new ArrayList<>();
    public ArrayList<Double> pathSpeed = new ArrayList<>();
    public ArrayList<Boolean> pathSpeedIsSpeed = new ArrayList<>();

    public int projectileCount;
    public double angleBetweenProjectiles;
    public int framesBetweenProjectiles;
    public enum TargetType{FIXED_RELATIVE, PLAYER}
    public TargetType targetType;
    public enum ProjectileType{GRAVITY, NO_GRAVITY, LINE}
    public ProjectileType projectileType;
    public double projectileThrowSpeed;
    public Map<ItemRegistry.Effect, Double> projectileEffects;

    public BossPhase(double threshold, MovementType movementType, int timingDelayFrames){
        this.healthPercentThreshold = threshold;
        this.movementType = movementType;
        this.timingDelayFrames = timingDelayFrames;
        this.projectileCount = 1;
        this.angleBetweenProjectiles = 0.0;
        this.framesBetweenProjectiles = 5;
        this.targetType = TargetType.PLAYER;
        this.projectileType = ProjectileType.NO_GRAVITY;
        this.projectileThrowSpeed = 8.0;
        this.projectileEffects = new HashMap<>();
        this.projectileEffects.put(ItemRegistry.Effect.DAMAGE, 10.0);
    }
}
