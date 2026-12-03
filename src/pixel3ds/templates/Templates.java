package pixel3ds.templates;

import java.awt.Color;

import pixel3ds.model.Scene;
import pixel3ds.model.Shape3D;
import pixel3ds.model.ShapeType;

/** Escenas de prueba listas para cargar. */
public final class Templates {

    private Templates() { }

    private static Shape3D put(Scene sc, ShapeType t, String name, double x, double y, double z,
                               double sx, double sy, double sz, int rgb) {
        Shape3D s = t.create();
        s.setName(name);
        s.px = x; s.py = y; s.pz = z;
        s.sx = sx; s.sy = sy; s.sz = sz;
        s.setColor(new Color(rgb));
        sc.add(s);
        return s;
    }

    public static void casa(Scene sc) {
        sc.clear();
        put(sc, ShapeType.PLANO, "Suelo", 0, 0, 0, 9, 1, 9, 0x4C8B52);
        put(sc, ShapeType.CUBO, "Paredes", 0, 0.9, 0, 2.4, 1.8, 2.0, 0xE8D9B5);
        put(sc, ShapeType.PIRAMIDE, "Techo", 0, 2.4, 0, 3.0, 1.2, 2.6, 0xB5523B);
        put(sc, ShapeType.CUBO, "Puerta", 0, 0.5, -1.03, 0.6, 1.0, 0.06, 0x7A4A2B);
        put(sc, ShapeType.CUBO, "Ventana izq", -0.8, 1.1, -1.03, 0.5, 0.5, 0.06, 0x9AD1F5);
        put(sc, ShapeType.CUBO, "Ventana der", 0.8, 1.1, -1.03, 0.5, 0.5, 0.06, 0x9AD1F5);
        put(sc, ShapeType.CUBO, "Chimenea", 0.8, 2.7, 0.3, 0.35, 0.8, 0.35, 0x8D8D99);
        put(sc, ShapeType.CILINDRO, "Tronco", 3.2, 0.5, 1.5, 0.3, 1.0, 0.3, 0x6B4423);
        put(sc, ShapeType.CONO, "Copa", 3.2, 1.7, 1.5, 1.3, 1.4, 1.3, 0x2F9E55);
    }

    public static void robot(Scene sc) {
        sc.clear();
        put(sc, ShapeType.PLANO, "Suelo", 0, 0, 0, 9, 1, 9, 0x3A3F55);
        put(sc, ShapeType.CUBO, "Torso", 0, 1.5, 0, 1.4, 1.6, 0.9, 0x9FB3C8);
        put(sc, ShapeType.CUBO, "Cabeza", 0, 2.65, 0, 0.9, 0.8, 0.8, 0xD9E2EC);
        put(sc, ShapeType.ESFERA, "Ojo izq", -0.2, 2.7, -0.4, 0.16, 0.16, 0.16, 0x22D3EE);
        put(sc, ShapeType.ESFERA, "Ojo der", 0.2, 2.7, -0.4, 0.16, 0.16, 0.16, 0x22D3EE);
        put(sc, ShapeType.CILINDRO, "Antena", 0, 3.2, 0, 0.06, 0.5, 0.06, 0x627D98);
        put(sc, ShapeType.ESFERA, "Bombilla", 0, 3.5, 0, 0.18, 0.18, 0.18, 0xEF4444);
        put(sc, ShapeType.CILINDRO, "Brazo izq", -0.95, 1.6, 0, 0.3, 1.2, 0.3, 0x627D98);
        put(sc, ShapeType.CILINDRO, "Brazo der", 0.95, 1.6, 0, 0.3, 1.2, 0.3, 0x627D98);
        put(sc, ShapeType.CILINDRO, "Pierna izq", -0.35, 0.5, 0, 0.4, 1.0, 0.4, 0x486581);
        put(sc, ShapeType.CILINDRO, "Pierna der", 0.35, 0.5, 0, 0.4, 1.0, 0.4, 0x486581);
        put(sc, ShapeType.CUBO, "Pie izq", -0.35, 0.1, -0.1, 0.5, 0.2, 0.7, 0x243B53);
        put(sc, ShapeType.CUBO, "Pie der", 0.35, 0.1, -0.1, 0.5, 0.2, 0.7, 0x243B53);
    }

    public static void castillo(Scene sc) {
        sc.clear();
        put(sc, ShapeType.PLANO, "Suelo", 0, 0, 0, 10, 1, 10, 0x5B8C5A);
        put(sc, ShapeType.CUBO, "Muralla N", 0, 0.6, 2, 3.0, 1.2, 0.4, 0xB8B8C4);
        put(sc, ShapeType.CUBO, "Muralla S", 0, 0.6, -2, 3.0, 1.2, 0.4, 0xB8B8C4);
        put(sc, ShapeType.CUBO, "Muralla E", 2, 0.6, 0, 0.4, 1.2, 3.0, 0xB8B8C4);
        put(sc, ShapeType.CUBO, "Muralla O", -2, 0.6, 0, 0.4, 1.2, 3.0, 0xB8B8C4);
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                put(sc, ShapeType.CILINDRO, "Torre", sx * 2, 1.2, sz * 2, 1.0, 2.4, 1.0, 0xA0A0B0);
                put(sc, ShapeType.CONO, "Techo torre", sx * 2, 2.9, sz * 2, 1.3, 1.0, 1.3, 0xC0392B);
            }
        put(sc, ShapeType.CUBO, "Torre central", 0, 1.3, 0, 1.4, 2.6, 1.4, 0xC9C9D6);
        put(sc, ShapeType.PIRAMIDE, "Techo central", 0, 3.2, 0, 1.8, 1.2, 1.8, 0xE67E22);
        put(sc, ShapeType.CUBO, "Portón", 0, 0.45, -2.22, 0.8, 0.9, 0.06, 0x6B4423);
    }

    public static void planeta(Scene sc) {
        sc.clear();
        put(sc, ShapeType.ESFERA, "Planeta", 0, 1.8, 0, 2.0, 2.0, 2.0, 0xE9A15B);
        Shape3D ring = put(sc, ShapeType.TORO, "Anillo", 0, 1.8, 0, 3.4, 0.5, 3.4, 0xF3D9A4);
        ring.rz = 20;
        put(sc, ShapeType.ESFERA, "Luna", 3.2, 2.8, -1.2, 0.6, 0.6, 0.6, 0xC9D1D9);
        put(sc, ShapeType.ESFERA, "Luna pequeña", -3.0, 0.9, 1.5, 0.35, 0.35, 0.35, 0x8FB8DE);
    }
}
