# 🤖 Apex Sandbox Android Integration Guide

This directory houses the standard **Android Studio (Gradle-powered) project** assets, allowing you to deploy your React-based secure banking application as a native Android app wrapped in a secure, hardware-attested container shell.

---

## 📂 Project Architecture

```list
├── Settings.gradle        # Project and target module declaration
├── Build.gradle           # Top-level Gradle plugins container
├── Gradle.properties      # Compiler options & optimization flags
└── App/
    ├── Build.gradle       # App dependencies (Core Ktx, WebKit, Biometrics, Material)
    └── Src/main/
        ├── AndroidManifest.xml # Permissions (INTERNET, USE_BIOMETRIC) & configs
        ├── Res/values/         # Colors and display themes mirroring web styles
        └── Java/com/apex/sandbox/
            └── MainActivity.kt # Core Kotlin WebView binder, JavaScript Bridge, Biometric prompt handlers
```

---

## ⚡ Step-by-Step Implementation Guide

Follow these steps to open, bundle, and run everything successfully in **Android Studio**:

### Step 1: Compile the React Web Client
Before packaging, compile the React workspace into static, production-ready bundle files using your main dev node:
```bash
npm run build
```
This produces optimized outputs in the root `/dist` directory.

### Step 2: Extract Assets into Android Studio Project
1. Inside the `/android/app/src/main` directory, create a new subdirectory named `assets` if it doesn't already exist.
   - Core path should end up being: `/android/app/src/main/assets`
2. **Copy** your built `/dist` directory from the React workspace into this newly created `assets` directory.
   - Resulting path: `/android/app/src/main/assets/dist/index.html` (with associated assets folders).

### Step 3: Import into Android Studio
1. Open **Android Studio**.
2. Select **File > Open** or choose **Import Project**.
3. Direct the prompt folder path to `/android` inside this project package.
4. Click **OK**. Android Studio will recognize the `settings.gradle` file and automatically execute the initial Gradle build/sync to resolve dependencies.

### Step 4: Run the Emulator / Phone
1. Select your target device (e.g., Pixel 7 emulator with API 34).
2. Click the green **Run (Play)** button in your toolbar.
3. Access biometrics (fingerprint scanning) in the emulator through: **Extended Controls (...) > Fingerprint** to simulate touch scans!

---

## 🔌 Hardware JS-Bridge Capabilities (Native Integration)

The `MainActivity.kt` file establishes a high-performance javascript interface wrapper class known inside the web context as `window.AndroidBridge`. 

You can configure actions in your React scripts to call native hardware directly:

### 1. Execute Device Fingerprint Recognition
```javascript
if (window.AndroidBridge) {
    window.AndroidBridge.startBiometricScan();
}
```

Implement standard callbacks globally in React to capture success / failure states:
```javascript
window.onAndroidAuthSuccess = () => {
    console.log("Passed fingerprint credentials successfully!");
    // Proceed with unlocking secure accounts or processing logs
};

window.onAndroidAuthFailed = () => {
    console.warn("Unrecognized fingerprint touch.");
};
```

### 2. Micro haptic feedback actions (Vibrator)
```javascript
if (window.AndroidBridge) {
    window.AndroidBridge.vibrateDevice(80); // Vibrates for 80 milliseconds
}
```

### 3. Display Native Toast Banner overlays
```javascript
if (window.AndroidBridge) {
    window.AndroidBridge.makeToast("Secure transaction authorized successfully");
}
```
