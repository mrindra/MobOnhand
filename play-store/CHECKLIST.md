# Publishing OnHand Recipes to Google Play — checklist

Everything needed to go from the repo to a published app. Items marked **⚠️** are the ones
that most often block a first release.

---

## 0. Prerequisites

* [ ] A **Google Play Console** account ($25 one-off) — <https://play.google.com/console>
* [ ] Decide the **developer name** shown publicly on the listing
* [ ] A **support email** you are happy to display publicly
* [ ] The privacy policy **hosted at a public URL** (see §3)

### ⚠️ The 12-tester rule for new personal accounts

If you registered a **personal** developer account (not an organisation), Google requires
you to run a **closed test with at least 12 testers who stay opted in for 14 continuous
days** before you can apply for production access. Plan for this — it is the single biggest
schedule risk, and it cannot be skipped or shortened.

Start the closed test as soon as the internal build works, and keep the 12 testers opted in.

---

## 1. Build the release bundle

The upload key already exists (`upload-keystore.jks`) and `keystore.properties` is wired up.
Both are **gitignored** — they are not in the repo.

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
./gradlew bundleRelease
# -> app/build/outputs/bundle/release/app-release.aab
```

The **`.aab` is what you upload**. (An `.apk` is also produced if you want to sideload for
testing, but Play does not accept APKs for new apps.)

### ⚠️ Back up the upload key — do this today

```bash
# copy both somewhere safe: password manager + offline backup
#   upload-keystore.jks        (the key itself)
#   keystore.properties        (contains the generated password)
```

The password was **generated randomly and never displayed**. If you lose these files you
cannot sign future updates with the same key — you would have to request an upload-key
reset from Google support. Enrol in **Play App Signing** (default for new apps) so Google
holds the real signing key and your file is only the upload key.

---

## 2. Create the app in Play Console

1. **All apps → Create app**
2. App name `OnHand Recipes`, default language **English (US)**
3. Type **App**, **Free**
4. Accept the developer program policies and US export declarations

---

## 3. Store listing — copy from `play-store/listing.md`

* [ ] **App name** — `OnHand Recipes`
* [ ] **Short description** — 78/80 chars (in `listing.md`)
* [ ] **Full description** — 1,909/4,000 chars (in `listing.md`)
* [ ] **App icon** — `play-store/graphics/icon-512.png` (512×512, 167 KB)
* [ ] **Feature graphic** — `play-store/graphics/feature-graphic-1024x500.png` (1024×500, 63 KB)
* [ ] **Phone screenshots** — upload `play-store/screenshots/01…06` **in order**
  (1080×1920, exact 9:16, all Play-compliant)
* [ ] **Category** — Food & Drink
* [ ] **Contact email / website** — `https://onhandrecipes.blog`
* [ ] **Privacy policy URL** — where you hosted `play-store/privacy-policy.html`

### Hosting the privacy policy

It must be a public, non-editable web page (not a Google Doc or a PDF). Simplest options,
given you already run `onhandrecipes.blog`:

1. Add it to the site itself, e.g. `https://onhandrecipes.blog/privacy` ← **recommended**
2. Or drop the HTML on any static host (GitHub Pages, Netlify, Cloudflare Pages)

Then replace the placeholder in `privacy-policy.html`:

```
CONTACT_EMAIL_PLACEHOLDER   ->   your support email
```

> The in-app **Privacy Policy** screen already says the same things as this document, so
> the two stay consistent. Review both if you edit either.

---

## 4. App content declarations — copy from `play-store/data-safety.md`

Complete every item under **App content**:

* [ ] **Privacy policy** — the hosted URL
* [ ] **App access** — *All functionality is available without special access*
  (no login exists, so nothing to provide)
* [ ] **Ads** — No ads
* [ ] **Content rating** — complete the IARC questionnaire (answers in `data-safety.md` §6)
* [ ] **Target audience** — 13+ only (see `data-safety.md` §4)
* [ ] **Data safety** — answers in `data-safety.md` §1–2
* [ ] **Government apps** — No
* [ ] **Financial features** — None
* [ ] **Health apps** — No
* [ ] **News apps** — No
* [ ] **COVID-19 contact tracing** — No
* [ ] **Data deletion** — *Not applicable / local only* (no account to delete)

---

## 5. Release

1. **Testing → Internal testing** → create a release → upload `app-release.aab`
2. Add yourself as an internal tester and install from the Play link — verify the
   **Play-signed** build actually works (it is re-signed by Google, so it is worth one check)
3. **⚠️ Testing → Closed testing** → 12+ testers, 14 continuous days (see §0)
4. Apply for **production access**, then promote the release to **Production**

### Release notes

Per-language, ≤500 chars. Text is in `play-store/listing.md` → *What's new*.

---

## 6. Before you hit publish — verified facts

These were checked against the actual build, not assumed:

| Check | Result |
|---|---|
| `versionCode 1` / `versionName 1.0.0` | ✓ increments needed for each upload |
| `targetSdk 36`, `minSdk 26` | ✓ meets Play's current target-API requirement |
| Release build signed with the upload key | ✓ verified with `apksigner` (V2) |
| **R8/minified release build actually runs** | ✓ smoke-tested on Android 16 — catalogue parsing, recipe pages, Room cache, kotlinx.serialization, research documents, groceries, favourites |
| No ads / analytics SDKs | ✓ manifest declares only INTERNET, ACCESS_NETWORK_STATE, VIBRATE |
| No `AD_ID` permission | ✓ absent |
| Screenshots in Play's 16:9…9:16 range | ✓ 1080×1920 exactly |
| Keystore not committed | ✓ `git check-ignore` confirms |

---

## 7. Known issue to be aware of before launch

`POST /api/recipes` (the **ingredient finder**) currently answers **HTTP 422** for *every*
payload — including an empty ingredient list, which confirms a **server-side validation bug**
rather than a malformed request. The deployed message (`"Recipe name must be 80 characters or
fewer."`) does not exist anywhere in the site repo, so **the deployed build is ahead of the
local checkout** — you will need the current code to fix it.

Consequences:

* The **Play listing no longer advertises ingredient search** (see `listing.md`) — Play
  rejects copy that promises behaviour the build cannot deliver. Restore the ingredient-first
  wording once the endpoint is fixed.
* In the app, the ingredient search shows a graceful "finder unavailable" message and falls
  back to matching your typed ingredients against the already-loaded catalogue by name.
* **Find by recipe name works fully, and offline** — that is the primary search path in the
  shipped copy.
* Everything else is unaffected: browse, recipe pages, research documents, cookbooks, timers,
  groceries, offline cache.

Fixing this needs **no app update** — but it does need the current server code, which is not
in `/Users/luna/Documents/OnHandReeipeProject/OnHandRecipes`.
