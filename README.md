# Needle

The Edison Voicewriter of 1953 and everything that led up to it, in Material You, for Android. Record your voice on its red
disc, then hear it on tinfoil, wax, celluloid and Diamond Disc, as it would have sounded since 1877. Then read how it all happened. Written in Kotlin with Jetpack Compose and
Material 3 Expressive, in the look of [Classy Calc](https://github.com/L0GIC0L/Classy_Calc) and
[Squall](https://github.com/L0GIC0L/material-radar).

<p align="center">
  <img src="docs/pictures/studio_voicewriter.webp" width="24%" alt="The Edison Voicewriter with its red disc, index slip and L and C tabs">
  <img src="docs/pictures/studio_voicewriter_slip.webp" width="24%" alt="The index slip with marks for the typist, in the dark theme">
</p>
<p align="center">
  <img src="docs/pictures/studio_tinfoil.webp" width="24%" alt="The tinfoil phonograph of 1877 with its crank, and the groove below it">
  <img src="docs/pictures/studio_wax_recording.webp" width="24%" alt="Recording onto brown wax through a red horn">
  <img src="docs/pictures/studio_disc_playing.webp" width="24%" alt="A Diamond Disc of 1912 playing">
  <img src="docs/pictures/studio_blue_dark.webp" width="24%" alt="A Blue Amberol cylinder on an Amberola in the dark theme">
</p>
<p align="center">
  <img src="docs/pictures/history.webp" width="24%" alt="The history as a timeline along a groove">
  <img src="docs/pictures/ideas.webp" width="24%" alt="The ten uses Edison foresaw in 1878">
  <img src="docs/pictures/shelf.webp" width="24%" alt="The shelf of recordings">
</p>
<p align="center">
  <img src="docs/pictures/wide_fold.webp" width="49%" alt="An unfolded phone with the machine on the left and the controls on the right">
  <img src="docs/pictures/wide_tabletop.webp" width="49%" alt="A half-folded phone with the machine above the hinge">
</p>

## What it does

| | |
| --- | --- |
| **Recorder** | Six drawn machines and eight media, the Voicewriter first. Record, play, play backwards, change the speed. Draw circles on the machine to turn the drum by hand, and hold a button to hear the recording without its medium. Change the medium while it plays and hear the same words a few decades later. |
| **Your own sounds** | Add music, a voice message or the sound of a video from the phone, or share one to Needle, and hear it on any medium. |
| **Index slip** | The Voicewriter's two tabs work: L marks where a letter ends, C what the typist has to correct. A tap on a mark goes there. |
| **Wear** | Every play wears the recording: foil lasts a few plays, celluloid hundreds. "Cut afresh" makes it new. |
| **Shaving** | Brown wax and the Ediphone's cylinders can be shaved smooth and recorded on again, as in the office. The cylinder gets a little thinner each time, up to ten times. |
| **History** | 29 moments from the summer of 1877 to 2015, by chapter. Each names its source and most lead to the machine of the time. |
| **Ideas** | The ten uses Edison foresaw in 1878, what became of each, and a line to say to try it. |
| **Shelf** | Every recording: rename, trim and delete with undo, share as a WAV file with the sound of its medium, or of all eight in a row, or as a video of the machine at work. Back up all of it into one file, and bring it back on another phone. A quick tile, a widget and a shortcut on the icon open the app recording. Four tunes are there from the start, so nothing needs a microphone. |
| **Settings** | Wallpaper colors or an accent of your own, palette, contrast, corners, shapes, motion, background, and how much hiss you want. |

It lays itself out for phones, phones on their side, foldables and tablets, and stands like a laptop on a half-folded phone.

There is no internet permission, so recordings cannot leave the phone unless you share them.

The sound of each medium is a model made by ear, not a measurement. So are the number of plays until something is worn out
and the time each one records here; what is known of the real ones stands beside them.

What comes next is in the [roadmap](ROADMAP.md).

## Building

It needs JDK 21 and the Android SDK 37.

```
./gradlew assembleRelease -PdebugSigned     # an APK that installs straight away
./gradlew testDebugUnitTest -Proborazzi.test.record=true     # tests; pictures go to app/src/test/screenshots
```

Every pull request builds an APK (artifact `needle-apk` of the workflow **Build APK**), and **Emulator QA**
drives it on an emulator. These APKs are signed with a debug key that differs from machine to machine, so uninstall one
before you install another. That also deletes the recordings in it.

## Releasing

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Write what is new to `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Merge into `main`. The workflow **Release** tests, builds, signs and publishes the version, and tags it `vX.Y.Z`.
   Changes that leave the version alone release nothing.

The secret `RELEASE_KEY` holds the signing key in Base64, as in Classy Calc and Squall. Without it, or with another
key than that of the latest release, nothing is published.

## How it works

- `core/Stylus`: the needle. It reads a clean recording at any speed and either way, and adds the medium: the band of tones
  a horn lets through, distortion, wow, flutter, hiss and scratches. Noise is computed from the place in the groove, so
  it comes round with every turn.
- `core/Medium`: the eight media with their facts and their sound. `core/Tunes`: the tunes.
- `data/History`, `data/Ideas`: the words. `data/Shelf`: the recordings on disk.
- `audio`: microphone, loudspeaker, and sounds from other files. `ui/PhonographModel`: what is going on.
- `ui/studio/MachineDrawing`: the machines, drawn from the theme's colors.

The decisions behind it are in [the design](docs/superpowers/specs/2026-12-25-material-phonograph-design.md).

## License

MIT
