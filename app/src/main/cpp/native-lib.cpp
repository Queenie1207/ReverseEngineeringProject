#include <jni.h>
#include <string>
#include <android/log.h>
#include <vector>
#include <iomanip>
#include <sstream>

// Remove the OpenSSL include as we are calculating hash in Java
// #include <openssl/sha.h>

#define TAG "NativeSignatureCheck"

// Replace with your actual release signing certificate SHA-256 fingerprint
// You can get this using keytool command:
// keytool -list -v -keystore YOUR_RELEASE_KEYSTORE_PATH
// Look for the SHA256 fingerprint and remove the colons.
// Use the Release fingerprint when building the release APK.
const char* EXPECTED_SIGNATURE_SHA256 = "8358136C038FE903AC8651C2CE40863671D163F8602D8D8D6781F662828D559F"; // Current Debug fingerprint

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

    // Log the received hash and expected hash for comparison
    __android_log_print(ANDROID_LOG_INFO, TAG, "Received hash: %s", receivedHash);
    __android_log_print(ANDROID_LOG_INFO, TAG, "Expected hash: %s", EXPECTED_SIGNATURE_SHA256);

    jboolean result = (strcmp(receivedHash, EXPECTED_SIGNATURE_SHA256) == 0);

    // Log the strcmp result and final boolean result
    __android_log_print(ANDROID_LOG_INFO, TAG, "strcmp result: %d", strcmp(receivedHash, EXPECTED_SIGNATURE_SHA256));
    __android_log_print(ANDROID_LOG_INFO, TAG, "Final boolean result: %d", result);

    env->ReleaseStringUTFChars(hash, receivedHash);

    __android_log_print(ANDROID_LOG_INFO, TAG, "Signature hash comparison result: %d", result);
    return result;
}

// The getApiKey function will now rely on an external check result (implied by the flow)
// We won't modify this function's signature, but the logic that *uses* its result in Java will change.
// The actual check logic will be in Java, calling back to checkSignatureHashNative.
extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_reverseengineeringproject_MainActivity_getApiKey(JNIEnv *env, jobject thiz) {
    // This function now just returns the key. The check is done before calling this in Java.
    // If this function is called, it's assumed the check passed.
    // For added security, you *could* re-run a quick check here, but it might be redundant.
    // We will rely on the Java side calling checkSignatureHashNative first.
    std::string key = "1b72380a6931a4bf0309444b013415296888588fc5d6e10237aaea21b6bed85341fab9d531f9d9fba5bdb84a08415e6d13fdcf9b61a7ba67422a73057be3b954";
    __android_log_print(ANDROID_LOG_INFO, TAG, "Returning API key (check assumed valid)");
    return env->NewStringUTF(key.c_str());
}