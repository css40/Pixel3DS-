package pixel3ds.io;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import pixel3ds.math.Vec3;
import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;

/** Exporta la escena al formato Wavefront OBJ (Blender, etc.). */
public final class ObjExporter {

    private ObjExporter() { }

    public static void export(Scene scene, File file) throws IOException {
        try (PrintWriter pw = new PrintWriter(file, StandardCharsets.UTF_8)) {
            pw.println("# Exportado con Pixel3DS");
            int offset = 0;
            for (Shape3D s : scene.getShapes()) {
                pw.println("o " + s.getName().replace(' ', '_'));
                Vec3[] wv = s.worldVertices();
                for (Vec3 v : wv) pw.printf(Locale.US, "v %.5f %.5f %.5f%n", v.x(), v.y(), v.z());
                for (int[] f : s.getMesh().getFaces()) {
                    StringBuilder sb = new StringBuilder("f");
                    for (int idx : f) sb.append(' ').append(idx + offset + 1);
                    pw.println(sb);
                }
                offset += wv.length;
            }
        }
    }
}
