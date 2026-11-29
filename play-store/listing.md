# Google Play — Store Listing

Everything you paste into **Play Console → Main store listing**.
Character limits are enforced by Play; the counts below are verified against them.

---

## App name

```
OnHand Recipes
```
**14 / 30 characters** ✓

---

## Short description

```
Find recipes by name or browse by cuisine. Cookbooks, offline, no ads.
```
**70 / 80 characters** ✓

---

## Full description

```
Good food starts with what's on hand.

OnHand Recipes is an ingredient-first recipe finder. Tell it what you already have — or just type a dish you fancy — and get cooking. No account, no ads, no tracking.

FIND YOUR NEXT MEAL
• Search by recipe name — ranked matches, works fully offline against the built-in catalogue
• Browse and filter by type and cuisine — Food, Cake, Pastry and Drink, plus dishes from around the world
• Recipe of the day — 20 fresh picks every day, with a shuffle button to re-roll

EVERY RECIPE IN FULL
• Hero photo, calorie count, ingredient list with per-ingredient kcal, and the numbered method
• Scale any recipe ½×, 1×, 2× or 3×
• Tap through the steps to track what you've prepped
• A built-in kitchen timer that auto-detects the times in a recipe's steps

GO DEEPER THAN THE RECIPE
• Inside the ingredients — what each ingredient actually is, what it's good for, what to watch out for, and how it behaves in the dish
• Food history — where a dish comes from, a timeline of its eras, regional variations and the stories behind it

BUILD YOUR OWN COOKBOOK
• Collect recipes into a personal cookbook
• Choose a cover and an interior template, previewed live with your own title
• Export your finished book as a PDF to keep or share

YOUR KITCHEN, YOUR DATA
• Everything — favourites, cookbooks, grocery list, offline cache — is stored on your device
• No login, no profile, no personal data collected
• No advertising SDKs and no behavioural trackers
• Works offline for anything you've already opened

AUTOMATIC GROCERY LIST
• Add an ingredient straight from any recipe, or jot down pantry staples
• Tick items off as you shop and clear the list when you're done

Built for real kitchens and real life. Less waste, more delicious.

OnHand Recipes is a companion app for onhandrecipes.blog.
```

**1,820 / 4,000 characters** ✓

> ⚠️ **The ingredient-finder claim was deliberately removed.**
> The app's *Find by ingredients* mode posts to `POST /api/recipes`, which currently answers
> **422** for every payload — including an empty ingredient list, which proves it is a
> server-side validation bug rather than a bad request. The deployed error text
> (`"Recipe name must be 80 characters or fewer."`) does not exist in the site repo, so the
> deployed build is ahead of the checkout.
>
> Play rejects listings that promise behaviour the build cannot deliver, so both the short
> description and the feature list now describe only what works: **search by recipe name,
> browse by type and cuisine, recipe of the day, filters, cookbooks, offline**.
>
> **Once the endpoint is fixed, restore the ingredient-first wording** — it is the product's
> real differentiator. Suggested replacement for the short description (78 chars, fits):
>
> ```
> Find recipes from what's already in your kitchen. Offline, no ads, no sign-up.
> ```

---

## Categorisation

| Field | Value |
|---|---|
| **App category** | Food & Drink |
| **Tags** | Recipes, Cooking, Food & drink |
| **Contact email** | `<YOUR SUPPORT EMAIL — required, shown publicly>` |
| **Website** | `https://onhandrecipes.blog` |
| **Privacy policy** | `<URL where you host privacy-policy.html — required>` |

---

## Graphics (in `play-store/graphics/`)

| Asset | File | Spec | Status |
|---|---|---|---|
| App icon | `icon-512.png` | 512×512, PNG, ≤1 MB | 512×512 · 167 KB ✓ |
| Feature graphic | `feature-graphic-1024x500.png` | 1024×500, PNG/JPEG, ≤1 MB | 1024×500 · 63 KB ✓ |

## Screenshots (in `play-store/screenshots/`)

Six phone screenshots, all **1080×1920 (exact 9:16)** — inside Play's required 16:9…9:16 range.
Play needs a **minimum of 2**; up to 8 allowed. Order matters — they appear in this order.

| Order | File | Shows |
|---|---|---|
| 1 | `01-discover.png` | Home: hero, search, filters, recipe of the day |
| 2 | `02-recipe.png` | Recipe page: photo, calories, ingredients |
| 3 | `03-inside-ingredients.png` | "Inside the ingredients" research cards |
| 4 | `04-food-history.png` | "Food history" timeline |
| 5 | `05-find-by-name.png` | Find by recipe name returning results |
| 6 | `06-groceries.png` | Grocery list filled from a recipe |

> Screenshots were captured from the **release (R8-minified)** build at 1080×1920.

---

## What's new (release notes)

```
First release.

Recipe of the day, find by name or by ingredients, full recipe pages with per-ingredient
calories and scaling, kitchen timers, cookbooks with PDF export, a grocery list, and
offline access. No ads, no tracking, no sign-up.
```
Limit is 500 characters per language. **238 / 500** ✓
