#pragma once
#include <direct.h>
#include <io.h>
#include <stdlib.h>
#include <sys/types.h>
#include <sys/stat.h>
#define mkdir(path, mode) _mkdir(path)
#define lstat(path, st) stat(path, st)
#define realpath(path, out) _fullpath(out, path, 260)
#define setenv(name, value, over) ((over) || !getenv(name) ? _putenv_s(name, value) : 0)
#define _SC_NPROCESSORS_ONLN 0
#define sysconf(x) ((long)(getenv("NUMBER_OF_PROCESSORS") ? atoi(getenv("NUMBER_OF_PROCESSORS")) : 4))
#ifndef S_ISLNK
#define S_ISLNK(m) 0
#endif
