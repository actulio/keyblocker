# Recon map: Key Mapper (Android) → key-blocker

Date: 2026-12-14 · Platform: Android · For: personal use (you + family, PT default / EN)

## 0. The honest headline

**Key Mapper already does this, for free.** Blocking a hardware key is part of its free
core (the in-app purchases are for extras like floating buttons). It is also open source
(GPL) and on F-Droid. A key map with **trigger = Volume Up** and **no action** (or a
"do nothing"-style action) consumes the key while Key Mapper's accessibility service is
running. Install it first and see if it fixes the stuck button before building anything.

The catch for a *stuck* button that fires on its own:

- **Screen on:** an accessibility service can intercept and swallow the key. Works on stock Android.
- **Screen off:** Android doesn't send key events to accessibility services. Key Mapper 4.0
  added free screen-off remapping through **Expert Mode**, which needs elevated access
  (ADB/Shizuku-style setup, *unverified: docs site timed out*). A clone has the same limit.
- **Long press / auto-repeat:** a stuck key sends a repeating stream of DOWN events. The
  blocker has to swallow DOWN, the repeats and UP, not just one tap.

## 1. Scope

| question | answer (proposed) |
| --- | --- |
| app / platform | Key Mapper, Android only (it uses Android-only APIs) |
| slice | **Block one hardware key** (Volume Up), with an on/off toggle. The general trigger → action → constraint engine is out of scope for v1 |
| who | you on the Xiaomi phone; maybe family |

## 2. Sources

| source | url | gave us |
| --- | --- | --- |
| Play listing | https://play.google.com/store/apps/details?id=io.github.sds100.keymapper | pitch, 3 pillars (triggers/actions/constraints), 10M+ installs, 3.7★, IAP, reviews (volume double-fire bug, accessibility lag) |
| README | https://github.com/keymapperorg/KeyMapper | supported inputs, F-Droid, not-supported list |
| Docs: quick start | https://docs.keymapper.club/quick-start/ | trigger / action vocabulary |
| Docs: key maps | https://docs.keymapper.club/user-guide/keymaps/ | options such as Repeat |
| Docs: constraints | https://docs.keymapper.club/user-guide/constraints/ | AND/OR modes, app in/not foreground |
| Docs: actions | https://docs.keymapper.club/user-guide/actions | some actions need its own IME or Shizuku |
| 4.0.0 changelog (APKMirror) | https://www.apkmirror.com/apk/sds100/key-mapper-2/variant-%7B%22arches_slug%22%3A%5B%5D%7D | free screen-off remaps through Expert Mode |
| 2.4.4 listing (APKMirror) | https://www.apkmirror.com/apk/keymapperorg/key-mapper-github-version/key-mapper-2-4-4-release/key-mapper-2-4-4-android-apk-download/ | accessibility service "listens to and blocks keyevents"; no screen-off |

The docs site (docs.keymapper.club) timed out on direct fetch, so the docs rows are from
search snippets only. No source code was read. No screenshots were saved: the 8 Play
screenshots are linked from the listing.

## 3. Screen inventory (original)

Confidence is medium overall: built from the listing, the docs headings and the reviews, not a hands-on session.

| ID | screen | how you get there | purpose | key components | states |
| --- | --- | --- | --- | --- | --- |
| S01 | Key map list (home) | launch | list, pause/resume all, add | list rows, FAB, pause toggle, service-status banner | empty, filled, service off |
| S02 | Key map editor: Trigger | S01 → + or row | record the keys, set short/long/double press | "Record trigger" button with countdown, key chips, click-type selector | recording, recorded, conflict |
| S03 | Key map editor: Actions | S02 tab | add actions, delay, repeat | action list, add-action button | none, some |
| S04 | Action picker | S03 → add | choose from 100+ actions | searchable categorised list | — |
| S05 | Key map editor: Constraints | S02 tab | when it is active | constraint list, AND/OR toggle | none, some |
| S06 | Constraint picker | S05 → add | app in foreground, media playing, lock screen, DND… | list | — |
| S07 | Key map options | S02 tab | repeat, hold, vibrate, timing | toggles, sliders | — |
| S08 | Accessibility setup / onboarding | first run, or the S01 banner | send the user to Android accessibility settings | explainer, "Enable" button | disabled, enabled, crashed |
| S09 | Expert Mode setup | settings | screen-off remaps | ADB/Shizuku steps | not set up, running |
| S10 | Floating button layouts (IAP) | nav | on-screen virtual keys | canvas editor | — |
| S11 | Settings | nav | theme, backup/restore, defaults | prefs list | — |

## 4. Flows

```
F01 Block a key (your flow)
    S01 → + → S02 Record trigger → press Vol Up → save (no action) → S01
    happy path: ~4 taps + 1 key press
    edge: accessibility off (S08); key stuck *while* recording (records a long press);
          screen off (needs S09); vendor ROM kills the service (MIUI battery saver)
F02 First run
    S08 → Android settings → enable service → back → S01
F03 Remap a key to an action
    S01 → S02 record → S03 → S04 pick → (S05 constrain) → save
F04 Pause everything
    S01 pause toggle (or notification / quick tile)
```

## 5. Components

Record-trigger button (idle, counting down, captured), key chip, list row with on/off switch,
FAB, service-status banner (ok, off, error), picker list, segmented control (short, long, double),
settings toggle row.

## 6. Inferred data model

```
KeyMap      id, enabled, name?, trigger(Trigger), actions[Action], constraints[Constraint],
            constraint_mode (AND|OR), options{repeat, hold_down, vibrate, ...}
            evidence: docs keymaps/constraints pages, listing · confidence: high
Trigger     keys[{key_code, device(any|specific), click_type(short|long|double)}],
            mode(parallel|sequence)
            evidence: listing "combine keys on different devices" · confidence: medium
Action      type, data, delay_ms, repeat? · confidence: medium
Constraint  type (app_foreground, media_playing, lock_screen, dnd...), data · confidence: medium
```

For **key-blocker v1** this reduces to: `BlockedKey { key_code, enabled }` plus a global `paused` flag.

## 7. Feature matrix

See `features.csv`.

## 8. What can't be copied

- Key Mapper's name, icon and copy belong to it. The clone gets its own.
- Screen-off blocking without elevated access: an Android platform limit, not the app's.
- Its user base, reviews and F-Droid/Play presence.

## 9. Size

| | v1 (block a key) | full Key Mapper parity |
| --- | --- | --- |
| screens | 2 (S01 list + toggle, S08 setup) | 11 |
| flows | F01, F02, F04 | all |
| entities | 1 | 4+ |
| hard parts | accessibility key filtering incl. long press and auto-repeat; MIUI killing the service; screen-off | 100+ actions, IME, Shizuku, floating overlays |
| size | **S** (an afternoon to a weekend) | **XL**, rescope |

Building it natively in Kotlin (as with Só Conhecidos) fits better than Expo: the core is an
`AccessibilityService` with `FLAG_REQUEST_FILTER_KEY_EVENTS` whose `onKeyEvent` returns
`true` for blocked key codes.
