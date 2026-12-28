package local.hudbridge;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Сверху то, что видит приборка, ниже кнопки, адрес машины и журнал. */
public class MainActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Store store;
    private Known known;
    private Look look;
    private TextView sign, metres, state, link, log, tripText;
    private Button service, ride, test;
    private EditText host;
    private View main;
    private LinearLayout unknown;
    private boolean driving;
    private int shown = -1;
    private final Runnable refresh = new Runnable() {
        @Override public void run() { show(); ui.postDelayed(this, 500); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        look = new Look(this);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("icons.txt"), StandardCharsets.UTF_8))) {
            known = Known.read(r);
        } catch (java.io.IOException e) { known = new Known(); }

        LinearLayout v = look.column();
        v.setPadding(look.dp(16), look.dp(20), look.dp(16), look.dp(32));
        look.add(v, look.text("HudBridge", 26, Look.TEXT, true), 0);
        look.add(v, screen(), 16);
        look.add(v, service = look.button("Включить службу", true, x -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))), 14);
        look.add(v, ride = look.button("Режим поездки", true, x -> drive(true)), 14);
        look.add(v, test = look.button("Тест на приборке", false, x -> test()), 10);
        look.add(v, car(), 24);
        look.add(v, unknown = look.card(), 14);
        LinearLayout j = look.card();
        look.add(j, look.text("Журнал", 18, Look.TEXT, true), 0);
        look.add(j, log = look.text("", 15, Look.SOFT, false), 10);
        log.setLineSpacing(look.dp(6), 1);
        log.setTextIsSelectable(true);
        look.add(v, j, 14);

        ScrollView s = new ScrollView(this);
        s.setBackgroundColor(Look.BACK);
        s.setFillViewport(true);
        s.addView(v);
        main = s;
        tripText = look.text("", 17, 0xFF707070, false);
        tripText.setGravity(Gravity.CENTER);
        tripText.setBackgroundColor(0xFF000000);
        setContentView(main);
    }

    /** Та же надпись и те же шаги метров, что на приборке. */
    private View screen() {
        LinearLayout c = look.card();
        look.add(c, look.text("На приборке", 14, Look.SOFT, false), 0);
        look.add(c, sign = look.text("", 34, Look.TEXT, true), 10);
        look.add(c, metres = look.text("", 24, Look.SIGN, true), 2);
        look.add(c, state = look.text("", 15, Look.SOFT, false), 16);
        look.add(c, link = look.text("", 15, Look.SOFT, false), 6);
        return c;
    }
    private View car() {
        LinearLayout c = look.card();
        look.add(c, look.text("Адрес машины", 18, Look.TEXT, true), 0);
        look.add(c, look.text("Подключите телефон к Wi-Fi машины и нажмите «Найти». Пустое поле - ничего не отправлять.", 14, Look.SOFT, false), 6);
        host = look.field("172.16.224.1");
        host.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        host.setText(store.host());
        look.add(c, host, 14);
        look.add(c, look.row(look.button("Найти", false, x -> find()), look.button("Сохранить", false, x -> {
            store.host(host.getText().toString());
            say(store.host().isEmpty() ? "Отправка выключена" : "Адрес сохранён");
        })), 10);
        return c;
    }

    private void show() {
        boolean on = BridgeService.running, testing = BridgeService.demo >= 0;
        Alert a = BridgeService.seen;
        boolean ahead = on && a.state == Alert.ACTIVE;
        sign.setText(!ahead ? "Пусто" : BridgeService.seenLabel.isEmpty() ? "Внимание" : BridgeService.seenLabel);
        sign.setTextColor(ahead ? Look.TEXT : 0xFF5C636B);
        int m = ahead ? Alert.step(a.metres) : -1;
        metres.setText(m < 0 ? " " : m + " м");
        String what = !on ? "Служба выключена" : testing ? "Идёт тест" : !BridgeService.window ? "Окошка HUD Speed не видно"
                : a.state == Alert.NO_GPS ? "HUD Speed ищет GPS" : "HUD Speed работает";
        dot(state, what, !on ? Look.BAD : testing || BridgeService.window && a.state != Alert.NO_GPS ? Look.GOOD : Look.SIGN);
        int l = BridgeService.link;
        link.setVisibility(on ? View.VISIBLE : View.GONE);
        dot(link, l == BridgeService.OK ? "Машина на связи, приборка готова"
                : l == BridgeService.NO_PANEL ? "Машина на связи, приборка недоступна" : l == BridgeService.WAITING ? "Подключаюсь к машине" : l == BridgeService.NO_WIFI ? "Нет Wi-Fi"
                : l == BridgeService.FAILED ? "Нет связи с машиной" : "Адрес машины не задан",
                l == BridgeService.OK ? Look.GOOD : l == BridgeService.OFF ? Look.SOFT : l == BridgeService.NO_PANEL || l == BridgeService.WAITING ? Look.SIGN : Look.BAD);
        service.setVisibility(on ? View.GONE : View.VISIBLE);
        ride.setVisibility(on ? View.VISIBLE : View.GONE);
        test.setVisibility(on ? View.VISIBLE : View.GONE);
        test.setText(testing ? "Остановить тест" : "Тест на приборке");
        log.setText(BridgeService.log.isEmpty() ? "Предупреждений пока не было" : String.join("\n", BridgeService.log));
        tripText.setText((ahead ? sign.getText() + (m < 0 ? "" : "  " + m + " м") : what) + "\n\nНазад - выйти");
        if (store.icons().size() != shown) listUnknown();
    }
    private void dot(TextView t, String s, int color) {
        android.text.SpannableString p = new android.text.SpannableString("\u25CF  " + s);
        p.setSpan(new android.text.style.ForegroundColorSpan(color), 0, 1, 0);
        t.setText(p);
    }
    private void say(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private void test() {
        BridgeService.demo = BridgeService.demo >= 0 ? -1 : SystemClock.elapsedRealtime();
        if (BridgeService.demo >= 0 && store.host().isEmpty()) say("Адрес машины не задан: тест виден только здесь");
        show();
    }
    private void find() {
        String found = headUnit();
        if (found != null) host.setText(found);
        say(found != null ? "Нашёл " + found + ". Нажмите «Сохранить»" : "Не нашёл. Подключите Wi-Fi машины");
    }

    /** Чёрный тусклый экран, который не гаснет: иначе телефон заблокируется, и окошко HUD Speed пропадёт. */
    private void drive(boolean on) {
        driving = on;
        WindowManager.LayoutParams a = getWindow().getAttributes();
        a.screenBrightness = on ? 0.01f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        getWindow().setAttributes(a);
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(on ? tripText : main);
    }
    @Override public void onBackPressed() { if (driving) drive(false); else super.onBackPressed(); }
    @Override protected void onResume() { super.onResume(); ui.post(refresh); }
    @Override protected void onPause() { ui.removeCallbacks(refresh); super.onPause(); }

    /** Адреса в сети CarPlay раздаёт сам блок, поэтому он и есть DHCP-сервер. null - Wi-Fi нет или адрес не сообщён. */
    private String headUnit() {
        android.net.ConnectivityManager cm = getSystemService(android.net.ConnectivityManager.class);
        for (android.net.Network n : cm.getAllNetworks()) {
            android.net.NetworkCapabilities c = cm.getNetworkCapabilities(n);
            android.net.LinkProperties l = cm.getLinkProperties(n);
            if (c != null && l != null && c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) && l.getDhcpServerAddress() != null)
                return l.getDhcpServerAddress().getHostAddress();
        }
        return null;
    }

    /** Только те значки, которых нет во встроенном списке; снятые старыми версиями «Камера» и «Муляж» сюда не попадают. */
    private void listUnknown() {
        List<String> all = store.icons(), left = new ArrayList<>();
        List<Bitmap> pictures = new ArrayList<>();
        shown = all.size();
        for (String p : all) {
            Bitmap b = BitmapFactory.decodeFile(store.file(p).getPath());
            if (b == null) continue;
            int w = b.getWidth(), h = b.getHeight();
            int[] px = new int[w * h];
            b.getPixels(px, 0, w, 0, 0, w, h);
            if (known.find(px, w, h) == null) { left.add(p); pictures.add(b); }
        }
        unknown.removeAllViews();
        unknown.setVisibility(left.isEmpty() ? View.GONE : View.VISIBLE);
        look.add(unknown, look.text("Незнакомые значки", 18, Look.TEXT, true), 0);
        look.add(unknown, look.text("Подпишите, и название появится на приборке.", 14, Look.SOFT, false), 6);
        for (int i = 0; i < left.size(); i++) {
            String p = left.get(i);
            ImageView pic = new ImageView(this);
            pic.setImageBitmap(pictures.get(i));
            EditText e = look.field("Название");
            e.setText(store.label(p));
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(pic, new LinearLayout.LayoutParams(look.dp(52), look.dp(52)));
            LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            wide.leftMargin = look.dp(12);
            r.addView(e, wide);
            look.add(unknown, r, 16);
            look.add(unknown, look.button("Сохранить название", false, x -> { store.label(p, e.getText().toString()); say("Название сохранено"); }), 10);
        }
    }
}
