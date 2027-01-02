import pathlib, re
p = pathlib.Path('src/platform/pret_sdl/sdl2.c')
s = p.read_text()
def sub(old, new):
    global s
    assert old in s, 'trecho nao encontrado: ' + old
    s = s.replace(old, new, 1)
sub('#include <CoreAudio/CoreAudio.h>', '#ifndef __ANDROID__\n#include <CoreAudio/CoreAudio.h>\n#endif')
sub('static int headlessGpu = -1;', '#ifdef __ANDROID__\n    return false;\n#endif\n    static int headlessGpu = -1;')
sub('if (!headless) {\n            /* the GPU\'s world', 'if (GpuMode()) {\n            /* the GPU\'s world')
head = 'static u32 Platform_RequestCoreAudioBufferFrames(u32 requestedFrames)\n{'
sub(head, head + '\n#ifdef __ANDROID__\n    return requestedFrames;\n#else')
end = s.index('\n}\n', s.index('#ifdef __ANDROID__\n    return requestedFrames;'))
s = s[:end] + '\n#endif' + s[end:]
p.write_text(s)

def edit(path, old, new):
    f = pathlib.Path(path)
    t = f.read_text()
    assert old in t, path + ': trecho nao encontrado: ' + old
    f.write_text(t.replace(old, new))

PATHS = 'src/platform/shared/platform_paths.c'
edit(PATHS, 'st_mtimespec', 'st_mtim')
line = 'pthread_attr_set_qos_class_np(&attr, QOS_CLASS_USER_INITIATED, 0);'
edit(PATHS, line, '\n#ifndef __ANDROID__\n            ' + line + '\n#endif\n')
LUA = pathlib.Path('src/platform/shared/mod_lua.c')
LUA.write_text("""#ifdef __ANDROID__
#include <stdint.h>
#include <time.h>
#define CLOCK_UPTIME_RAW CLOCK_MONOTONIC
static inline uint64_t clock_gettime_nsec_np(clockid_t id)
{
    struct timespec t;
    clock_gettime(id, &t);
    return (uint64_t)t.tv_sec * 1000000000ULL + (uint64_t)t.tv_nsec;
}
#endif
""" + LUA.read_text())

SDL = 'src/platform/pret_sdl/sdl2.c'
ext = 'extern int proc_pid_rusage(int pid, int flavor, rusage_info_t *buffer);'
edit(SDL, ext, '#ifndef __ANDROID__\n' + ext + '\n#endif')
# relatorio de memoria so existe no macOS
edit(SDL, 'static void Limits_ReportMemory(const char *when)\n{\n', '''static void Limits_ReportMemory(const char *when)
{
#ifdef __ANDROID__
    (void)when;
#else
''')
t = pathlib.Path(SDL).read_text()
i = t.index('static void Limits_ReportMemory')
j = t.index('\n}\n', i)
pathlib.Path(SDL).write_text(t[:j] + '\n#endif' + t[j:])
edit('src/malloc_ewram.c', '#include <malloc/malloc.h>', '''#ifdef __ANDROID__
#include <malloc.h>
#define malloc_size(p) malloc_usable_size(p)
#else
#include <malloc/malloc.h>
#endif''')

# pasta de trabalho e log no Android
edit(SDL, 'int main(int argc, char **argv)\n{\n', '''int main(int argc, char **argv)
{
#ifdef __ANDROID__
    if (chdir(SDL_AndroidGetInternalStoragePath()) == 0) {
        freopen("motor.log", "w", stdout);
        freopen("motor.log", "a", stderr);
        setvbuf(stdout, NULL, _IOLBF, 0);
    }
#endif
''')

# marcos no log, para achar onde o motor para
def mark(before, text):
    edit(SDL, before, 'printf("[APP] ' + text + '\\n"); fflush(stdout);\n    ' + before)
mark('SDL_SetHint(SDL_HINT_JOYSTICK_HIDAPI, "1");', 'iniciando SDL')
mark('SDL_SetRenderDrawColor(sdlRenderer, 0, 0, 0, 255);', 'renderizador criado')
mark('Boot_RunEntry();', 'iniciando o jogo')
edit(SDL, 'SDL_SetHint(SDL_HINT_RENDER_DRIVER, "metal");', 'SDL_SetHint(SDL_HINT_RENDER_DRIVER, "opengles2");')
edit(SDL, 'if (chdir(SDL_AndroidGetInternalStoragePath()) == 0) {', 'SDL_Log("[APP] main");\n    if (chdir(SDL_AndroidGetInternalStoragePath()) == 0) {')

# progresso da extracao para a tela de carregamento
EXT = 'src/platform/shared/c_extractor.c'
def prog(before, pct, text):
    edit(EXT, before, 'Progress(%d, "%s");\n        %s' % (pct, text, before))
prog('ok = CExtractorBg_ExtractAll(', 86, 'Extraindo cenarios')
prog('ok = CExtractorStage_ExtractAll(', 89, 'Extraindo fases')
prog('ok = CExtractorMisc_ExtractAll(', 92, 'Extraindo graficos')
prog('ok = CExtractorTables_ExtractAll(', 95, 'Extraindo tabelas e sprites')
edit(EXT, 'Platform_RunParallel(jobCount, ExtractCueWorker, ctx);', 'sTotal = jobCount; sDone = 0;\n            Progress(0, "Convertendo audios");\n            Platform_RunParallel(jobCount, CountedWorker, ctx);')
edit(EXT, 'bool32 CExtractor_EnsureVanilla(bool32 forceReextract)\n{', '''static u32 sDone, sTotal;
static pthread_mutex_t sProgressLock = PTHREAD_MUTEX_INITIALIZER;

static void Progress(int pct, const char *text)
{
    FILE *f = fopen("progress.tmp", "w");
    if (f != NULL) {
        fprintf(f, "%d\\\\n%s\\\\n", pct, text);
        fclose(f);
        rename("progress.tmp", "progress.txt");
    }
}

static void CountedWorker(u32 jobIdx, void *user)
{
    char text[64];
    ExtractCueWorker(jobIdx, user);
    pthread_mutex_lock(&sProgressLock);
    sDone++;
    snprintf(text, sizeof(text), "Convertendo audios %u/%u", (unsigned)sDone, (unsigned)sTotal);
    Progress((int)(sDone * 85 / sTotal), text);
    pthread_mutex_unlock(&sProgressLock);
}

bool32 CExtractor_EnsureVanilla(bool32 forceReextract)
{''')
e = pathlib.Path(EXT)
e.write_text('#include <pthread.h>\n#include <stdio.h>\n' + e.read_text())
done = '{ FILE *pf = fopen("progress.txt", "w"); if (pf) { fputs("100\\nPronto\\n", pf); fclose(pf); } }\n    '
for before in ['printf("[APP] iniciando SDL', 'BootRomScreen_Init(&bootScr);']:
    edit(SDL, before, done + before)

# o quadro por software so era usado no modo headless
edit(SDL, 'if (!headless) {\n        VDrawGpu();', 'if (GpuMode()) {\n        VDrawGpu();')
edit(EXT, 'FILE *f = fopen("progress.tmp", "w");', 'printf("[APP] progresso %d %s\\n", pct, text); fflush(stdout);\n    FILE *f = fopen("progress.tmp", "w");')
for pt, en in [('Convertendo audios', 'Converting audio'), ('Extraindo cenarios', 'Extracting backgrounds'),
               ('Extraindo fases', 'Extracting stages'), ('Extraindo graficos', 'Extracting graphics'),
               ('Extraindo tabelas e sprites', 'Extracting tables and sprites')]:
    f = pathlib.Path(EXT); f.write_text(f.read_text().replace(pt, en))
f = pathlib.Path(SDL); f.write_text(f.read_text().replace('100\\nPronto\\n', '100\\nDone\\n'))

edit(SDL, 'setvbuf(stdout, NULL, _IOLBF, 0);', 'setvbuf(stdout, NULL, _IOLBF, 0);\n        { extern void Debug_Install(void); Debug_Install(); }')
edit(SDL, 'memset(gameImage, 0, worldPixels * sizeof(uint16_t));\n    DrawFrame(gameImage);\n    if (sHasSeparateBg)',
     'printf("[APP] VDraw inicio\\n");\n    memset(gameImage, 0, worldPixels * sizeof(uint16_t));\n    DrawFrame(gameImage);\n    printf("[APP] VDraw quadro pronto\\n");\n    if (sHasSeparateBg)')

# o progresso era gravado com "\n" literal, e o app nao conseguia ler
edit(EXT, r'"%d\\n%s\\n", pct, text', r'"%d\n%s\n", pct, text')

# barra de progresso enquanto os dados extraidos sao carregados
for pct, name, label in [(10, 'Palette', 'palettes'), (20, 'Tilemap', 'maps'), (35, 'StageContent', 'stages'),
                         (45, 'Misc', 'graphics'), (55, 'Tables', 'tables'), (65, 'Color', 'colors'), (75, 'Sprite', 'sprites')]:
    call = 'if (!%sStore_Init()) {' % name
    edit(SDL, call, '{ extern void Loading_Progress(int, const char *); Loading_Progress(%d, "Loading %s"); }\n    %s' % (pct, label, call))

# thread com pilha de 32 MB
edit(SDL, 'int main(int argc, char **argv)\n{\n', '''static int GameMain(int argc, char **argv);
int main(int argc, char **argv)
{
    extern int Game_RunOnBigStack(int (*)(int, char **), int, char **);
    return Game_RunOnBigStack(GameMain, argc, argv);
}
static int GameMain(int argc, char **argv)
{
''')

# a imagem desenhada por CPU so era copiada para a tela no modo headless
edit(SDL, 'if (headless) {\n            SDL_RenderCopy(sdlRenderer, sdlTexture,', 'if (!GpuMode()) {\n            SDL_RenderCopy(sdlRenderer, sdlTexture,')

# sem isso o SDL trata o acelerometro do celular como um controle (inclinar = cima/baixo)
edit(SDL, 'SDL_SetHint(SDL_HINT_JOYSTICK_HIDAPI, "1");', 'SDL_SetHint(SDL_HINT_ACCELEROMETER_AS_JOYSTICK, "0");\n    SDL_SetHint(SDL_HINT_JOYSTICK_HIDAPI, "1");')

# pasta do jogo no armazenamento interno: mods e log (o app informa os caminhos)
edit('src/platform/shared/mod_loader.c', 'Platform_BuildPrefFilePath(outBuf, outSize, "mods");\n    Platform_EnsureDir(outBuf);',
     'if (getenv("SA3_MODS_DIR") != NULL) snprintf(outBuf, outSize, "%s", getenv("SA3_MODS_DIR"));\n    else Platform_BuildPrefFilePath(outBuf, outSize, "mods");\n    Platform_EnsureDir(outBuf);')
LOG = '(getenv("SA3_LOG") ? getenv("SA3_LOG") : "motor.log")'
edit(SDL, 'freopen("motor.log", "w", stdout);', 'freopen(%s, "w", stdout);' % LOG)
edit(SDL, 'freopen("motor.log", "a", stderr);', 'freopen(%s, "a", stderr);' % LOG)

# cada marca no log so uma vez (antes repetia a cada quadro)
f = pathlib.Path(SDL)
f.write_text(re.sub(r'printf\("\[APP\] [^"]*\\n"\);( fflush\(stdout\);)?',
                    lambda m: '{ static int once; if (!once++) { ' + m.group(0) + ' } }', f.read_text()))
