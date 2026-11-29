# Testing — MobOnhandRecipe

Test report for the OnHand Recipes Android client. Covers the unit suite, the
instrumented (Compose UI) suite, and a manual end-to-end walkthrough of the app
on a device, plus the build checks that a fresh clone depends on.

Last full run: **2026-11-28** · `medium_phone(AVD)` · Android 16 · commit `fd97dc7` + test fixes.

---

## 1. Summary

| Layer | Tests | Passed | Failed | How to run |
|---|---|---|---|---|
| Unit (JVM) | 84 | **84** | 0 | `./gradlew testDebugUnitTest` |
| Instrumented (Compose UI, on device) | 15 | **15** | 0 | `./gradlew connectedDebugAndroidTest` |
| Build (clean clone) | 2 scenarios | **2** | 0 | see §5 |
| Manual E2E | 10 flows / 18 checks | **18** | 0 | see §4 |

Total automated: **99 tests, 99 passing.**

---

## 2. Unit tests (JVM) — 84

Pure JVM tests, no device required. Run with `./gradlew testDebugUnitTest`.
Report: `app/build/reports/tests/testDebugUnitTest/index.html`.

| Test class | Tests | What it covers |
|---|---:|---|
| `DiscoverViewModelTest` | 11 | Recipe-of-the-day selection (20 random picks), type filters, search, shuffle |
| `SearchViewModelTest` | 14 | Ingredient finder (form state, add/remove rows, API ok/validation/failure paths, offline fallback) **and** the find-by-name mode (mode switching, ranked results, failure path, independent result state) |
| `NameSearchTest` | 6 | `RecipeRepository.searchByName` ranking: name prefix → name substring → cuisine → description; case-insensitivity; limit; no-match |
| `RoomCacheRepositoryTest` | 6 | Room-backed recipe cache read/write, TTL/refresh behaviour |
| **`ShoppingListStoreTest`** | **14** | Groceries: add/trim/blank-rejection, case-insensitive dedupe, newest-first, `addFromRecipe` (counts, skips existing, de-dupes within one call, ignores blanks), `toggleChecked`, `clearChecked` vs `clearAll`, persist-and-reload round trip, corrupt-JSON degrades to empty |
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
| **Total** | **84** | **all passing** |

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
| 1 | **Cold launch → Discover** — hero, type/cuisine filters, "Recipe of the day · 20 daily picks, refreshed daily" | ✅ |
| 2 | **Find tab** — mode switch `Recipe name` \| `Ingredients`, ingredient form is the default | ✅ |
| 3 | **Find by name** — typed `gumbo` → 2 results: `GUMBO (LOUISIANA OKRA AND SAUSAGE STEW)` (name match, ranked first) and `JAMBALAYA (LOUISIANA)` (description match) | ✅ |
| 4 | **Recipe detail** — hero, 2,806 kcal, 10 ingredients with per-line kcal, 3 steps, SCALE ½×/1×/2×/3×, prep counter, Groceries action. **No "Open on the website" / "Source" buttons** | ✅ |
| 5 | **Inside the ingredients** — kicker + title, 10 ingredients, 2 notes, per-ingredient `WHAT IT IS / GOOD FOR / BAD FOR / MOOD`, calorie line | ✅ |
| 6 | **Food history** — country + era chips (United States · 4 eras), timeline narrative | ✅ |
| 7 | **Kitchen timer** — opened from a step's *Timer*; showed steps auto-detected from the recipe (*Start 20m*, *Start 35m*) and a custom countdown with 1/3/5/10/15/30 min presets. Started 20m → **ACTIVE TIMERS (1)** counting down (`19:54`) | ✅ |
| 8 | **Groceries** — see §4.1 for the full breakdown (8 sub-tests) | ✅ |
| 9 | **Saved hub** — *My cookbooks* (New book), *Recently viewed* offline cache (`1 cached recipe ready to browse offline`, OFFLINE badge), *My Favorites* collection | ✅ |
| 10 | **Cookbook studio** — stepped creator: `1 · Book details` (title/subtitle/author/dedication), `2 · Cover template` (live-previewed covers, e.g. *Midnight Bistro — Navy linen & gold botanicals*) | ✅ |

---

### 4.1 Groceries / shopping list — detailed

`ShoppingListStore` persists to `SharedPreferences` (`onhand_shopping` → `groceries_json`).
Nine behaviours verified on-device; the app was installed fresh first, so the list
started empty.

| # | Behaviour | Evidence | Result |
|---|---|---|---|
| 1 | Empty state on first open | *"Your basket is empty"* + guidance text | ✅ |
| 2 | Add a custom item, **multi-word** | typed `olive oil` → list shows `olive oil`, *"1 item left to pick up."* | ✅ |
| 3 | Dedupe, case-insensitive | added `Olive oil` again → still exactly **1** occurrence | ✅ |
| 4 | Add a second item | `chicken thighs` → *"2 items left to pick up."* | ✅ |
| 5 | Check an item off | tapped the row → counter dropped to *"1 item left to pick up."*, `Clear checked (1)` appeared | ✅ |
| 6 | `Clear checked` removes only checked items | `chicken thighs` gone, `olive oil` kept | ✅ |
| 7 | **Add from a recipe's ingredient list** — tapped *Groceries* on the ingredient header of COCHINITA PIBIL (13 ingredients). List went to **14 items** = 13 recipe ingredients + the pre-existing `olive oil` (merged, not duplicated). Each carries its measure (`1.5 kg`, `100 g`, `2 tsp`) and attribution *"For COCHINITA PIBIL (YUCATECAN PORK IN ACHIOTE)"* | ✅ |
| 8 | Survives a full app kill | `am force-stop` + relaunch → still **14 items left to pick up** | ✅ |
| 9 | `Clear all` | back to *"Your basket is empty"* | ✅ |

> These are now **also covered by automated unit tests** — see
> `ShoppingListStoreTest` (14 tests) in §2. It runs on the JVM against an in-memory
> fake, so it needs no device.

**Note:** the recipe detail screen is a full-screen route with **no bottom nav** — go
*back* before tapping a nav tab.

**Automation gotcha:** `adb shell input text` drops spaces. Use `%s`:
`adb shell input text "olive%soil"`.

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

### 5.1 Release / R8 build — verified

The release variant had never been built. `isMinifyEnabled = true` +
`isShrinkResources = true` means R8 is free to strip anything it thinks is unused, which
routinely breaks reflection-driven code — and all of it would work fine in debug.

`./gradlew bundleRelease assembleRelease` → **BUILD SUCCESSFUL**

* AAB `app-release.aab` 9.98 MB · APK `app-release.apk` 6.9 MB
* Signed with the upload key — `apksigner verify` reports the V2 signer
* `targetSdk 36`, exactly three permissions (`INTERNET`, `ACCESS_NETWORK_STATE`,
  `VIBRATE`), **no `AD_ID`**

Then the **minified** APK was installed and exercised on Android 16. Every
reflection-sensitive path was confirmed working under R8:

| Path | R8 risk | Result |
|---|---|---|
| Jsoup catalogue parse | keeps rule-dependent | ✅ full catalogue parsed |
| Jsoup recipe detail parse | keeps rule-dependent | ✅ 13 ingredients / 6 steps |
| Recipe documents (kotlinx.serialization read) | `@Serializable` + generated serializers | ✅ "Inside the ingredients" rendered |
| Groceries (kotlinx.serialization write + reload) | same | ✅ item persisted across an app kill |
| Room offline cache | generated DAO impls | ✅ "1 cached recipe ready to browse offline" |
| Kitchen timer / favourites | — | ✅ opened, no crash |

No `FATAL EXCEPTION` and no `SerializationException` in logcat across the run.

> **Re-verify after any dependency or model change** — `./gradlew bundleRelease` only
> proves it compiles; the table above is the proof that it runs.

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
* **Coverage gaps** — no *automated instrumented* tests yet for the cookbook studio
  flow or the kitchen timer UI (both verified manually — §4). The groceries list now
  has unit coverage (`ShoppingListStoreTest`); an instrumented test for its screen
  would be the next step.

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