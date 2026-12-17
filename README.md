# AirCon Remote (MHI + LG)

A native Android (Kotlin + Jetpack Compose) multi-brand infrared remote control app for **Mitsubishi Heavy Industries (MHI)** and **LG** split air conditioners, built for Android phones with a built-in IR blaster (`ConsumerIrManager`).

Verified working on **Vivo X200 Ultra (`V2454A`)** with **MHI `SRK09CTR-S5`** (`RKX502A007B`).

## Supported Brands & IR Protocols

### Mitsubishi Heavy Industries (MHI)
* **MHI 88-bit ZMP** *(Default)* — `RKX502A007` / `RKX502A007B` (`SRK09CTR-S5`, `SRKxxCTR-S5`, `SRKxxZMP-S`, `SRKxxZSP-W`)
* **MHI 88-bit ZJ** — `RKX502A001C` (`SRKxxZJ-S`)
* **MHI 152-bit ZM** — `RLA502A700B` (`SRKxxZM-S`, `SRKxxZMXA-S`)

### LG Air Conditioners
* **LG2 Modern 28-bit** *(Default)* — `3200 / 9900 µs` header (`AKB75215403`, `AKB74955603`, `AKB74395308`, `AKB73757604`, Dual Inverter / Dualcool)
* **LG Classic 28-bit** — `8500 / 4250 µs` header (`6711A20083V`, `6711AR2853M`)
* Includes dedicated LG commands: **Power OFF (`0x88C0051`)**, **Jet Cool (`0x8810089`)**, **LED Display Light Toggle (`0x88C00A6`)**, **Vertical Swing (discrete vane positions + toggle)**, and **Horizontal Swing**.

## Features

* **1-Tap AC Switcher:** Switch seamlessly between **MHI SRK09** and **LG AirCon** with independent saved state, settings, and presets per AC.
* **Zero extra hardware / zero ads / 100% offline** — transmits directly via Android's `ConsumerIrManager` API.
* **Brand-Aware Signal Tester & Diagnostics:** Built-in `Test / Setup` screen to check phone IR hardware ranges, test protocol variants and `38 kHz` / `36 kHz` carriers in one tap, and inspect raw transmitted hex frames.

> **Note:** Mitsubishi Heavy Industries (`SRK` series) uses completely different IR protocols from *Mitsubishi Electric* (`MSZ` series).

## Building from Source

### Requirements
* Android Studio / JDK 17+ (project uses Gradle 9.5.0, AGP 9.3.1, Kotlin 2.3.21)
* Android SDK Platform 37 (or adjust `compileSdk` in `app/build.gradle.kts`)
* An Android phone with a built-in IR blaster (`android.hardware.consumerir`)

### Build & Install via ADB
```bash
# Run MHI + LG unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# Install to a connected Android device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Architecture

* [`MhiIrEncoder.kt`](app/src/main/java/com/aircon/mhi/ir/MhiIrEncoder.kt) — Pure-Kotlin MHI 88-bit (ZMP/ZJ) and 152-bit (ZM) state encoder with inverted byte-pair checksums.
* [`LgIrEncoder.kt`](app/src/main/java/com/aircon/mhi/ir/LgIrEncoder.kt) — Pure-Kotlin LG 28-bit MSB-first encoder (`LG2` & `LG Classic`) with nibble-sum checksums and dedicated Swing/Light/Jet commands.
* [`IrBlaster.kt`](app/src/main/java/com/aircon/mhi/ir/IrBlaster.kt) — `ConsumerIrManager` hardware wrapper with carrier inspection and emulator preview fallback.
* [`RemoteScreen.kt`](app/src/main/java/com/aircon/mhi/ui/RemoteScreen.kt) & [`ProtocolTesterScreen.kt`](app/src/main/java/com/aircon/mhi/ui/ProtocolTesterScreen.kt) — Material 3 dark OLED Jetpack Compose UI with top AC switcher.
* [`MhiIrEncoderTest.kt`](app/src/test/java/com/aircon/mhi/ir/MhiIrEncoderTest.kt) & [`LgIrEncoderTest.kt`](app/src/test/java/com/aircon/mhi/ir/LgIrEncoderTest.kt) — JVM unit tests verifying exact frames, checksums, and pulse timings.

## Protocol References & Credits

IR byte/bit layouts and pulse timings were referenced from and verified against:
* [crankyoldgit/IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) (`ir_MitsubishiHeavy`, `ir_LG`)
* [ToniA/arduino-heatpumpir](https://github.com/ToniA/arduino-heatpumpir) (`MitsubishiHeavyHeatpumpIR`)

## License

MIT License — see [LICENSE](LICENSE).
