package pixel3ds.io;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import pixel3ds.model.CustomShape;

/** Guarda y lee "Mis figuras" en {@code ~/.pixel3ds/mis_figuras.txt} (una figura por línea). */
public final class CustomShapeStore {

    private CustomShapeStore() { }

    private static File file() {
        return new File(new File(System.getProperty("user.home"), ".pixel3ds"), "mis_figuras.txt");
    }

    /** Lee las figuras guardadas; las líneas dañadas se ignoran. Si no hay archivo, devuelve una lista vacía. */
    public static List<CustomShape> load() {
        List<CustomShape> out = new ArrayList<>();
        File f = file();
        if (!f.isFile()) return out;
        try {
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                if (line.isBlank()) continue;
                CustomShape c = CustomShape.fromLine(line);
                if (c != null) out.add(c);
            }
        } catch (IOException e) {
            // sin permiso o archivo ilegible: se empieza con la lista vacía
        }
        return out;
    }

    public static void save(List<CustomShape> shapes) throws IOException {
        File f = file();
        File dir = f.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("No se pudo crear " + dir);
        List<String> lines = new ArrayList<>();
        for (CustomShape c : shapes) lines.add(c.toLine());
        Files.write(f.toPath(), lines, StandardCharsets.UTF_8);
    }
}
