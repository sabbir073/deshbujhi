// Fills the page behind a shared link with the words for its kind and the code from the
// address, such as /d/K7P4Q2. A phone with the app never gets here: Android opens the app.
(function () {
  const words = {
    d: {
      title: ["ডুয়েলের আমন্ত্রণ", "You are challenged to a duel"],
      how: ["অ্যাপ খুলে ডুয়েল-এ গিয়ে এই কোডটি লিখুন।", "Open the app, go to Duel and enter this code."],
    },
    c: {
      title: ["ক্লাসে যোগ দেওয়ার আমন্ত্রণ", "You are invited to a class"],
      how: ["অ্যাপ খুলে ক্লাসরুম-এ গিয়ে এই কোডটি লিখুন।", "Open the app, go to Classroom and enter this code."],
    },
    f: {
      title: ["বন্ধু হওয়ার আমন্ত্রণ", "A friend invites you"],
      how: ["অ্যাপ খুলে বন্ধু যোগ করুন-এ এই কোডটি লিখুন।", "Open the app and enter this code under Add friend."],
    },
    u: {
      title: ["দেশ বুঝি-তে একটি ফলাফল", "A result from Desh Bujhi"],
      how: ["আপনিও খেলে দেখুন কতটা জানেন।", "Play yourself and see how much you know."],
    },
  };

  const kind = words[document.body.dataset.kind] || words.u;
  const parts = location.pathname.split("/").filter(Boolean);
  // Codes are short and plain. Anything else in the address is not shown.
  const code = parts.length > 1 && /^[A-Za-z0-9_-]{1,32}$/.test(parts[1]) ? parts[1] : "";

  const set = (id, text) => {
    const element = document.getElementById(id);
    if (element) element.textContent = text;
  };
  set("invite-title", kind.title[0]);
  set("invite-title-en", kind.title[1]);
  set("invite-how", kind.how[0]);
  set("invite-how-en", kind.how[1]);
  if (document.body.dataset.kind !== "u") set("invite-code", code.toUpperCase());
})();
