package local.hudbridge;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Одно соединение TCP с машиной. Только из одного потока. Без Android, проверяется обычной Java. */
final class Sender {
    static final int PORT = 47111;
    private static final int SILENT = 5000;   // машина отвечает раз в секунду
    interface Sockets { Socket open() throws IOException; }

    private Socket socket;
    private String host = "";
    private long heard;
    private final StringBuilder in = new StringBuilder();
    private int features = -1;

    /** Что умеет приборка: -1 - машина ещё не ответила, 0 - приборка недоступна. */
    int features() { return features; }

    void send(String to, String line, Sockets make) throws IOException {
        try {
            if (socket == null || !to.equals(host)) {
                close();
                Socket s = make.open();
                try {
                    s.setTcpNoDelay(true);
                    s.connect(new InetSocketAddress(to, PORT), 2000);
                } catch (IOException | RuntimeException e) { s.close(); throw e; }
                socket = s;
                host = to;
                heard = now();
            }
            socket.getOutputStream().write(line.getBytes(StandardCharsets.UTF_8));
            read();
            if (now() - heard > SILENT) throw new IOException("машина не отвечает");
        } catch (IOException | RuntimeException e) { close(); throw e; }
    }
    private void read() throws IOException {
        InputStream i = socket.getInputStream();
        for (int n = Math.min(i.available(), 4096); n > 0; n--) {
            int c = i.read();
            if (c < 0) throw new IOException("машина закрыла соединение");
            if (c != '\n') { if (in.length() < 64) in.append((char) c); continue; }
            String[] p = in.toString().split(";");
            in.setLength(0);
            if (p.length == 3 && p[0].equals("HB1") && p[1].matches("\\d{1,4}")) { features = Integer.parseInt(p[1]); heard = now(); }
        }
    }
    void close() {
        if (socket != null) try { socket.close(); } catch (IOException e) { /* уже закрыт */ }
        socket = null;
        features = -1;
        in.setLength(0);
    }
    private static long now() { return System.nanoTime() / 1_000_000; }
}
