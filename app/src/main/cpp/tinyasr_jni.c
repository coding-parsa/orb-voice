/*
 * orb_tinyasr_jni — JNI bridge from Orb's Kotlin engine to the TinyASR C API.
 *
 * Copyright (C) 2026 coding-parsa
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * TinyASR (https://github.com/dkaraush/tinyasr) is Copyright its authors and
 * licensed under GPL-3.0-or-later. The C API is not thread-safe per object:
 * callers must serialize calls for a given model/session (Orb's
 * EngineController owns one dedicated thread for that).
 */
#ifndef _GNU_SOURCE
#define _GNU_SOURCE /* sched_setaffinity and CPU_SET on Android bionic */
#endif
#include <jni.h>

#include <errno.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <pthread.h>
#include <strings.h>

#ifdef __ANDROID__
#include <sched.h>
#endif

#include "tinyasr.h"

#define ORB_MODEL_FILE_LIMIT (256u * 1024u * 1024u)
#define ORB_VAD_FILE_LIMIT (64u * 1024u * 1024u)
#define ORB_MAX_MODELS 16
#define ORB_MAX_SESSIONS 32
#define ORB_ERROR_SIZE 1024

static _Thread_local char g_error[ORB_ERROR_SIZE];

typedef struct {
    jlong token;
    tinyasr_models *ptr;
} ModelEntry;

typedef struct {
    jlong token;
    jlong model_token;
    tinyasr_session *ptr;
} SessionEntry;

static pthread_mutex_t g_lock = PTHREAD_MUTEX_INITIALIZER;
static ModelEntry g_models[ORB_MAX_MODELS];
static SessionEntry g_sessions[ORB_MAX_SESSIONS];
static jlong g_next_token = 1;

static void lock_registry(void) { pthread_mutex_lock(&g_lock); }
static void unlock_registry(void) { pthread_mutex_unlock(&g_lock); }

static void clear_error(void) { g_error[0] = '\0'; }

static void set_error(const char *fmt, ...) {
    va_list ap;
    va_start(ap, fmt);
    vsnprintf(g_error, sizeof g_error, fmt, ap);
    va_end(ap);
    g_error[sizeof g_error - 1] = '\0';
}

static jlong next_token_locked(void) {
    jlong token = g_next_token++;
    if (g_next_token <= 0) g_next_token = 1; /* practically unreachable */
    return token;
}

static tinyasr_models *find_model_locked(jlong token) {
    if (token == 0) return NULL;
    for (int i = 0; i < ORB_MAX_MODELS; i++) {
        if (g_models[i].token == token && g_models[i].ptr != NULL) return g_models[i].ptr;
    }
    return NULL;
}

static SessionEntry *find_session_locked(jlong token) {
    if (token == 0) return NULL;
    for (int i = 0; i < ORB_MAX_SESSIONS; i++) {
        if (g_sessions[i].token == token && g_sessions[i].ptr != NULL) return &g_sessions[i];
    }
    return NULL;
}

/* ---- UTF-16 <-> UTF-8 (no JNI modified UTF-8 on the wire) ---- */

static char *jstring_to_utf8(JNIEnv *env, jstring value) {
    if (value == NULL) return NULL;
    jsize len = (*env)->GetStringLength(env, value);
    const jchar *utf16 = (*env)->GetStringChars(env, value, NULL);
    if (utf16 == NULL) return NULL;
    size_t cap = (size_t)len * 4u + 1u;
    char *out = (char *)malloc(cap);
    if (out == NULL) {
        (*env)->ReleaseStringChars(env, value, utf16);
        return NULL;
    }
    size_t w = 0;
    for (jsize i = 0; i < len; i++) {
        uint32_t cp = utf16[i];
        if (cp >= 0xD800 && cp <= 0xDBFF && i + 1 < len) {
            uint32_t low = utf16[i + 1];
            if (low >= 0xDC00 && low <= 0xDFFF) {
                cp = 0x10000u + ((cp - 0xD800u) << 10) + (low - 0xDC00u);
                i++;
            } else {
                cp = 0xFFFDu;
            }
        } else if (cp >= 0xD800 && cp <= 0xDFFF) {
            cp = 0xFFFDu;
        }
        if (cp < 0x80u) {
            out[w++] = (char)cp;
        } else if (cp < 0x800u) {
            out[w++] = (char)(0xC0u | (cp >> 6));
            out[w++] = (char)(0x80u | (cp & 0x3Fu));
        } else if (cp < 0x10000u) {
            out[w++] = (char)(0xE0u | (cp >> 12));
            out[w++] = (char)(0x80u | ((cp >> 6) & 0x3Fu));
            out[w++] = (char)(0x80u | (cp & 0x3Fu));
        } else {
            out[w++] = (char)(0xF0u | (cp >> 18));
            out[w++] = (char)(0x80u | ((cp >> 12) & 0x3Fu));
            out[w++] = (char)(0x80u | ((cp >> 6) & 0x3Fu));
            out[w++] = (char)(0x80u | (cp & 0x3Fu));
        }
    }
    out[w] = '\0';
    (*env)->ReleaseStringChars(env, value, utf16);
    return out;
}

static jbyteArray bytes_from_cstr(JNIEnv *env, const char *s) {
    if (s == NULL) return NULL;
    size_t n = strlen(s);
    if (n > (size_t)0x7FFFFFFF) return NULL;
    jbyteArray arr = (*env)->NewByteArray(env, (jsize)n);
    if (arr == NULL) return NULL;
    if (n > 0) (*env)->SetByteArrayRegion(env, arr, 0, (jsize)n, (const jbyte *)s);
    return arr;
}

static jbyteArray error_bytes(JNIEnv *env) {
    if (g_error[0] == '\0') return NULL;
    return bytes_from_cstr(env, g_error);
}

/* ---- file loading ---- */

static uint8_t *read_entire_file(const char *path, size_t limit, const char *what, size_t *out_len) {
    *out_len = 0;
    if (path == NULL || path[0] == '\0') {
        set_error("No %s file path given", what);
        return NULL;
    }
    FILE *f = fopen(path, "rb");
    if (f == NULL) {
        set_error("Cannot open %s file: %s (%s)", what, path, strerror(errno));
        return NULL;
    }
    struct stat st;
    if (fstat(fileno(f), &st) != 0) {
        set_error("Cannot inspect %s file: %s (%s)", what, path, strerror(errno));
        fclose(f);
        return NULL;
    }
    if (!S_ISREG(st.st_mode)) {
        set_error("The %s path is not a regular file: %s", what, path);
        fclose(f);
        return NULL;
    }
    if (st.st_size <= 0) {
        set_error("The %s file is empty: %s", what, path);
        fclose(f);
        return NULL;
    }
    if ((uint64_t)st.st_size > (uint64_t)limit) {
        set_error("The %s file is too large (%lld bytes; limit is %zu bytes): %s", what,
                  (long long)st.st_size, limit, path);
        fclose(f);
        return NULL;
    }
    size_t size = (size_t)st.st_size;
    uint8_t *buf = (uint8_t *)malloc(size);
    if (buf == NULL) {
        set_error("Not enough memory to read the %s file (%zu bytes)", what, size);
        fclose(f);
        return NULL;
    }
    size_t got = fread(buf, 1, size, f);
    if (got != size) {
        set_error("Could not read the %s file (%zu of %zu bytes read): %s", what, got, size, path);
        free(buf);
        fclose(f);
        return NULL;
    }
    fclose(f);
    *out_len = size;
    return buf;
}

/* Pin the calling thread (Orb's single engine thread) to the device's big
 * cores, as recommended by tinyasr.h. Returns the count of big cores, or 0. */
static int pin_to_big_cores(void) {
#ifdef __ANDROID__
    int cap[CPU_SETSIZE];
    int n = 0;
    int max = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof path, "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == NULL) break;
        if (fscanf(f, "%d", &cap[n]) != 1) cap[n] = 0;
        fclose(f);
        if (cap[n] > max) max = cap[n];
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    int big = 0;
    for (int i = 0; i < n; i++) {
        if (max > 0 && cap[i] * 10 >= max * 9) {
            CPU_SET(i, &set);
            big++;
        }
    }
    if (big > 0 && sched_setaffinity(0, sizeof set, &set) != 0) return 0;
    return big;
#else
    return 0;
#endif
}

/* ---- native methods ---- */

JNIEXPORT jint JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeVersion(JNIEnv *env, jobject self) {
    (void)env;
    (void)self;
    clear_error();
    return (jint)tinyasr_version();
}

JNIEXPORT jlong JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeLoad(JNIEnv *env, jobject self,
                                                               jstring asr_path, jstring vad_path) {
    (void)self;
    clear_error();
    char *asr_utf8 = NULL;
    char *vad_utf8 = NULL;
    uint8_t *asr = NULL;
    uint8_t *vad = NULL;
    size_t asr_len = 0;
    size_t vad_len = 0;
    jlong token = 0;
    char err[512];
    err[0] = '\0';

    asr_utf8 = jstring_to_utf8(env, asr_path);
    vad_utf8 = jstring_to_utf8(env, vad_path);
    if (asr_utf8 == NULL || asr_utf8[0] == '\0') {
        set_error("No recognizer model path given");
        goto done;
    }
    if (vad_utf8 == NULL || vad_utf8[0] == '\0') {
        set_error("No VAD model path given");
        goto done;
    }
    asr = read_entire_file(asr_utf8, ORB_MODEL_FILE_LIMIT, "recognizer model", &asr_len);
    if (asr == NULL) goto done;
    vad = read_entire_file(vad_utf8, ORB_VAD_FILE_LIMIT, "VAD model", &vad_len);
    if (vad == NULL) goto done;

    tinyasr_models *models = tinyasr_load(asr, asr_len, vad, vad_len, err, sizeof err);
    if (models == NULL) {
        if (err[0] != '\0') {
            set_error("TinyASR rejected the model files: %s", err);
        } else {
            set_error("TinyASR could not load the model files");
        }
        goto done;
    }

    int big = pin_to_big_cores();
    uint32_t threads = big > 0 ? (big > 4 ? 4u : (uint32_t)big) : 1u;
    tinyasr_set_threads(models, threads);

    lock_registry();
    for (int i = 0; i < ORB_MAX_MODELS; i++) {
        if (g_models[i].ptr == NULL) {
            token = next_token_locked();
            g_models[i].token = token;
            g_models[i].ptr = models;
            break;
        }
    }
    unlock_registry();
    if (token == 0) {
        tinyasr_free(models);
        set_error("Too many models are loaded at once");
    }

done:
    free(asr_utf8);
    free(vad_utf8);
    free(asr);
    free(vad);
    return token;
}

JNIEXPORT void JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeFree(JNIEnv *env, jobject self, jlong models_token) {
    (void)env;
    (void)self;
    clear_error();
    if (models_token == 0) return;
    tinyasr_models *models = NULL;
    tinyasr_session *orphans[ORB_MAX_SESSIONS];
    int orphan_count = 0;

    lock_registry();
    for (int i = 0; i < ORB_MAX_MODELS; i++) {
        if (g_models[i].token == models_token && g_models[i].ptr != NULL) {
            models = g_models[i].ptr;
            g_models[i].ptr = NULL;
            g_models[i].token = 0;
            break;
        }
    }
    if (models != NULL) {
        /* Free any sessions still attached to this model first so the
         * pointer is never used after the model is gone. */
        for (int i = 0; i < ORB_MAX_SESSIONS; i++) {
            if (g_sessions[i].ptr != NULL && g_sessions[i].model_token == models_token) {
                orphans[orphan_count++] = g_sessions[i].ptr;
                g_sessions[i].ptr = NULL;
                g_sessions[i].token = 0;
                g_sessions[i].model_token = 0;
            }
        }
    }
    unlock_registry();

    for (int i = 0; i < orphan_count; i++) tinyasr_session_free(orphans[i]);
    if (models != NULL) tinyasr_free(models);
}

JNIEXPORT jobjectArray JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeLangs(JNIEnv *env, jobject self, jlong models_token) {
    (void)self;
    clear_error();
    lock_registry();
    tinyasr_models *models = find_model_locked(models_token);
    uint32_t count = models != NULL ? tinyasr_lang_count(models) : 0u;
    if (count > 4096u) count = 4096u;
    jclass string_class = (*env)->FindClass(env, "java/lang/String");
    jobjectArray result = NULL;
    if (string_class != NULL) {
        result = (*env)->NewObjectArray(env, (jsize)count, string_class, NULL);
    }
    if (result != NULL) {
        for (uint32_t i = 0; i < count; i++) {
            const char *code = tinyasr_lang(models, i);
            jstring s = code != NULL ? (*env)->NewStringUTF(env, code) : NULL;
            if (s != NULL) {
                (*env)->SetObjectArrayElement(env, result, (jsize)i, s);
                (*env)->DeleteLocalRef(env, s);
            }
        }
    }
    unlock_registry();
    return result;
}

/* TinyASR silently ignores codes a model does not know and falls back to all
 * of its languages; reject unknown codes here so callers get a clear error. */
static int lang_list_valid(const tinyasr_models *m, const char *csv, char *bad, size_t bad_size) {
    uint32_t n = tinyasr_lang_count(m);
    const char *p = csv;
    while (*p) {
        const char *comma = strchr(p, ',');
        size_t len = comma ? (size_t)(comma - p) : strlen(p);
        while (len > 0 && (*p == ' ' || *p == '\t')) { p++; len--; }
        while (len > 0 && (p[len - 1] == ' ' || p[len - 1] == '\t')) len--;
        if (len > 0) {
            int found = 0;
            for (uint32_t i = 0; i < n; i++) {
                const char *code = tinyasr_lang(m, i);
                if (code != NULL && strlen(code) == len && strncasecmp(code, p, len) == 0) {
                    found = 1;
                    break;
                }
            }
            if (!found) {
                if (len >= bad_size) len = bad_size - 1;
                memcpy(bad, p, len);
                bad[len] = '\0';
                return 0;
            }
        }
        if (comma == NULL) break;
        p = comma + 1;
    }
    return 1;
}

JNIEXPORT jlong JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeSessionNew(JNIEnv *env, jobject self,
                                                                    jlong models_token, jstring langs,
                                                                    jstring start_lang, jint beam) {
    (void)self;
    clear_error();
    if (beam < 0) {
        set_error("Beam width cannot be negative");
        return 0;
    }
    char *langs_utf8 = jstring_to_utf8(env, langs);
    char *start_utf8 = jstring_to_utf8(env, start_lang);
    jlong token = 0;

    lock_registry();
    tinyasr_models *models = find_model_locked(models_token);
    if (models == NULL) {
        set_error("The recognizer model is not loaded (handle %lld)", (long long)models_token);
    } else if (langs != NULL && langs_utf8 == NULL) {
        set_error("Out of memory while reading the language list");
    } else if (start_lang != NULL && start_utf8 == NULL) {
        set_error("Out of memory while reading the start language");
    } else {
        char bad[64];
        char avail[160];
        int langs_ok = 1;
        bad[0] = '\0';
        avail[0] = '\0';
        if (langs_utf8 != NULL && langs_utf8[0] != '\0') {
            langs_ok = lang_list_valid(models, langs_utf8, bad, sizeof bad);
            if (!langs_ok) {
                size_t used = 0;
                uint32_t count = tinyasr_lang_count(models);
                for (uint32_t i = 0; i < count && used + 8 < sizeof avail; i++) {
                    const char *code = tinyasr_lang(models, i);
                    if (code == NULL || code[0] == '\0') continue;
                    int wrote = snprintf(avail + used, sizeof avail - used, "%s%s", used ? ", " : "", code);
                    if (wrote > 0) used += (size_t)wrote;
                }
            }
        }
        if (!langs_ok) {
            set_error("Unknown language code \"%s\" (model languages: %s)", bad, avail);
        } else {
            tinyasr_session *session = tinyasr_session_new(
                models,
                (const char *)langs_utf8,
                (const char *)start_utf8,
                NULL,
                (uint32_t)beam,
                0);
            if (session == NULL) {
                set_error("TinyASR could not start a session with languages \"%s\"",
                          langs_utf8 != NULL ? langs_utf8 : "");
            } else {
                int slot = -1;
                for (int i = 0; i < ORB_MAX_SESSIONS; i++) {
                    if (g_sessions[i].ptr == NULL) {
                        slot = i;
                        break;
                    }
                }
                if (slot < 0) {
                    tinyasr_session_free(session);
                    set_error("Too many recognizer sessions are active at once");
                } else {
                    token = next_token_locked();
                    g_sessions[slot].token = token;
                    g_sessions[slot].model_token = models_token;
                    g_sessions[slot].ptr = session;
                }
            }
        }
    }
    unlock_registry();

    free(langs_utf8);
    free(start_utf8);
    return token;
}

static jbyteArray session_push(JNIEnv *env, jlong session_token, jfloatArray pcm) {
    jbyteArray out = NULL;
    lock_registry();
    SessionEntry *entry = find_session_locked(session_token);
    if (entry == NULL) {
        set_error("The recognizer session is not active (handle %lld)", (long long)session_token);
        unlock_registry();
        return NULL;
    }
    if (pcm == NULL) {
        set_error("No audio buffer was given");
        unlock_registry();
        return NULL;
    }
    jsize n = (*env)->GetArrayLength(env, pcm);
    if (n < 0) {
        set_error("Invalid audio buffer length");
        unlock_registry();
        return NULL;
    }
    jfloat *samples = NULL;
    if (n > 0) {
        samples = (jfloat *)malloc((size_t)n * sizeof(jfloat));
        if (samples == NULL) {
            set_error("Not enough memory for %d audio samples", (int)n);
            unlock_registry();
            return NULL;
        }
        (*env)->GetFloatArrayRegion(env, pcm, 0, n, samples);
        if ((*env)->ExceptionCheck(env)) {
            (*env)->ExceptionClear(env);
            free(samples);
            set_error("Could not read the audio buffer");
            unlock_registry();
            return NULL;
        }
    }
    const char *json = tinyasr_session_push(entry->ptr, samples, (size_t)n);
    free(samples);
    if (json == NULL) {
        set_error("The recognizer returned no events");
    } else {
        out = bytes_from_cstr(env, json);
        if (out == NULL) set_error("Could not copy recognizer events");
    }
    unlock_registry();
    return out;
}

JNIEXPORT jbyteArray JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeSessionPush(JNIEnv *env, jobject self,
                                                                      jlong session_token, jfloatArray pcm) {
    (void)self;
    clear_error();
    return session_push(env, session_token, pcm);
}

JNIEXPORT jbyteArray JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeSessionFinish(JNIEnv *env, jobject self,
                                                                        jlong session_token) {
    (void)self;
    clear_error();
    jbyteArray out = NULL;
    lock_registry();
    SessionEntry *entry = find_session_locked(session_token);
    if (entry == NULL) {
        set_error("The recognizer session is not active (handle %lld)", (long long)session_token);
        unlock_registry();
        return NULL;
    }
    const char *json = tinyasr_session_finish(entry->ptr);
    if (json == NULL) {
        set_error("The recognizer returned no final events");
    } else {
        out = bytes_from_cstr(env, json);
        if (out == NULL) set_error("Could not copy final recognizer events");
    }
    unlock_registry();
    return out;
}

JNIEXPORT void JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeSessionFree(JNIEnv *env, jobject self,
                                                                      jlong session_token) {
    (void)env;
    (void)self;
    clear_error();
    if (session_token == 0) return;
    tinyasr_session *session = NULL;
    lock_registry();
    SessionEntry *entry = find_session_locked(session_token);
    if (entry != NULL) {
        session = entry->ptr;
        entry->ptr = NULL;
        entry->token = 0;
        entry->model_token = 0;
    }
    unlock_registry();
    if (session != NULL) tinyasr_session_free(session);
}

JNIEXPORT jbyteArray JNICALL
Java_io_github_codingparsa_orb_engine_NativeBridge_nativeLastError(JNIEnv *env, jobject self) {
    (void)self;
    return error_bytes(env);
}
