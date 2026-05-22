#include <jni.h>
#include <string>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_reverseengineeringproject_MainActivity_getApiKey(JNIEnv *env, jobject thiz) {
    std::string key = "1b72380a6931a4bf0309444b013415296888588fc5d6e10237aaea21b6bed85341fab9d531f9d9fba5bdb84a08415e6d13fdcf9b61a7ba67422a73057be3b954";
    return env->NewStringUTF(key.c_str());
} 