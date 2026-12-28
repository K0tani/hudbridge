package local.hudbridge;
/** Настоящий Sender против настоящего приложения для машины (собранного для компьютера). */
public class S {
  public static void main(String[] a) throws Exception {
    Sender s = new Sender(); long t = System.currentTimeMillis(); int ok = 0, bad = 0;
    for (int i = 0; System.currentTimeMillis() - t < Long.parseLong(a[0]); i++) {
      Demo d = Demo.at(System.currentTimeMillis() - t + 5000);
      try { s.send("127.0.0.1", d.alert.wire(i, d.label), java.net.Socket::new); ok++; } catch (java.io.IOException e) { bad++; }
      Thread.sleep(500);
    }
    System.out.println("отправлено " + ok + ", ошибок " + bad + ", приборка " + s.features()); s.close();
  }
}
