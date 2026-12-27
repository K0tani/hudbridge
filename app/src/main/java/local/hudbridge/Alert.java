package local.hudbridge;

/** Одно предупреждение и то, как оно уходит в машину. Без Android, проверяется обычной Java. */
final class Alert {
    static final char ACTIVE = 'A', NO_GPS = 'G', IDLE = 'N';
    final char state;
    final int kmh, metres;   // 0 - лимита нет; -1 - расстояние неизвестно
    Alert(char state, int kmh, int metres) { this.state = state; this.kmh = kmh; this.metres = metres; }

    /** "320 метров", "1,2 км", "1 200 м" -> метры; -1 - не разобрали. */
    static int metres(CharSequence s) {
        if (s == null) return -1;
        String t = s.toString().toLowerCase(java.util.Locale.ROOT).replaceAll("[\\s\\u00a0\\u202f]+", "").replace(',', '.');
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{1,6}(?:\\.\\d{1,3})?)(км|km|метр[а-я]*|м|m)$").matcher(t);
        if (!m.find()) return -1;
        double v = Double.parseDouble(m.group(1));
        if (m.group(2).startsWith("к") || m.group(2).startsWith("k")) v *= 1000;
        return v > 20000 ? -1 : (int) Math.round(v);
    }
    /** Другой объект: сменился лимит или метры выросли (GPS дрожит, поэтому на 40 и больше). */
    static boolean isNew(Alert before, Alert now) {
        if (before == null || before.state != ACTIVE || now.state != ACTIVE) return true;
        if (before.kmh > 0 && now.kmh > 0 && before.kmh != now.kmh) return true;
        return before.metres >= 0 && now.metres >= before.metres + 40;
    }
    /** Метры, как их покажет приборка: сотнями, под конец 50. То же правило в машине (hbcore.h). */
    static int step(int m) { return m < 0 ? -1 : m < 75 ? 50 : m < 150 ? 100 : (m + 50) / 100 * 100; }
    static int limit(CharSequence s) {
        if (s == null || !s.toString().trim().matches("\\d{1,3}")) return 0;
        int v = Integer.parseInt(s.toString().trim());
        return v <= 200 ? v : 0;
    }
    /** HB1;номер;состояние;лимит;метры;надпись - одна строка UTF-8. */
    String wire(int seq, String label) {
        String l = label == null ? "" : label.replaceAll("[;\\p{Cntrl}]", " ").trim();
        return "HB1;" + seq + ";" + state + ";" + kmh + ";" + metres + ";" + (state == ACTIVE ? l : "") + "\n";
    }
}
