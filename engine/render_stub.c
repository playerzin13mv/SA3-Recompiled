#include <stdint.h>
#include <stdbool.h>
#include <stddef.h>
#include <SDL.h>
#include "global.h"
#include "platform/platform.h"
#include "core.h"
#include "flags.h"
#include "game/sa3/stage/stage.h"
#include "game/shared/stage/camera.h"
#include "game/shared/stage/terrain_collision.h"
#include "game/shared/stage/water_effects.h"
#include "gba/defines.h"
#include "gba/io_reg.h"
#include "gba/types.h"
#include "platform/shared/dma.h"
#include "platform/shared/mod_sprites.h"
#include "platform/shared/sprite_store.h"
#include "platform/shared/tilemap_store.h"
#include "platform/shared/color_store.h"
#include "platform/shared/picture_store.h"
#include "platform/shared/palette_store.h"
#include "platform/shared/mod_stage_fx.h"
#include "platform/shared/box_view.h"
#include "platform/shared/video_config.h"
#include "metal_render.h"
void GpuBeginFrame(bool separateBg, u8 parMask) {}
void GpuSetBlank(void) {}
void GpuRecordWorldLine(int line, s32 r2x, s32 r2y, s32 r3x, s32 r3y) {}
void GpuRecordBgPass(u8 parMask, const uint16_t *plttBefore, const uint16_t *plttAfter, int waterLine, const uint16_t initH[4],
                     const uint16_t initV[4], const BgHdmaSnapshot *hdma) {}
void GpuRenderFrame(void) {}
bool GpuReadbackWorld(uint32_t *out, int w, int h) { return 0; }
bool GpuReadbackHud(uint32_t *out, int w, int h) { return 0; }
bool GpuHudHasSprites(void) { return 0; }
uint16_t *GpuUiOverlay(void) { return 0; }
void GpuPresentWorld(const SDL_Rect *dst) {}
void GpuPresentHud(void) {}

/* Funcoes de memoria do macOS, usadas so em diagnosticos. */
#include <malloc.h>
#include <string.h>

size_t malloc_zone_pressure_relief(void *zone, size_t goal) { (void)zone; (void)goal; return 0; }

typedef struct { unsigned blocks_in_use; size_t size_in_use, max_size_in_use, size_allocated; } ZoneStats;

void malloc_zone_statistics(void *zone, ZoneStats *stats)
{
    (void)zone;
    memset(stats, 0, sizeof(*stats));
    stats->size_in_use = mallinfo().uordblks;
}

/* Diagnostico: grava no log onde o motor travou ou quebrou. */
#include <dlfcn.h>
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <unistd.h>
#include <unwind.h>
static pthread_t sGameThread;
static _Unwind_Reason_Code frame(struct _Unwind_Context *c, void *arg)
{
    int *n = arg;
    uintptr_t pc = _Unwind_GetIP(c);
    Dl_info i;
    if (pc && dladdr((void *)pc, &i))
        printf("  #%d %s %s lib+0x%lx\n", (*n)++, i.dli_fname, i.dli_sname ? i.dli_sname : "?", (unsigned long)(pc - (uintptr_t)i.dli_fbase));
    return *n < 30 ? _URC_NO_REASON : _URC_END_OF_STACK;
}
static void dump(int sig)
{
    int n = 0;
    printf("[TRACE] sinal %d\n", sig);
    _Unwind_Backtrace(frame, &n);
    fflush(stdout);
    if (sig != SIGUSR2) { signal(sig, SIG_DFL); raise(sig); }
}
static void *watch(void *arg)
{
    (void)arg;
    for (int i = 0; i < 2; i++) { sleep(10); pthread_kill(sGameThread, SIGUSR2); }
    return NULL;
}
void Debug_Install(void)
{
    pthread_t t;
    sGameThread = pthread_self();
    signal(SIGSEGV, dump); signal(SIGBUS, dump); signal(SIGABRT, dump);
    signal(SIGFPE, dump); signal(SIGILL, dump); signal(SIGUSR2, dump);
    pthread_create(&t, NULL, watch, NULL);
}
