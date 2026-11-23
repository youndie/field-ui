# field-ui

A Compose Multiplatform UI kit in which every control is a shape on one continuous field: a press
squashes its contour and sends a wave through the medium to its neighbours, a selected block lights
what surrounds it through a slowly breathing cloud mask, and cards grow together into one panel and
tear apart with a narrowing neck. Material 3's inventory, redrawn, with no Material dependency.

<p>
  <img src="field-core/src/desktopTest/snapshots/design/Screen_S2List_Dark.png" width="260" alt="The list screen in the dark theme: a selected device card lights the field around it">
  &nbsp;
  <img src="field-core/src/desktopTest/snapshots/design/Screen_S1Settings_Light.png" width="260" alt="The settings screen in the light theme">
</p>

*Both pictures are the kit's own screenshot goldens, so they show what the code at this commit draws.
They are the design's screens, whose words are Russian; the kit and its sample speak English.*

**[Try it in the browser →](https://youndie.github.io/field-ui/)** Every component, both themes, three
accents, reduced motion and the breathing light, in one page.

## What is in it

| Group | Components |
|---|---|
| Actions | `FieldButton`, `FieldIconButton`, `FieldToggleButton`, `FieldIconToggleButton`, `FieldButtonGroup`, `FieldSegmented`, `FieldSplitButton`, `FieldFab`, `FieldExtendedFab`, `FieldFabMenu`, `FieldFabSheet` |
| Selection and input | `FieldCheckbox`, `FieldTriStateCheckbox`, `FieldCheckboxRow`, `FieldRadio`, `FieldRadioRow`, `FieldSwitch`, `FieldSwitchRow`, `FieldSlider`, `FieldRangeSlider`, `FieldChip`, `FieldChipRow`, `FieldAssistChip`, `FieldFilterChip`, `FieldInputChip`, `FieldSuggestionChip`, `FieldTextField`, `FieldComboField`, `FieldSearchBar`, `FieldDatePicker`, `FieldDateRangePicker`, `FieldTimePicker` |
| Containment | `FieldCard`, `FieldCardPanel`, `FieldList` (rows that swipe away or open on their actions), `FieldCarousel`, `FieldDivider`, `FieldSectionHeader`, `FieldVerticalScrollbar` |
| Navigation | `FieldTopAppBar`, `FieldBottomAppBar`, `FieldToolbar`, `FieldTabs`, `FieldNavigationBar`, `FieldNavigationRail`, `FieldNavigationDrawer`, `FieldModalNavigationDrawer`, `FieldMenu`, `FieldMenuItem` |
| Communication | `FieldBadge`, `FieldBadgedBox`, `FieldLinearProgress`, `FieldCircularProgress`, `FieldLoadingIndicator`, `FieldSnackbar`, `FieldSnackbarHost`, `FieldPlainTooltip`, `FieldRichTooltip`, `FieldTooltipBox`, `FieldPullToRefresh` |
| Overlays | `FieldDialog`, `FieldBottomSheet`, `FieldSheetItem`, `FieldSideSheet`, `FieldModalSideSheet` |
| The field | `FieldTheme`, `FieldHost` (the medium, the light and the clock of one screen), `FieldIcon` |

## Using it

```kotlin
repositories {
    maven("https://reposilite.kotlin.website/snapshots") {
        mavenContent { includeGroupAndSubgroups("io.github.youndie") }
    }
}

dependencies {
    implementation("io.github.youndie:field-core:0.1.0.<build>")
}
```

Every push to `main` publishes `<head>.<build>`, where the head names the next release; the latest
build is the last `<version>` in
[maven-metadata.xml](https://reposilite.kotlin.website/snapshots/io/github/youndie/field-core/maven-metadata.xml).
There is no release yet. The desktop target needs Java 25.

```kotlin
FieldTheme {
    FieldHost(Modifier.fillMaxSize()) {
        FieldButton("Connect", onClick = {})
    }
}
```

`FieldHost` is the field itself: one per screen, around everything that should share its medium and
its light. A press in it moves its neighbours; a control outside any host draws still: no waves, no light.

### The theme's switches

| Parameter | Default | What it does |
|---|---|---|
| `mode` | `FieldMode.Dark` | `Dark` or `Light` |
| `accent` | `FieldAccent.Cyan` | `Cyan`, `Violet`, `Amber`, or your own from `FieldAccent.of(hue, chroma)`, its lightness fitted to each theme's ground: the light, the selection and the focus |
| `reducedMotion` | the platform's setting (`false` on the desktop JVM) | the medium sends no waves, the light's mask stands still, a morph is a short cross-fade and containers part without a neck |
| `breathe` | `true` | whether the light's cloud mask breathes while a source is on screen |
| `strings` | English | every word the kit says itself: accessibility labels, the date picker's names and formats |

## Platforms

Targets: desktop (JVM), Android, iOS (arm64 and the arm64 simulator) and wasm in the browser. The
frame cost was measured on each with a known cost planted as a control in every run
([B-05](docs/backlog/B-05-frame-cost.md), [B-57](docs/backlog/B-57-device-pass.md)).

| Where | Run it | How it runs |
|---|---|---|
| Desktop | `./gradlew :sample:run` | a wave costs at most 1.9 ms of work a frame, breathing 0.45 ms |
| Android | `scripts/device-bench.sh install`, then `scripts/device-bench.sh kit` (a thin host, no app of its own) | on a Pixel 6a a tap, a drag and a wave hold 60 frames a second under 6.5 ms at p95, and a breath costs the main thread 3.7 ms, its tick filled off it ([B-88](docs/backlog/B-88-breath-tick-off-the-main-thread.md)); a page of the kit at rest stays at 5 ms, over the 4 ms threshold |
| Browser | [the site](https://youndie.github.io/field-ui/), or `./gradlew :sample:wasmJsBrowserDistribution` and serve its output | in Chrome on a Mac a tap, a drag and a finger scrolling a page of the kit hold 60 frames a second, and the scroll 58 in a Pixel 6a's Chrome ([B-111](docs/backlog/B-111-browser-frame-cost.md)); a breath's frame is 5 ms on the Mac and 7.5 on the phone, as the browser gives the page no second thread to fill it on |
| iOS | `scripts/ios-sample-app.sh install`, then `scripts/ios-sample-app.sh kit` (the simulator; no Xcode project) | measured on the simulator only, a Mac's numbers, not a phone's |

## How it is kept honest

The design is a claude.ai Design canvas with an executable event engine, frozen in
[`reference/design-system/`](reference/README.md).

- **The engine** — the medium's waves, the contours, the light and its cloud mask — is ported to
  common Kotlin constant for constant and sum for sum, and held to the original by numeric goldens
  taken from it in Node.
- **The components** are held in pixels to references rendered from the design's pages in headless
  Chrome, against a measured floor, and by screenshot goldens of every state.
- **Behaviour** — focus and keyboard, touch targets of at least 48 dp, reduced motion, right to left,
  font scale, overlays — by tests on the desktop JVM.
- **Where the design is silent**, the kit decides, and the item says what it chose and why
  ([research D14](docs/research/research-architecture.md)).

## Building it

The gates run on a Mac, where the goldens were recorded:

```bash
make check        # the documentation gate
```

```bash
./gradlew check   # tests, ktlint, screenshot and parity goldens, ABI
```

The public API is pinned in [`field-core/api/`](field-core/api/). Every change is a backlog item on
its own branch, merged when both gates pass on its last commit.

## Where things are

| | |
|---|---|
| [`field-core/`](field-core/) | the library |
| [`sample/`](sample/) | the sample: every component and the design's screens; desktop, browser and the iOS simulator |
| [`bench-android/`](bench-android/) | the Android host for the sample and the frame measurements |
| [`reference/design-system/`](reference/README.md) | the design, frozen |
| [`backlog.md`](backlog.md) | the order of work; one file per item in [`docs/backlog/`](docs/backlog/) |
| [`docs/`](docs/README.md) | the documentation: [why it is built this way](docs/research/research-architecture.md), [the module](docs/services/field-core.md) |
| [`logs/`](logs/) | the raw logs behind every measured claim |
| [`scripts/`](scripts/) | references, goldens, tokens, icons and the frame benches |

## Licence

MIT. The bundled Roboto keeps its OFL.
