package pixel3ds.model;

import java.awt.Color;
import java.util.function.Supplier;

/** Tipos de figura disponibles en la paleta. */
public enum ShapeType {
    CUBO("Cubo", Primitives::cube, new Color(0x6C8CFF)),
    PIRAMIDE("Pirámide", Primitives::pyramid, new Color(0xF2A65A)),
    CILINDRO("Cilindro", () -> Primitives.cylinder(32), new Color(0x5AD1A6)),
    CONO("Cono", () -> Primitives.cone(32), new Color(0xEF6F8F)),
    ESFERA("Esfera", () -> Primitives.sphere(16, 28), new Color(0xB48CFF)),
    TORO("Toro", () -> Primitives.torus(32, 16), new Color(0xFFD166)),
    PRISMA("Prisma hexagonal", () -> Primitives.cylinder(6), new Color(0x4FC3F7)),
    PLANO("Plano", Primitives::plane, new Color(0x8D99AE));

    private final String label;
    private final Supplier<Mesh> factory;
    private final Color color;

    ShapeType(String label, Supplier<Mesh> factory, Color color) {
        this.label = label;
        this.factory = factory;
        this.color = color;
    }

    public String getLabel() { return label; }

    /** Crea una figura nueva apoyada sobre el suelo. */
    public Shape3D create() {
        Shape3D s = new Shape3D(label, factory.get(), color);
        if (this != PLANO) s.py = 0.5;
        return s;
    }
}
