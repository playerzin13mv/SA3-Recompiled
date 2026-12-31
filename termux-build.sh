#!/data/data/com.termux/files/usr/bin/bash
# Recompila o motor no Termux e troca a libmain.so dentro do ultimo APK do Releases.
set -eo pipefail
REPO="$HOME/sa3-launcher"; W="$HOME/sa3-build"; P="$W/prefix"
pkg install -y clang make cmake git python zip unzip curl aapt aapt2 apksigner d8 openjdk-17
mkdir -p "$W/apk" "$P" && cd "$W"

echo "== APK base =="
[ -f base.apk ] || { (cd "$REPO" && gh release download -p '*.apk' -D "$W/apk" --clobber); cp apk/*.apk base.apk; }
unzip -o -q base.apk lib/arm64-v8a/libSDL2.so -d base

get() { [ -d "$3" ] || git clone -q --depth 1 -b "$2" "$1" "$3"; }
cm() { cmake -S "$1" -B "$1/b" -DCMAKE_INSTALL_PREFIX="$P" -DCMAKE_PREFIX_PATH="$P" -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DCMAKE_POLICY_VERSION_MINIMUM=3.5 -DBUILD_SHARED_LIBS=OFF "${@:2}" \
  && cmake --build "$1/b" -j4 --target install; }

echo "== Bibliotecas =="
get https://github.com/libsdl-org/SDL release-2.30.9 sdl
mkdir -p "$P/include/SDL2" && cp sdl/include/*.h "$P/include/SDL2/"
get https://github.com/pnggroup/libpng v1.6.44 png
get https://github.com/xiph/ogg v1.3.5 ogg
get https://github.com/xiph/vorbis v1.3.7 vorbis
[ -f "$P/.ok" ] || {
  cm png -DPNG_SHARED=OFF -DPNG_TESTS=OFF -DPNG_TOOLS=OFF
  cm ogg
  cm vorbis
  touch "$P/.ok"
}

echo "== Motor =="
LIB="$W/new/lib/arm64-v8a/libmain.so"
if [ "$LIB" -nt "$REPO/engine/patch.py" ] && [ "$LIB" -nt "$REPO/engine/render_stub.c" ]; then
  echo "Motor ja compilado, pulando."
else
rm -rf sa3mac obj && git clone -q --depth 1 https://github.com/SFRMacPorts/sa3mac
mkdir obj && cd sa3mac
(cd tools/preproc && clang++ -I ext/gbagfx -std=c++11 -O2 -w asm_file.cpp c_file.cpp charmap.cpp preproc.cpp string_parser.cpp utf8.cpp ext/gbagfx/jasc_pal.cpp -o preproc)
python3 "$REPO/engine/patch.py"
cp "$REPO/engine/render_stub.c" src/platform/pret_sdl/render_stub.c
INC="-iquote include -iquote ext/lua/src -I$P/include -I$P/include/SDL2"
FLAGS="-O2 -fPIC -fwrapv -fsigned-char -w -DLUA_USE_C89 -DDEBUG=0"
n=0
for f in $(find src -name '*.c'); do
  o="$W/obj/$((n+=1))"; echo "[$n] $f"
  clang -E $INC $FLAGS "$f" -o "$o.i"
  tools/preproc/preproc "$o.i" sdl "" | clang $FLAGS -x c -c -o "$o.o" -
done
for f in ext/lua/src/*.c ext/stb/sa3_vorbis.c; do
  clang $FLAGS -std=gnu99 -iquote ext/lua/src -c "$f" -o "$W/obj/$((n+=1)).o"
done
cd "$W"
mkdir -p new/lib/arm64-v8a
clang -shared -o new/lib/arm64-v8a/libmain.so obj/*.o base/lib/arm64-v8a/libSDL2.so \
  "$P"/lib/libvorbisenc.a "$P"/lib/libvorbis.a "$P"/lib/libogg.a "$P"/lib/libpng16.a \
  /system/lib64/libz.so -lm -llog -Wl,--no-undefined
fi
cd "$W"

echo "== App (Java e visual) =="
M="$REPO/app/src/main"; JAR="$W/android.jar"
if [ ! -f "$JAR" ]; then
  echo "Baixando o android.jar oficial (63 MB)..."
  curl -L --fail -o platform.zip https://dl.google.com/android/repository/platform-34-ext7_r03.zip
  unzip -p platform.zip '*/android.jar' > jar.tmp && mv jar.tmp "$JAR" && rm platform.zip
fi
rm -rf app && mkdir -p app/gen app/classes app/dex app/root/lib/arm64-v8a
sed 's/<manifest /<manifest package="io.github.sa3port" /' "$M/AndroidManifest.xml" > app/AndroidManifest.xml
aapt2 compile --dir "$M/res" -o app/res.zip
unzip -q -o base.apk 'assets/data/*' -d app/root
mkdir -p app/root/assets && cp "$M/assets/font.ttf" app/root/assets/
aapt2 link -I "$JAR" --manifest app/AndroidManifest.xml --java app/gen -A app/root/assets \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 8 --version-name 0.8 -o app/app.apk app/res.zip
javac -nowarn -source 8 -target 8 -classpath "$JAR" -d app/classes \
  $(find "$M/java/io" app/gen sdl/android-project/app/src/main/java/org/libsdl -name '*.java')
d8 --min-api 26 --lib "$JAR" --output app/dex $(find app/classes -name '*.class')
cp base/lib/arm64-v8a/libSDL2.so new/lib/arm64-v8a/libmain.so app/root/lib/arm64-v8a/
(cd app/dex && zip -q ../app.apk classes*.dex)
(cd app/root && zip -q -0 -r ../app.apk lib)
zipalign -p -f 4 app/app.apk aligned.apk
# chave antiga (a mesma do v0.6), para atualizar sem desinstalar
git -C "$REPO" show 0f023b6:app/debug.keystore > old.keystore
OUT="$HOME/storage/downloads/SA3-Recompiled-v0.8-termux.apk"
apksigner sign --ks old.keystore --ks-pass pass:android --out "$OUT" aligned.apk
echo "PRONTO: $OUT"
