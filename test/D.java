package local.hudbridge;
/** Прогон теста: каждая строка раз в 500 мс, как шлёт служба. */
public class D {
  public static void main(String[] a) {
    int n = 0; Alert prev = null; java.util.Set<String> seen = new java.util.LinkedHashSet<>();
    for (long t = 0; ; t += 500) {
      Demo d = Demo.at(t);
      if (d == null) { if (t != Demo.LIMIT) throw new AssertionError(t); break; }
      if (d.alert.state == Alert.ACTIVE) { seen.add(d.label); if (d.alert.metres < -1 || d.alert.metres > 420) throw new AssertionError(); }
      n++; prev = d.alert;
      if (a.length > 0 && t < Long.parseLong(a[0])) System.out.print(d.alert.wire(n, d.label));
    }
    if (seen.size() != 5) throw new AssertionError(seen);
    System.err.println("тест-поездка: " + n + " строк, " + seen);
  }
}
