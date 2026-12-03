package pixel3ds.model;

/**
 * Fábrica de mallas básicas. Todas caben en un cubo de lado 1 centrado en el origen.
 * Todas las caras van en sentido antihorario visto desde fuera, y eso permite al
 * renderizador descartar las caras traseras (la mitad del trabajo).
 */
public final class Primitives {

    private Primitives() { }

    public static Mesh cube() {
        Mesh m = new Mesh();
        for (int z = 0; z < 2; z++)
            for (int i = 0; i < 4; i++) {
                double x = (i == 1 || i == 2) ? 0.5 : -0.5;
                double y = (i >= 2) ? 0.5 : -0.5;
                m.addVertex(x, y, z == 0 ? -0.5 : 0.5);
            }
        m.addFace(3, 2, 1, 0);   // atrás  (-z)
        m.addFace(4, 5, 6, 7);   // frente (+z)
        m.addFace(0, 1, 5, 4);   // abajo  (-y)
        m.addFace(2, 3, 7, 6);   // arriba (+y)
        m.addFace(1, 2, 6, 5);   // derecha (+x)
        m.addFace(4, 7, 3, 0);   // izquierda (-x)
        return m;
    }

    public static Mesh pyramid() {
        Mesh m = new Mesh();
        m.addVertex(-0.5, -0.5, -0.5);
        m.addVertex(0.5, -0.5, -0.5);
        m.addVertex(0.5, -0.5, 0.5);
        m.addVertex(-0.5, -0.5, 0.5);
        m.addVertex(0, 0.5, 0);
        m.addFace(0, 1, 2, 3);
        for (int i = 0; i < 4; i++) m.addFace((i + 1) % 4, i, 4);
        return m;
    }

    public static Mesh cylinder(int seg) {
        Mesh m = new Mesh();
        for (int i = 0; i < seg; i++) {
            double a = 2 * Math.PI * i / seg;
            m.addVertex(0.5 * Math.cos(a), -0.5, 0.5 * Math.sin(a));
        }
        for (int i = 0; i < seg; i++) {
            double a = 2 * Math.PI * i / seg;
            m.addVertex(0.5 * Math.cos(a), 0.5, 0.5 * Math.sin(a));
        }
        for (int i = 0; i < seg; i++) {
            int n = (i + 1) % seg;
            m.addFace(i, seg + i, seg + n, n);
        }
        int[] bottom = new int[seg], top = new int[seg];
        for (int i = 0; i < seg; i++) { bottom[i] = i; top[seg - 1 - i] = seg + i; }
        m.addFace(bottom);
        m.addFace(top);
        return m;
    }

    public static Mesh cone(int seg) {
        Mesh m = new Mesh();
        for (int i = 0; i < seg; i++) {
            double a = 2 * Math.PI * i / seg;
            m.addVertex(0.5 * Math.cos(a), -0.5, 0.5 * Math.sin(a));
        }
        int apex = m.addVertex(0, 0.5, 0);
        for (int i = 0; i < seg; i++) m.addFace((i + 1) % seg, i, apex);
        int[] base = new int[seg];
        for (int i = 0; i < seg; i++) base[i] = i;
        m.addFace(base);
        return m;
    }

    public static Mesh sphere(int lat, int lon) {
        Mesh m = new Mesh();
        for (int i = 0; i <= lat; i++) {
            double t = Math.PI * i / lat;
            for (int j = 0; j < lon; j++) {
                double p = 2 * Math.PI * j / lon;
                m.addVertex(0.5 * Math.sin(t) * Math.cos(p), 0.5 * Math.cos(t), 0.5 * Math.sin(t) * Math.sin(p));
            }
        }
        for (int i = 0; i < lat; i++)
            for (int j = 0; j < lon; j++) {
                int n = (j + 1) % lon;
                m.addFace(i * lon + j, i * lon + n, (i + 1) * lon + n, (i + 1) * lon + j);
            }
        return m;
    }

    public static Mesh torus(int major, int minor) {
        Mesh m = new Mesh();
        double big = 0.35, small = 0.15;
        for (int i = 0; i < major; i++) {
            double u = 2 * Math.PI * i / major;
            for (int j = 0; j < minor; j++) {
                double v = 2 * Math.PI * j / minor;
                double r = big + small * Math.cos(v);
                m.addVertex(r * Math.cos(u), small * Math.sin(v), r * Math.sin(u));
            }
        }
        for (int i = 0; i < major; i++)
            for (int j = 0; j < minor; j++) {
                int ni = (i + 1) % major, nj = (j + 1) % minor;
                m.addFace(i * minor + j, i * minor + nj, ni * minor + nj, ni * minor + j);
            }
        return m;
    }

    /** Plano de una sola cara: es abierto, así que se dibuja por ambos lados. */
    public static Mesh plane() {
        Mesh m = new Mesh();
        m.addVertex(-0.5, 0, -0.5);
        m.addVertex(0.5, 0, -0.5);
        m.addVertex(0.5, 0, 0.5);
        m.addVertex(-0.5, 0, 0.5);
        m.addFace(0, 3, 2, 1);
        return m.setClosed(false);
    }
}
