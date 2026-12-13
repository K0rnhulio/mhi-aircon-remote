# MHI AirCon Remote

A native Android (Kotlin + Jetpack Compose) infrared remote control app for **Mitsubishi Heavy Industries (MHI)** split air conditioners, built for Android phones with a built-in IR blaster (`ConsumerIrManager`).

Verified working on **Vivo X200 Ultra (`V2454A`)** controlling a **Mitsubishi Heavy Industries `SRK09CTR-S5`** (`RKX502A007B` remote).

## Features

* **Zero extra hardware / zero ads / 100% offline** — transmits directly via Android's `ConsumerIrManager` API.
* **Multiple MHI IR Protocols Built In:**
  * **MHI 88-bit ZMP** *(Default)* — `RKX502A007` / `RKX502A007B` (`SRK09CTR-S5`, `SRKxxCTR-S5`, `SRKxxZMP-S`, `SRKxxZSP-W`)
  * **MHI 88-bit ZJ** — `RKX502A001C` (`SRKxxZJ-S`)
  * **MHI 152-bit ZM** — `RLA502A700B` (`SRKxxZM-S`, `SRKxxZMXA-S`)
* **Full Stateful Controls:** Power, Temperature (18–30 °C), Mode (Cool, Dry, Fan, Auto, optional Heat), Fan Speed (Auto, Low, Med, High, **Hi-Power**, **Econo**), Vertical Louver (Auto Swing, Fixed, Highest–Lowest), Horizontal Louver & Silent (for ZJ/ZM units), and Self Clean.
* **1-Tap Quick Presets:** Quick Cool (`22°C · Hi-Power`), Comfort (`25°C · Auto`), Sleep (`26°C · Econo`), and Dry (`25°C`).
* **Signal Tester & Diagnostics:** Built-in `Test / Setup` screen to check phone IR hardware ranges, test `38 kHz` vs `36 kHz` carriers and timing profiles with one tap, and inspect raw transmitted hex packets.
* **Persistent State:** Remembers your last AC settings and active protocol across restarts.

> **Note:** Mitsubishi Heavy Industries (`SRK` series) uses completely different IR protocols from *Mitsubishi Electric* (`MSZ` series). This app specifically implements MHI protocols.

## Building from Source

### Requirements
* Android Studio / JDK 17+ (project uses Gradle 9.5.0, AGP 9.3.1, Kotlin 2.3.21)
* Android SDK Platform 37 (or adjust `compileSdk` in `app/build.gradle.kts`)
* An Android phone with a built-in IR blaster (`android.hardware.consumerir`)

### Build & Install via ADB
```bash
# Run unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# Install to a connected Android device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Architecture

* [`MhiIrEncoder.kt`](app/src/main/java/com/aircon/mhi/ir/MhiIrEncoder.kt) — Pure-Kotlin MHI 88-bit (ZMP/ZJ) and 152-bit (ZM) state encoder with inverted byte-pair checksums and microsecond pulse generator.
* [`IrBlaster.kt`](app/src/main/java/com/aircon/mhi/ir/IrBlaster.kt) — `ConsumerIrManager` hardware wrapper with carrier inspection and emulator preview fallback.
* [`RemoteScreen.kt`](app/src/main/java/com/aircon/mhi/ui/RemoteScreen.kt) & [`ProtocolTesterScreen.kt`](app/src/main/java/com/aircon/mhi/ui/ProtocolTesterScreen.kt) — Material 3 dark OLED Jetpack Compose UI.
* [`MhiIrEncoderTest.kt`](app/src/test/java/com/aircon/mhi/ir/MhiIrEncoderTest.kt) — JVM unit tests verifying exact frame bytes, inverted byte pairs, and pulse counts.

## Protocol References & Credits

MHI IR byte layouts and pulse timings were referenced from and verified against:
* [ToniA/arduino-heatpumpir](https://github.com/ToniA/arduino-heatpumpir) (`MitsubishiHeavyHeatpumpIR`)
* [crankyoldgit/IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266) (`ir_MitsubishiHeavy`)

## License

MIT License — see [LICENSE](LICENSE).
