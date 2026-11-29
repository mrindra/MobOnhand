# Play Console — Data Safety form

Answers for **Play Console → App content → Data safety**.
Every value below is checked against what the app actually does (`AndroidManifest.xml`,
the code, and `privacy-policy.html`).

---

## Section 1 — Data collection and security

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | The app has no accounts, no analytics, no ads. Nothing identifying leaves the device. |
| Is all of the user data collected by your app encrypted in transit? | **Yes** | The only traffic is HTTPS to `onhandrecipes.blog`. |
| Do you provide a way for users to request that their data be deleted? | **Yes** | All data is local: in-app clearing, *Clear storage*, or uninstall. |

### ⚠️ One judgement call you should be aware of

The **ingredient finder** posts the ingredient terms the user types to
`onhandrecipes.blog` (our own first-party server) to return matches. That is the only
outbound user-supplied content.

We answer **"No data collected"** because this is:

* **first-party** — our own server, not a third party;
* **ephemeral** — the terms are used to serve the response and are not stored against an
  identity, and the app sends no account, device or advertising identifier alongside them;
* **not linked to a user** — there is no login and no identifier to link it to.

Google's own guidance treats data processed only ephemerally, for a single request, as not
"collected". If you would rather be maximally conservative, you can instead declare:

> **App activity → Other actions** → *Collected*, *Not shared*, *Not linked to the user*,
> *Ephemeral / not stored*, purpose *App functionality*.

Either answer is defensible. **"No" is what our privacy policy states**, so pick that unless
you change the policy.

---

## Section 2 — Data types

Leave **every category empty** (the form will not ask once §1 is answered "No"):

| Category | Declared |
|---|---|
| Location | none |
| Personal info | none |
| Financial info | none |
| Health and fitness | none |
| Messages | none |
| Photos and videos | none |
| Files and docs | none |
| Calendar | none |
| Contacts | none |
| App activity | none |
| Web browsing | none |
| App info and performance | none |
| Device or other IDs | none |

---

## Section 3 — Other declarations

| Question | Answer |
|---|---|
| Does your app contain ads? | **No** |
| Does your app have in-app purchases? | **No** |
| Is your app a news app? | **No** |
| Is your app a government app? | **No** |
| Does your app target children? | **No** (see §4) |
| Is your app designed for families / Play Families policy? | **No** |
| Has your app been independently security reviewed? | **No** |
| Does your app use a COVID-19 contact-tracing or status feature? | **No** |
| Is your app a health app? | **No** |

---

## Section 4 — Target audience and content

| Question | Answer |
|---|---|
| Target age groups | **13+ only** (do **not** tick any under-13 group) |
| Is your app appealing to children? | **No** |

> **Why 13+ and not "everyone":** ticking an under-13 age group pulls the app into the
> Families policy, which adds ad/content requirements and a review that a recipe app does
> not need. Recipe content is fine for all ages; declaring 13+ just avoids the extra
> obligations. This is a business choice — tell me if you want it changed.

---

## Section 5 — Permissions

All permissions are declared normally; **none** require a special declaration form:

| Permission | Purpose | Special form needed? |
|---|---|---|
| `INTERNET` | Fetch public recipes and images | No |
| `ACCESS_NETWORK_STATE` | Choose live content vs. offline cache | No |
| `VIBRATE` | Haptic cue when a kitchen timer ends | No |

No sensitive or restricted permissions (location, camera, SMS, contacts, all-files access),
so no permissions declaration form applies.

---

## Section 6 — Content rating questionnaire (IARC)

| Question | Answer |
|---|---|
| App category | **Utility, productivity, communication or other** |
| Violence — realistic or cartoon | No |
| Blood, gore, or frightening content | No |
| Sexuality or nudity | No |
| Profanity or crude humour | No |
| References to, or depictions of, **drugs** | No |
| References to, or depictions of, **alcohol or tobacco** | **See note** |
| Gambling (real or simulated) | No |
| User-generated content shared between users | No |
| Users can interact / share personal info | No |
| Shares the user's location | No |
| Digital purchases | No |
| Contains ads | No |
| Miscellaneous — unrestricted internet browsing | No |

**Note on alcohol.** Some recipes legitimately list wine, beer or spirits as an
*ingredient* (e.g. a wine-braised stew). The questionnaire asks about "references to
alcohol". Two defensible answers:

* **No** — the app is a cookbook; alcohol appears only as a listed ingredient, never as a
  beverage or a promotion of drinking. This is how most recipe apps answer.
* **Yes** — the strictly literal reading.

Answering **Yes** typically yields a **Teen** rating rather than Everyone, and does not
block publishing. Pick **No** if you want the broadest rating; pick **Yes** if you want to
be maximally literal. Tell me which and I'll keep the docs consistent.

Expected resulting rating on the **No** answers: **Everyone / PEGI 3 / IARC 3+**.

---

## Pre-submission self-check

* [ ] `privacy-policy.html` is hosted at a **publicly reachable URL** (no login, no PDF-only)
* [ ] That URL is entered in **Store listing → Privacy policy**
* [ ] A support email is entered (it is shown publicly)
* [ ] The Data safety answers above match the hosted policy wording
* [ ] No `AD_ID` permission or ads SDK in the manifest (verified: none)
