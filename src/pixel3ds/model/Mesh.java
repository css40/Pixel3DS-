package pixel3ds.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import pixel3ds.math.Vec3;

/**
 * Malla: lista de vértices y caras (cada cara es una lista de índices).
 *
 * <p>Las caras deben ir en sentido antihorario visto desde fuera (normal hacia afuera).
 * La malla guarda en caché, y solo cuando cambia, todo lo que el renderizador necesita:
 * vértices planos, normales de cara, normales suavizadas por esquina y lista de aristas.
 * Así cada frame no recalcula ni reserva memoria para esto.</p>
 */
public class Mesh {

    /** Ángulo máximo entre caras vecinas para suavizar el sombreado (más que eso = arista dura). */
    public static final double CREASE_COS = Math.cos(Math.toRadians(42));

    private final List<Vec3> vertices = new ArrayList<>();
    private final List<int[]> faces = new ArrayList<>();
    private boolean closed = true;

    // ---- caché (se reconstruye en prepare() cuando cambia la malla) ----
    private boolean dirty = true;
    private double[] vArr;
    private int[][] fArr;
    private float[] fNormal;
    private float[][] cNormal;
    private int[] eA, eB, eF0, eF1;
    private boolean[] eHard;

    public int addVertex(double x, double y, double z) {
        vertices.add(new Vec3(x, y, z));
        dirty = true;
        return vertices.size() - 1;
    }

    public void addFace(int... indices) {
        faces.add(indices);
        dirty = true;
    }

    /** Una malla cerrada permite descartar las caras traseras; una abierta (plano) se ve por ambos lados. */
    public Mesh setClosed(boolean closed) {
        this.closed = closed;
        return this;
    }

    public boolean isClosed() { return closed; }

    public List<Vec3> getVertices() { return Collections.unmodifiableList(vertices); }
    public List<int[]> getFaces() { return Collections.unmodifiableList(faces); }

    // ---------- Datos para el renderizador ----------

    public double[] vertexArray() { prepare(); return vArr; }
    public int[][] faceArray() { prepare(); return fArr; }
    /** Normal unitaria de cada cara (3 floats por cara). */
    public float[] faceNormals() { prepare(); return fNormal; }
    /** Normales por esquina de cada cara (3 floats por esquina), suavizadas según el ángulo. */
    public float[][] cornerNormals() { prepare(); return cNormal; }
    public int edgeCount() { prepare(); return eA.length; }
    public int[] edgeA() { prepare(); return eA; }
    public int[] edgeB() { prepare(); return eB; }
    public int[] edgeFace0() { prepare(); return eF0; }
    public int[] edgeFace1() { prepare(); return eF1; }
    public boolean[] edgeHard() { prepare(); return eHard; }

    public void prepare() {
        if (!dirty) return;
        dirty = false;

        int nv = vertices.size(), nf = faces.size();
        vArr = new double[nv * 3];
        for (int i = 0; i < nv; i++) {
            Vec3 v = vertices.get(i);
            vArr[3 * i] = v.x();
            vArr[3 * i + 1] = v.y();
            vArr[3 * i + 2] = v.z();
        }
        fArr = faces.toArray(new int[0][]);

        // Normales de cara (método de Newell: tolera polígonos degenerados)
        fNormal = new float[nf * 3];
        for (int fi = 0; fi < nf; fi++) {
            int[] f = fArr[fi];
            double nx = 0, ny = 0, nz = 0;
            for (int k = 0; k < f.length; k++) {
                int a = f[k] * 3, b = f[(k + 1) % f.length] * 3;
                nx += (vArr[a + 1] - vArr[b + 1]) * (vArr[a + 2] + vArr[b + 2]);
                ny += (vArr[a + 2] - vArr[b + 2]) * (vArr[a] + vArr[b]);
                nz += (vArr[a] - vArr[b]) * (vArr[a + 1] + vArr[b + 1]);
            }
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-12) {
                fNormal[fi * 3] = (float) (nx / len);
                fNormal[fi * 3 + 1] = (float) (ny / len);
                fNormal[fi * 3 + 2] = (float) (nz / len);
            }
        }

        // Caras que comparten cada vértice (formato CSR)
        int[] start = new int[nv + 1];
        for (int[] f : fArr) for (int v : f) start[v + 1]++;
        for (int i = 0; i < nv; i++) start[i + 1] += start[i];
        int[] fill = new int[nv];
        int[] adj = new int[start[nv]];
        for (int fi = 0; fi < nf; fi++)
            for (int v : fArr[fi]) adj[start[v] + fill[v]++] = fi;

        // Normales suavizadas por esquina
        cNormal = new float[nf][];
        for (int fi = 0; fi < nf; fi++) {
            int[] f = fArr[fi];
            float fx = fNormal[fi * 3], fy = fNormal[fi * 3 + 1], fz = fNormal[fi * 3 + 2];
            float[] out = new float[f.length * 3];
            for (int k = 0; k < f.length; k++) {
                int v = f[k];
                double sx = 0, sy = 0, sz = 0;
                for (int j = start[v]; j < start[v + 1]; j++) {
                    int g = adj[j];
                    float gx = fNormal[g * 3], gy = fNormal[g * 3 + 1], gz = fNormal[g * 3 + 2];
                    if (gx == 0 && gy == 0 && gz == 0) continue;
                    if (fx * gx + fy * gy + fz * gz >= CREASE_COS) { sx += gx; sy += gy; sz += gz; }
                }
                double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
                if (len > 1e-9) { out[k * 3] = (float) (sx / len); out[k * 3 + 1] = (float) (sy / len); out[k * 3 + 2] = (float) (sz / len); }
                else { out[k * 3] = fx; out[k * 3 + 1] = fy; out[k * 3 + 2] = fz; }
            }
            cNormal[fi] = out;
        }

        // Aristas únicas con las dos caras que las comparten
        Map<Long, Integer> index = new HashMap<>();
        List<int[]> edges = new ArrayList<>();
        for (int fi = 0; fi < nf; fi++) {
            int[] f = fArr[fi];
            for (int k = 0; k < f.length; k++) {
                int a = f[k], b = f[(k + 1) % f.length];
                if (a == b) continue;
                long key = (long) Math.min(a, b) * nv + Math.max(a, b);
                Integer e = index.get(key);
                if (e == null) {
                    index.put(key, edges.size());
                    edges.add(new int[] { a, b, fi, -1 });
                } else if (edges.get(e)[3] < 0) {
                    edges.get(e)[3] = fi;
                }
            }
        }
        int ne = edges.size();
        eA = new int[ne]; eB = new int[ne]; eF0 = new int[ne]; eF1 = new int[ne];
        eHard = new boolean[ne];
        for (int e = 0; e < ne; e++) {
            int[] ed = edges.get(e);
            eA[e] = ed[0]; eB[e] = ed[1]; eF0[e] = ed[2]; eF1[e] = ed[3];
            if (ed[3] >= 0) {
                float d = fNormal[ed[2] * 3] * fNormal[ed[3] * 3] + fNormal[ed[2] * 3 + 1] * fNormal[ed[3] * 3 + 1]
                        + fNormal[ed[2] * 3 + 2] * fNormal[ed[3] * 3 + 2];
                eHard[e] = d < CREASE_COS;
            }
        }
    }
}
