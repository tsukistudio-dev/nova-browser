// Nova Proxy: controlled by the Nova Browser app via native messaging.
// config == null means direct connection (no proxy).
let config = null;

browser.storage.local.get('proxy').then((r) => { config = r.proxy || null; });

browser.proxy.onRequest.addListener((details) => {
  if (!config) return { type: 'direct' };
  const p = {
    type: config.type,          // 'http', 'https', or 'socks' (SOCKS5)
    host: config.host,
    port: config.port,
    proxyDNS: true
  };
  if (config.username) {
    p.username = config.username;
    p.password = config.password || '';
  }
  return p;
}, { urls: ['<all_urls>'] });

// Fallback for proxies that still challenge for credentials.
browser.webRequest.onAuthRequired.addListener((details) => {
  if (details.isProxy && config && config.username) {
    return { authCredentials: { username: config.username, password: config.password || '' } };
  }
  return {};
}, { urls: ['<all_urls>'] }, ['blocking']);

browser.runtime.onConnectNative.addListener((port) => {
  port.onMessage.addListener((msg) => {
    if (msg.action === 'set' && msg.proxy) {
      config = msg.proxy;
    } else if (msg.action === 'clear') {
      config = null;
    }
    browser.storage.local.set({ proxy: config });
  });
});
