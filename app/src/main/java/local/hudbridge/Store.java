package local.hudbridge;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Адрес машины, значки и их названия. */
final class Store {
    private final SharedPreferences p;
    private final File dir;
    Store(Context c) {
        p = c.getSharedPreferences("bridge", Context.MODE_PRIVATE);
        dir = new File(c.getFilesDir(), "icons");
        dir.mkdirs();
        if (p.getInt("print", 1) < 2) { migrate(); p.edit().putInt("print", 2).apply(); }
    }
    /** Отпечатки версии 0.1 считались иначе: пересчитываем по сохранённым картинкам, названия остаются. */
    private void migrate() {
        for (String old : icons()) {
            Bitmap b = android.graphics.BitmapFactory.decodeFile(file(old).getPath());
            if (b == null) continue;
            String n = print(b);
            if (n.equals(old)) continue;
            String l = label(old);
            if (file(old).renameTo(file(n)) && !l.isEmpty()) label(n, l);
        }
    }
    static String print(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        return Icon.print(px, w, h);
    }
    /** Старые версии слали «всем в сети»; теперь нужен сам блок. */
    String host() { String h = p.getString("host", ""); return h.equals("172.16.224.255") || h.equals("172.16.224.254") ? "172.16.224.1" : h; }
    void host(String h) { p.edit().putString("host", h.trim()).apply(); }
    String label(String print) { return print == null ? "" : p.getString("icon_" + print, ""); }
    void label(String print, String l) { p.edit().putString("icon_" + print, l.trim()).apply(); }
    File file(String print) { return new File(dir, print + ".png"); }
    List<String> icons() {
        List<String> r = new ArrayList<>();
        String[] a = dir.list();
        if (a != null) { Arrays.sort(a); for (String s : a) if (s.endsWith(".png")) r.add(s.substring(0, s.length() - 4)); }
        return r;
    }
    void add(String print, Bitmap b) {
        try (FileOutputStream o = new FileOutputStream(file(print))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        catch (java.io.IOException e) { file(print).delete(); }
    }
}
