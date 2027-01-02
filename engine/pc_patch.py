# Roda depois do patch.py: o que vale para Android passa a valer para tudo que nao e Apple.
import pathlib
for f in ['src/platform/pret_sdl/sdl2.c', 'src/platform/shared/platform_paths.c',
          'src/platform/shared/mod_lua.c', 'src/malloc_ewram.c']:
    p = pathlib.Path(f)
    s = p.read_text().replace('#ifdef __ANDROID__', '#ifndef __APPLE__').replace('#ifndef __ANDROID__', '#ifdef __APPLE__')
    # pasta de trabalho e log continuam so no Android
    s = s.replace('#ifndef __APPLE__\n    SDL_Log("[APP] main");', '#ifdef __ANDROID__\n    SDL_Log("[APP] main");')
    p.write_text(s)
