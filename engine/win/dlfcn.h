/* Windows nao tem dlfcn: aqui so e usado em diagnosticos. */
#pragma once
#include <stddef.h>
typedef struct { const char *dli_fname; void *dli_fbase; const char *dli_sname; void *dli_saddr; } Dl_info;
#define RTLD_DEFAULT ((void *)0)
static inline int dladdr(const void *a, Dl_info *i) { (void)a; (void)i; return 0; }
static inline void *dlsym(void *h, const char *n) { (void)h; (void)n; return NULL; }
