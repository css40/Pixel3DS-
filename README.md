# Pixel3DS

**Editor de figuras 3D** hecho con Java 21 y Swing, sin librerías externas. Permite armar escenas con figuras básicas, moverlas, rotarlas, escalarlas, cambiarles el color y exportar el resultado a OBJ (Blender y otros programas).

Su render 3D es propio, por software, y está pensado para consumir pocos recursos: orbitar y editar se siente fluido incluso en equipos modestos.

---

## Características

### Figuras
Ocho figuras básicas, cada una con su icono en la paleta:

| Figura | Notas |
|---|---|
| Cubo | |
| Pirámide | |
| Cilindro | 32 segmentos, sombreado suave |
| Cono | 32 segmentos, sombreado suave |
| Esfera | 16 × 28, sombreado suave |
| Toro | 32 × 16, sombreado suave |
| Prisma hexagonal | |
| Plano | Una sola cara, se ve por ambos lados |

### Plantillas
Escenas listas para cargar desde la paleta o el menú **Plantillas**: **Casa**, **Robot**, **Castillo** y **Planeta con anillo**.

### Edición
- **Seleccionar** una figura con clic en la vista 3D.
- **Posición, rotación y escala** por eje (X, Y, Z) con sliders. Los ejes se identifican por color: X rojo, Y verde, Z azul.
- **Color** con selector de color; se muestra el código hex.
- **Modo alambre** por figura.
- **Duplicar** y **Eliminar** (también con la tecla `Supr`).
- **Exportar a OBJ** desde `Archivo > Exportar a OBJ…`.

### Vista 3D
- **Orbitar:** arrastrar con el mouse.
- **Zoom:** rueda del mouse.
- **Reiniciar cámara**, y **mostrar/ocultar cuadrícula** con ejes de color.
- Contorno de selección limpio (silueta y aristas duras).
- Interruptor **Suavizado** para activar o apagar el antialiasing de alta calidad en reposo.
- La barra superior muestra los ms de render, los triángulos dibujados y el modo de calidad activo.

### Interfaz
Tema oscuro propio: botones redondeados con estados (hover, presionado, activo), sliders y scrollbars delgados, interruptor para el modo alambre, menús, tooltips y barra de estado con el mismo estilo.

---

## Cómo funciona el render

El renderizador (`pixel3ds.render.Renderer`) es un rasterizador por software con estas técnicas:

- **Z-buffer propio:** las figuras que se cruzan se ven correctamente y el costo depende de los píxeles, no de ordenar caras.
- **Sin objetos nuevos por frame:** todo se reutiliza en arreglos.
- **Descarte de caras traseras** (mallas cerradas) y de lo que queda fuera de pantalla.
- **Recorte contra el plano cercano:** las figuras no desaparecen al acercar la cámara.
- **Sombreado suave (Gouraud) con brillo**, con normales suavizadas por ángulo de pliegue: una esfera de pocas caras se ve redonda y las aristas de un cubo siguen duras.
- **Luz fija a la cámara**, con luz ambiente de cielo y suelo.
- **Calidad adaptativa:**
  - Mientras se mueve algo (orbitar, zoom, sliders, redimensionar) se dibuja en calidad rápida, a unos 3–5 ms por frame.
  - A los ~160 ms sin cambios se redibuja una vez con **supersampling 2x** (antialiasing real).
  - Si el modo rápido tarda demasiado, baja solo la resolución de render.
- **Selección por buffer de identificadores**, sin recorrer polígonos.

---

## Requisitos

- **Java 21** o superior (JDK para compilar).

## Compilar y ejecutar

Desde la carpeta que contiene `src/`:

```bash
# Linux / macOS
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out pixel3ds.Main
```

```bat
:: Windows (cmd)
mkdir out
dir /s /b src\*.java > fuentes.txt
javac -d out @fuentes.txt
java -cp out pixel3ds.Main
```

---

## Estructura del proyecto

```
src/pixel3ds/
├── Main.java                  Punto de entrada
├── math/
│   └── Vec3.java              Vector 3D inmutable
├── model/
│   ├── Mesh.java              Malla + caché (normales, aristas) para el render
│   ├── Primitives.java        Fábrica de mallas básicas (caras hacia afuera)
│   ├── Shape3D.java           Figura: malla + posición, rotación, escala, color
│   ├── ShapeType.java         Tipos de figura de la paleta
│   └── Scene.java             Lista de figuras
├── render/
│   ├── Camera.java            Cámara orbital
│   └── Renderer.java          Rasterizador por software
├── templates/
│   └── Templates.java         Casa, Robot, Castillo, Planeta
├── io/
│   └── ObjExporter.java       Exportación a Wavefront OBJ
└── ui/
    ├── MainWindow.java        Ventana principal, menús, paleta y barras
    ├── ViewportPanel.java     Vista 3D, mouse y calidad adaptativa
    ├── PropertiesPanel.java   Panel de propiedades
    ├── Theme.java             Colores, fuentes y estilos globales
    ├── ModernButton.java      Botón redondeado con estados
    ├── ModernSliderUI.java    Slider delgado con relleno de color
    ├── ModernScrollBarUI.java Scrollbar fina sin flechas
    ├── SwitchCheckBox.java    Casilla estilo interruptor
    └── ShapeIcons.java        Iconos vectoriales de las figuras
```

---

## Limitaciones actuales

- No hay guardar/abrir proyecto propio (solo exportar a OBJ).
- No hay deshacer/rehacer.
- La cámara solo orbita alrededor del origen (sin desplazamiento lateral).
- Sin texturas ni sombras proyectadas; el color es uno por figura.
- Las figuras en modo alambre se dibujan sin ocultar las aristas traseras.
- El contorno de selección se ve a través de otras figuras.
