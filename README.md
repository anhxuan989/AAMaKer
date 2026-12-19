# AAMaKer — Any App on Android Auto

<p align="center">
  <strong>English</strong> | <a href="README.vi.md">Tiếng Việt</a>
</p>

**AAMaKer** is an all-in-one **CAR OS Host**, Android Auto APK Patcher, and Google Play Source Installer. It allows you to replace Google Android Auto completely with the built-in open-source **CAR OS** (powered by AARE), unlock third-party Android Auto apps, run standard Android applications (maps, browsers, dashboards, games, and experimental video/media apps) directly on your car's head unit screen, and bypass installation source & driving restrictions.

> [!WARNING]
> **Experimental Video Features & Safety Notice:** All video playback and media viewing features on Android Auto / CAR OS are **strictly experimental** and are **strongly discouraged while driving**. Never watch videos or interact with distracting apps while operating a vehicle—only use them when your vehicle is safely parked.

---

## 📱 Screenshots

<p align="center">
  <img src="screenshots/apps_list.jpg" alt="Apps List Screen" width="23%" />
  &nbsp;
  <img src="screenshots/patch_and_install.jpg" alt="Patch & Install Screen" width="23%" />
  &nbsp;
  <img src="screenshots/car_stage.jpg" alt="Car Stage Screen" width="23%" />
  &nbsp;
  <img src="screenshots/environment_status.jpg" alt="Environment Status Screen" width="23%" />
</p>

<p align="center">
  <img src="screenshots/car_split_screen.jpg" alt="Android Auto Split-Screen & Head Unit Controls" width="92%" />
  <br />
  <em>Android Auto in-car interface: Dual-window split-screen projection with on-screen controls (50:50 / 60:40 / 70:30 ratio, app swapping, independent back navigation, audio toggle, and density scaling).</em>
</p>

---

## ✨ Key Features

### 🖥️ Built-in CAR OS (Open-Source Android Auto Replacement)
AAMaKer integrates a full **CAR OS** host (`:aare-runtime` + `:core-aap`) that can completely replace Google Android Auto over **wired USB (AOA)** and optional **wireless (Bluetooth + Wi-Fi)** connections. Choose from **3 Car Connection Modes** in the **Car OS** tab:

1. **Google Android Auto (Standard Host):** Keeps Google Android Auto (`com.google.android.projection.gearhead`) as the host while running AAMaKer Car Stage, AnyAuto, and patched apps on top of it.
2. **CAR OS (Replace Android Auto):** Full open-source Android Auto replacement over wired USB (with optional Bluetooth + Wi-Fi wireless handoff). Includes:
   - Custom car Launcher with **all phone apps** automatically available (including non-Android Auto apps via Shizuku, Root, or Local Wireless ADB)
   - `CarAppService` template support, Media3 audio, notifications, OBD2 / vehicle data, Smart Home, and minimalist auto-hide dock/navigation rail
   - **Dual-App Split Screen:** Run 2 apps side-by-side from the pinned Dock split button or by long-pressing any app icon (adjustable split ratios & pane swapping)
   - **Allow Phone Apps While Driving:** Optional parked-only bypass so non-Android Auto apps and keyboards remain interactive while moving
   - **Live Virtual Car Screen Preview:** Test and preview the CAR OS interface directly on your phone without plugging into a car
3. **CAR OS Direct Stage (100% Full-Screen):** Connects CAR OS's wired USB & mTLS engine directly to `CarStageSplitCompositor` across 100% of the head unit screen (no dock) with native multi-touch support.

Additional CAR OS tools built right in:
- **Auto-Freeze Google Android Auto:** Temporarily disables `com.google.android.projection.gearhead` via Root, Shizuku, or Local ADB while in CAR OS mode to prevent USB conflicts, and automatically re-enables it when switching back to Google Android Auto.
- **mTLS Certificate Manager:** Factory head units require a **Google Automotive Link** certificate during the TLS 1.2 handshake. Extract it directly from installed Android Auto, download the latest valid certificate, or import an AA APK / PEM file.
- **Wireless Compatibility Modes:** Supports `Auto`, `Built-in Car`, and `USB Adapter / Dongle` (e.g., AAWireless, Carlinkit, Ottocast), plus Bluetooth companion auto-start.

### 🚗 Built-in Android Auto All-App Launcher & Car Stage (No Patch Required)
- **Direct Android Auto All-App Launcher:** AAMaKer registers directly as an Android Auto Car App (`AnyAutoService`), allowing you to launch your phone's installed apps directly on the car screen **without patching or installing separate APKs**. Use the **Android Auto All-App Launcher** selector inside AAMaKer to search and choose exactly which apps appear on your head unit.
- **Car Stage (Dedicated Split-Screen Workspace):** A dedicated in-car stage (`CarStageCarAppService`) with its own **Car Stage** tab for managing pinned apps, split-screen layouts, and privileged `VirtualDisplay` projection.
- **Built-in Local Wireless ADB Client:** Alongside Shizuku and Root, Car Stage and CAR OS include a built-in **Local Wireless ADB** client with Android 11+ mDNS auto-discovery (`_adb-tls-connect._tcp.`) for wireless ADB-over-TCP projection and shell privileges.

### 🛠️ 6 Versatile Patching & Processing Strategies
- **Parked / Game Mode (Default):** Runs the app's native UI directly on Android Auto (ideal for Android 15+), automatically merges Split APKs into a single standalone APK, and injects `CAR_LAUNCHER` & game mode declarations.
- **Universal AA Wrapper:** Converts any standard Android app into an Android Auto compatible app by injecting a lightweight Car App Runtime DEX (`VirtualDisplay` projection + interactive touch forwarding).
- **Dual-Window / Split-Screen Mode (Experimental):** Generates a dual-app launcher on Android Auto running two applications side-by-side simultaneously (e.g., Navigation + Video/Media). Supports pre-configured split ratios (50:50, 60:40, 70:30, 40:60), dynamic in-car secondary app selection, audio focus mixing, on-screen density adjustment, and pane swapping. *(Note: This feature is experimental and operates best on **rooted devices** with the **phone kept awake / not in sleep mode** to prevent Android background task throttling).*
- **AnyAuto Shizuku Companion:** Generates a lightweight, dedicated Car Launcher companion APK that projects target apps onto Android Auto via Shizuku-privileged trusted `VirtualDisplay` at 60 FPS GPU acceleration—**without modifying or re-signing the original application**, preserving DRM, biometric login, and original signatures intact.
- **Unlock Existing AA App:** Fixes `automotive_app_desc.xml` metadata and clones/renames the package name to bypass package blacklists on third-party apps that already include Android Auto support.
- **Direct Install (No Patch):** Preserves the original APK/Split APKs and original digital signature while spoofing the installer source as Google Play Store (`com.android.vending`).

### 📦 Advanced APK & Bundle Engine
- **Split APK & Bundle Merger:** Automatically extracts and merges `.apks`, `.xapk`, and `.apkm` bundles (or installed split apps) into a single, signed APK while stripping restrictive split metadata (`INSTALL_FAILED_MISSING_SPLIT` protection) and integrating OBB assets.
- **Package & App Name Customization:** Customize or randomize the output package name to install alongside the original app or bypass package-name blocks, and customize the display name shown on your car screen.
- **Car Launcher Category Selection:** Categorize patched apps under **Navigation**, **IoT / Dashboard**, **Media / Audio**, or **Points of Interest (POI)**.
- **Compatibility & Hardware Enhancements:**
  - **Use While Driving (`distractionOptimized`):** Injects distraction-optimized flags across activities so apps remain usable while the vehicle is in motion.
  - **Gamepad Support:** Injects hardware controller compatibility flags and relaxes mandatory hardware `uses-feature` constraints.
  - **Widescreen & Orientation Unlock:** Unlocks screen rotation and full-screen aspect ratios for car head units.
  - **Dual-Window & Split-Screen Projection (Experimental):** Run two apps simultaneously side-by-side on your car screen (e.g., Navigation + Video/Media), featuring customizable split ratios (50:50, 60:40, 70:30), left/right pane swapping, on-screen density adjustment, independent back navigation, audio routing toggle, and phone screen dimming. *(Works best on rooted devices with the phone awake).*
  - **Touch Bridge:** Built-in Accessibility Touch Bridge service and optional Root shell (`su`) touch injection for Universal AA Wrapper apps.

### 🚀 Multi-Mode Google Play Source Installer
Android Auto blocks sideloaded apps unless they appear to be installed from the Google Play Store (`com.android.vending`). AAMaKer provides **4 installation backends**:
1. **Shizuku (Recommended - No Root):** Uses ADB privileges (`UID 2000`) via Shizuku to install packages with an authentic Google Play install source on Android 11+.
2. **Root (Magisk / KernelSU / APatch):** Installs directly via root shell (`pm install -i com.android.vending`) and automatically grants required projection/overlay permissions.
3. **LSPosed / Xposed Module (Modern & Legacy API):** Includes both a **Modern Xposed API (`libxposed` API 101/102)** entrypoint (`GearheadModernXposedHook`) for modern LSPosed builds and a legacy fallback (`GearheadXposedHook`, API 82/93). Hooks Android Auto (`com.google.android.projection.gearhead`) and Google Play Services (`com.google.android.gms`) to bypass install-source checks, unlock `distractionOptimized` activities, spoof parking brake / zero speed sensor events in real time, and bridge LSPosed status to AAMaKer and companion apps.
4. **Standard Non-Root Session Installer:** Uses Android's `PackageInstaller` Session API (best for Android 10–13 when combined with Android Auto Developer Mode).

### 🌍 Modern UI & Multi-Language Support
- Built with Jetpack Compose featuring a custom dark OLED **Liquid Glass** UI with real-time AGSL shader refraction.
- Supports **11 languages** out of the box: English, Vietnamese, Chinese (Simplified), Spanish, Hindi, Arabic (RTL), Portuguese, Russian, Japanese, German, and French.

---

## 📋 Prerequisites & Setup

### 1. Requirements
- **Android Version:** Android 8.0 (API 26) or higher (Android 11+ recommended for Shizuku and Local Wireless ADB; Android 15+ supported for native Parked/Game mode).
- **Android Auto:** Installed and updated on your phone (also used for extracting the mTLS certificate in CAR OS mode).

### 2. Enable "Unknown Sources" in Android Auto (for Google AA Mode)
Before patched apps can appear on your Google Android Auto car launcher, enable Developer Mode in Android Auto:
1. Open **Settings** on your phone and search for **Android Auto**.
2. Scroll to the bottom and tap **Version** 10 times until Developer Mode is unlocked.
3. Tap the three-dot menu (**⋮**) in the top-right corner and select **Developer settings**.
4. Set **Application mode** to **Developer** and check **Unknown sources**.

*(Tip: You can open Android Auto Settings directly from the **Environment** tab inside AAMaKer).*

### 3. Choose Your Privileged Environment (Recommended)
To enable Play Store source spoofing, all-phone-app projection on CAR OS, and auto-freezing Google Android Auto:
- **Non-Root Users:** Install and start [**Shizuku**](https://shizuku.rikka.app/) (via Wireless Debugging or PC ADB), then grant Shizuku permission inside AAMaKer's **Environment** tab — or pair AAMaKer's built-in **Local Wireless ADB** client.
- **Root Users:** Grant Superuser permission to AAMaKer in Magisk, KernelSU, or APatch.
- **LSPosed Users:** Enable **AAMaKer** in the LSPosed Manager, check both **Android Auto** (`com.google.android.projection.gearhead`) and **Google Play Services** (`com.google.android.gms`) in the module scope, and reboot or force-stop both apps.

---

## 📥 Installation

### Option A: Install Prebuilt APK
1. Download the latest `AAMaKer_*.apk` from the Releases page (or your build output).
2. Install the APK on your Android device.
3. Open **AAMaKer** and go to the **Environment** tab to verify your Android Auto, Shizuku, Root, or LSPosed status.

### Option B: Build from Source
1. Clone this repository:
   ```bash
   git clone https://github.com/your-username/AAMaKer.git
   cd AAMaKer
   ```
2. Build the debug or release APK using the Gradle wrapper (requires JDK 17 and Android SDK 35):
   ```bash
   # Linux / macOS
   ./gradlew assembleDebug

   # Windows (PowerShell / CMD)
   .\gradlew.bat assembleDebug
   ```
3. The compiled APK will be generated in `app/build/outputs/apk/debug/`.

---

## 🖥️ How to Set Up & Use CAR OS

Use the **Car OS** tab in AAMaKer to replace Google Android Auto with the built-in open-source CAR OS host or connect directly to Car Stage over USB/mTLS:

### Step 1: Choose a Connection Mode
Open the **Car OS** tab and select one of the three modes:
- **Google Android Auto (Standard Host):** Keep Google Android Auto active for Car Stage, AnyAuto, and patched apps.
- **CAR OS (Replace Android Auto):** Full CAR OS replacement over wired USB (AOA) with launcher, templates, audio, notifications, split screen, and minimalist auto-hide bar.
- **CAR OS Direct Stage (100% Full-Screen):** Bypass the CAR OS launcher and project Car Stage split-screen across 100% of your head unit with native multi-touch.

### Step 2: Set Up the Head Unit mTLS Certificate (Required for Factory Cars)
Factory head units verify a **Google Automotive Link** client certificate during the TLS 1.2 handshake:
1. Under **2. Head Unit mTLS Certificate**, tap **Extract from Installed AA** to pull the certificate directly from Google Android Auto on your phone.
2. Alternatively, tap **Download Latest Certificate** or **Import AA APK / PEM**.
3. Wait until the status displays **Google Automotive Link Certificate Ready**.

### Step 3: Prevent USB Conflicts with Google Android Auto
- Enable **Auto-freeze Google Android Auto in CAR OS mode** (recommended). AAMaKer uses Root, Shizuku, or Local ADB to temporarily disable `com.google.android.projection.gearhead` so it does not steal the USB connection.
- When you switch back to **Google Android Auto**, AAMaKer automatically re-enables it.
- You can also tap **Freeze Google AA** / **Enable Google AA** manually at any time.

### Step 4: Configure Quick Options & Permissions
- Tap **Grant CAR OS Permissions (Shizuku)** to quickly grant required background permissions.
- Toggle **Bring all phone apps onto CAR OS Launcher** to expose every installed app on your car screen (requires Shizuku, Root, or Local Wireless ADB).
- Toggle **Allow phone apps while driving** and **Dual-App Split Screen on CAR OS** as needed.
- *(Optional)* Enable **Also allow Wireless CAR OS (Bluetooth + Wi-Fi)**:
  1. Grant Bluetooth & Nearby Wi-Fi / Location permissions when prompted.
  2. Choose the **Handshake Protocol** (`Auto`, `Built-in Car`, or `USB Adapter / Dongle`).
  3. Pair your phone with your car/dongle in Android Bluetooth settings, tap **Scan**, then tap **Connect** (or **Auto-Start** for background companion auto-launch).
- *(Tip: Tap **Preview CAR OS Screen** to test the car UI on your phone, or **Open Full CAR OS Settings** for detailed display, dock order, voice, audio, OBD2, and Smart Home customization).*

### Step 5: Connect to Your Car
- Plug your phone into the car's USB Android Auto port (wired USB is prioritized for maximum stability), or connect wirelessly if enabled. The top status badge will switch to **Car Connected**.

---

## 🚗 Using Built-in Android Auto Launcher & Car Stage (Google AA Mode)

If you stay on **Google Android Auto** mode and want to run phone apps **without patching or cloning APKs**:
1. **Android Auto All-App Launcher:** Open the **Environment** tab, tap **Android Auto All-App Launcher**, search and check the apps you want to expose, then open **AAMaKer** on your car's Android Auto screen.
2. **Car Stage:** Switch to the **Car Stage** tab to configure pinned apps, split-screen layouts, and connect via **Shizuku** or the built-in **Local Wireless ADB** (mDNS auto-discovery on Android 11+), then launch **Car Stage** directly from Android Auto.

---

## 🔧 How to Patch & Install an App

### Step 1: Select a Target App or APK
1. Open **AAMaKer** and stay on the **Apps** tab.
2. Choose your target from one of two sources:
   - **Installed Apps:** Browse or search your installed apps list. Use the **AA Ready** filter to find apps that already have Android Auto support, or **System Apps** to include system packages. Tap any app to select it.
   - **External File (`APK` / `APKS` / `XAPK` / `APKM`):** Tap **Patch File** at the top banner to import an external package from device storage, or tap **Install Original** if you only want to install an unmodified APK with a Google Play source.

### Step 2: Configure Patch Strategy & Options
Once an app is selected, you will be taken to the **Patch & Install** tab:

1. **Select a Patch Mode (`1. Patch Mode`):**
   - **Parked / Game Mode:** Best for running standard apps/games with their native interface on Android 15+ or compatible head units.
   - **Universal AA Wrapper:** Best for projecting standard apps onto the car screen via VirtualDisplay with interactive touch input.
   - **Dual-Window Mode (Experimental):** Best for running two apps side-by-side on your car screen with customizable split ratios (50:50 / 60:40 / 70:30), pane swapping, and audio mixing. *(Optimal on rooted devices with the phone awake to prevent OS background suspension).*
   - **AnyAuto Companion (Shizuku):** Best for launching apps at 60 FPS without modifying the target APK, preserving original signatures, Play Integrity, and biometric login.
   - **Unlock Existing AA App:** Best for third-party AA apps that are blocked by Android Auto when sideloaded.
   - **Direct Install (No Patch):** Best when you have an already-patched APK or an original AA app and just need to install it with the Google Play Store installer flag.
2. **Customize Identity (Optional):**
   - **Package Name:** Keep the original package name (requires uninstalling the original app first if signatures differ) or tap the **Randomize** button to generate a new suffix (e.g., `.aa123`) so it installs side-by-side as a clone.
   - **Car Screen Name:** Set a custom label for the app on your car display.
3. **Configure Compatibility & Capabilities:**
   - Toggle **Compatibility Options** such as *Parked Game Mode*, *Use While Driving*, *Gamepad*, and *Widescreen / Rotate*.
   - For *Dual-Window Mode* or *Universal AA Wrapper*, configure **Dual-Window Settings** (pick secondary target app, default split ratio, audio mixing, and auto-start) and **Touch Bridge** preferences.
   - For *Unlock Existing AA App* or *Universal AA Wrapper*, select the **AA Capabilities** (*Full Screen Projection*, *Car Templates*) and **Launcher Category** (*Navigation*, *IoT*, *Media*, or *POI*).
   - For *AnyAuto Companion (Shizuku)*, the engine automatically packages a dedicated companion app powered by Shizuku's privileged display server without altering target binaries.

### Step 3: Select Install Method & Execute
1. Under **`2. Install Method (Play Store Spoof)`**, select your preferred installer:
   - **Shizuku (Recommended)**
   - **Root (Magisk / KernelSU / APatch)**
   - **LSPosed / Xposed**
   - **Standard Non-Root**
2. Tap **Patch & Install** to automatically merge splits, patch the binary manifest/resources, sign the APK, save a copy to `/sdcard/Download/AAMaKer/`, and install it to your device.
   - Alternatively, tap **Patch & Save APK** if you only want to generate and export the patched APK file without installing it immediately.
3. Check the **Console Log** at the bottom of the screen for real-time progress. Once completed, reconnect your phone to your car's Android Auto head unit—your app will now appear in the car launcher!

---

## 🏗️ Project Architecture

| Module | Description |
| :--- | :--- |
| `:app` | Jetpack Compose UI, `MainViewModel`, app discovery repository, 11-language localization (`AppLocalization`, `CarStageLocalization`, `AareLocalization`), **Car OS** switcher (`CarConnectionModeManager`, `CarConnectionModeScreen`), built-in Android Auto All-App Launcher (`AnyAutoService`), **Car Stage** (`CarStageCarAppService`, `CarStageTab`, `LocalWirelessAdbClient`, `CarStageSplitCompositor`), and `AAMakerTouchBridgeService` (Accessibility touch injector). |
| `:aare-runtime` | Built-in open-source **CAR OS** host runtime (wired USB AOA & wireless Bluetooth/Wi-Fi transport, mTLS certificate store & extractor, launcher, `CarAppService` templates, Media3 audio, notifications, OBD2/vehicle data, Smart Home, split-screen, and live preview). |
| `:core-aap` | Android Auto Protocol (AAP) protobuf definitions, framing, TLS 1.2 / mTLS handshake, and wireless bootstrap helpers used by `:aare-runtime`. |
| `:core-patcher` | Binary `AndroidManifest.xml` & `resources.arsc` patcher, Split APK / Bundle merger (`.apks`/`.xapk`), DEX injector, AnyAuto companion engine, and V1/V2/V3 APK signer. |
| `:core-installer` | Multi-mode installer supporting Shizuku (`UID 2000`), Root (`libsu`), Local Wireless ADB, LSPosed status detection, and standard `PackageInstaller` sessions. |
| `:aa-stub-runtime` | Lightweight runtime stub (`AAMakerCarAppService`) and dual-window compositor injected into target APKs for Universal AA Wrapper and split-screen projection. |
| `:anyauto-runtime` | Dedicated Car App companion runtime template using Shizuku privileged VirtualDisplay projection, touch bridge, and floating navigation controls. |
| `:xposed-hook` | Dual-API LSPosed/Xposed module supporting **Modern Xposed API (`libxposed` API 101/102)** via `GearheadModernXposedHook` and legacy API 82/93 via `GearheadXposedHook` for install-source spoofing, driving sensor bypass, and `LsposedBridge` integration. |

---

## ⚠️ Disclaimer

This project is intended for educational purposes and personal customization. **All video-watching and media playback features are experimental only and are strictly not recommended for use while driving.** Running non-optimized applications or video/gaming apps while operating a motor vehicle is dangerous and may be illegal in your jurisdiction. Always pay full attention to the road and only use video or complex applications while your vehicle is safely parked.
