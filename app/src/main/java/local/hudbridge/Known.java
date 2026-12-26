package local.hudbridge;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Значки HUD Speed, известные заранее: цветная сетка 16x16, сравнение по корреляции (яркость и размер не важны). */
final class Known {
    static final int N = 16;
    static final double MIN = 0.80, GAP = 0.02;
    private final List<String> labels = new ArrayList<>();
    private final List<float[]> grids = new ArrayList<>();
    private final List<Double> dark = new ArrayList<>();

    static Known read(BufferedReader r) throws IOException {
        Known k = new Known();
        for (String s; (s = r.readLine()) != null; ) {
            int i = s.indexOf(';');
            if (i < 1) continue;
            byte[] b = Base64.getDecoder().decode(s.substring(i + 1).trim());
            float[] g = new float[b.length];
            for (int j = 0; j < g.length; j++) g[j] = b[j] & 255;
            k.labels.add(s.substring(0, i));
            k.grids.add(unit(g));
            k.dark.add(dark(g));
        }
        return k;
    }
    /** Средний цвет клеток; скруглённые углы и края отрезаны. */
    static float[] grid(int[] px, int w, int h) {
        float[] g = new float[N * N * 3];
        double mx = w * 0.07, my = h * 0.07, cw = (w - 2 * mx) / N, ch = (h - 2 * my) / N;
        for (int cy = 0; cy < N; cy++)
            for (int cx = 0; cx < N; cx++) {
                double y0 = my + cy * ch, y1 = y0 + ch, x0 = mx + cx * cw, x1 = x0 + cw, sum = 0, r = 0, gr = 0, b = 0;
                for (int y = (int) y0; y < y1 && y < h; y++) {
                    double wy = Math.min(y + 1, y1) - Math.max(y, y0);
                    for (int x = (int) x0; x < x1 && x < w; x++) {
                        double a = wy * (Math.min(x + 1, x1) - Math.max(x, x0));
                        int p = px[y * w + x];
                        r += a * (p >> 16 & 255); gr += a * (p >> 8 & 255); b += a * (p & 255); sum += a;
                    }
                }
                int i = (cy * N + cx) * 3;
                g[i] = (float) (r / sum); g[i + 1] = (float) (gr / sum); g[i + 2] = (float) (b / sum);
            }
        return g;
    }
    /** Самая тёмная клетка относительно самой светлой: у камеры почти 0, у серого муляжа больше половины. */
    private static double dark(float[] g) {
        double lo = 999, hi = 1;
        for (int i = 0; i < g.length; i += 3) { double v = (g[i] + g[i + 1] + g[i + 2]) / 3; lo = Math.min(lo, v); hi = Math.max(hi, v); }
        return lo / hi;
    }
    private static float[] unit(float[] g) {
        double m = 0, s = 0;
        for (float v : g) m += v;
        m /= g.length;
        for (float v : g) s += (v - m) * (v - m);
        s = Math.sqrt(s);
        float[] o = new float[g.length];
        for (int i = 0; i < g.length; i++) o[i] = s < 1 ? 0 : (float) ((g[i] - m) / s);
        return o;
    }
    double best;
    /** Название или null, если значок незнаком либо одинаково похож на два с разными названиями. */
    String find(int[] px, int w, int h) {
        float[] raw = grid(px, w, h), q = unit(raw);
        String l = null;
        int bi = -1, si = -1;
        best = -1;
        double second = -1;
        for (int k = 0; k < grids.size(); k++) {
            double c = 0;
            float[] g = grids.get(k);
            for (int i = 0; i < g.length; i++) c += g[i] * q[i];
            if (c > best) {
                if (l != null && !labels.get(k).equals(l)) { second = best; si = bi; }
                best = c; l = labels.get(k); bi = k;
            } else if (c > second && !labels.get(k).equals(l)) { second = c; si = k; }
        }
        if (best < MIN) return null;
        if (best - second >= GAP) return l;
        double d = dark(raw), a = Math.abs(d - dark.get(bi)), b = Math.abs(d - dark.get(si));
        return Math.abs(a - b) < 0.1 ? null : a < b ? l : labels.get(si);
    }
    int size() { return labels.size(); }
}
