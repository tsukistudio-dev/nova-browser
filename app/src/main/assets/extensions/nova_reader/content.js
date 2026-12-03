/* Nova Reader content script: applies Mozilla Readability.js on demand. */
(function () {
  if (window.__novaReaderLoaded) return;
  window.__novaReaderLoaded = true;

  var originalHTML = null;
  var originalTitle = null;
  var originalScrollY = 0;

  function enterReader() {
    if (typeof Readability === "undefined") {
      return { ok: false, reason: "readability-missing" };
    }
    if (!new Readability(document.cloneNode(true)).isProbablyReaderable()) {
      return { ok: false, reason: "not-readerable" };
    }
    var article = new Readability(document.cloneNode(true)).parse();
    if (!article || !article.content) {
      return { ok: false, reason: "parse-failed" };
    }
    originalHTML = document.documentElement.innerHTML;
    originalTitle = document.title;
    originalScrollY = window.scrollY;
    var dir = document.documentElement.dir || "ltr";
    var lang = document.documentElement.lang || "";
    var dark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
    var css =
      "body{font-family:Georgia,'Times New Roman',serif;max-width:42rem;margin:2rem auto;padding:0 1.25rem;" +
      "line-height:1.7;font-size:1.1rem;" +
      (dark ? "background:#10131f;color:#e8eeff;" : "background:#fdfcf9;color:#1d1d1d;") +
      "}img{max-width:100%;height:auto;}h1{font-size:1.6rem;line-height:1.3;}" +
      "a{color:" + (dark ? "#7c9eff" : "#3457c9") + ";}pre,code{font-size:.9em;overflow-x:auto;}" +
      ".nova-reader-byline{color:#888;font-size:.9rem;margin-bottom:1.5rem;}";
    document.documentElement.innerHTML =
      "<head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>" +
      "<title></title><style>" + css + "</style></head>" +
      "<body dir='" + dir + "' lang='" + lang + "'>" +
      "<h1></h1>" +
      (article.byline ? "<div class='nova-reader-byline'></div>" : "") +
      article.content +
      "</body>";
    document.title = article.title || originalTitle;
    document.querySelector("h1").textContent = article.title || originalTitle;
    var byline = document.querySelector(".nova-reader-byline");
    if (byline) byline.textContent = article.byline;
    window.scrollTo(0, 0);
    return { ok: true, active: true };
  }

  function exitReader() {
    if (originalHTML === null) return { ok: false, reason: "not-in-reader" };
    document.documentElement.innerHTML = originalHTML;
    document.title = originalTitle;
    window.scrollTo(0, originalScrollY);
    originalHTML = null;
    return { ok: true, active: false };
  }

  browser.runtime.onMessage.addListener(function (msg) {
    if (!msg || msg.novaReader !== "toggle") return undefined;
    var result = originalHTML !== null ? exitReader() : enterReader();
    return Promise.resolve(result);
  });
})();
