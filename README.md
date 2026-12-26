# Recipe Repo

A shared grocery list and recipe library for the household. The app opens on the grocery list: add items by typing (several at once, separated by commas) or by tapping common items, and check them off in the store. In Recipes, sort and filter your recipes, pick what you want to cook, and their ingredients join the same list, grouped by store section.

The app is a single page, `index.html`, with no build step. Recipes and the grocery list are stored in Cloud Firestore behind Google sign-in, so everyone with access sees the same data. It can be installed from the browser on Android and iPhone (a Progressive Web App), and it is also built as a native Android app with Capacitor (see [Android app](#android-app-capacitor)).

## Features

- **Recipe library** with a meal type (Breakfast, Lunch, Dinner, Side, Dessert, Snack), cuisine, tags, servings, time, steps and a source link.
- **Photos.** A recipe's photo shows on its card and at the top of the recipe. The app keeps only the picture's web address and shows it straight from the recipe site: nothing is uploaded, so it's free, but a picture disappears if the site removes it. Imported recipes get the page's photo automatically; in **Edit**, the **Photo** field takes the address of any picture (long-press a picture in your browser and copy its address). In the Android app, **Get photos** (below the recipes) adds photos to recipes you saved with a link before; pages that refuse the app or have no photo are skipped and not offered again on that phone.
- **Filters and search** by meal, cuisine, tag, recipe name or ingredient. The **Meal**, **Cuisine**, **Tags** and **Show & sort** sections start collapsed; tap one to open it. A collapsed section still shows what's picked, like "Meal: Dinner".
- **Ingredient parsing.** Enter ingredients one per line (`1 1/2 lb chicken thighs`, `3 cloves garlic, minced`, `Salt`). The amount and unit are read from the start of each line. Extra measurements go in the note, so `1½ cups plus 1 Tbsp. (200 g) flour`, `200g / 6 oz chicken` and `1/2 to 2/3 cup water` are listed as flour, chicken and water.
- **Meal picking with servings.** Change servings per meal and the amounts scale.
- **Combined grocery list.** Matching ingredients across meals are added together and grouped by aisle (Produce, Meat & Fish, Dairy & Eggs, Bakery, Pantry, Spices, Frozen, Other). Check items off while shopping and add extras.
- **Sharing.** Copy the list, open it in your email or Messages app, or save it as a `.txt` file.
- **Unit combining.** Teaspoons, tablespoons and cups of the same ingredient are added together (2 tbsp + ½ cup olive oil → ½ cup + 2 tbsp), as are ounces and pounds, grams and kilograms, and milliliters and liters.
- **Checked section.** Checking an item moves it to a **Checked** section at the bottom of the list (uncheck to move it back). **Clear checked** takes everything you've bought off the list, with Undo.
- **Clear list.** After a trip, **Clear list** (tap twice) empties the whole list: added items, recipe ingredients and picked meals, with Undo. When everything is checked off, a **Done shopping** button does the same. Common items, regulars and staples stay.
- **Edit the list.** Every item has ✎ (edit) and ✕ (remove, with Undo). Edit an item's name or amount ("2 lb bananas"); editing a recipe ingredient turns it into your own item. Removed recipe items can be put back.
- **Ranges and optional items.** Amounts like "1 ½–2 ½ cups" or "2 to 3" show as ranges in the recipe, and the grocery list uses the larger amount. Ingredients under a heading containing "Optional" (or marked optional) are labeled optional on the list.
- **Pantry staples.** Items you always have (salt, black pepper, olive oil and peanut butter by default) move to a "Probably have already" section and stay off the copied list, which ends with a reminder to check them. Edit the staples at the bottom of the list.
- **Backup and restore.** **Back up recipes** saves every recipe to a `.json` file. **Restore from backup** loads one back, adding new recipes and replacing ones with the same id. Recipes not in the file are kept.
- **Share recipes into the app.** On Android, tap **Share** on a recipe page in Chrome (or any app) and pick **Recipe Repo**. In the Android app, it reads the page and opens a new recipe with the name, ingredients, steps, servings, time, cuisine, meal type, diet tags (Vegan, Vegetarian, Gluten-free) and photo filled in, for you to check and save. The cuisine is matched to one you already use ("asian-inspired" becomes your "Asian"). This works on sites that describe their recipe for search engines (schema.org Recipe data, in JSON-LD or the older microdata form), which is most of them; some sites refuse apps (Allrecipes, Serious Eats, Simply Recipes, Budget Bytes and Food Network did in testing), and then you get the name and link as before. For a recipe already saved with just a link, **Edit → Fill in from the link** does the same (meal type only for a new recipe; it asks before replacing ingredients or steps you've entered). On the website and iPhone, sharing fills in only the name and link. Sharing a link you already saved opens that recipe instead. Pasted ingredient lists from recipe sites (checkbox glyphs, bullets, numbering) are cleaned up automatically.
- **Formatted ingredients and steps.** Bulleted, numbered or checkbox lists paste in cleanly. In either field, a line ending in a colon ("For the sauce:") becomes a section heading; headings never reach the grocery list. Each step line becomes a numbered step you can tap to mark done. Lines starting with "Tip:", "Note:", "To store:" and similar are highlighted, `**bold**` and `*italic*` work, and cooking times and oven temperatures stand out. The recipe form has buttons for each.
- **What can we make?** In **Recipes**, open **Show & sort**, tap **🧺 What can we make?** and add what you have, by typing ("chicken, rice, spinach") or tapping the suggested ingredients your recipes use most. Recipes that use something you have are listed, and each card says what you have and what you'd need. Your staples (the "Probably have already" list on the grocery list), optional ingredients and water don't count, nor do spices and baking basics while **We have spices and baking basics** is ticked. A name covers more specific versions of itself ("chicken" covers chicken thighs, "onion" covers red onions) but not a different ingredient (chicken broth, green onions, brown sugar, coconut milk). Recipes where you have the biggest share of the ingredients come first. **+ Add 3 missing** on a card puts only the ingredients you lack on the grocery list; the meal there shows how many were left out, and **Add them** brings them back. A recipe opened from this view offers both **+ Add 3 missing** and **+ Add everything**. If something the new meal needs was already ticked off or removed for another meal, it comes back with only the new meal's amount. The list and the spices setting are shared by both phones, like the grocery list; **Clear the list** empties it (with Undo). A staple counts only for that ingredient itself: "pepper" covers black pepper but not bell peppers, which stay on the grocery list.
- **Cook mode.** **▶ Start cooking** on a recipe opens a full-screen, one-step-at-a-time view with large text: first a checklist to get the ingredients out, then each step with the ingredients it mentions (scaled to the servings you chose), tips, and its times as big timer buttons, then **We made this today** (with Undo). Move with **Next**/**Previous**, a swipe, or the arrow keys; the screen stays on, and closing and reopening it picks up at the same step (once you reach the end, it starts over next time). The ingredients per step are matched from the words in the step, so "Combine everything" lists whatever earlier steps haven't used and "the spices" lists the spice-aisle ingredients; an odd step may miss one.
- **Cooking timers.** Tap any highlighted time in the steps ("8 minutes", "3–4 hours") to start a countdown; ranges start at the shorter time. Timers float at the bottom of the screen with pause, +1 min and cancel, keep running if you close the recipe or the app, and beep, vibrate and (in the installed app) notify when done.
- **Scale while you cook.** The open recipe has its own servings control; amounts are recalculated and re-expressed in sensible units. If the meal is on the grocery list, one tap applies the new servings there too.
- **Ratings and notes.** Give each recipe 1–5 stars and a "next time" note from the recipe view. Both show on the recipe cards and are kept through edits and backups.
- **Favorites and "last made".** Heart a recipe from its card or recipe view. **✓ We made this today** records when you cooked it (with Undo), and cards show "Made 2 weeks ago" or "Not made yet". Filter to favorites or never-made recipes, and sort by A–Z, favorites, not made in a while, recently made, top rated or newest.
- **What's for dinner?** Picks a recipe from whatever is currently showing, leaning toward favorites, higher ratings and things you haven't made lately. **Pick another** rolls again without repeats.
- **Common items.** A panel, collapsed until you tap it, of everyday groceries (bananas, milk, coffee, greens, tomatoes, cucumbers, household basics and more), grouped by store section. Tap to add to the list, tap again to take it off. **Edit common items** adds your own, removes ones you don't buy, or resets to the defaults. Extras you add are sorted into their store section too.
- **Regulars.** Extras you add to the grocery list are remembered; the most frequent show as one-tap chips under **Regulars**, which also starts collapsed. **Edit** lets you forget ones you no longer buy.
- **Undo and Recently deleted.** Deleting a recipe moves it to **Recently deleted** at the bottom of the Recipes screen, with an Undo right after. Restore it any time within 30 days, or delete it forever. **Clear all meals** can be undone too.
- **Keep screen on.** A toggle on each recipe stops the phone from going dark while you cook (Android Chrome and most desktop browsers).

## Running it

Serve the folder from any static host over HTTPS. With GitHub Pages: **Settings → Pages → Deploy from a branch → `main` / root**. The site appears at `https://<user>.github.io/reciperepo/`.

You can also open `index.html` directly from disk, but installing and offline use need it to be served.

## Installing on Android

1. Open the site in **Chrome** on the phone.
2. Tap **Install app** in the app's header. If the button doesn't appear, use Chrome's menu (⋮) → **Add to Home screen** → **Install**.
3. Open **Recipe Repo** from the home screen. It runs full-screen, works offline, and long-pressing the icon offers a shortcut straight to Recipes.

App files:

| File | Purpose |
| --- | --- |
| `manifest.webmanifest` | App name, colors, icons and the grocery-list shortcut |
| `sw.js` | Service worker that caches the app so it opens offline |
| `icons/` | Home-screen, maskable and favicon icons |
| `firebase-store.js` | Connects to Firestore and Google sign-in |
| `firestore.rules` | Security rules: who can read and write the data |

When you change `index.html` or the icons, bump `VERSION` in `sw.js` so installed copies refresh their cache. Installed apps check for a new version each time they open with a connection.

## Android app (Capacitor)

The same `index.html` also ships as a real Android app, built with [Capacitor](https://capacitorjs.com). It uses the same Firestore data, so the app, the website and an iPhone home-screen copy all stay in sync. Inside the app:

- **Timers ring like a kitchen timer**, even when the app is closed or the phone is locked: the app's own loud beeping on the alarm channel, at full alarm volume (your previous alarm volume is put back afterwards), with vibration, until you tap **Stop**, open the app or dismiss the timer (at most 10 minutes). A timer that ends while the app is on screen rings the same way. It plays on silent, and alarms get through Do Not Disturb unless you've turned that off.
  - The first timer asks for notification permission.
  - **Allow "Alarms & reminders"** (the timer panel shows an **Allow alarms** button until you do). Android 14+ has it off by default, and without it Android won't let a closed app start the loud ring: timers then ring up to a minute late, as a repeating notification at your current alarm volume.
  - While a timer runs, Android shows the alarm-clock icon in the status bar.
- **Back** closes an open recipe or form, then returns to the grocery list, then leaves the app.
- **Share** a recipe page from Chrome or any app into Recipe Repo.
- **Share…** on the grocery list, and **Back up recipes**, open Android's share sheet (Messages, Gmail, Drive, Files…).
- **Keep screen on** works through a native plugin.
- Google sign-in uses Android's own account picker.

All app-only code in `index.html` and `firebase-store.js` checks `window.Capacitor`, so the website works without it. Closing a recipe form with unsaved changes asks first, in the app and on the website.

| File | Purpose |
| --- | --- |
| `capacitor.config.json` | App id (`com.reciperepo.app`), name and plugin settings |
| `scripts/build-native.mjs` | Builds `www/` (the copy inside the app), bundles the Firebase SDK so the app opens offline, and checks it's the same Firebase version the website loads |
| `android/` | The Android Studio project. App-specific native code is in `android/app/src/main/java/com/reciperepo/app/`: `ShareIntentPlugin` (shared links), `TimerAlarmPlugin`, `TimerAlarms`, `TimerAlarmReceiver` and `TimerRingService` (timer alarms; the sound is `res/raw/timer_beeps.wav`) |
| `assets/` | Source images for the launcher icon and splash screen |

The Firebase SDK version appears twice: in the gstatic URLs in `firebase-store.js` (website) and as `firebase` in `package.json` (app). Change both together; `npm run android` stops if they differ.

### One-time setup

1. **Node 24.** Capacitor needs Node 24 or newer (`.nvmrc` says 24, and `npm install` refuses older versions). With Homebrew: `brew install node@24`, then put it first in your `PATH` for this project:

   ```bash
   export PATH="/opt/homebrew/opt/node@24/bin:$PATH"
   ```

2. **Android Studio.** Its bundled Java runs Gradle; Gradle downloads the Java 21 that one plugin asks for by itself. For command-line builds, point `JAVA_HOME` at it:

   ```bash
   export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
   ```

3. **Firebase.** In the Firebase console, open Project settings → **Your apps → Android app** (package name `com.reciperepo.app`; add it if it isn't there). Under **SHA certificate fingerprints**, add the SHA-1 of **every key you build with**: the release key (see below) and, for development, this computer's debug key:

   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android | grep SHA1
   ```

   The debug key is different on every computer, so a debug build from another machine can't sign in until its SHA-1 is added too. Then download `google-services.json` again (it changes when you add fingerprints) and put it in `android/app/`. The build stops with a clear message if the file is missing: without it the app would crash on launch. If sign-in fails with "error 10", a fingerprint is missing or the file is out of date.

### Build and run

```bash
npm install
npm run android        # builds www/ and copies it into the Android project
npm run android:open   # opens Android Studio: press Run with a phone plugged in (USB debugging on)
```

Or build a debug APK from the command line:

```bash
npm run android:apk    # android/app/build/outputs/apk/debug/app-debug.apk
```

After changing `index.html` or `firebase-store.js`, run `npm run android` again and reinstall. The website still updates on its own when you push.

### Release builds

Install release builds on the family's phones: they're smaller, and they're signed with one key you keep, so updates install over the old version from any computer.

1. Create a key once, and **back up the file and passwords**: an app signed with a lost key can't be updated, only uninstalled and reinstalled.

   ```bash
   keytool -genkeypair -v -keystore android/recipe-repo-release.jks -alias reciperepo -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Create `android/keystore.properties` (it and `*.jks` are gitignored):

   ```properties
   storeFile=recipe-repo-release.jks
   storePassword=…
   keyAlias=reciperepo
   keyPassword=…
   ```

3. Add the release key's SHA-1 in Firebase (`keytool -list -v -keystore android/recipe-repo-release.jks -alias reciperepo | grep SHA1`) and download `google-services.json` again.
4. Build: `npm run android:release` gives `android/app/build/outputs/apk/release/app-release.apk`. For each update, raise `versionCode` in `android/app/build.gradle`.

To hand the app to family, send them the APK, or use a Play Console **internal testing** track, which skips the closed-test requirement for new personal accounts. The app doesn't use permissions Play restricts to alarm-clock apps.

### iPhone

There's no iOS build yet. On an iPhone, open the website in **Safari → Share → Add to Home Screen**; it runs full-screen with the same data. The grocery list's **Share…** button opens the iPhone share sheet. Timers ring only while the app is open. Capacitor can build an iOS app from this same code: `npm install @capacitor/ios`, then `npm run cap -- add ios` (with Node 24 as above), then Firebase's `GoogleService-Info.plist`, and the timer alarm would need an iOS version of `TimerAlarmPlugin`. That needs Xcode and, to avoid reinstalling every 7 days, a paid Apple developer account.

## Where data is saved

| Where it runs | Storage |
| --- | --- |
| Hosted app and installed Android app | **Cloud Firestore** (project `recipe-repo-fdbf0`). Sign in with Google; only the accounts listed in `firestore.rules` can read or write. A copy is kept on each device, so the app works offline and syncs when it reconnects. |
| Opened without a Firebase config | The browser's `localStorage`, on that device only. Five example recipes are loaded the first time. |
| claude.ai artifact | The artifact's own shared database. It is separate from Firestore. |

Data layout in Firestore:

- `recipes/{id}`: one document per recipe (title, mealType, cuisine, tags, servings, time, ingredients, steps, source)
- `plan/current`: picked meals, checked-off items, extras and pantry staples

## Firebase setup

The config in `index.html` (`window.FIREBASE_CONFIG`) is meant to be public; the security rules protect the data.

1. **Firestore rules:** copy `firestore.rules` into Firebase console → Firestore Database → **Rules** and click **Publish**. To give someone access, add their Google email to the list in the console and publish again. The copy in this repo uses placeholder emails so real addresses stay out of a public repo.
2. **Sign-in:** Authentication → Sign-in method → **Google** must be enabled.
3. **Authorized domains:** Authentication → Settings → Authorized domains must include the site's domain (for example `kamal89.github.io`).

Use **Back up recipes** now and then; a backup file can be restored into any copy of the app.

## Customizing

All logic is in the `<script>` at the bottom of `index.html`:

- `MEALS` and `TAGS` set the default meal types and suggested tags.
- `AISLES` maps keywords to store sections. Add words to a pattern to change where an ingredient is sorted.
- `UNITS` lists the units the parser recognizes.
