package pixel3ds.model;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Figura diseñada por el usuario: un contorno 2D (visto desde arriba) que se "levanta" en 3D.
 *
 * <p>Los puntos están en coordenadas del lienzo, de -1 a 1 (x hacia la derecha, y hacia abajo).
 * {@code height} es la altura relativa al ancho de la figura y {@code topScale} el tamaño de la
 * tapa de arriba respecto a la de abajo: 1 = recto (prisma), 0 = punta (pirámide),
 * más de 1 = se ensancha.</p>
 */
public final class CustomShape {

    private final String name;
    private final Color color;
    private final List<double[]> points = new ArrayList<>();
    private final double height;
    private final double topScale;

    public CustomShape(String name, Color color, List<double[]> points, double height, double topScale) {
        this.name = name;
        this.color = color;
        for (double[] p : points) this.points.add(new double[] { p[0], p[1] });
        this.height = height;
        this.topScale = topScale;
    }

    public String getName() { return name; }
    public Color getColor() { return color; }
    public double getHeight() { return height; }
    public double getTopScale() { return topScale; }

    /** Copia de los puntos del contorno. */
    public List<double[]> getPoints() {
        List<double[]> out = new ArrayList<>();
        for (double[] p : points) out.add(new double[] { p[0], p[1] });
        return out;
    }

    // ---------- Validación ----------

    /** Devuelve null si el contorno sirve, o un mensaje que explica qué falta o qué está mal. */
    public String problem() { return problem(points); }

    public static String problem(List<double[]> pts) {
        int n = pts.size();
        if (n < 3) return "Pon al menos 3 puntos para cerrar una figura.";
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                if (Math.hypot(pts.get(i)[0] - pts.get(j)[0], pts.get(i)[1] - pts.get(j)[1]) < 1e-6)
                    return "Hay dos puntos en el mismo lugar.";
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++) {
                if (j == i + 1 || (i == 0 && j == n - 1)) continue;   // lados vecinos
                if (cross(pts.get(i), pts.get((i + 1) % n), pts.get(j), pts.get((j + 1) % n)))
                    return "Dos lados se cruzan: mueve algún punto.";
            }
        if (Math.abs(area(pts)) < 1e-6) return "Los puntos están en línea recta: la figura no tiene área.";
        return null;
    }

    private static double area(List<double[]> p) {
        double s = 0;
        for (int i = 0; i < p.size(); i++) {
            double[] a = p.get(i), b = p.get((i + 1) % p.size());
            s += a[0] * b[1] - b[0] * a[1];
        }
        return s / 2;
    }

    private static double orient(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }

    private static boolean onSegment(double[] a, double[] b, double[] p) {
        return Math.min(a[0], b[0]) - 1e-9 <= p[0] && p[0] <= Math.max(a[0], b[0]) + 1e-9
            && Math.min(a[1], b[1]) - 1e-9 <= p[1] && p[1] <= Math.max(a[1], b[1]) + 1e-9;
    }

    /** ¿Se cortan (o se tocan) los segmentos a-b y c-d? */
    private static boolean cross(double[] a, double[] b, double[] c, double[] d) {
        double o1 = orient(a, b, c), o2 = orient(a, b, d), o3 = orient(c, d, a), o4 = orient(c, d, b);
        double e = 1e-9;
        if (((o1 > e && o2 < -e) || (o1 < -e && o2 > e)) && ((o3 > e && o4 < -e) || (o3 < -e && o4 > e))) return true;
        if (Math.abs(o1) <= e && onSegment(a, b, c)) return true;
        if (Math.abs(o2) <= e && onSegment(a, b, d)) return true;
        if (Math.abs(o3) <= e && onSegment(c, d, a)) return true;
        return Math.abs(o4) <= e && onSegment(c, d, b);
    }

    // ---------- Malla 3D ----------

    /** Figura lista para la escena, apoyada sobre el suelo. */
    public Shape3D create() {
        Shape3D s = new Shape3D(name, toMesh(), color);
        s.py = height / 2;
        return s;
    }

    /**
     * Levanta el contorno. El contorno se centra y se escala para que su lado más largo mida 1
     * (igual que las figuras básicas), y la altura se mide a partir de ahí.
     * Todas las caras salen en sentido antihorario visto desde fuera.
     */
    public Mesh toMesh() {
        int n = points.size();
        double[][] p = new double[n][];
        for (int i = 0; i < n; i++) p[i] = points.get(i).clone();

        // Sentido: la tapa de arriba (normal +y) necesita área negativa en el plano (x, z)
        double s = 0;
        for (int i = 0; i < n; i++) s += p[i][0] * p[(i + 1) % n][1] - p[(i + 1) % n][0] * p[i][1];
        if (s > 0) for (int i = 0; i < n / 2; i++) { double[] t = p[i]; p[i] = p[n - 1 - i]; p[n - 1 - i] = t; }

        double minX = 1e9, maxX = -1e9, minZ = 1e9, maxZ = -1e9;
        for (double[] q : p) {
            minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]);
            minZ = Math.min(minZ, q[1]); maxZ = Math.max(maxZ, q[1]);
        }
        double cx = (minX + maxX) / 2, cz = (minZ + maxZ) / 2;
        double ext = Math.max(maxX - minX, maxZ - minZ);
        if (ext < 1e-9) ext = 1;
        for (double[] q : p) { q[0] = (q[0] - cx) / ext; q[1] = (q[1] - cz) / ext; }

        double h = height, top = Math.max(0, topScale);
        boolean apex = top < 0.02;

        Mesh m = new Mesh();
        for (int i = 0; i < n; i++) m.addVertex(p[i][0], -h / 2, p[i][1]);          // abajo: 0..n-1
        int apexIdx = -1;
        if (apex) apexIdx = m.addVertex(0, h / 2, 0);
        else for (int i = 0; i < n; i++) m.addVertex(p[i][0] * top, h / 2, p[i][1] * top); // arriba: n..2n-1

        for (int k = 0; k < n; k++) {
            int j = (k + 1) % n;
            if (apex) m.addFace(j, apexIdx, k);
            else m.addFace(j, n + j, n + k, k);
        }

        List<int[]> tris = triangulate(p);
        for (int[] t : tris) {
            if (!apex) {
                int[] up = new int[t.length];
                for (int i = 0; i < t.length; i++) up[i] = n + t[i];
                m.addFace(up);
            }
            int[] down = new int[t.length];
            for (int i = 0; i < t.length; i++) down[i] = t[t.length - 1 - i];
            m.addFace(down);
        }
        return m;
    }

    /**
     * Divide el polígono (ya orientado) en triángulos recortando "orejas". Si es convexo
     * devuelve una sola cara con todos los puntos, para no llenar la malla de diagonales.
     */
    private static List<int[]> triangulate(double[][] p) {
        int n = p.length;
        List<int[]> out = new ArrayList<>();
        boolean convex = true;
        for (int i = 0; i < n && convex; i++)
            if (turn(p[i], p[(i + 1) % n], p[(i + 2) % n]) > -1e-12) convex = false;
        if (convex) {
            int[] all = new int[n];
            for (int i = 0; i < n; i++) all[i] = i;
            out.add(all);
            return out;
        }

        List<Integer> rest = new ArrayList<>();
        for (int i = 0; i < n; i++) rest.add(i);
        int guard = 0;
        while (rest.size() > 3 && guard++ < 10_000) {
            int m = rest.size();
            int ear = -1;
            for (int i = 0; i < m && ear < 0; i++) {
                int a = rest.get((i + m - 1) % m), b = rest.get(i), c = rest.get((i + 1) % m);
                if (turn(p[a], p[b], p[c]) > -1e-12) continue;      // esquina hacia adentro
                boolean empty = true;
                for (int k = 0; k < m && empty; k++) {
                    int v = rest.get(k);
                    if (v == a || v == b || v == c) continue;
                    if (inside(p[a], p[b], p[c], p[v])) empty = false;
                }
                if (empty) ear = i;
            }
            if (ear < 0) ear = 0;   // contorno raro: recorta igual para no quedarse pegado
            int a = rest.get((ear + m - 1) % m), b = rest.get(ear), c = rest.get((ear + 1) % m);
            out.add(new int[] { a, b, c });
            rest.remove(ear);
        }
        if (rest.size() == 3) out.add(new int[] { rest.get(0), rest.get(1), rest.get(2) });
        return out;
    }

    private static double turn(double[] a, double[] b, double[] c) {
        return (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]);
    }

    private static boolean inside(double[] a, double[] b, double[] c, double[] q) {
        double d1 = turn(a, b, q), d2 = turn(b, c, q), d3 = turn(c, a, q);
        return d1 <= 1e-12 && d2 <= 1e-12 && d3 <= 1e-12;
    }

    // ---------- Figuras base para empezar a dibujar ----------

    public static List<double[]> regular(int sides, double radius) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < sides; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / sides;
            out.add(new double[] { radius * Math.cos(a), radius * Math.sin(a) });
        }
        return out;
    }

    public static List<double[]> square() {
        return pts(-0.75, -0.75, 0.75, -0.75, 0.75, 0.75, -0.75, 0.75);
    }

    public static List<double[]> star() {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + Math.PI * i / 5, r = i % 2 == 0 ? 0.9 : 0.4;
            out.add(new double[] { r * Math.cos(a), r * Math.sin(a) });
        }
        return out;
    }

    public static List<double[]> arrow() {
        return pts(0, -0.9, 0.65, -0.1, 0.25, -0.1, 0.25, 0.9, -0.25, 0.9, -0.25, -0.1, -0.65, -0.1);
    }

    public static List<double[]> plus() {
        return pts(-0.25, -0.85, 0.25, -0.85, 0.25, -0.25, 0.85, -0.25, 0.85, 0.25, 0.25, 0.25,
                   0.25, 0.85, -0.25, 0.85, -0.25, 0.25, -0.85, 0.25, -0.85, -0.25, -0.25, -0.25);
    }

    public static List<double[]> ell() {
        return pts(-0.7, -0.8, -0.2, -0.8, -0.2, 0.3, 0.7, 0.3, 0.7, 0.8, -0.7, 0.8);
    }

    private static List<double[]> pts(double... v) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < v.length; i += 2) out.add(new double[] { v[i], v[i + 1] });
        return out;
    }

    // ---------- Guardado en texto (una figura por línea) ----------

    /** nombre|RRGGBB|altura|cima|x,y;x,y;... */
    public String toLine() {
        StringBuilder sb = new StringBuilder();
        sb.append(name.replace('|', ' ').replace('\n', ' ')).append('|')
          .append(String.format("%06X", color.getRGB() & 0xFFFFFF)).append('|')
          .append(String.format(Locale.US, "%.3f|%.3f|", height, topScale));
        for (int i = 0; i < points.size(); i++) {
            if (i > 0) sb.append(';');
            sb.append(String.format(Locale.US, "%.4f,%.4f", points.get(i)[0], points.get(i)[1]));
        }
        return sb.toString();
    }

    /** Lee una línea de {@link #toLine()}; devuelve null si está dañada. */
    public static CustomShape fromLine(String line) {
        try {
            String[] f = line.split("\\|", -1);
            if (f.length != 5) return null;
            List<double[]> pts = new ArrayList<>();
            for (String pair : f[4].split(";")) {
                String[] xy = pair.split(",");
                pts.add(new double[] { Double.parseDouble(xy[0]), Double.parseDouble(xy[1]) });
            }
            CustomShape c = new CustomShape(f[0], new Color(Integer.parseInt(f[1], 16)), pts,
                    Double.parseDouble(f[2]), Double.parseDouble(f[3]));
            return c.problem() == null ? c : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
