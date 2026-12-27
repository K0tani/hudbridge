package local.hudbridge;

import android.app.Activity;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Store store;
    private TextView now, log, tripText;
    private View main, trip;
    private boolean driving;
    private Button test;
    private LinearLayout icons;
    private int shown = -1;
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            tripText.setText(BridgeService.status + "\n\nНазад - выйти");
            test.setText(BridgeService.demo >= 0 ? "Остановить тест" : "Тест на приборке");
            now.setText(BridgeService.status + "\n" + BridgeService.sent);
            log.setText(BridgeService.log.isEmpty() ? "Пока пусто" : String.join("\n", BridgeService.log));
            if (store.icons().size() != shown) listIcons();
            ui.postDelayed(this, 500);
        }
    };
    private TextView text(String s, int sp) { TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setPadding(0, 24, 0, 8); return t; }
    private Button button(String s, View.OnClickListener l) { Button b = new Button(this); b.setText(s); b.setOnClickListener(l); return b; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(48, 48, 48, 48);
        v.addView(now = text("", 20));
        v.addView(button("Включить службу", x -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        v.addView(button("Режим поездки", x -> drive(true)));
        v.addView(test = button("", x -> {
            if (BridgeService.running) BridgeService.demo = BridgeService.demo >= 0 ? -1 : android.os.SystemClock.elapsedRealtime();
            else android.widget.Toast.makeText(this, "Сначала включите службу", android.widget.Toast.LENGTH_LONG).show();
        }));
        v.addView(text("Адрес машины (пусто - не отправлять)", 14));
        EditText host = new EditText(this);
        host.setSingleLine(true);
        host.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        host.setText(store.host());
        v.addView(host);
        v.addView(button("Найти адрес машины", x -> {
            String found = headUnit();
            if (found != null) host.setText(found);
            android.widget.Toast.makeText(this, found != null ? "Нашёл " + found + ". Проверьте и сохраните" : "Не нашёл. Подключите Wi-Fi машины", android.widget.Toast.LENGTH_LONG).show();
        }));
        v.addView(button("Сохранить адрес", x -> store.host(host.getText().toString())));
        v.addView(text("Незнакомые значки", 20));
        icons = new LinearLayout(this);
        icons.setOrientation(LinearLayout.VERTICAL);
        v.addView(icons);
        v.addView(text("Журнал предупреждений", 20));
        v.addView(log = text("", 14));
        log.setTextIsSelectable(true);
        ScrollView s = new ScrollView(this);
        s.addView(v);
        s.setFitsSystemWindows(true);
        tripText = text("", 16);
        tripText.setTextColor(0xFF707070);
        tripText.setGravity(android.view.Gravity.CENTER);
        tripText.setBackgroundColor(0xFF000000);
        trip = tripText;
        main = s;
        setContentView(main);
    }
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
    /** Чёрный тусклый экран, который не гаснет: иначе телефон заблокируется, и окошко HUD Speed пропадёт. */
    private void drive(boolean on) {
        driving = on;
        android.view.WindowManager.LayoutParams a = getWindow().getAttributes();
        a.screenBrightness = on ? 0.01f : android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
        getWindow().setAttributes(a);
        if (on) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(on ? trip : main);
    }
    @Override public void onBackPressed() { if (driving) drive(false); else super.onBackPressed(); }
    @Override protected void onResume() { super.onResume(); ui.post(refresh); }
    @Override protected void onPause() { ui.removeCallbacks(refresh); super.onPause(); }

    private void listIcons() {
        shown = store.icons().size();
        icons.removeAllViews();
        if (shown == 0) icons.addView(text("Нет. 42 типа программа знает сама", 14));
        for (String p : store.icons()) {
            ImageView i = new ImageView(this);
            i.setImageBitmap(BitmapFactory.decodeFile(store.file(p).getPath()));
            icons.addView(i, new LinearLayout.LayoutParams(200, 200));
            EditText e = new EditText(this);
            e.setSingleLine(true);
            e.setHint("Название, до 9 букв");
            e.setText(store.label(p));
            icons.addView(e);
            icons.addView(button("Сохранить название", x -> store.label(p, e.getText().toString())));
        }
    }
}
