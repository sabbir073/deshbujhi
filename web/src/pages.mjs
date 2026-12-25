// What every page says, in Bangla and in English.
//
// The privacy policy describes what the app and the server really do. When either changes
// what it stores or sends, change the policy with it and move policy_date in site.json.
import { escapeHtml, href } from "./layout.mjs";

const day = {
  bn: new Intl.DateTimeFormat("bn-BD", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" }),
  en: new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" }),
};

function policyDate(site, lang) {
  return day[lang].format(new Date(`${site.policy_date}T00:00:00Z`));
}

function mail(site) {
  const address = escapeHtml(site.support_email);
  return `<a href="mailto:${address}">${address}</a>`;
}

// ---- Home -------------------------------------------------------------------

const features = {
  bn: [
    ["ধাপে ধাপে লেভেল", "জরুরি সেবা থেকে ভূমি, ভোক্তা অধিকার, সড়ক নিরাপত্তা। প্রতিটি লেভেলে ছোট ছোট রাউন্ড।"],
    ["কোন কাজে কোন অফিস", "জন্ম নিবন্ধন, পাসপোর্ট, জমির খতিয়ান: কোথায় যেতে হবে তা অফিস কার্ডে জমা হয়।"],
    ["প্রতিদিনের চ্যালেঞ্জ", "সবার জন্য একই পাঁচটি প্রশ্ন। স্ট্রিক ধরে রাখুন, ব্যাজ জিতুন।"],
    ["বন্ধুর সাথে ডুয়েল", "একটি লিংক পাঠান, একই প্রশ্নে কে বেশি জানে দেখুন।"],
    ["ক্লাসরুম", "টিচার ক্লাস খুলে লেভেল দিতে পারেন, স্টুডেন্টরা কোড দিয়ে যোগ দেয়।"],
    ["প্রতিটি উত্তরের সূত্র", "প্রতিটি প্রশ্নের সাথে সরকারি আইন বা অফিসের সূত্র দেখানো হয়।"],
  ],
  en: [
    ["Levels, step by step", "From emergency services to land, consumer rights and road safety. Every level is a few short rounds."],
    ["Which office does what", "Birth registration, passport, land records: where to go is collected on office cards."],
    ["A daily challenge", "The same five questions for everyone. Keep your streak and win badges."],
    ["Duels with friends", "Send a link and see who knows more on the same questions."],
    ["Classroom", "A teacher opens a class and sets levels. Students join with a code."],
    ["A source for every answer", "Every question shows the official law or office it rests on."],
  ],
};

function home(site, lang) {
  const bn = lang === "bn";
  const cards = features[lang].map(([title, text]) => `<li><h3>${title}</h3><p>${text}</p></li>`).join("\n      ");
  return `<section class="hero">
  <div class="hero-text">
    <h1>${bn ? "দেশ বুঝি" : "Desh Bujhi"}</h1>
    <p class="tagline">${bn ? "খেলতে খেলতে আইন আর অফিস চিনুন" : "Learn the laws and offices by playing"}</p>
    <p>${
      bn
        ? "বাংলাদেশের আইন, নাগরিক অধিকার আর সরকারি অফিস নিয়ে বাংলায় একটি কুইজ খেলা। অ্যাকাউন্ট ছাড়াই খেলা শুরু করা যায়।"
        : "A quiz game in Bangla about the laws, citizens' rights and government offices of Bangladesh. You can start playing without an account."
    }</p>
    <a class="button gold" href="${site.play_url}">${bn ? "Google Play থেকে নিন" : "Get it on Google Play"}</a>
    <p class="note">${bn ? "স্বাধীন শিক্ষামূলক অ্যাপ · সরকারি নয়" : "Independent learning app · not a government app"}</p>
  </div>
  <img class="hero-art" src="/mascot.svg" alt="${bn ? "দোয়েল, দেশ বুঝির সঙ্গী" : "Doyel, the mascot of Desh Bujhi"}" width="220" height="220">
</section>
<section class="band">
  <h2>${bn ? "অ্যাপে যা আছে" : "What is in the app"}</h2>
  <ul class="features">
      ${cards}
  </ul>
</section>
<section class="band plain">
  <h2>${bn ? "তথ্য কোথা থেকে আসে" : "Where the information comes from"}</h2>
  <p>${
    bn
      ? `প্রশ্নগুলো বাংলাদেশের প্রকাশিত আইন ও সরকারি অফিসের ওয়েবসাইট দেখে লেখা, আর খেলায় আসার আগে আলাদা একজন মিলিয়ে দেখেন। দেশ বুঝি কোনো সরকারি সংস্থা বা রাজনৈতিক দলের অ্যাপ নয়, এবং এটি আইনি পরামর্শ নয়। <a href="${href("sources", lang)}">সূত্র ও দায়মুক্তি</a> পাতায় বিস্তারিত আছে।`
      : `The questions are written from the published laws of Bangladesh and the websites of government offices, and a second person checks each one before it enters the game. Desh Bujhi is not the app of any government body or political party, and it is not legal advice. See <a href="${href("sources", lang)}">Sources and disclaimer</a> for more.`
  }</p>
</section>`;
}

// ---- Privacy policy -----------------------------------------------------------

function privacy(site, lang) {
  const publisher = escapeHtml(site.publisher);
  if (lang === "bn") {
    return `<h1>গোপনীয়তা নীতি</h1>
<p class="dated">সর্বশেষ হালনাগাদ: ${policyDate(site, lang)}</p>
<p>দেশ বুঝি অ্যাপ ও এই ওয়েবসাইট চালায় ${publisher}। এই পাতায় বলা আছে আমরা কোন তথ্য রাখি, কেন রাখি, কার সাথে ভাগ করি আর আপনি কীভাবে তা মুছতে পারেন। প্রশ্ন থাকলে লিখুন: ${mail(site)}।</p>

<h2>আমরা যে তথ্য রাখি</h2>
<h3>অ্যাকাউন্ট</h3>
<ul>
  <li><strong>গেস্ট হিসেবে খেললে:</strong> আপনার জন্য একটি এলোমেলো অ্যাকাউন্ট নম্বর তৈরি হয়। নাম, ইমেইল বা ফোন নম্বর লাগে না।</li>
  <li><strong>Google দিয়ে সাইন ইন করলে:</strong> Google আমাদের আপনার Google অ্যাকাউন্টের পরিচয় নম্বর, ইমেইল ঠিকানা ও নাম দেয়। পাসওয়ার্ড আমরা কখনো পাই না।</li>
</ul>
<h3>প্রোফাইল</h3>
<p>আপনি যে নাম, ইউজারনেম ও অ্যাভাটার বেছে নেন, চাইলে আপনার নিজের একটি ছবি, আর চাইলে আপনার জেলা ও এলাকার ধরন (সিটি কর্পোরেশন, পৌরসভা বা ইউনিয়ন)। জেলা দিলে জেলার লিডারবোর্ডে আপনাকে দেখানো হয় এবং এলাকা অনুযায়ী সঠিক উত্তর মেলানো যায়।</p>
<h3>ছবি</h3>
<p>অ্যাভাটারের বদলে নিজের ছবি দিলে শুধু আপনার বেছে নেওয়া ছবিটিই অ্যাপ পায়, গ্যালারির বাকি ছবি নয়। ছবিটি ছোট করে আবার আঁকা হয়, তাই ছবির ভেতরে লেখা জায়গা বা সময় আমাদের কাছে থাকে না। ছবি বদলালে বা সরালে আগেরটি মুছে যায়।</p>
<h3>শেয়ার করা লিংক</h3>
<p>আপনি ফল, ব্যাজ বা প্রোফাইল শেয়ার করলে একটি লিংক তৈরি হয়। কী শেয়ার করলেন আর তার ফল আমরা রাখি, যাতে লিংকটি খোলে।</p>
<h3>আনুমানিক অবস্থান</h3>
<p>আকাশ আপনার এলাকার সাথে মেলাতে চাইলে অ্যাপ ফোনের আনুমানিক অবস্থান দেখার অনুমতি চায়।</p>
<ul>
  <li><strong>বাংলাদেশের ভেতরে বা সীমান্তের কাছে:</strong> ফোন নিজেই কাছের জেলা খুঁজে নেয়। আবহাওয়া জানতে আমাদের সার্ভারে শুধু জেলাটি যায়, অবস্থান যায় না।</li>
  <li><strong>বাংলাদেশের বাইরে, সীমান্ত থেকে দূরে:</strong> অবস্থানটি প্রায় ৫০ কিলোমিটারের একটি এলাকায় বদলে নিয়ে আমাদের সার্ভারে পাঠানো হয়। সার্ভার ওই এলাকার আবহাওয়া নরওয়ের আবহাওয়া অফিস (MET Norway) থেকে জেনে নেয়, আপনার সম্পর্কে কিছু না জানিয়ে।</li>
</ul>
<p>এই জেলা বা এলাকা আপনার অ্যাকাউন্টে লেখা হয় না। অনুমতি না দিলেও খেলা যায়, তখন জেলা নিজে বেছে নিতে পারেন। দেওয়া অনুমতি ফোনের সেটিংস থেকে যেকোনো সময় ফিরিয়ে নেওয়া যায়।</p>
<h3>খেলার তথ্য</h3>
<p>আপনার উত্তর, স্কোর, XP, কয়েন, স্ট্রিক, ব্যাজ, লিডারবোর্ডের অবস্থান, ডুয়েল, বন্ধু তালিকা, ক্লাসের সদস্যপদ, আর কোনো প্রশ্ন বা প্লেয়ার নিয়ে আপনার পাঠানো রিপোর্ট।</p>
<h3>ডিভাইস</h3>
<p>অ্যাপের এই ইনস্টলের একটি এলোমেলো নম্বর, ফোনের মডেল, অ্যান্ড্রয়েড সংস্করণ, অ্যাপের সংস্করণ ও ভাষা। নোটিফিকেশন চালু থাকলে নোটিফিকেশন পাঠানোর একটি টোকেন।</p>
<h3>ব্যবহার ও ত্রুটির তথ্য</h3>
<p>কোন পর্দা খোলা হলো বা কোন রাউন্ড শেষ হলো, এমন সাধারণ ঘটনা এবং অ্যাপ বন্ধ হয়ে গেলে তার কারিগরি বিবরণ। এগুলো আমাদের নিজেদের সার্ভারে যায়, কোনো বিজ্ঞাপন বা বিশ্লেষণ কোম্পানির কাছে নয়।</p>

<h2>আমরা যা নিই না</h2>
<p>আপনার সঠিক অবস্থান, কনট্যাক্ট, গ্যালারি, ফাইল, মাইক্রোফোন, ক্যামেরা বা বিজ্ঞাপন আইডি আমরা নিই না। অ্যাপে কোনো বিজ্ঞাপন নেই। আমরা আপনার তথ্য বিক্রি করি না।</p>

<h2>তথ্য কী কাজে লাগে</h2>
<ul>
  <li>খেলা চালানো এবং আপনার প্রোগ্রেস ধরে রাখা, নতুন ফোনেও।</li>
  <li>লিডারবোর্ড, ডুয়েল, বন্ধু ও ক্লাসরুম দেখানো।</li>
  <li>আপনার চালু রাখা নোটিফিকেশন পাঠানো।</li>
  <li>ভুল প্রশ্ন ঠিক করা, অ্যাপের ত্রুটি সারানো এবং প্রতারণা ঠেকানো।</li>
</ul>

<h2>অন্যরা যা দেখতে পায়</h2>
<p>অন্য প্লেয়াররা আপনার নাম, ইউজারনেম, অ্যাভাটার বা ছবি, জেলা, লেভেল, XP, ব্যাজ ও লিডারবোর্ডের অবস্থান দেখতে পায়। আপনি কোনো ক্লাসে যোগ দিলে সেই ক্লাসের টিচার আপনার প্রোগ্রেস দেখেন। আপনার ইমেইল ঠিকানা কাউকে দেখানো হয় না।</p>
<p>আপনি কোনো লিংক শেয়ার করলে যার কাছে লিংকটি আছে সে অ্যাপ ছাড়াও আপনার নাম, অ্যাভাটার বা ছবি আর শেয়ার করা ফল দেখতে পায়। অ্যাকাউন্ট মুছলে লিংকটিও বন্ধ হয়ে যায়, তবে যে অ্যাপে পাঠিয়েছেন সেটি প্রিভিউয়ের ছবি নিজের কাছে রেখে দিতে পারে।</p>
<p>জেলার ম্যাপে শুধু জেলার মোট আলো দেখা যায়, কোনো প্লেয়ারের নাম নয়।</p>

<h2>কার সাথে ভাগ করা হয়</h2>
<ul>
  <li><strong>Google:</strong> সাইন ইনের জন্য Google Sign-In এবং নোটিফিকেশন পৌঁছাতে Firebase Cloud Messaging ব্যবহার হয়।</li>
  <li><strong>সার্ভার ভাড়া দেওয়া প্রতিষ্ঠান:</strong> আমাদের সার্ভার যেখানে চলে। তারা আমাদের নির্দেশ ছাড়া তথ্য ব্যবহার করতে পারে না।</li>
  <li><strong>আইনের প্রয়োজনে:</strong> আদালত বা আইন বাধ্য করলে।</li>
</ul>
<p>এর বাইরে কারো সাথে আপনার তথ্য ভাগ করা হয় না। আবহাওয়ার খবর আমাদের সার্ভার নরওয়ের আবহাওয়া অফিস (MET Norway) থেকে আনে। সার্ভার সেখানে শুধু কোনো জেলা বা প্রায় ৫০ কিলোমিটারের এলাকার কথা জানায়, কে জানতে চেয়েছে তা জানায় না।</p>

<h2>নিরাপত্তা</h2>
<p>অ্যাপ ও সার্ভারের মধ্যে সব তথ্য এনক্রিপ্ট করা সংযোগে (HTTPS) যায়। সার্ভারে শুধু প্রয়োজনীয় ব্যক্তিরা ঢুকতে পারেন, এবং তাঁদের প্রতিটি কাজের রেকর্ড থাকে।</p>

<h2>কতদিন রাখা হয়</h2>
<ul>
  <li>অ্যাকাউন্ট থাকা পর্যন্ত আপনার তথ্য রাখা হয়।</li>
  <li>গেস্ট অ্যাকাউন্টে ১৮০ দিন অ্যাপ না খুললে অ্যাকাউন্টটি নিজে থেকেই মুছে যায়।</li>
  <li>অ্যাকাউন্ট মুছলে তা সাথে সাথে লিডারবোর্ড ও অন্যদের চোখ থেকে সরে যায়। Google অ্যাকাউন্ট দিয়ে খোলা হলে ৭ দিন পর সব তথ্য স্থায়ীভাবে মুছে ফেলা হয়; এর মধ্যে আবার সাইন ইন করলে অ্যাকাউন্ট ফিরে পাওয়া যায়। গেস্ট অ্যাকাউন্ট সাথে সাথেই মুছে যায়।</li>
  <li>কোন প্রশ্নের কতগুলো উত্তর সঠিক হয়েছে, এমন মোট হিসাব থেকে যায়, কারণ তা থেকে কাউকে চেনা যায় না।</li>
</ul>

<h2>আপনার হাতে যা আছে</h2>
<ul>
  <li>অ্যাপের প্রোফাইল থেকে নাম, ইউজারনেম, অ্যাভাটার, ছবি ও জেলা বদলাতে পারেন, ছবি সরিয়েও ফেলতে পারেন।</li>
  <li>ফোনের সেটিংস থেকে অবস্থানের অনুমতি যেকোনো সময় ফিরিয়ে নিতে পারেন।</li>
  <li>সেটিংস থেকে নোটিফিকেশন বন্ধ করতে পারেন।</li>
  <li>অ্যাপের সেটিংস থেকে, অথবা <a href="${href("delete-account", lang)}">অ্যাকাউন্ট মুছুন</a> পাতা থেকে অ্যাকাউন্ট ও তার সব তথ্য মুছতে পারেন।</li>
  <li>আপনার সম্পর্কে কী তথ্য আছে জানতে বা ঠিক করাতে লিখুন: ${mail(site)}।</li>
</ul>

<h2>শিশুদের জন্য</h2>
<p>অ্যাপটি ১৩ বছর বা তার বেশি বয়সীদের জন্য। আমরা জেনেশুনে ১৩ বছরের কম বয়সী কারো ব্যক্তিগত তথ্য নিই না। এমন কিছু চোখে পড়লে আমাদের জানান, আমরা তা মুছে দেব।</p>

<h2>নীতির পরিবর্তন</h2>
<p>নীতি বদলালে এই পাতায় নতুন তারিখসহ জানানো হবে। বড় পরিবর্তন হলে অ্যাপের ভেতরেও জানানো হবে।</p>

<h2>যোগাযোগ</h2>
<p>${publisher} · ${mail(site)}</p>`;
  }
  return `<h1>Privacy policy</h1>
<p class="dated">Last updated: ${policyDate(site, lang)}</p>
<p>The Desh Bujhi app and this website are run by ${publisher}. This page says what information we keep, why we keep it, who we share it with and how you can delete it. For any question write to ${mail(site)}.</p>

<h2>What we keep</h2>
<h3>Account</h3>
<ul>
  <li><strong>When you play as a guest:</strong> a random account number is made for you. No name, e-mail address or phone number is needed.</li>
  <li><strong>When you sign in with Google:</strong> Google gives us the identifier of your Google account, your e-mail address and your name. We never receive your password.</li>
</ul>
<h3>Profile</h3>
<p>The name, username and avatar you choose, if you wish a photo of your own and, if you wish, your district and the kind of area you live in (city corporation, pourashava or union). With a district you appear on its leaderboard, and answers that differ by area can be marked correctly.</p>
<h3>Photo</h3>
<p>If you use a photo of your own in place of an avatar, the app receives only the picture you pick, not the rest of your gallery. The picture is made smaller and drawn again, so a place or time written inside the file is not kept. When you change or remove the photo, the old one is deleted.</p>
<h3>Shared links</h3>
<p>When you share a result, a badge or your profile, a link is made. We keep what you shared and its result, so that the link opens.</p>
<h3>Approximate location</h3>
<p>If you want the sky to match your area, the app asks to see the approximate location of the phone.</p>
<ul>
  <li><strong>Inside Bangladesh or near its border:</strong> the phone finds the nearest district by itself. To learn the weather only the district is sent to our server, not the location.</li>
  <li><strong>Farther outside Bangladesh:</strong> the location is rounded to about 50 km and sent to our server. The server asks the Norwegian Meteorological Institute (MET Norway) for the weather of that area, without telling it anything about you.</li>
</ul>
<p>The district or area is not written to your account. You can play without giving the permission and pick a district yourself, and you can take the permission back at any time in the settings of the phone.</p>
<h3>Play</h3>
<p>Your answers, scores, XP, coins, streak, badges, place on the leaderboards, duels, friends, class memberships, and the reports you send about a question or a player.</p>
<h3>Device</h3>
<p>A random number for this install of the app, the phone model, the Android version, the app version and the language. If notifications are on, a token for sending them.</p>
<h3>Usage and errors</h3>
<p>Plain events such as a screen being opened or a round being finished, and the technical details of a crash. These go to our own server, not to any advertising or analytics company.</p>

<h2>What we do not take</h2>
<p>We do not take your precise location, contacts, gallery, files, microphone, camera or advertising ID. The app has no advertising. We do not sell your information.</p>

<h2>What the information is for</h2>
<ul>
  <li>Running the game and keeping your progress, also on a new phone.</li>
  <li>Showing leaderboards, duels, friends and classrooms.</li>
  <li>Sending the notifications you leave switched on.</li>
  <li>Fixing wrong questions, repairing faults in the app and stopping cheating.</li>
</ul>

<h2>What others can see</h2>
<p>Other players can see your name, username, avatar or photo, district, level, XP, badges and place on the leaderboards. If you join a class, its teacher sees your progress. Your e-mail address is shown to nobody.</p>
<p>When you share a link, anyone who has it can see your name, your avatar or photo and the result you shared, also without the app. Deleting the account closes the link, but the app you sent it with may keep its own copy of the preview picture.</p>
<p>The map of districts shows only the total light of a district, never the name of a player.</p>

<h2>Who we share with</h2>
<ul>
  <li><strong>Google:</strong> Google Sign-In for signing in, and Firebase Cloud Messaging to deliver notifications.</li>
  <li><strong>Our hosting provider:</strong> where our server runs. It may not use the information except on our instruction.</li>
  <li><strong>When the law requires it:</strong> if a court or the law obliges us.</li>
</ul>
<p>Your information is shared with nobody else. Our server fetches the weather from the Norwegian Meteorological Institute (MET Norway). It names only a district or an area of about 50 km there, never who asked.</p>

<h2>Security</h2>
<p>Everything between the app and the server travels over an encrypted connection (HTTPS). Only the people who need to can reach the server, and what they do there is recorded.</p>

<h2>How long we keep it</h2>
<ul>
  <li>Your information is kept for as long as you have an account.</li>
  <li>A guest account that has not opened the app for 180 days is deleted by itself.</li>
  <li>A deleted account leaves the leaderboards and the sight of others at once. If it was opened with Google, everything is erased for good after 7 days; signing in again before then brings the account back. A guest account is erased at once.</li>
  <li>Totals such as how often a question was answered correctly stay, because nobody can be recognised from them.</li>
</ul>

<h2>What you can do</h2>
<ul>
  <li>Change your name, username, avatar, photo and district in the profile of the app, or remove the photo.</li>
  <li>Take back the location permission at any time in the settings of the phone.</li>
  <li>Switch notifications off in the settings.</li>
  <li>Delete your account and everything in it from the settings of the app, or on the <a href="${href("delete-account", lang)}">Delete account</a> page.</li>
  <li>To learn what we hold about you, or to have it corrected, write to ${mail(site)}.</li>
</ul>

<h2>Children</h2>
<p>The app is for people aged 13 and over. We do not knowingly take personal information from anyone under 13. If you see such a case, tell us and we will delete it.</p>

<h2>Changes to this policy</h2>
<p>When the policy changes, this page says so with a new date. A large change is also announced inside the app.</p>

<h2>Contact</h2>
<p>${publisher} · ${mail(site)}</p>`;
}

// ---- Terms ----------------------------------------------------------------------

function terms(site, lang) {
  const publisher = escapeHtml(site.publisher);
  if (lang === "bn") {
    return `<h1>ব্যবহারের শর্ত</h1>
<p class="dated">সর্বশেষ হালনাগাদ: ${policyDate(site, lang)}</p>
<p>দেশ বুঝি অ্যাপ ব্যবহার করলে আপনি এই শর্তগুলো মেনে নিচ্ছেন। অ্যাপটি চালায় ${publisher}।</p>

<h2>অ্যাপটি কী</h2>
<p>দেশ বুঝি একটি শেখার খেলা। এখানকার তথ্য সাধারণ ধারণা দেওয়ার জন্য, এটি আইনি পরামর্শ নয়। আইন বা নিয়ম বদলাতে পারে; গুরুত্বপূর্ণ সিদ্ধান্তের আগে সংশ্লিষ্ট অফিস বা একজন আইনজীবীর কাছ থেকে নিশ্চিত হয়ে নিন।</p>

<h2>কারা ব্যবহার করতে পারেন</h2>
<p>অ্যাপটি ১৩ বছর বা তার বেশি বয়সীদের জন্য।</p>

<h2>আপনার অ্যাকাউন্ট</h2>
<ul>
  <li>গেস্ট হিসেবে খেলা যায়। প্রোগ্রেস ধরে রাখতে Google দিয়ে সাইন ইন করতে পারেন।</li>
  <li>নাম ও ইউজারনেমে অশালীন, বিদ্বেষমূলক বা অন্যের পরিচয় নকল করা শব্দ ব্যবহার করা যাবে না। এমন নাম আমরা বদলে দিতে পারি।</li>
</ul>

<h2>ন্যায্য খেলা</h2>
<p>স্বয়ংক্রিয় প্রোগ্রাম দিয়ে খেলা, উত্তর ফাঁস করা, স্কোর জাল করা বা অন্য প্লেয়ারকে হয়রানি করা নিষেধ। প্রোফাইলে শুধু এমন ছবি দিন যা দেওয়ার অধিকার আপনার আছে; অশালীন, সহিংস বা অন্যের পরিচয় নেওয়া ছবি নিষেধ, এবং আমরা তা সরিয়ে দিই। এমন হলে আমরা আপনাকে লিডারবোর্ড থেকে সরাতে, অর্জন বাতিল করতে বা অ্যাকাউন্ট স্থগিত করতে পারি।</p>

<h2>কয়েন ও পুরস্কার</h2>
<p>কয়েন, XP, ব্যাজ ও অন্যান্য পুরস্কার শুধু খেলার ভেতরের জিনিস। এগুলোর কোনো আর্থিক মূল্য নেই, কেনা বা টাকায় বদলানো যায় না।</p>

<h2>ক্লাসরুম</h2>
<p>টিচার হিসেবে ক্লাস খুললে আপনি নিশ্চিত করছেন যে স্টুডেন্টদের যুক্ত করার অনুমতি আপনার আছে। টিচার ক্লাসের সদস্যদের নাম ও প্রোগ্রেস দেখতে পান।</p>

<h2>বিষয়বস্তু</h2>
<p>অ্যাপের প্রশ্ন, ছবি, নকশা ও দোয়েল চরিত্রের স্বত্ব ${publisher}-এর। ব্যক্তিগতভাবে শেখা ও নিজের ফলাফল শেয়ার করার বাইরে এগুলো অনুমতি ছাড়া ব্যবহার করা যাবে না। আইন ও সরকারি তথ্য নিজ নিজ উৎসের।</p>

<h2>ভুল জানানো</h2>
<p>কোনো প্রশ্নে ভুল পেলে অ্যাপের রিপোর্ট বোতাম দিয়ে জানান। আমরা যাচাই করে ঠিক করি।</p>

<h2>দায়ের সীমা</h2>
<p>আমরা তথ্য সঠিক রাখার চেষ্টা করি, তবু ভুল থাকতে পারে। অ্যাপের তথ্যের ওপর নির্ভর করে নেওয়া সিদ্ধান্তের ফলাফলের জন্য, আইন যতটা অনুমতি দেয় ততটা পর্যন্ত, আমরা দায়ী নই। অ্যাপ সবসময় চালু থাকবে এমন নিশ্চয়তাও আমরা দিই না।</p>

<h2>অ্যাকাউন্ট বন্ধ করা</h2>
<p>আপনি যেকোনো সময় <a href="${href("delete-account", lang)}">অ্যাকাউন্ট মুছতে</a> পারেন। শর্ত ভাঙলে আমরা অ্যাকাউন্ট স্থগিত বা বন্ধ করতে পারি।</p>

<h2>শর্তের পরিবর্তন ও আইন</h2>
<p>শর্ত বদলালে এই পাতায় নতুন তারিখসহ জানানো হবে। এই শর্তগুলো বাংলাদেশের আইন অনুযায়ী পরিচালিত।</p>

<h2>যোগাযোগ</h2>
<p>${mail(site)}</p>`;
  }
  return `<h1>Terms of use</h1>
<p class="dated">Last updated: ${policyDate(site, lang)}</p>
<p>By using the Desh Bujhi app you accept these terms. The app is run by ${publisher}.</p>

<h2>What the app is</h2>
<p>Desh Bujhi is a learning game. What it tells you is general information and not legal advice. Laws and rules can change; before an important decision, confirm with the office concerned or with a lawyer.</p>

<h2>Who may use it</h2>
<p>The app is for people aged 13 and over.</p>

<h2>Your account</h2>
<ul>
  <li>You can play as a guest. To keep your progress you can sign in with Google.</li>
  <li>A name or username may not be obscene or hateful, or pretend to be someone else. We may change such a name.</li>
</ul>

<h2>Fair play</h2>
<p>Playing with automated programs, leaking answers, faking scores and harassing other players are not allowed. Use only a profile photo you have the right to use; indecent or violent photos and photos that pretend to be someone else are not allowed, and we remove them. If that happens we may take you off the leaderboards, cancel what was won or suspend the account.</p>

<h2>Coins and rewards</h2>
<p>Coins, XP, badges and other rewards exist only inside the game. They have no money value and cannot be bought or exchanged for money.</p>

<h2>Classroom</h2>
<p>When you open a class as a teacher, you confirm that you may add your students. A teacher sees the names and the progress of the members of the class.</p>

<h2>Content</h2>
<p>The questions, pictures, design and the Doyel character of the app belong to ${publisher}. Apart from learning for yourself and sharing your own results, they may not be used without permission. Laws and government information belong to their sources.</p>

<h2>Reporting mistakes</h2>
<p>If you find a mistake in a question, tell us with the report button in the app. We check and correct it.</p>

<h2>Limits of our responsibility</h2>
<p>We try to keep the information correct, but mistakes can remain. As far as the law allows, we are not responsible for the result of decisions taken on the strength of what the app says. We also do not promise that the app is always available.</p>

<h2>Closing an account</h2>
<p>You can <a href="${href("delete-account", lang)}">delete your account</a> at any time. If the terms are broken we may suspend or close an account.</p>

<h2>Changes and law</h2>
<p>When the terms change, this page says so with a new date. These terms are governed by the laws of Bangladesh.</p>

<h2>Contact</h2>
<p>${mail(site)}</p>`;
}

// ---- Sources and disclaimer --------------------------------------------------

const officialSites = [
  ["https://bdlaws.minlaw.gov.bd", "Laws of Bangladesh", "বাংলাদেশের আইন (লেজিসলেটিভ ও সংসদ বিষয়ক বিভাগ)"],
  ["https://bangladesh.gov.bd", "Bangladesh National Portal", "বাংলাদেশ জাতীয় তথ্য বাতায়ন"],
];

function sources(site, lang) {
  const list = officialSites
    .map(([url, en, bn]) => `<li><a href="${url}" rel="noopener">${lang === "bn" ? bn : en}</a> <span class="second">${url.replace("https://", "")}</span></li>`)
    .join("\n  ");
  if (lang === "bn") {
    return `<h1>সূত্র ও দায়মুক্তি</h1>

<div class="callout">
  <p><strong>দেশ বুঝি কোনো রাজনৈতিক দল বা সরকারি সংস্থার অ্যাপ নয়।</strong> এটি একটি স্বাধীন শিক্ষামূলক অ্যাপ, এবং কোনো সরকারি অফিসের পক্ষে কথা বলে না বা সরকারি সেবা দেয় না।</p>
</div>

<h2>তথ্য কোথা থেকে আসে</h2>
<p>প্রশ্ন ও ব্যাখ্যা লেখা হয় বাংলাদেশ সরকারের প্রকাশিত আইন, বিধি এবং সরকারি অফিসের নিজস্ব ওয়েবসাইট দেখে। প্রধান উৎস:</p>
<ul>
  ${list}
  <li>সংশ্লিষ্ট মন্ত্রণালয়, অধিদপ্তর ও সংস্থার নিজস্ব <span lang="en">.gov.bd</span> ওয়েবসাইট</li>
</ul>
<p>অ্যাপে প্রতিটি প্রশ্নের উত্তরের পাশে তার সূত্র ও লিংক দেখানো হয়, যাতে আপনি নিজে মিলিয়ে নিতে পারেন। সেটিংসের “সূত্র ও দায়মুক্তি” পর্দায় ব্যবহৃত সব সূত্রের তালিকা আছে।</p>

<h2>ম্যাপ ও আবহাওয়া</h2>
<ul>
  <li>জেলার সীমানা: <a href="https://www.geoboundaries.org" rel="noopener">geoBoundaries</a>, <a href="https://creativecommons.org/licenses/by/4.0/" rel="noopener">CC BY 4.0</a>। ছোট পর্দার জন্য সরল করা হয়েছে।</li>
  <li>জেলার জনসংখ্যা: জনশুমারি ও গৃহগণনা ২০২২, বাংলাদেশ পরিসংখ্যান ব্যুরো।</li>
  <li>আবহাওয়া: <a href="https://www.met.no/en" rel="noopener">MET Norway</a>-এর তথ্য, <a href="https://creativecommons.org/licenses/by/4.0/" rel="noopener">CC BY 4.0</a>। আকাশের ছবি আমরা এঁকেছি; এটি তাদের সেবা নয়।</li>
</ul>

<h2>কীভাবে যাচাই হয়</h2>
<p>প্রতিটি প্রশ্ন একজন লেখেন এবং অন্য একজন সূত্রের সাথে মিলিয়ে অনুমোদন করেন। আইন ও অধিকার নিয়ে প্রশ্নে দুজনের অনুমোদন লাগে।</p>

<h2>দায়মুক্তি</h2>
<ul>
  <li>এটি শেখার খেলা, আইনি পরামর্শ নয়।</li>
  <li>আইন বা নিয়ম বদলাতে পারে; সর্বশেষ তথ্য সংশ্লিষ্ট অফিসে যাচাই করুন।</li>
  <li>ফি, সময়সীমা ও প্রয়োজনীয় কাগজ এলাকা ও সময়ভেদে আলাদা হতে পারে।</li>
</ul>

<h2>ভুল পেলে</h2>
<p>অ্যাপে প্রশ্নের রিপোর্ট বোতাম চাপুন, অথবা লিখুন: ${mail(site)}। আমরা সূত্র দেখে ঠিক করি।</p>`;
  }
  return `<h1>Sources and disclaimer</h1>

<div class="callout">
  <p><strong>Desh Bujhi is not the app of any political party or government body.</strong> It is an independent learning app. It does not speak for any government office and does not provide government services.</p>
</div>

<h2>Where the information comes from</h2>
<p>Questions and explanations are written from the laws and rules published by the Government of Bangladesh and from the websites of the government offices themselves. The main sources:</p>
<ul>
  ${list}
  <li>The <span lang="en">.gov.bd</span> websites of the ministries, departments and agencies concerned</li>
</ul>
<p>In the app every answer shows its source with a link, so you can check it yourself. The "Sources and disclaimer" screen in the settings lists every source in use.</p>

<h2>Map and weather</h2>
<ul>
  <li>District borders: <a href="https://www.geoboundaries.org" rel="noopener">geoBoundaries</a>, <a href="https://creativecommons.org/licenses/by/4.0/" rel="noopener">CC BY 4.0</a>. Simplified for small screens.</li>
  <li>District population: Population and Housing Census 2022, Bangladesh Bureau of Statistics.</li>
  <li>Weather: data from <a href="https://www.met.no/en" rel="noopener">MET Norway</a>, <a href="https://creativecommons.org/licenses/by/4.0/" rel="noopener">CC BY 4.0</a>. We draw the pictures of the sky; this is not a service of theirs.</li>
</ul>

<h2>How it is checked</h2>
<p>Every question is written by one person and approved by another who compares it with its source. Questions about laws and rights need two approvals.</p>

<h2>Disclaimer</h2>
<ul>
  <li>This is a learning game, not legal advice.</li>
  <li>Laws and rules can change; check the latest with the office concerned.</li>
  <li>Fees, time limits and the papers needed can differ by area and over time.</li>
</ul>

<h2>If you find a mistake</h2>
<p>Press the report button on the question in the app, or write to ${mail(site)}. We check the source and correct it.</p>`;
}

// ---- Contact ----------------------------------------------------------------

function contact(site, lang) {
  if (lang === "bn") {
    return `<h1>যোগাযোগ</h1>
<p>প্রশ্ন, পরামর্শ বা সমস্যা জানাতে লিখুন: ${mail(site)}। আমরা সাধারণত কয়েক কর্মদিবসের মধ্যে উত্তর দিই।</p>
<h2>দ্রুত সমাধান</h2>
<ul>
  <li><strong>কোনো প্রশ্নে ভুল:</strong> অ্যাপে প্রশ্নটির রিপোর্ট বোতাম চাপুন। এতে আমরা ঠিক কোন প্রশ্ন তা সাথে সাথে পাই।</li>
  <li><strong>অ্যাকাউন্ট মুছতে চাই:</strong> <a href="${href("delete-account", lang)}">অ্যাকাউন্ট মুছুন</a> পাতা দেখুন।</li>
  <li><strong>গোপনীয়তা নিয়ে প্রশ্ন:</strong> <a href="${href("privacy", lang)}">গোপনীয়তা নীতি</a> দেখুন বা আমাদের লিখুন।</li>
</ul>
<p>${escapeHtml(site.publisher)}</p>`;
  }
  return `<h1>Contact</h1>
<p>For questions, suggestions or problems write to ${mail(site)}. We usually answer within a few working days.</p>
<h2>Quick answers</h2>
<ul>
  <li><strong>A mistake in a question:</strong> press the report button on the question in the app. That tells us at once which question it is.</li>
  <li><strong>I want to delete my account:</strong> see the <a href="${href("delete-account", lang)}">Delete account</a> page.</li>
  <li><strong>A question about privacy:</strong> see the <a href="${href("privacy", lang)}">privacy policy</a> or write to us.</li>
</ul>
<p>${escapeHtml(site.publisher)}</p>`;
}

// ---- Delete account ---------------------------------------------------------

const deleteWords = {
  bn: {
    working: "মুছে ফেলা হচ্ছে…",
    done: "আপনার অ্যাকাউন্ট মুছে ফেলা হয়েছে। ৭ দিনের মধ্যে একই Google অ্যাকাউন্ট দিয়ে অ্যাপে সাইন ইন করলে তা ফিরে পাবেন; এরপর সব তথ্য স্থায়ীভাবে মুছে যাবে।",
    none: "এই Google অ্যাকাউন্ট দিয়ে দেশ বুঝিতে কোনো অ্যাকাউন্ট নেই। হয়তো আগেই মুছে ফেলা হয়েছে, অথবা আপনি গেস্ট হিসেবে খেলেছেন।",
    failed: "এই মুহূর্তে মোছা গেল না। একটু পরে আবার চেষ্টা করুন, অথবা আমাদের ইমেইল করুন।",
    confirm: "আপনার দেশ বুঝি অ্যাকাউন্ট এবং তার সব প্রোগ্রেস মুছে ফেলা হবে। চালিয়ে যাবেন?",
  },
  en: {
    working: "Deleting…",
    done: "Your account is deleted. If you sign in to the app with the same Google account within 7 days you get it back; after that everything is erased for good.",
    none: "There is no Desh Bujhi account for this Google account. It may already be deleted, or you played as a guest.",
    failed: "It could not be deleted right now. Try again in a moment, or send us an e-mail.",
    confirm: "Your Desh Bujhi account and all its progress will be deleted. Continue?",
  },
};

function deleteAccount(site, lang) {
  const bn = lang === "bn";
  const withGoogle = site.google_client_id !== "";
  const google = withGoogle
    ? `<div id="delete-box" class="callout" data-client-id="${escapeHtml(site.google_client_id)}" data-words="${escapeHtml(JSON.stringify(deleteWords[lang]))}" data-lang="${lang}">
  <p>${bn ? "যে Google অ্যাকাউন্ট দিয়ে খেলেছেন সেটি দিয়ে সাইন ইন করুন। সাইন ইন করে নিশ্চিত করলেই অ্যাকাউন্ট মুছে যাবে।" : "Sign in with the Google account you played with. Once you sign in and confirm, the account is deleted."}</p>
  <div id="google-button"></div>
  <p id="delete-status" role="status" aria-live="polite"></p>
  <noscript><p>${bn ? "এই বোতামের জন্য জাভাস্ক্রিপ্ট দরকার। নিচের ইমেইলেও অনুরোধ করতে পারেন।" : "This button needs JavaScript. You can also ask by e-mail below."}</p></noscript>
</div>`
    : "";
  // Without Google sign-in this page cannot delete anything itself, so it does not say it can.
  if (bn) {
    return `<h1>অ্যাকাউন্ট মুছুন</h1>
<p>আপনি যেকোনো সময় আপনার দেশ বুঝি অ্যাকাউন্ট ও তার সব তথ্য মুছতে পারেন। ${withGoogle ? "তিনটি" : "দুটি"} উপায় আছে।</p>

<h2>১. অ্যাপ থেকে</h2>
<ol>
  <li>দেশ বুঝি অ্যাপ খুলুন।</li>
  <li>প্রোফাইল থেকে <strong>সেটিংস</strong>-এ যান।</li>
  <li><strong>অ্যাকাউন্ট মুছুন</strong> চাপুন এবং নিশ্চিত করুন।</li>
</ol>

${withGoogle ? `<h2>২. এই পাতা থেকে</h2>
<p>অ্যাপটি আর না থাকলে এখান থেকেই মুছতে পারেন।</p>
${google}
` : ""}<p>গেস্ট হিসেবে খেলে থাকলে আপনার অ্যাকাউন্ট শুধু সেই ফোনের অ্যাপের সাথে যুক্ত। অ্যাপ থেকে মুছুন, অথবা অ্যাপ আনইনস্টল করুন: ১৮০ দিন না খুললে গেস্ট অ্যাকাউন্ট নিজে থেকেই মুছে যায়।</p>

<h2>${withGoogle ? "৩" : "২"}. ইমেইল করে</h2>
<p>${mail(site)} ঠিকানায় আপনার ইউজারনেম বা সাইন ইনের ইমেইল ঠিকানা লিখে পাঠান। আমরা ৭ দিনের মধ্যে মুছে দিয়ে আপনাকে জানাব।</p>

<h2>কী মুছে যায়</h2>
<ul>
  <li>আপনার নাম, ইউজারনেম, অ্যাভাটার, ছবি, জেলা, ইমেইল ঠিকানা ও Google পরিচয়।</li>
  <li>আপনার শেয়ার করা লিংক।</li>
  <li>আপনার প্রোগ্রেস, স্কোর, কয়েন, ব্যাজ, স্ট্রিক, বন্ধু, ডুয়েল ও ক্লাসের সদস্যপদ।</li>
  <li>আপনার ফোনের তথ্য ও নোটিফিকেশন টোকেন।</li>
</ul>
<p>অ্যাকাউন্ট সাথে সাথে লিডারবোর্ড ও অন্যদের চোখ থেকে সরে যায় এবং সব ফোন থেকে সাইন আউট হয়। Google দিয়ে খোলা অ্যাকাউন্টের তথ্য ৭ দিন পর স্থায়ীভাবে মুছে ফেলা হয়; এর মধ্যে আবার সাইন ইন করলে অ্যাকাউন্ট ফিরে আসে। গেস্ট অ্যাকাউন্ট সাথে সাথেই মুছে যায়।</p>

<h2>কী থেকে যায়</h2>
<p>কোন প্রশ্নের কতগুলো উত্তর সঠিক হয়েছে, এমন মোট হিসাব থেকে যায়। এগুলো থেকে কাউকে চেনা যায় না।</p>`;
  }
  return `<h1>Delete account</h1>
<p>You can delete your Desh Bujhi account and everything in it at any time. There are ${withGoogle ? "three" : "two"} ways.</p>

<h2>1. In the app</h2>
<ol>
  <li>Open the Desh Bujhi app.</li>
  <li>Go to <strong>Settings</strong> from your profile.</li>
  <li>Press <strong>Delete account</strong> and confirm.</li>
</ol>

${withGoogle ? `<h2>2. On this page</h2>
<p>If you no longer have the app, you can delete the account here.</p>
${google}
` : ""}<p>If you played as a guest, your account is tied only to the app on that phone. Delete it in the app, or uninstall the app: a guest account that is not opened for 180 days is deleted by itself.</p>

<h2>${withGoogle ? 3 : 2}. By e-mail</h2>
<p>Write to ${mail(site)} with your username or the e-mail address you sign in with. We delete the account within 7 days and tell you.</p>

<h2>What is deleted</h2>
<ul>
  <li>Your name, username, avatar, photo, district, e-mail address and Google identity.</li>
  <li>The links you shared.</li>
  <li>Your progress, scores, coins, badges, streak, friends, duels and class memberships.</li>
  <li>The details of your phone and the notification token.</li>
</ul>
<p>The account leaves the leaderboards and the sight of others at once, and is signed out on every phone. For an account opened with Google everything is erased for good after 7 days; signing in again before then brings the account back. A guest account is erased at once.</p>

<h2>What stays</h2>
<p>Totals such as how often a question was answered correctly stay. Nobody can be recognised from them.</p>`;
}

const deleteScripts = [
  (site) =>
    site.google_client_id === ""
      ? ""
      : '<script src="https://accounts.google.com/gsi/client" async defer></script>\n<script src="/delete-account.js" defer></script>',
];

export const pages = [
  {
    slug: "",
    wide: true,
    title: { bn: "খেলতে খেলতে আইন আর অফিস চিনুন", en: "Learn the laws and offices by playing" },
    description: {
      bn: "বাংলাদেশের আইন, নাগরিক অধিকার আর সরকারি অফিস নিয়ে বাংলায় কুইজ খেলা। স্বাধীন শিক্ষামূলক অ্যাপ।",
      en: "A quiz game in Bangla about the laws, citizens' rights and government offices of Bangladesh. An independent learning app.",
    },
    body: home,
  },
  {
    slug: "privacy",
    title: { bn: "গোপনীয়তা নীতি", en: "Privacy policy" },
    description: { bn: "দেশ বুঝি কোন তথ্য রাখে, কেন রাখে এবং কীভাবে মুছবেন।", en: "What Desh Bujhi keeps, why, and how to delete it." },
    body: privacy,
  },
  {
    slug: "terms",
    title: { bn: "ব্যবহারের শর্ত", en: "Terms of use" },
    description: { bn: "দেশ বুঝি অ্যাপ ব্যবহারের শর্ত।", en: "The terms for using the Desh Bujhi app." },
    body: terms,
  },
  {
    slug: "sources",
    title: { bn: "সূত্র ও দায়মুক্তি", en: "Sources and disclaimer" },
    description: {
      bn: "দেশ বুঝির তথ্য কোথা থেকে আসে। এটি সরকারি অ্যাপ নয় এবং আইনি পরামর্শ নয়।",
      en: "Where the information in Desh Bujhi comes from. It is not a government app and not legal advice.",
    },
    body: sources,
  },
  {
    slug: "contact",
    title: { bn: "যোগাযোগ", en: "Contact" },
    description: { bn: "দেশ বুঝি দলের সাথে যোগাযোগ।", en: "How to reach the Desh Bujhi team." },
    body: contact,
  },
  {
    slug: "delete-account",
    title: { bn: "অ্যাকাউন্ট মুছুন", en: "Delete account" },
    description: {
      bn: "দেশ বুঝি অ্যাকাউন্ট ও তার তথ্য মুছে ফেলার উপায়।",
      en: "How to delete a Desh Bujhi account and its information.",
    },
    body: deleteAccount,
    scripts: deleteScripts,
  },
];
