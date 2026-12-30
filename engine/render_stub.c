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
