# So no Windows (roda depois do pc_patch.py).
import pathlib, re
def change(path, fn):
    p = pathlib.Path(path)
    p.write_text(fn(p.read_text()))
change('src/platform/pret_sdl/sdl2.c', lambda s: '#include "win_compat.h"\n' + s)
change('src/platform/shared/platform_paths.c', lambda s: '#include "win_compat.h"\n' +
       re.sub(r'(\w+)\.st_mtim\.tv_sec', r'\1.st_mtime', re.sub(r'\w+\.st_mtim\.tv_nsec', '0', s)))
change('src/malloc_ewram.c', lambda s: s.replace('malloc_usable_size(p)', '_msize(p)'))
def stub(s):
    s = s.replace('stats->size_in_use = mallinfo().uordblks;', '')
    i = s.index('/* Diagnostico:')
    j = s.index('/* O jogo roda numa thread', i)
    return s[:i] + '#include <stdio.h>\n#include <pthread.h>\nvoid Debug_Install(void) {}\n' + s[j:]
change('src/platform/pret_sdl/render_stub.c', stub)
