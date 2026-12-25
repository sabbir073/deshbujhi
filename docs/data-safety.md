# Data safety form

The answers for Play Console → App content → Data safety. They describe what the app and
the server really do, and say the same as the privacy policy (`web/src/pages.mjs`). When
the app starts to send something new, change this page, the policy and the form together.

## The first questions

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | Yes |
| Is all of the user data collected by your app encrypted in transit? | Yes (HTTPS only; the release build refuses plain HTTP) |
| Which methods of account creation does your app support? | "OAuth" (Google) and "Other" (a guest account made on first start, with no details) |
| Do you provide a way for users to request that their data is deleted? | Yes |
| Delete account URL | `https://deshbujhi.mailyap.com/delete-account/` |

## Data types

"Shared" is No for every row. Google (sign-in, push delivery) and the hosting provider act
as service providers, which the form does not count as sharing. Nothing goes to an
advertising or analytics company.

| Data type | Collected | Required or optional | Purposes | What it is |
|---|---|---|---|---|
| Personal info → Name | Yes | Optional | App functionality, Account management | The name from Google and the name and username the player picks |
| Personal info → Email address | Yes | Optional (only with Google sign-in) | Account management | Never shown to other players |
| Personal info → User IDs | Yes | Required | App functionality, Account management | The account number, the Google account identifier, the friend code |
| Location → Approximate location | Yes | Optional | App functionality | The district and kind of area the player chooses in the profile. For the living sky the phone finds the nearest district by itself and sends only that. Farther than about 120 km from Bangladesh it sends its location rounded to about 50 km. Our server asks MET Norway for the weather of that area without saying who asked, and does not write the area to the account |
| Photos and videos → Photos | Yes | Optional | App functionality | One picture the player picks for the profile, with the photo picker. Drawn again as a small JPEG, without the details in the file |
| App activity → App interactions | Yes | Required | App functionality, Analytics | Answers, scores, rounds played, screens opened. Kept on our own server |
| App activity → Other user-generated content | Yes | Optional | App functionality | Class names, reports about a question or a player, and the results the player shares by link |
| App info and performance → Crash logs | Yes | Required | Analytics | Sent to our own error tracker, and only when the build has its address |
| App info and performance → Diagnostics | Yes | Required | Analytics | Phone model, Android version, app version, language |
| Device or other IDs | Yes | Required | App functionality, Fraud prevention | A random number for the install, and the push token when notifications are on |

Not collected: precise location, phone number, address, contacts, videos, audio,
files, calendar, messages, health, financial information, web history, the advertising ID.

For every collected type: processed ephemerally = No; users can ask for deletion = Yes.

## What backs each answer

- Permissions in the released app: `INTERNET`, `POST_NOTIFICATIONS`,
  `POST_PROMOTED_NOTIFICATIONS` (the clock of a round, Android 16),
  `ACCESS_COARSE_LOCATION` (the living sky, only while the app is open), and the ones the
  libraries add: `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` and
  `FOREGROUND_SERVICE` (the daily reminder), `com.google.android.c2dm.permission.RECEIVE`
  (push), `USE_BIOMETRIC` and `USE_FINGERPRINT` (Google's sign-in sheet). None of them
  shows a prompt except notifications and approximate location. No precise or background
  location, contacts, storage, camera
  or advertising ID permission. Check with
  `aapt2 dump permissions app/build/outputs/apk/release/app-release.apk`.
- The only third-party code that talks to a server is Google Sign-In (Credential Manager)
  and Firebase Cloud Messaging. There is no Firebase Analytics and no Crashlytics.
- Account deletion: Settings → Delete account in the app, and the web page above.
