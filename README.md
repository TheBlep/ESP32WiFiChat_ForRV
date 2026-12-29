# ESP32 Wi-Fi Chat(editt)

A beginner Android app + ESP32 firmware that talk **directly** over Wi-Fi (no router)
and send/receive text messages over a TCP socket.

> **Note on "Wi-Fi Direct":** ESP32 does not implement the Wi-Fi Direct (Wi-Fi P2P)
> protocol, so Android's `WifiP2pManager` cannot pair with it. Instead the ESP32 runs as
> a **SoftAP** (it broadcasts its own Wi-Fi network) and the phone joins that network
> directly — the same end result as Wi-Fi Direct, and the standard approach for ESP32.

## What's in here

| Path | What it is |
|------|------------|
| `app/` | The Android app (Kotlin) — a TCP client with a simple chat UI |
| `esp32_firmware/ESP32_SoftAP_TCP/` | Arduino sketch: ESP32 SoftAP + TCP server that echoes messages |

## How it works

```
 ┌────────────┐   joins Wi-Fi "ESP32-Net"   ┌──────────────────┐
 │   Phone    │ ─────────────────────────▶  │  ESP32 (SoftAP)  │
 │  (the app) │   TCP 192.168.4.1:3333      │  TCP server      │
 │            │ ◀─────────────────────────  │  192.168.4.1     │
 └────────────┘     line-delimited text     └──────────────────┘
```

---

## Part 1 — Flash the ESP32

1. In the **Arduino IDE**, install ESP32 support: *Boards Manager* → search **esp32** (by
   Espressif) → Install.
2. Open `esp32_firmware/ESP32_SoftAP_TCP/ESP32_SoftAP_TCP.ino`.
3. Select your board (e.g. *ESP32 Dev Module*) and the correct COM port, then **Upload**.
4. Open *Serial Monitor* at **115200** baud. You should see:
   ```
   ==== ESP32 SoftAP started ====
   SSID:     ESP32-Net
   Password: 12345678
   Server:   192.168.4.1:3333
   ```

You can change `AP_SSID`, `AP_PASS`, and `TCP_PORT` at the top of the sketch.

## Part 2 — Build & run the Android app

1. In **Android Studio**: *File → Open* → select this `ESP32WiFiChat` folder.
2. Let it **Gradle sync** (downloads dependencies the first time — needs internet).
3. Plug in an Android phone with **USB debugging** on (Settings → About → tap *Build number*
   7×, then Developer options → USB debugging), or use an emulator.
   - ⚠️ Wi-Fi/SoftAP testing needs a **real phone** — the emulator can't join the ESP32 AP.
4. Press **▶ Run**.

## Part 3 — Connect and chat

1. On the phone, open **Wi-Fi settings** and join **`ESP32-Net`** (password `12345678`).
   - Android may warn "no internet" — that's expected; stay connected. The app pins its
     socket to the Wi-Fi network so messages still reach the ESP32.
2. Open the app. The IP (`192.168.4.1`) and port (`3333`) are pre-filled → tap **Connect**.
3. You should see `Hello from ESP32!`. Type a message → **Send**. The ESP32 echoes it back.
4. Try the built-in demo commands: `led on`, `led off`, `ping`.

## Troubleshooting

| Problem | Fix |
|---------|-----|
| "Connect failed" | Confirm the phone is on `ESP32-Net` and the Serial Monitor shows the server started. |
| Messages don't arrive | Some phones route around no-internet Wi-Fi — make sure you tapped *Stay connected* / *Keep Wi-Fi on* when prompted. |
| Sync fails / wrong Gradle | Let Android Studio download the Gradle version listed in `gradle/wrapper/gradle-wrapper.properties` (8.13). |
| Want command-line builds | In Android Studio, run once or use *Tasks → build* — the IDE generates the `gradlew` wrapper scripts. |

## Where to extend it

- **ESP32 side:** in `loop()`, add your own `if (line == "...")` commands to read sensors or
  drive GPIO, and `client.println(...)` data back to the phone.
- **App side:** `Esp32Client.kt` handles the socket; `MainActivity.kt` handles the UI.
