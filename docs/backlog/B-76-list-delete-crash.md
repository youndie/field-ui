---
id: B-76
title: "A clickable list the app shortens in place fails on a row past the end"
status: done
priority: P0
size: S
stage: stage-5-owner
---

# B-76 — A clickable list the app shortens in place fails on a row past the end

The owner, playing with swipe to delete in the desktop sample (2026-11-21): `IndexOutOfBoundsException: index: 3, size: 3` at `FieldList.kt:54`, from `FieldPanel.kt:341`, and the window closed.

- **The cause.** A clickable row's semantics block — `{ this.selected = selected(i) }` — runs lazily and again whenever a state it read changes. `FieldList`'s `selected` reads `items[i]`; the sample's `items` is one `SnapshotStateList` it removes from in place. The removal's apply notification re-ran the old last row's semantics before recomposition removed the row: `items[3]` of three. Desktop windows read semantics every frame (accessibility), tests only when asked, which is why B-26's swipe tests — rows that delete but do not click — never met it. B-72's `separated` had the same `items[it]`.
- **The decision.** The row reads `selected(i)` in composition and hands the semantics a value; a click goes to the row's key's current index; `FieldList`'s lookups take `getOrNull` and answer «not selected, not enabled, nothing to do» for a row past the end. Either alone stops the failure; both stay, the second for any other deferred reader.
- Rejected: asking apps for a new list per change.

- AC: the sample's list — clickable, deleting, shortened in place — deletes its last rows by swipe, and survives the app removing an item outright after its semantics were read. `FieldListBehaviourTest` holds both; it failed with the owner's exception before the fix.
- Mutants: each of the two defences alone keeps the test green (they back each other up); reverting both brings the exception back, which is the test's red run before the fix.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldPanel.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldList.kt`
