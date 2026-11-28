# Testing — MobOnhandRecipe

Test report for the OnHand Recipes Android client. Covers the unit suite, the
instrumented (Compose UI) suite, and a manual end-to-end walkthrough of the app
on a device, plus the build checks that a fresh clone depends on.

Last full run: **2026-11-28** · `medium_phone(AVD)` · Android 16 · commit `fd97dc7` + test fixes.

---

## 1. Summary

| Layer | Tests | Passed | Failed | How to run |
|---|---|---|---|---|
| Unit (JVM) | 70 | **70** | 0 | `./gradlew testDebugUnitTest` |
| Instrumented (Compose UI, on device) | 15 | **15** | 0 | `./gradlew connectedDebugAndroidTest` |
| Build (clean clone) | 2 scenarios | **2** | 0 | see §5 |
| Manual E2E | 10 flows | **10** | 0 | see §4 |

Total automated: **85 tests, 85 passing.**

---

## 2. Unit tests (JVM) — 70

Pure JVM tests, no device required. Run with `./gradlew testDebugUnitTest`.
Report: `app/build/reports/tests/testDebugUnitTest/index.html`.

| Test class | Tests | What it covers |
|---|---:|---|
| `DiscoverViewModelTest` | 11 | Recipe-of-the-day selection (20 random picks), type filters, search, shuffle |
| `SearchViewModelTest` | 14 | Ingredient finder (form state, add/remove rows, API ok/validation/failure paths, offline fallback) **and** the find-by-name mode (mode switching, ranked results, failure path, independent result state) |
| `NameSearchTest` | 6 | `RecipeRepository.searchByName` ranking: name prefix → name substring → cuisine → description; case-insensitivity; limit; no-match |
| `RoomCacheRepositoryTest` | 6 | Room-backed recipe cache read/write, TTL/refresh behaviour |
| `DetailViewModelTest` | 5 | Recipe detail parsing states (loading / ready / error) |
| `DocumentViewModelsTest` | 5 | "Inside the ingredients" and "Food history" document view-models |
| `RecipeDocumentsTest` | 4 | Parsing of the per-recipe research JSON |
| `MyFavoritesRoomTest` | 3 | Favourites persisted via Room DAO |
| `RecipeCookingUtilsTest` | 3 | Cooking helpers (scaling, prep tracking) |
| `UnifiedSearchBarTest` | 3 | Unified search bar query parsing (recipe name vs. comma-separated ingredients) |
| `CookbookModelsTest` | 2 | Cookbook/chapter models |
| `KitchenTimerTest` | 2 | Timer engine tick/countdown/finish |
| `ThemeStoreTest` | 2 | Theme mode persistence (system/light/dark) |
| `OnHandHtmlParserTest` | 2 | Jsoup parsing of the site's SSR catalogue |
| `RealPageParsingTest` | 2 | Parsing against captured real page fixtures |
| **Total** | **70** | **all passing** |

---

## 3. Instrumented tests (on device) — 15

Compose UI tests that launch the real `MainActivity` on an emulator/device.
Run with `./gradlew connectedDebugAndroidTest`.
Report: `app/build/reports/androidTests/connected/debug/index.html`.

| Test class | Tests | Assertions |
|---|---:|---|
| `AppSmokeTest` | 5 | App launches; three tabs present; Discover hero renders ("Good food starts", "YOUR KITCHEN. ENDLESS POSSIBILITIES."); Find opens the ingredient finder; Saved opens **My Favorites**; tabs switch back and forth |
| `SearchScreenUiTest` | 7 | Finder renders its controls; type pill updates the form; "Add ingredient" appends a row; graceful fallback banner when the API is unavailable; **Recipe-name mode** switches the finder; name search finds a recipe by name; switching back restores the ingredient form |
| `DetailScreenUiTest` | 3 | Both research sections present and pass the recipe id on tap; **"Open on the website" and "Source" buttons are absent** |
| **Total** | **15** | **all passing** |

### ⚠️ Gotcha that will waste your time

If the emulator's **screen is asleep**, every instrumented test fails with:

```
java.lang.IllegalStateException: No compose hierarchies found in the app.
```

This is *not* an app bug. With the screen off the activity is paused immediately
after launch, so Compose finds no window hierarchy. Always warm the device first:

```bash
adb shell input keyevent KEYCODE_WAKEUP
adb shell svc power stayon true
adb shell settings put system screen_off_timeout 2147483647
adb shell wm dismiss-keyguard
```

Disabling animations also removes flakiness:

```bash
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
```

Also dismiss any system permission dialog from other apps before a run — it
steals the foreground and produces the same "no compose hierarchies" symptom.

---

## 4. Manual end-to-end walkthrough — 10 flows

Run on `medium_phone(AVD)` (Android 16) against the debug APK, driven with
`adb` + `uiautomator dump` and confirmed by screenshots.

| # | Flow | Result |
|---|---|---|
| 1 | **Cold launch → Discover** — hero, type/cuisine filters, "Recipe of the day · 20 daily picks from 351 recipes" | ✅ |
| 2 | **Find tab** — mode switch `Recipe name` \| `Ingredients`, ingredient form is the default | ✅ |
| 3 | **Find by name** — typed `gumbo` → 2 results: `GUMBO (LOUISIANA OKRA AND SAUSAGE STEW)` (name match, ranked first) and `JAMBALAYA (LOUISIANA)` (description match) | ✅ |
| 4 | **Recipe detail** — hero, 2,806 kcal, 10 ingredients with per-line kcal, 3 steps, SCALE ½×/1×/2×/3×, prep counter, Groceries action. **No "Open on the website" / "Source" buttons** | ✅ |
| 5 | **Inside the ingredients** — kicker + title, 10 ingredients, 2 notes, per-ingredient `WHAT IT IS / GOOD FOR / BAD FOR / MOOD`, calorie line | ✅ |
| 6 | **Food history** — country + era chips (United States · 4 eras), timeline narrative | ✅ |
| 7 | **Kitchen timer** — opened from a step's *Timer*; showed steps auto-detected from the recipe (*Start 20m*, *Start 35m*) and a custom countdown with 1/3/5/10/15/30 min presets. Started 20m → **ACTIVE TIMERS (1)** counting down (`19:54`) | ✅ |
| 8 | **Groceries** — empty state, add-item field; added an item → *"1 item left to pick up"* with the item listed (write path persists) | ✅ |
| 9 | **Saved hub** — *My cookbooks* (New book), *Recently viewed* offline cache (`1 cached recipe ready to browse offline`, OFFLINE badge), *My Favorites* collection | ✅ |
| 10 | **Cookbook studio** — stepped creator: `1 · Book details` (title/subtitle/author/dedication), `2 · Cover template` (live-previewed covers, e.g. *Midnight Bistro — Navy linen & gold botanicals*) | ✅ |

---

## 5. Build verification — clean clone

A fresh clone must build **without manual setup**.

| Scenario | Result |
|---|---|
| `assembleDebug` with a repo-root `debug.keystore` present | ✅ BUILD SUCCESSFUL |
| `clean assembleDebug` with **no** repo-root `debug.keystore` (fresh-clone path) | ✅ BUILD SUCCESSFUL (falls back to AGP's `~/.android/debug.keystore`) |

Guard rails that make this true — do not regress them:

* `app/build.gradle.kts` only wires `debugConfig` **if** `${rootDir}/debug.keystore`
  exists; otherwise AGP uses its default debug key.
* `debug.keystore` and `*.jks` are in `.gitignore`. **Never commit a keystore.**
* `gradlew` must stay mode `100755`. If it is ever committed as `100644`,
  `./gradlew` fails with *Permission denied*. Fix with
  `git update-index --chmod=+x gradlew`.

---

## 6. Known issues / notes

* **Ingredient finder API** — the site's `POST /api/recipes` currently rejects the
  app's payload (HTTP 422), so the finder shows a graceful banner and falls back
  to local name matches. This is covered by
  `searching_shows_the_graceful_fallback_banner` and is expected until the API
  contract is aligned. The **find-by-name** path works fully offline and is the
  reliable way to find a recipe today.
* **Saved tab label** — the tab is labelled *Saved* in the bottom bar but the
  screen header is *My Favorites*. Tests assert the header.
* **Coverage gaps** — no instrumented tests yet for the cookbook studio flow,
  the kitchen timer UI, or the groceries list (all verified manually above).
  Candidate next steps.

---

## 7. Reproducing the full run

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17   # or your JDK 17
export ANDROID_HOME=$HOME/Library/Android/sdk

# 0. warm the device (see §3 gotcha)
adb shell input keyevent KEYCODE_WAKEUP
adb shell svc power stayon true

# 1. unit tests
./gradlew testDebugUnitTest

# 2. instrumented tests
./gradlew connectedDebugAndroidTest

# 3. build
./gradlew assembleDebug
```