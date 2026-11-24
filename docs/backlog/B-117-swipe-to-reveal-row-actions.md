---
id: B-117
title: "A list row that swipes open on its actions, Delete among them"
status: done
priority: P1
size: M
stage: stage-5-owner
---

# B-117 — A list row that swipes open on its actions, Delete among them

The owner (2026-11-23): «Примера expandable item в списке подобно Скайп для удаления нету». `FieldList(onDelete)` has one swipe: drag a row past 110 dp and it tears off and is deleted. There is no row that a swipe opens and leaves open on its actions, to be deleted by a tap on Delete, as a messenger's chat list does.

- **The decision** (research D14; queued for the owner's look). `FieldList` takes the actions a row opens on: dragged towards the start past half the actions' width, or flung, the row stays open with the actions standing in the space it left, each a control of the kit; a tap on one runs it and closes the row; Delete removes the row as the list's removal draws it. One row open at a time: opening another, a tap on the open row or a scroll closes it. The keyboard and a screen reader reach the actions as the row's custom actions. The sample's list screen shows it.
- Rejected: an expanding row that grows down to show its actions — it moves the rows under it, and a list of chats is read by its rows' places.

- AC: behaviour tests (open past half, close short of it, a fling, one open at a time, a tap on Delete removes the row, a tap on the row closes it, the reader's actions); a golden of an open row in both themes; a mutant per test; the sample's list shows it.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldList.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldPanel.kt`

## Result

**The API (D14).** `FieldList(…, onDelete, actions: ((T) -> List<FieldListAction>)? = null, row)` and a public
`FieldListAction(icon, label, onClick)` (`field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldList.kt`).
`actions` per item, so a row can offer «Mute» or «Unmute» by its own state. The list's Delete is not a `FieldListAction`:
with `actions`, `onDelete` *is* the Delete action — shown last, `FieldIcons.Delete` in `color.error`, named by
`FieldStrings.delete` — and a tap on it flies the row off from where it stands (`field.split`, then its place closes over
`field.merge`) and only then calls `onDelete`, the removal the list already draws for a swipe past 110 dp. So the list
keeps one delete, drawn, announced and keyed (Delete, Backspace) the same way whichever gesture led to it.
**Both given:** with `actions` no row tears off; a swipe past 110 dp opens the row and deletes nothing (deleting is a
tap, as the owner asked). **Without `actions`** the list is as B-26 and B-103 left it (`LIST_PANEL`, the same code path;
every existing list test and golden is unchanged). A row whose `actions` are empty with no `onDelete` does not move.
**Rejected:** a `removes`/`destructive` flag on `FieldListAction` beside `onDelete` — two ways to delete a row, whose
order, colour and reader's label would have to be reconciled; and the item's own rejected alternative, a row that grows
down to show its actions.

**The behaviour.** In `SwipePanel` (`FieldPanel.kt`), when the list is given `actions`:

- a row drags towards the start only (left, right in a right-to-left layout); let go past half its actions' width,
  or flung that way faster than 500 dp a second, it settles open over `field.merge` (smoothstep), else closed; flung
  back as fast it closes. The fling is the kit's flick, the one the bottom sheet and the snackbar dismiss on;
- open, it is drawn as the engine draws a row held at that drag: torn away by `card.gap` above and below, lit (the
  engine's `s` past 24 dp), its words in `color.text` on the fill (B-64). Rejected: an unlit «open» look the design
  does not draw, which would change the row's look at the moment the finger lifts;
- the actions are the kit's icon buttons (`IconButtonImpl`, `FieldIconButton`'s body with an icon tint), as on a bar's
  surface (`LocalFieldBar`: a mouse tints them, the keyboard's ring on their edge), on a plate of the surface 6 dp
  inside the row's slot (the engine's `c`), one per open row. Each takes one touch target, 48 wide; the last stands
  12 dp in from the panel's end, where the prototype's trash is centred (36 dp in), and 12 more separate the first
  from the row: a row opens by `n · 48 + 24` — 72 on Delete alone, 120 on «Mute» and Delete. Each fades in as the row
  uncovers it, the prototype's trash fade `(|dx| − 40) / 24` one touch target later for each before it
  (`actionShown`). They take a click, the focus and the reader only while the row stands open; as Delete flies the
  row off they fade with the flight; a row the app removes (an action that drops its item) closes as it fades (B-103);
- one row stands open at a time: opening another closes it; a press anywhere on the list closes it and does nothing
  else — a tap on the open row or on another row clicks nothing, as a messenger's list does (the finger came back to
  put the row away); the list moving in the window while a row stands still open (a scroll) closes it;
- keyboard: on a focused row the arrow towards the start opens it and puts the focus on its first action; Escape or
  the other arrow closes it, from an action too, the focus back on the row; Enter on an action runs it and closes the
  row, the focus back on the row; Delete and Backspace delete as before. A screen reader finds every action, Delete
  last, among the row's custom actions, open or not;
- reduced motion: as the rest of the list, a row opens, closes and leaves at once.

**The sample.** The last group of the Containment page, «List, swipe a row open on its actions»: a chat list (a name,
the last message muted under it, rows grown to two lines), each row opening on «Mute»/«Unmute» and Delete; a muted
chat says «Muted»; «Restore chats» brings deleted ones back. Last, so that nothing above it moves: placed after the
swipe-to-delete list it pushed the overlay buttons out of the 1800 px window four `SampleAppTest` cases click in
(`93c547c`).

**Looked at first in frames** (a throwaway contact sheet, deleted: a `FieldHost` on the ground, four rows 358 wide
opening on «Mute» and Delete, dragged 4 dp a frame to 80 dp, let go, then Delete tapped; 48 ms frames, dark and light):
the row tears away lit as it is dragged, the Delete icon fades in from 40 dp and «Mute» one touch target later, the
row settles open at 120 dp, Delete flies it off with both actions fading over the flight, then its place closes. The
sample's group at 412 × 3200 (a phone's width) with «Anna» open: the actions stand at the list's end, «Anna»'s words
past the screen's start.

**Tests.** `FieldListRevealTest` (`field-core/src/desktopTest/…/components/`), each through the real path (touch input,
keys, semantics actions) on a list of four rows opening on «Mute» and Delete (120 dp): past half (64 dp) it stays open,
the actions where they belong; short of half (56 dp) it closes; a 24 dp flick opens and a flick back closes; a 200 dp
swipe opens and deletes nothing, and the row does not move towards the end; one row open at a time, a tap on another
row closing it and clicking nothing; a tap on the open row closes it and clicks nothing; a tap on an action runs it
and closes the row; a tap on Delete flies the row off (past −224 dp 160 ms in), deletes it after, the rest grown
together; an open row the app removes closes as it fades; the reader's custom actions «Mute», «Delete» run; the
keyboard (Left opens and focuses «Mute», Escape and Right close with the focus back on the row, Enter runs «Mute»); a
scroll of the column the list stands in closes it; under reduced motion it opens and closes in one frame; right to
left it opens dragged right, Delete 12 dp in from the left; and the golden of an open row in both themes
(`snapshots/kit/FieldList_Open_{Dark,Light}.png`, recorded here and looked at: the row lit and aside, the bell and the
red trash on the plate). `SampleRevealListTest` opens «Anna» in the sample at a phone's width, mutes it, sees
«Muted», opens it again on «Unmute», deletes it and restores it.

**Mutants**, each run after its commit through `FieldListRevealTest` alone, read from the JUnit XML, and reverted with
`git checkout -- field-core/src/commonMain` (`git status` clean after each). In `FieldPanel.kt`:

| Mutant | Commit | Killed by | Its failure |
|---|---|---|---|
| open past the whole width, not half (`> w / 2` → `> w`) | `8a569f1` | «a row let go past half its actions' width stays open on them» | «open by 120 dp. Expected <-104.0> … actual <16.0>» |
| open past a quarter (`> w / 2` → `> w / 4`) | `8c5b880` | «a row let go short of half its actions' width closes» | «back in its place. Expected <16.0> … actual <-104.0>» |
| no flick (`FLICK` × 100) | `8a569f1` | «a flick opens a row however short, and a flick back closes it» | «flung open from 24 dp. Expected <-104.0> … actual <16.0>» |
| opening a row leaves the others open (`if (o !== s)` → `if (false)` in `open`) | `8c5b880` | «one row stands open at a time» | «Bravo closed as Delta opened. Expected <16.0> … actual <-104.0>»; it survived `8a569f1`, where only a press on another row closed the open one, which `down` does by itself — `8c5b880` adds the keyboard opening a second row |
| a press on another row closes the open one but its tap still clicks (no `swallow` in `down`) | `8a569f1` | «one row stands open at a time» | «the tap that closed a row opened nothing ==> expected: <[]> but was: <[Alpha]>» |
| the click after a closing tap not dropped (`if (s.swallow)` → `if (false)`) | `8a569f1` | «a tap on the open row closes it and does nothing else» | «expected: <[]> but was: <[Bravo]>» |
| a tap on the open row does not close it (`tapped && s.wasOpen` → `false`) | `8a569f1` | (the same) | «closed. Expected <16.0> … actual <-104.0>» |
| Delete deletes at once, without the flight | `8a569f1` | «a tap on Delete flies the row off, closes its place, and only then deletes it» | «flying off from where it stood: -19.0» |
| an action runs but leaves the row open (no `close(s)`) | `8a569f1` | «a tap on an action runs it and closes the row» | «closed after its action. Expected <16.0> … actual <-104.0>» |
| no custom actions | `8a569f1` | «a screen reader finds the actions, Delete last, among the row's own» | «expected: <[Mute, Delete]> but was: <[]>» |
| the arrow opens but leaves the focus on the row (`focusActions = false`) | `8a569f1` | «the keyboard opens a row on its actions and closes it» | «Failed to assert … (Focused = 'true')», the «Mute» node |
| closing does not hand the focus back to the row | `8a569f1` | (the same) | «Failed to assert … (Focused = 'true')», the row's node |
| a scroll ignored (`> 0.5f` → `> 1e9f`) | `8a569f1` | «a scroll closes the open row» | «closed by the scroll. Expected <16.0> … actual <-104.0>» |
| reduced motion animates (`currentReduced ||` dropped in `settle`) | `8a569f1` | «under reduced motion a row opens and closes at once» | «open at once. Expected <-104.0> … actual <-48.0>» |
| the actions always at the right | `8a569f1` | «right to left a row opens dragged right, its actions at the left» | «Delete 12 dp in from the left, the end. Expected <28.0> … actual <266.0>» |
| the row drags both ways (the tear-off clamp) | `8a569f1` | «with actions a long swipe opens the row and deletes nothing» | «a row does not move towards the end. Expected <16.0> … actual <56.0>» |
| a removed open row fades where it stands (no return in `exit`) | `8a569f1` | «an open row the app removes by an action closes as it fades» | «on its way back while it fades: -104.0» |
| Delete not in `color.error` | `8a569f1` | «an open row matches its golden in both themes» | «FieldList_Open_Dark: 0.128 %, 130 px» |
| the actions 16 dp in from the end, not 12 | `8a569f1` | «a row let go past half its actions' width stays open on them» | «open by 120 dp. Expected <-104.0> … actual <16.0>» |

Not held by a test: each action's fade by its place (`actionShown`'s `fromEnd`): open, every action is whole, so the
goldens cannot see it; it was looked at in the frames.

**Queued for the owner** (D14, to look at on the phone in the sample's Containment section): the API above (`actions`
beside `onDelete`, Delete as the list's own last action, no tearing off with actions); the open row lit and torn away
as a held row; the widths (`n · 48 + 24`), the half-width threshold and the 500 dp/s flick; a press anywhere on the
list closing the open row and doing nothing else; the arrow keys opening and closing a focused row.

Seen, not changed:

- An open row moves its words with it, out past the panel's start: «Anna» is off the phone's screen while its row
  stands open (a short name 16 dp in leaves view once the row is 120 dp aside, a long last message stays partly
  seen), as a messenger's row slides off its screen. The row is drawn torn away past the panel's edge, as the tear-off
  swipe always drew it; neither is clipped to the panel.
- The open row sets its neighbours apart by `card.gap` (12 dp above and below), as any dragged row does, so the rows
  under it move down 24 dp while it stands open.
- A tap outside the list (elsewhere on the screen) does not close the open row; only the list's own presses, the
  keyboard and the list moving do.

Not verified: a phone, a tablet, iOS and the browser — the row's gesture and the fling were driven by test input on the
desktop JVM only (common code, compiled for Android, the iOS simulator and wasm by the gate); a real touchscreen's
velocity, a trackpad and a mouse drag (the gesture takes any pointer, as the tear-off's did, but no test drags one by
mouse); a screen reader beyond the semantics tree; the sample at density 2.

The gate on `8c5b880` (`./gradlew ktlintFormat`, then `./gradlew check :field-core:compileAndroidMain
:sample:compileAndroidMain --continue`), read from the JUnit XML: `field-core` desktop 520 cases in 125 classes and
`sample` 41 in 9, none failed or skipped; ktlint clean, the ABI dump matches (`updateKotlinAbi` ran in `cf17edd`: the new
`FieldListAction`, and `FieldList` with `actions` before its row lambda — source-compatible, its JVM signature changed),
iOS simulator tests green, both Android mains compile. **Red, not from this item:** `:field-core:wasmJsBrowserTest`'s
first case, `MediumQuietTest` «a quiet box reads exactly zero everywhere», runs past Mocha's 30 s in headless Chrome
158 — on this branch and, in two runs of three, on `main`'s `field-core` (`d7bac73`, checked out in this worktree and
restored); the branch changes no engine, common-test or build file. Its timeout was not raised. `make check` green.
No existing golden or reference moved or was re-recorded; the two new kit goldens were looked at.
