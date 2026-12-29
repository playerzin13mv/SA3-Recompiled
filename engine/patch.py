import pathlib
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
