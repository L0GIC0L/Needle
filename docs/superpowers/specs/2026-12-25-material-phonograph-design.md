# Needle: design

The app was called Material Phonograph until its first release.

A fun Material You app that shows what Edison's voice recorder, the phonograph, could do, and tells its whole
history. It takes its look from Classy Calc and Material Radar: expressive shapes, tonal stacks, springs, and
settings that change all of it.

The request was to build it without further questions, so this file records the decisions.

## Reading of the request

- "Edison voice recorder" is the phonograph and the recorders that Edison's companies made from it, 1877 to 1929,
  with the office machine that lived on.
- Corrected by the owner with a photo: the voice recorder they mean is the **Edison Voicewriter** with its red disc (V.P.,
  1953). It is now the machine the app opens on and the first one offered; the others are its history. Its L and C tabs
  and its index slip work.
- "App" is an Android app with the stack of the two reference apps: Kotlin, Jetpack Compose, Material 3 Expressive.

## Approaches

1. **A working phonograph with the history around it** (chosen). You record your voice and hear it on tinfoil, wax,
   celluloid or disc. The capabilities are shown by using them.
2. A museum of pages with archive recordings. Simpler, but nothing to do in it, and it needs a network and other
   people's files.
3. Mock-ups only. "App design" could mean that, but both references are working apps.

## Rules

- No network, account, ads or tracking. The app does not ask for the internet permission, so a voice cannot leave the
  phone unless its owner shares it.
- The microphone is asked for at the first tap on Record and used only while recording.
- Everything works without a microphone too: four tunes, made by the app, are on the shelf from the start.
- Every date in the history names its source. Where sources disagree, the text says so or stays vague.
- The sound of each medium is a model made by ear, and the app says so.

## Structure

One module, `com.l0gic0l.phonograph`:

- `core`: plain Kotlin. The media, the stylus that turns a groove into sound, the tunes, WAV files.
- `data`: the shelf on disk, preferences, the words of the history and of Edison's ten ideas.
- `audio`: microphone and loudspeaker, behind interfaces so that tests can stand in for them.
- `ui`: theme, motion and expressive parts from the reference apps, and the five screens.

### Sound

A recording is kept clean, as 16-bit mono at 22,050 Hz. The medium is applied while playing, one block at a time, so
one recording can move from tinfoil to disc in the middle of a word, be turned backwards, or be cranked by hand.
Noise and scratches are computed from the place in the groove: they come round with each turn and run backwards too.

## Screens

- **Phonograph**: the machine, its groove, record, play, backwards, speed, the eight media, and wear.
- **History**: a timeline from 1877 to today, by chapter; each entry opens and leads to the machine of its time.
- **Ideas**: the ten uses Edison foresaw in 1878, what became of each, and a button to try it.
- **Shelf**: the recordings: play, rename, share as heard, delete with undo.
- **Settings**: look, motion, sound, sources.

Under 600 dp there is a bar along the bottom; from 600 dp a rail and two columns; in tabletop posture the machine stands
above the hinge and the controls lie below it.
