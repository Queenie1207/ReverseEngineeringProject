# Android AI Chatbot App Security Protection

## Overview

This project implements multiple protection mechanisms to improve the security of an Android AI chatbot application.  
The main goal is to protect sensitive information, especially the API key, from reverse engineering, APK repackaging, runtime tampering, and static analysis.

The protection design focuses on the following areas:

- API key protection
- Native code security
- APK signature verification
- Runtime integrity checking
- Code obfuscation
- Dummy API deception
- Global APK hash validation

---

## 1. API Key Protection in Native Code

To prevent the API key from being easily extracted from Java or Kotlin code, the API key is not hardcoded in the Android layer.

Instead, the key is stored and retrieved through the native C++ layer using JNI.

### Implementation

- The API key is stored inside `native-lib.cpp`.
- A native method is exposed to Java through JNI.
- The Android app loads the native library using:

```java
System.loadLibrary("native-lib");
```

* The API key is retrieved only when needed at runtime.

### Purpose

This makes reverse engineering more difficult because native libraries require more advanced tools such as Ghidra or IDA Pro, unlike Java bytecode which can be easily decompiled using JADX.

---

## 2. Encrypted API Key in Native Code

The API key is not stored as a plain text string in native code.

Instead, it is encrypted and obfuscated before being stored in the C++ layer.

### Techniques Used

* XOR encryption
* Shuffled byte index mapping
* Runtime key reconstruction
* Meaningless variable and function names
* Native-level isolation

### Implementation

The original key is encrypted byte by byte using a position-based XOR operation:

```cpp
encrypted[i] = plain[i] ^ (i * 31 + 7);
```

The encrypted bytes are then stored in a shuffled order.
At runtime, the native function reconstructs the real key using the encrypted byte array and the index mapping table.

### Purpose

This prevents attackers from finding the API key through simple string search, memory dump, or static analysis.

---

## 3. APK Signature Verification

The app verifies whether it is running as the original signed APK.

This helps detect repackaged or modified versions of the application.

### Implementation

The app retrieves its signing certificate and calculates its SHA-256 hash.

The calculated signature hash is then passed to the native layer, where it is compared with a predefined expected signature hash.

### Protection Result

If the signature matches, the app is considered genuine.
If the signature does not match, the app may return a dummy API key or restrict important functionality.

### Protected Against

* APK repackaging
* Unauthorized modification
* Fake app distribution
* Signature replacement

---

## 4. Runtime Code Integrity Check

The app includes a native runtime integrity check to detect whether important classes or methods have been modified.

### Implementation

The native method `checkCodeIntegrityNative()` uses JNI reflection to verify important runtime structures, including:

* MainActivity class name
* `onCreate`
* `checkCodeIntegrityNative`
* `verifyX51`
* `getSignatureBytesNative`

If any expected class or method is missing or modified, the integrity check fails.

### Purpose

This helps detect runtime tampering caused by tools such as:

* Frida
* Xposed
* Runtime patchers
* Method hooking tools

---

## 5. Global APK Hash Validation

The app calculates the hash of the currently installed APK at runtime.

The hash is then mapped to a shorter character sequence and compared with a predefined expected value.

### Implementation

* The native C++ layer computes the APK hash.
* The hash is mapped into a shorter string using a limited character range.
* The result is compared against a predefined reference value.
* If the hash matches, the real API key retrieval process continues.
* If the hash does not match, the app returns a decoy API key.

### Purpose

Even a small modification to the APK, such as editing smali code or adding log statements, changes the APK hash.

This makes it harder for attackers to modify the APK and still obtain the real API key.

---

## 6. ProGuard Obfuscation and Resource Shrinking

The project includes ProGuard rules to protect Java code from reverse engineering and reduce APK size.

### Features

* Rename classes, methods, and variables
* Remove unused code
* Remove unused resources
* Preserve required JNI methods
* Keep necessary Retrofit, Gson, Glide, and OkHttp classes

### Recommended Release Configuration

For stronger protection, the release build should enable:

```gradle
minifyEnabled true
shrinkResources true
```

### Purpose

ProGuard and resource shrinking make the decompiled code harder to understand and reduce the amount of useful information available to attackers.

---

## 7. Dummy API Endpoints

The app includes fake API endpoints and dummy request methods to mislead attackers.

### Implementation

Dummy constants and methods are added in the Java layer, such as:

* `API1_ENDPOINT`
* `API2_ENDPOINT`
* `processAPI1Request()`
* `processAPI2Request()`
* `processAPI3Request()`
* `processAPI4Request()`

These fake methods may appear realistic during static analysis, but they do not affect the real app functionality.

### Purpose

This technique wastes attackers' time and makes it harder for them to identify the real backend logic.

---

## 8. Defense-in-Depth Strategy

This project does not rely on only one security technique.

Instead, it combines multiple layers of protection:

| Protection Layer        | Purpose                                      |
| ----------------------- | -------------------------------------------- |
| Native API key storage  | Hides sensitive data from Java decompilation |
| Encrypted native key    | Prevents plain-text key extraction           |
| Signature verification  | Detects repackaged APKs                      |
| Runtime integrity check | Detects hooking and tampering                |
| Global APK hash         | Detects modified APK files                   |
| ProGuard obfuscation    | Makes Java code harder to analyze            |
| Dummy endpoints         | Misleads attackers                           |

Together, these mechanisms increase the difficulty of reverse engineering and reduce the chance of API key leakage.

---

## Limitations

Although these protections improve security, they cannot guarantee complete protection against highly skilled attackers.

Possible limitations include:

* Native code can still be analyzed with tools such as Ghidra or IDA Pro.
* Runtime memory may still expose sensitive data.
* Manual obfuscation can be time-consuming.
* JNI method changes may cause runtime crashes if not handled carefully.

---

## Future Improvements

Possible future improvements include:

* Add anti-Frida detection
* Add root detection
* Add debugger detection
* Strip native debug symbols
* Use stronger native control-flow obfuscation
* Integrate OLLVM-style obfuscation
* Move more sensitive logic to the backend server
* Reduce the time that decrypted API keys remain in memory

---

## Conclusion

This project improves Android app security by combining native code protection, encryption, signature verification, runtime integrity checking, APK hash validation, and code obfuscation.

These protection mechanisms make it significantly harder for attackers to extract the API key, modify the APK, or bypass important security checks.