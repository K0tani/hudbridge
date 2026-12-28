# SPDX-License-Identifier: MPL-2.0
# Нужны рядом sdk и manager от NBTFoundry (NBT_SDK_DIR, NBT_MGR_DIR); один раз: make -C <sdk> toolchain
#   make test                 проверки на компьютере
#   make package APP_KEY=...  подписанный пакет build/hudbridge-<версия>.nbt
SHELL := /bin/bash
APP_VERSION ?= 0.1.0
APP_SEQ ?= 1000
NBT_SDK_DIR ?= ../sdk
NBT_MGR_DIR ?= ../manager
B := build
NBT_SDK_BUILD_DIR := $(abspath $(B))/sdk
.PHONY: all host test native package clean
all: native
include $(NBT_SDK_DIR)/nbt-sdk.mk
INC := $(NBT_SDK_INC) -Isrc
FLAGS := -std=c++11 -O2 -Wall -Wextra -Werror -fno-exceptions -fno-rtti
SDK_PARTS ?= lifecycle.cpp lifecycle_common.cpp hud.cpp log.cpp settings.cpp clock.cpp bridge.cpp bridge_fd.cpp parse.cpp completion.cpp readers/bridge_hold.cpp
SRC := src/main.cpp src/link.cpp
$(B)/host/%.o: %.cpp src/hbcore.h src/link.hpp ; @mkdir -p $(dir $@); g++ $(INC) $(FLAGS) -c $< -o $@
$(B)/native/%.o: %.cpp src/hbcore.h src/link.hpp ; @mkdir -p $(dir $@); $(NBT_QNX_CXX) $(NBT_QNX_CXXFLAGS) $(NBT_QNX_SDK_INC) $(INC) $(FLAGS) -c $< -o $@
# Из набора нужны только эти части: графика и звук здесь ни к чему
SDK_SRC := $(addprefix $(NBT_SDK_ROOT)/src/,$(SDK_PARTS))
$(B)/hudbridge-host: $(SRC:%.cpp=$(B)/host/%.o) ; g++ $(INC) -I$(NBT_SDK_ROOT)/src $(FLAGS) $^ $(SDK_SRC) -lpthread -o $@
$(B)/native/sdk/%.o: $(NBT_SDK_ROOT)/src/%.cpp ; @mkdir -p $(dir $@); $(NBT_QNX_CXX) $(NBT_QNX_CXXFLAGS) $(NBT_QNX_SDK_INC) $(INC) -I$(NBT_SDK_ROOT)/src $(FLAGS) -c $< -o $@
$(B)/hudbridge-full: $(SRC:%.cpp=$(B)/native/%.o) $(SDK_PARTS:%.cpp=$(B)/native/sdk/%.o)
	$(call nbt_qnx_link,$@,$^,-lsocket -lm)
$(B)/hudbridge: $(B)/hudbridge-full ; $(NBT_LLVM_BIN)/llvm-strip -o $@ $<
host: $(B)/hudbridge-host
native: $(B)/hudbridge
test: host
	g++ -std=c++17 -Wall tests/test_core.cpp -o $(B)/test_core && $(B)/test_core
	python3 tests/test_app.py $(B)/hudbridge-host
package: native
	@test -f "$(APP_KEY)" || { echo "APP_KEY: файл ключа"; exit 1; }
	python3 $(NBT_MGR_DIR)/tools/package.py @release/package.args --version $(APP_VERSION) --sequence $(APP_SEQ) --key $(APP_KEY) --output $(B)/hudbridge-$(APP_VERSION).nbt $(B)/hudbridge
clean: ; rm -rf $(B)
