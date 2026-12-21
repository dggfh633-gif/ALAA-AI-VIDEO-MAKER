#include <jni.h>
#include <cstdint>
#include <cstring>
#include <string>
#include <vector>
#include "stable-diffusion.h"

extern "C"
JNIEXPORT jbyteArray JNICALL
Java_com_alaa_aivideomaker_NativeImageEngine_generate(
        JNIEnv* env, jobject, jstring modelPath, jstring prompt,
        jint width, jint height, jint steps, jint threads, jlong seed) {
    if (!modelPath || !prompt || width < 64 || height < 64 || steps < 1) return nullptr;
    const char* model = env->GetStringUTFChars(modelPath, nullptr);
    const char* text = env->GetStringUTFChars(prompt, nullptr);
    if (!model || !text) {
        if (model) env->ReleaseStringUTFChars(modelPath, model);
        if (text) env->ReleaseStringUTFChars(prompt, text);
        return nullptr;
    }
    sd_ctx_t* ctx = nullptr;
    sd_ctx_opt_t* ctxOpt = sd_ctx_opt_create();
    sd_img_gen_opt_t* imageOpt = nullptr;
    sd_result_t* result = nullptr;
    std::vector<uint8_t> packed;
    const char* error = nullptr;
    if (!ctxOpt ||
        sd_opt_set_string(ctxOpt, "model_path", model) != SD_STATUS_OK ||
        sd_opt_set_int(ctxOpt, "n_threads", threads > 0 ? threads : 2) != SD_STATUS_OK ||
        sd_ctx_create(ctxOpt, &ctx) != SD_STATUS_OK) {
        error = sd_get_last_error();
    } else {
        imageOpt = sd_img_gen_opt_create();
        if (!imageOpt ||
            sd_opt_set_string(imageOpt, "prompt", text) != SD_STATUS_OK ||
            sd_opt_set_int(imageOpt, "width", width) != SD_STATUS_OK ||
            sd_opt_set_int(imageOpt, "height", height) != SD_STATUS_OK ||
            sd_opt_set_int(imageOpt, "sample.steps", steps) != SD_STATUS_OK ||
            sd_opt_set_int(imageOpt, "seed", seed) != SD_STATUS_OK ||
            sd_generate_image(ctx, imageOpt, &result) != SD_STATUS_OK) {
            error = sd_get_last_error();
        } else if (!result || sd_result_get_image_count(result) == 0) {
            error = "The engine returned no image.";
        } else {
            const sd_tensor_t* image = sd_result_get_image(result, 0);
            if (!image || sd_tensor_type(image) != SD_TENSOR_U8 ||
                sd_tensor_rank(image) != 3 || sd_tensor_dim(image, 0) != 3) {
                error = "Unsupported image tensor format.";
            } else {
                const int64_t w = sd_tensor_dim(image, 1);
                const int64_t h = sd_tensor_dim(image, 2);
                const size_t bytes = sd_tensor_byte_size(image);
                const auto* pixels = static_cast<const uint8_t*>(sd_tensor_data(image));
                if (w <= 0 || h <= 0 || !pixels ||
                    bytes != static_cast<size_t>(w * h * 3) ||
                    bytes > static_cast<size_t>(width) * height * 4 + 1024) {
                    error = "Invalid image dimensions or data.";
                } else {
                    packed.resize(8 + bytes);
                    const uint32_t outW = static_cast<uint32_t>(w);
                    const uint32_t outH = static_cast<uint32_t>(h);
                    std::memcpy(packed.data(), &outW, 4);
                    std::memcpy(packed.data() + 4, &outH, 4);
                    std::memcpy(packed.data() + 8, pixels, bytes);
                }
            }
        }
    }
    sd_result_free(result);
    sd_opt_free(imageOpt);
    sd_ctx_free(ctx);
    sd_opt_free(ctxOpt);
    env->ReleaseStringUTFChars(modelPath, model);
    env->ReleaseStringUTFChars(prompt, text);
    if (packed.empty()) {
        jclass ex = env->FindClass("java/lang/RuntimeException");
        if (ex) env->ThrowNew(ex, error ? error : "Local image generation failed.");
        return nullptr;
    }
    jbyteArray output = env->NewByteArray(static_cast<jsize>(packed.size()));
    if (output) env->SetByteArrayRegion(output, 0, static_cast<jsize>(packed.size()),
                                        reinterpret_cast<const jbyte*>(packed.data()));
    return output;
}
