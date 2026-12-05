// Deletes a Desh Bujhi account from the website. The player proves who they are by signing
// in with Google; the server checks that sign-in itself and deletes the account it belongs to.
(function () {
  const box = document.getElementById("delete-box");
  if (!box) return;
  const words = JSON.parse(box.dataset.words);
  const status = document.getElementById("delete-status");
  const say = (text) => {
    status.textContent = text;
  };

  async function remove(response) {
    if (!window.confirm(words.confirm)) return;
    say(words.working);
    try {
      const answer = await fetch("/v1/account-deletions", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ id_token: response.credential }),
      });
      if (answer.status === 204) say(words.done);
      else if (answer.status === 404) say(words.none);
      else say(words.failed);
    } catch {
      say(words.failed);
    }
  }

  function start() {
    if (!window.google || !window.google.accounts) return false;
    window.google.accounts.id.initialize({ client_id: box.dataset.clientId, callback: remove, auto_select: false });
    window.google.accounts.id.renderButton(document.getElementById("google-button"), {
      theme: "outline",
      size: "large",
      text: "signin_with",
      locale: box.dataset.lang,
    });
    return true;
  }

  // Google's script loads on its own time, so wait for it for a short while.
  let tries = 0;
  const timer = setInterval(() => {
    if (start() || ++tries > 50) clearInterval(timer);
  }, 200);
})();
