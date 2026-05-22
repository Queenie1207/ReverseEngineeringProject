#include <jni.h>
#include <string>
#include <android/log.h>
#include <vector>
#include <iomanip>
#include <sstream>
#include <fstream>

// Remove the OpenSSL include as we are calculating hash in Java
// #include <openssl/sha.h>

#define TAG "NativeSignatureCheck"

// 函数前向声明
extern "C" {
    JNIEXPORT jboolean JNICALL Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(JNIEnv* env, jobject thiz);
}

// 支持多個簽名
const char* EXPECTED_SIGNATURES[] = {
    "E5123CA79D02AAD800C6A200DB89A754F012DF9EE826E223742CE37E9435D7A7",
    "08628D3240E50C72B6B55FDFD18FC6898FB5D05EA4C3C822025565078645E848",
    "88D5AB6FAB70F9F9F369860CFA9CDA09ABA9193D0666B4344918E1F826B42097",
    "8358136C038FE903AC8651C2CE40863671D163F8602D8D8D6781F662828D559F"
    
    // Debug fingerprint // 替換為您的 release 簽名
};
const int NUM_SIGNATURES = sizeof(EXPECTED_SIGNATURES) / sizeof(EXPECTED_SIGNATURES[0]);

// This function will be called from Java to get the signature bytes
extern "C"
JNIEXPORT jbyteArray JNICALL
Java_com_example_reverseengineeringproject_MainActivity_getSignatureBytesNative(JNIEnv* env, jobject thiz) {
    jclass contextClass = env->GetObjectClass(thiz);
    jmethodID getPackageManagerMethod = env->GetMethodID(contextClass, "getPackageManager", "()Landroid/content/pm/PackageManager;");
    jobject packageManager = env->CallObjectMethod(thiz, getPackageManagerMethod);

    jclass packageManagerClass = env->GetObjectClass(packageManager);
    jmethodID getPackageInfoMethod = env->GetMethodID(packageManagerClass, "getPackageInfo", "(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;");

    jmethodID getPackageNameMethod = env->GetMethodID(contextClass, "getPackageName", "()Ljava/lang/String;");
    jstring packageName = (jstring) env->CallObjectMethod(thiz, getPackageNameMethod);

    jint flags = 0x00000040; // PackageManager.GET_SIGNATURES (deprecated in API 28)

    jobject packageInfo = env->CallObjectMethod(packageManager, getPackageInfoMethod, packageName, flags);
    if (env->ExceptionCheck()) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Exception when calling getPackageInfo");
        env->ExceptionClear();
        // Clean up local references before returning
        env->DeleteLocalRef(contextClass);
        env->DeleteLocalRef(packageManager);
        env->DeleteLocalRef(packageManagerClass);
        env->DeleteLocalRef(packageName);
        return NULL; // Return NULL to indicate failure
    }

    jclass packageInfoClass = env->GetObjectClass(packageInfo);
    jfieldID signaturesField = env->GetFieldID(packageInfoClass, "signatures", "[Landroid/content/pm/Signature;");
    jobjectArray signatures = (jobjectArray) env->GetObjectField(packageInfo, signaturesField);

    if (signatures == NULL || env->GetArrayLength(signatures) == 0) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "No signatures found");
        // Clean up local references before returning
        env->DeleteLocalRef(signatures);
        env->DeleteLocalRef(packageInfoClass);
        env->DeleteLocalRef(packageInfo);
        env->DeleteLocalRef(packageManager);
        env->DeleteLocalRef(contextClass);
        env->DeleteLocalRef(packageManagerClass);
        env->DeleteLocalRef(packageName);
        return NULL; // Return NULL to indicate failure
    }

    // Assuming only one signing certificate for simplicity. For multi-signature, iterate.
    jobject signature = env->GetObjectArrayElement(signatures, 0);

    jclass signatureClass = env->GetObjectClass(signature);
    jmethodID toByteArrayMethod = env->GetMethodID(signatureClass, "toByteArray", "()[B");
    jbyteArray signatureBytes = (jbyteArray) env->CallObjectMethod(signature, toByteArrayMethod);

    // IMPORTANT: We are returning the byte array, so we don't release its elements here.
    // Java will handle the byte array.

    // Clean up local references before returning the byte array
    env->DeleteLocalRef(signatureClass);
    env->DeleteLocalRef(signature);
    env->DeleteLocalRef(signatures);
    env->DeleteLocalRef(packageInfoClass);
    env->DeleteLocalRef(packageInfo);
    env->DeleteLocalRef(packageManager);
    env->DeleteLocalRef(contextClass);
    env->DeleteLocalRef(packageManagerClass);
    env->DeleteLocalRef(packageName);

    return signatureBytes; // Return the byte array
}

// This function will be called from Java with the calculated SHA-256 hash
extern "C"
JNIEXPORT jboolean JNICALL
Java_com_example_reverseengineeringproject_MainActivity_checkSignatureHashNative(JNIEnv* env, jobject thiz, jstring hash) {
    __android_log_print(ANDROID_LOG_INFO, TAG, "Entering checkSignatureHashNative");

    if (hash == NULL) {
        __android_log_print(ANDROID_LOG_WARN, TAG, "Received null hash from Java");
        return JNI_FALSE;
    }

    const char* receivedHash = env->GetStringUTFChars(hash, NULL);
    if (receivedHash == NULL) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Failed to get UTF string from hash");
        return JNI_FALSE;
    }

    // Log the received hash
    __android_log_print(ANDROID_LOG_INFO, TAG, "Received hash: %s", receivedHash);

    // Check against all expected signatures
    for (int i = 0; i < NUM_SIGNATURES; i++) {
        __android_log_print(ANDROID_LOG_INFO, TAG, "Checking against signature %d: %s", i, EXPECTED_SIGNATURES[i]);
        
        if (strcmp(receivedHash, EXPECTED_SIGNATURES[i]) == 0) {
            __android_log_print(ANDROID_LOG_INFO, TAG, "Signature match found at index %d", i);
            env->ReleaseStringUTFChars(hash, receivedHash);
            return JNI_TRUE;
        }
    }

    __android_log_print(ANDROID_LOG_WARN, TAG, "No matching signature found");
    env->ReleaseStringUTFChars(hash, receivedHash);
    return JNI_FALSE;
}

bool isBeingDebugged() {
    std::ifstream status("/proc/self/status");
    std::string line;
    while (std::getline(status, line)) {
        if (line.find("TracerPid:") != std::string::npos) {
            int tracerPid = std::stoi(line.substr(11));
            return tracerPid != 0;
        }
    }
    return false;
}

// XOR 解密函式 - 處理 hex 字串
std::string encryptedHex = "73207570717a7223747b7173237620247271727b76767620727371767377707b747a7a7a777a7a242177267427737270717523232723707320742027267a777176732423207b26777173247b267b242023772026207a7623727a7673772774267371242621247b207473237520237475767070237571727775202771207b7776";

// 解密方法一樣使用 xorDecryptHex()
std::string xorDecryptHex(const std::string& input, char key = 0x42) {
    std::string decoded;
    decoded.reserve(input.length() / 2);
    for (size_t i = 0; i < input.length(); i += 2) {
        std::string byteStr = input.substr(i, 2);
        char byte = (char) strtol(byteStr.c_str(), nullptr, 16);
        decoded.push_back(byte ^ key);
    }
    return decoded;
}


extern "C" JNIEXPORT jstring JNICALL
Java_com_example_reverseengineeringproject_MainActivity_getApiKey(JNIEnv *env, jobject thiz) {
    if (isBeingDebugged()) {
        __android_log_print(ANDROID_LOG_WARN, TAG, "偵測 Debugger，返回假 key");
        return env->NewStringUTF("debug_detected");
    }

    jboolean isIntegrityValid = Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(env, thiz);

    std::string key;
    if (isIntegrityValid) {
    std::string encryptedHex = "73207570717a7223747b7173237620247271727b76767620727371767377707b747a7a7a777a7a242177267427737270717523232723707320742027267a777176732423207b26777173247b267b242023772026207a7623727a7673772774267371242621247b207473237520237475767070237571727775202771207b7776";
    key = xorDecryptHex(encryptedHex);
    __android_log_print(ANDROID_LOG_INFO, TAG, "解密後的 key 長度: %zu", key.length());
    __android_log_print(ANDROID_LOG_INFO, TAG, "解密後的 key: %s", key.c_str());
}
 else {
        key = "invalid_key";
        __android_log_print(ANDROID_LOG_WARN, TAG, "完整性檢查失敗，返回錯誤 key");
    }

    return env->NewStringUTF(key.c_str());
}

// 添加代码完整性检查函数
extern "C" JNIEXPORT jboolean JNICALL
Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(
        JNIEnv* env, jobject thiz) {
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", "开始代码完整性检查");
    
    // 获取MainActivity类
    jclass mainActivityClass = env->GetObjectClass(thiz);
    if (!mainActivityClass) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取MainActivity类");
        return JNI_FALSE;
    }
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", "成功获取MainActivity类");

    // 定义方法名和签名
    struct MethodInfo {
        const char* name;
        const char* signature;
    };

    MethodInfo criticalMethods[] = {
        {"onCreate", "(Landroid/os/Bundle;)V"},
        {"checkCodeIntegrityNative", "()Z"},
        {"checkSignatureHashNative", "(Ljava/lang/String;)Z"},
        {"getSignatureBytesNative", "()[B"}
    };
    
    bool allMethodsFound = true;
    for (const auto& methodInfo : criticalMethods) {
        jmethodID method = env->GetMethodID(mainActivityClass, methodInfo.name, methodInfo.signature);
        if (!method) {
            __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", 
                "无法找到方法: %s 签名: %s", methodInfo.name, methodInfo.signature);
            allMethodsFound = false;
            break;
        }
        __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", 
            "成功找到方法: %s 签名: %s", methodInfo.name, methodInfo.signature);
    }

    // 检查类名
    jclass classClass = env->FindClass("java/lang/Class");
    if (!classClass) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取Class类");
        return JNI_FALSE;
    }

    jmethodID getNameMethod = env->GetMethodID(classClass, "getName", "()Ljava/lang/String;");
    if (!getNameMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取getName方法");
        return JNI_FALSE;
    }

    jstring className = (jstring)env->CallObjectMethod(mainActivityClass, getNameMethod);
    if (!className) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取类名");
        return JNI_FALSE;
    }

    const char* classNameStr = env->GetStringUTFChars(className, nullptr);
    if (!classNameStr) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法转换类名");
        return JNI_FALSE;
    }

    bool classNameValid = (strcmp(classNameStr, "com.example.reverseengineeringproject.MainActivity") == 0);
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", 
        "类名检查: %s", classNameValid ? "通过" : "失败");

    env->ReleaseStringUTFChars(className, classNameStr);
    env->DeleteLocalRef(className);
    env->DeleteLocalRef(classClass);
    env->DeleteLocalRef(mainActivityClass);

    return allMethodsFound && classNameValid ? JNI_TRUE : JNI_FALSE;
}