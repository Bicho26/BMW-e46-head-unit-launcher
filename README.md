# BMW E46 head unit launcher

A home screen for Chinese Android head units in a BMW E46. It is dark and simple, with orange accents matched to the instrument cluster.

![Home](docs/screens/home.png)

| Phone | Spotify | Drive | Apps |
|---|---|---|---|
| ![Phone](docs/screens/phone.png) | ![Spotify](docs/screens/spotify.png) | ![Drive](docs/screens/drive.png) | ![Apps](docs/screens/apps.png) |

It is a normal Android app. It does not change the head unit's firmware.

**Status: 0.6.** Tested in a simulated Android 9, not yet on a real head unit.

## What it does

- Spotify: song, cover, progress, playback buttons and four playlist buttons
- Phone: recent calls, contacts and a dial pad, with answer and hang up
- GPS speedometer and trip computer
- Warmer, dimmer night colours at sunset
- Shortcuts to Android Auto, Waze through Android Auto (the Maps button), YouTube, files and sound
- Opens by itself when the car starts, with your own start-up picture (Settings > Start-up picture)
- Hides the factory apps you don't use

## Head unit

Made for the Jancar UJC201 (Autochips AC8257, Android 9, 1280×720). The unit may claim a newer Android version. The app needs Android 8 or later.

## Install

1. Copy `release/e46-home-0.6.apk` to a USB stick and open it in the unit's file manager.
2. Open E46 and allow location.
3. Install Spotify and log in, then in E46 open Spotify > Allow access and turn on E46.
4. Connect your phone by Bluetooth, open Phone and allow calls and contacts. Your phone may ask to share them.
5. Press the home button, choose E46 and then Always, so it opens every time the car starts.

To add a playlist, open it in Spotify on the unit, then tap Share > More > E46.
To go back, choose the old home screen in Settings > Choose home screen, or uninstall E46.

## Build

On Ubuntu 24.04, with Java 21 and Gradle 8 (Gradle is only for the tests):

```
sudo apt install aapt apksigner zipalign dalvik-exchange curl unzip
./setup.sh
./build.sh
./test.sh
```

Updates only install over an app signed with the same key. Keep `signing.p12` and its password out of this repository.

The code is plain Java without lambdas, because the build uses `dalvik-exchange`. Keep `targetSdkVersion` at 27 or lower: Android 9 blocks the hands-free calls for newer targets.

## Files

| Path | What it is |
|---|---|
| `app/` | The launcher |
| `tests/` | Screen and logic tests |
| `preview/index.html` | The first design mock-up (the old look), open it in a browser |
| `release/` | The app, ready to install |

## Next

- [ ] Try it on the real unit
- [ ] Dim the whole screen with the headlights
- [ ] Steering wheel buttons, engine speed and temperatures through the I/K-bus
- [ ] Reverse camera

## Credits

- Hardware details from [LibreHU](https://github.com/LibreHU). No LibreHU code is used.
- Font: Figtree, under the SIL Open Font License (`app/assets/Figtree-OFL.txt`).
- Icons: Material Symbols by Google, under the Apache License 2.0.

Not made or endorsed by BMW, Jancar or Spotify.
