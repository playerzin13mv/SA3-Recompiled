#!/usr/bin/env bash
# Linux e Windows (MSYS2). Rodar dentro do clone do sa3mac.
set -eo pipefail
H="$1"
(cd tools/preproc && g++ -I ext/gbagfx -std=c++11 -O2 -w asm_file.cpp c_file.cpp charmap.cpp preproc.cpp string_parser.cpp utf8.cpp ext/gbagfx/jasc_pal.cpp -o preproc)
python3 "$H/patch.py"
python3 "$H/pc_patch.py"
cp "$H/render_stub.c" src/platform/pret_sdl/render_stub.c
WIN=""
if [ -n "$MSYSTEM" ]; then python3 "$H/win_patch.py"; WIN="-I$H/win"; fi
INC="$WIN -iquote include -iquote ext/lua/src $(pkg-config --cflags sdl2 libpng vorbis ogg)"
FLAGS="-O2 -fwrapv -fsigned-char -w -D_GNU_SOURCE -DLUA_USE_C89 -DDEBUG=0"
mkdir -p obj dist
n=0; fail=""
for f in $(find src -name '*.c'); do
  o="obj/$((n+=1))"
  if ! { clang -E $INC $FLAGS "$f" -o "$o.i" && tools/preproc/preproc "$o.i" sdl "" | clang $FLAGS -x c -c -o "$o.o" -; }; then fail="$fail $f"; fi
done
[ -z "$fail" ] || { echo "ERRO em:$fail"; exit 1; }
for f in ext/lua/src/*.c ext/stb/sa3_vorbis.c; do
  clang $FLAGS -std=gnu99 -iquote ext/lua/src -c "$f" -o "obj/$((n+=1)).o"
done
clang obj/*.o -o dist/SA3Recompiled $(pkg-config --libs sdl2 libpng vorbisenc vorbis ogg) -lz -lm -lpthread $([ -n "$MSYSTEM" ] || echo -ldl)
cp -r data mods dist/
if [ -n "$MSYSTEM" ]; then
  ldd dist/SA3Recompiled.exe | awk '/mingw64/{print $3}' | xargs -I{} cp {} dist/
fi
