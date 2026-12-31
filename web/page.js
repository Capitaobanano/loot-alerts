// What the browser version does in its own way: requests, alerts, timing and starting up.
'use strict';

// ---- requests ----
// A web page cannot read how much of the game's allowance is left, and an open game tab uses the same one.
// So this counts for itself, across reloads: at most 60 requests in any 60 seconds of the roughly 100 allowed.
const $sent = {
  MOST: 60, SPAN: 60000, at: null,
  now() { const t = Date.now(); if (!this.at) try { this.at = JSON.parse($J.store.get('loot-alerts-sent')) || []; } catch (e) { this.at = []; } return this.at = this.at.filter(x => x > t - this.SPAN && x <= t); },
  add() { this.now().push(Date.now()); $J.store.set('loot-alerts-sent', JSON.stringify(this.at)); },
};
class LimitCounter {
  constructor() { this.line = Promise.resolve(); this.last = 0; this.blockedUntil = 0; }
  /** One request at a time, in order. */
  ask(url, slow) { const turn = this.line.then(() => this.withKey(url, slow)); this.line = turn.catch(() => { }); return turn; }
  async withKey(url, slow) {
    const key = Core._keyRefused || !url.startsWith(Core._keyGoesTo) ? null : Core._apiKey;
    try { return await this.once(url, key, slow); }
    catch (e) { if (!(e instanceof Core$KeyNeeded) || key == null) throw e; Core._keyRefused = true; return this.once(url, null, slow); }
  }
  async once(url, key, slow) {
    const now = Date.now(), sent = $sent.now(), left = $sent.MOST - sent.length, reset = sent.length ? sent[0] + $sent.SPAN - now : 0;
    if (now < this.blockedUntil) throw new Core$LimitReached().$c$1(this.blockedUntil - now);
    if (left <= 0 || slow && left < $sent.MOST / 2) throw new Core$LimitReached().$c$1(Math.max(1000, reset));
    let gap = left > $sent.MOST * 0.4 ? 250 : Math.max(250, Math.min(3000, reset / left));
    if (slow) gap = Math.max(gap, 2000);
    await $J.pause(Math.max(0, Math.min(gap, this.last + gap - now)));
    this.last = Date.now(); $sent.add();
    const stop = new AbortController(), t = setTimeout(() => stop.abort(), 15000);
    try {
      let r;
      try { r = await fetch(url, { headers: key == null ? {} : { 'X-API-Key': key }, redirect: 'error', credentials: 'omit', referrerPolicy: 'no-referrer', signal: stop.signal }); }
      catch (e) { $J.fail('IOException', navigator.onLine === false ? 'no connection' : 'The game server did not answer'); }
      if (r.status === 401 || r.status === 403) throw new Core$KeyNeeded().$c$0();
      if (r.status === 429) { this.blockedUntil = Date.now() + 60000; throw new Core$LimitReached().$c$1(60000); }
      if (r.status === 404) throw new Core$NotFound().$c$0();
      if (r.status !== 200) $J.fail('IOException', 'The game server answered ' + r.status);
      let s; try { s = await r.text(); } catch (e) { $J.fail('IOException', 'The answer was cut off'); }
      Core._received.addAndGet$1(s.length);
      return s;
    } finally { clearTimeout(t); }
  }
}
const $line = new LimitCounter();
Core$Net.prototype.get$1 = function (url) { return $line.ask(url, false); };
Core$Net.prototype.get$2 = function (url, slow) { return $line.ask(url, slow); };

// ---- alerts ----
const $can = () => typeof Notification === 'undefined' ? 'denied' : Notification.permission;
Scanner.channel$1 = () => { };
Scanner.show$8 = (c, channel, id, title, text, more, link, ttl) => {
  if ($can() !== 'granted') return;
  let n; try { n = new Notification(title, { body: $J.words(text + (more ? '\n' + more : '')), tag: 'loot' + id, icon: 'icon.png' }); } catch (e) { return; }
  n.onclick = () => { n.close(); if (link && /^https:\/\/app\.warera\.io(\/|$)/.test(link)) window.open(link, '_blank', 'noopener'); else window.focus(); };
  setTimeout(() => n.close(), Math.min(ttl, 2147483647));
};
const $ask = async () => { const r = typeof Notification === 'undefined' ? 'denied' : await Notification.requestPermission(); if (r !== 'granted') $L.Toast.makeText$3(null, 'Your browser blocks alerts from this page. Allow notifications for it in the browser settings.').show$0(); $app.render$0(); return r === 'granted'; };

// ---- timing: while this tab is open, shown or hidden ----
let $next = 0;
Scanner.schedule$2 = (c, at) => { Scanner.prefs$1(c).edit$0().putLong$2('next', at).apply$0(); clearTimeout($next); $next = setTimeout(() => Scanner.run$1(c).catch(e => console.error(e)), Math.max(1000, at - Date.now())); };
Scanner.backup$1 = Scanner.planLoads$1 = () => { };
Scanner.stop$1 = () => clearTimeout($next);
const $load = c => { if (document.hidden) Worker.background$1(c).catch(e => console.error(e)); };
Scanner.finishLater$1 = c => { setTimeout($load, 5000, c); };

// ---- wording and the few parts that need a browser's own way ----
const $said = [
  ['Battery saving is on', 'Alerts are off'], ['BATTERY SAVING IS ON', 'ALERTS ARE OFF'], ["Your phone may hold back background loading and alerts. Set this app's battery use to Unrestricted.", 'Your browser can warn you when a prize is in reach, while this tab stays open.'],
  ['OPEN SETTINGS', 'TURN ON'], ['BATTERY AND APP SETTINGS', 'ALLOW ALERTS'],
  ['Your growth history is kept only on this phone, and removing the app deletes it.', "Your settings and growth history are kept only in this browser, and clearing the browser's data deletes them."],
  ['It stays on this phone and is sent only to War Era.', 'It stays in this browser and is sent only to War Era.'], [' because the phone stopped it', ' because the browser stopped it'],
  ['Tap to open', 'Click to open'], ['Tap ', 'Click '], [' tap ', ' click '],
];
$J.words = s => { for (const [a, b] of $said) if (s.includes(a)) s = s.split(a).join(b); return s; };
class WebApp extends MainActivity {
  getSystemService$1(name) { return name === 'power' ? new Proxy({}, { get: (t, k) => k === 'isIgnoringBatteryOptimizations$1' ? () => $can() === 'granted' : $nothing[k] }) : $nothing; }
  appSettings$0() { $ask(); }
  isFinishing$0() { return false; }
  recreate$0() { location.reload(); }
  saveCopy$0() {
    if (Scanner.prefs$1(this).getString$2('userId', null) == null) { this.askName$1(null); return; }
    const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([this.copyText$0()], { type: 'application/json' })); a.download = MainActivity.copyName$0(); a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 60000);
  }
  openCopy$0() {
    const i = document.createElement('input'); i.type = 'file'; i.accept = '.json,.txt,application/json';
    i.onchange = async () => { const f = i.files[0]; if (!f) return; if (f.size > 5e6) this.useCopy$1(''); else this.useCopy$1(await f.text()); }; i.click();
  }
  async pasteLeague$0() { let s = ''; try { s = await navigator.clipboard.readText(); } catch (e) { $L.Toast.makeText$3(null, 'The browser did not allow reading what you copied. Paste it into the names box instead.').show$0(); return; } this.fillLeague$1(s); }
}
let $app;
const $start = () => {
  $app = new WebApp().$c$0();
  $app.onCreate$1(null);
  $app._pages.forEach(p => p.el.classList.add('page'));
  $app._pages[1].el.classList.add('rows');
  if (innerWidth >= 860) { $app._tabs[5].setText$1('ECONOMY'); $app._tabs[6].setText$1('SETTINGS'); }
  document.querySelector('#app > .lin').classList.add('root');
  // Loading follows the tab here, so the phone's Wi-Fi choice has no use.
  for (const p of $app._pages[6].el.children) { const t = p.querySelector('.text'); if (t && /^LOAD DATA WHILE/i.test(t.textContent)) p.classList.add('gone'); }
  const show = () => document.hidden ? $app.onPause$0() : $app.onResume$0();
  document.addEventListener('visibilitychange', show);
  addEventListener('pagehide', () => $app.save$0());
  if (!document.hidden) $app.onResume$0();
  if (Scanner.any$1($app)) Scanner.schedule$2($app, Date.now() + 5 * 60000);
  setInterval($load, 15 * 60000, $app);
};
// Two open copies would spend the request limit twice and overwrite each other's records.
if ($web) {
  if (navigator.locks) navigator.locks.request('loot-alerts', { ifAvailable: true }, l => {
    if (!l) { document.getElementById('app').textContent = 'Loot Alerts is already open in another tab. Close that one, then reload this page.'; return; }
    $start(); return new Promise(() => { });
  }); else $start();
}
