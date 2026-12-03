package pixel3ds.render;

import pixel3ds.math.Vec3;

/** Cámara orbital: gira alrededor del origen. */
public class Camera {

    public static final double NEAR = 0.2;

    public double yaw = Math.toRadians(35);
    public double pitch = Math.toRadians(25);
    public double distance = 10;

    public void reset() {
        yaw = Math.toRadians(35);
        pitch = Math.toRadians(25);
        distance = 10;
    }

    /** Longitud focal en píxeles para una vista de ese tamaño. */
    public double focal(int width, int height) {
        return Math.min(width, height) * 1.1;
    }

    /**
     * Escribe en {@code m} la matriz 3x3 (fila a fila) que lleva del mundo al espacio de la
     * cámara, sin la traslación: Rx(-pitch) · Ry(yaw). El renderizador la combina con la
     * matriz de cada figura para transformar cada vértice con 9 multiplicaciones.
     */
    public void matrix(double[] m) {
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        double cp = Math.cos(-pitch), sp = Math.sin(-pitch);
        // Ry = [cy 0 sy; 0 1 0; -sy 0 cy]   Rx = [1 0 0; 0 cp -sp; 0 sp cp]
        m[0] = cy;            m[1] = 0;   m[2] = sy;
        m[3] = sp * sy;       m[4] = cp;  m[5] = -sp * cy;
        m[6] = -cp * sy;      m[7] = sp;  m[8] = cp * cy;
    }

    /** Del mundo al espacio de la cámara (z = profundidad). */
    public Vec3 toView(Vec3 w) {
        Vec3 v = w.rotY(yaw).rotX(-pitch);
        return new Vec3(v.x(), v.y(), v.z() + distance);
    }

    /** Del espacio de la cámara a píxeles. */
    public double[] toScreen(Vec3 v, int width, int height) {
        double focal = focal(width, height);
        return new double[] {
            width / 2.0 + v.x() * focal / v.z(),
            height / 2.0 - v.y() * focal / v.z(),
            v.z()
        };
    }

    /** Proyecta un punto del mundo; devuelve null si queda detrás de la cámara. */
    public double[] project(Vec3 w, int width, int height) {
        Vec3 v = toView(w);
        return v.z() < NEAR ? null : toScreen(v, width, height);
    }
}
