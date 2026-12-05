# CLAUDE.md — LG Remote

Native Android app (Kotlin + Jetpack Compose) by Bensal that controls an LG webOS TV over Wi-Fi using the LG webOS control protocol. Public repo. Write docs and changelog for users, not about development history.

## Repo layout

```
/
├── android/app/src/main/java/com/bensalk/lgremote/
│   ├── tv/        ← TV protocol: TvConnection (sockets, pairing), TvManager (state + commands),
│   │                Handshake (pairing manifest), TvDiscovery (SSDP), WakeOnLan, Http
│   ├── data/      ← Prefs: saved TVs, client keys, settings
│   ├── extras/    ← notification remote, home-screen widget, their broadcast receiver
│   └── ui/        ← MainActivity, AppRoot, screens/ (Remote, Touchpad, Apps, Channels,
│                    Keyboard, Connect, Settings), components/, theme/
├── android/app/build.gradle  ← version + dependencies
├── .github/workflows/        ← CI build, signing and GitHub Release
├── CHANGELOG.md, LICENSE
└── README.md
```

## Build and release

- The APK is built by GitHub Actions (`gradle assembleRelease`, Gradle 8.9, AGP 8.5.2, Kotlin 2.0.21). There is no local Android SDK in Claude sessions, so CI is the compiler. Pushes to `native-**` branches build without releasing. Pushes to `main` publish a GitHub Release `v<versionName>` with `LG-Remote-v<versionName>.apk` and that version's CHANGELOG section as notes.
- Signing: secrets `KEYSTORE_BASE64` (base64 of the keystore) and `KEYSTORE_PASSWORD`. Optional `KEY_ALIAS` and `KEY_PASSWORD`; otherwise the alias is read from the keystore and the key password is assumed to equal the store password. **Never create or replace the signing key**: updates would no longer install over the existing app.
- **On every user-visible change bump `versionCode` and `versionName`** in `android/app/build.gradle` and add an entry at the top of `CHANGELOG.md`.
- Commit identity: `343577983+Bensalk@users.noreply.github.com`. Never a personal email.
- `main` is protected (no force push, no deletion). Private vulnerability reporting is on.

## App facts

- Package: `com.bensalk.lgremote`, minSdk 24, targetSdk 34
- Current version: 2.0 (versionCode 3)
- Connects to `wss://TV:3001` first (newer firmware), then falls back to `ws://TV:3000`. The TV's certificate is self-signed, so `tv/Http.kt` trusts it for TV traffic only.
- Pairing manifest and signature match the aiowebostv library. Newer firmware rejects the signed manifest, so it retries unsigned.
- Buttons, pointer moves, clicks and scrolling go over the separate pointer socket from `getPointerInputSocket`.

## Working style

- Bensal installs the APK from the GitHub Release on his phone.
- Suggest changes and wait for his approval before implementing.
- Keep explanations short and non-technical.
- Start every reply with a `Model:` line (Sonnet for routine/support, Opus for hard coding or design decisions) and a one-line reason; Bensal can't judge difficulty himself.
