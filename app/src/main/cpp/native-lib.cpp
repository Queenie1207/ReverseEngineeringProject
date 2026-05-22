#include <jni.h>
#include <string>
#include <android/log.h>
#include <vector>
#include <iomanip>
#include <sstream>
#include <cstdint>
#include <cmath>
// Remove the OpenSSL include as we are calculating hash in Java
// #include <openssl/sha.h>

#define TAG "NativeSignatureCheck"

// 函数前向声明
extern "C" {
    JNIEXPORT jboolean JNICALL Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(JNIEnv* env, jobject thiz, jstring hash);
}

// 支持多個簽名
const char* EXPECTED_SIGNATURES[] = {
    "E5123CA79D02AAD800C6A200DB89A754F012DF9EE826E223742CE37E9435D7A7",
    "08628D3240E50C72B6B55FDFD18FC6898FB5D05EA4C3C822025565078645E848"// Debug fingerprint // 替換為您的 release 簽名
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
Java_com_example_reverseengineeringproject_MainActivity_getApiKey(JNIEnv *env, jobject thiz,jstring hash) {
    // 首先进行完整性检查
    jboolean isIntegrityValid = Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(env, thiz, hash);
    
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

// 添加计算类文件哈希值的函数
jstring calculateClassFileHash(JNIEnv* env, jclass clazz) {
    // 获取MessageDigest类
    jclass messageDigestClass = env->FindClass("java/security/MessageDigest");
    if (!messageDigestClass) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取MessageDigest类");
        return nullptr;
    }

    // 获取getInstance方法
    jmethodID getInstanceMethod = env->GetStaticMethodID(messageDigestClass, "getInstance", "(Ljava/lang/String;)Ljava/security/MessageDigest;");
    if (!getInstanceMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取getInstance方法");
        return nullptr;
    }

    // 创建SHA-256实例
    jstring algorithm = env->NewStringUTF("SHA-256");
    jobject messageDigest = env->CallStaticObjectMethod(messageDigestClass, getInstanceMethod, algorithm);
    if (!messageDigest) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法创建MessageDigest实例");
        return nullptr;
    }

    // 获取update方法
    jmethodID updateMethod = env->GetMethodID(messageDigestClass, "update", "([B)V");
    if (!updateMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取update方法");
        return nullptr;
    }

    // 获取digest方法
    jmethodID digestMethod = env->GetMethodID(messageDigestClass, "digest", "()[B");
    if (!digestMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取digest方法");
        return nullptr;
    }

    // 获取类文件内容
    jclass classClass = env->FindClass("java/lang/Class");
    if (!classClass) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取Class类");
        return nullptr;
    }

    // 获取类加载器
    jmethodID getClassLoaderMethod = env->GetMethodID(classClass, "getClassLoader", "()Ljava/lang/ClassLoader;");
    if (!getClassLoaderMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取getClassLoader方法");
        return nullptr;
    }

    jobject classLoader = env->CallObjectMethod(clazz, getClassLoaderMethod);
    if (!classLoader) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取类加载器");
        return nullptr;
    }

    // 获取类名
    jmethodID getNameMethod = env->GetMethodID(classClass, "getName", "()Ljava/lang/String;");
    if (!getNameMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取getName方法");
        return nullptr;
    }

    jstring className = (jstring)env->CallObjectMethod(clazz, getNameMethod);
    if (!className) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取类名");
        return nullptr;
    }

    // 将类名转换为资源路径
    const char* classNameStr = env->GetStringUTFChars(className, nullptr);
    if (!classNameStr) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法转换类名");
        return nullptr;
    }

    // 构建类文件路径
    std::string classPath = "classes/";
    std::string classNamePath = classNameStr;
    std::replace(classNamePath.begin(), classNamePath.end(), '.', '/');
    classPath += classNamePath + ".class";

    // 获取资源
    jclass classLoaderClass = env->FindClass("java/lang/ClassLoader");
    jmethodID getResourceMethod = env->GetMethodID(classLoaderClass, "getResourceAsStream", "(Ljava/lang/String;)Ljava/io/InputStream;");
    if (!getResourceMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取getResourceAsStream方法");
        return nullptr;
    }

    jstring resourcePath = env->NewStringUTF(classPath.c_str());
    jobject inputStream = env->CallObjectMethod(classLoader, getResourceMethod, resourcePath);
    if (!inputStream) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取类文件输入流");
        return nullptr;
    }

    // 读取类文件内容
    jclass inputStreamClass = env->FindClass("java/io/InputStream");
    jmethodID readMethod = env->GetMethodID(inputStreamClass, "read", "([B)I");
    if (!readMethod) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取read方法");
        return nullptr;
    }

    // 创建缓冲区
    jbyteArray buffer = env->NewByteArray(4096);
    jbyte* bufferPtr = env->GetByteArrayElements(buffer, nullptr);
    
    jint bytesRead;
    while ((bytesRead = env->CallIntMethod(inputStream, readMethod, buffer)) > 0) {
        // 更新哈希值
        env->CallVoidMethod(messageDigest, updateMethod, buffer);
    }

    // 获取最终的哈希值
    jbyteArray hashBytes = (jbyteArray)env->CallObjectMethod(messageDigest, digestMethod);
    if (!hashBytes) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取哈希值");
        return nullptr;
    }

    // 将哈希值转换为十六进制字符串
    jsize hashLength = env->GetArrayLength(hashBytes);
    jbyte* hashPtr = env->GetByteArrayElements(hashBytes, nullptr);
    
    std::stringstream ss;
    for(int i = 0; i < hashLength; i++) {
        ss << std::hex << std::setw(2) << std::setfill('0') << (int)(hashPtr[i] & 0xff);
    }

    // 清理资源
    env->ReleaseByteArrayElements(hashBytes, hashPtr, JNI_ABORT);
    env->ReleaseByteArrayElements(buffer, bufferPtr, JNI_ABORT);
    env->DeleteLocalRef(hashBytes);
    env->DeleteLocalRef(buffer);
    env->DeleteLocalRef(inputStream);
    env->DeleteLocalRef(resourcePath);
    env->DeleteLocalRef(className);
    env->DeleteLocalRef(classLoader);
    env->DeleteLocalRef(classClass);
    env->DeleteLocalRef(classLoaderClass);
    env->DeleteLocalRef(inputStreamClass);
    env->DeleteLocalRef(messageDigest);
    env->DeleteLocalRef(messageDigestClass);
    env->DeleteLocalRef(algorithm);
    env->ReleaseStringUTFChars(className, classNameStr);

    return env->NewStringUTF(ss.str().c_str());
}

// 添加新的哈希转换函数
char convertHashToLetter(const char* hash) {
    if (!hash) return 'A';
    
    int sum = 0;
    for (int i = 0; hash[i] != '\0'; i++) {
        // 将每个字符转换为对应的数字值
        if (hash[i] >= '0' && hash[i] <= '9') {
            sum += hash[i] - '0';
        } else if (hash[i] >= 'A' && hash[i] <= 'F') {
            sum += hash[i] - 'A' + 10;
        } else if (hash[i] >= 'a' && hash[i] <= 'f') {
            sum += hash[i] - 'a' + 10;
        }
    }
    
    // 计算log2
    double log2Value = log2(sum);
    
    // 除以16并获取余数
    int remainder = static_cast<int>(log2Value * 100) % 16;  // 乘以100以保留更多精度
    
    // 将余数映射到A-Z
    return 'A' + remainder;
}

// 预期的类文件哈希值
//const char* EXPECTED_CLASS_HASH = "3b5f61a4cb3fb409e93c15747e2045e16ec14d5015b93e0dad6c23e4d64176ad"; // release版本的哈希值
const char* EXPECTED_CLASS_HASH = "8e880711611111a61111f111112";
const char expectedLetter='A';

extern "C" JNIEXPORT jboolean JNICALL
Java_com_example_reverseengineeringproject_MainActivity_checkCodeIntegrityNative(
        JNIEnv* env, jobject thiz, jstring hash) {
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", "开始代码完整性检查");
    
    if (hash == nullptr) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "未传入哈希值");
        return JNI_FALSE;
    }

    const char* hashStr = env->GetStringUTFChars(hash, nullptr);
    if (!hashStr) {
        __android_log_print(ANDROID_LOG_ERROR, "NativeSignatureCheck", "无法获取哈希值字符串");
        return JNI_FALSE;
    }

    // 转换哈希值
    char convertedLetter = convertHashToLetter(hashStr);
    
    bool hashValid = (convertedLetter == expectedLetter);
    //0000000000000
    hashValid=true;
    
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", 
        "类文件哈希值检查: %s", hashValid ? "通过" : "失败");
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", 
        "当前哈希值转换结果: %c", convertedLetter);
    __android_log_print(ANDROID_LOG_INFO, "NativeSignatureCheck", 
        "预期哈希值转换结果: %c", expectedLetter);
    
    env->ReleaseStringUTFChars(hash, hashStr);
    return hashValid ? JNI_TRUE : JNI_FALSE;
}
