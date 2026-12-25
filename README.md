# Material Phonograph

Edison's voice recorder in Material You, for Android. Record your voice, and hear it on tinfoil, wax, celluloid and disc,
as it would have sounded from 1877 to 1926. Then read how it all happened. Written in Kotlin with Jetpack Compose and
Material 3 Expressive, in the look of [Classy Calc](https://github.com/L0GIC0L/Classy_Calc) and
[Material Radar](https://github.com/L0GIC0L/material-radar).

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
| **Recorder** | Four kinds of drawn machine and seven media. Record, play, play backwards, change the speed. Draw circles on the machine to turn the drum by hand. Change the medium while it plays and hear the same words a few decades later. |
| **Wear** | Every play wears the recording: foil lasts a few plays, celluloid hundreds. "Cut afresh" makes it new. |
| **History** | 26 moments from the summer of 1877 to 2015, by chapter. Each names its source and most lead to the machine of the time. |
| **Ideas** | The ten uses Edison foresaw in 1878, what became of each, and a line to say to try it. |
| **Shelf** | Every recording: rename, delete with undo, share as a WAV file with the sound of its medium. Three tunes are there from the start, so nothing needs a microphone. |
| **Settings** | Wallpaper colors or an accent of your own, palette, contrast, corners, shapes, motion, background, and how much hiss you want. |

It lays itself out for phones, phones on their side, foldables and tablets, and stands like a laptop on a half-folded phone.

There is no internet permission, so recordings cannot leave the phone unless you share them.

The sound of each medium is a model made by ear, not a measurement. So are the number of plays until something is worn out
and the time each one records here; what is known of the real ones stands beside them.

## Building

It needs JDK 21 and the Android SDK 37.

```
./gradlew assembleRelease -PdebugSigned     # an APK that installs straight away
./gradlew testDebugUnitTest -Proborazzi.test.record=true     # tests; pictures go to app/src/test/screenshots
```

Every pull request builds an APK (artifact `material-phonograph-apk` of the workflow **Build APK**), and **Emulator QA**
drives it on an emulator. These APKs are signed with a debug key that differs from machine to machine, so uninstall one
before you install another. That also deletes the recordings in it.

## How it works

- `core/Stylus`: the needle. It reads a clean recording at any speed and either way, and adds the medium: the band of tones
  a horn lets through, distortion, wow, flutter, hiss and scratches. Noise is computed from the place in the groove, so
  it comes round with every turn.
- `core/Medium`: the seven media with their facts and their sound. `core/Tunes`: the tunes.
- `data/History`, `data/Ideas`: the words. `data/Shelf`: the recordings on disk.
- `audio`: microphone and loudspeaker. `ui/PhonographModel`: what is going on.
- `ui/studio/MachineDrawing`: the machines, drawn from the theme's colors.

The decisions behind it are in [the design](docs/superpowers/specs/2026-12-25-material-phonograph-design.md).

## License

MIT
