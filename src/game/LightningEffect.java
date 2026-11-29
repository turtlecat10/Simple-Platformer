package src.game;
import java.util.ArrayList;
import java.awt.Point;

public class LightningEffect {
    public ArrayList<Point> points = new ArrayList<>();
    public int alphaFrames = 60;

    public LightningEffect(ArrayList<Point> pts){
        this.points.addAll(pts);
    }
}
