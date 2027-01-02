#!/usr/bin/env bash
# Compila o motor para arm64 (libmain.so). Rodar dentro do clone do sa3mac.
set -eo pipefail
HERE="$1"; ABI="${2:-arm64-v8a}"
TRIPLE=aarch64-linux-android26; [ "$ABI" = arm64-v8a ] || TRIPLE=armv7a-linux-androideabi26
NDK="${ANDROID_NDK_LATEST_HOME:?}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
CC="$TC/$TRIPLE-clang"
DEPS="$PWD/deps/$ABI"; P="$DEPS/prefix"
cm() { cmake -S "$1" -B "$1/b" -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=$ABI -DANDROID_PLATFORM=android-26 -DCMAKE_INSTALL_PREFIX="$P" -DCMAKE_FIND_ROOT_PATH="$P" \
  -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DCMAKE_POLICY_VERSION_MINIMUM=3.5 "${@:2}" \
  && cmake --build "$1/b" -j4 --target install; }
get() { git clone -q --depth 1 -b "$2" "$1" "$DEPS/$3"; }
get https://github.com/libsdl-org/SDL release-2.30.9 sdl; cm "$DEPS/sdl"
get https://github.com/pnggroup/libpng v1.6.44 png; cm "$DEPS/png" -DPNG_SHARED=OFF -DPNG_TESTS=OFF
get https://github.com/xiph/ogg v1.3.5 ogg; cm "$DEPS/ogg"
get https://github.com/xiph/vorbis v1.3.7 vorbis; cm "$DEPS/vorbis"

make -C tools/preproc
[ -f .patched ] || { python3 "$HERE/patch.py"; touch .patched; }
cp "$HERE/render_stub.c" src/platform/pret_sdl/render_stub.c
INC="-iquote include -iquote ext/lua/src -I$P/include -I$P/include/SDL2"
FLAGS="-O2 -fPIC -fwrapv -fsigned-char -w -DLUA_USE_C89 -DDEBUG=0"
rm -rf obj; mkdir -p obj "out/$ABI"
n=0; fail=""
for f in $(find src -name '*.c'); do
  o="obj/$((n+=1))"
  # continua depois de um erro, para o log mostrar todos de uma vez
  if ! { "$CC" -E $INC $FLAGS "$f" -o "$o.i" && tools/preproc/preproc "$o.i" sdl "" | "$CC" $FLAGS -x c -c -o "$o.o" -; }; then
    fail="$fail $f"
  fi
done
[ -z "$fail" ] || { echo "ERRO em:$fail"; exit 1; }
for f in ext/lua/src/*.c ext/stb/sa3_vorbis.c; do
  "$CC" $FLAGS -std=gnu99 -iquote ext/lua/src -c "$f" -o "obj/$((n+=1)).o"
done
"$CC" -shared -o libmain.so obj/*.o -L"$P/lib" -lSDL2 -lvorbisenc -lvorbis -logg -lpng16 -lz -lm -llog -Wl,--no-undefined
"$TC/llvm-nm" -n --defined-only libmain.so > symbols.txt
ls -lh libmain.so
cp libmain.so "$P/lib/libSDL2.so" "out/$ABI/"
