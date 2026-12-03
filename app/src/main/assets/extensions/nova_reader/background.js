/* Nova Reader background: bridges the app (native port) to the active tab's content script. */
var nativePort = browser.runtime.connectNative("nova");
nativePort.onMessage.addListener(function (msg) {
  if (!msg || msg.action !== "toggleReader") return;
  browser.tabs.query({ active: true, currentWindow: true }).then(function (tabs) {
    if (!tabs.length) {
      nativePort.postMessage({ ok: false, reason: "no-active-tab" });
      return;
    }
    browser.tabs.sendMessage(tabs[0].id, { novaReader: "toggle" }).then(
      function (result) { nativePort.postMessage(result || { ok: false, reason: "no-result" }); },
      function () { nativePort.postMessage({ ok: false, reason: "no-content-script" }); }
    );
  });
});
