<p align="center">
  <img src="docs/assets/bamboo-logo.svg" width="180" height="360" alt="Bamboo logo: a black bamboo grove inside a rectangular frame">
</p>

<h1 align="center">Bamboo</h1>

<p align="center">
  <a href="https://github.com/AlexanderDev2004/bamboo/actions/workflows/ci.yml">
    <img src="https://github.com/AlexanderDev2004/bamboo/actions/workflows/ci.yml/badge.svg" alt="CI/CD status">
  </a>
</p>

<p align="center">Bamboo is an offline Chinese page reader for Android. Photograph a page, tap a word, and read its entry. Words can become active-recall cards that return on a spaced schedule. Recognition, dictionary lookup, notes, and review scheduling all run on the phone.</p>

![Bamboo home screen](docs/screens/home.png)

## What it does

- Scans Chinese text with the camera or a photo from the gallery.
- Runs PP-OCRv5 mobile detection and recognition locally on ONNX Runtime.
- Turns recognized lines into tappable words with longest-match segmentation against CC-CEDICT.
- Shows pinyin, English senses, measure words, and a character breakdown for each entry.
- Searches the local dictionary by hanzi, pinyin, or English using SQLite FTS4.
- Includes a searchable reference to all 214 Kangxi radicals, with each simplified radical form, its Mandarin pinyin, and a concise English meaning.
- Saves a note for each word in DataStore.
- Reads words with the installed offline Japanese voice.
- Adds words to a local active-recall deck. The front shows only the word; revealing shows pinyin, senses, and your note, then four grades schedule the next review.
- Exports the review deck as an Anki `.apkg` package from the Review screen, carrying due dates, intervals, ease, reps, and lapses.
- Exposes a screen lens through Android's Assist API.
- Adds an optional floating read button over other apps. Tap it to capture the current screen and send it through the same local OCR pipeline.
- Keeps scans, notes, review cards, and the dictionary index on the device. The app requests the camera permission and no network permission.
- Reopens any of the 20 most recent pages from History, with per-page deletion, text search, and filters for camera, photos, and screen lens.

| Reader | Word entry |
| --- | --- |
| ![Reader screen](docs/screens/reader.png) | ![Word entry screen](docs/screens/word.png) |

| Review front | Review answer |
| --- | --- |
| ![Review card before revealing the answer](docs/screens/review.png) | ![Review card with the answer and rating buttons](docs/screens/review-answer.png) |

![Anki export dialog](docs/screens/anki-export.png)

| Browse | Settings |
| --- | --- |
| ![Browse screen](docs/screens/browse.png) | ![Settings screen](docs/screens/settings.png) |

![Radicals screen](docs/screens/radicals.png)

![History screen](docs/screens/history.png)

## Tech stack

| Area | Choice |
| --- | --- |
| Language and UI | Kotlin 2.4.10, Jetpack Compose, Material 3 Expressive `1.5.0-rc01` |
| State and navigation | ViewModel + StateFlow, Navigation Compose type-safe routes |
| Persistence | DataStore Preferences, bundled SQLite through `androidx.sqlite` |
| Review scheduling | In-app SM-2-inspired scheduler, four recall grades, due queue in DataStore |
| Anki export | Schema-11 `.apkg` with a Bamboo deck, note type, and scheduling columns, written through the Storage Access Framework |
| Screen overlay | Opt-in `AccessibilityService` floating button using `TYPE_ACCESSIBILITY_OVERLAY` and `takeScreenshot` |
| Dictionary search | FTS4 with `unicode61`, an indexed headword table, and pinyin search forms |
| Radical reference | 214 Kangxi entries with local search across character, pinyin, and English; Unicode Unihan 18.0.0 readings and glosses |
| OCR | PP-OCRv5 mobile detection and recognition on ONNX Runtime 1.32.0, in pure-JVM `:ocr` |
| Text recognition models | `ppocrv5-mobile-det.onnx` (4.6 MB), `ppocrv5-mobile-rec.onnx` (16 MB) |
| Segmentation | Kuromoji 0.9.0 with IPADIC, plus dictionary longest-match for Chinese |
| Speech | Android TextToSpeech with an installed offline Japanese voice |
| Camera | CameraX 1.7.0, plus the Android photo picker |
| Build | Gradle 9.9.1, Android Gradle Plugin 9.5.1, compileSdk 37.1, minSdk 26 |

The public `:dictionary` API is independent of Android. The app injects Android's bundled `SQLiteDriver`; host tests inject the JVM driver. This keeps the database code testable on the JVM without packaging desktop SQLite natives into the APK. The `:anki` module follows the same pattern for package generation.

## Modules

```
:app          Compose UI, camera, Assist and floating-lens integration, TTS, DataStore, review scheduler, navigation
:anki         Android-free Anki package builder using an injected SQLite driver
:ocr          Android-free PP-OCRv5 engine built on ONNX Runtime
:dictionary   CC-CEDICT parser, pinyin formatting, FTS4 search, injected SQLite driver
```

## Build

You need JDK 21, Android SDK Platform 37.1, Build-Tools 37.0.0, and the Gradle wrapper included in the repository.

```bash
sdkmanager "platforms;android-37.1" "build-tools;37.0.0" "platform-tools"
./gradlew :app:assembleDebug
```

The build produces ABI-split debug APKs:

```
app/build/outputs/apk/debug/app-arm64-v8a-debug.apk
app/build/outputs/apk/debug/app-armeabi-v7a-debug.apk
app/build/outputs/apk/debug/app-x86_64-debug.apk
```

### CI/CD

Every push to `main` and every pull request runs unit tests, Compose screenshot validation, and a debug build. Pushing a `v*` tag runs the same checks and publishes the three ABI APKs plus `bamboo-apks-sha256.txt` as a [GitHub prerelease](https://github.com/AlexanderDev2004/bamboo/releases). The release artifacts are debug-signed; production signing is not configured.

`gradle.properties` limits Gradle to one worker and a conservative heap because this project was assembled in a memory-constrained sandbox. Raise `org.gradle.jvmargs` on a workstation for a faster full build. Screenshot rendering uses a separate 900 MB test JVM; on a 2 GB machine lower the Gradle daemon heap before running the validation task.

## How it works

### First launch

The 3.9 MB gzip of CC-CEDICT is bundled in `app/src/main/assets/dictionary/cedict.txt.gz.bin`. On first launch, Bamboo imports 125,571 entries into a local SQLite database and builds:

- an `entries` table with simplified, traditional, pinyin, senses, and classifiers;
- indexed simplified and traditional headwords for exact lookup;
- an FTS4 table containing spaced hanzi, pinyin with and without spaces, and English definitions.

The import took about 4.5 seconds on the development host and produces 198,918 headwords. The home screen shows the progress while the index is built.

### OCR

`:ocr` converts the photo to an Android-independent RGB pixel buffer. Detection runs at a maximum side of 960 pixels, aligned to a multiple of 32. The probability map is thresholded, connected components become boxes, and each box is expanded with the DB unclip rule before cropping. Recognition resizes each crop to 48 pixels high and decodes the model's CTC output into the PP-OCRv5 character table. The engine also handles blank pages and low-confidence regions.

The bundled end-to-end test renders three Chinese lines and asserts that all three are recognized.

### Words and search

Chinese text is segmented by trying the longest dictionary word at each position. Lines containing kana go through Kuromoji's IPADIC tokenizer so Japanese text keeps its natural boundaries. The word screen asks Kuromoji for a Japanese katakana reading when IPADIC recognizes the whole word as one unit. Most Chinese compounds do not have such a reading, so the screen shows only pinyin and the speech button reads the headword with the installed Japanese voice.

Search queries are routed by script:

- Hanzi becomes an FTS4 phrase over spaced characters, so a single character finds every word containing it and a longer query keeps character adjacency.
- Pinyin is normalized (tones, `ü`, and tone numbers are normalized) and matched against spaced and compact pinyin forms.
- English searches the definition text, dropping common stop words.

Exact headword matches rank above prefixes, pinyin matches, and definition matches.

### Radicals

The **Radicals** tab opens a 214-row Kangxi reference. Each row shows the simplified radical form, its Mandarin pinyin, and a concise English meaning. Search normalizes tone marks and punctuation, so 水, shui, shuǐ, and water all find radical 85.

The table is compiled into the app from Unicode Unihan 18.0.0 data. It does not call a lookup service or load a web page.

## Review deck

Open any entry and tap **Add to review**. The card stores the word, pinyin, and its first definitions, plus a link to your live note. Reviewing is deliberately active: the front shows only the hanzi. **Show answer** reveals pinyin, senses, and your note; then **Again**, **Hard**, **Good**, or **Easy** schedules the next appearance.

The scheduler is a small SM-2-inspired model:

- Again retries in 10 minutes and counts a lapse.
- Hard starts at 12 hours for a new card, then grows an existing interval by 1.2×.
- Good starts at 1 day, then 3 days, then multiplies by the ease factor (2.5 initially).
- Easy starts at 4 days, then 7 days, then multiplies by the ease factor and 1.3×.
- Ease stays between 1.3 and 2.8; intervals cap at one year.

Only due cards enter the session. The deck and schedules live in a separate app-private DataStore. Clearing local data removes the deck along with notes and scans.

### Anki export

The Review screen has an **Export to Anki** action. It opens Android's document picker, so the app needs no storage permission, and writes a real `.apkg` named `bamboo-review-YYYY-MM-DD.apkg`.

The package is a legacy Anki schema-11 ZIP containing `collection.anki2` and an empty media manifest. It includes:

- a deck named **Bamboo** and a note type named **Bamboo Basic**;
- the word on the front and pinyin, traditional form, numbered senses, and your note on the back;
- Anki scheduling fields: new/review/learning state, due days or timestamps, interval, ease factor, reps, lapses, and learning steps.

Import it in Anki with **File → Import**, choose the package, and **turn on Import scheduling** before confirming. Anki otherwise resets every card to new. The package's cards map as follows:

- Never-reviewed Bamboo cards become new Anki cards.
- Reviewed cards with at least a one-day interval become review cards with their due day, interval, and ease.
- Cards in a sub-day step, including an Again relearning step, become learning/relearning cards due at their exact timestamp.

The export includes the full deck, not only due cards. Re-importing uses Anki's normal duplicate handling and stable note GUIDs. TTS audio is not embedded.

## Screen lens and floating lens

Bamboo implements two ways to scan another app:

1. **Assist API.** A `VoiceInteractionService` and `VoiceInteractionSessionService` receive a screenshot through `onHandleScreenshot` or the view hierarchy. Select Bamboo as the digital assistant, then invoke it on a screen. A screenshot is copied to the app cache and passed to the same OCR pipeline; a text-only structure is saved as a text scan.
2. **Floating lens.** An opt-in `AccessibilityService` draws a small circular read button with `TYPE_ACCESSIBILITY_OVERLAY`. Tap it and the service calls `takeScreenshot`, runs OCR, saves the page as a screen-lens scan, and opens the reader. The button can be dragged; it hides while Bamboo itself is in front. Enable it under **Settings → Screen lens → Floating lens**, then turn on Bamboo in Android accessibility settings.

The floating lens requires Android 11 or newer and accessibility access. It does not use `SYSTEM_ALERT_WINDOW` and does not retrieve window content (`canRetrieveWindowContent=false`). It receives window-change events only to hide the button inside Bamboo, and it captures the display only after a tap. A window with `FLAG_SECURE` still blocks screenshots.

Some devices and OEM assistants do not pass screenshots to third-party assistants, and a few expose little or no view text. In that case the camera, photo picker, or floating lens remain the fallback.

## Privacy

- The merged manifest contains no network, storage, or overlay permission. The only runtime permission is the camera. It removes `INTERNET` and `ACCESS_NETWORK_STATE` that transitive libraries declare. The accessibility service is bound by the system and adds no storage, overlay, or network permission.
- `android:allowBackup` is false, so scans, notes, and review cards are not included in cloud backups.
- The dictionary, OCR models, and character table are bundled assets, and the radical reference is compiled into the app.
- TTS selects a Japanese voice whose `isNetworkConnectionRequired` flag is false. The app never opens a network connection.
- Notes and scan metadata live in app-private DataStore files. Scan images, the review deck, and review schedules live in app-private storage.
- Anki export writes only to the document the user chooses in Android's file picker. It requests no storage permission and sends nothing over a network.
- The floating lens reads window-change events only to hide its button inside Bamboo. It does not retrieve window content and captures the display only after a tap.

## Verification

The repository was checked with:

```bash
./gradlew :anki:test
./gradlew :ocr:test
./gradlew :dictionary:test
./gradlew :app:testDebugUnitTest
./gradlew :app:validateDebugScreenshotTest
./gradlew :app:assembleDebug
```

Results:

- OCR tests pass, including an end-to-end rendered page with `春眠不觉晓`, `处处闻啼鸟`, and `你好，世界`.
- Dictionary tests pass against bundled SQLite: import, exact lookup, traditional lookup, pinyin search, English search, classifiers, and reopening a database.
- A temporary full-data import check measured 4.3 to 4.8 seconds, 125,571 entries, and 198,918 headwords.
- Segmenter tests pass for longest-match Chinese, punctuation, Kuromoji tokenization, and Japanese readings that IPADIC actually knows.
- Review scheduler tests cover new-card intervals, Good progression, Hard and Easy pacing, Again lapses, ease bounds, and the one-year cap.
- Radical tests check all 214 entries, their Kangxi order, and search by hanzi, toned and untoned pinyin, English, case, and punctuation.
- Anki package tests open the generated `collection.anki2`, verify the deck, note type, fields, and tags, and check new, review, and relearning card rows. A generated package was also imported into a fresh Anki 26.11 collection with scheduling enabled; the review card retained its 10-day due offset and ease, and the relearning card retained its timestamp and lapse.
- Twenty-one Compose previews render and validate in the screenshot test engine, including history, search results, no matches, its empty state, a filtered history state, a filter with no matching pages, the radical table, its search and no-match states, the review front, the revealed answer in light and dark, the caught-up state, and the Anki export dialog.
- The debug APK builds for `arm64-v8a`, `armeabi-v7a`, and `x86_64`. Inspection confirmed `FTS4` is present in the bundled SQLite native library and that no network permission is merged into the manifest.

The shared sandbox has no emulator or KVM, so camera capture, the Assist lens, the floating accessibility lens, and device TTS were compiled and inspected but not exercised on a running device. The renders above are layoutlib preview renders, not physical-device screenshots. The floating lens in particular depends on Android's accessibility and screenshot APIs, so it needs a real-device check.

## Limitations

- OCR is tuned for sharp, horizontal printed text. Handwriting, heavy perspective, and very low light are not supported well.
- Vertical text and page curvature are not corrected. Detection boxes are axis-aligned.
- The dictionary is a bundled CC-CEDICT snapshot. There is no user dictionary import yet. Review cards use these Chinese entries; Japanese OCR text has no bundled Japanese definitions or deinflection.
- The review deck is local to Bamboo. Anki export produces a schema-11 `.apkg` with schedules, but Anki will discard those schedules unless **Import scheduling** is enabled in its import dialog. TTS audio is not embedded.
- The floating lens needs Android 11 or newer, accessibility access, and a window that permits screenshots. It cannot read `FLAG_SECURE` apps.
- The Japanese voice pronounces Japanese. Chinese compounds without a single-token IPADIC reading are spoken from their written form.
- The Radicals screen lists the 214 Kangxi components and their common meanings; it does not decompose every dictionary character into radicals.
- The debug APK is large because it contains both OCR models, the Kuromoji IPADIC dictionary, and ONNX Runtime. A release build or an Android App Bundle is the right distribution format.

## Credits and licenses

- CC-CEDICT contributors. Dictionary data is licensed under CC BY-SA 4.0. The bundled notice is at `app/src/main/assets/licenses/CC-CEDICT.txt`.
- Unicode, Inc. Kangxi radical names and Unihan readings for the radical reference, Unicode License V3. Notices are at `app/src/main/assets/licenses/KANGXI-RADICALS.txt` and `app/src/main/assets/licenses/UNICODE.txt`.
- PaddleOCR PP-OCRv5, Apache License 2.0. Model notice at `app/src/main/assets/licenses/PP-OCRv5.txt`.
- Kuromoji 0.9.0 and IPADIC, Apache License 2.0 and the IPADIC license.
- ONNX Runtime, MIT License.
- AndroidX, Jetpack Compose, and Material Icons, Apache License 2.0.
