package local.hudbridge;

/** Поездка без поездки: те же предупреждения, что приходят от HUD Speed, по кругу. Без Android. */
final class Demo {
    static final long LIMIT = 10 * 60_000;   // сама выключается через 10 минут
    private static final int SPEED = 14;     // м/с, около 50 км/ч
    private static final int PAUSE = 6000;
    //                                     лимит, метры в начале; -1 - без метров, 5 секунд
    private static final Object[][] ROAD = {
        {"Камера", 60, 420}, {"Переезд", 0, 310}, {"Лежачий", 0, 150}, {"Засада", 0, -1}, {"Наблюдение", 40, 260}};

    final Alert alert;
    final String label;
    private Demo(Alert a, String l) { alert = a; label = l; }

    /** Что показывать через ms после старта; null - время вышло. */
    static Demo at(long ms) {
        if (ms < 0 || ms >= LIMIT) return null;
        long round = 0;
        for (Object[] o : ROAD) round += length(o) + PAUSE;
        long t = ms % round;
        for (Object[] o : ROAD) {
            if (t < PAUSE) break;
            t -= PAUSE;
            int m = (Integer) o[2];
            if (t < length(o)) return new Demo(new Alert(Alert.ACTIVE, (Integer) o[1], m < 0 ? -1 : (int) (m - t * SPEED / 1000)), (String) o[0]);
            t -= length(o);
        }
        return new Demo(new Alert(Alert.IDLE, 0, -1), "");
    }
    private static long length(Object[] o) { int m = (Integer) o[2]; return m < 0 ? 5000 : m * 1000L / SPEED; }
}
