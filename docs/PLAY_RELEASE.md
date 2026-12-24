# Publishing on Google Play

What the Play Console asks for, with the answers ready to paste, and what has to be true
of the build. The Data safety answers are in [data-safety.md](data-safety.md).

## 1. What the owner supplies

| Needed | Why |
|---|---|
| Access to the Play Console account (signed in in the browser) | To create the app, fill in the forms and upload the build |
| Whether the account is **personal** or **organisation** | A personal account made after 13 November 2023 must first run a closed test with 12 testers for 14 days in a row before Play allows a public release. An organisation account goes straight to review |
| For a personal account: the Gmail addresses of at least 12 people who will install the test build and keep it for 14 days | Play counts them; fewer than 12 on any day starts the 14 days again |
| A yes to creating the upload key on this PC, and a safe place for its password | Play only accepts a signed build. The key file and its password must be kept: an update needs the same key |
| Developer name and contact shown on the store | "Smartlab Global" and the support e-mail, unless told otherwise. A phone number and a physical address are also shown for accounts that earn money; this app is free |
| The Google Cloud project page, signed in | To register the released app for Google sign-in, with the fingerprint Play shows after the first upload |

## 2. The build

```sh
cd android
./gradlew :app:bundleRelease        # app/build/outputs/bundle/release/app-release.aab
```

- `keystore.properties` (outside Git) names the upload key; without it the bundle is unsigned.
- `gradle.properties` sets the live server and the Google web client ID.
- After the first upload, Play Console → Setup → App signing shows two SHA-256 and SHA-1
  fingerprints. The **app signing** SHA-1 goes into a new Android OAuth client
  (package `com.smartlab.deshbujhi`) in the Google Cloud project; without it Google sign-in
  fails in the app from Play. The **app signing** SHA-256 goes into `CERT_FINGERPRINTS`
  on the server, so shared links open the app without a chooser.

## 3. Store listing

**App name** (30): `দেশ বুঝি: আইন ও দপ্তর কুইজ` · English: `Desh Bujhi: Bangladesh Quiz`

**Short description** (80)

- bn: `খেলায় খেলায় বাংলাদেশের আইন, অধিকার আর সরকারি দপ্তর চিনুন। স্বাধীন অ্যাপ, সরকারি নয়।`
- en: `Learn Bangladesh's laws, rights and offices by playing. Independent, not official.`

**Full description, Bangla** (default language)

```
দেশ বুঝি একটি বাংলা কুইজ খেলা। খেলতে খেলতে জানুন বাংলাদেশের আইন, নাগরিক অধিকার আর কোন কাজে কোন সরকারি দপ্তরে যেতে হয়।

যা আছে
• ধাপে ধাপে লেভেল: জাতীয় প্রতীক, জরুরি নম্বর, মানচিত্র, ইতিহাস, সংবিধান, স্থানীয় সরকার ও আরও অনেক কিছু
• ছোট রাউন্ড: ১০টি প্রশ্ন, কয়েক মিনিটে শেষ
• প্রতিদিনের চ্যালেঞ্জ: সবার জন্য একই পাঁচটি প্রশ্ন
• বন্ধুর সাথে ডুয়েল, জেলার লিডারবোর্ড
• ক্লাসরুম: শিক্ষক ক্লাস খুলে লেভেল দিতে পারেন
• অফিস কার্ড: জন্ম নিবন্ধন, পাসপোর্ট, জমির কাগজ, কোন কাজ কোথায় হয়
• প্রতিটি উত্তরের সাথে ব্যাখ্যা ও সূত্র
• অ্যাকাউন্ট ছাড়াই খেলা শুরু করা যায়। বিজ্ঞাপন নেই।

দায়মুক্তি
দেশ বুঝি একটি স্বাধীন শিক্ষামূলক অ্যাপ। এটি বাংলাদেশ সরকার, কোনো সরকারি সংস্থা বা কোনো রাজনৈতিক দলের অ্যাপ নয় এবং তাদের প্রতিনিধিত্ব করে না। অ্যাপের তথ্য সাধারণ জ্ঞানের জন্য, এটি আইনি পরামর্শ নয়। আইন ও নিয়ম বদলাতে পারে; গুরুত্বপূর্ণ সিদ্ধান্তের আগে সংশ্লিষ্ট দপ্তর থেকে জেনে নিন।

তথ্যের সূত্র
প্রশ্নগুলো প্রকাশিত আইন ও সরকারি ওয়েবসাইট দেখে লেখা:
• বাংলাদেশের আইন (Laws of Bangladesh): https://bdlaws.minlaw.gov.bd
• গণপ্রজাতন্ত্রী বাংলাদেশের সংবিধান: https://bdlaws.minlaw.gov.bd/act-367.html
• বাংলাদেশ জাতীয় তথ্য বাতায়ন: https://bangladesh.gov.bd
প্রতিটি প্রশ্নের নিজের সূত্র উত্তর পর্যালোচনার পর্দায় দেখা যায়।

গোপনীয়তা নীতি: https://deshbujhi.mailyap.com/privacy/
```

**Full description, English**

```
Desh Bujhi is a quiz game in Bangla. Play to learn the laws of Bangladesh, the rights of a citizen, and which government office handles what.

What is inside
• Levels, step by step: national symbols, emergency numbers, the map, history, the Constitution, local government and more
• Short rounds: 10 questions, done in a few minutes
• A daily challenge: the same five questions for everyone
• Duels with friends and a leaderboard for your district
• Classroom: a teacher opens a class and sets levels
• Office cards: birth registration, passport, land records, where each task is done
• An explanation and a source with every answer
• Start without an account. No advertising.

Disclaimer
Desh Bujhi is an independent learning app. It is not an app of the Government of Bangladesh, of any government body or of any political party, and does not represent them. What the app tells you is general information and not legal advice. Laws and rules can change; before an important decision, confirm with the office concerned.

Sources of information
The questions are written from published laws and official websites:
• Laws of Bangladesh: https://bdlaws.minlaw.gov.bd
• The Constitution of the People's Republic of Bangladesh: https://bdlaws.minlaw.gov.bd/act-367.html
• Bangladesh National Portal: https://bangladesh.gov.bd
The source of each question is shown on the answer review screen.

Privacy policy: https://deshbujhi.mailyap.com/privacy/
```

**Graphics to make:** app icon 512 × 512 PNG, feature graphic 1024 × 500, and at least
four phone screenshots (home, a question, the answer review with its source, the Sources
screen with the disclaimer).

**Category:** Education (app, not game), so the listing is judged as a learning app.
**Tags:** Education, Trivia. **Contact e-mail:** the support address. **Website:** `https://deshbujhi.mailyap.com`.

## 4. App content declarations

| Form | Answer |
|---|---|
| Privacy policy | `https://deshbujhi.mailyap.com/privacy/` |
| App access | All functionality is available without special access: the app starts as a guest. Note for the reviewer below |
| Ads | No, the app contains no ads |
| Content rating (IARC questionnaire) | Category: Reference, News or Educational. No violence, sexuality, language, controlled substances or gambling. Users can interact (names, friend list, duels, classes): Yes. Shares the user's location: No. Digital purchases: No |
| Target audience | 13–15, 16–17 and 18 and over. Not designed for children under 13 |
| Data safety | See [data-safety.md](data-safety.md) |
| Government apps | "Is this app developed by or on behalf of a government?" No |
| News apps | No |
| Financial features | None |
| Health | None |
| Advertising ID | The app does not use an advertising ID |
| Account deletion | In the app: Settings → Delete account. On the web: `https://deshbujhi.mailyap.com/delete-account/` |

**Note for the reviewer**

```
No login is needed: the app creates a guest account on first start and every level, the daily challenge and the settings can be used at once. Google sign-in is optional and only keeps progress across phones.

The app is an independent educational quiz about the laws and public offices of Bangladesh. It is not affiliated with any government body. The disclaimer and the official sources are in Settings → Sources and disclaimer, on the first screen of the app, and in the store description. Every answer on the review screen names its official source with a link.

Users can report and block other players from a player's profile, and report any question from the review screen.
```

## 5. How the app meets the policies

| Policy | In the app |
|---|---|
| Target API level | `targetSdk 37`; Play asks for 36 or higher for new apps since 31 August 2026 |
| Government information (Misleading claims) | Disclaimer on the start screen, on Settings → Sources and disclaimer and in the listing; the official portals are linked on the Sources screen; each answer and each office card names its source |
| User data | Privacy policy and terms inside the app (Settings, and linked where the player signs in) and on the web; Data safety form matches the policy |
| Account deletion | In the app and on the web |
| User-generated content | Names filtered, players can be reported and blocked, admins can rename or ban; terms of use forbid abuse |
| Permissions | Internet and notifications only; notifications are asked for in context |
| Families | Not directed at children; rated for 13 and over; no ads |
| 16 KB page size | No native code of our own; two small AndroidX libraries travel with the app. Play Console reports the result on upload |
| Encryption | HTTPS only |

## 6. Order of work

1. Create the upload key, build the signed bundle.
2. Create the app in Play Console (default language Bangla, free, app).
3. Upload to **Internal testing** first; install from Play on a real phone.
4. Register the Play signing fingerprints (section 2), then check Google sign-in and a shared link from the Play install.
5. Fill in sections 3 and 4.
6. Personal account: closed test with 12 testers for 14 days, then apply for production. Organisation account: send to production review.
7. Staged rollout: 10%, 50%, 100%.
