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
    }
    String host() { return p.getString("host", ""); }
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
