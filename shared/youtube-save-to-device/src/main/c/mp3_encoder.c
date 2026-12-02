// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

#include <jni.h>
#include <stdint.h>

#include "lame.h"

#define ENCODER(name) Java_app_reseam_youtube_savetodevice_Lame_##name

JNIEXPORT jlong JNICALL ENCODER(open)(JNIEnv *env, jclass type, jint sample_rate, jint channels, jint bitrate, jint output_rate) {
    lame_t lame = lame_init();
    if (lame == NULL) return 0;
    lame_set_in_samplerate(lame, sample_rate);
    lame_set_num_channels(lame, channels);
    lame_set_out_samplerate(lame, output_rate);
    lame_set_VBR(lame, vbr_off);
    lame_set_brate(lame, bitrate);
    // The output is written front to back, so there is no going back to fill in a Xing header.
    lame_set_bWriteVbrTag(lame, 0);
    lame_set_write_id3tag_automatic(lame, 0);
    if (lame_init_params(lame) < 0) {
        lame_close(lame);
        return 0;
    }
    return (jlong) (intptr_t) lame;
}

JNIEXPORT jint JNICALL ENCODER(encode)(JNIEnv *env, jclass type, jlong handle, jobject pcm, jint offset, jint size, jbyteArray output) {
    lame_t lame = (lame_t) (intptr_t) handle;
    short *samples = (short *) ((char *) (*env)->GetDirectBufferAddress(env, pcm) + offset);
    int channels = lame_get_num_channels(lame);
    int frames = size / (int) (sizeof(short) * channels);
    jsize capacity = (*env)->GetArrayLength(env, output);
    unsigned char *mp3 = (*env)->GetPrimitiveArrayCritical(env, output, NULL);
    int written = channels == 2 ? lame_encode_buffer_interleaved(lame, samples, frames, mp3, capacity)
                                : lame_encode_buffer(lame, samples, samples, frames, mp3, capacity);
    (*env)->ReleasePrimitiveArrayCritical(env, output, mp3, 0);
    return written;
}

JNIEXPORT jint JNICALL ENCODER(flush)(JNIEnv *env, jclass type, jlong handle, jbyteArray output) {
    jsize capacity = (*env)->GetArrayLength(env, output);
    unsigned char *mp3 = (*env)->GetPrimitiveArrayCritical(env, output, NULL);
    int written = lame_encode_flush((lame_t) (intptr_t) handle, mp3, capacity);
    (*env)->ReleasePrimitiveArrayCritical(env, output, mp3, 0);
    return written;
}

JNIEXPORT void JNICALL ENCODER(close)(JNIEnv *env, jclass type, jlong handle) {
    lame_close((lame_t) (intptr_t) handle);
}
