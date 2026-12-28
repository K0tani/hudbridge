// SPDX-License-Identifier: MPL-2.0
// Телефон: одно соединение TCP, строки HB1. Не блокирует, без потоков.
#ifndef HB_LINK_HPP
#define HB_LINK_HPP
#include "hbcore.h"
namespace hb {
class Link {
 public:
  Link() : listen_(-1), phone_(-1), used_(0), skip_(false), heard_(0) {}
  ~Link() { stop(); }
  bool start(int port);
  void stop();
  // Принимает телефон и читает всё, что пришло. Новый телефон вытесняет старый.
  void poll(Show* show, u32 now);
  // Ответ телефону: "HB1;<что умеет приборка>;<показывается ли>\n"
  void answer(unsigned features, bool shown);
  bool connected() const { return phone_ >= 0; }
  int fds(int* out) const;

 private:
  Link(const Link&);
  Link& operator=(const Link&);
  void drop();
  int listen_, phone_;
  int used_;
  bool skip_;
  u32 heard_;
  char buf_[256];
};
}  // namespace hb
#endif
