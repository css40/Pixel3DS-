package pixel3ds.model;

import java.awt.Color;
import java.util.List;

import pixel3ds.math.Vec3;

/** Una figura en la escena: malla + posición, rotación (grados), escala y color. */
public class Shape3D {

    private String name;
    private final Mesh mesh;
    private Color color;

    public double px, py, pz;
    public double rx, ry, rz;
    public double sx = 1, sy = 1, sz = 1;
    public boolean wireframe;

    public Shape3D(String name, Mesh mesh, Color color) {
        this.name = name;
        this.mesh = mesh;
        this.color = color;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }
    public Mesh getMesh() { return mesh; }

    /** Vértices ya transformados al espacio del mundo. */
    public Vec3[] worldVertices() {
        List<Vec3> src = mesh.getVertices();
        Vec3[] out = new Vec3[src.size()];
        double ax = Math.toRadians(rx), ay = Math.toRadians(ry), az = Math.toRadians(rz);
        Vec3 pos = new Vec3(px, py, pz);
        for (int i = 0; i < out.length; i++) {
            Vec3 v = src.get(i);
            v = new Vec3(v.x() * sx, v.y() * sy, v.z() * sz).rotX(ax).rotY(ay).rotZ(az);
            out[i] = v.add(pos);
        }
        return out;
    }

    public static final double MIN_SCALE = 0.05, MAX_SCALE = 20;

    /** Agranda (k &gt; 1) o achica (k &lt; 1) la figura en los tres ejes, dentro de los límites permitidos. */
    public void scaleBy(double k) {
        sx = Math.max(MIN_SCALE, Math.min(MAX_SCALE, sx * k));
        sy = Math.max(MIN_SCALE, Math.min(MAX_SCALE, sy * k));
        sz = Math.max(MIN_SCALE, Math.min(MAX_SCALE, sz * k));
    }

    public Shape3D copy() {
        Shape3D c = new Shape3D(name, mesh, color);
        c.px = px; c.py = py; c.pz = pz;
        c.rx = rx; c.ry = ry; c.rz = rz;
        c.sx = sx; c.sy = sy; c.sz = sz;
        c.wireframe = wireframe;
        return c;
    }
}
