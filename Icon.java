package local.hudbridge;

/** Отпечаток значка: 16x16 клеток, темнее или светлее среднего. Одинаковые значки разного размера дают близкие отпечатки. */
final class Icon {
    static final int N = 16, SAME = 22;
    static String print(int[] argb, int w, int h) {
        long[] sum = new long[N * N];
        int[] cnt = new int[N * N];
        long all = 0;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int p = argb[y * w + x], g = ((p >> 16 & 255) * 3 + (p >> 8 & 255) * 6 + (p & 255)) / 10;
                int c = y * N / h * N + x * N / w;
                sum[c] += g; cnt[c]++; all += g;
            }
        long mean = all / Math.max(1, w * h);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < N * N; i += 4) {
            int v = 0;
            for (int k = 0; k < 4; k++) v = v << 1 | (cnt[i + k] > 0 && sum[i + k] / cnt[i + k] >= mean ? 1 : 0);
            b.append(Character.forDigit(v, 16));
        }
        return b.toString();
    }
    static int distance(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return 999;
        int d = 0;
        for (int i = 0; i < a.length(); i++) d += Integer.bitCount(Character.digit(a.charAt(i), 16) ^ Character.digit(b.charAt(i), 16));
        return d;
    }
    /** Самый похожий из известных или null. */
    static String find(String p, Iterable<String> known) {
        String best = null;
        int bd = SAME + 1;
        for (String k : known) { int d = distance(p, k); if (d < bd) { bd = d; best = k; } }
        return best;
    }
}
