package local.hudbridge;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Внешний вид: цвета, отступы, карточки, кнопки. Размеры в dp, поэтому на любом экране одинаково. */
final class Look {
    static final int BACK = 0xFF0F1113, CARD = 0xFF1A1D21, FIELD = 0xFF25292E, LINE = 0xFF3A4047;
    static final int TEXT = 0xFFF3F3F0, SOFT = 0xFFA3A9B0, SIGN = 0xFFFFC02E, ON_SIGN = 0xFF17130A, GOOD = 0xFF5CCB8A, BAD = 0xFFFF7A66;
    private final Context c;
    private final float k;
    Look(Context c) { this.c = c; k = c.getResources().getDisplayMetrics().density; }
    int dp(int v) { return Math.round(v * k); }

    GradientDrawable shape(int fill, int radius, int line) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (line != 0) g.setStroke(dp(1), line);
        return g;
    }
    private Drawable press(int fill, int line, int wave) { return new RippleDrawable(ColorStateList.valueOf(wave), shape(fill, 14, line), null); }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }
    /** main - жёлтая, главная на экране; остальные с рамкой. */
    Button button(String s, boolean main, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setGravity(Gravity.CENTER);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(52));
        b.setMinimumHeight(dp(52));
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint(b, main);
        b.setOnClickListener(l);
        return b;
    }
    void paint(Button b, boolean main) {
        b.setTextColor(main ? ON_SIGN : TEXT);
        b.setBackground(main ? press(SIGN, 0, 0x40000000) : press(FIELD, LINE, 0x40FFFFFF));
    }
    EditText field(String hint) {
        EditText e = new EditText(c);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setTextSize(18);
        e.setTextColor(TEXT);
        e.setHintTextColor(0xFF7D848C);
        e.setMinHeight(dp(52));
        e.setPadding(dp(14), dp(8), dp(14), dp(8));
        e.setBackground(shape(FIELD, 14, LINE));
        return e;
    }
    LinearLayout column() { LinearLayout v = new LinearLayout(c); v.setOrientation(LinearLayout.VERTICAL); return v; }
    LinearLayout card() {
        LinearLayout v = column();
        v.setPadding(dp(18), dp(18), dp(18), dp(18));
        v.setBackground(shape(CARD, 22, 0));
        return v;
    }
    /** Строка из частей одинаковой ширины с промежутком 10. */
    LinearLayout row(View... parts) {
        LinearLayout r = new LinearLayout(c);
        for (int i = 0; i < parts.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) p.leftMargin = dp(10);
            r.addView(parts[i], p);
        }
        return r;
    }
    void add(LinearLayout to, View v, int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(gap);
        to.addView(v, p);
    }
}
