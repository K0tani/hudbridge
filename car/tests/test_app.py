"""Запускает приложение так, как NBT Manager, играет за телефон (TCP) и за приборку (сокет NBT_HUD_FD)."""
import fcntl, os, signal, socket, struct, subprocess, sys, tempfile, time
APP = sys.argv[1]
ms = lambda: int(time.monotonic() * 1000)
def frame(kind, detail=0): return struct.pack("<4BQI97s", 1, kind, detail, 0, ms(), 0, b"")
class Car:
    def __init__(self, features=7, mode="user"):
        self.features = features
        rr, rw = os.pipe(); lease = tempfile.TemporaryFile()
        self.hud, child = socket.socketpair(socket.AF_UNIX, socket.SOCK_DGRAM)
        self.hud.setblocking(False); child.setblocking(False)
        def pre():
            keep = [fcntl.fcntl(f, fcntl.F_DUPFD, 40) for f in (rw, lease.fileno(), child.fileno())]
            for f, n in zip(keep, (3, 4, 21)): os.dup2(f, n)
            os.closerange(22, 60)
        env = dict(os.environ, NBT_LAUNCH=mode, NBT_BRIDGE="1.26", NBT_BRIDGE_CAPS="net,hud", NBT_HUD_FD="21", NBT_NET="tcp:47111@uap0+wfd0")
        self.p = subprocess.Popen([APP, "--ready-fd", "3", "--lease-fd", "4"], env=env, preexec_fn=pre, close_fds=False, stderr=subprocess.PIPE)
        os.close(rw); child.close(); self.ready = rr
        assert os.read(rr, 1) == b"R", self.p.stderr.read()
        self.last = 0; self.got = []
    def run(self, seconds, phone=None, line=None):
        """Крутит время: предложение приборки раз в 0,3 с, строка телефона раз в 0,5 с. Возвращает смену показаний."""
        out = []; end = time.monotonic() + seconds; nl = 0
        while time.monotonic() < end:
            if time.monotonic() - self.last > .3: self.last = time.monotonic(); self.hud.send(frame(5, self.features))
            if phone and line and time.monotonic() - nl > .5: nl = time.monotonic(); phone.sendall(line.encode())
            try:
                while True:
                    d = self.hud.recv(5000); v, kind, detail, r, t, num, label = struct.unpack("<4BQI97s", d)
                    assert v == 1 and r == 0 and abs(ms() - t) < 500
                    s = (kind, detail, num, label.split(b"\0")[0].decode())
                    self.got.append((time.monotonic(), s))
                    if not out or out[-1] != s: out.append(s)
            except BlockingIOError: pass
            time.sleep(.02)
        if len(out) > 1 and out[0] == getattr(self, 'before', None): out = out[1:]   # хвост прошлого показа
        if out: self.before = out[-1]
        return out
    def stop(self):
        self.p.send_signal(signal.SIGTERM); assert self.p.wait(3) == 0
        return self.p.stderr.read().decode()
def phone():
    s = socket.create_connection(("127.0.0.1", 47111), 2); return s
A = lambda n, m, l: f"HB1;{n};A;60;{m};{l}\n"
IDLE = "HB1;9;N;0;-1;\n"

c = Car(mode="check"); time.sleep(.3)
try: phone(); raise SystemExit("при проверке порт открыт")
except ConnectionRefusedError: pass
c.stop()

c = Car(); ph = phone(); c.run(.6)
assert c.run(1.2, ph, A(1, 320, "Камера")) == [(3, 2, 300, "Камера")]
assert c.run(1.2, ph, A(2, 140, "Камера")) == [(3, 2, 100, "Камера")]
assert c.run(1.2, ph, A(3, 60, "Камера")) == [(3, 2, 50, "Камера")]
assert c.run(1.2, ph, A(4, 200, "Переезд")) == [(3, 2, 200, "Переезд")]
gaps = [b[0] - a[0] for a, b in zip(c.got, c.got[1:])]; assert max(gaps) < 1.0, max(gaps)   # запись живёт 1,2 с
assert c.run(1, ph, A(5, -1, "Засада")) == [(1, 0, 0, "Засада")]            # без метров - строка
assert c.run(1, ph, IDLE) == [(0, 0, 0, "")]                                # убрать один раз
ph.setblocking(False); ans = ph.recv(4096).decode().split("\n"); assert "HB1;7;1" in ans and "HB1;7;0" in ans, ans; ph.setblocking(True)
ph.sendall(b"GET / HTTP/1.1\r\n" + b"x" * 5000 + b"\n"); ph.sendall(A(6, 300, "Камера").encode()[:9]); c.run(.3)
ph.sendall(A(6, 300, "Камера").encode()[9:]); assert (3, 2, 300, "Камера") in c.run(.6)       # мусор и разорванная строка
ph2 = phone(); c.run(.3); assert ph.recv(10000) is not None                                    # новый телефон вытесняет старый
assert c.run(1, ph2, A(7, 100, "Лежачий"))[-1] == (3, 2, 100, "Лежачий")
ph2.close(); end = c.run(3.5); assert end[-1] == (0, 0, 0, ""), end                           # телефон пропал - надпись убрана
ph = phone(); c.features = 0; c.run(1.6); assert c.run(1, ph, A(8, 300, "Камера")) == []      # приборка занята: молчим
c.features = 7; assert c.run(1, ph, A(9, 300, "Камера")) == [(3, 2, 300, "Камера")]
log = c.stop()
print("приложение: все проверки прошли"); print(log)
