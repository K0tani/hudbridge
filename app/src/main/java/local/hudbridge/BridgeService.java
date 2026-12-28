package local.hudbridge;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Дважды в секунду читает окошко HUD Speed и отправляет предупреждение в машину. */
public class BridgeService extends AccessibilityService {
    static volatile String status = "Служба выключена";
    static volatile String sent = "";
    static long demo = -1;   // когда начался тест; -1 - выключен. Только главный поток
    static boolean running;
    static Alert seen = new Alert(Alert.IDLE, 0, -1);   // что сейчас ушло в машину, для экрана программы
    static String seenLabel = "";
    static boolean window;                               // окошко HUD Speed на экране
    static final int OFF = 0, NO_WIFI = 1, OK = 2, FAILED = 3, NO_PANEL = 4, WAITING = 5;
    static volatile int link = OFF;
    static final java.util.ArrayDeque<String> log = new java.util.ArrayDeque<>();   // только главный поток
    private String logged = "";
    private Alert prev;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService net = Executors.newSingleThreadExecutor();
    private final Sender car = new Sender();                 // только поток net
    private final AtomicBoolean busy = new AtomicBoolean();
    private Store store;
    private Known known;
    private int seq;
    private long lastSend, lastShot;
    private char lastState = 0;
    private boolean shooting;
    private String icon, candidate;   // подтверждённый отпечаток; увиденный один раз
    private String name;              // название из встроенного списка

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            try { poll(); } catch (RuntimeException e) { status = "Ошибка чтения: " + e; }
            ui.postDelayed(this, 500);
        }
    };
    @Override protected void onServiceConnected() {
        store = new Store(this);
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open("icons.txt"), StandardCharsets.UTF_8))) {
            known = Known.read(r);
        } catch (java.io.IOException e) { known = new Known(); }
        running = true;
        ui.removeCallbacks(tick); ui.post(tick); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }   // хватает опроса
    @Override public void onInterrupt() { }
    @Override public void onDestroy() {
        ui.removeCallbacks(tick);
        running = false;
        demo = -1;
        net.execute(car::close);
        net.shutdown();
        status = "Служба выключена";
        super.onDestroy();
    }

    /** Окошко поверх карты; само приложение, открытое на весь экран, не подходит. */
    private AccessibilityNodeInfo overlay() {
        for (AccessibilityWindowInfo w : getWindows()) {
            if (w.getType() == AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo r = w.getRoot();
            if (r != null && r.getPackageName() != null && r.getPackageName().toString().startsWith("air.StrelkaHUD")) return r;
        }
        return null;
    }
    private static AccessibilityNodeInfo find(AccessibilityNodeInfo r, String id) {
        List<AccessibilityNodeInfo> l = r.findAccessibilityNodeInfosByViewId(r.getPackageName() + ":id/" + id);
        return l == null || l.isEmpty() ? null : l.get(0);
    }
    private static CharSequence text(AccessibilityNodeInfo n) { return n == null ? null : n.getText(); }

    private void poll() {
        AccessibilityNodeInfo r = overlay(), cam = r == null ? null : find(r, "cam_icon");
        if (demo >= 0) {
            Demo d = cam != null ? null : Demo.at(SystemClock.elapsedRealtime() - demo);   // настоящее предупреждение важнее теста
            if (d != null) {
                status = "ТЕСТ: " + (d.label.isEmpty() ? "пусто" : d.label + (d.alert.metres >= 0 ? ", " + d.alert.metres + " м" : ""));
                seen = d.alert;
                seenLabel = d.label;
                send(d.alert.wire(++seq, d.label));
                return;
            }
            demo = -1;
            lastState = 0;
        }
        Alert a;
        if (cam != null)
            a = new Alert(Alert.ACTIVE, Alert.limit(text(find(r, "cam_speed_txt"))), Alert.metres(text(find(r, "distance_txt"))));
        else
            a = new Alert(r != null && find(r, "gps_search") != null ? Alert.NO_GPS : Alert.IDLE, 0, -1);
        // новый объект может прийти сразу за старым, окошко при этом не закрывается
        if (cam == null || Alert.isNew(prev, a)) icon = candidate = name = null;
        prev = a;
        if (cam != null) shoot(cam);
        String label = name != null ? name : store.label(icon);
        seen = a;
        seenLabel = label;
        window = r != null;
        long now = SystemClock.elapsedRealtime();
        if (a.state != lastState || a.state == Alert.ACTIVE || now - lastSend >= 2000) { lastSend = now; send(a.wire(++seq, label)); }
        lastState = a.state;
        if (cam != null) note(a, label);
        status = r == null ? "Окошко HUD Speed не видно" : a.state == Alert.NO_GPS ? "HUD Speed ищет GPS" : a.state == Alert.IDLE ? "Впереди чисто"
                : (label.isEmpty() ? "Значок без названия" : label) + (a.kmh > 0 ? " " + a.kmh : "") + (a.metres >= 0 ? ", " + a.metres + " м" : "");
    }

    /** Строка в журнале на экране: каждый объект один раз, с надписью, когда она станет известна. */
    private void note(Alert a, String label) {
        String key = (name != null ? "" : icon) + "|" + label + "|" + a.kmh;
        if (key.equals(logged)) return;
        logged = key;
        String what = !label.isEmpty() ? label : icon == null ? "значок ещё не снят" : label.isEmpty() ? "без названия, " + icon.substring(0, 6) : label;
        log.addFirst(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(new java.util.Date()) + "  " + what
                + (a.kmh > 0 ? "  лимит " + a.kmh : "") + (a.metres >= 0 ? "  " + a.metres + " м" : "  без метров"));
        while (log.size() > 40) log.removeLast();
    }

    /** Значок - картинка без текста: снимаем экран, вырезаем его. Засчитываем, когда два снимка подряд совпали; потом перепроверяем раз в 3 с. */
    private void shoot(AccessibilityNodeInfo cam) {
        long now = SystemClock.elapsedRealtime();
        final Rect b = new Rect();
        cam.getBoundsInScreen(b);
        if (shooting || now - lastShot < (icon == null && name == null ? 1100 : 3000) || b.width() < 40 || Math.abs(b.width() - b.height()) > b.width() / 10) return;
        shooting = true;
        lastShot = now;
        takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
            @Override public void onSuccess(ScreenshotResult s) {
                shooting = false;
                Bitmap crop = null;
                try {
                    Bitmap hw = Bitmap.wrapHardwareBuffer(s.getHardwareBuffer(), s.getColorSpace());
                    if (hw != null && b.left >= 0 && b.top >= 0 && b.right <= hw.getWidth() && b.bottom <= hw.getHeight()) {
                        Bitmap soft = hw.copy(Bitmap.Config.ARGB_8888, false);
                        crop = Bitmap.createBitmap(soft, b.left, b.top, b.width(), b.height());
                    }
                } finally { s.getHardwareBuffer().close(); }
                AccessibilityNodeInfo r = overlay(), c = r == null ? null : find(r, "cam_icon");
                if (crop == null || c == null) return;
                Rect again = new Rect();
                c.getBoundsInScreen(again);
                if (!again.equals(b)) return;   // пока снимали, окошко изменилось
                int w = crop.getWidth(), h = crop.getHeight();
                int[] px = new int[w * h];
                crop.getPixels(px, 0, w, 0, 0, w, h);
                String n = known.find(px, w, h);
                if (n != null) { name = n; return; }
                String p = Store.print(crop);
                boolean twice = Icon.distance(p, candidate) <= Icon.SAME;
                candidate = p;
                String old = Icon.find(p, store.icons());
                if (old != null) { if (icon == null || twice) icon = old; return; }
                if (twice) { store.add(p, crop); icon = p; }
            }
            @Override public void onFailure(int code) { shooting = false; }
        });
    }

    /** Пока прошлая строка ещё уходит, новую пропускаем: через полсекунды будет свежая. */
    private void send(final String line) {
        final String host = store.host();
        if (!busy.compareAndSet(false, true)) return;
        net.execute(() -> {
            try {
                if (host.isEmpty()) { car.close(); link = OFF; return; }
                // Wi-Fi машины без интернета: иначе Android пойдёт через мобильную сеть
                ConnectivityManager cm = getSystemService(ConnectivityManager.class);
                Network wifi = null;
                for (Network n : cm.getAllNetworks()) {
                    NetworkCapabilities c = cm.getNetworkCapabilities(n);
                    if (c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) { wifi = n; break; }
                }
                if (wifi == null) { car.close(); link = NO_WIFI; return; }
                final Network via = wifi;
                car.send(host, line, () -> via.getSocketFactory().createSocket());
                link = car.features() > 0 ? OK : car.features() == 0 ? NO_PANEL : WAITING;
            } catch (Exception e) {
                sent = String.valueOf(e.getMessage());
                link = FAILED;
            } finally { busy.set(false); }
        });
    }
}
