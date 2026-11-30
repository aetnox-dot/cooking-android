#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <algorithm>
#include <android/log.h>
#include "llama.h"

#define LOG_TAG "HyMtJni"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
std::mutex g_llama_mutex;
llama_model * g_cached_model = nullptr;
std::string g_cached_model_path;
bool g_backend_initialized = false;

void ensure_backend() {
    if (!g_backend_initialized) {
        llama_backend_init();
        g_backend_initialized = true;
    }
}

void release_cached_model() {
    if (g_cached_model != nullptr) {
        llama_model_free(g_cached_model);
        g_cached_model = nullptr;
        g_cached_model_path.clear();
    }
}
} // namespace

extern "C" JNIEXPORT void JNICALL
Java_com_aetnox_cooking_domain_translation_HyMtNativeEngine_nativeRelease(
        JNIEnv * /* env */,
        jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(g_llama_mutex);
    release_cached_model();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_aetnox_cooking_domain_translation_HyMtNativeEngine_nativeTranslate(
        JNIEnv * env,
        jobject /* thiz */,
        jstring jModelPath,
        jstring jPrompt,
        jint maxNewTokens) {
    if (jModelPath == nullptr || jPrompt == nullptr) {
        return env->NewStringUTF("");
    }

    const char * rawModelPath = env->GetStringUTFChars(jModelPath, nullptr);
    const char * rawPrompt = env->GetStringUTFChars(jPrompt, nullptr);
    std::string modelPath(rawModelPath ? rawModelPath : "");
    std::string prompt(rawPrompt ? rawPrompt : "");
    if (rawModelPath) env->ReleaseStringUTFChars(jModelPath, rawModelPath);
    if (rawPrompt) env->ReleaseStringUTFChars(jPrompt, rawPrompt);

    if (modelPath.empty() || prompt.empty()) {
        return env->NewStringUTF("");
    }

    std::lock_guard<std::mutex> lock(g_llama_mutex);
    ensure_backend();

    if (g_cached_model == nullptr || g_cached_model_path != modelPath) {
        release_cached_model();
        llama_model_params mparams = llama_model_default_params();
        mparams.n_gpu_layers = 0;
        g_cached_model = llama_model_load_from_file(modelPath.c_str(), mparams);
        if (g_cached_model == nullptr) {
            LOGE("Failed to load GGUF model from %s", modelPath.c_str());
            return env->NewStringUTF("");
        }
        g_cached_model_path = modelPath;
    }

    const llama_vocab * vocab = llama_model_get_vocab(g_cached_model);
    const int n_prompt = -llama_tokenize(vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()), nullptr, 0, true, true);
    if (n_prompt <= 0) {
        return env->NewStringUTF("");
    }

    std::vector<llama_token> prompt_tokens(n_prompt);
    if (llama_tokenize(vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()), prompt_tokens.data(), static_cast<int32_t>(prompt_tokens.size()), true, true) < 0) {
        LOGE("Failed to tokenize prompt");
        return env->NewStringUTF("");
    }

    const int safeMaxTokens = std::max(16, static_cast<int>(maxNewTokens));
    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(n_prompt + safeMaxTokens + 32);
    cparams.n_batch = static_cast<uint32_t>(std::min(n_prompt, 512));
    cparams.n_threads = 4;
    cparams.n_threads_batch = 4;

    llama_context * ctx = llama_init_from_model(g_cached_model, cparams);
    if (ctx == nullptr) {
        LOGE("Failed to create llama_context");
        return env->NewStringUTF("");
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler * smpl = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(smpl, llama_sampler_init_greedy());

    std::string output;
    llama_batch batch = llama_batch_get_one(prompt_tokens.data(), static_cast<int32_t>(prompt_tokens.size()));

    if (llama_decode(ctx, batch) == 0) {
        for (int i = 0; i < safeMaxTokens; ++i) {
            llama_token next_tok = llama_sampler_sample(smpl, ctx, -1);
            if (llama_vocab_is_eog(vocab, next_tok)) {
                break;
            }
            char buf[256];
            int n = llama_token_to_piece(vocab, next_tok, buf, sizeof(buf), 0, true);
            if (n > 0) {
                output.append(buf, n);
            }
            batch = llama_batch_get_one(&next_tok, 1);
            if (llama_decode(ctx, batch) != 0) {
                break;
            }
        }
    }

    llama_sampler_free(smpl);
    llama_free(ctx);

    return env->NewStringUTF(output.c_str());
}
