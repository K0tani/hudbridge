#include <cassert>
#include <cstdio>
#include <cstring>
#include <string>
#include "../src/hbcore.h"
using namespace hb;
static Line L(const char *s) { Line l; assert(parse(s, (int)strlen(s), l)); return l; }
static bool bad(const std::string &s) { Line l; return !parse(s.data(), (int)s.size(), l); }
int main() {
  Line a = L("HB1;7;A;60;320;Камера\n"); assert(a.state == 'A' && a.metres == 320 && !strcmp(a.label, "Камера"));
  assert(L("HB1;8;N;0;-1;\n").state == 'N');
  for (const char *s : { "", "HB1;", "HB1;1;X;0;0;a", "HB1;1;A;0", "HB1;1;A;0;5", "HB2;1;A;0;5;a", "HB1;1;A;0;-5;a", "HB1;1;A;0;99999;a", "HB1;99999999999;A;0;5;a", "HB1;1;A;0;5;a\x01" }) assert(bad(s));
  std::string full = "HB1;7;A;60;320;Камера"; for (size_t i = 0; i < 15; i++) { std::string t = full.substr(0, i); bad(t); }
  std::string big = "HB1;1;A;0;5;"; for (int i = 0; i < 60; i++) big += "Я"; Line l = L(big.c_str()); assert(strlen(l.label) == 46);
  Show s; s.init(); char o[96]; std::string seen;
  auto at = [&](const char *lb, int m, u32 t) { Line x; x.state = 'A'; x.metres = m; strcpy(x.label, lb); s.line(x, t); bool v = s.tick(t); s.text(o, sizeof o); return v; };
  u32 t = 1000; for (int m = 420; m > 0; m -= 7, t += 500) { assert(at("Камера", m, t)); if (seen.find(o) == std::string::npos) seen += std::string(o) + "|"; }
  assert(seen == "Камера 400 м|Камера 300 м|Камера 200 м|Камера 100 м|Камера 50 м|");
  at("Камера", 30, t); assert(!strcmp(o, "Камера 50 м"));             // дрожание GPS
  at("Камера", 300, t); assert(!strcmp(o, "Камера 300 м"));            // следующая камера
  at("Камера", 149, t); assert(!strcmp(o, "Камера 100 м")); at("Камера", 155, t); assert(!strcmp(o, "Камера 100 м"));
  at("Лежачий", 140, t); assert(!strcmp(o, "Лежачий 100 м")); at("", 130, t); assert(!strcmp(o, "Лежачий 100 м"));
  assert(s.tick(t + 2400) && !s.tick(t + 2600));                       // телефон пропал
  s.init(); assert(!at("", 200, 5000) && !at("", 190, 6000) && at("", 180, 6600) && !strcmp(o, "Внимание 200 м")); at("Весы", 170, 7000); assert(!strcmp(o, "Весы 200 м"));
  s.init(); assert(at("Засада", -1, 100) && !strcmp(o, "Засада"));
  puts("hbcore: все проверки прошли");
}
