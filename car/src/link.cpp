// SPDX-License-Identifier: MPL-2.0
#include "link.hpp"
#include <arpa/inet.h>
#include <errno.h>
#include <fcntl.h>
#include <netinet/in.h>
#include <stdio.h>
#include <string.h>
#include <sys/socket.h>
#include <unistd.h>
#ifndef MSG_NOSIGNAL
#define MSG_NOSIGNAL 0
#endif
namespace hb {
namespace {
const u32 kSilentMs = 8000;  // телефон шлёт хотя бы раз в 2 с
bool prepare(int fd) {
  const int flags = fcntl(fd, F_GETFL);
  return flags >= 0 && fcntl(fd, F_SETFL, flags | O_NONBLOCK) == 0 && fcntl(fd, F_SETFD, FD_CLOEXEC) == 0;
}
}  // namespace

bool Link::start(int port) {
  const int fd = socket(AF_INET, SOCK_STREAM, 0);
  if (fd < 0) return false;
  int one = 1;
  setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, &one, sizeof(one));
  struct sockaddr_in a;
  memset(&a, 0, sizeof(a));
  a.sin_family = AF_INET;
  a.sin_port = htons(static_cast<unsigned short>(port));
  a.sin_addr.s_addr = htonl(INADDR_ANY);
  if (!prepare(fd) || bind(fd, reinterpret_cast<struct sockaddr*>(&a), sizeof(a)) || listen(fd, 2)) {
    close(fd);
    return false;
  }
  listen_ = fd;
  return true;
}
void Link::drop() {
  if (phone_ >= 0) close(phone_);
  phone_ = -1;
  used_ = 0;
  skip_ = false;
}
void Link::stop() {
  drop();
  if (listen_ >= 0) close(listen_);
  listen_ = -1;
}
int Link::fds(int* out) const {
  int n = 0;
  if (listen_ >= 0) out[n++] = listen_;
  if (phone_ >= 0) out[n++] = phone_;
  return n;
}
void Link::poll(Show* show, u32 now) {
  for (int i = 0; listen_ >= 0 && i < 4; i++) {
    const int fd = accept(listen_, NULL, NULL);
    if (fd < 0) break;
    if (!prepare(fd)) { close(fd); continue; }
    drop();
    phone_ = fd;
    heard_ = now;
  }
  for (int i = 0; phone_ >= 0 && i < 16; i++) {
    const ssize_t n = recv(phone_, buf_ + used_, sizeof(buf_) - used_, 0);
    if (n < 0) {
      if (errno == EINTR) continue;
      if (errno != EAGAIN && errno != EWOULDBLOCK) drop();
      break;
    }
    if (n == 0) { drop(); break; }
    used_ += static_cast<int>(n);
    int from = 0;
    for (int k = 0; k < used_; k++) {
      if (buf_[k] != '\n') continue;
      Line line;
      if (!skip_ && parse(buf_ + from, k - from, line)) { show->line(line, now); heard_ = now; }
      skip_ = false;
      from = k + 1;
    }
    used_ -= from;
    memmove(buf_, buf_ + from, static_cast<size_t>(used_));
    if (used_ == static_cast<int>(sizeof(buf_))) { used_ = 0; skip_ = true; }  // слишком длинная строка: до её конца
  }
  if (phone_ >= 0 && now - heard_ > kSilentMs) drop();
}
void Link::answer(unsigned features, bool shown) {
  if (phone_ < 0) return;
  char b[32];
  const int n = snprintf(b, sizeof(b), "HB1;%u;%d\n", features, shown ? 1 : 0);
  if (send(phone_, b, static_cast<size_t>(n), MSG_NOSIGNAL) != n && errno != EAGAIN && errno != EWOULDBLOCK) drop();
}
}  // namespace hb
