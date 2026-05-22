#include <jni.h>
#include <string>
#include <android/log.h>
#include <vector>
#include <iomanip>
#include <sstream>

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

// The getApiKey function will now rely on an external check result (implied by the flow)
// We won't modify this function's signature, but the logic that *uses* its result in Java will change.
// The actual check logic will be in Java, calling back to checkSignatureHashNative.
extern "C" JNIEXPORT jstring JNICALL
Java_com_example_reverseengineeringproject_MainActivity_getApiKey(JNIEnv *env, jobject thiz) {
    // 首先进行完整性检查
    jboolean isIntegrityValid = Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(env, thiz);
    
    std::string key;
    if (isIntegrityValid) {
        // 完整性检查通过，返回真实key
        key = "1b72380a6931a4bf0309444b013415296888588fc5d6e10237aaea21b6bed85341fab9d531f9d9fba5bdb84a08415e6d13fdcf9b61a7ba67422a73057be3b954";
        __android_log_print(ANDROID_LOG_INFO, TAG, "完整性检查通过，返回真实API密钥");
    } else {
        // 完整性检查失败，返回错误key
        key = "999";
        __android_log_print(ANDROID_LOG_WARN, TAG, "完整性检查失败，返回错误API密钥");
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