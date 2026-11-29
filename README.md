# MobOnhandRecipe

A **native Android app (Kotlin + Jetpack Compose)** for
[onhandrecipes.blog](https://onhandrecipes.blog) — the ingredient-first recipe finder.

It mirrors the website's editorial look (navy kitchen surface, warm cream type,
serif headings, terracotta accent) and its core jobs:

| Tab | What it does |
|---|---|
| **Discover** | **"Recipe of the day"** — 20 random recipes picked from the whole catalogue (350+ dishes), with instant local search, type filters, and a shuffle button to re-roll. |
| **Find** | Two ways in: **by recipe name** (a ranked match — name prefix, then name substring, then cuisine/description — over the catalogue) and **by ingredients** (pick a type + cuisine, list what's in your kitchen, ask the site's API). |
| **Saved** | *My cookbooks* (build a book from your recipes with a cover/interior template and export a PDF), *Recently viewed* offline cache, and your bookmarked *My Favorites* collection. |
| **Groceries** | A shopping list you can fill straight from any recipe's ingredient list. |

Tapping any recipe opens a **full recipe page**: hero photo, calories, ingredients
(with per-line kcal) and the numbered method. The page's only actions are the two
research sections below — there is no "open in browser" link.

It also carries a **kitchen timer** (recipe steps auto-detected into startable
timers), ingredient **scaling** (½×–3×), a step-by-step **prep tracker**, and a
one-tap **Groceries** action. The app follows a light / dark / system **theme** and
caches what you've viewed for **offline** reading via Room.

> **Testing:** see [TESTING.md](TESTING.md) for the full test report — 84 unit
> tests, 15 instrumented UI tests, the end-to-end walkthrough, and the device
> gotchas that make Compose tests fail misleadingly.

> **Publishing:** see [play-store/CHECKLIST.md](play-store/CHECKLIST.md) for the
> Play Store upload — listing copy, graphics, screenshots, data-safety and content-rating
> answers, and the release-signing setup.

| Section | What it shows | Source |
|---|---|---|
| **Inside the ingredients** | Per-ingredient research: what it is, calories, good for, bad for, mood — plus notes and "when to make it". | `/media/recipes/<id>?field=inside_ingredients` |
| **Food history** | Origin, a timeline of eras, regional variants, tales & legends, curiosities. | `/media/recipes/<id>?field=food_history` |

---

## How it talks to the site

The app is a thin, well-typed client over the *public* site — no scraping of
private data, no auth, no analytics.

| Purpose | Request |
|---|---|
| Catalogue | `GET /recipes` → parsed with **Jsoup** (`a.recipe-card-link` cards) |
| Recipe detail | `GET /recipe/<slug>` → parsed with **Jsoup** (`.recipe-page-*`) |
| Recipe photo | `GET /media/recipes/<id>?v=<file>` — loaded by **Coil 3** |
| Inside the ingredients | `GET /media/recipes/<id>?field=inside_ingredients` → JSON |
| Food history | `GET /media/recipes/<id>?field=food_history` → JSON |
| Ingredient finder | `POST /api/recipes` `{type, cuisine, ingredients:[{name,quantity,unit}]}` |

All requests go through one shared `OkHttpClient` with a descriptive User-Agent.

### ⚠️ Note on the finder endpoint

While building this, `POST /api/recipes` on the live site answered **422** for every
payload:

```json
{"error":"Recipe name must be 80 characters or fewer."}
```

That message does not exist in the app's current source tree, so the deployed
build appears to validate a stored recipe name that is over the 80-character cap —
which fails the whole search. The app handles this properly rather than crashing:

* the response is modelled (`Validation` / `Failure`) and the message is shown;
* a **local fallback** matches the typed ingredients against the already-loaded
  catalogue by name, so the tab still returns something useful.

Once the server-side validation is relaxed (or the offending recipe name shortened),
the finder will start returning live results with **no app change required**.

---

## Architecture

```
app/src/main/java/com/onhandrecipes/mobile/
├── MainActivity.kt              Compose entry point (edge-to-edge)
├── OnHandApplication.kt         manual DI: repository + favorites
├── data/
│   ├── model/Models.kt          ApiRecipe (search JSON) + RecipeSummary/Detail
│   ├── remote/
│   │   ├── OnHandHttp.kt        base URL, User-Agent, shared OkHttp
│   │   ├── SearchApi.kt         POST /api/recipes (kotlinx.serialization)
│   │   └── OnHandHtmlParser.kt  Jsoup parsers for the SSR pages
│   └── repo/
│       ├── RecipeRepository.kt  caching façade the UI talks to
│       ├── ApiRecipeMapper.kt   search result -> detail model
│       └── FavoritesStore.kt    SharedPreferences-backed saved recipes
└── ui/
    ├── AppNav.kt                bottom-bar navigation + NavHost
    ├── components/Common.kt     Kicker, Pill, buttons, RecipeCard, StatusBox
    ├── theme/                   navy/cream Material 3 theme, serif type
    ├── discover/ search/ saved/ detail/   screen + ViewModel per tab
```

* **MVVM** — each screen has a `ViewModel` exposing `StateFlow`; Compose collects it.
* **No third-party DI** — `OnHandApplication` hands the repository to a small
  `SimpleVmFactory`.
* **Caching** — the catalogue and last few recipe pages are memoised in the
  repository so tab switching is instant.

## Requirements

* JDK 17+ (`/opt/homebrew/opt/openjdk@17`)
* Android SDK with platform **API 37** + build-tools 36
  (`sdk.dir` lives in `local.properties`)
* Android Studio (optional) or just Gradle

## Build & install

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17

./gradlew assembleDebug          # APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug           # install to a connected device/emulator
```

Run the tests:

```bash
# 84 JVM unit tests — parsers, ViewModels (fakes), mappers, stores
./gradlew testDebugUnitTest

# 15 instrumented Compose UI tests on a booted emulator/device
./gradlew connectedDebugAndroidTest

# Release build (needs keystore.properties — see play-store/CHECKLIST.md)
./gradlew bundleRelease
```

## Testing

| Layer | Location | What it covers |
|---|---|---|
| Unit (JVM) | `app/src/test/` | `OnHandHtmlParser` (synthetic + a **real captured page** in `resources/detail_real.html`), `RecipeDocuments` (real captured `inside_ingredients` / `food_history` JSON in `resources/`), `DiscoverViewModel`, `SearchViewModel`, `DetailViewModel`, `IngredientsViewModel`, `HistoryViewModel`, and the `ApiRecipe → RecipeDetail` mapper |
| Instrumented | `app/src/androidTest/` | `AppSmokeTest` launches the real `MainActivity` and drives the bottom navigation; `SearchScreenUiTest` renders the finder and drives its controls; `DetailScreenUiTest` checks the recipe page offers the two research sections |

ViewModels are tested against `FakeRecipeRepository` (an in-memory `RecipeRepository`
subclass), so the suite never touches the network.

> **`connectedDebugAndroidTest` uninstalls the app when it finishes.** If the app
> looks "gone" or "crashed" right after a test run, that's why — reinstall with
> `adb install -r app/build/outputs/apk/debug/app-debug.apk`.

## Tech stack

Kotlin 2.4 · Jetpack Compose (Material 3) · Navigation Compose · Lifecycle/ViewModel ·
Kotlin coroutines + Flow · kotlinx.serialization · **OkHttp** · **Jsoup** ·
**Coil 3** · Gradle 8.14 / AGP 8.13 · minSdk 26 / targetSdk 36.
