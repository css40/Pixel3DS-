package pixel3ds.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Scene {

    private final List<Shape3D> shapes = new ArrayList<>();

    public void add(Shape3D s) { shapes.add(s); }
    public void remove(Shape3D s) { shapes.remove(s); }
    public void clear() { shapes.clear(); }
    public int size() { return shapes.size(); }
    public List<Shape3D> getShapes() { return Collections.unmodifiableList(shapes); }
}
