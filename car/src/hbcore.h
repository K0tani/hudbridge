// SPDX-License-Identifier: MPL-2.0
// hbcore.h - the phone's line "HB1;seq;A|N|G;kmh;metres;label" -> the text under the arrow. Pure code: no I/O, no clock.
#pragma once
namespace hb {
typedef unsigned u32;
enum { kPort = 47111, kFreshMs = 2500, kNamelessMs = 1500, kLabel = 48 };

struct Line { char state; int metres; char label[kLabel]; };

inline bool number(const char *&p, const char *e, int &v) {
  bool neg = p < e && *p == '-';
  if (neg) p++;
  int n = 0;
  for (v = 0; p < e && *p >= '0' && *p <= '9'; p++) { if (++n > 9) return false; v = v * 10 + (*p - '0'); }
  if (neg) v = -v;
  return n > 0 && p < e && *p++ == ';';
}
// Anyone on the car's Wi-Fi can send here, so a line that is not exactly ours is dropped.
inline bool parse(const char *p, int len, Line &o) {
  const char *e = p + len;
  while (e > p && (e[-1] == '\n' || e[-1] == '\r')) e--;
  if (e - p < 4 || p[0] != 'H' || p[1] != 'B' || p[2] != '1' || p[3] != ';') return false;
  p += 4;
  int v;
  if (!number(p, e, v)) return false;
  if (e - p < 2 || (*p != 'A' && *p != 'N' && *p != 'G') || p[1] != ';') return false;
  o.state = *p;
  p += 2;
  if (!number(p, e, v) || !number(p, e, o.metres) || o.metres < -1 || o.metres > 20000) return false;
  int k = 0;
  for (; p < e && k + 1 < kLabel; p++) { if ((unsigned char)*p < 32) return false; o.label[k++] = *p; }
  if (p < e) while (k && (*p & 0xC0) == 0x80) { k--; p--; }   // cut between letters
  o.label[k] = 0;
  return true;
}
inline bool same(const char *a, const char *b) { while (*a && *a == *b) { a++; b++; } return *a == *b; }

struct Show {
  Line l;
  bool on;
  int step, low;        // metres shown (-1 none); the fewest metres seen for this object
  u32 tLine, tFirst;
  void init() { on = false; step = low = -1; tLine = tFirst = 0; l.label[0] = 0; }
  // hundreds, then 50: every change may redraw the cluster
  static int round(int m) { return m < 0 ? -1 : m < 75 ? 50 : m < 150 ? 100 : (m + 50) / 100 * 100; }
  void line(const Line &n, u32 now) {
    tLine = now;
    if (n.state != 'A') { on = false; return; }
    bool fresh = !on || (l.label[0] && n.label[0] && !same(l.label, n.label)) || (low >= 0 && n.metres >= low + 40);
    if (fresh) { tFirst = now; low = -1; step = -1; }
    bool name = fresh || n.label[0];
    if (name) l = n;
    on = true;
    if (n.metres >= 0 && (low < 0 || n.metres < low)) { low = n.metres; step = round(low); }   // GPS jitter never counts up
  }
  // true = there is something to show; the phone gone for kFreshMs ends it
  bool tick(u32 now) {
    if (on && now - tLine > (u32)kFreshMs) on = false;
    return on && (l.label[0] || now - tFirst >= (u32)kNamelessMs);
  }
  const char *name() const { return l.label[0] ? l.label : "Внимание"; }
  // "Камера 300 м"
  void text(char *o, u32 cap) const {
    u32 k = 0;
    for (const char *s = name(); *s && k + 12 < cap; s++) o[k++] = *s;
    if (step >= 0) {
      char d[8]; int n = 0, v = step;
      do { d[n++] = (char)('0' + v % 10); v /= 10; } while (v);
      o[k++] = ' ';
      while (n) o[k++] = d[--n];
      for (const char *s = " м"; *s; s++) o[k++] = *s;
    }
    o[k] = 0;
  }
};
}  // namespace hb
