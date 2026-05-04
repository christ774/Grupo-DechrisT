package com.unicenta.pos.util;

import java.awt.*;
import java.awt.geom.AffineTransform;
import javax.swing.UIManager;

/**
 * HiDPI / pantalla de alta resolución.
 *
 * Dos modos de escalado, sin conflicto:
 *
 *   Modo A — Java2D (sun.java2d.uiScale):
 *     El flag -Dsun.java2d.uiScale=2.0 se pasa al comando java en start.sh ANTES
 *     de que la JVM inicie.  Java2D escala el pipeline completo; las coordenadas
 *     de la app ya son lógicas (1 lógico = N físicos).  ScaleUtils.scale() devuelve
 *     el valor sin cambios (si lo escalara de nuevo habría doble escala).
 *     FlatLaf 3.x detecta el factor vía GraphicsConfiguration.getDefaultTransform()
 *     y escala sus propios componentes automáticamente.
 *
 *   Modo B — FlatLaf (flatlaf.uiScale):
 *     Cuando sun.java2d.uiScale NO está seteado, ScaleUtils auto-detecta la escala
 *     (vía Xft.dpi, GNOME gsettings o heurística de resolución) y setea
 *     flatlaf.uiScale para que FlatLaf escale botones/fuentes antes de
 *     UIManager.setLookAndFeel().  ScaleUtils.scale() multiplica dimensiones
 *     hardcodeadas (JNumberKeys, etc.) para que coincidan.
 *
 * Uso:
 *   1. start.sh: java -Dsun.java2d.uiScale=2.0 ... (auto-calculado desde Xft.dpi)
 *   2. StartPOS.java: ScaleUtils.init(config.getProperty("ui.scale")) antes de setLookAndFeel()
 *   3. Componentes con dimensiones fijas: ScaleUtils.scale(new Dimension(42, 36))
 */
public final class ScaleUtils {

    public static final String CONFIG_KEY = "ui.scale";

    private static float scale = 1.0f;
    private static boolean initialized = false;

    /**
     * True cuando sun.java2d.uiScale fue seteado vía -D flag antes de que la JVM
     * arrancara.  En ese caso Java2D ya maneja el escalado: los métodos scale()
     * devuelven el valor original (las coordenadas ya son lógicas).
     */
    private static boolean java2dIsScaling = false;

    private ScaleUtils() {}

    /**
     * Inicializa el factor de escala.  Llamar ANTES de UIManager.setLookAndFeel().
     *
     * @param configuredScale  "auto", null/vacío → detección automática
     *                         "1.0", "1.5", "2.0" → valor explícito
     */
    public static synchronized void init(String configuredScale) {
        // Detectar si sun.java2d.uiScale fue seteado como flag -D al arrancar la JVM.
        // System.setProperty() aquí llegaría tarde (Java2D ya inicializó).
        // Un -D flag ya está en System properties antes de que corra cualquier código Java.
        String presetJava2d = System.getProperty("sun.java2d.uiScale");
        java2dIsScaling = presetJava2d != null;

        if (configuredScale == null || configuredScale.isEmpty()
                || "auto".equalsIgnoreCase(configuredScale)) {
            scale = detectSystemScale();
        } else {
            try {
                scale = Float.parseFloat(configuredScale);
            } catch (NumberFormatException e) {
                scale = detectSystemScale();
            }
        }
        scale = Math.max(0.5f, Math.min(4.0f, scale));
        initialized = true;

        if (java2dIsScaling) {
            // FlatLaf 3.x detecta automáticamente sun.java2d.uiScale vía
            // GraphicsConfiguration.getDefaultTransform().getScaleX().
            // Si además seteáramos flatlaf.uiScale, FlatLaf multiplicaría ambos → doble escala.
            System.clearProperty("flatlaf.uiScale");
        } else if (scale != 1.0f) {
            System.setProperty("flatlaf.uiScale", String.valueOf(scale));
        } else {
            System.clearProperty("flatlaf.uiScale");
        }
    }

    /**
     * Detecta el factor de escala del sistema.
     * Orden de prioridad: GraphicsConfig → Xft.dpi → GNOME gsettings → heurística.
     */
    private static float detectSystemScale() {
        try {
            // 1. GraphicsConfiguration: funciona cuando sun.java2d.uiScale ya está seteado,
            //    en macOS Retina y en Windows HiDPI.
            GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
            AffineTransform tx = ge.getDefaultScreenDevice()
                    .getDefaultConfiguration().getDefaultTransform();
            float osScale = (float) tx.getScaleX();
            if (osScale > 1.01f) {
                return osScale;
            }

            // 2. Xft.dpi de X resources — fiable en Linux/X11/XWayland.
            //    Xft.dpi=192 → 192/96=2.0; Xft.dpi=144 → 1.5; Xft.dpi=120 → 1.25
            float xftScale = readXftDpiScale();
            if (xftScale > 1.01f) return xftScale;

            // 3. Factor de escala entero de GNOME (Wayland/GNOME con HiDPI configurado).
            try {
                Process p = new ProcessBuilder("gsettings", "get",
                        "org.gnome.desktop.interface", "scaling-factor")
                        .redirectErrorStream(true).start();
                String out = new String(p.getInputStream().readAllBytes()).trim();
                if (out.startsWith("uint32 ")) {
                    int g = Integer.parseInt(out.substring(7));
                    if (g > 1) return (float) g;
                }
            } catch (Exception ignored) {}

            // 4. Heurística por resolución y DPI reportado por X11.
            //    Nota: screen.width refleja la resolución lógica, que ya puede estar
            //    reducida si sun.java2d.uiScale está activo (cubierto en paso 1).
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            int dpi = Toolkit.getDefaultToolkit().getScreenResolution();
            if (screen.width >= 5120 || dpi >= 240) return 2.5f;
            if (screen.width >= 3840 || screen.height >= 2160 || dpi >= 192) return 2.0f;
            if (screen.width >= 2560 || screen.height >= 1440 || dpi >= 144) return 1.5f;
            if (dpi >= 120) return 1.25f;
            return 1.0f;

        } catch (Exception e) {
            return 1.0f;
        }
    }

    /**
     * Lee Xft.dpi de los X resources (xrdb -query) y lo convierte a factor de escala
     * relativo a 96 DPI, redondeado al incremento más cercano de 0.25.
     */
    private static float readXftDpiScale() {
        try {
            Process p = new ProcessBuilder("xrdb", "-query")
                    .redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes());
            for (String line : out.split("\n")) {
                if (line.toLowerCase().startsWith("xft.dpi:")) {
                    float dpi = Float.parseFloat(
                            line.substring(line.indexOf(':') + 1).trim());
                    float raw = dpi / 96.0f;
                    // Redondear al 0.25 más cercano: 1.9 → 2.0, 1.6 → 1.5, etc.
                    return Math.round(raw * 4) / 4.0f;
                }
            }
        } catch (Exception ignored) {}
        return 1.0f;
    }

    /** Factor de escala activo (1.0 = sin escala, 2.0 = doble). */
    public static float getScale() {
        if (!initialized) init(null);
        return scale;
    }

    /** True si Java2D está manejando el escalado (sun.java2d.uiScale activo). */
    public static boolean isJava2dScaling() {
        return java2dIsScaling;
    }

    /**
     * Escala un valor entero de píxeles.
     * No-op cuando Java2D ya escala (las coordenadas ya son lógicas).
     */
    public static int scale(int value) {
        if (java2dIsScaling) return value;
        float s = getScale();
        return s == 1.0f ? value : Math.round(value * s);
    }

    /**
     * Escala una Dimension.
     * No-op cuando Java2D ya escala.
     */
    public static Dimension scale(Dimension d) {
        if (java2dIsScaling) return d;
        float s = getScale();
        if (s == 1.0f) return d;
        return new Dimension(Math.round(d.width * s), Math.round(d.height * s));
    }

    /**
     * Escala Insets.
     * No-op cuando Java2D ya escala.
     */
    public static Insets scale(Insets i) {
        if (java2dIsScaling) return i;
        float s = getScale();
        if (s == 1.0f) return i;
        return new Insets(
                Math.round(i.top * s), Math.round(i.left * s),
                Math.round(i.bottom * s), Math.round(i.right * s));
    }

    /**
     * Escala una Font.
     * No-op cuando Java2D ya escala.
     */
    public static Font scale(Font f) {
        if (java2dIsScaling) return f;
        float s = getScale();
        return s == 1.0f ? f : f.deriveFont(f.getSize2D() * s);
    }

    /**
     * Aplica el factor de escala a TODAS las fuentes de UIManager.
     * Solo para LaFs que no sean FlatLaf (FlatLaf ya lo maneja internamente).
     * No-op cuando Java2D ya escala.
     */
    public static void applyFontScaling() {
        if (java2dIsScaling) return;
        float s = getScale();
        if (s == 1.0f) return;
        UIManager.getDefaults().keys().asIterator().forEachRemaining(key -> {
            Object val = UIManager.get(key);
            if (val instanceof Font f) {
                UIManager.put(key, f.deriveFont(f.getSize2D() * s));
            }
        });
    }
}
