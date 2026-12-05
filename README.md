# WebOS Remote

A native Android remote control app for LG webOS TVs. Control your TV over Wi-Fi with a full Magic Remote experience — gyroscope pointer, touchpad, media controls, app launcher, live channels, and phone keyboard input.

<p align="center">
  <img src="assets/screenshot_remote.svg" width="200" alt="Remote screen" />
  <img src="assets/screenshot_touchpad.svg" width="200" alt="Touchpad screen" />
  <img src="assets/screenshot_apps.svg" width="200" alt="Apps screen" />
</p>

## Features

- **Magic Remote pointer** — tilt your phone to move the TV cursor using the gyroscope
- **Touchpad** — swipe to move the pointer, tap to click, edge-scroll to scroll
- **Full button layout** — power, volume, channel, D-pad, OK, back, home, media keys, colour buttons, mute, number pad
- **App launcher** — browse and launch installed apps directly from your phone
- **Live channels** — switch channels without searching the guide
- **Keyboard input** — type on your phone and the text appears on the TV
- **Auto-discovery** — finds your TV automatically on the local network via SSDP
- **Wake on LAN** — turn on your TV from standby
- **Home screen widget** — common buttons right on your Android home screen
- **Notification remote** — control playback from the notification shade

## Download

Grab the latest APK from the [Releases](../../releases/latest) page and install it on your Android phone.

> **Requires Android 7.0 (Nougat) or later.**

## Setup

1. Install the APK on your phone.
2. Make sure your phone and TV are on the same Wi-Fi network.
3. Open the app — it will scan for your TV automatically.
4. If it isn't found, tap **Connect manually** and enter the TV's IP address.  
   *(Settings → Network → Wi-Fi Connection → Advanced Wi-Fi on the TV)*
5. When prompted, accept the pairing request on your TV screen.
6. Done — the remote is ready to use.

## Compatibility

Works with LG Smart TVs running **webOS** (typically 2016 and newer). Both older (`ws://`) and newer firmware (`wss://`) are supported automatically.

## Permissions

| Permission | Why |
|---|---|
| Local network access | Discover and connect to the TV |
| Sensor (gyroscope) | Magic Remote pointer movement |

No internet access required. All communication is local to your home network.

## Build from source

The APK is built automatically via GitHub Actions.

```
android/app/build.gradle   ← version, dependencies
.github/workflows/          ← CI: build on branch push, release on main push
```

Push to a `native-**` branch to build without publishing. Merge to `main` to publish a new GitHub Release.

## License

[MIT](LICENSE)
