// SPDX-License-Identifier: MPL-2.0
// HudBridge для NBT Manager: без экрана. Телефон присылает предупреждение, приборка показывает
// стрелку прямо, метры и название; без метров - одну строку.
#include <poll.h>
#include <stdio.h>
#include "link.hpp"
#include "nbt/app/clock.hpp"
#include "nbt/app/hud.hpp"
#include "nbt/app/lifecycle.hpp"
#include "nbt/app/log.hpp"

int main(int argc, char** argv) {
  nbt::app::log_init("hudbridge");
  nbt::app::Lifecycle life;
  const int bad = life.init(argc, argv);
  if (bad) return bad;
  hb::Show show;
  show.init();
  hb::Link link;
  nbt::app::Hud hud;
  bool panel = false;
  if (life.is_user_mode()) {
    panel = hud.init();
    if (!link.start(hb::kPort)) nbt::app::log_info("port 47111 is taken");
    else nbt::app::log_info("listening on tcp 47111, network rules: %s, cluster socket: %s", life.net_rules(), panel ? "yes" : "no");
  }
  if (!life.send_ready()) return 1;

  bool shown = false, phone = false;
  unsigned was = 999;
  uint64_t sent = 0, answered = 0;
  while (!life.stopping()) {
    struct pollfd p[2];
    int fd[2];
    const int n = link.fds(fd);
    for (int i = 0; i < n; i++) { p[i].fd = fd[i]; p[i].events = POLLIN; p[i].revents = 0; }
    ::poll(p, static_cast<nfds_t>(n), 100);
    const uint64_t now = nbt::app::monotonic_ms();
    link.poll(&show, static_cast<hb::u32>(now));
    const bool ahead = show.tick(static_cast<hb::u32>(now));
    const unsigned can = panel ? hud.features() : 0;
    if (can != was) { nbt::app::log_info("cluster offers %u", can); was = can; }
    if (link.connected() != phone) { phone = link.connected(); nbt::app::log_info("phone %s", phone ? "connected" : "gone"); }
    if (ahead && now - sent >= 250) {   // запись живёт 1,2 с
      sent = now;
      bool ok = false;
      if (show.step > 0 && (can & nbt::app::Hud::Guidance)) {
        ok = hud.guidance(nbt::app::Hud::Straight, static_cast<unsigned>(show.step), show.name());
      } else if (can & nbt::app::Hud::Text) {
        char t[96];
        show.text(t, sizeof(t));
        ok = hud.text(t);
      }
      shown = shown || ok;
    } else if (!ahead && shown) {
      hud.clear();
      shown = false;
    }
    if (now - answered >= 1000) { answered = now; link.answer(can, shown); }
    life.tick(now, !panel || !can ? "Cluster: not available" : !phone ? "Waiting for the phone" : shown ? "Warning shown" : "Phone connected", NULL);
  }
  if (shown) hud.clear();
  link.stop();
  life.close_fds();
  return 0;
}
