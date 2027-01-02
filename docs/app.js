// The parts of Java and Android that the translated app calls, written for a browser.
// Names follow the translator: method$numberOfArguments. $J: helpers. $S: text and boxed numbers. $L: classes.
'use strict';
const $J = {}, $S = {}, $L = {};
const $web = typeof document !== 'undefined';

// ---- Java: objects, errors, numbers ----
$L.Object = class { $c() { return this; } toString$0() { return 'object'; } equals$1(o) { return this === o; } };
class $T extends Error { constructor() { super(); this.said = null; } $c(m) { this.said = m === undefined ? null : typeof m === 'string' ? m : m && m.said || null; this.message = this.said || ''; return this; } getMessage$0() { return this.said; } }
$L.Throwable = $T;
$L.Exception = class extends $T { };
$L.IOException = class extends $L.Exception { };
$L.InterruptedException = class extends $L.Exception { };
$L.JSONException = class extends $L.Exception { };
$L.ParseException = class extends $L.Exception { };
$L.RuntimeException = class extends $L.Exception { };
$L.IllegalStateException = class extends $L.RuntimeException { };
$L.SecurityException = class extends $L.RuntimeException { };
$L.ActivityNotFoundException = class extends $L.RuntimeException { };
$L.NullPointerException = class extends $L.RuntimeException { };
$L.IndexOutOfBoundsException = class extends $L.RuntimeException { };
$L.IllegalArgumentException = class extends $L.RuntimeException { };
$L.NumberFormatException = class extends $L.IllegalArgumentException { };
$J.fail = (k, m) => { throw new $L[k]().$c(m); };
$J.ex = e => { if (e instanceof $T) return e; const x = new (e instanceof TypeError ? $L.NullPointerException : $L.RuntimeException)().$c(String(e && e.message || e)); x.stack = e && e.stack; if ($J.trace) $J.trace(e); return x; };
$J.div = (a, b) => b === 0 ? $J.fail('RuntimeException', '/ by zero') : Math.trunc(a / b);
$J.toInt = d => d !== d ? 0 : d >= 2147483647 ? 2147483647 : d <= -2147483648 ? -2147483648 : d | 0;
$J.toLong = d => d !== d ? 0 : Math.trunc(d);
$J.d = d => { if (d !== d) return 'NaN'; if (Math.abs(d) === Infinity) return d > 0 ? 'Infinity' : '-Infinity'; const s = String(d); return Number.isInteger(d) && !s.includes('e') ? s + '.0' : s; };
$J.str = o => o == null ? 'null' : typeof o === 'object' && o.toString$0 ? o.toString$0() : Array.isArray(o) ? '[array]' : String(o);
$J.arr = (dims, zero) => { const n = dims[0]; if (n < 0) $J.fail('RuntimeException', 'negative size'); const a = new Array(n); for (let i = 0; i < n; i++) a[i] = dims.length > 1 ? $J.arr(dims.slice(1), zero) : zero; return a; };
$J.eq = (a, b) => a === b || a != null && typeof a === 'object' && a.equals$1 ? a === b || a.equals$1(b) : a === b;
$J.cmp = (a, b) => a < b ? -1 : a > b ? 1 : 0;

// ---- waiting: locks, sleep, threads ----
const $locks = new WeakMap();
$J.pause = ms => new Promise(r => setTimeout(r, ms));
$J.enter = async o => { let k = $locks.get(o); if (!k) $locks.set(o, k = { held: false, line: [], bells: [] }); if (k.held) await new Promise(r => k.line.push(r)); k.held = true; return k; };
$J.exit = o => { const k = $locks.get(o), next = k.line.shift(); if (next) next(); else k.held = false; };
$J.wait = async (o, ms) => { const k = $locks.get(o); let ring; const rung = new Promise(r => { ring = r; k.bells.push(r); }); const t = setTimeout(() => ring(), ms); $J.exit(o); await rung; clearTimeout(t); k.bells = k.bells.filter(r => r !== ring); await $J.enter(o); };
$J.notifyAll = o => { const k = $locks.get(o); if (k) for (const r of k.bells.splice(0)) r(); };
$L.Thread = class extends $L.Object { $c(r) { this.r = r; return this; } start$0() { Promise.resolve().then(() => this.r.run$0()).catch(e => console.error('Loot Alerts:', e)); } static sleep$1(ms) { return $J.pause(ms); } };
$L.AtomicLong = class extends $L.Object { constructor() { super(); this.v = 0; } get$0() { return this.v; } addAndGet$1(n) { return this.v += n; } };
$L.System = { currentTimeMillis$0: () => Date.now() };

// ---- boxed values ----
$L.Math = { log$1: Math.log, sqrt$1: Math.sqrt, abs$1: Math.abs, ceil$1: Math.ceil, floor$1: Math.floor, max$2: Math.max, min$2: Math.min, pow$2: Math.pow, round$1: Math.round,
  rint$1: x => { const r = Math.round(x); return Math.abs(x % 1) === 0.5 && r % 2 !== 0 ? r - 1 : r; } };
$L.Double = { compare$2: (a, b) => a !== a ? (b !== b ? 0 : 1) : b !== b ? -1 : $J.cmp(a, b), isNaN$1: x => x !== x, parseDouble$1: s => { const t = $S.trim$0(s); return /^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$/.test(t) ? Number(t) : $J.fail('NumberFormatException', t); } };
$L.Float = { parseFloat$1: s => $L.Double.parseDouble$1(s) };
$J.whole = (s, max) => { if (s == null || !/^[+-]?\d+$/.test(s) || Math.abs(Number(s)) > max) $J.fail('NumberFormatException', 'For input string: ' + s); return Number(s); };
$L.Integer = { compare$2: $J.cmp, parseInt$1: s => $J.whole(s, 2147483647) };
$L.Long = { compare$2: $J.cmp, parseLong$1: s => $J.whole(s, 9007199254740991) };
$L.Boolean = { compare$2: (a, b) => a === b ? 0 : a ? 1 : -1 };
$L.Character = { isUpperCase$1: c => c !== c.toLowerCase(), isDigit$1: c => /\d/.test(c), toLowerCase$1: c => c.toLowerCase().charCodeAt(0), toUpperCase$1: c => c.toUpperCase().charCodeAt(0) };

// ---- text ----
$J.re = (p, how) => { let f = how || ''; if (p.startsWith('(?i)')) { p = p.slice(4); f += 'i'; } try { return new RegExp(p, f + 'u'); } catch (e) { return new RegExp(p, f); } };
Object.assign($S, {
  equals$1: (a, b) => a == null ? $J.fail('NullPointerException') : $J.eq(a, b), toString$0: a => a == null ? $J.fail('NullPointerException') : $J.str(a),
  compareTo$1: $J.cmp, hashCode$0: s => { let h = 0; for (let i = 0; i < s.length; i++) h = Math.imul(h, 31) + s.charCodeAt(i) | 0; return h; },
  length$0: s => s.length$0 ? s.length$0() : s.length, isEmpty$0: s => s.length === 0, charAt$1: (s, i) => i >= 0 && i < s.length ? s.charCodeAt(i) : $J.fail('IndexOutOfBoundsException', 'index ' + i),
  contains$1: (s, t) => s.includes(t), equalsIgnoreCase$1: (a, b) => b != null && a.toLowerCase() === b.toLowerCase(), indexOf$1: (s, t) => s.indexOf(t), lastIndexOf$1: (s, t) => s.lastIndexOf(t), startsWith$1: (s, t) => s.startsWith(t), endsWith$1: (s, t) => s.endsWith(t),
  replace$2: (s, a, b) => s.split(a).join(b), replaceAll$2: (s, p, b) => s.replace($J.re(p, 'g'), b), replaceFirst$2: (s, p, b) => s.replace($J.re(p), b),
  matches$1: (s, p) => { const i = p.startsWith('(?i)'); return $J.re((i ? '(?i)' : '') + '^(?:' + (i ? p.slice(4) : p) + ')$').test(s); },
  split$1: (s, p) => { const a = s.split($J.re(p)); if (a.length > 1) while (a.length && a[a.length - 1] === '') a.pop(); return a; },
  substring$1: (s, a) => a < 0 || a > s.length ? $J.fail('IndexOutOfBoundsException') : s.slice(a), substring$2: (s, a, b) => a < 0 || b > s.length || a > b ? $J.fail('IndexOutOfBoundsException') : s.slice(a, b),
  toCharArray$0: s => Array.from({ length: s.length }, (x, i) => s.charCodeAt(i)), toLowerCase$0: s => s.toLowerCase(), toLowerCase$1: s => s.toLowerCase(), toUpperCase$0: s => s.toUpperCase(), toUpperCase$1: s => s.toUpperCase(), trim$0: s => s.trim(),
});
$J.format = (f, a) => { let n = 0; return f.replace(/%([-+,0 ]*)(\d*)(?:\.(\d+))?([dfsx%])/g, (m, flags, wide, dec, kind) => {
  if (kind === '%') return '%';
  const v = a[n++]; let s, sign = '';
  if (kind === 's') s = $J.str(v);
  else if (kind === 'x') s = (v >>> 0).toString(16);
  else {
    if (typeof v !== 'number') $J.fail('IllegalArgumentException', f);
    if (!Number.isFinite(v)) s = v !== v ? 'NaN' : 'Infinity'; else s = kind === 'd' ? String(Math.abs(v)) : Math.abs(v) >= 1e21 ? String(Math.abs(v)) : Math.abs(v).toFixed(dec === undefined ? 6 : +dec);
    if (flags.includes(',') && Number.isFinite(v)) { const p = s.split('.'); p[0] = p[0].replace(/\B(?=(\d{3})+$)/g, ','); s = p.join('.'); }
    sign = v < 0 || Object.is(v, -0) && kind === 'f' ? '-' : flags.includes('+') && v === v ? '+' : '';
  }
  const w = +wide || 0;
  if (flags.includes('0')) s = s.padStart(w - sign.length, '0');
  s = sign + s;
  return flags.includes('-') ? s.padEnd(w) : s.padStart(w);
}); };
$L.String = { format$2: (f, a) => $J.format(f, a), format$3: (l, f, a) => $J.format(f, a), valueOf$1: o => $J.str(o) };
$L.StringBuilder = class extends $L.Object { $c(s) { this.s = s || ''; return this; } append$1(o) { this.s += typeof o === 'string' ? o : $J.str(o); return this; } length$0() { return this.s.length; } charAt$1(i) { return $S.charAt$1(this.s, i); } setCharAt$2(i, c) { this.s = this.s.slice(0, i) + c + this.s.slice(i + 1); } toString$0() { return this.s; } };
$L.Matcher = class extends $L.Object { constructor(r, s) { super(); this.r = r; this.s = s; } find$0() { this.m = this.r.exec(this.s); return this.m !== null; } start$0() { return this.m.index; } end$0() { return this.m.index + this.m[0].length; } group$1(i) { return this.m[i] === undefined ? null : this.m[i]; } };
$L.Pattern = class extends $L.Object { static compile$1(p) { const o = new $L.Pattern(); o.p = p; return o; } matcher$1(s) { return new $L.Matcher($J.re(this.p, 'g'), s); } };
$L.URLEncoder = { encode$2: s => encodeURIComponent(s) };
$L.Locale = class extends $L.Object { $c(lang) { this.lang = lang; return this; } getLanguage$0() { return this.lang; } static getDefault$0() { return new $L.Locale().$c($web ? (navigator.language || 'en').slice(0, 2).toLowerCase() : 'en'); } };
$L.Locale.ENGLISH = $L.Locale.US = $L.Locale.ROOT = new $L.Locale().$c('en');
$L.DecimalFormatSymbols = class extends $L.Object { };
$L.DecimalFormat = class extends $L.Object { format$1(v) { return String(+v.toFixed(4)); } }; // the app only uses 0.####

// ---- dates ----
$L.TimeZone = { getTimeZone$1: z => z, getDefault$0: () => ({ getOffset$1: t => -new Date(t).getTimezoneOffset() * 60000 }) };
$L.Date = class extends $L.Object { $c(t) { this.t = t === undefined ? Date.now() : t; return this; } getTime$0() { return this.t; } };
const $DIAS = 'domingo segunda-feira terça-feira quarta-feira quinta-feira sexta-feira sábado'.split(' '), $MESES = 'janeiro fevereiro março abril maio junho julho agosto setembro outubro novembro dezembro'.split(' ');
const $DAYS = 'Sunday Monday Tuesday Wednesday Thursday Friday Saturday'.split(' '), $MONTHS = 'January February March April May June July August September October November December'.split(' ');
$L.DateFormat = class extends $L.Object {
  static getTimeInstance$1() { const f = new $L.DateFormat(); f.short = true; return f; }
  setTimeZone$1(z) { this.utc = z === 'UTC' || z === 'GMT'; }
  format$1(d) {
    const t = new Date(d.t);
    if (this.short) return t.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const g = k => t[(this.utc ? 'getUTC' : 'get') + k](), two = n => String(n).padStart(2, '0');
    const pt = this.lang && this.lang.lang === 'pt', $DAYS_ = pt ? $DIAS : $DAYS, $MONTHS_ = pt ? $MESES : $MONTHS;
    return this.p.replace(/'([^']*)'|(y+|M+|d+|H+|m+|s+|E+)/g, (m, q, k) => q !== undefined ? q : k[0] === 'y' ? g('FullYear') : k[0] === 'M' ? k.length > 3 ? $MONTHS_[g('Month')] : k.length === 3 ? $MONTHS_[g('Month')].slice(0, 3) : k.length === 2 ? two(g('Month') + 1) : g('Month') + 1
      : k[0] === 'E' ? k.length > 3 ? $DAYS_[g('Day')] : $DAYS_[g('Day')].slice(0, 3) : k.length > 1 ? two(g({ d: 'Date', H: 'Hours', m: 'Minutes', s: 'Seconds' }[k[0]])) : g({ d: 'Date', H: 'Hours', m: 'Minutes', s: 'Seconds' }[k[0]]));
  }
  /** Only for yyyy-MM-dd'T'HH:mm:ss, the one form the app reads. */
  parse$1(s) { const m = /^(\d{4})-(\d\d)-(\d\d)T(\d\d):(\d\d):(\d\d)/.exec(s); if (!m) $J.fail('ParseException', 'Unparseable date: ' + s); const n = m.slice(1).map(Number); n[1]--; return new $L.Date().$c(this.utc ? Date.UTC(...n) : new Date(...n).getTime()); }
};
$L.SimpleDateFormat = class extends $L.DateFormat { $c(p, lang) { this.p = p; this.lang = lang; return this; } };
$L.Calendar = class extends $L.Object {
  static getInstance$0() { const c = new $L.Calendar(); c.d = new Date(); return c; }
  getTimeInMillis$0() { return this.d.getTime(); } setTimeInMillis$1(t) { this.d.setTime(t); }
  part(f) { return { 1: 'FullYear', 2: 'Month', 5: 'Date', 11: 'Hours', 12: 'Minutes', 13: 'Seconds', 14: 'Milliseconds' }[f] || $J.fail('IllegalArgumentException', 'calendar field ' + f); }
  get$1(f) { return f === 7 ? this.d.getDay() + 1 : this.d['get' + this.part(f)](); } set$2(f, v) { this.d['set' + this.part(f)](v); } add$2(f, v) { this.set$2(f, this.get$1(f) + v); }
};

// ---- collections ----
class $It extends $L.Object { constructor(a, drop) { super(); this.a = a; this.i = 0; this.drop = drop; } hasNext$0() { return this.i < this.a.length; } next$0() { return this.i < this.a.length ? this.a[this.i++] : $J.fail('RuntimeException', 'no more'); } remove$0() { this.drop(this.a[this.i - 1], this); } }
const $list = c => c == null ? $J.fail('NullPointerException') : Array.isArray(c) ? c : [...c];
$L.ArrayList = class extends $L.Object {
  constructor() { super(); this.a = []; } $c(from) { if (from && typeof from === 'object') this.a = [...from]; return this; } [Symbol.iterator]() { return this.a[Symbol.iterator](); }
  ok(i, n) { if (!(i >= 0 && i < n)) $J.fail('IndexOutOfBoundsException', 'index ' + i + ', size ' + this.a.length); return i; }
  add$1(x) { this.a.push(x); return true; } add$2(i, x) { this.a.splice(this.ok(i, this.a.length + 1), 0, x); } addAll$1(c) { const b = $list(c); for (const x of b) this.a.push(x); return b.length > 0; }
  clear$0() { this.a.length = 0; } contains$1(x) { return this.indexOf$1(x) >= 0; } indexOf$1(x) { return this.a.findIndex(y => $J.eq(y, x)); } get$1(i) { return this.a[this.ok(i, this.a.length)]; } set$2(i, x) { const o = this.get$1(i); this.a[i] = x; return o; }
  isEmpty$0() { return this.a.length === 0; } size$0() { return this.a.length; } iterator$0() { return new $It(this.a, (x, it) => this.a.splice(--it.i, 1)); }
  /** A number is a position, as in the app's only such call. */
  remove$1(x) { if (typeof x === 'number') return this.a.splice(this.ok(x, this.a.length), 1)[0]; const i = this.indexOf$1(x); if (i >= 0) this.a.splice(i, 1); return i >= 0; }
  subList$2(a, b) { if (a < 0 || b > this.a.length || a > b) $J.fail('IndexOutOfBoundsException'); const l = new $L.ArrayList(); l.a = this.a.slice(a, b); return l; } toString$0() { return '[' + this.a.map($J.str).join(', ') + ']'; }
};
$L.Arrays = { equals$2: (a, b) => a.length === b.length && a.every((x, i) => x === b[i]), sort$1: a => { a.sort((x, y) => x - y); }, asList$1: a => { const l = new $L.ArrayList(); l.a = a.slice(); return l; }, fill$2: (a, v) => { a.fill(v); } };
$L.HashSet = class extends $L.Object { constructor() { super(); this.s = new Set(); } $c(from) { if (from && typeof from === 'object') for (const x of from) this.s.add(x); return this; } [Symbol.iterator]() { return this.s[Symbol.iterator](); }
  add$1(x) { const n = this.s.size; this.s.add(x); return this.s.size > n; } addAll$1(c) { const n = this.s.size; for (const x of c) this.s.add(x); return this.s.size > n; } contains$1(x) { return this.s.has(x); } remove$1(x) { return this.s.delete(x); } clear$0() { this.s.clear(); } size$0() { return this.s.size; } isEmpty$0() { return this.s.size === 0; } };
$L.LinkedHashSet = class extends $L.HashSet { };
$L.HashMap = class extends $L.Object { constructor() { super(); this.m = new Map(); } containsKey$1(k) { return this.m.has(k); } get$1(k) { const v = this.m.get(k); return v === undefined ? null : v; } isEmpty$0() { return this.m.size === 0; } clear$0() { this.m.clear(); } put$2(k, v) { const o = this.get$1(k); this.m.set(k, v); return o; } size$0() { return this.m.size; } values$0() { const l = new $L.ArrayList(); l.a = [...this.m.values()]; return l; } };
$L.LinkedHashMap = class extends $L.HashMap { };
/** Only for whole numbers as keys. */
$L.TreeMap = class extends $L.HashMap { order() { return [...this.m.keys()].sort((a, b) => a - b); } lastKey$0() { return this.order().pop(); } remove$1(k) { const v = this.get$1(k); this.m.delete(k); return v; } entrySet$0() { return this.order().map(k => ({ getKey$0: () => k, getValue$0: () => this.m.get(k) })); } };
$L.Collections = { reverseOrder$0: () => ({ compare$2: (a, b) => -$J.cmp(a, b) }), sort$1: l => { l.a.sort($J.cmp); }, sort$2: (l, c) => { l.a.sort((a, b) => c.compare$2(a, b)); } };

// ---- JSON, with Android's rules ----
const $NULL = new (class extends $L.Object { toString$0() { return 'null'; } })();
$J.wrap = v => v === null ? $NULL : Array.isArray(v) ? $J.jarr(v) : typeof v === 'object' ? $J.jobj(v) : v;
$J.jarr = a => { const o = new $L.JSONArray(); o.a = a.map($J.wrap); return o; };
$J.jobj = p => { const o = new $L.JSONObject(); for (const k in p) o.m.set(k, $J.wrap(p[k])); return o; };
$J.plain = v => v === $NULL ? null : v instanceof $L.JSONArray ? v.a.map($J.plain) : v instanceof $L.JSONObject ? Object.fromEntries([...v.m].map(([k, x]) => [k, $J.plain(x)])) : v instanceof $L.HashMap ? Object.fromEntries(v.m) : v instanceof $L.ArrayList ? v.a.map($J.plain) : v;
$J.parse = (s, list) => { let v; try { v = JSON.parse(s); } catch (e) { $J.fail('JSONException', 'Bad JSON'); } if (v === null || typeof v !== 'object' || Array.isArray(v) !== list) $J.fail('JSONException', 'Not the expected JSON'); return v; };
class $Json extends $L.Object {
  isNull$1(k) { const v = this.opt$1(k); return v === null || v === $NULL; }
  get$1(k) { const v = this.opt$1(k); return v === null ? $J.fail('JSONException', 'No value for ' + k) : v; }
  num(v) { if (typeof v === 'number') return v; if (typeof v === 'string' && v.trim() !== '' && !isNaN(v)) return Number(v); return null; }
  need(v, k) { return v === null ? $J.fail('JSONException', 'Wrong type for ' + k) : v; }
  getDouble$1(k) { return this.need(this.num(this.get$1(k)), k); } getInt$1(k) { return $J.toInt(this.getDouble$1(k)); } getLong$1(k) { return $J.toLong(this.getDouble$1(k)); } getString$1(k) { return $J.str(this.get$1(k)); }
  bool(v) { return typeof v === 'boolean' ? v : typeof v === 'string' && /^(true|false)$/i.test(v) ? v.toLowerCase() === 'true' : null; } getBoolean$1(k) { return this.need(this.bool(this.get$1(k)), k); }
  getJSONArray$1(k) { const v = this.get$1(k); return v instanceof $L.JSONArray ? v : $J.fail('JSONException', 'Not a list: ' + k); } getJSONObject$1(k) { const v = this.get$1(k); return v instanceof $L.JSONObject ? v : $J.fail('JSONException', 'Not an object: ' + k); }
  optDouble$2(k, d) { const v = this.num(this.opt$1(k)); return v === null ? d : v; } optDouble$1(k) { return this.optDouble$2(k, NaN); }
  optInt$2(k, d) { const v = this.num(this.opt$1(k)); return v === null ? d : $J.toInt(v); } optInt$1(k) { return this.optInt$2(k, 0); } optLong$2(k, d) { const v = this.num(this.opt$1(k)); return v === null ? d : $J.toLong(v); } optLong$1(k) { return this.optLong$2(k, 0); }
  optBoolean$2(k, d) { const v = this.bool(this.opt$1(k)); return v === null ? d : v; } optBoolean$1(k) { return this.optBoolean$2(k, false); } optString$2(k, d) { const v = this.opt$1(k); return v === null ? d : $J.str(v); } optString$1(k) { return this.optString$2(k, ''); }
  optJSONArray$1(k) { const v = this.opt$1(k); return v instanceof $L.JSONArray ? v : null; } optJSONObject$1(k) { const v = this.opt$1(k); return v instanceof $L.JSONObject ? v : null; }
  static good(v) { if (typeof v === 'number' && !Number.isFinite(v)) $J.fail('JSONException', 'Forbidden numeric value'); return v; }
  toString$0() { return JSON.stringify($J.plain(this)); }
}
$L.JSONArray = class extends $Json {
  put$2(i, v) { while (this.a.length < i) this.a.push($NULL); this.a[i] = $Json.good(v); return this; }
  constructor() { super(); this.a = []; } $c(s) { if (typeof s === 'string') this.a = $J.parse(s, true).map($J.wrap); else if (s instanceof $L.ArrayList) this.a = s.a.slice(); return this; }
  opt$1(i) { return i >= 0 && i < this.a.length ? this.a[i] : null; } length$0() { return this.a.length; } put$1(v) { this.a.push($Json.good(v)); return this; }
};
$L.JSONObject = class extends $Json {
  constructor() { super(); this.m = new Map(); }
  $c(s, names) { if (typeof s === 'string') { const p = $J.parse(s, false); for (const k in p) this.m.set(k, $J.wrap(p[k])); } else if (s instanceof $L.JSONObject) { for (const k of names) if (s.m.has(k)) this.m.set(k, s.m.get(k)); } else if (s instanceof $L.HashMap) for (const [k, v] of s.m) this.m.set(k, v); else if (s === null) $J.fail('NullPointerException'); return this; }
  opt$1(k) { const v = this.m.get(k); return v === undefined ? null : v; } has$1(k) { return this.m.has(k); } length$0() { return this.m.size; } keys$0() { return new $It([...this.m.keys()], k => this.m.delete(k)); }
  put$2(k, v) { if (k == null) $J.fail('JSONException', 'Names must be non-null'); if (v == null) this.m.delete(k); else this.m.set(k, $Json.good(v)); return this; } putOpt$2(k, v) { return k == null || v == null ? this : this.put$2(k, v); } remove$1(k) { const v = this.opt$1(k); this.m.delete(k); return v; }
};
$L.JSONObject.NULL = $NULL;

// ---- Android: saved settings, one entry of localStorage each ----
$J.store = $web ? { get: k => { try { return localStorage.getItem(k); } catch (e) { return null; } }, set: (k, v) => { try { localStorage.setItem(k, v); } catch (e) { $J.full = true; } }, del: k => { try { localStorage.removeItem(k); } catch (e) { } }, keys: () => { try { return Object.keys(localStorage); } catch (e) { return []; } } }
  : (() => { const m = new Map(); return { get: k => m.has(k) ? m.get(k) : null, set: (k, v) => m.set(k, v), del: k => m.delete(k), keys: () => [...m.keys()] }; })();
class $Prefs extends $L.Object {
  constructor(name) { super(); this.at = 'loot-alerts/' + name + '/'; this.m = new Map(); for (const k of $J.store.keys()) if (k.startsWith(this.at)) try { this.m.set(k.slice(this.at.length), JSON.parse($J.store.get(k))); } catch (e) { } }
  contains$1(k) { return this.m.has(k); } get(k, d) { const v = this.m.get(k); return v === undefined ? d : v; } edit$0() { return new $Edit(this); }
}
for (const k of ['Boolean', 'Float', 'Int', 'Long', 'String']) $Prefs.prototype['get' + k + '$2'] = $Prefs.prototype.get;
class $Edit extends $L.Object {
  constructor(p) { super(); this.p = p; this.todo = []; } put(k, v) { this.todo.push([k, v]); return this; } remove$1(k) { this.todo.push([k]); return this; }
  apply$0() { for (const [k, v] of this.todo) if (v == null) { this.p.m.delete(k); $J.store.del(this.p.at + k); } else if (this.p.m.get(k) !== v) { this.p.m.set(k, v); $J.store.set(this.p.at + k, JSON.stringify(v)); } this.todo = []; }
}
for (const k of ['Boolean', 'Float', 'Int', 'Long', 'String']) $Edit.prototype['put' + k + '$2'] = $Edit.prototype.put;
const $prefs = new Map();

// ---- Android: the app around the screens ----
$L.Uri = { parse$1: s => s };
$L.Intent = class extends $L.Object { $c(what, link) { this.link = typeof link === 'string' ? link : null; return this; } addFlags$1() { return this; } };
$L.Build$VERSION = { SDK_INT: 26 };
$L.Handler = class extends $L.Object { constructor() { super(); this.on = new Map(); } postDelayed$2(r, ms) { const t = setTimeout(() => { const s = this.on.get(r); if (s) s.delete(t); r.run$0(); }, ms); if (!this.on.has(r)) this.on.set(r, new Set()); this.on.get(r).add(t); return true; } removeCallbacks$1(r) { for (const t of this.on.get(r) || []) clearTimeout(t); this.on.delete(r); } };
const $nothing = new Proxy({}, { get: (t, k) => typeof k === 'string' && k.includes('$') ? (...a) => k === 'getAllPendingJobs$0' ? [] : k.startsWith('is') ? true : $nothing : undefined });
$L.Context = class extends $L.Object {
  getApplicationContext$0() { return this; } getSharedPreferences$2(n) { if (!$prefs.has(n)) $prefs.set(n, new $Prefs(n)); return $prefs.get(n); } getSystemService$1() { return $nothing; } getPackageName$0() { return 'com.rog.lootalerts'; } checkSelfPermission$1() { return 0; } requestPermissions$2() { }
  getResources$0() { return { getDisplayMetrics$0: () => ({ density: 1, scaledDensity: 1 }) }; }
};
$L.Activity = class extends $L.Context { onCreate$1() { } onPause$0() { } onResume$0() { } isFinishing$0() { return false; } isDestroyed$0() { return false; } runOnUiThread$1(r) { r.run$0(); } startActivity$1(i) { if (i.link && /^https:/.test(i.link)) window.open(i.link, '_blank', 'noopener'); } setContentView$1(v) { document.getElementById('app').replaceChildren(v.el); } };
$L.Widget = { update$1() { } };
$L.AlarmReceiver = $L.BackupJob = $L.LoadJob = $L.Object;

// ---- Android: the screens, as web page elements ----
$J.color = c => 'rgba(' + (c >> 16 & 255) + ',' + (c >> 8 & 255) + ',' + (c & 255) + ',' + ((c >>> 24) / 255).toFixed(3) + ')';
$J.over = (c, back) => { const a = (c >>> 24) / 255, m = s => Math.round((c >> s & 255) * a + (back >> s & 255) * (1 - a)); return 'rgb(' + m(16) + ',' + m(8) + ',' + m(0) + ')'; };
$J.back = 0x07090d;
$J.words = s => s; // page.js: the browser's own wording, and the chosen language
const $px = v => v + 'px';
$L.Typeface = { create$2: (name, style) => ({ name, bold: (style & 1) !== 0 }) };
$L.View = class extends $L.Object {
  $c() { this.el = this.make(); this.el.view = this; return this; }
  make() { if (!this.onDraw$1) return document.createElement('div'); const e = document.createElement('div'); e.className = 'draw'; this.canvas = document.createElement('canvas'); e.append(this.canvas); new ResizeObserver(() => this.invalidate$0()).observe(e); e.addEventListener('pointerdown', x => this.onTouchEvent$1({ getAction$0: () => 0, getX$0: () => x.offsetX })); return e; }
  getResources$0() { return $L.Context.prototype.getResources$0(); } getWidth$0() { return this.el.clientWidth; } getHeight$0() { return this.el.clientHeight; } onTouchEvent$1() { return false; }
  invalidate$0() { if (this.canvas && !this.due) { this.due = true; requestAnimationFrame(() => { this.due = false; const w = this.getWidth$0(), h = this.getHeight$0(), k = window.devicePixelRatio || 1; if (!w || !h) return; this.canvas.width = w * k; this.canvas.height = h * k; const x = this.canvas.getContext('2d'); x.scale(k, k); this.onDraw$1(new $Canvas(x)); }); } }
  setBackground$1(d) { const s = this.el.style; this.el.classList.add('cut'); this.el.classList.toggle('edge', d._edge !== 0); s.setProperty('--line', $J.over(d._line, $J.back)); s.setProperty('--fill', $J.over(d._fill, $J.back)); s.setProperty('--edge', $J.color(d._edge)); }
  setBackgroundColor$1(c) { this.el.style.background = $J.color(c); } setContentDescription$1(s) { this.el.setAttribute('aria-label', s); } setFocusableInTouchMode$1() { } setMinimumHeight$1(v) { this.el.style.minHeight = $px(v); } setMinimumWidth$1(v) { this.el.style.minWidth = $px(v); } setMinHeight$1(v) { this.setMinimumHeight$1(v); } setMinWidth$1(v) { this.setMinimumWidth$1(v); }
  setPadding$4(l, t, r, b) { this.el.style.padding = [t, r, b, l].map($px).join(' '); } setSaveEnabled$1() { } setStateListAnimator$1() { } getTop$0() { const p = this.el.parentElement; return p ? this.el.offsetTop - p.offsetTop : 0; } setVisibility$1(v) { this.el.classList.toggle('gone', v === 8); this.el.style.visibility = v === 4 ? 'hidden' : ''; } setSelected$1(on) { this.el.setAttribute('aria-pressed', on); } setEnabled$1(on) { this.el.disabled = !on; this.el.classList.toggle('off', !on); }
  setOnClickListener$1(l) { const e = this.el; if (e.tagName !== 'BUTTON') { e.classList.add('tap'); e.tabIndex = 0; e.setAttribute('role', 'button'); e.onkeydown = x => { if (x.target === e && (x.key === 'Enter' || x.key === ' ')) { x.preventDefault(); l.onClick$1(this); } }; } e.onclick = l ? x => { x.stopPropagation(); l.onClick$1(this); } : null; }
};
$L.LinearLayout$LayoutParams = class extends $L.Object { constructor() { super(); this.topMargin = this.bottomMargin = this.leftMargin = this.rightMargin = 0; } $c(w, h, k) { this.w = w; this.h = h; this.k = k || 0; return this; } };
class $Group extends $L.View {
  addView$2(v, p) { this.lay(v, p); this.el.append(v.el); } addView$1(v) { this.addView$2(v, this.col ? new $L.LinearLayout$LayoutParams().$c(-1, -2) : new $L.LinearLayout$LayoutParams().$c(-2, -2)); } removeAllViews$0() { this.el.replaceChildren(); }
  lay(v, p) {
    const s = v.el.style, main = this.col ? p.h : p.w, side = this.col ? p.w : p.h;
    if (p.topMargin) s.marginTop = $px(p.topMargin); if (p.bottomMargin) s.marginBottom = $px(p.bottomMargin); if (p.leftMargin) s.marginLeft = $px(p.leftMargin); if (p.rightMargin) s.marginRight = $px(p.rightMargin);
    s.flex = p.k > 0 ? p.k + ' ' + p.k + ' 0px' : main >= 0 ? '0 0 ' + $px(main) : main === -1 ? '1 1 100%' : this.col ? '0 0 auto' : '0 1 auto';
    if (p.k > 0) s[this.col ? 'minHeight' : 'minWidth'] = s[this.col ? 'minHeight' : 'minWidth'] || 0;
    if (side >= 0) s[this.col ? 'width' : 'height'] = $px(side); else s.alignSelf = side === -1 ? 'stretch' : this.col ? 'flex-start' : '';
    if (this.col && p.h >= 0 && p.k === 0) s.height = $px(p.h);
  }
}
$L.LinearLayout = class extends $Group {
  constructor() { super(); this.col = false; } make() { const e = super.make(); e.className = 'lin'; return e; }
  setOrientation$1(o) { this.col = o === 1; this.el.classList.toggle('col', this.col); } setGravity$1(g) { this.el.style.alignItems = this.col ? (g & 7) === 1 ? 'center' : (g & 7) === 5 ? 'flex-end' : '' : (g & 112) === 16 ? 'center' : ''; }
};
$L.FrameLayout = class extends $Group { constructor() { super(); this.col = true; } make() { const e = super.make(); e.className = 'lin col'; return e; } };
$L.ScrollView = class extends $L.FrameLayout { make() { const e = super.make(); e.className = 'scroll'; return e; } scrollTo$2(x, y) { this.el.scrollTo(x, y); } smoothScrollTo$2(x, y) { this.scrollTo$2(x, y); } post$1(r) { setTimeout(() => r.run$0(), 0); return true; } };
$L.TextView = class extends $L.View {
  make() { const e = document.createElement(this.tag || 'div'); e.className = 'text'; this.in = document.createElement('span'); e.append(this.in); return e; }
  setText$1(s) { if (s instanceof $L.SpannableStringBuilder) this.in.replaceChildren(...s.nodes()); else this.in.textContent = $J.words($J.str(s)); }
  setTextSize$1(v) { this.el.style.fontSize = $px(v); } setTextColor$1(c) { this.el.style.color = $J.color(c); } setTypeface$1(t) { this.el.classList.toggle('narrow', t.name === 'sans-serif-condensed'); this.el.classList.toggle('mono', t.name === 'monospace'); this.el.style.fontWeight = t.bold ? 700 : 400; }
  setLetterSpacing$1(v) { this.el.style.letterSpacing = v + 'em'; } setSingleLine$0() { this.setSingleLine$1(true); } setSingleLine$1(on) { this.el.classList.toggle('one', on); } setEllipsize$1() { } setMaxLines$1() { }
  setGravity$1(g) { const x = g & 7, s = this.el.style; s.justifyContent = s.textAlign = x === 1 ? 'center' : x === 5 ? 'right' : ''; s.alignItems = (g & 112) === 16 ? 'center' : ''; }
};
$L.Button = class extends $L.TextView { constructor() { super(); this.tag = 'button'; } $c() { super.$c(); this.el.type = 'button'; this.setGravity$1(17); return this; } };
$L.TextUtils$TruncateAt = { END: 1 };
$L.InputFilter$LengthFilter = class extends $L.Object { $c(n) { this.n = n; return this; } };
$L.EditText = class extends $L.TextView {
  make() { this.heard = []; this.kind = 1; return this.box(document.createElement('input')); }
  box(e) { e.classList.add('edit'); e.spellcheck = false; e.autocomplete = 'off'; e.addEventListener('input', () => { if ((this.kind & 15) === 2) { const t = e.value.replace(this.kind & 8192 ? /[^\d.,]/g : /\D/g, ''); if (t !== e.value) e.value = t; } this.tell(); }); e.addEventListener('keydown', x => { if (x.key === 'Enter' && e.tagName === 'INPUT') e.blur(); }); return e; }
  tell() { for (const l of this.heard) l.afterTextChanged$1(this.getText$0()); }
  setText$1(s) { this.el.value = $J.str(s); this.tell(); } getText$0() { const v = this.el.value; return { toString$0: () => v, length$0: () => v.length }; } length$0() { return this.el.value.length; } setSelection$1() { } setHint$1(s) { this.el.placeholder = s; } setHintTextColor$1() { } setImeOptions$1() { }
  setInputType$1(k) { this.kind = k; if (this.el.tagName === 'INPUT') { this.el.type = (k & 4095) === 129 ? 'password' : 'text'; this.el.inputMode = (k & 15) !== 2 ? '' : k & 8192 ? 'decimal' : 'numeric'; } }
  setSingleLine$1(on) { if (on || this.el.tagName === 'TEXTAREA') return; const o = this.el, e = document.createElement('textarea'); e.className = o.className; e.style.cssText = o.style.cssText; e.placeholder = o.placeholder; e.value = o.value; e.setAttribute('aria-label', o.getAttribute('aria-label') || ''); if (o.parentNode) o.replaceWith(e); this.el = this.box(e); this.el.view = this; }
  setMinLines$1(n) { this.el.rows = n; } setFilters$1(f) { this.el.maxLength = f[0].n; } addTextChangedListener$1(l) { this.heard.push(l); }
};
$L.Switch = class extends $L.View { make() { const e = document.createElement('label'); e.className = 'switch'; this.box = document.createElement('input'); this.box.type = 'checkbox'; e.append(this.box, document.createElement('i')); return e; } setContentDescription$1(s) { this.box.setAttribute('aria-label', s); } setChecked$1(on) { this.box.checked = on; } setOnCheckedChangeListener$1(l) { this.box.onchange = () => l.onCheckedChanged$2(this, this.box.checked); } };
$L.SeekBar = class extends $L.View {
  make() { const e = document.createElement('input'); e.type = 'range'; e.className = 'slide'; e.min = 0; e.step = 1; e.oninput = () => this.l && this.l.onProgressChanged$3(this, +e.value, true); e.onchange = () => this.l && this.l.onStopTrackingTouch$1(this); return e; }
  setMax$1(n) { this.el.max = n; } getProgress$0() { return +this.el.value; } setProgress$1(v) { this.el.value = v; } setOnSeekBarChangeListener$1(l) { this.l = l; }
};
$L.ArrayAdapter = class extends $L.Object { $c(c, layout, items) { this.items = items; return this; } setDropDownViewResource$1() { } };
$L.Spinner = class extends $L.View {
  make() { const e = document.createElement('select'); e.className = 'edit'; return e; } setAdapter$1(a) { this.el.replaceChildren(...a.items.map(s => { const o = document.createElement('option'); o.textContent = $J.words(s); return o; })); } setSelection$1(i) { this.el.selectedIndex = i; } getSelectedItemPosition$0() { return this.el.selectedIndex; }
  setOnItemSelectedListener$1(l) { const say = () => l.onItemSelected$4(null, this, this.el.selectedIndex, 0); this.el.onchange = say; setTimeout(say, 0); }
};
$L.ForegroundColorSpan = class extends $L.Object { $c(c) { this.c = c; return this; } };
$L.SpannableStringBuilder = class extends $L.Object { constructor() { super(); this.s = ''; this.spans = []; } append$1(t) { this.s += t; return this; } length$0() { return this.s.length; } setSpan$4(o, a, b) { this.spans.push([a, b, o.c]); }
  nodes() { const out = []; let at = 0; for (const [a, b, c] of this.spans) { if (a > at) out.push(document.createTextNode(this.s.slice(at, a))); const e = document.createElement('span'); e.style.color = $J.color(c); e.textContent = this.s.slice(a, b); out.push(e); at = b; } if (at < this.s.length) out.push(document.createTextNode(this.s.slice(at))); return out; } };
$L.Toast = class extends $L.Object { static makeText$3(c, s) { const t = new $L.Toast(); t.s = s; return t; } show$0() { const e = document.createElement('div'); e.className = 'toast'; e.setAttribute('role', 'status'); e.textContent = this.s; document.body.append(e); setTimeout(() => e.remove(), 4500); } };
$L.AlertDialog$Builder = class extends $L.Object {
  constructor() { super(); this.no = []; } setTitle$1(s) { this.title = s; return this; } setMessage$1(s) { this.said = s; return this; } setView$1(v) { this.view = v; return this; } setItems$2(a, l) { this.items = a; this.pick = l; return this; } setNegativeButton$2(s, l) { this.no.push([s, l, -2]); return this; } setCancelable$1() { return this; } setPositiveButton$2(s, l) { this.yes = [s, l, -1]; return this; }
  show$0() {
    document.querySelectorAll('dialog').forEach(d => d.remove());
    const d = document.createElement('dialog'), h = document.createElement('h2'); h.textContent = this.title || ''; d.append(h);
    const end = (l, i) => { d.close(); d.remove(); if (l) l.onClick$2(null, i); };
    if (this.said) { const p = document.createElement('p'); p.textContent = this.said; d.append(p); }
    if (this.view) d.append(this.view.el);
    (this.items || []).forEach((s, i) => { const b = document.createElement('button'); b.type = 'button'; b.className = 'item'; b.textContent = s; b.onclick = () => end(this.pick, i); d.append(b); });
    const row = document.createElement('div'); row.className = 'answers';
    for (const [s, l, i] of [...this.no, ...(this.yes ? [this.yes] : [])]) { const b = document.createElement('button'); b.type = 'button'; b.textContent = s; b.onclick = () => end(l, i); row.append(b); }
    d.append(row); document.body.append(d); d.addEventListener('keydown', e => { if (e.key === 'Enter' && e.target.tagName === 'INPUT' && this.yes) { e.preventDefault(); end(this.yes[1], -1); } }); d.showModal();
  }
};
// Drawing, for the growth graph.
$L.Drawable = $L.Object;
$L.Paint$Style = { FILL: 1, STROKE: 2 };
$L.Paint = class extends $L.Object { constructor() { super(); this.wide = 1; this.c = -1; this.size = 12; } setColor$1(c) { this.c = c; } setStrokeWidth$1(w) { this.wide = w; } setStyle$1(s) { this.style = s; } setTextSize$1(v) { this.size = v; } setTypeface$1() { } font() { return this.size + 'px "Roboto Condensed", Bahnschrift, "Arial Narrow", sans-serif'; } measureText$1(s) { const x = $L.Paint.x || ($L.Paint.x = document.createElement('canvas').getContext('2d')); x.font = this.font(); return x.measureText(s).width; } };
$L.Path = class extends $L.Object { constructor() { super(); this.p = $web ? new Path2D() : null; } moveTo$2(x, y) { this.p.moveTo(x, y); } lineTo$2(x, y) { this.p.lineTo(x, y); } close$0() { this.p.closePath(); } };
class $Canvas { constructor(x) { this.x = x; } use(p) { this.x.fillStyle = this.x.strokeStyle = $J.color(p.c); this.x.lineWidth = p.wide; this.x.font = p.font(); return p.style === 2; }
  drawLine$5(a, b, c, d, p) { this.use(p); this.x.beginPath(); this.x.moveTo(a, b); this.x.lineTo(c, d); this.x.stroke(); } drawRect$5(a, b, c, d, p) { this.use(p); this.x.fillRect(a, b, c - a, d - b); } drawCircle$4(a, b, r, p) { this.use(p); this.x.beginPath(); this.x.arc(a, b, r, 0, 7); this.x.fill(); } drawPath$2(q, p) { if (this.use(p)) this.x.stroke(q.p); else this.x.fill(q.p); } drawText$4(s, a, b, p) { this.use(p); this.x.fillText(s, a, b); } }
class R extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$attr extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$color extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$drawable extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$id extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$layout extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$mipmap extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$style extends $L.Object {
$c$0(){super.$c();
return this;}
}
class R$xml extends $L.Object {
$c$0(){super.$c();
return this;}
}
class Bonus extends $L.Object {
$c$0(){super.$c();
return this;}
static order$1(priority){return ($S.equals$1(priority,"high")?15:($S.equals$1(priority,"low")?5:10));
}
static ties$2(lands,country){let me=null;
for(let i=0;(i<lands.length$0());i++){if($S.equals$1(lands.getJSONObject$1(i).optString$1("_id"),country)){me=lands.getJSONObject$1(i);
}}let out=new $L.JSONObject().$c().put$2("c",country);
let mates=new $L.JSONArray().$c();
let pacts=((me===null)?null:me.optJSONArray$1("defensivePacts"));
let alliance=((me===null)?"":me.optString$1("allianceId"));
let all=0;
let ours=0;
for(let i=0;(i<lands.length$0());i++){let c=lands.getJSONObject$1(i);
let size=c.optDouble$2("currentDevelopment",0);
all=(all+size);
if((($S.isEmpty$0(alliance)||me.isNull$1("allianceId"))||!$S.equals$1(alliance,c.optString$1("allianceId")))){continue;
}ours=(ours+size);
mates.put$1(c.optString$1("_id"));
}
let share=((all>0)?((ours/all)*100):0);
return out.put$2("pacts",((pacts===null)?new $L.JSONArray().$c():pacts)).put$2("mates",mates).put$2("al",$L.Math.max$2(0,(20-(4*$L.Math.max$2(0,(share-10))))));
}
static places$1(regions){let out=new $L.JSONObject().$c();
let it=regions.keys$0();
while(it.hasNext$0()){let id=it.next$0();
let r=regions.optJSONObject$1(id);
let up=((r===null)?null:r.optJSONObject$1("activeUpgradeLevels"));
if((r===null)){continue;
}let bunker=((up===null)?0:up.optInt$1("bunker"));
let base=((up===null)?0:up.optInt$1("base"));
let cut=(r.optBoolean$2("isLinkedToCapital",true)?0:1);
if((((bunker+base)+cut)>0)){out.put$2(id,new $L.JSONArray().$c().put$1(bunker).put$1(base).put$1(cut));
}}
return out;
}
static unit$2(id,mu){let up=((mu===null)?null:mu.optJSONObject$1("activeUpgradeLevels"));
let type=(((mu===null)||mu.isNull$1("type"))?"":mu.optString$1("type"));
return new $L.JSONObject().$c().put$2("id",id).put$2("type",type).put$2("hq",Math.imul(Math.imul((((up===null)?0:up.optInt$1("headquarters"))),5),(($S.equals$1(type,"privateMercenary")?2:1))));
}
static in$2(ids,id){for(let i=0;((ids!==null)&&(i<ids.length$0()));i++){if($S.equals$1(id,ids.optString$1(i))){return true;
}}return false;
}
static of$7(b,attacks,ties,unit,places,byCountry,byUnit){let side=(attacks?b._attCountry:b._defCountry);
let type=unit.optString$1("type");
let army=$S.equals$1(type,"stateArmy");
let hired=$S.equals$1(type,"privateMercenary");
let own=(!$S.isEmpty$0(side)&&$S.equals$1(side,ties.optString$1("c")));
let mate=Bonus.in$2(ties.optJSONArray$1("mates"),side);
let pact=Bonus.in$2(ties.optJSONArray$1("pacts"),side);
let friend=((own||mate)||pact);
let v=((unit.optDouble$2("hq",0)+Math.imul(byCountry,((army?2:1))))+Math.imul(byUnit,((hired?2:1))));
if(own){v=(v+20);
}else {if(mate){v=(v+ties.optDouble$2("al",0));
}if(pact){v=(v+10);
}}
if(army){v=(v+(friend?5:(-5)));
}let place=places.optJSONArray$1((attacks?b._attRegion:b._defRegion));
if((place!==null)){if(friend){v=(v+Math.imul(place.optInt$1((attacks?1:0)),5));
}if((place.optInt$1(2)===1)){v=(v+(-25));
}}
return v;
}
}
class Bonus$Field extends $L.Object {
constructor(){super();this._me=null;this._all=null;this._usual=0;this._seen=new $L.HashMap().$c();}
$c$3(me,all,usual){super.$c();
this._me=me;
this._all=all;
this._usual=usual;
return this;}
static battle$1(link){return ($S.startsWith$1(link,"https://app.warera.io/battle/")?$S.substring$1(link,$S.length$0("https://app.warera.io/battle/")):link);
}
best$1(link){let a=this._all.optJSONArray$1(Bonus$Field.battle$1(link));
return ((a===null)?this._usual:$L.Math.max$2(a.optDouble$1(0),a.optDouble$1(1)));
}
at$1(link){let id=Bonus$Field.battle$1(link);
let p=this._seen.get$1(id);
if((p===null)){p=this._me.with$1(this.best$1(link));
this._seen.put$2(id,p);
}
return p;
}
says$2(link,title){let a=this._all.optJSONArray$1(Bonus$Field.battle$1(link));
if((a===null)){return "";
}let x=a.optDouble$1(0);
let y=a.optDouble$1(1);
let v=$L.Math.max$2(x,y);
let at=$S.indexOf$1(title," vs ");
let n=(((((v>0)?"+":""))+$L.Math.round$1(v))+"%");
return ((($L.Math.abs$1((x-y))<0.5)||(at<0))?((v===0)?"":n):((n+" for ")+(((x>y)?$S.substring$2(title,0,at):$S.substring$1(title,(at+4))))));
}
}
class Books extends $L.Object {
$c$0(){super.$c();
return this;}
static consumed$1(good){return $S.matches$1(good,"bread|steak|cookedFish|lightAmmo|ammo|heavyAmmo|cocain");
}
static note$4(day,account,debit,credit){let a=day.optJSONArray$1(account);
if((a===null)){a=new $L.JSONArray().$c("[0,0]");
}day.put$2(account,a.put$2(0,(a.getDouble$1(0)+debit)).put$2(1,(a.getDouble$1(1)+credit)));
}
static move$4(day,debit,credit,amount){if((amount<0)){Books.move$4(day,credit,debit,(-amount));
return;
}
if((amount===0)){return;
}Books.note$4(day,debit,amount,0);
Books.note$4(day,credit,0,amount);
}
static store$4(stock,good,n,cost){let a=stock.optJSONArray$1(good);
stock.put$2(good,((a===null)?new $L.JSONArray().$c().put$1(n).put$1(cost):a.put$2(0,(a.getDouble$1(0)+n)).put$2(1,(a.getDouble$1(1)+cost))));
}
static take$3(stock,good,n){let a=stock.optJSONArray$1(good);
if(((a===null)||!((n>0)))){return [0,0];
}let have=a.getDouble$1(0);
let k=$L.Math.min$2(have,n);
let cost=((have<=0)?0:((a.getDouble$1(1)*k)/have));
if(((have-k)<1.0E-9)){stock.remove$1(good);
}else {a.put$2(0,(have-k)).put$2(1,(a.getDouble$1(1)-cost));
}return [k,cost];
}
static takeGear$3(gear,g,byStats){let id=g.optString$1("id");
let stats=$L.String.valueOf$1(g.opt$1("st"));
let at=(-1);
for(let i=0;((i<gear.size$0())&&(at<0));i++){if((!$S.isEmpty$0(id)&&$S.equals$1(id,gear.get$1(i).getString$1(0)))){at=i;
}}for(let i=0;((byStats&&(i<gear.size$0()))&&(at<0));i++){if(($S.equals$1(g.optString$1("i"),gear.get$1(i).getString$1(1))&&$S.equals$1(stats,gear.get$1(i).getString$1(2)))){at=i;
}}if((at<0)){return $J.arr([2],0);
}let a=gear.remove$1(at);
return [a.getDouble$1(3),a.optInt$1(4)];
}
static step$2(t,user){let k=t.optString$1("transactionType");
return ($S.equals$1(k,"openCase")?1:(($S.equals$1(k,"craftItem")||$S.equals$1(k,"dismantleItem"))?2:($S.equals$1(user,t.optString$1("sellerId"))?3:0)));
}
static invest$4(o,day,good,n){if(!((n>0))){return;
}let cost=Books.take$3(o.getJSONObject$1("stock"),good,n)[1];
o.put$2(good,(o.optDouble$2(good,0)+n)).put$2("built",(o.optDouble$2("built",0)+cost));
Books.move$4(day,"factories","stock",cost);
Books.note$4(day,($S.equals$1(good,"steel")?"#steel":"#concrete"),n,0);
}
static divest$4(o,day,good,n){let all=(o.optDouble$2("steel",0)+o.optDouble$2("concrete",0));
if((!((n>0))||!((all>0)))){return;
}let cost=(o.optDouble$2("built",0)*$L.Math.min$2(1,(n/all)));
let back=(cost*0.8);
o.put$2(good,$L.Math.max$2(0,(o.optDouble$2(good,0)-n))).put$2("built",(o.optDouble$2("built",0)-cost));
Books.move$4(day,"stock","factories",back);
Books.move$4(day,"fees","factories",(cost-back));
if((back>0)){Books.store$4(o.getJSONObject$1("stock"),good,(n*0.8),back);
}Books.note$4(day,($S.equals$1(good,"steel")?"#steel":"#concrete"),0,n);
}
static add$6(books,records,user,built,scrap,now){let o=((books===null)?new $L.JSONObject().$c():books);
if(!o.has$1("days")){o.put$2("days",new $L.JSONObject().$c());
}if(!o.has$1("stock")){o.put$2("stock",new $L.JSONObject().$c());
}let days=o.getJSONObject$1("days");
let stock=o.getJSONObject$1("stock");
let gear=new $L.ArrayList().$c();
let kept=o.optJSONArray$1("gear");
for(let i=0;((kept!==null)&&(i<kept.length$0()));i++){gear.add$1(kept.getJSONArray$1(i));
}let order=new $L.ArrayList().$c(records);
let me=user;
$L.Collections.sort$2(order,new (class extends $L.Object {
compare$2(p,q){let k=$S.compareTo$1(p.optString$1("createdAt"),q.optString$1("createdAt"));
return ((k!==0)?k:$L.Integer.compare$2(Books.step$2(p,me),Books.step$2(q,me)));
}
})().$c());
let steel=((built===null)?0:(built[0]-o.optDouble$2("steel",0)));
let concrete=((built===null)?0:(built[1]-o.optDouble$2("concrete",0)));
for(let t of order){let at=Core.parseTime$1(t.optString$1("createdAt"));
if((at<=0)){continue;
}let date=Core.dayOf$1(at);
let type=t.optString$1("transactionType");
let good=t.optString$1("itemCode");
if(!days.has$1(date)){days.put$2(date,new $L.JSONObject().$c());
}let day=days.getJSONObject$1(date);
let n=t.optDouble$2("quantity",1);
let money=t.optDouble$2("money",0);
if((($S.equals$1(type,"dismantleItem")||$S.equals$1(type,"craftItem"))||$S.equals$1(type,"openCase"))){let pieces=Core.gearIn$1(t);
if(pieces.isEmpty$0()){continue;
}let g=pieces.get$1(0);
let r=Core.rarity$1(g.getString$1("i"));
if($S.equals$1(type,"dismantleItem")){let cost=Books.takeGear$3(gear,g,false)[0];
if((cost<=0)){continue;
}let left=(cost*$L.Math.min$2(1,(n/Core._SCRAPS[r])));
Books.move$4(day,"stock","gear",left);
Books.move$4(day,"wear","gear",(cost-left));
Books.store$4(stock,"scraps",n,left);
}
else if($S.equals$1(type,"craftItem")){let cost=(Books.take$3(stock,"scraps",n)[1]+Books.take$3(stock,"steel",Core._STEEL[r])[1]);
Books.move$4(day,"gear","stock",cost);
if((cost>0)){gear.add$1(Books.piece$2(g,cost));
}}
else {let cost=Books.take$3(stock,good,1)[1];
let worth=$L.Math.min$2(cost,(Core._SCRAPS[r]*scrap));
Books.move$4(day,"gear","stock",worth);
Books.move$4(day,"cases","stock",(cost-worth));
if((worth>0)){gear.add$1(Books.piece$2(g,worth).put$1(1));
}}
continue;
}
let in$=$S.equals$1(user,t.optString$1("sellerId"));
let paid=$S.equals$1(user,t.optString$1("buyerId"));
if((((in$===paid)||!((money>0)))||Core.ours$2(t,(in$?"seller":"buyer")))){continue;
}if($S.equals$1(type,"trading")){if(paid){Books.move$4(day,(Books.consumed$1(good)?"used":"stock"),"cash",money);
if(Books.consumed$1(good)){continue;
}Books.store$4(stock,good,n,money);
if(($S.equals$1(good,"steel")&&(steel>0))){let k=$L.Math.min$2(steel,n);
Books.invest$4(o,day,good,k);
steel=(steel-k);
}
if(($S.equals$1(good,"concrete")&&(concrete>0))){let k=$L.Math.min$2(concrete,n);
Books.invest$4(o,day,good,k);
concrete=(concrete-k);
}
}
else {let had=Books.take$3(stock,good,n);
let part=((n>0)?((money*had[0])/n):0);
Books.move$4(day,"cash","stock",had[1]);
Books.move$4(day,"cash","trade",(part-had[1]));
Books.move$4(day,"cash",($S.matches$1(good,"scraps|case[0-9]+|woodenCase|toolbox")?"prizes":"made"),(money-part));
}
}
else if($S.equals$1(type,"itemMarket")){let pieces=Core.gearIn$1(t);
if(paid){Books.move$4(day,"gear","cash",money);
for(let g of pieces){gear.add$1(Books.piece$2(g,(money/pieces.size$0())));
}}
else {let cost=0;
let cased=false;
for(let g of pieces){let had=Books.takeGear$3(gear,g,true);
cost=(cost+had[0]);
cased=!!(cased|(had[1]>0));
}
Books.move$4(day,"cash","gear",cost);
Books.move$4(day,"cash",((cost<=0)?"prizes":(cased?"cases":"trade")),(money-cost));
}
}
else if(in$){Books.move$4(day,"cash","pay",money);
}else {Books.move$4(day,(($S.equals$1(type,"donation")||$S.equals$1(type,"articleTip"))?"gifts":"fees"),"cash",money);
}}
let date=Core.dayOf$1(now);
if((books===null)){if((steel>0)){o.put$2("steel",(o.optDouble$2("steel",0)+steel));
steel=0;
}
if((concrete>0)){o.put$2("concrete",(o.optDouble$2("concrete",0)+concrete));
concrete=0;
}
}
if(((((steel>0)||(concrete>0))||(steel<0))||(concrete<0))){if(!days.has$1(date)){days.put$2(date,new $L.JSONObject().$c());
}let day=days.getJSONObject$1(date);
Books.invest$4(o,day,"steel",steel);
Books.invest$4(o,day,"concrete",concrete);
Books.divest$4(o,day,"steel",(-steel));
Books.divest$4(o,day,"concrete",(-concrete));
}
let left=new $L.JSONArray().$c();
for(let g of gear){left.put$1(g);
}let end=Core.dayOf$1((now-(62*86400000)));
let gone=new $L.ArrayList().$c();
let it=days.keys$0();
while(it.hasNext$0()){let k=it.next$0();
if(($S.compareTo$1(k,end)<0)){gone.add$1(k);
}}
for(let k of gone){days.remove$1(k);
}return o.put$2("gear",left);
}
static piece$2(g,cost){try{return new $L.JSONArray().$c().put$1(g.optString$1("id")).put$1(g.optString$1("i")).put$1($L.String.valueOf$1(g.opt$1("st"))).put$1(cost);
}
catch($e1){$e1=$J.ex($e1);if($e1 instanceof $L.JSONException){let e=$e1;{return new $L.JSONArray().$c();
}
}else throw $e1;}
}
static built$2(factories,costs){let steel=0;
let concrete=0;
for(let i=0;(i<factories.length$0());i++){let f=factories.optJSONObject$1(i);
if(((f===null)||!f.has$1("concrete"))){return null;
}concrete=(concrete+f.optDouble$2("concrete",0));
let up=f.optJSONObject$1("activeUpgradeLevels");
for(let kind of Books._UPGRADES){let c=costs.optJSONArray$1(kind);
let level=((up===null)?1:up.optInt$2(kind,1));
for(let k=1;((c!==null)&&(k<=level));k++){steel=(steel+c.optDouble$2(k,0));
}}
}
return ((factories.length$0()===0)?null:[steel,concrete]);
}
static sum$4(books,skip,days,noon){let out=new $L.HashMap().$c();
let all=books.optJSONObject$1("days");
for(let i=skip;((all!==null)&&(i<(skip+days)));i++){let d=all.optJSONObject$1(Core.dayOf$1((noon-(i*86400000))));
if((d===null)){continue;
}let it=d.keys$0();
while(it.hasNext$0()){let k=it.next$0();
let a=d.optJSONArray$1(k);
if(!out.containsKey$1(k)){out.put$2(k,$J.arr([2],0));
}out.get$1(k)[0]=(out.get$1(k)[0]+a.optDouble$1(0));
out.get$1(k)[1]=(out.get$1(k)[1]+a.optDouble$1(1));
}
}
return out;
}
static net$2(sums,account){let a=sums.get$1(account);
return ((a===null)?0:(a[0]-a[1]));
}
static income$1(sums){let v=0;
for(let k of Books._INCOME){v=(v-Books.net$2(sums,k));
}return v;
}
static expenses$1(sums){let v=0;
for(let k of Books._EXPENSE){v=(v+Books.net$2(sums,k));
}return v;
}
static readingAt$2(history$,time){let best=null;
for(let i=0;(i<history$.length$0());i++){let r=history$.optJSONArray$1(i);
if((((r!==null)&&($L.Math.abs$1((r.optLong$1(0)-time))<=(3*3600000)))&&(((best===null)||($L.Math.abs$1((r.optLong$1(0)-time))<$L.Math.abs$1((best.optLong$1(0)-time))))))){best=r;
}}
return best;
}
}
class Bounty extends $L.Object {
$c$0(){super.$c();
return this;}
static cases$3(me,plain,elite){return ((((($L.Math.min$2(100,me._loot)/100)*$L.Math.min$2(1,me._precision))*0.85)*plain)+(0.0036*elite));
}
static offers$8(list,me,bonus,usual,friends,cases,cost,now){let out=new $L.ArrayList().$c();
for(let i=0;(i<list.length$0());i++){let o=list.optJSONObject$1(i);
let w=((o===null)?null:o.optJSONArray$1("w"));
let b=((o===null)?null:bonus.optJSONArray$1(o.optString$1("b")));
if(((w===null)||(o.optLong$1("c")<(now-Math.imul(10,60000))))){continue;
}let t=o.optString$1("t");
let at=$S.indexOf$1(t," vs ");
for(let s=0;(s<2);s++){let pool=w.optDouble$2(Math.imul(2,s),0);
let rate=w.optDouble$2((Math.imul(2,s)+1),0);
if(((pool<1)||(rate<=0))){continue;
}let f=new Bounty$Offer().$c$0();
f._battle=o.optString$1("b");
f._link=o.optString$1("l");
f._title=t;
f._attacks=(s===0);
f._pool=pool;
f._rate=rate;
f._closes=o.optLong$1("c");
f._side=((at<0)?t:((s===0)?$S.substring$2(t,0,at):$S.substring$1(t,(at+4))));
f._against=((friends!==null)&&friends.contains$1(o.optString$1(((s===0)?"y":"x"))));
f._bonus=((b===null)?usual:b.optDouble$2(s,usual));
let here=me.with$1(f._bonus);
f._perHit=here.perHit$0();
f._pays=((f._perHit/1000)*rate);
f._cases=cases;
f._cost=cost;
f._now=me.hitsAt$1(now);
out.add$1(f);
}
}
$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(a,b){return ((a._against!==b._against)?((a._against?1:(-1))):$L.Double.compare$2(b._pays,a._pays));
}
})().$c());
return out;
}
static contracts$2(page,now){let items=page.optJSONArray$1("items");
let out=new $L.JSONArray().$c();
for(let i=0;((items!==null)&&(i<items.length$0()));i++){let o=items.optJSONObject$1(i);
let ends=((o===null)?0:Core.parseTime$1(o.optString$1("expiresAt")));
if((ends<=now)){continue;
}let b=o.opt$1("battle");
let k=o.optDouble$2("currentPerK",0);
out.put$1(new $L.JSONObject().$c().put$2("b",((b instanceof $L.JSONObject)?(b).optString$1("_id"):$L.String.valueOf$1(b))).put$2("a",!$S.equals$1("defender",o.optString$1("forCountrySide"))).put$2("d",o.optDouble$2("minimumDamage",0)).put$2("k",((k>0)?k:o.optDouble$2("initialPerK",0))).put$2("m",o.optDouble$2("budget",0)).put$2("e",ends).put$2("p",o.optBoolean$1("professionalsOnly")));
}
return out;
}
}
class Bounty$Offer extends $L.Object {
constructor(){super();this._battle=null;this._link=null;this._title=null;this._side=null;this._attacks=false;this._against=false;this._pool=0;this._rate=0;this._bonus=0;this._closes=0;this._perHit=0;this._pays=0;this._cases=0;this._cost=0;this._now=0;}
$c$0(){super.$c();
return this;}
net$0(){return ((this._pays+this._cases)-this._cost);
}
most$0(){return $J.toInt($L.Math.ceil$1((this._pool/$L.Math.max$2(1.0E-9,this._pays))));
}
take$0(){return $L.Math.min$2(this._pool,(this._now*this._pays));
}
worth$0(){return (((!this._against&&(this.net$0()>=0))&&(this._pays>=(0.25*this._cost)))&&(this.take$0()>=3));
}
}
class Builder extends $L.Object {
$c$0(){super.$c();
return this;}
static cost$1(level){return $J.div(Math.imul(level,((level+1))),2);
}
static prize$1(damage){let m=(damage/1000000);
if((m<=0)){return 0;
}let i=1;
while(((i<(Builder._PRIZES.length-1))&&(m>Builder._PRIZES[i][0]))){i++;
}let a=Builder._PRIZES[(i-1)];
let b=Builder._PRIZES[i];
let slope=($L.Math.log$1((b[1]/a[1]))/$L.Math.log$1((b[0]/a[0])));
return (a[1]*$L.Math.pow$2((m/a[0]),slope));
}
static value$3(f,q,i){return ((Builder._BASE[i]+(Builder._STEP[i]*((q._skill[i]+q._mastery[i]))))+f._free[i]);
}
static day$5(f,q,shop,battle,fights){let d=new Builder$Day().$c$0();
d._work=(((0.24*Builder.value$3(f,q,9))*Builder.value$3(f,q,10))*shop._work);
d._factories=(f.factories$1(q._skill[12])+(f._crew*((((q._skill[11]+q._mastery[11])-f._skill[11])-f._mastery[11]))));
if(q._rest){return d;
}let w=q._gear[0];
let he=q._gear[1];
let ch=q._gear[2];
let gl=q._gear[3];
let pa=q._gear[4];
let bo=q._gear[5];
let precise=(Builder.value$3(f,q,1)+(((gl===null)?0:gl._a)));
let over=$L.Math.max$2(0,(precise-100));
let sure=($L.Math.min$2(100,precise)/100);
let crit=($L.Math.min$2(100,(Builder.value$3(f,q,2)+(((w===null)?0:w._b))))/100);
let attack=((Builder.value$3(f,q,0)+(((w===null)?0:w._a)))+(4*over));
d._perHit=(((((attack*((1+Builder._AMMO_BONUS[q._ammo])))*((q._pill?1.6:1)))*((1+(f._rank/100))))*((1+(battle/100))))*(((sure*((1+((crit*((Builder.value$3(f,q,3)+(((he===null)?0:he._a)))))/100))))+(((1-sure))*0.5))));
let armor=((Builder.value$3(f,q,4)+(((ch===null)?0:ch._a)))+(((pa===null)?0:pa._a)));
let dodge=(Builder.value$3(f,q,5)+(((bo===null)?0:bo._a)));
let taken=(40/((armor+40)));
let struck=(40/((dodge+40)));
let life=Builder.value$3(f,q,6);
let fill=(q._pill?1.8:2.4);
d._meals=(fill*Builder.value$3(f,q,8));
d._hits=((((fill*life)+((d._meals*Builder._FOOD_HEALS[q._food])*life)))/(((10*taken)*struck)));
d._damage=(d._hits*d._perHit);
let wear=0;
for(let i=1;(i<6);i++){if((q._gear[i]!==null)){wear=(wear+q._gear[i]._wear);
}}d._gear=(d._hits*(((((w===null)?0:w._wear))+(struck*wear))));
d._ammo=((q._ammo===0)?0:(d._hits*shop.of$1(Builder._AMMO[q._ammo])));
d._food=(d._meals*shop.of$1(Builder._FOOD[q._food]));
d._pill=(q._pill?shop.of$1("cocain"):0);
d._cases=((((d._hits*$L.Math.min$2(100,Builder.value$3(f,q,7)))/100)*sure)*0.85);
d._caseCoins=((d._cases*shop.of$1("case1"))+((d._hits*0.0036)*shop.of$1("case2")));
let n=$L.Math.max$2(1,$L.Math.min$2(fights,d._hits));
d._prizes=(n*Builder.prize$1((d._damage/n)));
d._bounty=((d._damage/1000000)*shop._bounty);
return d;
}
static now$2(f,w){let q=new Builder$Plan().$c$0();
q._skill=f._skill.slice();
q._mastery=f._mastery.slice();
for(let x of f._worn){q._gear[x._slot]=x;
}for(let i=0;(i<Builder._AMMO.length);i++){if($S.equals$1(Builder._AMMO[i],f._ammo)){q._ammo=i;
}}q._food=2;
q._pill=(w._pill===1);
return q;
}
static best$3(f,shop,w){let s=new Builder$Search().$c$3(f,shop,w);
let now=Builder.now$2(f,w);
if((w._goal===0)){s._rate=0;
return s.find$1(now);
}
s._rate=(-1);
let most=s.find$1(now);
if(((w._goal===2)||(Builder.day$5(f,most,shop,w._battle,w._fights).of$1(w._part)>=(-w._budget)))){return most;
}let good=null;
let top$=w._rarity;
let both=(w._skills&&w._gear);
for(w._rarity=(w._gear?$L.Math.min$2(3,top$):top$);(w._rarity<=top$);w._rarity++){for(let part=(both?0:1);(part<2);part++){let low=0;
let high=1200;
for(let i=0;(i<10);i++){s._rate=((i===0)?0:((i===1)?100:(((low+high))/2)));
if((part===0)){w._skills=false;
}let at=s.find$1(now);
if((part===0)){w._skills=true;
}if((Builder.day$5(f,at,shop,w._battle,w._fights).of$1(w._part)>=(-w._budget))){low=$L.Math.max$2(low,s._rate);
}else {high=$L.Math.min$2(high,s._rate);
}s._rate=(-2.0);
at=s.climb$1(at);
if(((good===null)||(s.score$1(at)>s.score$1(good)))){good=at;
}}
}
}w._rarity=top$;
return good;
}
static economy$3(f,shop,w){let best=null;
let top$=(-1.0E18);
for(let c=(w._keep?f._skill[12]:0);(c<=((w._keep?f._skill[12]:10)));c++){for(let g=0;(g<=10);g++){for(let e=0;(e<=10);e++){let left=(((f._points-Builder.cost$1(c))-Builder.cost$1(g))-Builder.cost$1(e));
if((left<0)){break;
}let q=Builder.now$2(f,w);
$L.Arrays.fill$2(q._skill,0);
q._rest=true;
let p=0;
while(((p<10)&&(Builder.cost$1((p+1))<=left))){p++;
}q._skill[12]=c;
q._skill[11]=g;
q._skill[9]=e;
q._skill[10]=p;
let v=Builder.day$5(f,q,shop,0,1).of$1(1);
if((v>(top$+1.0E-9))){top$=v;
best=q;
}
}
}}return best;
}
static economy$4(f,shop,w,slide){let rich=Builder.economy$3(f,shop,w);
if((slide<=0)){return rich;
}w._part=0;
w._goal=1;
w._budget=((-((1-slide)))*Builder.day$5(f,rich,shop,0,1).of$1(1));
return Builder.best$3(f,shop,w);
}
static war$4(f,shop,w,slide){w._part=2;
w._goal=((slide>=1)?2:0);
let at=Builder.best$3(f,shop,w);
if(((slide<=0)||(slide>=1))){return at;
}let high=Builder.day$5(f,at,shop,w._battle,w._fights).war$0();
w._goal=2;
let low=Builder.day$5(f,Builder.best$3(f,shop,w),shop,w._battle,w._fights).war$0();
w._goal=1;
w._budget=(-((high+(((low-high))*slide))));
return Builder.best$3(f,shop,w);
}
static at$4(f,shop,w,level){let g=new Builder$Fighter().$c$0();
g._points=Math.imul(4,level);
g._free=f._free;
g._rank=f._rank;
g._sites=f._sites;
g._crew=f._crew;
g._fresh=f._fresh;
g._build=f._build;
g._fit=f._fit;
let x=new Builder$Wish().$c$0();
x._battle=w._battle;
x._fights=w._fights;
x._rarity=w._rarity;
x._pill=w._pill;
x._keep=false;
let rich=Builder.economy$3(g,shop,x);
let made=Builder.day$5(g,rich,shop,0,1).left$0();
g._skill[12]=rich._skill[12];
let mix=Builder.best$3(g,shop,x);
let spent=0;
for(let i=0;(i<=8);i++){spent=(spent+Builder.cost$1(mix._skill[i]));
}let both=$L.Math.max$2(made,Builder.day$5(g,mix,shop,w._battle,w._fights).left$0());
x._part=2;
x._keep=true;
g._skill[12]=$L.Math.min$2(rich._skill[12],$L.Math.max$2(0,(g._sites.length-2)));
g._skill[11]=0;
let hard=Builder.best$3(g,shop,x);
for(let i of [9,10,11]){hard._skill[i]=0;
}return [made,both,Builder.day$5(g,hard,shop,w._battle,w._fights).left$0(),spent];
}
static lands$6(all,battles,mine,unit,places,least){let has=new $L.HashMap().$c();
let foes=null;
for(let i=0;(i<all.length$0());i++){let c=all.getJSONObject$1(i);
let r=c.optJSONObject$1("strategicResources");
if($S.equals$1(c.optString$1("_id"),mine)){foes=c.optJSONArray$1("warsWith");
}r=((r===null)?null:r.optJSONObject$1("resources"));
if((r===null)){continue;
}let sum=has.get$1(Builder.club$1(c));
if((sum===null)){sum=new $L.HashMap().$c();
has.put$2(Builder.club$1(c),sum);
}
for(let k of Builder._RESOURCE){let a=r.optJSONArray$1(k);
if((a!==null)){sum.put$2(k,(a.length$0()+((sum.containsKey$1(k)?sum.get$1(k):0))));
}}
}
let out=new $L.ArrayList().$c();
for(let i=0;(i<all.length$0());i++){let c=all.getJSONObject$1(i);
let ranks=c.optJSONObject$1("rankings");
let pop=((ranks===null)?null:ranks.optJSONObject$1("countryActivePopulation"));
let l=new Builder$Land().$c$0();
l._id=c.optString$1("_id");
l._name=c.optString$1("name");
l._citizens=((pop===null)?0:pop.optInt$1("value"));
l._ours=$S.equals$1(l._id,mine);
if(((l._citizens<least)&&!l._ours)){continue;
}let w=c.optJSONArray$1("warsWith");
l._wars=((w===null)?0:w.length$0());
for(let k=0;((foes!==null)&&(k<foes.length$0()));k++){l._enemy=!!(l._enemy|$S.equals$1(l._id,foes.optString$1(k)));
}let sum=has.get$1(Builder.club$1(c));
for(let k=0;((sum!==null)&&(k<Builder._RESOURCE.length));k++){if(sum.containsKey$1(Builder._RESOURCE[k])){l._free[Builder._RAISES[k]]=(Builder._STEP[Builder._RAISES[k]]*$L.Math.floor$1(($L.Math.sqrt$1(sum.get$1(Builder._RESOURCE[k]))+1.0E-9)));
}}let ties=Bonus.ties$2(all,l._id);
let v=new $L.ArrayList().$c();
for(let b of battles){v.add$1($L.Math.max$2(Bonus.of$7(b,true,ties,unit,places,(Builder.named$2(b._orders[0],l._id)?10:0),0),Bonus.of$7(b,false,ties,unit,places,(Builder.named$2(b._orders[2],l._id)?10:0),0)));
}$L.Collections.sort$2(v,$L.Collections.reverseOrder$0());
let n=$L.Math.min$2(5,v.size$0());
for(let k=0;(k<n);k++){l._bonus=(l._bonus+(v.get$1(k)/n));
}out.add$1(l);
}
return out;
}
static club$1(c){return ((c.isNull$1("allianceId")||$S.isEmpty$0(c.optString$1("allianceId")))?c.optString$1("_id"):c.optString$1("allianceId"));
}
static named$2(a,id){for(let i=0;((a!==null)&&(i<a.length$0()));i++){if($S.equals$1(id,a.optString$1(i))){return true;
}}return false;
}
static judge$5(lands,f,now,shop,fights){let free=f._free;
for(let l of lands){f._free=l._free;
l._day=Builder.day$5(f,now,shop,l._bonus,fights);
}
f._free=free;
$L.Collections.sort$2(lands,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2(b._day.left$0(),a._day.left$0());
}
})().$c());
}
}
class Builder$Piece extends $L.Object {
constructor(){super();this._code=null;this._slot=0;this._rarity=0;this._a=0;this._b=0;this._price=0;this._wear=0;}
$c$5(code,a,b,price,scrap){super.$c();
this._code=code;
this._a=a;
this._b=b;
this._price=price;
this._slot=Core.slot$1(code);
this._rarity=Core.rarity$1(code);
this._wear=($L.Math.max$2(0,(price-((Core._SCRAPS[this._rarity]/3)*scrap)))/100);
return this;}
}
class Builder$Fighter extends $L.Object {
constructor(){super();this._id="";this._name="";this._level=0;this._points=0;this._masteries=0;this._skill=$J.arr([13],0);this._mastery=$J.arr([13],0);this._free=$J.arr([13],0);this._rank=0;this._worn=new $L.ArrayList().$c();this._ammo="";this._sites=[];this._crew=0;this._fresh=0;this._build=90;this._fit=0;this._guessed=false;}
$c$0(){super.$c();
return this;}
factories$1(companies){let v=0;
for(let i=0;(i<(2+companies));i++){v=(v+((i<this._sites.length)?this._sites[i]:$L.Math.max$2(0,(this._fresh-((((this._build*((i+1)))+this._fit))/90)))));
}return v;
}
static parse$3(u,gear,shop){let f=new Builder$Fighter().$c$0();
let s=u.getJSONObject$1("skills");
let lv=u.optJSONObject$1("leveling");
f._id=u.optString$1("_id");
f._name=u.optString$1("username");
f._level=((lv===null)?0:lv.optInt$1("level"));
let used=0;
let high=0;
for(let i=0;(i<13);i++){let o=s.optJSONObject$1(Builder._KEYS[i]);
if((o===null)){continue;
}f._skill[i]=o.optInt$1("level");
f._mastery[i]=o.optInt$1("mastery");
f._free[i]=o.optDouble$2("strategic",0);
used=(used+Builder.cost$1(f._skill[i]));
high=(high+Builder.cost$1(f._mastery[i]));
}
let all=((lv===null)?0:lv.optInt$1("totalSkillPoints"));
f._points=((all>0)?$L.Math.max$2(used,all):used);
f._masteries=$L.Math.max$2(high,(f._level-50));
let a=s.optJSONObject$1("attack");
f._rank=((a===null)?0:a.optDouble$2("militaryRankPercent",0));
if((gear!==null)){for(let k of ["weapon","helmet","chest","gloves","pants","boots"]){let g=gear.optJSONObject$1(k);
if((g===null)){continue;
}let st=Core.stats$1(g);
if((st.length$0()===0)){continue;
}let code=g.optString$1("code");
f._worn.add$1(shop.piece$3(code,st.optInt$1(0),st.optInt$1(1)));
}
}if(((gear!==null)&&!gear.isNull$1("ammo"))){f._ammo=gear.optString$1("ammo");
}return f;
}
save$0(){let l=new $L.JSONArray().$c();
let m=new $L.JSONArray().$c();
let e=new $L.JSONArray().$c();
let w=new $L.JSONArray().$c();
for(let i=0;(i<13);i++){l.put$1(this._skill[i]);
m.put$1(this._mastery[i]);
e.put$1(this._free[i]);
}
for(let q of this._worn){w.put$1(new $L.JSONArray().$c().put$1(q._code).put$1(q._a).put$1(q._b));
}return new $L.JSONObject().$c().put$2("id",this._id).put$2("n",this._name).put$2("lv",this._level).put$2("p",this._points).put$2("mp",this._masteries).put$2("v",2).put$2("l",l).put$2("m",m).put$2("f",e).put$2("r",this._rank).put$2("w",w).put$2("a",this._ammo);
}
static load$2(o,shop){if(((o===null)||(o.optInt$1("v")<2))){return null;
}let f=new Builder$Fighter().$c$0();
f._id=o.optString$1("id");
f._name=o.optString$1("n");
f._level=o.optInt$1("lv");
f._points=o.optInt$1("p");
f._masteries=o.optInt$1("mp");
f._rank=o.optDouble$2("r",0);
f._ammo=o.optString$1("a");
let l=o.optJSONArray$1("l");
let m=o.optJSONArray$1("m");
let e=o.optJSONArray$1("f");
let w=o.optJSONArray$1("w");
for(let i=0;(i<13);i++){f._skill[i]=l.optInt$1(i);
f._mastery[i]=((m===null)?0:m.optInt$1(i));
f._free[i]=((e===null)?0:e.optDouble$2(i,0));
}
for(let i=0;((w!==null)&&(i<w.length$0()));i++){let q=w.optJSONArray$1(i);
f._worn.add$1(shop.piece$3(q.optString$1(0),q.optInt$1(1),q.optInt$1(2)));
}
return f;
}
}
class Builder$Shop extends $L.Object {
constructor(){super();this._goods=new $L.HashMap().$c();this._slots=new $L.ArrayList().$c();this._codes=new $L.HashMap().$c();this._work=0;this._bounty=14;this._typical=false;}
$c$3(prices,sales,work){super.$c();
this._work=work;
for(let i=0;(i<Builder._GOODS.length);i++){let v=((prices===null)?0:prices.optDouble$2(Builder._GOODS[i],0));
this._goods.put$2(Builder._GOODS[i],((v>0)?v:Builder._GOODS_PRICE[i]));
}
for(let i=0;(i<6);i++){this._slots.add$1(new $L.ArrayList().$c());
}for(let one of $S.split$1("knife:34/5/1.8,39/5/2.2;gun:55/8/4.3,60/10/4.4;rifle:82/15/13,86/14/13.5,89/13/13.3;sniper:105/17/44,115/20/60.3,120/18/58;tank:154/34/162.7,161/27/142.9,169/26/150.9,168/32/169;jet:221/47/420,249/47/430,282/48/480;helmet1:1/1.5,8/1.5,15/1.5;helmet2:16/4.3,23/4.3,30/4.5;helmet3:31/13,41/13,50/17.7;helmet4:73/48,80/57.5,90/74.4;helmet5:92/117.8,101/120.8,110/147.3;helmet6:128/346,135/355,142/373;gloves1:1/1.4,3/1.5,5/1.5;gloves2:6/4.3,8/4.3,10/5;gloves3:11/13,13/13.1,15/18.2;gloves4:21/42.8,23/49.9,25/62.5;gloves5:31/146,34/159.6,40/192.4;gloves6:52/389,55/406,60/454.5;chest1:1/1.4,3/1.5,5/1.5;chest2:6/4.3,8/4.3,10/4.4;chest3:11/12.9,13/13.3,15/16.2;chest4:22/45.4,26/53.9,30/71.9;chest5:38/119,43/136.8,50/154.8;chest6:62/350,68/350,69/355;pants1:1/1.4,3/1.5,5/1.5;pants2:6/4.3,8/4.3,10/4.3;pants3:11/13,13/13.7,15/18.4;pants4:21/45.7,26/57.8,30/71.4;pants5:37/119,44/136,50/157.8;pants6:61/350,68/355,70/383;boots1:1/1.4,3/1.5,5/1.5;boots2:6/4.3,8/4.3,10/4.3;boots3:11/13,13/13,15/17.5;boots4:21/47.1,23/54,25/68;boots5:32/157.2,35/177.6,40/217;boots6:52/430,56/481.9,60/579.5",";")){let code=$S.substring$2(one,0,$S.indexOf$1(one,String.fromCharCode(58)));
let seen=new $L.ArrayList().$c();
let o=((sales===null)?null:sales.optJSONObject$1(code));
let q=((o===null)?null:o.optJSONArray$1("p"));
let stats=Core._STATS[Core.slot$1(code)].length;
let by=new $L.HashMap().$c();
let order=new $L.ArrayList().$c();
for(let i=0;((q!==null)&&(i<q.length$0()));i++){let r=q.optJSONArray$1(i);
if((((r===null)||(r.optInt$1(0)<100))||(r.length$0()<(2+stats)))){continue;
}let k=((r.optInt$1(2)+"/")+(((stats>1)?r.optInt$1(3):0)));
if(!by.containsKey$1(k)){by.put$2(k,new $L.ArrayList().$c());
order.add$1(k);
}
if((by.get$1(k).size$0()<7)){by.get$1(k).add$1((r.optDouble$1(1)/1000));
}}
for(let k of order){let v=by.get$1(k);
$L.Collections.sort$1(v);
seen.add$1(new Builder$Piece().$c$5(code,$L.Integer.parseInt$1($S.substring$2(k,0,$S.indexOf$1(k,String.fromCharCode(47)))),$L.Integer.parseInt$1($S.substring$1(k,($S.indexOf$1(k,String.fromCharCode(47))+1))),v.get$1($J.div(v.size$0(),2)),this.scrap$0()));
}
if((seen.size$0()<3)){this._typical=true;
seen.clear$0();
for(let t of $S.split$1($S.substring$1(one,($S.indexOf$1(one,String.fromCharCode(58))+1)),",")){let w=$S.split$1(t,"/");
seen.add$1(new Builder$Piece().$c$5(code,$L.Integer.parseInt$1(w[0]),((w.length>2)?$L.Integer.parseInt$1(w[1]):0),$L.Double.parseDouble$1(w[(w.length-1)]),this.scrap$0()));
}
}
this._codes.put$2(code,seen);
for(let x of seen){let beaten=false;
for(let y of seen){beaten=!!(beaten|(((((y!==x)&&(y._a>=x._a))&&(y._b>=x._b))&&(y._wear<=x._wear))&&((((y._a>x._a)||(y._b>x._b))||(y._wear<x._wear)))));
}if(!beaten){this._slots.get$1(x._slot).add$1(x);
}}
}
return this;}
scrap$0(){return this._goods.get$1("scraps");
}
of$1(code){let v=this._goods.get$1(code);
return ((v===null)?0:v);
}
piece$3(code,a,b){let best=1.0E18;
let price=0;
let all=this._codes.get$1(code);
if((all!==null)){for(let q of all){let d=($L.Math.abs$1((q._a-a))+Math.imul(3,$L.Math.abs$1((q._b-b))));
if((d<best)){best=d;
price=q._price;
}
}
}return new Builder$Piece().$c$5(code,a,b,price,this.scrap$0());
}
}
class Builder$Plan extends $L.Object {
constructor(){super();this._skill=$J.arr([13],0);this._mastery=$J.arr([13],0);this._gear=$J.arr([6],null);this._ammo=1;this._food=0;this._pill=false;this._rest=false;}
$c$0(){super.$c();
return this;}
copy$0(){let q=new Builder$Plan().$c$0();
q._skill=this._skill.slice();
q._mastery=this._mastery.slice();
q._gear=this._gear.slice();
q._ammo=this._ammo;
q._food=this._food;
q._pill=this._pill;
q._rest=this._rest;
return q;
}
}
class Builder$Day extends $L.Object {
constructor(){super();this._damage=0;this._hits=0;this._perHit=0;this._gear=0;this._ammo=0;this._food=0;this._pill=0;this._cases=0;this._caseCoins=0;this._prizes=0;this._bounty=0;this._work=0;this._meals=0;this._factories=0;}
$c$0(){super.$c();
return this;}
out$0(){return (((this._gear+this._ammo)+this._food)+this._pill);
}
in$0(){return ((((this._caseCoins+this._prizes)+this._bounty)+this._work)+this._factories);
}
left$0(){return (this.in$0()-this.out$0());
}
war$0(){return (((this._caseCoins+this._prizes)+this._bounty)-this.out$0());
}
of$1(part){return ((part===1)?(this._work+this._factories):((part===2)?this.war$0():this.left$0()));
}
even$0(){return ((this._damage<=0)?0:(((((this.out$0()-this._caseCoins)-this._prizes))/this._damage)*1000));
}
}
class Builder$Wish extends $L.Object {
constructor(){super();this._part=0;this._keep=true;this._goal=0;this._rarity=4;this._pill=0;this._budget=0;this._battle=50;this._fights=2;this._skills=true;this._gear=true;}
$c$0(){super.$c();
return this;}
}
class Builder$Search extends $L.Object {
constructor(){super();this._f=null;this._shop=null;this._w=null;this._rate=0;}
$c$3(f,shop,w){super.$c();
this._f=f;
this._shop=shop;
this._w=w;
return this;}
score$1(q){let d=Builder.day$5(this._f,q,this._shop,this._w._battle,this._w._fights);
let v=d.of$1(this._w._part);
if((this._rate===(-2.0))){return ((v>=(-this._w._budget))?(d._damage/1000000):(v-1000000));
}return ((this._rate<0)?((d._damage/1000000)+(v*1.0E-7)):(v+((d._damage/1000000)*this._rate)));
}
fixed$1(i){return ((i===12)&&this._w._keep);
}
spare$1(q){let s=this._f._points;
for(let v of q._skill){s=(s-Builder.cost$1(v));
}return s;
}
unspent$1(q){let s=this._f._masteries;
for(let v of q._mastery){s=(s-Builder.cost$1(v));
}return s;
}
climb$1(start){let best=start;
let top$=this.score$1(best);
for(let round=0;(round<250);round++){let next=null;
let high=(top$+1.0E-9);
let free=this.spare$1(best);
if(this._w._skills){for(let i=0;(i<13);i++){if(((best._skill[i]>=10)||this.fixed$1(i))){continue;
}let need=((best._skill[i]+1)-free);
if((need<=0)){let t=best.copy$0();
t._skill[i]++;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
continue;
}
for(let j=0;(j<13);j++){if(((j===i)||this.fixed$1(j))){continue;
}let got=0;
for(let x=1;(x<=best._skill[j]);x++){got=(got+((best._skill[j]-x)+1));
if((got>=need)){let t=best.copy$0();
t._skill[i]++;
t._skill[j]=(t._skill[j]-x);
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
break;
}
for(let k=(j+1);(k<13);k++){if(((((k!==i)&&!this.fixed$1(k))&&(best._skill[k]>0))&&((got+best._skill[k])>=need))){let t=best.copy$0();
t._skill[i]++;
t._skill[j]=(t._skill[j]-x);
t._skill[k]--;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
}}
}
}
let left=this.unspent$1(best);
for(let i=0;((this._f._masteries>0)&&(i<13));i++){for(let j=(-1);(j<13);j++){for(let k=j;(k<13);k++){if((((((i===12)||(j===i))||(k===i))||((j>=0)&&(best._mastery[j]===0)))||((k>=0)&&(best._mastery[k]===0)))){continue;
}let got=((left+(((j<0)?0:best._mastery[j])))+((((k<0)||(k===j))?0:best._mastery[k])));
if((got<(best._mastery[i]+1))){continue;
}let t=best.copy$0();
t._mastery[i]++;
if((j>=0)){t._mastery[j]--;
}if(((k>=0)&&(k!==j))){t._mastery[k]--;
}let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
}}}
if(this._w._gear){for(let i=0;(i<6);i++){for(let x of this._shop._slots.get$1(i)){if(((x._rarity<=this._w._rarity)&&(x!==best._gear[i]))){let t=best.copy$0();
t._gear[i]=x;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
}if((best._gear[i]!==null)){let t=best.copy$0();
t._gear[i]=null;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
}
}
for(let i=0;(i<Builder._AMMO.length);i++){if((i!==best._ammo)){let t=best.copy$0();
t._ammo=i;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
}for(let i=0;(i<Builder._FOOD.length);i++){if((i!==best._food)){let t=best.copy$0();
t._food=i;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
}if((this._w._pill===0)){let t=best.copy$0();
t._pill=!t._pill;
let s=this.score$1(t);
if((s>high)){high=s;
next=t;
}
}
if((next===null)){break;
}best=next;
top$=high;
}
return best;
}
find$1(now){let from=new $L.ArrayList().$c();
now=now.copy$0();
if(this._w._gear){for(let i=0;(i<6);i++){if(((now._gear[i]!==null)&&(now._gear[i]._rarity>this._w._rarity))){now._gear[i]=null;
}}}from.add$1(now);
let shapes=[[6,5,6,5,5,5,5,0,5,0,0,0,0],[2,6,1,0,6,6,6,9,6,1,1,0,0],[1,3,1,1,2,2,2,3,1,8,8,0,3]];
for(let n=0;(n<((this._w._skills?shapes.length:1)));n++){for(let r=1;(r<=((this._w._gear?this._w._rarity:1)));r=(r+((n===0)?1:3))){let q=now.copy$0();
if(this._w._skills){q._skill=shapes[n].slice();
if(this._w._keep){q._skill[12]=now._skill[12];
}for(let i=0;(this.spare$1(q)<0);i=(((i+1))%13)){if(((q._skill[i]>0)&&!this.fixed$1(i))){q._skill[i]--;
}}}
if(this._w._gear){for(let i=0;(i<6);i++){q._gear[i]=null;
for(let x of this._shop._slots.get$1(i)){if(((x._rarity===r)&&(((q._gear[i]===null)||((x._a+Math.imul(3,x._b))>(q._gear[i]._a+Math.imul(3,q._gear[i]._b))))))){q._gear[i]=x;
}}}
}from.add$1(q);
}
}let best=null;
let top$=(-1.0E18);
for(let q of from){let t=this.climb$1(q);
let s=this.score$1(t);
if((s>top$)){top$=s;
best=t;
}
}
return best;
}
}
class Builder$Land extends $L.Object {
constructor(){super();this._id=null;this._name=null;this._citizens=0;this._wars=0;this._bonus=0;this._free=$J.arr([13],0);this._enemy=false;this._ours=false;this._day=null;}
$c$0(){super.$c();
return this;}
}
class Copy extends $L.Object {
$c$0(){super.$c();
return this;}
static make$2(c,now){let p=Scanner.prefs$1(c);
let g=Scanner.log$1(c);
let user=p.getString$2("userId","");
let s=new $L.JSONObject().$c();
for(let k of Copy._SWITCHES){if(p.contains$1(k)){s.put$2(k,p.getBoolean$2(k,true));
}}for(let n of Copy._NUMBERS){if(p.contains$1(n[0])){s.put$2(n[0],p.getInt$2(n[0],0));
}}for(let k of Copy._TRAINER){if(p.contains$1(k)){s.put$2(k,($L.Math.round$1((p.getFloat$2(k,0)*1000))/1000));
}}if(p.contains$1("cookie")){s.put$2("cookie",true);
}let week=Core.weekStart$1(now);
for(let k of Copy._LEAGUE){if((p.getLong$2((k+"At"),0)===week)){s.put$2(k,p.getInt$2(k,0));
}}return new $L.JSONObject().$c().put$2("app","Loot Alerts").put$2("copy",1).put$2("at",now).put$2("user",user).put$2("name",p.getString$2("name","")).put$2("settings",s).put$2("prices",Scanner.list$2(p,"priceAlerts")).put$2("growth",Scanner.history$1(c)).put$2("fights",Scanner.json$2(g,("fights:"+user))).put$2("items",Scanner.list$2(g,("items:"+user))).put$2("gone",Scanner.json$2(g,("gone:"+user))).put$2("staff",Scanner.list$2(g,("staff:"+user))).put$2("league",new $L.JSONObject().$c().put$2("week",week).put$2("rivals",Copy.names$1(c)));
}
static names$1(c){let out=new $L.JSONArray().$c();
for(let n of Core.rivalNames$2(Scanner.league$1(c),Scanner.league$1(c).optLong$1("week"))){out.put$1(new $L.JSONObject().$c().put$2("name",n));
}return out;
}
static read$1(text){let o=new $L.JSONObject().$c(text);
if((!$S.equals$1(o.optString$1("app"),"Loot Alerts")||(o.optInt$1("copy")!==1))){throw new $L.JSONException().$c("Not a copy from Loot Alerts");
}if(((!$S.matches$1(o.optString$1("user"),"[0-9a-f]{24}")||$S.isEmpty$0(o.optString$1("name")))||($S.length$0(o.optString$1("name"))>60))){throw new $L.JSONException().$c("No player in this copy");
}return o;
}
static use$3(c,o,now){let p=Scanner.prefs$1(c);
let g=Scanner.log$1(c);
let h=Scanner.growth$1(c);
let user=o.getString$1("user");
if(!$S.equals$1(user,p.getString$2("userId",""))){Scanner.become$3(p,user,o.getString$1("name"));
}let e=p.edit$0();
let s=o.optJSONObject$1("settings");
let league=o.optJSONObject$1("league");
if((s===null)){s=new $L.JSONObject().$c();
}for(let k of Copy._SWITCHES){if(s.has$1(k)){e.putBoolean$2(k,s.optBoolean$2(k,true));
}}for(let n of Copy._NUMBERS){let low=n[1];
let v=s.optInt$2(n[0],(low-1));
if(((v>=low)&&(v<=n[2]))){e.putInt$2(n[0],v);
}}
for(let k of Copy._TRAINER){let v=s.optDouble$2(k,(-1));
if(((v>=0)&&(v<100000))){e.putFloat$2(k,v);
}}
if(((league!==null)&&(league.optLong$1("week")===Core.weekStart$1(now)))){for(let k of Copy._LEAGUE){let v=s.optInt$1(k);
if(((v>0)&&(v<100000))){e.putInt$2(k,v).putLong$2((k+"At"),Core.weekStart$1(now));
}}
}if((s.optBoolean$1("cookie")&&!p.contains$1("cookie"))){e.putString$2("cookie","closed");
}let prices=Core.goodPrices$1(o.optJSONArray$1("prices"));
if((prices.length$0()>0)){e.putString$2("priceAlerts",prices.toString$0());
}e.remove$1("alerted").remove$1("looked").apply$0();
{h.edit$0().putString$2(user,Core.mergeReadings$3(Scanner.history$1(c),o.optJSONArray$1("growth"),now).toString$0()).apply$0();
}
{let gone=Scanner.json$2(g,("gone:"+user));
let more=o.optJSONObject$1("gone");
let it=((more===null)?new $L.JSONObject().$c().keys$0():more.keys$0());
while(it.hasNext$0()){let k=it.next$0();
if((($S.length$0(k)<=60)&&(gone.length$0()<2000))){gone.put$2(k,1);
}}
g.edit$0().putString$2(("fights:"+user),Core.mergeFights$2(Scanner.json$2(g,("fights:"+user)),o.optJSONObject$1("fights")).toString$0()).putString$2(("items:"+user),Core.mergeItems$2(Scanner.list$2(g,("items:"+user)),o.optJSONArray$1("items")).toString$0()).putString$2(("gone:"+user),gone.toString$0()).apply$0();
let people=o.optJSONArray$1("staff");
let good=new $L.JSONArray().$c();
for(let i=0;((people!==null)&&(i<$L.Math.min$2(60,people.length$0())));i++){let one=((people.optJSONObject$1(i)===null)?null:Trainer.clean$1(people.optJSONObject$1(i)));
if((one!==null)){good.put$1(one);
}}
if((good.length$0()>0)){g.edit$0().putString$2(("staff:"+user),good.toString$0()).apply$0();
}let names=Core.rivalNames$2(league,Core.weekStart$1(now));
if(!names.isEmpty$0()){Scanner.leagueNames$2(c,names);
}}
}
}
class Core extends $L.Object {
constructor(){super();this._http=null;this._seen=new $L.HashMap().$c();}
static need$1(damage){return ((damage<1000000)?$L.String.format$3($L.Locale.ENGLISH,"%,d",[damage]):$L.String.format$3($L.Locale.ENGLISH,"%.2fM",[($L.Math.ceil$1((damage/10000))/100)]));
}
static brief$1(damage){return ((damage<1000)?$L.String.valueOf$1(damage):((damage<1000000)?$L.String.format$3($L.Locale.ENGLISH,"%.1fK",[($L.Math.ceil$1((damage/100))/10)]):Core.need$1(damage)));
}
static exact$1(v){let s=$L.String.format$3($L.Locale.ENGLISH,"%.2f",[($L.Math.floor$1(((v*100)+1.0E-6))/100)]);
return ($S.endsWith$1(s,"0")?$S.substring$2(s,0,($S.length$0(s)-1)):s);
}
static most$1(v){return (($L.Math.abs$1((v-$L.Math.rint$1(v)))<0.005)?$L.String.valueOf$1($L.Math.round$1(v)):Core.exact$1(v));
}
static addReading$3(history$,at,figures){let now=new $L.JSONArray().$c().put$1(at);
for(let v of figures){now.put$1(($L.Math.round$1((v*100))/100));
}let all=new $L.JSONArray().$c();
let out=new $L.JSONArray().$c();
for(let i=0;(i<history$.length$0());i++){if((history$.getJSONArray$1(i).getLong$1(0)<at)){all.put$1(history$.getJSONArray$1(i));
}}all.put$1(now);
for(let i=0;(i<all.length$0());i++){let t=all.getJSONArray$1(i).getLong$1(0);
let size=(((at-t)>(8*86400000))?86400000:3600000);
if((((i===0)||(i===(all.length$0()-1)))||($J.div(all.getJSONArray$1((i+1)).getLong$1(0),size)!==$J.div(t,size)))){out.put$1(all.getJSONArray$1(i));
}}
return out;
}
static figureAt$3(history$,figure,t){let before=null;
for(let i=0;(i<history$.length$0());i++){let r=history$.optJSONArray$1(i);
let at=r.optLong$1(0);
if((at===t)){return r.optDouble$2((figure+1),0);
}if((at>t)){if((before===null)){return NaN;
}let a=before.optDouble$2((figure+1),0);
let b=r.optDouble$2((figure+1),0);
return (a+((((b-a))*((t-before.optLong$1(0))))/((at-before.optLong$1(0)))));
}
before=r;
}
return NaN;
}
static change$4(history$,figure,from,to){let n=history$.length$0();
if((n<2)){return NaN;
}from=$L.Math.max$2(from,history$.optJSONArray$1(0).optLong$1(0));
to=$L.Math.min$2(to,history$.optJSONArray$1((n-1)).optLong$1(0));
return ((to<=from)?NaN:(Core.figureAt$3(history$,figure,to)-Core.figureAt$3(history$,figure,from)));
}
static hourMarks$2(from,to){return $L.Math.max$2(0,($J.div(to,3600000)-$J.div(from,3600000)));
}
static fillsAt$4(now,most,anHour,at){if((now>=(most-1.0E-6))){return at;
}if(!((anHour>0))){return 9223372036854775807;
}return ((($J.div(at,3600000)+$J.toLong($L.Math.ceil$1(((((most-now))/anHour)-1.0E-6)))))*3600000);
}
static rarity$1(code){if(((code===null)||$S.isEmpty$0(code))){return 0;
}let last=$S.charAt$1(code,($S.length$0(code)-1));
if(((last>=49)&&(last<=54))){return (last-48);
}if($S.equals$1(code,"knife")){return 1;
}if($S.equals$1(code,"gun")){return 2;
}if($S.equals$1(code,"rifle")){return 3;
}if($S.equals$1(code,"sniper")){return 4;
}if($S.equals$1(code,"tank")){return 5;
}if($S.equals$1(code,"jet")){return 6;
}return 0;
}
static itemName$1(code){let last=$S.charAt$1(code,($S.length$0(code)-1));
return ($L.Character.isDigit$1(String.fromCharCode(last))?$S.substring$2(code,0,($S.length$0(code)-1)):code);
}
static pointsPerTick$1(bothSides){return $L.Math.min$2(6,($J.div(bothSides,100)+1));
}
static ticksLeft$2(side,other){let n=0;
while((side<300)){side=(side+Core.pointsPerTick$1((side+other)));
n++;
}
return $L.Math.max$2(1,n);
}
static parseTime$1(s){if(((s===null)||($S.length$0(s)<19))){return 0;
}try{let f=new $L.SimpleDateFormat().$c("yyyy-MM-dd'T'HH:mm:ss",$L.Locale.US);
f.setTimeZone$1($L.TimeZone.getTimeZone$1("UTC"));
return f.parse$1($S.substring$2(s,0,19)).getTime$0();
}
catch($e2){$e2=$J.ex($e2);if($e2 instanceof $L.ParseException){let e=$e2;{return 0;
}
}else throw $e2;}
}
static parseBattles$3(items,countries,now){let out=new $L.ArrayList().$c();
for(let i=0;(i<items.length$0());i++){let b=items.optJSONObject$1(i);
if(((b===null)||$S.equals$1("tournament",b.optString$1("type")))){continue;
}let r=b.optJSONObject$1("currentRound");
let a=b.optJSONObject$1("attacker");
let d=b.optJSONObject$1("defender");
if(((((r===null)||(a===null))||(d===null))||!r.optBoolean$2("isActive",true))){continue;
}let ra=r.optJSONObject$1("attacker");
let rd=r.optJSONObject$1("defender");
if(((ra===null)||(rd===null))){continue;
}let x=new Core$Battle().$c$0();
x._id=b.optString$1("_id");
x._roundId=r.optString$1("_id");
if(($S.isEmpty$0(x._id)||$S.isEmpty$0(x._roundId))){continue;
}x._attCountry=a.optString$1("country");
x._defCountry=d.optString$1("country");
x._attRegion=a.optString$1("region");
x._defRegion=d.optString$1("region");
x._orders=[a.optJSONArray$1("countryOrders"),a.optJSONArray$1("muOrders"),d.optJSONArray$1("countryOrders"),d.optJSONArray$1("muOrders")];
for(let k=0;(k<2);k++){let o=((k===0)?a:d);
x._bounty[Math.imul(2,k)]=$L.Math.max$2(0,o.optDouble$2("moneyPool",0));
x._bounty[(Math.imul(2,k)+1)]=o.optDouble$2("moneyPer1kDamages",0);
}
x._attacker=Core.name$2(countries,a.optString$1("country"));
x._defender=Core.name$2(countries,d.optString$1("country"));
x._attPoints=ra.optInt$1("points");
x._defPoints=rd.optInt$1("points");
let live=r.optJSONObject$1("live");
let next=((live===null)?0:Core.parseTime$1(live.optString$1("nextTickAt")));
if((next<(now-120000))){next=(now+$J.div(120000,2));
}x._closesAt=(next+((($L.Math.min$2(Core.ticksLeft$2(x._attPoints,x._defPoints),Core.ticksLeft$2(x._defPoints,x._attPoints))-1))*120000));
let need=(b.optInt$2("roundsToWin",2)-1);
let ta=(Core.ticksLeft$2(x._attPoints,x._defPoints)+Math.imul($L.Math.max$2(0,(need-a.optInt$1("wonRoundsCount"))),Core.ticksLeft$2(0,0)));
let td=(Core.ticksLeft$2(x._defPoints,x._attPoints)+Math.imul($L.Math.max$2(0,(need-d.optInt$1("wonRoundsCount"))),Core.ticksLeft$2(0,0)));
x._battleClosesAt=(next+((($L.Math.min$2(ta,td)-1))*120000));
x._battleMayEnd=((a.optInt$1("wonRoundsCount")>=need)||(d.optInt$1("wonRoundsCount")>=need));
out.add$1(x);
}
$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(p,q){return $L.Long.compare$2(p._closesAt,q._closesAt);
}
})().$c());
return out;
}
static name$2(c,id){let n=c.get$1(id);
return ((n===null)?"Unknown":n);
}
static stillOpen$5(round,whole,userId,minRarity,max){for(let limit of [max,9223372036854775807]){let out=Core.prizes$5(round,userId,minRarity,limit,false);
if((whole!==null)){out.addAll$1(Core.prizes$5(whole,userId,minRarity,limit,true));
}if(!out.isEmpty$0()){return out;
}}
return new $L.ArrayList().$c();
}
static prizes$5(ranking,userId,minRarity,maxDamage,wholeBattle){let own=0;
let held=0;
for(let e of ranking){if(((userId!==null)&&$S.equals$1(userId,e._user))){own=e._value;
held=Core.rarity$1(e._code);
}
}let best=$J.arr([7],null);
for(let e of ranking){let r=Core.rarity$1(e._code);
if((((r<$L.Math.max$2(2,minRarity))||(r<=held))||(e._value<own))){continue;
}let extra=($J.toLong($L.Math.floor$1((e._value-own)))+1);
if((extra>maxDamage)){continue;
}if(((best[r]===null)||(extra<best[r]._extra))){let p=new Core$Prize().$c$0();
p._rarity=r;
p._code=e._code;
p._extra=extra;
p._wholeBattle=wholeBattle;
best[r]=p;
}
}
let out=new $L.ArrayList().$c();
let cheapest=9223372036854775807;
for(let r=6;(r>=2);r--){if(((best[r]!==null)&&(best[r]._extra<cheapest))){cheapest=best[r]._extra;
out.add$2(0,best[r]);
}
}return out;
}
$c$1(http){super.$c();
this._http=http;
return this;}
static enc$1(s){return $S.replace$2($L.URLEncoder.encode$2(s,"UTF-8"),"+","%20");
}
async call$2(proc,input){let res=new $L.JSONObject().$c((await this._http.get$1(((("https://api2.warera.io/trpc/"+proc)+"?input=")+Core.enc$1(input.toString$0())))));
let ok=res.optJSONObject$1("result");
if((ok===null)){throw new $L.IOException().$c(("The game refused "+proc));
}return ok.get$1("data");
}
async lands$0(){let data=(await this.call$2("country.getAllCountries",new $L.JSONObject().$c()));
let out=new $L.JSONArray().$c();
if((data instanceof $L.JSONArray)){let a=data;
for(let i=0;(i<a.length$0());i++){Core.addCountry$2(out,a.optJSONObject$1(i));
}}
else if((data instanceof $L.JSONObject)){let o=data;
let it=o.keys$0();
while(it.hasNext$0()){Core.addCountry$2(out,o.optJSONObject$1(it.next$0()));
}}
return out;
}
static addCountry$2(out,c){if(((c!==null)&&!$S.isEmpty$0(c.optString$1("_id")))){out.put$1(c);
}}
static names$1$JSONArray(lands){let m=new $L.HashMap().$c();
for(let i=0;(i<lands.length$0());i++){m.put$2(lands.optJSONObject$1(i).optString$1("_id"),lands.optJSONObject$1(i).optString$2("name","Unknown"));
}return m;
}
async battles$2(countries,now){let all=new $L.JSONArray().$c();
let cur=null;
for(let page=0;(page<6);page++){let in$=new $L.JSONObject().$c().put$2("isActive",true).put$2("limit",100);
if((cur!==null)){in$.put$2("cursor",cur);
}let d=(await this.call$2("battle.getBattles",in$));
let items=d.getJSONArray$1("items");
for(let i=0;(i<items.length$0());i++){all.put$1(items.get$1(i));
}cur=(d.isNull$1("nextCursor")?null:d.optString$2("nextCursor",null));
if((((cur===null)||$S.isEmpty$0(cur))||(items.length$0()===0))){break;
}}
return Core.parseBattles$3(all,countries,now);
}
static rankInput$3(idKey,id,cursor){let in$=new $L.JSONObject().$c().put$2(idKey,id).put$2("side","merged").put$2("type","user").put$2("dataType","damage").put$2("limit",100);
if((cursor!==null)){in$.put$2("cursor",cursor);
}return in$;
}
static addEntries$2(data,out){let items=data.optJSONArray$1("items");
if((items===null)){return 0;
}for(let i=0;(i<items.length$0());i++){let it=items.optJSONObject$1(i);
if((it===null)){continue;
}let e=new Core$Entry().$c$0();
e._user=it.optString$1("user");
e._value=it.optDouble$2("value",0);
let loot=it.optJSONObject$1("lootItem");
e._code=((loot===null)?null:loot.optString$1("code"));
out.add$1(e);
}
return items.length$0();
}
static patient$2(http,progress){return new (class extends $L.Object {
async get$1(url){let drops=0;
let waits=0;
while(true){let pause;
try{return (await http.get$1(url));
}
catch($e3){$e3=$J.ex($e3);if($e3 instanceof Core$LimitReached){let e=$e3;{if((++waits>5)){throw e;
}pause=(e._waitMs+500);
if((progress!==null)){progress.waiting$1((((($J.div(pause,1000)))|0)+1));
}}
}else if($e3 instanceof Core$KeyNeeded){let e=$e3;{throw e;
}
}else if($e3 instanceof Core$NotFound){let e=$e3;{throw e;
}
}else if($e3 instanceof $L.IOException){let e=$e3;{if((++drops>2)){throw e;
}pause=(2000*drops);
}
}else throw $e3;}
try{(await $L.Thread.sleep$1(pause));
}
catch($e4){$e4=$J.ex($e4);if($e4 instanceof $L.InterruptedException){let e=$e4;{throw new $L.IOException().$c("Stopped");
}
}else throw $e4;}
}
}
})().$c();
}
static pools$2(battles,closesBefore){let pools=new $L.ArrayList().$c();
for(let b of battles){for(let w=0;(w<2);w++){let p=new Core$Pool().$c$0();
p._battle=b;
p._whole=(w===1);
if(((closesBefore===0)||(p.closesAt$0()<=closesBefore))){pools.add$1(p);
}}
}$L.Collections.sort$2(pools,new (class extends $L.Object {
compare$2(p,q){return $L.Long.compare$2(p.closesAt$0(),q.closesAt$0());
}
})().$c());
return pools;
}
async read$5(pools,userId,minRarity,own,progress){for(let i=0;(i<pools.size$0());i++){let p=pools.get$1(i);
try{p._ranking=(await this.ranking$5(p._battle,p._whole,userId,minRarity,own));
}
catch($e5){$e5=$J.ex($e5);if($e5 instanceof $L.IOException){let e=$e5;{p._failed=true;
}
}else throw $e5;}
if((progress!==null)){progress.at$3((i+1),pools.size$0(),p);
}}
}
static goodFor$1(closesIn){let min=60000;
return ((closesIn<=(60*min))?(300000-20000):(60*min));
}
static lookAgain$2(looked,now){return ((now-looked)>=(300000-20000));
}
static heldBeside$2(row,holds){let h=holds.optJSONObject$1(row.optString$1("k"));
return (((h===null)||h.optBoolean$1("gone"))?"":h.optString$1("i"));
}
static heldCosts$2(held,fights){let out=$J.arr([held.size$0()],0);
for(let i=0;(i<out.length);i++){let h=held.get$1(i);
let f=Core.fight$2$JSONObject$JSONObject(fights,h);
let cost=((f===null)?0:f.optDouble$2("cost",0));
if(!((cost>0))){out[i]=NaN;
continue;
}
let other=null;
for(let o of held){if((((o!==h)&&$S.equals$1(o.optString$1("l"),h.optString$1("l")))&&(o.optBoolean$1("w")!==h.optBoolean$1("w")))){other=o;
}}if(h.optBoolean$1("w")){out[i]=((other===null)?cost:(cost-((Core.part$2(other,f)*cost)/2)));
}else {out[i]=((Core.part$2(h,f)*cost)/(((other===null)?1:2)));
}}
return out;
}
static fight$2$JSONObject$JSONObject(fights,h){let l=h.optString$1("l");
return fights.optJSONObject$1($S.substring$1(l,($S.lastIndexOf$1(l,"/")+1)));
}
static part$2(h,f){let all=f.optDouble$2("dmg",0);
let mine=h.optDouble$2("mine",0);
return (((mine>0)&&(all>0))?$L.Math.min$2(1,(mine/all)):1);
}
static withLost$3(rows,holds,pools){let out=new $L.JSONArray().$c();
let there=new $L.HashSet().$c();
for(let i=0;(i<rows.length$0());i++){let o=rows.getJSONObject$1(i);
out.put$1(o);
if((o.optLong$1("d")>0)){there.add$1((o.optString$1("k")+Core.rarity$1(o.optString$1("i"))));
}}
for(let i=0;(i<pools.length$0());i++){let k=pools.getJSONObject$1(i).optString$1("k");
let h=holds.optJSONObject$1(k);
if(((((h===null)||!h.optBoolean$1("gone"))||(h.optLong$1("back")<=0))||there.contains$1((k+Core.rarity$1(h.optString$1("i")))))){continue;
}out.put$1(new $L.JSONObject().$c().put$2("k",k).put$2("i",h.optString$1("i")).put$2("d",h.optLong$1("back")).put$2("w",h.optBoolean$1("w")).put$2("c",pools.getJSONObject$1(i).optLong$1("c")).put$2("t",h.optString$1("t")).put$2("l",h.optString$1("l")));
}
return out;
}
static open$2(row,holds){return ((row.optLong$1("d")>0)&&(Core.rarity$1(row.optString$1("i"))>Core.rarity$1(Core.heldBeside$2(row,holds))));
}
static held$2(ranking,userId){for(let e of ranking){if($S.equals$1(e._user,userId)){return ((Core.rarity$1(e._code)>=2)?e._code:null);
}}return null;
}
static pieces$1(r){return [Core._WEAPONS[r],("helmet"+r),("chest"+r),("gloves"+r),("pants"+r),("boots"+r)];
}
static craftWorth$1(worth){let v=(0.3*worth[0]);
for(let i=1;(i<6);i++){v=(v+(0.14*worth[i]));
}return v;
}
static craftCost$4(r,scrap,steel,chosen){return ((Core._SCRAPS[r]*scrap)+((Core._STEEL[r]*steel)*((chosen?2:1))));
}
static hitCost$4(worn,prices,dodge,worth){if((worn===null)){return 0;
}let cost=prices.optDouble$2(worn.optString$1("ammo"),0);
let scrap=prices.optDouble$2("scraps",0);
for(let slot of ["weapon","helmet","chest","gloves","pants","boots"]){let o=worn.optJSONObject$1(slot);
if((o===null)){continue;
}let code=o.optString$1("code");
let loss=($L.Math.max$2(0,(worth.of$1(code)-($J.div(Core._SCRAPS[Core.rarity$1(code)],3)*scrap)))/$L.Math.max$2(1,o.optDouble$2("maxState",100)));
cost=(cost+($S.equals$1(slot,"weapon")?loss:(loss*((1-dodge)))));
}
return cost;
}
async worn$1(userId){return (await this.call$2("inventory.fetchCurrentEquipment",new $L.JSONObject().$c().put$2("userId",userId)));
}
static plan$4(aims,me,healthToSpend,costPerHit){let byBattle=new $L.LinkedHashMap().$c();
for(let a of aims){if(!byBattle.containsKey$1(a._battle)){byBattle.put$2(a._battle,new $L.ArrayList().$c());
}byBattle.get$1(a._battle).add$1(a);
}
let groups=new $L.ArrayList().$c();
let fixed=((healthToSpend>0)?$J.toInt($L.Math.min$2(400,$L.Math.floor$1(((healthToSpend/me.healthPerHit$0())+1.0E-9)))):(-1));
let most=0;
for(let g of byBattle.values$0()){let steps=new $L.ArrayList().$c();
for(let a of g){Core.add$5(steps,me,costPerHit,a,null);
if(!a._whole){for(let b of g){if(b._whole){Core.add$5(steps,me,costPerHit,a,b);
}}}}
if(steps.isEmpty$0()){continue;
}groups.add$1(steps);
for(let s of steps){most=$L.Math.max$2(most,((fixed>=0)?fixed:$L.Math.min$2(400,me.hitsAt$1(s._closes))));
}}
$L.Collections.sort$2(groups,new (class extends $L.Object {
compare$2(p,q){return $L.Long.compare$2(Core.first$1(p),Core.first$1(q));
}
})().$c());
let best=$J.arr([(most+1)],0);
$L.Arrays.fill$2(best,(-Infinity));
best[0]=0;
let pick=$J.arr([groups.size$0(),(most+1)],0);
for(let g=0;(g<groups.size$0());g++){let next=best.slice();
$L.Arrays.fill$2(pick[g],(-1));
let steps=groups.get$1(g);
for(let i=0;(i<steps.size$0());i++){let s=steps.get$1(i);
let cap=$L.Math.min$2(most,((fixed>=0)?fixed:me.hitsAt$1(s._closes)));
for(let u=s._hits;(u<=cap);u++){if(((best[(u-s._hits)]+s._net)>(next[u]+1.0E-9))){next[u]=(best[(u-s._hits)]+s._net);
pick[g][u]=i;
}
}}
best=next;
}
let u=0;
for(let i=1;(i<=most);i++){if((best[i]>(best[u]+1.0E-9))){u=i;
}}let out=new Core$Plan().$c$0();
out._hits=u;
out._net=best[u];
for(let g=(groups.size$0()-1);(g>=0);g--){if((pick[g][u]>=0)){let s=groups.get$1(g).get$1(pick[g][u]);
out._steps.add$1(s);
u=(u-s._hits);
}
}$L.Collections.sort$2(out._steps,new (class extends $L.Object {
compare$2(p,q){return $L.Long.compare$2(p._closes,q._closes);
}
})().$c());
return out;
}
static first$1(g){let t=9223372036854775807;
for(let s of g){t=$L.Math.min$2(t,s._closes);
}return t;
}
static add$5(steps,me,costPerHit,a,b){let s=new Core$Step().$c$0();
s._aims.add$1(a);
s._damage=a._damage;
s._closes=a._closes;
s._net=a._worth;
if((b!==null)){s._aims.add$1(b);
s._damage=$L.Math.max$2(a._damage,b._damage);
s._closes=$L.Math.min$2(a._closes,b._closes);
s._net=(s._net+b._worth);
}
s._hits=me.hitsFor$1($J.toLong($L.Math.ceil$1((s._damage/$L.Math.max$2(0.01,(1+(a._bonus/100)))))));
s._net=(s._net-(s._hits*costPerHit));
if((s._net>0)){steps.add$1(s);
}}
async factories$2(userId,now){let ids=((await this.call$2("company.getCompanies",new $L.JSONObject().$c().put$2("userId",userId).put$2("perPage",20)))).optJSONArray$1("items");
let out=new $L.JSONArray().$c();
for(let i=0;((ids!==null)&&(i<ids.length$0()));i++){let o=(await this.call$2("company.getById",new $L.JSONObject().$c().put$2("companyId",ids.getString$1(i))));
out.put$1(new $L.JSONObject().$c().put$2("name",o.optString$1("name")).put$2("itemCode",o.optString$1("itemCode")).put$2("concrete",o.optDouble$2("concreteInvested",0)).put$2("production",o.optDouble$2("production",0)).putOpt$2("activeUpgradeLevels",o.optJSONObject$1("activeUpgradeLevels")).put$2("at",now));
}
return out;
}
static history$3(was,price,now){let hour=$J.div(now,3600000);
let slot=(-1);
let out=new $L.JSONArray().$c();
for(let i=0;((was!==null)&&(i<was.length$0()));i++){let t=was.getJSONArray$1(i).getLong$1(0);
if(((t>=hour)||(t<(hour-720)))){continue;
}if((t<(hour-26))){if(($J.div(t,6)===slot)){continue;
}slot=$J.div(t,6);
}
out.put$1(was.getJSONArray$1(i));
}
return out.put$1(new $L.JSONArray().$c().put$1(hour).put$1($L.Math.round$1((price*100000))));
}
static move$2(h,hours){if(((h===null)||(h.length$0()<2))){return NaN;
}let last=h.optJSONArray$1((h.length$0()-1));
let best=null;
let want=(last.optLong$1(0)-hours);
for(let i=0;(i<(h.length$0()-1));i++){if(((best===null)||($L.Math.abs$1((h.optJSONArray$1(i).optLong$1(0)-want))<$L.Math.abs$1((best.optLong$1(0)-want))))){best=h.optJSONArray$1(i);
}}return ((($L.Math.abs$1((best.optLong$1(0)-want))>$J.div(hours,6))||(best.optDouble$1(1)<=0))?NaN:((((last.optDouble$1(1)/best.optDouble$1(1))-1))*100));
}
static goodName$1(code){if($S.equals$1(code,"coca")){return "Mysterious plant";
}if($S.equals$1(code,"cocain")){return "Pill";
}let s=new $L.StringBuilder().$c();
for(let ch of $S.toCharArray$0(code)){if($L.Character.isUpperCase$1(String.fromCharCode(ch))){s.append$1(String.fromCharCode(32));
}s.append$1(String.fromCharCode($L.Character.toLowerCase$1(String.fromCharCode(ch))));
}
s.setCharAt$2(0,String.fromCharCode($L.Character.toUpperCase$1(String.fromCharCode(s.charAt$1(0)))));
return s.toString$0();
}
static goods$2(items,prices){let all=new $L.HashMap().$c();
let out=new $L.ArrayList().$c();
let it=items.keys$0();
while(it.hasNext$0()){let code=it.next$0();
let o=items.optJSONObject$1(code);
let work=((o===null)?0:o.optDouble$2("productionPoints",0));
let price=prices.optDouble$2(code,0);
if((!((work>0))||!((price>0)))){continue;
}let g=new Core$Good().$c$0();
g._code=code;
g._work=work;
g._price=price;
g._raw=(o.optJSONObject$1("productionNeeds")===null);
all.put$2(code,g);
}
for(let g of all.values$0()){let needs=(g._raw?null:items.optJSONObject$1(g._code).optJSONObject$1("productionNeeds"));
let known=true;
if((needs!==null)){let n=needs.keys$0();
let rawValue=0;
let rawWork=0;
while(n.hasNext$0()){let code=n.next$0();
let amount=needs.optDouble$2(code,0);
let input=all.get$1(code);
if((input===null)){known=false;
break;
}
g._ingredients=(g._ingredients+(amount*input._price));
g._from=((needs.length$0()===1)?code:null);
rawValue=(rawValue+(amount*input._price));
rawWork=(rawWork+(amount*input._work));
g._recipe+=((((($S.isEmpty$0(g._recipe)?"":" + "))+$J.toLong(amount))+" ")+$S.toLowerCase$1(Core.goodName$1(code),$L.Locale.ROOT));
}
if((rawWork>0)){g._rawRate=(rawValue/rawWork);
}}
if(known){out.add$1(g);
}}
$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(p,q){return $L.Double.compare$2(q.perWork$0(),p.perWork$0());
}
})().$c());
return out;
}
async recipes$0(){let items=((await this.call$2("gameConfig.getGameConfig",new $L.JSONObject().$c()))).getJSONObject$1("items");
let out=new $L.JSONObject().$c();
let it=items.keys$0();
while(it.hasNext$0()){let code=it.next$0();
let o=items.optJSONObject$1(code);
if(((o===null)||!o.has$1("productionPoints"))){continue;
}out.put$2(code,new $L.JSONObject().$c().put$2("productionPoints",o.get$1("productionPoints")).putOpt$2("productionNeeds",o.optJSONObject$1("productionNeeds")));
}
return out;
}
async upgradeCosts$0(){let all=((await this.call$2("gameConfig.getGameConfig",new $L.JSONObject().$c()))).getJSONObject$1("upgradesConfig");
let out=new $L.JSONObject().$c();
for(let kind of Books._UPGRADES){let levels=all.getJSONObject$1(kind).getJSONObject$1("levels");
let a=new $L.JSONArray().$c().put$1(0);
for(let k=1;levels.has$1($L.String.valueOf$1(k));k++){a.put$1(levels.getJSONObject$1($L.String.valueOf$1(k)).optDouble$2("steelCost",0));
}out.put$2(kind,a);
}
return out;
}
async regions$0(){return (await this.call$2("region.getRegionsObject",new $L.JSONObject().$c()));
}
async unit$1(id){let d=(await this.call$2("mu.getById",new $L.JSONObject().$c().put$2("muId",id)));
return ((d instanceof $L.JSONObject)?d:null);
}
async orders$4(battle,attacks,country,unit){let d=(await this.call$2("battleOrder.getByBattle",new $L.JSONObject().$c().put$2("battleId",battle).put$2("side",(attacks?"attacker":"defender"))));
let out=$J.arr([2],0);
for(let i=0;((d instanceof $L.JSONArray)&&(i<(d).length$0()));i++){let o=(d).optJSONObject$1(i);
if(((o===null)||!o.optBoolean$2("isActive",true))){continue;
}if((!o.isNull$1("country")&&$S.equals$1(country,o.optString$1("country")))){out[0]=Bonus.order$1(o.optString$1("priority"));
}if(((!o.isNull$1("mu")&&!$S.isEmpty$0(unit))&&$S.equals$1(unit,o.optString$1("mu")))){out[1]=Bonus.order$1(o.optString$1("priority"));
}}
return out;
}
async prices$0(){return (await this.call$2("itemTrading.getPrices",new $L.JSONObject().$c()));
}
async sales$2(code,now){return (await this.sales$3(code,1,now));
}
async sales$3(code,pages,now){let items=((await this.call$2("transaction.getPaginatedTransactions",new $L.JSONObject().$c().put$2("limit",100).put$2("itemCode",code).put$2("transactionType","itemMarket")))).optJSONArray$1("items");
let s=new Core$Sales().$c$0();
s._price=Core.middlePrice$1(items);
s._perDay=Core.perDay$2(items,now);
s._points=Core.points$2(items,s._times);
if((((pages>1)&&(items!==null))&&(items.length$0()>=100))){let more=new $L.ArrayList().$c();
(await this.records$5(null,"itemMarket",code,pages,more));
let all=new $L.JSONArray().$c();
for(let o of more){all.put$1(o);
}s._times.clear$0();
s._points=Core.points$2(all,s._times);
}
return s;
}
static perDay$2(sales,now){let n=0;
let oldest=now;
for(let i=0;((sales!==null)&&(i<sales.length$0()));i++){let o=sales.optJSONObject$1(i);
let t=((o===null)?0:Core.parseTime$1(o.optString$1("createdAt")));
if((t<=0)){continue;
}n++;
oldest=$L.Math.min$2(oldest,t);
}
return ((n===0)?0:(n/$L.Math.max$2((((now-oldest))/((24*3600000))),((n<100)?1:(1/24)))));
}
static middlePrice$1(sales){let fresh=new $L.ArrayList().$c();
let all=new $L.ArrayList().$c();
for(let i=0;((sales!==null)&&(i<sales.length$0()));i++){let s=sales.optJSONObject$1(i);
if((s===null)){continue;
}let each=(s.optDouble$2("money",0)/$L.Math.max$2(1,s.optDouble$2("quantity",1)));
if(!((each>0))){continue;
}all.add$1(each);
let item=s.optJSONObject$1("item");
if(((item!==null)&&(item.optDouble$2("state",0)>=(0.9*item.optDouble$2("maxState",100))))){fresh.add$1(each);
}}
let use=((fresh.size$0()>=3)?fresh:all);
if(use.isEmpty$0()){return 0;
}$L.Collections.sort$1(use);
let n=use.size$0();
return (((n%2)===1)?use.get$1($J.div(n,2)):(((use.get$1(($J.div(n,2)-1))+use.get$1($J.div(n,2))))/2));
}
async battleDamage$2(battleId,userId){return (await this.fight$2$String$String(battleId,userId)).getDouble$1("dmg");
}
async fight$2$String$String(battleId,userId){let d;
try{d=(await this.call$2("battleLootSummary.getByBattleAndUser",new $L.JSONObject().$c().put$2("battleId",battleId).put$2("userId",userId)));
}
catch($e6){$e6=$J.ex($e6);if($e6 instanceof Core$NotFound){let e=$e6;{d=null;
}
}else throw $e6;}
return Core.fight$1(((d instanceof $L.JSONObject)?d:new $L.JSONObject().$c()));
}
static fight$1(d){let loot=new $L.JSONArray().$c();
let all=d.optJSONArray$1("poolLoot");
for(let i=0;((all!==null)&&(i<all.length$0()));i++){let o=all.optJSONObject$1(i);
let item=((o===null)?null:o.optJSONObject$1("item"));
if(((item===null)||!Core.isGear$1(item.optString$1("code")))){continue;
}loot.put$1(new $L.JSONObject().$c().put$2("id",item.optString$1("_id")).put$2("i",item.optString$1("code")).put$2("s",Core.condition$1(item)).put$2("st",Core.stats$1(item)).put$2("w",$S.equals$1("battle",o.optString$1("pool"))));
}
return new $L.JSONObject().$c().put$2("dmg",d.optDouble$2("totalDmg",0)).put$2("hits",d.optInt$2("hits",0)).put$2("c1",d.optInt$2("case1Count",0)).put$2("c2",d.optInt$2("case2Count",0)).put$2("money",(d.optDouble$2("totalMoneyFromBounty",0)+d.optDouble$2("totalMoneyFromContract",0))).put$2("loot",loot);
}
static addFight$5(before,read,eachHit,healthPerHit,now){let more=$L.Math.max$2(0,(read.getInt$1("hits")-(((before===null)?0:before.optInt$1("hits")))));
let o=new $L.JSONObject().$c(read.toString$0());
o.put$2("cost",((((before===null)?0:before.optDouble$2("cost",0)))+(more*eachHit)));
o.put$2("hp",((((before===null)?0:before.optDouble$2("hp",0)))+(more*healthPerHit)));
o.put$2("at",(((before===null)||(more>0))?now:before.optLong$2("at",now))).put$2("t",((before===null)?"":before.optString$1("t"))).put$2("read",now);
for(let k of Core._PREDICTED){if(((before!==null)&&before.has$1(k))){o.put$2(k,before.get$1(k));
}}return o;
}
static predict$3(o,before,perHit){let more=(o.optInt$1("hits")-(((before===null)?0:before.optInt$1("hits"))));
let dealt=(o.optDouble$2("dmg",0)-(((before===null)?0:before.optDouble$2("dmg",0))));
if((((more<=0)||(dealt<=0))||!((perHit>0)))){return;
}o.put$2("ph",(o.optInt$1("ph")+more)).put$2("pd",(o.optDouble$2("pd",0)+(more*perHit))).put$2("pa",(o.optDouble$2("pa",0)+dealt));
}
static record$2(fights,from){let r=new Core$Record().$c$0();
let it=fights.keys$0();
while(it.hasNext$0()){let o=fights.optJSONObject$1(it.next$0());
if(((o===null)||(o.optLong$1("at")<from))){continue;
}r._hits=(r._hits+o.optInt$1("ph"));
r._said=(r._said+o.optDouble$2("pd",0));
r._did=(r._did+o.optDouble$2("pa",0));
let all=o.optJSONObject$1("pr");
if(((all===null)||!o.optBoolean$1("done"))){continue;
}let round=new $L.ArrayList().$c();
let whole=new $L.ArrayList().$c();
let loot=o.optJSONArray$1("loot");
for(let i=0;((loot!==null)&&(i<loot.length$0()));i++){((loot.optJSONObject$1(i).optBoolean$1("w")?whole:round)).add$1(loot.optJSONObject$1(i).optString$1("i"));
}let keys=new $L.ArrayList().$c();
let k=all.keys$0();
while(k.hasNext$0()){keys.add$1(k.next$0());
}for(let pass=0;(pass<2);pass++){for(let one=keys.iterator$0();one.hasNext$0();){let key=one.next$0();
let q=all.optJSONObject$1(key);
let risk=$L.Math.max$2(0,$L.Math.min$2(3,q.optInt$1("r")));
let at=(-1);
let got=($S.startsWith$1(key,"b")?whole:round);
for(let i=0;((i<got.size$0())&&(at<0));i++){if(((pass===0)?$S.equals$1(got.get$1(i),q.optString$1("i")):(Core.rarity$1(got.get$1(i))>=Core.rarity$1(q.optString$1("i"))))){at=i;
}}if((pass===0)){r._shown[risk]++;
}if((at>=0)){got.remove$1(at);
r._came[risk]++;
one.remove$0();
}
}
}}
return r;
}
static profits$5(fights,edges,worth,case1,case2){let out=$J.arr([(edges.length-1)],0);
let it=fights.keys$0();
while(it.hasNext$0()){let o=fights.optJSONObject$1(it.next$0());
let at=((o===null)?0:o.optLong$1("at"));
for(let i=0;(i<out.length);i++){if(((at>=edges[i])&&(((at<edges[(i+1)])||(i===(out.length-1)))))){out[i]=(out[i]+Core.log$5$JSONObject$long$Priced$double$double(new $L.JSONObject().$c().put$2("x",o),0,worth,case1,case2).net$0());
break;
}
}}
return out;
}
static log$5$JSONObject$long$Worth$double$double(fights,from,worth,case1,case2){return Core.log$5$JSONObject$long$Priced$double$double(fights,from,new (class extends $L.Object {
of$1(piece){return worth.of$1(piece.optString$1("i"));
}
})().$c(),case1,case2);
}
static log$5$JSONObject$long$Priced$double$double(fights,from,worth,case1,case2){let l=new Core$Log().$c$0();
let it=fights.keys$0();
while(it.hasNext$0()){let o=fights.optJSONObject$1(it.next$0());
if(((o===null)||(o.optLong$1("at")<from))){continue;
}l._battles++;
l._hits=(l._hits+o.optInt$1("hits"));
l._damage=(l._damage+o.optDouble$2("dmg",0));
l._spent=(l._spent+o.optDouble$2("cost",0));
l._health=(l._health+o.optDouble$2("hp",0));
l._money=(l._money+o.optDouble$2("money",0));
let n=(o.optInt$1("c1")+o.optInt$1("c2"));
l._caseCount=(l._caseCount+n);
l._cases=(l._cases+((o.optInt$1("c1")*case1)+(o.optInt$1("c2")*case2)));
let loot=o.optJSONArray$1("loot");
for(let i=0;((loot!==null)&&(i<loot.length$0()));i++){let code=loot.optJSONObject$1(i).optString$1("i");
let v=worth.of$1(loot.optJSONObject$1(i));
l._won[Core.rarity$1(code)]++;
l._coins[Core.rarity$1(code)]=(l._coins[Core.rarity$1(code)]+v);
l._gear=(l._gear+v);
}
if(((n===0)&&(((loot===null)||(loot.length$0()===0))))){l._empty++;
l._emptySpent=(l._emptySpent+o.optDouble$2("cost",0));
}
}
return l;
}
static isGear$1(code){let r=Core.rarity$1(code);
if((r>0)){for(let s of Core.pieces$1(r)){if($S.equals$1(s,code)){return true;
}}}return false;
}
static condition$1(item){return (($L.Math.max$2(0,$L.Math.min$2(100,$L.Math.round$1(((100*item.optDouble$2("state",100))/$L.Math.max$2(1,item.optDouble$2("maxState",100)))))))|0);
}
static scrapsAt$2(rarity,condition){return ((Core._SCRAPS[rarity]*((1+((2*condition)/100))))/3);
}
static slot$1(code){let all=Core.pieces$1($L.Math.max$2(1,Core.rarity$1(code)));
for(let i=0;(i<all.length);i++){if($S.equals$1(all[i],code)){return i;
}}return 0;
}
static stats$1(item){let out=new $L.JSONArray().$c();
let skills=((item===null)?null:item.optJSONObject$1("skills"));
for(let k of Core._STATS[Core.slot$1(((item===null)?"":item.optString$1("code")))]){if(((skills===null)||!skills.has$1(k))){return new $L.JSONArray().$c();
}out.put$1(skills.optInt$1(k));
}
return out;
}
static statsText$2(code,st){if(((st===null)||(st.length$0()===0))){return "";
}let s=Core.slot$1(code);
let v=st.optInt$1(0);
return ((s===0)?(((v+" attack, ")+st.optInt$1(1))+"% crit"):((s===1)?(v+"% crit damage"):((s===3)?(v+"% precision"):((s===5)?(v+"% dodge"):(v+" armor")))));
}
static market$2(points,stats){if((((points===null)||(stats===null))||(stats.length$0()===0))){return null;
}let n=stats.length$0();
let all=new $L.ArrayList().$c();
let low=[1000000000,1000000000];
let high=[(-1000000000),(-1000000000)];
for(let i=0;(i<points.length$0());i++){let q=points.optJSONArray$1(i);
if((((q===null)||(q.optInt$1(0)<100))||(q.length$0()<(2+n)))){continue;
}let d=[(q.optDouble$1(1)/1000),q.optDouble$1(2),((n>1)?q.optDouble$1(3):0),0];
for(let k=0;(k<n);k++){low[k]=$L.Math.min$2(low[k],d[(1+k)]);
high[k]=$L.Math.max$2(high[k],d[(1+k)]);
}
all.add$1(d);
}
let same=new $L.ArrayList().$c();
let near=new $L.ArrayList().$c();
for(let d of all){for(let k=0;(k<n);k++){d[3]=(d[3]+($L.Math.abs$1((d[(1+k)]-stats.optInt$1(k)))/$L.Math.max$2(1,(high[k]-low[k]))));
}if((d[3]===0)){same.add$1(d);
}if((d[3]<=(0.2501*n))){near.add$1(d);
}}
let m=new Core$Market().$c$0();
m._exact=(same.size$0()>=2);
if(same.isEmpty$0()){if((near.size$0()<3)){return null;
}$L.Collections.sort$2(near,new (class extends $L.Object {
compare$2(p,q){return $L.Double.compare$2(p[3],q[3]);
}
})().$c());
}
let from=(same.isEmpty$0()?near:same);
m._sales.addAll$1(from.subList$2(0,$L.Math.min$2(5,from.size$0())));
let v=new $L.ArrayList().$c();
for(let d of m._sales){v.add$1(d[0]);
}$L.Collections.sort$1(v);
let c=v.size$0();
m._price=(((c%2)===1)?v.get$1($J.div(c,2)):(((v.get$1(($J.div(c,2)-1))+v.get$1($J.div(c,2))))/2));
return m;
}
static points$1(sales){return Core.points$2(sales,null);
}
static points$2(sales,times){let out=new $L.JSONArray().$c();
for(let i=0;((sales!==null)&&(i<sales.length$0()));i++){let s=sales.optJSONObject$1(i);
let item=((s===null)?null:s.optJSONObject$1("item"));
let each=((s===null)?0:(s.optDouble$2("money",0)/$L.Math.max$2(1,s.optDouble$2("quantity",1))));
if((((item===null)||!item.has$1("state"))||!((each>0)))){continue;
}let q=new $L.JSONArray().$c().put$1(Core.condition$1(item)).put$1($L.Math.round$1((each*1000)));
let st=Core.stats$1((item.has$1("code")?item:new $L.JSONObject().$c(item,["skills"]).put$2("code",s.optString$1("itemCode"))));
for(let k=0;(k<st.length$0());k++){q.put$1(st.get$1(k));
}out.put$1(q);
if((times!==null)){times.add$1(Core.parseTime$1(s.optString$1("createdAt")));
}}
return out;
}
static priceAt$2(points,condition){for(let near=0;((points!==null)&&(near<=20));near=(near+10)){let v=new $L.ArrayList().$c();
for(let i=0;(i<points.length$0());i++){let q=points.optJSONArray$1(i);
if(((q!==null)&&($L.Math.abs$1((q.optDouble$1(0)-condition))<=near))){v.add$1((q.optDouble$1(1)/1000));
}}
if((v.size$0()<3)){continue;
}$L.Collections.sort$1(v);
let n=v.size$0();
return (((n%2)===1)?v.get$1($J.div(n,2)):(((v.get$1(($J.div(n,2)-1))+v.get$1($J.div(n,2))))/2));
}
return 0;
}
static usedPrice$4(rarity,condition,whenNew,scrap){let last=((Core._SCRAPS[rarity]/3)*scrap);
return ((whenNew<=0)?0:(last+(($L.Math.max$2(0,(whenNew-last))*condition)/100)));
}
static verdict$3(scrapped,sold,real){let m=(real?1.05:1.15);
return (((sold<=0)||(scrapped<=0))?0:((sold>(scrapped*m))?1:((sold<(scrapped/m))?2:3)));
}
static sellOrScrap$2(scrapped,sold){return (((sold<=0)||(scrapped<=0))?0:((sold>scrapped)?1:2));
}
async bid$1(code){let d=(await this.call$2("tradingOrder.getTopOrders",new $L.JSONObject().$c().put$2("itemCode",code)));
let buy=((d instanceof $L.JSONObject)?(d).optJSONArray$1("buyOrders"):null);
let best=0;
for(let i=0;((buy!==null)&&(i<buy.length$0()));i++){best=$L.Math.max$2(best,buy.getJSONObject$1(i).optDouble$2("price",0));
}return best;
}
static deal$4(rarity,scrap,m,ask){let d=new Core$Deal().$c$0();
d._scrapped=(Core._SCRAPS[rarity]*scrap);
d._market=m;
if((m!==null)){d._sold=m._price;
d._real=m._exact;
}
d._value=$L.Math.max$2(d._scrapped,d._sold);
d._does=(((ask<=0)||(ask>=d._value))?0:(((ask<d._scrapped)||d._real)?1:2));
return d;
}
static missed$3(code,points,scrap){let alike=new $L.HashMap().$c();
for(let i=0;(i<points.length$0());i++){let q=points.getJSONArray$1(i);
if(((q.optInt$1(0)<100)||(q.length$0()<3))){continue;
}let k=((q.optInt$1(2)+"/")+q.optInt$1(3));
if(!alike.containsKey$1(k)){alike.put$2(k,new $L.ArrayList().$c());
}alike.get$1(k).add$1(i);
}
let out=$J.arr([points.length$0()],null);
let floor=(Core._SCRAPS[Core.rarity$1(code)]*scrap);
for(let i=0;(i<points.length$0());i++){let q=points.getJSONArray$1(i);
if((q.optInt$1(0)<100)){continue;
}let price=(q.optDouble$1(1)/1000);
let sells=0;
let same=((q.length$0()<3)?null:alike.get$1(((q.optInt$1(2)+"/")+q.optInt$1(3))));
if(((same!==null)&&(same.size$0()>=4))){let v=new $L.ArrayList().$c();
for(let j of same){if((j!==i)){v.add$1((points.getJSONArray$1(j).optDouble$1(1)/1000));
}}$L.Collections.sort$1(v);
let c=v.size$0();
sells=(((c%2)===1)?v.get$1($J.div(c,2)):(((v.get$1(($J.div(c,2)-1))+v.get$1($J.div(c,2))))/2));
}
let resale=(price<(sells*0.95));
if(((price>=floor)&&!resale)){continue;
}let worth=$L.Math.max$2(floor,(resale?sells:0));
out[i]=[worth,((worth===floor)?1:0)];
}
return out;
}
static hourly$7(all,code,points,times,scrap,now,utc){let last=all.optJSONObject$1("last");
if((last===null)){all.put$2("last",last=new $L.JSONObject().$c());
}let oldest=now;
let from=last.optLong$1(code);
for(let t of times){if((t>0)){oldest=$L.Math.min$2(oldest,t);
}}last.put$2(code,now);
if((points.length$0()===0)){return;
}from=$L.Math.max$2($L.Math.max$2(from,(now-(7*86400000))),(((points.length$0()>=100)||(from===0))?oldest:0));
let r=$L.String.valueOf$1(Core.rarity$1(code));
let day=all.optJSONArray$1(r);
if((day===null)){day=new $L.JSONArray().$c();
for(let h=0;(h<24);h++){day.put$1(new $L.JSONArray().$c("[0,0,0,0]"));
}all.put$2(r,day);
}
for(let t=from;(t<now);){let end=$L.Math.min$2(now,(((($J.div(((t+utc)),3600000)+1))*3600000)-utc));
Core.add$4(day,(t+utc),0,(end-t));
t=end;
}
let low=Core.missed$3(code,points,scrap);
for(let i=0;(i<points.length$0());i++){let t=times.get$1(i);
if(((t<=from)||(t>now))){continue;
}Core.add$4(day,(t+utc),1,1);
if((low[i]===null)){continue;
}Core.add$4(day,(t+utc),2,1);
Core.add$4(day,(t+utc),3,(low[i][0]-(points.getJSONArray$1(i).optDouble$1(1)/1000)));
}
}
static add$4(day,local,what,n){let h=day.getJSONArray$1((((($J.div(local,3600000)%24)))|0));
h.put$2(what,($L.Math.round$1((((h.optDouble$1(what)+n))*1000))/1000));
}
static missedByHour$3(all,rarity,coins){let out=$J.arr([24],0);
for(let h=0;(h<24);h++){let known=0;
for(let r=1;(r<=4);r++){if(((rarity!==0)&&(rarity!==r))){continue;
}let day=all.optJSONArray$1($L.String.valueOf$1(r));
let one=((day===null)?null:day.optJSONArray$1(h));
let ms=((one===null)?0:one.optDouble$1(0));
if((ms<Math.imul(10,60000))){continue;
}known++;
out[h]=(out[h]+(((one.optDouble$1((coins?3:2))/ms)*3600000)*6));
}
if((known===0)){out[h]=NaN;
}}
return out;
}
static bargains$5(code,points,times,scrap,now){let low=Core.missed$3(code,points,scrap);
let of$=0;
let oldest=now;
let sum=0;
let found=new $L.ArrayList().$c();
for(let i=0;(i<points.length$0());i++){let q=points.getJSONArray$1(i);
if((times.get$1(i)>0)){oldest=$L.Math.min$2(oldest,times.get$1(i));
}if((q.optInt$1(0)>=100)){of$++;
}if((low[i]===null)){continue;
}let price=(q.optDouble$1(1)/1000);
let worth=low[i][0];
sum=(sum+(worth-price));
let b=new $L.JSONArray().$c().put$1(price).put$1(worth).put$1($J.toInt(low[i][1])).put$1(times.get$1(i));
for(let k=2;(k<q.length$0());k++){b.put$1(q.get$1(k));
}found.add$1(b);
}
$L.Collections.sort$2(found,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2((b.optDouble$1(1)-b.optDouble$1(0)),(a.optDouble$1(1)-a.optDouble$1(0)));
}
})().$c());
let best=new $L.JSONArray().$c();
for(let i=0;(i<$L.Math.min$2(5,found.size$0()));i++){best.put$1(found.get$1(i));
}return new $L.JSONObject().$c().put$2("n",found.size$0()).put$2("of",of$).put$2("hours",$L.Math.max$2(0.1,(((now-oldest))/3600000))).put$2("sum",sum).put$2("best",best);
}
static step$1(t){let k=t.optString$1("transactionType");
return ($S.equals$1(k,"itemMarket")?0:($S.equals$1(k,"dismantleItem")?1:2));
}
static flips$2(records,userId){let order=new $L.ArrayList().$c();
let seen=new $L.HashSet().$c();
for(let t of records){if(($S.matches$1(t.optString$1("transactionType"),("itemMarket|dismantleItem|"+"trading"))&&(($S.isEmpty$0(t.optString$1("_id"))||seen.add$1(t.optString$1("_id")))))){order.add$1(t);
}}$L.Collections.sort$2(order,new (class extends $L.Object {
compare$2(p,q){let k=$S.compareTo$1(p.optString$1("createdAt"),q.optString$1("createdAt"));
return ((k!==0)?k:$L.Integer.compare$2(Core.step$1(p),Core.step$1(q)));
}
})().$c());
let bought=new $L.ArrayList().$c();
let done=new $L.ArrayList().$c();
let worn=new $L.ArrayList().$c();
let other=0;
let bare=0;
let from=0;
for(let t of order){let step=Core.step$1(t);
if((step===2)){let left=t.optDouble$2("quantity",0);
let each=((left>0)?(t.optDouble$2("money",0)/left):0);
if(((!$S.equals$1(t.optString$1("itemCode"),"scraps")||!$S.equals$1(userId,t.optString$1("sellerId")))||!((each>0)))){continue;
}for(let i=from;((i<done.size$0())&&(left>1.0E-9));i++){let f=done.get$1(i);
let n=$L.Math.min$2(left,(f.getDouble$1(3)-f.getDouble$1(4)));
if((n>0)){f.put$2(4,(f.getDouble$1(4)+n));
f.put$2(5,(f.getDouble$1(5)+(n*each)));
left=(left-n);
}
if(((i===from)&&((f.getDouble$1(3)-f.getDouble$1(4))<1.0E-9))){from++;
}}
continue;
}
let gear=Core.gearIn$1(t);
if(gear.isEmpty$0()){if((step===1)){bare++;
}continue;
}
if(((step===0)&&$S.equals$1(userId,t.optString$1("buyerId")))){for(let g of gear){bought.add$1(g.put$2("paid",(t.optDouble$2("money",0)/gear.size$0())));
}continue;
}
if(((step===0)&&!$S.equals$1(userId,t.optString$1("sellerId")))){continue;
}let said=(((step===1)&&$S.equals$1(t.optString$1("itemCode"),"scraps"))?(t.optDouble$2("quantity",0)/gear.size$0()):0);
for(let g of gear){let b=Core.same$3(bought,g,(step===0));
if((b===null)){if((step===1)){other++;
}continue;
}
bought.remove$1(b);
if((step===1)){(((g.optInt$1("s")>=100)?done:worn)).add$1(new $L.JSONArray().$c().put$1(g.getString$1("i")).put$1(b.getDouble$1("paid")).put$1(Core.parseTime$1(t.optString$1("createdAt"))).put$1(((said>0)?said:$L.Math.round$1(Core.scrapsAt$2(Core.rarity$1(g.getString$1("i")),g.optDouble$1("s"))))).put$1(0).put$1(0));
}}
}
let a=new $L.JSONArray().$c();
let old=new $L.JSONArray().$c();
for(let i=$L.Math.max$2(0,(done.size$0()-4000));(i<done.size$0());i++){a.put$1(done.get$1(i));
}for(let i=$L.Math.max$2(0,(worn.size$0()-300));(i<worn.size$0());i++){old.put$1(worn.get$1(i));
}let paid=0;
for(let b of bought){paid=(paid+b.getDouble$1("paid"));
}return new $L.JSONObject().$c().put$2("done",a).put$2("worn",old).put$2("open",bought.size$0()).put$2("openPaid",paid).put$2("other",other).put$2("bare",bare).put$2("more",(done.size$0()>4000));
}
static same$3(bought,g,sold){let id=g.optString$1("id");
for(let b of bought){if((!$S.isEmpty$0(id)&&$S.equals$1(id,b.optString$1("id")))){return b;
}}for(let b of bought){if(((((((sold||$S.isEmpty$0(id))||$S.isEmpty$0(b.optString$1("id"))))&&$S.equals$1(b.optString$1("i"),g.optString$1("i")))&&(b.optInt$1("s")===g.optInt$1("s")))&&$S.equals$1($L.String.valueOf$1(b.opt$1("st")),$L.String.valueOf$1(g.opt$1("st"))))){return b;
}}return null;
}
static sum$3(done,rarity,since){let s=new Core$Flips().$c$0();
for(let i=0;((done!==null)&&(i<done.length$0()));i++){let f=done.optJSONArray$1(i);
if((((rarity!==0)&&(Core.rarity$1(f.optString$1(0))!==rarity))||(f.optLong$1(2)<since))){continue;
}s._n++;
s._paid=(s._paid+f.optDouble$1(1));
s._scraps=(s._scraps+f.optDouble$1(3));
s._sold=(s._sold+f.optDouble$1(4));
s._got=(s._got+f.optDouble$1(5));
if((f.optDouble$1(3)>0)){s._cost=(s._cost+((f.optDouble$1(1)*f.optDouble$1(4))/f.optDouble$1(3)));
}}
return s;
}
async scrapSales$3(userId,pages,out){return (await this.records$5(userId,"trading","scraps",pages,out));
}
static comparable$1(piece){return (!$S.equals$1("worn",piece.optString$1("from"))&&(piece.optInt$1("s")>=100));
}
static sift$4(all,rarity,does,by){let out=new $L.ArrayList().$c();
for(let q of all){if(((((rarity===0)||(((rarity===5)?(q._rarity>=5):(q._rarity===rarity)))))&&(((does===0)||(q._does===does))))){out.add$1(q);
}}if((by!==0)){$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(p,q){let k;
if(($L.Math.abs$1(by)===4)){if((((p._does===0))!==((q._does===0)))){return ((p._does===0)?1:(-1));
}k=$L.Integer.compare$2(p._does,q._does);
if((k===0)){return $L.Double.compare$2(q.gain$0(),p.gain$0());
}return ((by>0)?k:(-k));
}
if((($L.Math.abs$1(by)===3)&&(((p._sold<=0))!==((q._sold<=0))))){return ((p._sold<=0)?1:(-1));
}k=(($L.Math.abs$1(by)===1)?$L.Integer.compare$2(q._rarity,p._rarity):(($L.Math.abs$1(by)===2)?$L.Double.compare$2(q._scrapped,p._scrapped):$L.Double.compare$2(q._sold,p._sold)));
return ((by>0)?k:(-k));
}
})().$c());
}return out;
}
static gearIn$1(record){let out=new $L.ArrayList().$c();
Core.gather$2(record,out);
let code=record.optString$1("itemCode");
if((out.isEmpty$0()&&Core.isGear$1(code))){for(let i=0;(i<$L.Math.max$2(1,$L.Math.min$2(50,record.optInt$2("quantity",1))));i++){out.add$1(new $L.JSONObject().$c().put$2("id","").put$2("i",code).put$2("s",100));
}}return out;
}
static gather$2(o,out){if((o instanceof $L.JSONArray)){for(let i=0;(i<(o).length$0());i++){Core.gather$2((o).get$1(i),out);
}return;
}
if(!((o instanceof $L.JSONObject))){return;
}let j=o;
if(Core.isGear$1(j.optString$1("code"))){for(let i=0;(i<$L.Math.max$2(1,$L.Math.min$2(50,j.optInt$2("quantity",1))));i++){out.add$1(new $L.JSONObject().$c().put$2("id",j.optString$1("_id")).put$2("i",j.getString$1("code")).put$2("s",Core.condition$1(j)).put$2("st",Core.stats$1(j)));
}return;
}
let it=j.keys$0();
while(it.hasNext$0()){Core.gather$2(j.get$1(it.next$0()),out);
}}
static stillOwned$2(records,userId){let order=new $L.ArrayList().$c(records);
$L.Collections.sort$2(order,new (class extends $L.Object {
compare$2(p,q){let k=$S.compareTo$1(p.optString$1("createdAt"),q.optString$1("createdAt"));
return ((k!==0)?k:$L.Boolean.compare$2(Core.leaves$2(p,""),Core.leaves$2(q,"")));
}
})().$c());
let have=new $L.ArrayList().$c();
for(let t of order){let out=Core.leaves$2(t,userId);
let n=0;
for(let g of Core.gearIn$1(t)){if(out){Core.take$2(have,g);
}else {have.add$1(g.put$2("k",($S.isEmpty$0(g.optString$1("id"))?((t.optString$1("_id")+"/")+n):g.optString$1("id"))));
}n++;
}
}
let a=new $L.JSONArray().$c();
for(let g of have){a.put$1(g);
}return a;
}
static leaves$2(t,userId){let type=t.optString$1("transactionType");
return ($S.equals$1(type,"dismantleItem")||($S.equals$1(type,"itemMarket")&&$S.equals$1(userId,t.optString$1("sellerId"))));
}
static take$2(have,g){let best=(-1);
let off=1000000000;
for(let i=0;(i<have.size$0());i++){let h=have.get$1(i);
if(!$S.equals$1(h.optString$1("i"),g.optString$1("i"))){continue;
}let d=((!$S.isEmpty$0(g.optString$1("id"))&&$S.equals$1(g.optString$1("id"),h.optString$1("id")))?(-1):($L.Math.abs$1((h.optDouble$1("s")-g.optDouble$1("s")))+(($S.equals$1($L.String.valueOf$1(h.opt$1("st")),$L.String.valueOf$1(g.opt$1("st")))?0:0.5))));
if((d<off)){off=d;
best=i;
}
}
if((best>=0)){have.remove$1(best);
}return (best>=0);
}
static async breathe$0(){try{(await $L.Thread.sleep$1(Core._rest));
}
catch($e7){$e7=$J.ex($e7);if($e7 instanceof $L.InterruptedException){let e=$e7;{throw new $L.IOException().$c("Stopped");
}
}else throw $e7;}
}
async records$4(userId,type,pages,out){return (await this.records$5(userId,type,null,pages,out));
}
async records$5(userId,type,code,pages,out){let cur=null;
for(let page=0;(page<pages);page++){if((page>0)){(await Core.breathe$0());
}let in$=new $L.JSONObject().$c().put$2("limit",100).put$2("transactionType",type);
if((userId!==null)){in$.put$2("userId",userId);
}if((code!==null)){in$=new $L.JSONObject().$c().put$2("limit",100).put$2("itemCode",code).put$2("transactionType",type);
}if(((code!==null)&&(userId!==null))){in$.put$2("userId",userId);
}if((cur!==null)){in$.put$2("cursor",cur);
}let d=(await this.call$2("transaction.getPaginatedTransactions",in$));
let items=d.optJSONArray$1("items");
for(let i=0;((items!==null)&&(i<items.length$0()));i++){if((items.optJSONObject$1(i)!==null)){let t=items.getJSONObject$1(i);
if(!t.has$1("transactionType")){t.put$2("transactionType",type);
}out.add$1(t);
}
}cur=(d.isNull$1("nextCursor")?null:d.optString$2("nextCursor",null));
if(((((cur===null)||$S.isEmpty$0(cur))||(items===null))||(items.length$0()===0))){return true;
}}
return false;
}
async book$2(code,now){let d=(await this.call$2("tradingOrder.getTopOrders",new $L.JSONObject().$c().put$2("itemCode",code).put$2("limit",100)));
let b=new Core$Book().$c$0();
b._code=code;
b._at=now;
b._moreBuy=Core.levels$3(d.optJSONArray$1("buyOrders"),b._buy,true);
b._moreSell=Core.levels$3(d.optJSONArray$1("sellOrders"),b._sell,false);
return b;
}
static levels$3(orders,out,highFirst){for(let i=0;((orders!==null)&&(i<orders.length$0()));i++){let o=orders.optJSONObject$1(i);
let price=((o===null)?0:o.optDouble$2("price",0));
let n=((o===null)?0:o.optDouble$2("quantity",0));
if((!((price>0))||!((n>0)))){continue;
}let at=null;
for(let l of out){if(($L.Math.abs$1((l[0]-price))<(0.001/10))){at=l;
}}if((at===null)){out.add$1([price,n]);
}else {at[1]=(at[1]+n);
}}
$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(p,q){return (highFirst?$L.Double.compare$2(q[0],p[0]):$L.Double.compare$2(p[0],q[0]));
}
})().$c());
return ((orders!==null)&&(orders.length$0()>=100));
}
async pace$2(b,now){let items=((await this.call$2("transaction.getPaginatedTransactions",new $L.JSONObject().$c().put$2("limit",100).put$2("itemCode",b._code).put$2("transactionType","trading")))).optJSONArray$1("items");
let n=0;
let oldest=now;
for(let i=0;((items!==null)&&(i<items.length$0()));i++){let o=items.optJSONObject$1(i);
let t=((o===null)?0:Core.parseTime$1(o.optString$1("createdAt")));
if((t<=0)){continue;
}n=(n+o.optDouble$2("quantity",0));
oldest=$L.Math.min$2(oldest,t);
}
if((n<=0)){return;
}b._over=$L.Math.max$2((1/60),(((now-oldest))/3600000));
b._perDay=((n/b._over)*24);
}
static sellNow$2(b,amount){let s=new Core$Sale().$c$0();
for(let l of b._buy){let n=$L.Math.min$2((amount-s._sold),l[1]);
if(!((n>0))){break;
}s._sold=(s._sold+n);
s._now=(s._now+(n*l[0]));
s._last=l[0];
}
let bid=b.bid$0();
let ask=b.ask$0();
if((ask>0)){s._first=((ask-bid)>(1.5*0.001));
s._price=(s._first?(ask-0.001):ask);
s._ahead=(s._first?0:b._sell.get$1(0)[1]);
s._order=(s._sold*s._price);
if((b._perDay>0)){s._days=(((s._ahead+amount))/b._perDay);
}}
s._does=((s._sold<=0)?2:(((ask<=0)||(s.part$0()<(((s._days>1)?0.03:0.01))))?1:2));
return s;
}
async moneyRecords$4(userId,since,pages,out){let cur=null;
let types=new $L.JSONArray().$c();
for(let t of Core._PAYS){types.put$1(t);
}for(let page=0;(page<pages);page++){if((page>0)){(await Core.breathe$0());
}let in$=new $L.JSONObject().$c().put$2("limit",100).put$2("userId",userId).put$2("transactionType",types);
if((cur!==null)){in$.put$2("cursor",cur);
}let d=(await this.call$2("transaction.getPaginatedTransactions",in$));
let items=d.optJSONArray$1("items");
let there=false;
for(let i=0;((items!==null)&&(i<items.length$0()));i++){let t=items.optJSONObject$1(i);
if((t===null)){continue;
}if((Core.parseTime$1(t.optString$1("createdAt"))<since)){there=true;
}else {out.add$1(t);
}}
cur=(d.isNull$1("nextCursor")?null:d.optString$2("nextCursor",null));
if(((((there||(cur===null))||$S.isEmpty$0(cur))||(items===null))||(items.length$0()===0))){return true;
}}
return false;
}
static used$3(before,from,now){return (((from<=0)||(now<=from))?before:(before+$L.Math.min$2((now-from),35000)));
}
static tipped$2(records,userId){for(let t of records){if((($S.equals$1(t.optString$1("transactionType"),"articleTip")&&$S.equals$1(userId,t.optString$1("buyerId")))&&$S.equals$1("6b2da80eb8ca7d81c26d4cde",t.optString$1("sellerId")))){return true;
}}return false;
}
static cookie$6(used,done,userId,unread,closes,now){return ((((((used>=1800000)&&!done)&&(userId!==null))&&!$S.equals$1("6b2da80eb8ca7d81c26d4cde",userId))&&!unread)&&(((closes<=now)||((closes-now)>(10*60000)))));
}
static diarySince$1(diary){return ((diary.optInt$1("v")<3)?0:((diary.optLong$1("last")<=0)?0:(diary.optLong$1("last")-600000)));
}
static ours$2(t,side){return ((!t.isNull$1((side+"MuId"))||!t.isNull$1((side+"CountryId")))||!t.isNull$1((side+"PartyId")));
}
static moneyKind$1(t){let type=t.optString$1("transactionType");
return ($S.equals$1(type,"trading")?t.optString$2("itemCode","other"):($S.equals$1(type,"itemMarket")?"gear":($S.isEmpty$0(type)?"other":type)));
}
static dayOf$1(t){return new $L.SimpleDateFormat().$c("yyyy-MM-dd",$L.Locale.ENGLISH).format$1(new $L.Date().$c(t));
}
static addMoney$5(diary,records,userId,whole,now){return Core.addMoney$7(diary,records,userId,whole,null,0,now);
}
static addMoney$7(diary,records,userId,whole,built,scrap,now){diary=((diary.optInt$1("v")<3)?new $L.JSONObject().$c():new $L.JSONObject().$c(diary.toString$0()));
let days=((diary.optJSONObject$1("days")===null)?new $L.JSONObject().$c():diary.getJSONObject$1("days"));
let seen=new $L.HashSet().$c();
let times=new $L.HashMap().$c();
let ids=diary.optJSONArray$1("ids");
let last=diary.optLong$1("last");
let since=Core.diarySince$1(diary);
let from=diary.optLong$1("from");
let oldest=now;
for(let i=0;((ids!==null)&&(i<ids.length$0()));i++){seen.add$1(ids.getJSONArray$1(i).getString$1(0));
}let fresh=new $L.ArrayList().$c();
for(let t of records){let at=Core.parseTime$1(t.optString$1("createdAt"));
if(((at<=0)||(at<since))){continue;
}oldest=$L.Math.min$2(oldest,at);
let id=t.optString$1("_id");
if(($S.isEmpty$0(id)||seen.add$1(id))){fresh.add$1(t);
}}
if(!whole){from=oldest;
if((last>0)){let day=Core.dayOf$1(oldest);
let old=new $L.ArrayList().$c();
let it=days.keys$0();
while(it.hasNext$0()){let k=it.next$0();
if(($S.compareTo$1(k,day)<0)){old.add$1(k);
}}
for(let k of old){days.remove$1(k);
}}
}
let odd=diary.optInt$1("odd");
let near=new $L.JSONArray().$c();
for(let t of fresh){last=$L.Math.max$2(last,Core.parseTime$1(t.optString$1("createdAt")));
}for(let t of fresh){let at=Core.parseTime$1(t.optString$1("createdAt"));
if(((at>=(last-600000))&&!$S.isEmpty$0(t.optString$1("_id")))){near.put$1(new $L.JSONArray().$c().put$1(t.optString$1("_id")).put$1(at));
}let in$=$S.equals$1(userId,t.optString$1("sellerId"));
let paid=$S.equals$1(userId,t.optString$1("buyerId"));
if(((in$&&Core.ours$2(t,"seller"))||(paid&&Core.ours$2(t,"buyer")))){continue;
}let money=t.optDouble$2("money",0);
let n=t.optDouble$2("quantity",1);
if(((in$&&paid)||(t.has$1("money")&&(money===0)))){continue;
}if(((!in$&&!paid)||!((money>0)))){odd++;
continue;
}
let day=Core.dayOf$1(at);
let kind=Core.moneyKind$1(t);
if(!days.has$1(day)){days.put$2(day,new $L.JSONObject().$c());
}let d=days.getJSONObject$1(day);
let a=((d.optJSONArray$1(kind)===null)?new $L.JSONArray().$c("[0,0,0,0]"):d.getJSONArray$1(kind));
d.put$2(kind,a.put$2((in$?0:1),(a.getDouble$1((in$?0:1))+money)).put$2((in$?2:3),(a.getDouble$1((in$?2:3))+n)));
}
for(let i=0;((ids!==null)&&(i<ids.length$0()));i++){if((ids.getJSONArray$1(i).getLong$1(1)>=(last-600000))){near.put$1(ids.getJSONArray$1(i));
}}let end=Core.dayOf$1((now-(62*86400000)));
let gone=new $L.ArrayList().$c();
let it=days.keys$0();
while(it.hasNext$0()){let k=it.next$0();
if(($S.compareTo$1(k,end)<0)){gone.add$1(k);
}}
for(let k of gone){days.remove$1(k);
}let books=Books.add$6(diary.optJSONObject$1("books"),fresh,userId,built,scrap,now);
return new $L.JSONObject().$c().put$2("v",3).put$2("books",books).put$2("days",days).put$2("last",last).put$2("ids",near).put$2("from",from).put$2("odd",odd).put$2("at",now);
}
static flows$4(diary,skip,days,noon){let all=new $L.HashMap().$c();
let out=new $L.ArrayList().$c();
let o=diary.optJSONObject$1("days");
for(let i=skip;((o!==null)&&(i<(skip+days)));i++){let d=o.optJSONObject$1(Core.dayOf$1((noon-(i*86400000))));
if((d===null)){continue;
}let it=d.keys$0();
while(it.hasNext$0()){let k=it.next$0();
let a=d.optJSONArray$1(k);
let f=all.get$1(k);
if((f===null)){f=new Core$Flow().$c$0();
f._kind=k;
all.put$2(k,f);
out.add$1(f);
}
f._in=(f._in+a.optDouble$1(0));
f._out=(f._out+a.optDouble$1(1));
f._sold=(f._sold+a.optDouble$1(2));
f._bought=(f._bought+a.optDouble$1(3));
}
}
$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(p,q){return $L.Double.compare$2($L.Math.abs$1(q.net$0()),$L.Math.abs$1(p.net$0()));
}
})().$c());
return out;
}
static rings$2(alert,price){let v=alert.getDouble$1("v");
let up=alert.getBoolean$1("up");
let met=(up?(price>=v):(price<=v));
let armed=alert.optBoolean$2("armed",true);
if(!((price>0))){return false;
}if((armed&&met)){alert.put$2("armed",false);
return true;
}
if((!armed&&((up?(price<(v*0.99)):(price>(v*1.01)))))){alert.put$2("armed",true);
}return false;
}
static side$2(ratio,before){return ((ratio>=1.01)?1:((ratio<=0.99)?(-1):before));
}
static weekStart$1(now){let d=$J.div(now,86400000);
return (((d-(((d+3))%7)))*86400000);
}
static times$1(level){return ((level<=5)?1:$L.Math.pow$2(1.05,(((level-5))/5)));
}
static times$2(level,coins){let t=Core.times$1(level);
return (((coins<=0)||($L.Math.round$1((150*t))===coins))?t:(coins/150));
}
static rating$1(level){return ($L.Math.min$2(50,level)+Math.imul(3,$L.Math.max$2(0,(level-50))));
}
static groupLevel$1(group){let sum=0;
let n=0;
for(let r of group){if(((r._p!==null)&&(r._p._level>0))){sum=(sum+Core.rating$1(r._p._level));
n++;
}
}return ((n===0)?5:(($L.Math.max$2(5,(5*$L.Math.round$1(((sum/n)/5)))))|0));
}
static prize$3(first,shares,place){return (((place<1)||(place>shares.length))?0:(($L.Math.round$1((first*shares[(place-1)])))|0));
}
static hitsUntil$3(p,now,end){let h=(p.healthAt$1(now)+(p._regen*Core.hourMarks$2(now,end)));
if((p._bars[2]!==null)){h=(h+((((p.barAt$2(2,now)+(p._bars[2][2]*Core.hourMarks$2(now,end))))*0.2)*p._maxHealth));
}return $J.toInt($L.Math.floor$1((h/p.healthPerHit$0())));
}
static enoughAt$4(p,damage,now,end){for(let t=now;(t<=end);t=((($J.div(t,3600000)+1))*3600000)){if(((Core.hitsUntil$3(p,now,t)*p.perHit$0())>=damage)){return t;
}}return 0;
}
static pace$4(readings,week,now,created){for(let i=0;((readings!==null)&&(i<readings.length$0()));i++){let r=readings.optJSONArray$1(i);
let age=((r===null)?0:(now-r.optLong$1(0)));
if((((age<=(86400000+3600000))&&(age>=(12*3600000)))&&(r.optLong$1(0)>=Core.weekStart$1(now)))){return ($L.Math.max$2(0,(week-r.optDouble$1(1)))/age);
}}
return (week/$L.Math.max$2((6*3600000),(now-$L.Math.max$2(Core.weekStart$1(now),created))));
}
static addWeekReading$3(before,week,now){let out=new $L.JSONArray().$c();
let last=0;
for(let i=0;((before!==null)&&(i<before.length$0()));i++){let r=before.getJSONArray$1(i);
if(((r.getLong$1(0)<Core.weekStart$1(now))||((now-r.getLong$1(0))>(86400000+3600000)))){continue;
}out.put$1(r);
last=r.getLong$1(0);
}
if(((now-last)>=(3600000-60000))){out.put$1(new $L.JSONArray().$c().put$1(now).put$1(week));
}return out;
}
static rank$1(group){$L.Collections.sort$2(group,new (class extends $L.Object {
compare$2(p,q){return $L.Double.compare$2(q._week,p._week);
}
})().$c());
}
static forPlace$5(group,place,how,now,end){let others=new $L.ArrayList().$c();
let mine=0;
for(let r of group){if(r._me){mine=r._week;
}else {others.add$1(((how===0)?r._week:((how===1)?r.at$2(now,end):r.most$2(now,end))));
}}$L.Collections.sort$2(others,$L.Collections.reverseOrder$0());
return ((place>others.size$0())?0:$J.toLong($L.Math.max$2(0,($L.Math.floor$1((others.get$1((place-1))-mine))+1))));
}
static place$1(group){let n=1;
let mine=0;
for(let r of group){if(r._me){mine=r._week;
}}for(let r of group){if((!r._me&&(r._week>mine))){n++;
}}return n;
}
static meet$4(ahead,behind,now,end){let closing=(behind._pace-ahead._pace);
if((closing<=0)){return 0;
}let t=((((ahead._week-behind._week)+1))/closing);
return ((t>(end-now))?0:(now+$J.toLong($L.Math.max$2(0,t))));
}
static threat$4(me,other,now,end){return ((other._week>me._week)?0:((Core.meet$4(me,other,now,end)>0)?3:((other.most$2(now,end)>me._week)?2:1)));
}
async rival$1(text){let m=$L.Pattern.compile$1("(?:^|/)([0-9a-f]{24})(?:$|[/?#])").matcher$1(text);
if(m.find$0()){let u=(await this.call$2("user.getUserLite",new $L.JSONObject().$c().put$2("userId",m.group$1(1))));
return ((u instanceof $L.JSONObject)?[m.group$1(1),(u).optString$1("username")]:null);
}
for(let one of (await this.search$2(text,text))){if($S.equalsIgnoreCase$1(one[1],text)){return one;
}}return null;
}
static pasted$2(text,me){let t=$S.replace$2($S.replace$2(text,String.fromCharCode(13),String.fromCharCode(10)),String.fromCharCode(160),String.fromCharCode(32));
let from=$S.indexOf$1($S.toLowerCase$1(t,$L.Locale.ENGLISH),"weekly league");
if((from>=0)){t=$S.substring$1(t,from);
}let out=new $L.ArrayList().$c();
for(let line of $S.split$1(t,"[\\n\\t]+")){let ranked=$S.matches$1(line,"\\s*#\\s?[0-9]{1,2}\\s+\\S.*");
let s=$S.trim$0($S.replaceFirst$2(line,"^\\s*#\\s?[0-9]{1,2}(?=\\s|$)",""));
if(((Core._PAGE.contains$1($S.toLowerCase$1(s,$L.Locale.ENGLISH))||$S.matches$1(s,"(?i)(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]* [0-9]{1,2}(?:, ?[0-9]{4})?|[0-9]{1,2}:[0-9]{2}.*"))||$S.matches$1(s,"(?i)level\\s*[0-9]+.*"))){continue;
}let name$=new $L.StringBuilder().$c();
let small="";
for(let w of $S.split$1(s,"\\s+")){w=$S.replaceAll$2(w,"^[^\\p{L}\\p{N}_.\\-]+|[^\\p{L}\\p{N}_.\\-]+$","");
let first=(name$.length$0()===0);
if(($S.isEmpty$0(w)||($S.matches$1(w,"[x\u00d7]?[0-9][0-9.,]*[kKmM]?|(?:[0-9]+[dhms])+")&&!(((ranked&&first)&&$S.matches$1(w,"[0-9]+")))))){if(!first){break;
}continue;
}
if(((first&&($S.length$0(w)<3))&&($S.indexOf$1(s,String.fromCharCode(32))>0))){if(($S.isEmpty$0(small)&&($S.length$0(w)===2))){small=w;
}continue;
}
name$.append$1((first?"":" ")).append$1(w);
}
let n=(((name$.length$0()===0)&&ranked)?small:name$.toString$0());
if(((((($S.length$0(n)<((ranked?2:3)))||$S.equalsIgnoreCase$1(n,me))||Core._PAGE.contains$1($S.toLowerCase$1(n,$L.Locale.ENGLISH)))||out.contains$1(n))||(out.size$0()>=15))){continue;
}out.add$1(n);
}
return out;
}
static pastedLevel$1(text){let m=$L.Pattern.compile$1("(?i)\\blevel\\s*([0-9]{1,3})\\b").matcher$1(text);
return (m.find$0()?$L.Integer.parseInt$1(m.group$1(1)):0);
}
static names$1$String(text){let out=new $L.ArrayList().$c();
for(let s of $S.split$1(text,"[,;\\n\\t]+")){s=$S.replaceFirst$2($S.trim$0(s),"^#\\d+\\s+","");
if(((!$S.isEmpty$0(s)&&!out.contains$1(s))&&(out.size$0()<15))){out.add$1(s);
}}
return out;
}
static guard$6(ranking,userId,now,closes,few,before){let me=(-1);
let cushion=1;
for(let i=0;((i<ranking.size$0())&&(me<0));i++){if($S.equals$1(ranking.get$1(i)._user,userId)){me=i;
}}let o=new $L.JSONObject().$c();
if((me<0)){return o;
}let own=ranking.get$1(me);
for(let i=(me+1);(i<ranking.size$0());i++){if((Core.rarity$1(ranking.get$1(i)._code)>=Core.rarity$1(own._code))){cushion++;
}}let below=ranking.subList$2((me+1),$L.Math.min$2(ranking.size$0(),((me+1)+$L.Math.max$2(60,(cushion+20)))));
let up=$L.Math.min$2(5,me);
o.put$2("cush",cushion).put$2("gap",(below.isEmpty$0()?(-1):($J.toLong(((own._value-below.get$1(0)._value)))+1))).put$2("upN",up).put$2("up",((up===0)?0:($J.toLong(((ranking.get$1((me-up))._value-own._value)))+1)));
let v=new $L.JSONObject().$c();
for(let e of below){v.put$2(e._user,e._value);
}let read=new $L.JSONObject().$c().put$2("at",now).put$2("v",v).put$2("low",(below.isEmpty$0()?0:below.get$1((below.size$0()-1))._value));
let base=((before===null)?null:before.optJSONObject$1("base"));
let last=((before===null)?null:before.optJSONObject$1("last"));
if((base===null)){base=read;
}else if(((((now-base.getLong$1("at"))>(12*60000))&&(last!==null))&&((now-last.getLong$1("at"))>=90000))){base=last;
}o.put$2("base",base).put$2("last",read);
let near=0;
for(let e of below){if(((own._value-e._value)<few)){near++;
}}o.put$2("near",near);
let dt=(now-base.getLong$1("at"));
let left=$L.Math.max$2(0,(closes-now));
if((dt<90000)){let same=(((before!==null)&&(before.optInt$1("cush")===cushion))&&(before.optInt$1("risk")!==0));
return o.put$2("risk",(same?before.getInt$1("risk"):0)).put$2("lost",(same?before.optLong$1("lost"):0)).put$2("gain",(same?before.optInt$1("gain"):0));
}
let passes=new $L.ArrayList().$c();
let then=base.getJSONObject$1("v");
for(let e of below){let was=(then.has$1(e._user)?then.getDouble$1(e._user):$L.Math.min$2(e._value,base.getDouble$1("low")));
let pace=(((e._value-was))/dt);
if((pace>0)){passes.add$1(((((own._value-e._value)+1))/pace));
}}
$L.Collections.sort$1(passes);
let gaining=0;
for(let t of passes){if((t<=left)){gaining++;
}}let lost=((passes.size$0()>=cushion)?passes.get$1((cushion-1)):1.7976931348623157E308);
let risk=((lost<=left)?3:(((((cushion<=2)||(near>=cushion))||(Math.imul(gaining,2)>=cushion))||(lost<=(left*1.5)))?2:1));
return o.put$2("risk",risk).put$2("lost",((lost<(Math.imul(7,24)*3600000))?(now+$J.toLong(lost)):0)).put$2("gain",gaining);
}
static watchEvery$1(closesIn){return ((closesIn<=3600000)?300000:3600000);
}
async ranking$5(b,whole,userId,minRarity,own){return (await this.ranking$7(b,whole,userId,minRarity,own,9223372036854775807,null));
}
async ranking$7(b,whole,userId,minRarity,own,reach,marks){let k=(((whole?"b":"r"))+((whole?b._id:b._roundId)));
let was=((marks===null)?null:this._seen.get$1(k));
if((((was!==null)&&(was._depth<=minRarity))&&(was._reach>=reach))){return new $L.ArrayList().$c(was._list);
}let near=((marks!==null)&&(reach<9223372036854775807));
let mark=(near?marks.optJSONObject$1(k):null);
let pages=new $L.ArrayList().$c();
let out=null;
if(((mark!==null)&&(mark.optDouble$1("v")>((await own.damage$1(b._id))+reach)))){out=(await this.pages$7(b,whole,userId,minRarity,own,mark.getString$1("c"),pages));
pages.add$2(0,[mark.getString$1("c"),mark.getDouble$1("v")]);
}
if((out===null)){out=(await this.pages$7(b,whole,userId,minRarity,own,null,pages));
}if(near){let mine=0;
for(let e of out){if($S.equals$1(e._user,userId)){mine=e._value;
}}marks.remove$1(k);
for(let p of pages){if((p[1]>(1.1*((mine+reach))))){marks.put$2(k,new $L.JSONObject().$c().put$2("c",p[0]).put$2("v",p[1]));
}}}
if((marks===null)){return out;
}let now=new Core$Seen().$c$0();
now._depth=minRarity;
now._reach=reach;
now._list=new $L.ArrayList().$c(out);
this._seen.put$2(k,now);
return out;
}
async pages$7(b,whole,userId,minRarity,own,cur,pages){let out=new $L.ArrayList().$c();
let me=false;
let prizesDone=false;
let extra=0;
for(let page=0;(page<40);page++){let d=(await this.call$2("battleRanking.getRanking",Core.rankInput$3((whole?"battleId":"roundId"),(whole?b._id:b._roundId),cur)));
let from=out.size$0();
Core.addEntries$2(d,out);
for(let i=from;(i<out.size$0());i++){if($S.equals$1(out.get$1(i)._user,userId)){me=true;
}}cur=(d.isNull$1("nextCursor")?null:d.optString$2("nextCursor",null));
if((((cur===null)||$S.isEmpty$0(cur))||(out.size$0()===from))){return out;
}pages.add$1([cur,out.get$1((out.size$0()-1))._value]);
if((!prizesDone&&(Core.rarity$1(out.get$1((out.size$0()-1))._code)<$L.Math.max$2(1,minRarity)))){prizesDone=true;
}if(!prizesDone){continue;
}if(me){return out;
}if((extra===0)){let dealt=(await own.damage$1(b._id));
if(!((dealt>0))){return out;
}if(whole){let mine=new Core$Entry().$c$0();
mine._user=userId;
mine._value=dealt;
out.add$1(mine);
return out;
}
}
if((++extra>5)){return out;
}}
return out;
}
async player$2(id,now){return Core$Player.parse$2((await this.call$2("user.getUserById",new $L.JSONObject().$c().put$2("userId",id))),now);
}
async findPlayers$1(typed){let out=(await this.search$2(typed,typed));
if((out.isEmpty$0()&&($S.length$0(typed)>5))){out=(await this.search$2($S.substring$2(typed,0,$L.Math.max$2(4,($S.length$0(typed)-3))),typed));
}return out;
}
async search$2(text,exact){let out=new $L.ArrayList().$c();
let d=(await this.call$2("search.searchAnything",new $L.JSONObject().$c().put$2("searchText",text)));
let ids=d.optJSONArray$1("userIds");
for(let i=0;((ids!==null)&&(i<$L.Math.min$2((($S.length$0(text)<4)?20:8),ids.length$0())));i++){let id=ids.getString$1(i);
let u=(await this.call$2("user.getUserLite",new $L.JSONObject().$c().put$2("userId",id)));
if(!((u instanceof $L.JSONObject))){continue;
}let one=[id,(u).optString$1("username"),(u).optString$1("country")];
if($S.equalsIgnoreCase$1(exact,one[1])){out.clear$0();
out.add$1(one);
return out;
}
out.add$1(one);
}
return out;
}
static mergeReadings$3(here,more,now){let all=new $L.TreeMap().$c();
for(let from of [more,here]){for(let i=0;((from!==null)&&(i<from.length$0()));i++){let r=from.optJSONArray$1(i);
let t=((r===null)?0:r.optLong$1(0));
if((((t<=0)||(t>now))||(r.length$0()<2))){continue;
}let f=$J.arr([Core._GROWN.length],0);
for(let k=0;(k<f.length);k++){let v=r.optDouble$2((k+1),0);
f[k]=(($L.Math.abs$1(v)<1.0E15)?v:0);
}
all.put$2(t,f);
}
}if(all.isEmpty$0()){return new $L.JSONArray().$c();
}let last=all.lastKey$0();
let end=all.remove$1(last);
let rest=new $L.JSONArray().$c();
for(let e of all.entrySet$0()){let t=e.getKey$0();
let r=new $L.JSONArray().$c().put$1(t);
for(let v of e.getValue$0()){r.put$1(v);
}rest.put$1(r);
}
return Core.addReading$3(rest,last,end);
}
static goodPiece$2(o,key){if((((o===null)||!Core.isGear$1(o.optString$1("i")))||!$S.matches$1(o.optString$1(key),"[0-9A-Za-z/_-]{1,60}"))){return null;
}let st=new $L.JSONArray().$c();
let was=o.optJSONArray$1("st");
for(let i=0;(((was!==null)&&(i<was.length$0()))&&(i<2));i++){st.put$1($L.Math.max$2(0,$L.Math.min$2(9999,was.optInt$1(i))));
}let out=new $L.JSONObject().$c().put$2(key,o.getString$1(key)).put$2("i",o.getString$1("i")).put$2("s",$L.Math.max$2(0,$L.Math.min$2(100,o.optInt$2("s",100)))).put$2("st",st);
return (o.has$1("w")?out.put$2("w",o.optBoolean$1("w")):out);
}
static mergeFights$2(here,more){let it=((more===null)?new $L.JSONObject().$c().keys$0():more.keys$0());
while(it.hasNext$0()){let id=it.next$0();
let o=more.optJSONObject$1(id);
let mine=here.optJSONObject$1(id);
if(((((o===null)||!$S.matches$1(id,"[0-9a-f]{24}"))||(o.optLong$1("at")<=0))||((mine!==null)&&(mine.optLong$1("read")>=o.optLong$1("read"))))){continue;
}let f=new $L.JSONObject().$c().put$2("t",(($S.length$0(o.optString$1("t"))>90)?"":o.optString$1("t"))).put$2("done",o.optBoolean$1("done"));
for(let k of ["hits","c1","c2","ph"]){f.put$2(k,$L.Math.max$2(0,o.optInt$1(k)));
}for(let k of ["dmg","money","cost","hp","pd","pa"]){let v=o.optDouble$2(k,0);
f.put$2(k,(((v>=0)&&(v<1.0E15))?v:0));
}
for(let k of ["at","read","ended"]){if((o.optLong$1(k)>0)){f.put$2(k,o.optLong$1(k));
}}let loot=new $L.JSONArray().$c();
let was=o.optJSONArray$1("loot");
for(let i=0;((was!==null)&&(i<was.length$0()));i++){let g=Core.goodPiece$2(was.optJSONObject$1(i),"id");
if((g!==null)){loot.put$1(g);
}}
let said=o.optJSONObject$1("pr");
let good=new $L.JSONObject().$c();
let key=((said===null)?good.keys$0():said.keys$0());
while((key.hasNext$0()&&(good.length$0()<60))){let k=key.next$0();
let q=said.optJSONObject$1(k);
if((((q!==null)&&$S.matches$1(k,"[br][0-9a-f]{24}"))&&Core.isGear$1(q.optString$1("i")))){good.put$2(k,new $L.JSONObject().$c().put$2("i",q.optString$1("i")).put$2("r",$L.Math.max$2(0,$L.Math.min$2(3,q.optInt$1("r")))));
}}
if((good.length$0()>0)){f.put$2("pr",good);
}here.put$2(id,f.put$2("loot",loot));
}
let ages=new $L.ArrayList().$c();
it=here.keys$0();
while(it.hasNext$0()){let o=here.optJSONObject$1(it.next$0());
ages.add$1([((o===null)?0:o.optLong$1("at"))]);
}
if((ages.size$0()<=400)){return here;
}$L.Collections.sort$2(ages,new (class extends $L.Object {
compare$2(a,b){return $L.Long.compare$2(b[0],a[0]);
}
})().$c());
let oldest=ages.get$1(399)[0];
it=here.keys$0();
while(it.hasNext$0()){let o=here.optJSONObject$1(it.next$0());
if(((o===null)||(o.optLong$1("at")<oldest))){it.remove$0();
}}
return here;
}
static mergeItems$2(here,more){let known=new $L.HashSet().$c();
for(let i=0;(i<here.length$0());i++){known.add$1(here.getJSONObject$1(i).optString$1("k"));
}for(let i=0;(((more!==null)&&(i<more.length$0()))&&(here.length$0()<500));i++){let o=Core.goodPiece$2(more.optJSONObject$1(i),"k");
if(((o!==null)&&known.add$1(o.getString$1("k")))){here.put$1(o);
}}
return here;
}
static goodPrices$1(a){let out=new $L.JSONArray().$c();
for(let i=0;(((a!==null)&&(i<a.length$0()))&&(out.length$0()<30));i++){let o=a.optJSONObject$1(i);
let v=((o===null)?0:o.optDouble$2("v",0));
if((((v>0)&&(v<1000000000))&&$S.matches$1(o.optString$1("i"),"[0-9A-Za-z]{1,40}"))){out.put$1(new $L.JSONObject().$c().put$2("i",o.getString$1("i")).put$2("up",o.optBoolean$1("up")).put$2("v",v).put$2("armed",o.optBoolean$2("armed",true)));
}}
return out;
}
static rivalNames$2(league,week){let out=new $L.ArrayList().$c();
if(((league===null)||(league.optLong$1("week")!==week))){return out;
}let known=league.optJSONArray$1("rivals");
let ask=league.optJSONArray$1("ask");
for(let i=0;((known!==null)&&(i<known.length$0()));i++){if((known.optJSONObject$1(i)!==null)){out.add$1(known.optJSONObject$1(i).optString$1("name"));
}}for(let i=0;((ask!==null)&&(i<ask.length$0()));i++){out.add$1(ask.optString$1(i));
}let good=new $L.ArrayList().$c();
for(let n of out){for(let s of Core.names$1$String(n)){if(((($S.length$0(s)<=60)&&!good.contains$1(s))&&(good.size$0()<15))){good.add$1(s);
}}}return good;
}
static validKey$1(k){return ((k!==null)&&$S.matches$1(k,"[\\x21-\\x7e]{8,400}"));
}
static gap$3(limit,left,resetMs){if(((limit<=0)||(left<0))){return 1000;
}if((left>(limit*0.4))){return 250;
}return $L.Math.max$2(250,$L.Math.min$2(3000,$J.div(resetMs,$L.Math.max$2(1,(left-20)))));
}
static remember$1(http){let known=new $L.HashMap().$c();
return new (class extends $L.Object {
async get$1(url){let s=known.get$1(url);
if((s===null)){s=(await http.get$1(url));
known.put$2(url,s);
}
return s;
}
})().$c();
}
}
class Core$Http extends $L.Object {
}
class Core$Battle extends $L.Object {
constructor(){super();this._id=null;this._roundId=null;this._attacker=null;this._defender=null;this._attCountry="";this._defCountry="";this._attRegion="";this._defRegion="";this._orders=$J.arr([4],null);this._attPoints=0;this._defPoints=0;this._bounty=$J.arr([4],0);this._closesAt=0;this._battleClosesAt=0;this._battleMayEnd=false;}
$c$0(){super.$c();
return this;}
link$0(){return ("https://app.warera.io/battle/"+this._id);
}
}
class Core$Entry extends $L.Object {
constructor(){super();this._user=null;this._code=null;this._value=0;}
$c$0(){super.$c();
return this;}
}
class Core$Prize extends $L.Object {
constructor(){super();this._rarity=0;this._code=null;this._extra=0;this._wholeBattle=false;}
$c$0(){super.$c();
return this;}
label$0(){return ((Core._RARITY[this._rarity]+" ")+Core.itemName$1(this._code));
}
}
class Core$Player extends $L.Object {
constructor(){super();this._unit="";this._id=null;this._name=null;this._country="";this._level=0;this._attack=0;this._precision=0;this._crit=0;this._critDamage=0;this._armor=0;this._dodge=0;this._loot=5;this._health=0;this._maxHealth=0;this._regen=0;this._fought=0;this._bars=$J.arr([Core._BARS.length],null);this._grown=$J.arr([Core._GROWN.length],0);this._cases=new $L.JSONObject().$c();this._week=0;this._manage=0;this._boss=1;this._work=30;this._created=0;this._at=0;}
$c$0(){super.$c();
return this;}
static parse$2(u,now){let s=u.getJSONObject$1("skills");
let p=new Core$Player().$c$0();
p._id=u.getString$1("_id");
p._name=u.optString$1("username");
p._country=u.optString$1("country");
p._unit=(u.isNull$1("mu")?"":u.optString$1("mu"));
let lv=u.optJSONObject$1("leveling");
p._level=((lv===null)?0:lv.optInt$1("level"));
p._attack=s.getJSONObject$1("attack").getDouble$1("total");
p._precision=(Core$Player.total$2(s,"precision")/100);
p._loot=Core$Player.total$2(s,"lootChance");
p._crit=(Core$Player.total$2(s,"criticalChance")/100);
p._critDamage=(Core$Player.total$2(s,"criticalDamages")/100);
p._armor=Core$Player.capped$2(s,"armor");
p._dodge=Core$Player.capped$2(s,"dodge");
let h=s.getJSONObject$1("health");
p._health=h.optDouble$2("currentBarValue",0);
p._maxHealth=h.optDouble$2("total",100);
p._regen=h.optDouble$2("hourlyBarRegen",(p._maxHealth/10));
for(let i=0;(i<Core._BARS.length);i++){let o=s.optJSONObject$1(Core._BARS[i][0]);
if((((o!==null)&&o.has$1("currentBarValue"))&&(o.optDouble$2("total",0)>0))){p._bars[i]=[o.optDouble$1("currentBarValue"),o.optDouble$1("total"),o.optDouble$2("hourlyBarRegen",(o.optDouble$1("total")/10))];
}}
let st=u.optJSONObject$1("stats");
p._fought=((st===null)?0:st.optDouble$2("damagesCount",0));
p._created=Core.parseTime$1(u.optString$1("createdAt"));
let w=((st===null)?null:st.optJSONObject$1("wealth"));
let ranks=u.optJSONObject$1("rankings");
let g=p._grown;
if((w!==null)){g[0]=w.optDouble$2("total",0);
g[1]=w.optDouble$2("money",0);
g[2]=w.optDouble$2("companies",0);
g[3]=w.optDouble$2("items",0);
g[4]=(w.optDouble$2("equipments",0)+w.optDouble$2("weapons",0));
}
g[5]=p._fought;
let wk=((ranks===null)?null:ranks.optJSONObject$1("weeklyUserDamages"));
p._week=((wk===null)?0:wk.optDouble$2("value",0));
let mg=s.optJSONObject$1("management");
p._manage=((mg===null)?0:mg.optInt$1("level"));
p._boss=((mg===null)?1:mg.optInt$2("total",(p._manage+1)));
p._work=(s.has$1("production")?Core$Player.total$2(s,"production"):30);
g[6]=((lv===null)?0:lv.optDouble$2("totalXp",0));
g[7]=((st===null)?0:st.optDouble$2("worksCount",0));
g[8]=(Core$Player.opened$2(st,"case1")+Core$Player.opened$2(st,"case2"));
for(let k of ["case1","case2"]){let o=((st===null)?null:st.optJSONObject$1(k));
if(((o!==null)&&(o.optJSONObject$1("byRarity")!==null))){p._cases.put$2(k,o.getJSONObject$1("byRarity"));
}}
g[9]=Core$Player.rank$2(ranks,"userWealth");
g[10]=Core$Player.rank$2(ranks,"userDamages");
g[11]=Core$Player.rank$2(ranks,"userLevel");
p._at=now;
return p;
}
static opened$2(st,k){let o=((st===null)?null:st.optJSONObject$1(k));
return ((o===null)?0:o.optDouble$2("openedCount",0));
}
static rank$2(ranks,k){let o=((ranks===null)?null:ranks.optJSONObject$1(k));
return ((o===null)?0:o.optDouble$2("rank",0));
}
static total$2(s,k){let o=s.optJSONObject$1(k);
return ((o===null)?0:o.optDouble$2("total",0));
}
static capped$2(s,k){let o=s.optJSONObject$1(k);
if((o===null)){return 0;
}let t=o.optDouble$2("total",0);
return (o.optDouble$2("totalAfterSoftCap",((100*t)/((t+40))))/100);
}
with$1(bonus){let p=new Core$Player().$c$0();
p._id=this._id;
p._name=this._name;
p._country=this._country;
p._unit=this._unit;
p._level=this._level;
p._attack=(this._attack*$L.Math.max$2(0,(1+(bonus/100))));
p._precision=this._precision;
p._crit=this._crit;
p._critDamage=this._critDamage;
p._armor=this._armor;
p._dodge=this._dodge;
p._loot=this._loot;
p._health=this._health;
p._maxHealth=this._maxHealth;
p._regen=this._regen;
p._fought=this._fought;
p._bars=this._bars;
p._grown=this._grown;
p._cases=this._cases;
p._week=this._week;
p._created=this._created;
p._at=this._at;
return p;
}
perHit$0(){let hit=$L.Math.min$2(1,this._precision);
return (this._attack*(((hit*((1+($L.Math.min$2(1,this._crit)*this._critDamage))))+(((1-hit))*0.5))));
}
healthPerHit$0(){return ((10*((1-this._armor)))*((1-this._dodge)));
}
healthAt$1(t){return $L.Math.min$2(this._maxHealth,(this._health+(this._regen*Core.hourMarks$2(this._at,t))));
}
barAt$2(i,t){return $L.Math.min$2(this._bars[i][1],(this._bars[i][0]+(this._bars[i][2]*Core.hourMarks$2(this._at,t))));
}
fullAt$1(i){return Core.fillsAt$4(this._bars[i][0],this._bars[i][1],this._bars[i][2],this._at);
}
hitsAt$1(t){return $J.toInt($L.Math.floor$1((this.healthAt$1(t)/this.healthPerHit$0())));
}
hitsFor$1(damage){return $J.toInt($L.Math.max$2(1,$L.Math.ceil$1((damage/$L.Math.max$2(1,this.perHit$0())))));
}
readyAt$1(hits){return Core.fillsAt$4(this._health,(hits*this.healthPerHit$0()),this._regen,this._at);
}
damageAt$1(t){return (this.hitsAt$1(t)*this.perHit$0());
}
needText$1(damage){let n=((damage<=(this._attack*0.5))?1:this.hitsFor$1(damage));
return ((((Core.need$1(damage)+" damage (")+(((damage<=(this._attack*0.5))?"":"about ")))+n)+(((n===1)?" hit)":" hits)")));
}
spread$0(){return (((((((("One hit does about "+Core.need$1($L.Math.round$1(this.perHit$0())))+" on average: ")+Core.need$1($L.Math.round$1((this._attack*0.5))))+" on a miss, ")+Core.need$1($L.Math.round$1(this._attack)))+" normally, ")+Core.need$1($L.Math.round$1((this._attack*((1+this._critDamage))))))+" with a crit.");
}
save$0(){return new $L.JSONObject().$c().put$2("id",this._id).put$2("name",this._name).put$2("country",this._country).put$2("unit",this._unit).put$2("level",this._level).put$2("attack",this._attack).put$2("precision",this._precision).put$2("crit",this._crit).put$2("critDamage",this._critDamage).put$2("armor",this._armor).put$2("dodge",this._dodge).put$2("loot",this._loot).put$2("health",this._health).put$2("maxHealth",this._maxHealth).put$2("regen",this._regen).put$2("at",this._at).put$2("fought",this._fought).put$2("bars",this.saveBars$0()).put$2("created",this._created).put$2("grown",this.saveGrown$0()).put$2("cases",this._cases).put$2("week",this._week).put$2("manage",this._manage).put$2("boss",this._boss).put$2("work",this._work);
}
saveGrown$0(){let a=new $L.JSONArray().$c();
for(let v of this._grown){a.put$1(v);
}return a;
}
saveBars$0(){let a=new $L.JSONArray().$c();
for(let b of this._bars){a.put$1(((b===null)?$L.JSONObject.NULL:new $L.JSONArray().$c().put$1(b[0]).put$1(b[1]).put$1(b[2])));
}return a;
}
static load$1(json){try{let o=new $L.JSONObject().$c(json);
let p=new Core$Player().$c$0();
p._id=o.getString$1("id");
p._name=o.getString$1("name");
p._level=o.getInt$1("level");
p._country=o.optString$1("country");
p._unit=o.optString$1("unit");
p._attack=o.getDouble$1("attack");
p._precision=o.getDouble$1("precision");
p._crit=o.getDouble$1("crit");
p._critDamage=o.getDouble$1("critDamage");
p._armor=o.getDouble$1("armor");
p._dodge=o.getDouble$1("dodge");
p._loot=o.optDouble$2("loot",5);
p._health=o.getDouble$1("health");
p._maxHealth=o.getDouble$1("maxHealth");
p._regen=o.getDouble$1("regen");
p._at=o.getLong$1("at");
p._fought=o.optDouble$2("fought",0);
p._created=o.optLong$2("created",0);
p._week=o.optDouble$2("week",0);
p._manage=o.optInt$2("manage",0);
p._boss=o.optInt$2("boss",(p._manage+1));
p._work=o.optDouble$2("work",30);
if((o.optJSONObject$1("cases")!==null)){p._cases=o.getJSONObject$1("cases");
}let g=o.optJSONArray$1("grown");
for(let i=0;((g!==null)&&(i<p._grown.length));i++){p._grown[i]=g.optDouble$2(i,0);
}let a=o.optJSONArray$1("bars");
for(let i=0;((a!==null)&&(i<Core._BARS.length));i++){let b=a.optJSONArray$1(i);
if((b!==null)){p._bars[i]=[b.getDouble$1(0),b.getDouble$1(1),b.getDouble$1(2)];
}}
return p;
}
catch($e8){$e8=$J.ex($e8);if($e8 instanceof $L.Exception){let e=$e8;{return null;
}
}else throw $e8;}
}
}
class Core$Progress extends $L.Object {
}
class Core$Pool extends $L.Object {
constructor(){super();this._battle=null;this._whole=false;this._ranking=new $L.ArrayList().$c();this._failed=false;}
$c$0(){super.$c();
return this;}
closesAt$0(){return (this._whole?this._battle._battleClosesAt:this._battle._closesAt);
}
}
class Core$Own extends $L.Object {
}
class Core$Good extends $L.Object {
constructor(){super();this._code=null;this._recipe="";this._from=null;this._price=0;this._work=0;this._ingredients=0;this._rawRate=0;this._raw=false;}
$c$0(){super.$c();
return this;}
perWork$0(){return (((this._price-this._ingredients))/this._work);
}
ratio$0(){return (this._price/this.breakEven$0());
}
breakEven$0(){return (this._raw?this._price:(this._ingredients+(this._work*this._rawRate)));
}
}
class Core$Worth extends $L.Object {
}
class Core$Aim extends $L.Object {
constructor(){super();this._battle=null;this._whole=false;this._damage=0;this._closes=0;this._worth=0;this._bonus=0;this._row=null;}
$c$0(){super.$c();
return this;}
}
class Core$Step extends $L.Object {
constructor(){super();this._aims=new $L.ArrayList().$c();this._damage=0;this._closes=0;this._hits=0;this._net=0;}
$c$0(){super.$c();
return this;}
}
class Core$Plan extends $L.Object {
constructor(){super();this._steps=new $L.ArrayList().$c();this._hits=0;this._net=0;}
$c$0(){super.$c();
return this;}
}
class Core$Factory extends $L.Object {
constructor(){super();this._name=null;this._item=null;this._engine=0;this._storage=0;this._stored=0;this._at=0;}
$c$0(){super.$c();
return this;}
most$0(){return Math.imul(this._storage,200);
}
storedAt$1(t){return $L.Math.min$2(this.most$0(),(this._stored+(this._engine*Core.hourMarks$2(this._at,t))));
}
fullAt$0(){return Core.fillsAt$4(this._stored,this.most$0(),this._engine,this._at);
}
perDay$1(g){return ((g===null)?0:((g.perWork$0()*this._engine)*24));
}
static parse$2(o,at){let f=new Core$Factory().$c$0();
f._name=o.optString$2("name","Factory");
f._item=o.optString$1("itemCode");
f._stored=o.optDouble$2("production",0);
f._at=o.optLong$2("at",at);
let up=o.optJSONObject$1("activeUpgradeLevels");
f._engine=((up===null)?1:up.optInt$2("automatedEngine",1));
f._storage=((up===null)?1:$L.Math.max$2(1,up.optInt$2("storage",1)));
return f;
}
}
class Core$Sales extends $L.Object {
constructor(){super();this._price=0;this._perDay=0;this._points=null;this._times=new $L.ArrayList().$c();}
$c$0(){super.$c();
return this;}
}
class Core$Log extends $L.Object {
constructor(){super();this._battles=0;this._hits=0;this._empty=0;this._damage=0;this._spent=0;this._emptySpent=0;this._gear=0;this._cases=0;this._money=0;this._health=0;this._caseCount=0;this._won=$J.arr([7],0);this._coins=$J.arr([7],0);}
$c$0(){super.$c();
return this;}
earned$0(){return ((this._gear+this._cases)+this._money);
}
net$0(){return (this.earned$0()-this._spent);
}
}
class Core$Record extends $L.Object {
constructor(){super();this._hits=0;this._said=0;this._did=0;this._shown=$J.arr([4],0);this._came=$J.arr([4],0);}
$c$0(){super.$c();
return this;}
}
class Core$Priced extends $L.Object {
}
class Core$Market extends $L.Object {
constructor(){super();this._price=0;this._exact=false;this._sales=new $L.ArrayList().$c();}
$c$0(){super.$c();
return this;}
}
class Core$Deal extends $L.Object {
constructor(){super();this._scrapped=0;this._sold=0;this._value=0;this._real=false;this._does=0;this._market=null;}
$c$0(){super.$c();
return this;}
profit$1(ask){return (this._value-ask);
}
asScraps$0(){return (this._scrapped>=this._sold);
}
}
class Core$Flips extends $L.Object {
constructor(){super();this._n=0;this._paid=0;this._scraps=0;this._sold=0;this._got=0;this._cost=0;}
$c$0(){super.$c();
return this;}
profit$0(){return (this._got-this._cost);
}
left$0(){return (this._scraps-this._sold);
}
}
class Core$Piece extends $L.Object {
constructor(){super();this._item=null;this._rarity=0;this._does=0;this._scraps=0;this._scrapped=0;this._sold=0;this._real=false;this._market=null;}
$c$0(){super.$c();
return this;}
gain$0(){return ((this._does===0)?0:$L.Math.abs$1((this._sold-this._scrapped)));
}
}
class Core$Book extends $L.Object {
constructor(){super();this._code="";this._at=0;this._perDay=0;this._over=0;this._buy=new $L.ArrayList().$c();this._sell=new $L.ArrayList().$c();this._moreBuy=false;this._moreSell=false;}
$c$0(){super.$c();
return this;}
bid$0(){return (this._buy.isEmpty$0()?0:this._buy.get$1(0)[0]);
}
ask$0(){return (this._sell.isEmpty$0()?0:this._sell.get$1(0)[0]);
}
save$0(){let o=new $L.JSONObject().$c().put$2("i",this._code).put$2("at",this._at).put$2("day",this._perDay).put$2("over",this._over).put$2("mb",this._moreBuy).put$2("ms",this._moreSell);
return o.put$2("b",Core$Book.rows$1(this._buy)).put$2("s",Core$Book.rows$1(this._sell));
}
static rows$1(l){let a=new $L.JSONArray().$c();
for(let r of l){a.put$1(new $L.JSONArray().$c().put$1(r[0]).put$1(r[1]));
}return a;
}
static load$1(o){let b=new Core$Book().$c$0();
b._code=o.optString$1("i");
b._at=o.optLong$1("at");
b._perDay=o.optDouble$2("day",0);
b._over=o.optDouble$2("over",0);
b._moreBuy=o.optBoolean$1("mb");
b._moreSell=o.optBoolean$1("ms");
Core$Book.fill$2(b._buy,o.optJSONArray$1("b"));
Core$Book.fill$2(b._sell,o.optJSONArray$1("s"));
return b;
}
static fill$2(l,a){for(let i=0;((a!==null)&&(i<a.length$0()));i++){l.add$1([a.optJSONArray$1(i).optDouble$1(0),a.optJSONArray$1(i).optDouble$1(1)]);
}}
}
class Core$Sale extends $L.Object {
constructor(){super();this._sold=0;this._now=0;this._last=0;this._price=0;this._order=0;this._ahead=0;this._first=false;this._days=0;this._does=0;}
$c$0(){super.$c();
return this;}
gain$0(){return (this._order-this._now);
}
part$0(){return ((this._now<=0)?0:(this.gain$0()/this._now));
}
}
class Core$Flow extends $L.Object {
constructor(){super();this._kind=null;this._in=0;this._out=0;this._sold=0;this._bought=0;}
$c$0(){super.$c();
return this;}
net$0(){return (this._in-this._out);
}
}
class Core$Rival extends $L.Object {
constructor(){super();this._id=null;this._name=null;this._p=null;this._week=0;this._pace=0;this._at=0;this._gear=null;this._me=false;}
$c$0(){super.$c();
return this;}
at$2(now,t){return (this._week+(this._pace*$L.Math.max$2(0,(t-now))));
}
most$2(now,end){return (this._week+(((this._p===null)?0:(Core.hitsUntil$3(this._p,now,end)*this._p.perHit$0()))));
}
}
class Core$Seen extends $L.Object {
constructor(){super();this._depth=0;this._reach=0;this._list=null;}
$c$0(){super.$c();
return this;}
}
class Core$Net extends $L.Object {
constructor(){super();this._last=0;this._blockedUntil=0;this._limit=0;this._left=(-1);this._resetAt=0;}
$c$0(){super.$c();
return this;}
header$2(c,name$){try{return $L.Long.parseLong$1($S.trim$0(c.getHeaderField$1(name$)));
}
catch($e9){$e9=$J.ex($e9);if($e9 instanceof $L.Exception){let e=$e9;{return (-1);
}
}else throw $e9;}
}
async gently$1(url){return (await this.get$2(url,true));
}
}
class Crew extends $L.Object {
$c$0(){super.$c();
return this;}
static ties$3(o,all,r){let c=(all.size$0()-1);
let women=0;
let men=0;
let away=0;
let same=0;
let abroad=(o._m._home===2);
let local=false;
for(let x of all){if((x!==o)){if((x._m._sex===1)){women++;
}if((x._m._sex===2)){men++;
}if((x._m._home===2)){away++;
}else {local=true;
if(!abroad){same++;
}}
}
}let nations=(away+(((abroad&&local)?1:0)));
let t=o._m._has;
let p=0;
let h=0;
let pc=0;
let v=0;
if((t.contains$1("Specialist")&&!$S.equals$1(o._item,r._item))){p=(p-3);
h=(h-5);
}
if(t.contains$1("Craftsman")){p=(p+(r._raw?(-1):3));
}if(t.contains$1("Laborer")){p=(p+(r._raw?3:(-1)));
}if(t.contains$1("Cosmopolitan")){p=(p+$L.Math.min$2(4,Math.imul(2,nations)));
}if((t.contains$1("Xenophobe")&&(nations>0))){p=(p-2);
h=(h-5);
}
if(((t.contains$1("Nationalist")&&(c>0))&&(Math.imul(same,2)>=c))){h=(h+10);
}if(t.contains$1("Sociable")){if((c>0)){pc=(pc+Math.imul(25,$L.Math.min$2(2,c)));
}else {h=(h-10);
}}
if((t.contains$1("Loner")&&(c===0))){pc=(pc+100);
h=(h+5);
}
if(t.contains$1("Girl Power")){pc=(pc+Math.imul(15,$L.Math.min$2(2,women)));
}if(t.contains$1("Band of Brothers")){pc=(pc+Math.imul(15,$L.Math.min$2(2,men)));
}if(t.contains$1("Misandrist")){pc=(pc-Math.imul(15,$L.Math.min$2(2,men)));
}if(t.contains$1("Misogynist")){pc=(pc-Math.imul(15,$L.Math.min$2(2,women)));
}if((t.contains$1("Claustrophobe")&&(r._storage<3))){pc=(pc-20);
}if((t.contains$1("Talks to Machines")&&(c===0))){v=(v+(Math.imul(r._engine,24)*r._price));
}return [p,h,pc,v];
}
static in$3(all,where,room){let out=new $L.ArrayList().$c();
for(let i=0;(i<where.length);i++){if((where[i]===room)){out.add$1(all.get$1(i));
}}return out;
}
static men$1(all){let out=new $L.ArrayList().$c();
for(let o of all){out.add$1(o._m);
}return out;
}
static now$1(all){let w=$J.arr([all.size$0()],0);
for(let i=0;(i<w.length);i++){w[i]=all.get$1(i)._at;
}return w;
}
static learn$2(all,rooms){let now=Crew.now$1(all);
for(let r=0;(r<rooms.size$0());r++){let here=Crew.in$3(all,now,r);
if(here.isEmpty$0()){continue;
}rooms.get$1(r)._most=$L.Math.max$2(3,here.size$0());
let base=Trainer.bare$1(Crew.men$1(here));
let e=Trainer.meet$2(Crew.men$1(here),base);
for(let i=0;(i<here.size$0());i++){let o=here.get$1(i);
o._item=rooms.get$1(r)._item;
let t=Crew.ties$3(o,here,rooms.get$1(r));
o._p=(base[i]-t[0]);
o._h=((o._m._happy-e[i][1])-t[1]);
o._rest=(((((((((o._m._bonus*100)-100)-((o._m._happy-50)))-o.tool$1(o._tool))-e[i][2])-t[2])-$L.Math.max$2(0,o._m._spec))-rooms.get$1(r)._place)-(((o._m._has.contains$1("Veteran")&&(o._m._here>=30))?20:0)));
o._near=((((o._m._has.contains$1("Old Friends")||o._m._has.contains$1("Sweethearts")))&&(o._rest>12))||(o._m._has.contains$1("Nemesis")&&(o._rest<(-12))));
}
}
}
static days$3(o,moved,later){let n=$L.Math.min$2(30,o._m.days$0());
let s=0;
let step=(o._m._has.contains$1("Quick Study")?2:1);
let from=(moved?0:$L.Math.max$2(0,o._m._spec));
if(!later){return (from+((((o._m._has.contains$1("Veteran")&&!moved)&&(o._m._here>=30))?20:0)));
}for(let d=0;(d<n);d++){s=(s+(($L.Math.min$2(20,(from+Math.imul(step,((d+((moved?1:0)))))))+(((o._m._has.contains$1("Veteran")&&((((moved?0:o._m._here))+d)>=30))?20:0)))-((((moved&&o._m._has.contains$1("Creature of Habit"))&&(d<3))?30:0))));
}return (s/n);
}
static earn$4(here,r,room,later){let n=here.size$0();
let men=Crew.men$1(here);
let base=$J.arr([n],0);
let out=$J.arr([n],0);
let t=$J.arr([n],null);
for(let i=0;(i<n);i++){t[i]=Crew.ties$3(here.get$1(i),here,r);
base[i]=$L.Math.max$2(1,(here.get$1(i)._p+t[i][0]));
}
let e=((n===0)?null:Trainer.meet$2(men,base));
for(let i=0;(i<n);i++){let o=here.get$1(i);
let moved=(o._at!==room);
let happy=$L.Math.max$2(0,$L.Math.min$2(100,((o._h+t[i][1])+e[i][1])));
let pc=(((((((happy-50)+o.tool$1(o._tool))+e[i][2])+t[i][2])+o._rest)+r._place)+Crew.days$3(o,moved,later));
if((moved&&o._near)){pc=(pc-(o._m._has.contains$1("Sweethearts")?20:(o._m._has.contains$1("Old Friends")?15:(-15))));
}out[i]=((6*((((((base[i]+e[i][0]))*((1+(pc/100))))*r._price)-((o._m._production*o._m._pay)*(((o._m._market>0)?o._m._market:r._price))))))+t[i][3]);
}
return out;
}
static sum$1(v){let s=0;
for(let x of v){s=(s+x);
}return s;
}
static total$4(all,rooms,where,later){let s=0;
for(let r=0;(r<rooms.size$0());r++){s=(s+Crew.sum$1(Crew.earn$4(Crew.in$3(all,where,r),rooms.get$1(r),r,later)));
}return s;
}
static places$2(all,rooms){let n=all.size$0();
let now=Crew.now$1(all);
let best=now.slice();
if((n===0)){return best;
}let top$=Crew.total$4(all,rooms,now,true);
let seen=new $L.HashMap().$c();
let dice=7;
for(let start=0;(start<24);start++){let w=now.slice();
if((start>0)){for(let k=0;(k<(((start<12)?3:n)));k++){dice=(((Math.imul(dice,1103)+12345))%100003);
let i=(dice%n);
dice=(((Math.imul(dice,1103)+12345))%100003);
let j=(dice%n);
let x=w[i];
w[i]=w[j];
w[j]=x;
}
}let v=$J.arr([rooms.size$0()],0);
for(let r=0;(r<v.length);r++){v[r]=Crew.worth$5(all,rooms,w,r,seen);
}while(true){let gain=1.0E-6;
let a=(-1);
let b=(-1);
for(let i=0;(i<n);i++){for(let j=(i+1);(j<n);j++){if((w[i]!==w[j])){let p=w[i];
let q=w[j];
w[i]=q;
w[j]=p;
let g=(((Crew.worth$5(all,rooms,w,p,seen)+Crew.worth$5(all,rooms,w,q,seen))-v[p])-v[q]);
w[i]=p;
w[j]=q;
if((g>gain)){gain=g;
a=i;
b=j;
}
}
}for(let r=0;(r<v.length);r++){if((r!==w[i])){let p=w[i];
let full=0;
for(let x of w){if((x===r)){full++;
}}if((full>=rooms.get$1(r)._most)){continue;
}w[i]=r;
let g=(((Crew.worth$5(all,rooms,w,p,seen)+Crew.worth$5(all,rooms,w,r,seen))-v[p])-v[r]);
w[i]=p;
if((g>gain)){gain=g;
a=i;
b=((-2)-r);
}
}
}}
if((a<0)){break;
}let p=w[a];
if((b>=0)){w[a]=w[b];
w[b]=p;
}
else {w[a]=((-2)-b);
}for(let r of [p,w[a]]){v[r]=Crew.worth$5(all,rooms,w,r,seen);
}}
let s=Crew.sum$1(v);
if((s>(top$+1.0E-6))){top$=s;
best=w;
}
}
return best;
}
static worth$5(all,rooms,w,r,seen){let k=new $L.StringBuilder().$c((r+":"));
for(let i=0;(i<w.length);i++){if((w[i]===r)){k.append$1(i).append$1(String.fromCharCode(44));
}}let key=k.toString$0();
let v=seen.get$1(key);
if((v!==null)){return v;
}let here=Crew.in$3(all,w,r);
let s=Crew.sum$1(Crew.earn$4(here,rooms.get$1(r),r,true));
for(let o of here){if((o._at!==r)){s=(s-0.2);
}}seen.put$2(key,s);
return s;
}
static tie$5(here,r,room,who,trait){let with$=Crew.sum$1(Crew.earn$4(here,r,room,true));
let had=who._m._has.remove$1(trait);
let out=(with$-Crew.sum$1(Crew.earn$4(here,r,room,true)));
if(had){who._m._has.add$1(trait);
}return out;
}
static ties$4(all,rooms,where,room){let here=Crew.in$3(all,where,room);
let out=new $L.ArrayList().$c();
for(let o of here){for(let t of Crew._TIES){if(o._m._has.contains$1(t)){out.add$1([o._name,t,Crew.tie$5(here,rooms.get$1(room),room,o,t)]);
}}}$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2($L.Math.abs$1(b[2]),$L.Math.abs$1(a[2]));
}
})().$c());
return out;
}
static percent$1(o){return o._m.percent$1(1);
}
static tools$1(all){let n=all.size$0();
let t=$J.arr([n],0);
for(let i=0;(i<n);i++){t[i]=all.get$1(i)._tool;
}while(true){let gain=0.05;
let a=(-1);
let b=(-1);
for(let i=0;(i<n);i++){for(let j=(i+1);(j<n);j++){let x=all.get$1(i);
let y=all.get$1(j);
let g=((Crew.percent$1(x)*((x.tool$1(t[j])-x.tool$1(t[i]))))+(Crew.percent$1(y)*((y.tool$1(t[i])-y.tool$1(t[j])))));
if((g>gain)){gain=g;
a=i;
b=j;
}
}
}if((a<0)){return t;
}let x=t[a];
t[a]=t[b];
t[b]=x;
}
}
static manager$3(all,room,points){let s=0;
for(let o of all){if((o._at===room)){s=(s+o._m.percent$1((2*points)));
}}return s;
}
}
class Crew$Room extends $L.Object {
constructor(){super();this._name=null;this._item="";this._price=0;this._place=0;this._raw=false;this._engine=0;this._storage=0;this._most=3;}
$c$0(){super.$c();
return this;}
}
class Crew$One extends $L.Object {
constructor(){super();this._m=null;this._name=null;this._item="";this._at=0;this._tool=0;this._p=0;this._h=0;this._rest=0;this._near=false;}
$c$0(){super.$c();
return this;}
tool$1(pc){return ((pc+((((pc>0)&&this._m._has.contains$1("Handy"))?40:0)))+((((pc<=0)&&this._m._has.contains$1("Improviser"))?25:0)));
}
}
class Lang extends $L.Object {
$c$0(){super.$c();
return this;}
static locale$0(){return (Lang._pt?new $L.Locale().$c("pt","PT"):$L.Locale.ENGLISH);
}
static add$2(en,to){if((($S.indexOf$1(en,String.fromCharCode(35))>=0)||($S.indexOf$1(en,String.fromCharCode(42))>=0))){Lang._FORMS.add$1(new Lang$Form().$c$2(en,to));
return;
}
Lang._EXACT.put$2(en,to);
let low=$S.toLowerCase$1(en,$L.Locale.ENGLISH);
if(!Lang._LOOSE.containsKey$1(low)){Lang._LOOSE.put$2(low,to);
}}
static load$0(){Lang._ready=true;
for(let i=0;(i<Pt._TEXTS.length);i=(i+2)){Lang.add$2(Pt._TEXTS[i],Pt._TEXTS[(i+1)]);
}let piece=["knife","Faca","f","gun","Pistola","f","rifle","Espingarda","f","sniper","Sniper","f","tank","Tanque","m","jet","Jato","m","helmet","Capacete","m","chest","Colete","m","gloves","Luvas","fs","pants","Cal\u00e7as","fs","boots","Botas","fs"];
let rarity=["Common","comum","Uncommon","incomum","Rare","raro","Epic","\u00e9pico","Legendary","lend\u00e1rio","Mythic","m\u00edtico","Com","com.","Unc","inc.","Leg","lend."];
for(let r=0;(r<rarity.length);r=(r+2)){for(let k=0;(k<piece.length);k=(k+3)){let a=rarity[(r+1)];
if((($S.charAt$1(a,($S.length$0(a)-1))===111)&&($S.charAt$1(piece[(k+2)],0)===102))){a=($S.substring$2(a,0,($S.length$0(a)-1))+"a");
}if((($S.length$0(piece[(k+2)])>1)&&($S.charAt$1(a,($S.length$0(a)-1))!==46))){a=(($S.charAt$1(a,($S.length$0(a)-1))===109)?($S.substring$2(a,0,($S.length$0(a)-1))+"ns"):(a+"s"));
}Lang.add$2(((rarity[r]+" ")+piece[k]),((piece[(k+1)]+" ")+a));
}
}$L.Collections.sort$2(Lang._FORMS,new (class extends $L.Object {
compare$2(a,b){let x=a._kinds.contains$1(String.fromCharCode(42));
let y=b._kinds.contains$1(String.fromCharCode(42));
return ((x!==y)?((x?1:(-1))):(b._fixed-a._fixed));
}
})().$c());
}
static tr$1(s){if(((!Lang._pt||(s===null))||($S.length$0(s)<2))){return s;
}{if(!Lang._ready){Lang.load$0();
}let r=Lang._KNOWN.get$1(s);
if((r!==null)){return r;
}r=Lang.whole$1(s);
if((r===null)){r=Lang.sentences$1(s);
}if((Lang._KNOWN.size$0()>3000)){Lang._KNOWN.clear$0();
}Lang._KNOWN.put$2(s,r);
return r;
}
}
static all$1(s){let out=$J.arr([s.length],null);
for(let i=0;(i<s.length);i++){out[i]=Lang.tr$1(s[i]);
}return out;
}
static sentences$1(s){let out=new $L.StringBuilder().$c();
let from=0;
for(let i=0;(i<=$S.length$0(s));i++){let end=(i===$S.length$0(s));
let cut=(!end&&((($S.charAt$1(s,i)===10)||((($S.charAt$1(s,i)===32)&&(i>0))&&($S.indexOf$1(".!?\u2026",String.fromCharCode($S.charAt$1(s,(i-1))))>=0)))));
if((!end&&!cut)){continue;
}out.append$1(Lang.part$1($S.substring$2(s,from,i)));
if(cut){out.append$1(String.fromCharCode($S.charAt$1(s,i)));
}from=(i+1);
}
return out.toString$0();
}
static part$1(s){if(($S.length$0($S.trim$0(s))<2)){return s;
}let r=Lang.whole$1(s);
if((r!==null)){return r;
}for(let b of Lang._BETWEEN){let at=$S.indexOf$1(s,b);
if((at<0)){continue;
}return ((Lang.part$1($S.substring$2(s,0,at))+b)+Lang.part$1($S.substring$1(s,(at+$S.length$0(b)))));
}
if(((((Lang._missed!==null)&&$S.matches$1(s,".*[A-Za-z]{3}.*"))&&!$S.equals$1(s,$S.toUpperCase$1(s,$L.Locale.ENGLISH)))&&!Lang._missed.contains$1(s))){Lang._missed.add$1(s);
}return s;
}
static whole$1(s){let n=$S.length$0(s);
if(((n<2)||($S.charAt$1(s,(n-1))!==46))){return Lang.known$1(s);
}let r=Lang.known$1($S.substring$2(s,0,(n-1)));
return ((r===null)?null:(r+"."));
}
static known$1(s){let r=Lang._EXACT.get$1(s);
if((r!==null)){return r;
}let low=$S.toLowerCase$1(s,$L.Locale.ENGLISH);
r=Lang._LOOSE.get$1(low);
if((r!==null)){if($S.equals$1(s,low)){return $S.toLowerCase$1(r,$L.Locale.ENGLISH);
}return ($S.equals$1(s,$S.toUpperCase$1(s,$L.Locale.ENGLISH))?$S.toUpperCase$1(r,$L.Locale.ENGLISH):r);
}
for(let f of Lang._FORMS){if(!$S.startsWith$1(s,f._head)){continue;
}let m=f._pattern.matcher$1(s);
if(!m.find$0()){continue;
}let out=new $L.StringBuilder().$c();
let k=0;
for(let i=0;(i<$S.length$0(f._to));i++){let c=$S.charAt$1(f._to,i);
if(((c!==35)&&(c!==42))){out.append$1(String.fromCharCode(c));
continue;
}
let got=m.group$1(++k);
out.append$1(((c===35)?got:Lang.part$1(got)));
}
return out.toString$0();
}
return null;
}
}
class Lang$Form extends $L.Object {
constructor(){super();this._pattern=null;this._head=null;this._to=null;this._kinds=new $L.ArrayList().$c();this._fixed=0;}
$c$2(from,to){super.$c();
let p=new $L.StringBuilder().$c("^");
let n=0;
let head=null;
for(let i=0;(i<$S.length$0(from));i++){let c=$S.charAt$1(from,i);
if(((c===35)||(c===42))){if((head===null)){head=$S.substring$2(from,0,i);
}this._kinds.add$1(String.fromCharCode(c));
p.append$1(((c===35)?"([-+~]?[0-9]+(?:[.,\u00a0][0-9]+)*[KM]?)":((i===0)?"((?:(?![.!?\u2026] |\n|; |, ).)+?)":"((?:(?![.!?\u2026] |\n|; ).)+?)")));
}
else {n++;
if(($S.indexOf$1(".+?()[]{}^$|\\",String.fromCharCode(c))>=0)){p.append$1(String.fromCharCode(92));
}p.append$1(String.fromCharCode(c));
}
}
this._pattern=$L.Pattern.compile$1(p.append$1(String.fromCharCode(36)).toString$0());
this._head=head;
this._to=to;
this._fixed=n;
return this;}
}
class MainActivity$Number extends $L.Object {
}
class Pt extends $L.Object {
$c$0(){super.$c();
return this;}
}
class Scanner extends $L.Object {
$c$0(){super.$c();
return this;}
static prefs$1(c){return c.getSharedPreferences$2("loot",0);
}
static on$1(c){return Scanner.prefs$1(c).getBoolean$2("on",true);
}
static useKey$1(p){let k=p.getString$2("apiKey",null);
if(((k===null)?(Core._apiKey!==null):!$S.equals$1(k,Core._apiKey))){Core._apiKey=k;
Core._keyRefused=false;
}
}
static sale$2(p,code){let one=Scanner.sales$1(p).optJSONObject$1(code);
return (((one===null)||(($L.System.currentTimeMillis$0()-one.optLong$1("at"))>(((7*24)*60)*60000)))?null:one);
}
static sales$1(p){if(!p.contains$1("apiKey")){return new $L.JSONObject().$c();
}let text=p.getString$2("sales","{}");
let r=Scanner._salesRead;
if(((r===null)||!$S.equals$1(r._text,text))){try{r=new Scanner$Read().$c$2(text,new $L.JSONObject().$c(text));
}
catch($e10){$e10=$J.ex($e10);if($e10 instanceof $L.JSONException){let e=$e10;{return new $L.JSONObject().$c();
}
}else throw $e10;}
Scanner._salesRead=r;
}
return r._json;
}
static salesPerDay$2(p,code){let one=Scanner.sale$2(p,code);
return ((one===null)?(-1):one.optDouble$2("d",(-1)));
}
static salePrice$2(p,code){let one=Scanner.sale$2(p,code);
return ((one===null)?0:one.optDouble$2("v",0));
}
static usedPrice$4(p,code,condition,scrap){let one=Scanner.sale$2(p,code);
let v=((one===null)?0:Core.priceAt$2(one.optJSONArray$1("p"),condition));
if((v>0)){return [v,1];
}let fresh=Scanner.salePrice$2(p,code);
return [Core.usedPrice$4(Core.rarity$1(code),condition,((fresh>0)?fresh:Scanner.gearPrice$2(p,Core.rarity$1(code))),scrap),0];
}
static market$2(p,piece){let one=Scanner.sale$2(p,piece.optString$1("i"));
return ((one===null)?null:Core.market$2(one.optJSONArray$1("p"),piece.optJSONArray$1("st")));
}
static priced$1(p){return new (class extends $L.Object {
of$1(piece){let m=Scanner.market$2(p,piece);
return ((m!==null)?m._price:Scanner.worth$2(p,piece.optString$1("i")));
}
})().$c();
}
static worth$2(p,code){let sold=Scanner.salePrice$2(p,code);
if((sold>0)){return sold;
}let v=0;
for(let k=Core.rarity$1(code);((k>=2)&&(v===0));k--){v=Scanner.gearPrice$2(p,k);
}return v;
}
static worths$1(p){return new (class extends $L.Object {
of$1(code){return Scanner.worth$2(p,code);
}
})().$c();
}
static json$2(p,key){try{return new $L.JSONObject().$c(p.getString$2(key,"{}"));
}
catch($e11){$e11=$J.ex($e11);if($e11 instanceof $L.JSONException){let e=$e11;{return new $L.JSONObject().$c();
}
}else throw $e11;}
}
static list$2(p,key){try{return new $L.JSONArray().$c(p.getString$2(key,"[]"));
}
catch($e12){$e12=$J.ex($e12);if($e12 instanceof $L.JSONException){let e=$e12;{return new $L.JSONArray().$c();
}
}else throw $e12;}
}
static price$2(p,code){return Scanner.json$2(p,"goods").optDouble$2(code,0);
}
static scrapNow$1(p){let bid=p.getFloat$2("scrapBid",0);
let price=Scanner.price$2(p,"scraps");
return (((bid>0)&&(((price<=0)||($L.Math.abs$1(((bid/price)-1))<0.2))))?bid:price);
}
static hitCost$2(p,me){return Core.hitCost$4(Scanner.json$2(p,"worn"),Scanner.json$2(p,"goods"),me._dodge,Scanner.worths$1(p));
}
static gearPrice$2(p,rarity){return (Scanner.gearPriceSet$2(p,rarity)?Scanner.setPrice$2(p,rarity):Scanner.marketPrice$2(p,rarity));
}
static gearPriceSet$2(p,rarity){return (p.contains$1(("gearPrice"+rarity))||(p.getInt$2(("gear"+rarity),0)>0));
}
static setPrice$2(p,rarity){return (p.contains$1(("gearPrice"+rarity))?($L.Math.round$1((p.getFloat$2(("gearPrice"+rarity),0)*1000))/1000):p.getInt$2(("gear"+rarity),0));
}
static marketPrice$2(p,rarity){let sum=0;
let n=0;
for(let code of Core.pieces$1(rarity)){let v=Scanner.salePrice$2(p,code);
if((v>0)){sum=(sum+v);
n++;
}
}
return ((n>0)?(sum/n):$L.Math.max$2(Core._GEAR_PRICE[rarity],(Core._SCRAPS[rarity]*Scanner.scrapNow$1(p))));
}
static loading$1(p){return p.getInt$2("load",1);
}
static planLoads$1(c){let js=c.getSystemService$1("jobscheduler");
let p=Scanner.prefs$1(c);
let how=Scanner.loading$1(p);
if((how===0)){js.cancel$1(2);
js.cancel$1(3);
p.edit$0().remove$1("planned").apply$0();
return;
}
let there=false;
for(let j of js.getAllPendingJobs$0()){there=!!(there|(j.getId$0()===2));
}if((there&&(p.getInt$2("planned",(-1))===how))){return;
}js.schedule$1(new $L.JobInfo$Builder().$c(2,new $L.ComponentName().$c(c,$L.LoadJob)).setPeriodic$1((15*60000)).setPersisted$1(true).setRequiredNetworkType$1(((how===1)?2:1)).build$0());
p.edit$0().putInt$2("planned",how).apply$0();
}
static finishLater$1(c){let how=Scanner.loading$1(Scanner.prefs$1(c));
if((how===0)){return;
}(c.getSystemService$1("jobscheduler")).schedule$1(new $L.JobInfo$Builder().$c(3,new $L.ComponentName().$c(c,$L.LoadJob)).setRequiredNetworkType$1(((how===1)?2:1)).build$0());
}
static saveBattles$3(p,battles,now){let list=new $L.JSONArray().$c();
for(let b of battles){list.put$1(new $L.JSONObject().$c().put$2("t",((b._attacker+" vs ")+b._defender)).put$2("s",((b._attPoints+" to ")+b._defPoints)).put$2("c",b._closesAt).put$2("l",b.link$0()).put$2("r",b._roundId).put$2("b",b._id).put$2("x",b._attCountry).put$2("y",b._defCountry).putOpt$2("w",(((b._bounty[0]>=1)||(b._bounty[2]>=1))?new $L.JSONArray().$c().put$1(b._bounty[0]).put$1(b._bounty[1]).put$1(b._bounty[2]).put$1(b._bounty[3]):null)));
}p.edit$0().putString$2("list",list.toString$0()).putLong$2("last",now).apply$0();
}
static friends$1(p){let t=Scanner.json$2(p,"ties");
if($S.isEmpty$0(t.optString$1("c"))){return null;
}let out=new $L.HashSet().$c();
out.add$1(t.optString$1("c"));
for(let k of ["mates","pacts"]){let a=t.optJSONArray$1(k);
for(let i=0;((a!==null)&&(i<a.length$0()));i++){out.add$1(a.optString$1(i));
}}
return out;
}
static few$1(p){return p.getInt$2("hits",3);
}
static reach$3(p,field,link){return ((field===null)?9223372036854775807:$J.toLong($L.Math.ceil$1((Scanner.few$1(p)*field.at$1(link).perHit$0()))));
}
static async list$8(core,p,b,whole,user,rarity,own,field){let marks=Scanner.json$2(p,"marks");
let l=(await core.ranking$7(b,whole,user,rarity,own,Scanner.reach$3(p,field,b.link$0()),marks));
{let k=(whole?("b"+b._id):("r"+b._roundId));
let all=Scanner.json$2(p,"marks");
if(marks.has$1(k)){all.put$2(k,marks.get$1(k));
}else {all.remove$1(k);
}p.edit$0().putString$2("marks",all.toString$0()).apply$0();
}
return l;
}
static unitBonus$1(p){return Scanner.json$2(p,"unit").optDouble$2("hq",0);
}
static usual$2(p,me){return ((me===null)?null:me.with$1(Scanner.unitBonus$1(p)));
}
static field$2(p,me){return ((me===null)?null:new Bonus$Field().$c$3(me,Scanner.json$2(p,"bonus"),Scanner.unitBonus$1(p)));
}
static named$2(ids,id){for(let i=0;((!$S.isEmpty$0(id)&&(ids!==null))&&(i<ids.length$0()));i++){if($S.equals$1(id,ids.optString$1(i))){return true;
}}return false;
}
static async readBonuses$5(p,core,battles,me,now){if((me===null)){return;
}let bad=null;
if((!$S.equals$1(Scanner.json$2(p,"unit").optString$1("id"),me._unit)||((now-p.getLong$2("unitAt",0))>(180*60000)))){try{p.edit$0().putString$2("unit",Bonus.unit$2(me._unit,($S.isEmpty$0(me._unit)?null:(await core.unit$1(me._unit)))).toString$0()).putLong$2("unitAt",now).apply$0();
}
catch($e13){$e13=$J.ex($e13);if($e13 instanceof $L.Exception){let e=$e13;{bad=e;
}
}else throw $e13;}
}if((!$S.equals$1(Scanner.json$2(p,"ties").optString$1("c"),me._country)||((now-p.getLong$2("tiesAt",0))>(Math.imul(12,60)*60000)))){try{p.edit$0().putString$2("ties",Bonus.ties$2((await core.lands$0()),me._country).toString$0()).putLong$2("tiesAt",now).apply$0();
}
catch($e14){$e14=$J.ex($e14);if($e14 instanceof $L.Exception){let e=$e14;{bad=e;
}
}else throw $e14;}
}if(((now-p.getLong$2("placesAt",0))>(180*60000))){try{p.edit$0().putString$2("places",Bonus.places$1((await core.regions$0())).toString$0()).putLong$2("placesAt",now).apply$0();
}
catch($e15){$e15=$J.ex($e15);if($e15 instanceof $L.Exception){let e=$e15;{bad=e;
}
}else throw $e15;}
}let old=Scanner.json$2(p,"orders");
let orders=new $L.JSONObject().$c();
for(let b of battles){for(let s=0;(s<2);s++){if((!Scanner.named$2(b._orders[Math.imul(2,s)],me._country)&&!Scanner.named$2(b._orders[(Math.imul(2,s)+1)],me._unit))){continue;
}let k=(b._id+(((s===0)?"a":"d")));
let was=old.optJSONArray$1(k);
if(((was===null)||((now-was.optLong$1(2))>(60*60000)))){try{let v=(await core.orders$4(b._id,(s===0),me._country,me._unit));
was=new $L.JSONArray().$c().put$1(v[0]).put$1(v[1]).put$1(now);
}
catch($e16){$e16=$J.ex($e16);if($e16 instanceof $L.Exception){let e=$e16;{bad=e;
}
}else throw $e16;}
}if((was!==null)){orders.put$2(k,was);
}}
}p.edit$0().putString$2("orders",orders.toString$0()).apply$0();
Scanner.addBonuses$3(p,battles,me);
if((bad!==null)){throw bad;
}}
static addBonuses$3(p,battles,me){if((((me===null)||!p.contains$1("ties"))||!p.contains$1("unit"))){return;
}let ties=Scanner.json$2(p,"ties");
let unit=Scanner.json$2(p,"unit");
let places=Scanner.json$2(p,"places");
let orders=Scanner.json$2(p,"orders");
let out=new $L.JSONObject().$c();
for(let b of battles){let two=new $L.JSONArray().$c();
for(let s=0;(s<2);s++){let o=orders.optJSONArray$1((b._id+(((s===0)?"a":"d"))));
let land=(Scanner.named$2(b._orders[Math.imul(2,s)],me._country)?((o===null)?10:o.optInt$1(0)):0);
let mu=(Scanner.named$2(b._orders[(Math.imul(2,s)+1)],me._unit)?((o===null)?10:o.optInt$1(1)):0);
two.put$1(Bonus.of$7(b,(s===0),ties,unit,places,land,mu));
}
out.put$2(b._id,two);
}
p.edit$0().putString$2("bonus",out.toString$0()).apply$0();
}
static own$3(c,core,user){let p=Scanner.prefs$1(c);
let fought=Scanner.fought$1(p);
return new (class extends $L.Object {
async damage$1(battleId){{const $o17=Scanner._OWN,$k17=await $J.enter($o17);try{let now=$L.System.currentTimeMillis$0();
let o=Scanner.json$2(p,"own");
if(((!$S.equals$1(user,o.optString$1("user"))||(o.optDouble$2("fought",(-2))!==fought))||((now-o.optLong$1("at"))>(60*60000)))){o=new $L.JSONObject().$c().put$2("user",user).put$2("fought",fought).put$2("at",now).put$2("b",new $L.JSONObject().$c());
}let b=o.getJSONObject$1("b");
if(b.has$1(battleId)){return b.getDouble$1(battleId);
}let f=(await core.fight$2$String$String(battleId,user));
let v=f.getDouble$1("dmg");
b.put$2(battleId,v);
p.edit$0().putString$2("own",o.toString$0()).apply$0();
if((v>0)){Scanner.noteFight$4(c,user,battleId,f);
}return v;
}
finally{$J.exit($o17,$k17);}}
}
})().$c();
}
static fought$1(p){let me=Scanner.player$1(p);
return ((me===null)?(-1):me._fought);
}
static log$1(c){return c.getSharedPreferences$2("log",0);
}
static noteFight$4(c,user,battleId,read){let p=Scanner.prefs$1(c);
let g=Scanner.log$1(c);
let me=Scanner.player$1(p);
if((me===null)){return;
}let now=$L.System.currentTimeMillis$0();
{let all=Scanner.json$2(g,("fights:"+user));
let before=all.optJSONObject$1(battleId);
let o=Core.addFight$5(before,read,Scanner.hitCost$2(p,me),me.healthPerHit$0(),now);
if(((before!==null)&&before.has$1("ended"))){o.put$2("ended",before.getLong$1("ended"));
}if($S.isEmpty$0(o.optString$1("t"))){let open$=Scanner.list$2(p,"list");
for(let i=0;(i<open$.length$0());i++){if($S.equals$1(battleId,open$.getJSONObject$1(i).optString$1("b"))){o.put$2("t",open$.getJSONObject$1(i).getString$1("t"));
}}}
let running=Scanner.list$2(p,"list");
for(let i=0;(i<running.length$0());i++){if($S.equals$1(battleId,running.getJSONObject$1(i).optString$1("b"))){Core.predict$3(o,before,Scanner.field$2(p,me).at$1(running.getJSONObject$1(i).optString$1("l")).perHit$0());
}}all.put$2(battleId,o);
while((all.length$0()>400)){let old=null;
let t=9223372036854775807;
let it=all.keys$0();
while(it.hasNext$0()){let k=it.next$0();
let at=all.getJSONObject$1(k).optLong$1("at");
if((at<t)){t=at;
old=k;
}
}
all.remove$1(old);
}
g.edit$0().putString$2(("fights:"+user),all.toString$0()).apply$0();
}
}
static expect$6(c,user,battleId,k,code,risk){{let all=Scanner.json$2(Scanner.log$1(c),("fights:"+user));
let o=all.optJSONObject$1(battleId);
if((o===null)){return;
}let pr=(o.has$1("pr")?o.getJSONObject$1("pr"):new $L.JSONObject().$c());
let was=pr.optJSONObject$1(k);
if(((code===null)?(was===null):(((was!==null)&&$S.equals$1(was.optString$1("i"),code))&&(was.optInt$1("r")===risk)))){return;
}if((code===null)){pr.remove$1(k);
}else {pr.put$2(k,new $L.JSONObject().$c().put$2("i",code).put$2("r",risk));
}o.put$2("pr",pr);
Scanner.log$1(c).edit$0().putString$2(("fights:"+user),all.toString$0()).apply$0();
}
}
static async followFights$5(c,core,user,battles,now){let open$=new $L.HashSet().$c();
for(let b of battles){open$.add$1(b._id);
}let all=Scanner.json$2(Scanner.log$1(c),("fights:"+user));
let it=all.keys$0();
while(it.hasNext$0()){let id=it.next$0();
let o=all.getJSONObject$1(id);
let bare=false;
let loot=o.optJSONArray$1("loot");
for(let i=0;((loot!==null)&&(i<loot.length$0()));i++){bare=!!(bare|!loot.getJSONObject$1(i).has$1("st"));
}if((o.optBoolean$1("done")&&!bare)){continue;
}let ended=!open$.contains$1(id);
if((!ended&&((now-o.optLong$1("read"))<(60*60000)))){continue;
}if(((ended&&o.has$1("ended"))&&((now-o.getLong$1("ended"))<(2*60000)))){continue;
}let f=(await core.fight$2$String$String(id,user));
if((f.getDouble$1("dmg")<=0)){continue;
}Scanner.noteFight$4(c,user,id,f);
if(ended){{let a=Scanner.json$2(Scanner.log$1(c),("fights:"+user));
if(o.has$1("ended")){a.getJSONObject$1(id).put$2("done",true);
}else {a.getJSONObject$1(id).put$2("ended",now);
}Scanner.log$1(c).edit$0().putString$2(("fights:"+user),a.toString$0()).apply$0();
}
}}
}
static gear$1(c){let p=Scanner.prefs$1(c);
let g=Scanner.log$1(c);
let user=p.getString$2("userId","");
let out=new $L.ArrayList().$c();
let found=new $L.ArrayList().$c();
try{let worn=Scanner.json$2(p,"worn");
let gone=Scanner.json$2(g,("gone:"+user));
let past=Scanner.json$2(g,("past:"+user));
let full=(p.contains$1("apiKey")&&past.has$1("items"));
if(full){let a=past.getJSONArray$1("items");
for(let i=0;(i<a.length$0());i++){found.add$1(a.getJSONObject$1(i).put$2("from","past"));
}}
else {let fights=Scanner.json$2(g,("fights:"+user));
let it=fights.keys$0();
while(it.hasNext$0()){let a=fights.getJSONObject$1(it.next$0()).optJSONArray$1("loot");
for(let i=0;((a!==null)&&(i<a.length$0()));i++){let o=a.getJSONObject$1(i);
found.add$1(o.put$2("k",o.getString$1("id")).put$2("from","loot"));
}
}
}
for(let slot of ["weapon","helmet","chest","gloves","pants","boots"]){let o=worn.optJSONObject$1(slot);
if(((o===null)||!Core.isGear$1(o.optString$1("code")))){continue;
}let w=new $L.JSONObject().$c().put$2("id",o.optString$1("_id")).put$2("k",("worn "+slot)).put$2("i",o.getString$1("code")).put$2("s",Core.condition$1(o)).put$2("from","worn");
out.add$1(w);
if(full){Core.take$2(found,w);
}else {for(let f=found.iterator$0();f.hasNext$0();){if($S.equals$1(w.getString$1("id"),f.next$0().optString$1("id"))){f.remove$0();
}}}}
let mine=Scanner.list$2(g,("items:"+user));
for(let i=(mine.length$0()-1);(i>=0);i--){out.add$1(mine.getJSONObject$1(i).put$2("from","added"));
}for(let o of found){if(!gone.has$1(o.getString$1("k"))){out.add$1(o);
}}}
catch($e18){$e18=$J.ex($e18);if($e18 instanceof $L.JSONException){let ignored=$e18;{}
}else throw $e18;}
return out;
}
static addGear$4(c,code,condition,stats){let key=("items:"+Scanner.prefs$1(c).getString$2("userId",""));
{try{let a=Scanner.list$2(Scanner.log$1(c),key);
a.put$1(new $L.JSONObject().$c().put$2("k",((("m"+$L.System.currentTimeMillis$0())+"/")+a.length$0())).put$2("i",code).put$2("s",condition).put$2("st",stats));
Scanner.log$1(c).edit$0().putString$2(key,a.toString$0()).apply$0();
}
catch($e19){$e19=$J.ex($e19);if($e19 instanceof $L.JSONException){let ignored=$e19;{}
}else throw $e19;}
}
}
static dropGear$2(c,item){let user=Scanner.prefs$1(c).getString$2("userId","");
{try{if($S.equals$1(item.optString$1("from"),"added")){let a=Scanner.list$2(Scanner.log$1(c),("items:"+user));
let left=new $L.JSONArray().$c();
for(let i=0;(i<a.length$0());i++){if(!$S.equals$1(a.getJSONObject$1(i).getString$1("k"),item.getString$1("k"))){left.put$1(a.getJSONObject$1(i));
}}Scanner.log$1(c).edit$0().putString$2(("items:"+user),left.toString$0()).apply$0();
}
else {Scanner.log$1(c).edit$0().putString$2(("gone:"+user),Scanner.json$2(Scanner.log$1(c),("gone:"+user)).put$2(item.getString$1("k"),1).toString$0()).apply$0();
}}
catch($e20){$e20=$J.ex($e20);if($e20 instanceof $L.JSONException){let ignored=$e20;{}
}else throw $e20;}
}
}
static language$1(p){Lang._pt=(p.getInt$2("language",($S.equals$1("pt",$L.Locale.getDefault$0().getLanguage$0())?1:0))===1);
}
static become$3(p,id,name$){p.edit$0().putString$2("userId",id).putString$2("name",name$).remove$1("player").remove$1("alerted").remove$1("looked").remove$1("list").remove$1("snipes").remove$1("reads").remove$1("snipesAt").remove$1("factories").remove$1("factoriesAt").remove$1("own").remove$1("holds").remove$1("watched").remove$1("toldFull").remove$1("worn").remove$1("wornAt").remove$1("pools").putBoolean$2("pastWanted",true).apply$0();
}
static league$1(c){let o=Scanner.json$2(Scanner.log$1(c),("league:"+Scanner.prefs$1(c).getString$2("userId","")));
return ((o.optLong$1("week")===Core.weekStart$1($L.System.currentTimeMillis$0()))?o:new $L.JSONObject().$c());
}
static saveLeague$2(c,o){Scanner.log$1(c).edit$0().putString$2(("league:"+Scanner.prefs$1(c).getString$2("userId","")),o.put$2("week",Core.weekStart$1($L.System.currentTimeMillis$0())).toString$0()).apply$0();
}
static leagueNames$2(c,names){{try{let o=Scanner.league$1(c);
let keep=new $L.JSONArray().$c();
let ask=new $L.JSONArray().$c();
let was=o.optJSONArray$1("rivals");
for(let n of names){let known=false;
for(let i=0;(((was!==null)&&(i<was.length$0()))&&!known);i++){if($S.equalsIgnoreCase$1(was.getJSONObject$1(i).getString$1("name"),n)){keep.put$1(was.getJSONObject$1(i));
known=true;
}
}if(!known){ask.put$1(n);
}}
o.remove$1("lost");
Scanner.saveLeague$2(c,o.put$2("rivals",keep).put$2("ask",ask));
}
catch($e21){$e21=$J.ex($e21);if($e21 instanceof $L.JSONException){let ignored=$e21;{}
}else throw $e21;}
}
}
static group$3(c,me,now){let out=new $L.ArrayList().$c();
let o=Scanner.league$1(c);
let data=o.optJSONObject$1("data");
let rivals=o.optJSONArray$1("rivals");
let m=new Core$Rival().$c$0();
m._me=true;
m._id=me._id;
m._name=me._name;
m._p=me;
m._week=me._week;
m._at=me._at;
let mine=((data===null)?null:data.optJSONObject$1(me._id));
m._pace=Core.pace$4(((mine===null)?null:mine.optJSONArray$1("r")),m._week,now,me._created);
out.add$1(m);
for(let i=0;((rivals!==null)&&(i<rivals.length$0()));i++){let one=rivals.optJSONObject$1(i);
let d=((data===null)?null:data.optJSONObject$1(one.optString$1("id")));
if(((d===null)||$S.equals$1(one.optString$1("id"),me._id))){continue;
}let r=new Core$Rival().$c$0();
r._id=one.optString$1("id");
r._name=one.optString$1("name");
r._week=d.optDouble$2("week",0);
r._at=d.optLong$1("at");
r._p=((d.optJSONObject$1("p")===null)?null:Core$Player.load$1(d.optJSONObject$1("p").toString$0()));
r._gear=d.optJSONObject$1("gear");
r._pace=Core.pace$4(d.optJSONArray$1("r"),r._week,now,((r._p===null)?0:r._p._created));
out.add$1(r);
}
Core.rank$1(out);
return out;
}
static leagueAlerts$2(c,now){let p=Scanner.prefs$1(c);
let me=Scanner.player$1(p);
if((((me===null)||!p.getBoolean$2("league",true))||Scanner.quiet$2(p,now))){return;
}let group=Scanner.group$3(c,me,now);
if((group.size$0()<2)){return;
}let end=(Core.weekStart$1(now)+(7*86400000));
let place=Core.place$1(group);
let mine=null;
for(let r of group){if(r._me){mine=r;
}}{let o=Scanner.league$1(c);
let told=((o.optJSONObject$1("told")===null)?new $L.JSONObject().$c():o.getJSONObject$1("told"));
let before=told.optInt$2("place",0);
let size=told.optInt$2("size",0);
if(((((before>0)&&(size===group.size$0()))&&(place>before))&&(before<=8))){Scanner.show$8(c,"closing",31,(("You dropped to place "+place)+" in the league"),((((("To be "+before)+(((before===1)?"st":((before===2)?"nd":((before===3)?"rd":"th")))))+" again: ")+me.needText$1(Core.forPlace$5(group,before,0,now,end)))+"."),Scanner.healthText$2(me,now),null,(Math.imul(12,60)*60000));
}else if(((place<=8)&&(mine._week>0))){for(let r of group){if(((r._me||told.has$1(r._id))||(Core.threat$4(mine,r,now,end)!==3))){continue;
}told.put$2(r._id,1);
Scanner.show$8(c,"closing",32,(r._name+" may pass you in the league"),(("At both paces, "+Scanner.day$1(Core.meet$4(mine,r,now,end)))+"."),(((("They are "+Core.need$1($L.Math.round$1((mine._week-r._week))))+" damage behind your place ")+place)+"."),null,(Math.imul(12,60)*60000));
break;
}
}Scanner.saveLeague$2(c,o.put$2("told",told.put$2("place",place).put$2("size",group.size$0())));
}
}
static day$1(t){return ((new $L.SimpleDateFormat().$c("EEEE",Lang.locale$0()).format$1(new $L.Date().$c(t))+" at about ")+Scanner.time$1(t));
}
static key$1(pool){return (pool._whole?("b"+pool._battle._id):("r"+pool._battle._roundId));
}
static async seen$5(c,pool,user,depth,own){let p=Scanner.prefs$1(c);
for(let e of pool._ranking){if($S.equals$1(e._user,user)){try{(await own.damage$1(pool._battle._id));
}
catch($e22){$e22=$J.ex($e22);if($e22 instanceof $L.IOException){let ignored=$e22;{}
}else throw $e22;}
break;
}
}let k=Scanner.key$1(pool);
let code=Core.held$2(pool._ranking,user);
let now=$L.System.currentTimeMillis$0();
let closes=pool.closesAt$0();
{let all=Scanner.json$2(p,"holds");
let old=all.optJSONObject$1(k);
let gone=((old!==null)&&old.optBoolean$1("gone"));
let before=(((old===null)||gone)?0:Core.rarity$1(old.optString$1("i")));
let held=Core.rarity$1(code);
if((gone&&(held===0))){if((depth>Core.rarity$1(old.optString$1("i")))){return;
}old.put$2("back",Scanner.back$3(pool,user,Core.rarity$1(old.optString$1("i")))).put$2("at",now);
p.edit$0().putString$2("holds",all.toString$0()).apply$0();
return;
}
if(((held===0)&&(before===0))){return;
}if(((held<before)&&(depth>before))){return;
}let me=Scanner.player$1(p);
if((me!==null)){me=Scanner.field$2(p,me).at$1(pool._battle.link$0());
}if((held>0)){let g=((depth<=held)?Core.guard$6(pool._ranking,user,now,closes,((me===null)?0:(3*me.perHit$0())),(gone?null:old)):((before===held)?new $L.JSONObject().$c(old.toString$0()):new $L.JSONObject().$c()));
for(let e of pool._ranking){if($S.equals$1(e._user,user)){g.put$2("mine",e._value);
}}g.put$2("i",code).put$2("at",now).put$2("w",pool._whole).put$2("t",((pool._battle._attacker+" vs ")+pool._battle._defender)).put$2("l",pool._battle.link$0());
let told=(((before===held)&&old.optBoolean$1("told"))&&(g.optInt$1("risk")!==1));
let there=(told&&Scanner.visible$2(c,$S.hashCode$0((("slip"+k)))));
if((((((g.optInt$1("risk")===3)&&((((!told&&(held>=before))&&!Scanner.quiet$2(p,now))||there)))&&(me!==null))&&p.getBoolean$2("slip",true))&&(closes>now))){told=true;
Scanner.post$9(c,"closing",$S.hashCode$0((("slip"+k))),(((("Your "+Core._RARITY[held])+" ")+Core.itemName$1(code))+" is in danger"),(("At this pace you lose it at about "+Scanner.time$1(g.optLong$1("lost")))+"."),(((((((((pool._battle._attacker+" vs ")+pool._battle._defender)+((pool._whole?", whole battle":", this round")))+", closes ")+Scanner.time$1(closes))+" at the earliest\n")+Scanner.safer$2(g,me))+"\n")+Scanner.healthText$2(me,closes)),pool._battle.link$0(),$L.Math.max$2(60000,((closes-now)+(5*60000))),there);
}
if((held<before)){g.put$2("was",old.optString$1("i")).put$2("wasAt",now);
}else if(((!gone&&(old!==null))&&(held<Core.rarity$1(old.optString$1("was"))))){g.put$2("was",old.optString$1("was")).put$2("wasAt",old.optLong$1("wasAt"));
}else {g.remove$1("was");
g.remove$1("wasAt");
}
all.put$2(k,g.put$2("told",told));
Scanner.expect$6(c,user,pool._battle._id,k,code,g.optInt$1("risk"));
}
else {all.put$2(k,new $L.JSONObject().$c().put$2("gone",true).put$2("mine",old.optDouble$2("mine",0)).put$2("i",old.optString$1("i")).put$2("at",now).put$2("lostAt",now).put$2("back",Scanner.back$3(pool,user,before)).put$2("w",pool._whole).put$2("t",((pool._battle._attacker+" vs ")+pool._battle._defender)).put$2("l",pool._battle.link$0()));
Scanner.expect$6(c,user,pool._battle._id,k,null,0);
}
p.edit$0().putString$2("holds",all.toString$0()).apply$0();
if((((((held>=before)||(me===null))||!p.getBoolean$2("slip",true))||(closes<now))||Scanner.quiet$2(p,now))){return;
}let back=null;
for(let z of Core.prizes$5(pool._ranking,user,before,9223372036854775807,pool._whole)){if(((back===null)||(z._extra<back._extra))){back=z;
}}let lost=((Core._RARITY[before]+" ")+Core.itemName$1(old.optString$1("i")));
Scanner.show$8(c,"closing",$S.hashCode$0((("slip"+k))),("You lost the "+lost),((back===null)?"No prize that good is left in reach.":(((back.label$0()+" again: ")+me.needText$1(back._extra))+".")),(((((((pool._battle._attacker+" vs ")+pool._battle._defender)+((pool._whole?", whole battle":", this round")))+", closes ")+Scanner.time$1(closes))+" at the earliest\n")+Scanner.healthText$2(me,closes)),pool._battle.link$0(),$L.Math.max$2(60000,((closes-now)+(5*60000))));
}
}
static back$3(pool,user,rarity){let least=0;
for(let z of Core.prizes$5(pool._ranking,user,rarity,9223372036854775807,pool._whole)){if(((z._extra>0)&&(((least===0)||(z._extra<least))))){least=z._extra;
}}return least;
}
static prizes$1(p){try{return Core.withLost$3(Scanner.list$2(p,"snipes"),Scanner.json$2(p,"holds"),Scanner.list$2(p,"pools"));
}
catch($e23){$e23=$J.ex($e23);if($e23 instanceof $L.JSONException){let e=$e23;{return new $L.JSONArray().$c();
}
}else throw $e23;}
}
static safer$2(g,me){let n=g.optInt$1("upN");
return ((n===0)?"You are first.":(((me.needText$1(g.optLong$1("up"))+" would move you up ")+n)+(((n===1)?" place.":" places."))));
}
static async watch$6(c,core,battles,user,now,until){let p=Scanner.prefs$1(c);
let next=9223372036854775807;
let fought=Scanner.fought$1(p);
let fresh=((fought>=0)&&($J.toLong(fought)!==p.getLong$2("watched",(-1))));
let own=Scanner.own$3(c,core,user);
let holds=Scanner.json$2(p,"holds");
let kept=new $L.JSONObject().$c();
let all=true;
let field=Scanner.field$2(p,Scanner.player$1(p));
for(let pool of Core.pools$2(battles,0)){let k=Scanner.key$1(pool);
let h=holds.optJSONObject$1(k);
let left=(pool.closesAt$0()-now);
if((h!==null)){kept.put$2(k,h);
}let bare=(((h!==null)&&!h.has$1("cush"))&&!h.optBoolean$1("gone"));
if(((left>(60*60000))&&!bare)){if((h!==null)){next=$L.Math.min$2(next,(pool.closesAt$0()-(60*60000)));
}continue;
}
let look=(bare||((h!==null)&&((now-h.optLong$1("at"))>=(Core.watchEvery$1(left)-20000))));
if(($L.System.currentTimeMillis$0()>until)){all=false;
if((h!==null)){next=$L.Math.min$2(next,(now+60000));
}continue;
}
if(((h===null)&&fresh)){look=((await own.damage$1(pool._battle._id))>0);
}if(look){let depth=((h===null)?2:Core.rarity$1(h.optString$1("i")));
pool._ranking=(await Scanner.list$8(core,p,pool._battle,pool._whole,user,depth,own,field));
(await Scanner.seen$5(c,pool,user,depth,own));
pool._ranking=null;
}
if(((h!==null)||look)){next=$L.Math.min$2(next,(now+Core.watchEvery$1(left)));
}}
{let o=Scanner.json$2(p,"holds");
let out=new $L.JSONObject().$c();
let it=o.keys$0();
while(it.hasNext$0()){let k=it.next$0();
if((kept.has$1(k)||(o.getJSONObject$1(k).optLong$1("at")>=now))){out.put$2(k,o.get$1(k));
}}
p.edit$0().putString$2("holds",out.toString$0()).apply$0();
}
if((fresh&&all)){p.edit$0().putLong$2("watched",$J.toLong(fought)).apply$0();
}return next;
}
static async fullSoon$4(c,core,user,now){let p=Scanner.prefs$1(c);
let next=9223372036854775807;
let told=Scanner.json$2(p,"toldFull");
let quiet=Scanner.quiet$2(p,now);
let me=Scanner.player$1(p);
if((p.getBoolean$2("barsFull",true)&&(me!==null))){let title="";
let more="";
let full=true;
for(let i=0;(i<Core._BARS.length);i++){if((me._bars[i]===null)){continue;
}let at=me.fullAt$1(i);
if(((at-now)>(30*60000))){told.remove$1(("bar"+i));
next=$L.Math.min$2(next,((at-(30*60000))+5000));
continue;
}
if((quiet||told.has$1(("bar"+i)))){continue;
}told.put$2(("bar"+i),1);
full=!!(full&(at<=now));
title+=((($S.isEmpty$0(title)?"":" and "))+(($S.isEmpty$0(title)?Core._BARS[i][1]:$S.toLowerCase$0(Core._BARS[i][1]))));
more+=((((((($S.isEmpty$0(more)?"":"\n"))+Core._BARS[i][1])+(((at<=now)?" is full":(" fills at "+Scanner.time$1(at)))))+". After that you lose ")+Core.exact$1(me._bars[i][2]))+" an hour.");
}
if(!$S.isEmpty$0(title)){Scanner.show$8(c,"other",11,((title+(($S.contains$1(title," and ")?" are":" is")))+((full?" full":" almost full"))),$S.split$1(more,"\n")[0],more,null,(120*60000));
}}
if(p.getBoolean$2("storageFull",true)){for(let read=0;(read<2);read++){let a=Scanner.list$2(p,"factories");
let more="";
let n=0;
let mark=new $L.JSONObject().$c(told.toString$0());
for(let i=0;(i<a.length$0());i++){let f=Core$Factory.parse$2(a.getJSONObject$1(i),now);
let at=f.fullAt$0();
let k=("store"+i);
if(((at-now)>(120*60000))){mark.remove$1(k);
if((at!==9223372036854775807)){next=$L.Math.min$2(next,((at-(120*60000))+5000));
}continue;
}
if((quiet||mark.has$1(k))){continue;
}mark.put$2(k,1);
n++;
more+=((((((((n===1)?"":"\n"))+f._name)+" (")+$S.toLowerCase$0(Core.goodName$1(f._item)))+")")+(((at<=now)?" is full and its engine has stopped":(" fills by "+Scanner.time$1(at)))));
}
if((((n>0)&&((now-p.getLong$2("factoriesAt",0))>(5*60000)))&&(read===0))){p.edit$0().putString$2("factories",(await core.factories$2(user,now)).toString$0()).putLong$2("factoriesAt",now).apply$0();
continue;
}
told=mark;
if((n>0)){Scanner.show$8(c,"other",12,((n===1)?"A factory's storage is nearly full":(n+" factories are nearly full")),$S.split$1(more,"\n")[0],more,null,(Math.imul(6,60)*60000));
}break;
}
}
p.edit$0().putString$2("toldFull",told.toString$0()).apply$0();
return next;
}
static aims$2(p,now){let rarity=p.getInt$2("filterRarity",2);
let within=p.getInt$2("filterCloses",60);
let most=p.getInt$2("filterDamage",0);
let a=Scanner.prizes$1(p);
let holds=Scanner.json$2(p,"holds");
let field=Scanner.field$2(p,Scanner.player$1(p));
let open$=new $L.ArrayList().$c();
for(let i=0;(i<a.length$0());i++){let o=a.optJSONObject$1(i);
let left=(o.optLong$1("c")-now);
if(((((left<=0)||((within>0)&&(left>(within*60000))))||!Core.open$2(o,holds))||(o.optLong$1("d")>Scanner.reach$3(p,field,o.optString$1("l"))))){continue;
}if(((Core.rarity$1(o.optString$1("i"))>=rarity)&&(((most===0)||(o.optLong$1("d")<=most))))){open$.add$1(o);
}}
return Scanner.aims$3(p,open$,holds);
}
static aims$3(p,open$,holds){let aims=new $L.ArrayList().$c();
let bonuses=new Bonus$Field().$c$3(null,Scanner.json$2(p,"bonus"),Scanner.unitBonus$1(p));
for(let o of open$){let a=new Core$Aim().$c$0();
a._battle=o.optString$1("l");
a._whole=o.optBoolean$1("w");
a._damage=o.optLong$1("d");
a._closes=o.optLong$1("c");
a._row=o;
a._worth=Scanner.gain$3(p,o,holds);
a._bonus=bonuses.best$1(a._battle);
aims.add$1(a);
}
return aims;
}
static gain$3(p,row,holds){let have=Core.heldBeside$2(row,holds);
return (Scanner.worth$2(p,row.optString$1("i"))-(($S.isEmpty$0(have)?0:Scanner.worth$2(p,have))));
}
static bounties$3(p,me,now){return Bounty.offers$8(Scanner.list$2(p,"list"),me,Scanner.json$2(p,"bonus"),Scanner.unitBonus$1(p),Scanner.friends$1(p),Bounty.cases$3(me,Scanner.price$2(p,"case1"),Scanner.price$2(p,"case2")),Scanner.hitCost$2(p,me),now);
}
static bountyAlerts$4(c,p,me,now){if(((me===null)||(Scanner.json$2(p,"goods").length$0()===0))){return;
}let told=Scanner.json$2(p,"bountyTold");
for(let o of Scanner.bounties$3(p,me,now)){let k=(o._battle+((o._attacks?"a":"d")));
if((!o.worth$0()||told.has$1(k))){continue;
}told.put$2(k,now);
Scanner.show$8(c,"other",$S.hashCode$0((("bounty"+k))),("Bounty for "+o._side),(((Scanner.number$1(o._rate)+" for 1,000 damage, ")+$L.Math.round$1(o._pool))+" coins left."),(((((("Your "+o._now)+" hits would bring about ")+$L.Math.round$1(o.take$0()))+" coins from it. ")+o._title)+"."),o._link,(60*60000));
}
let it=told.keys$0();
while(it.hasNext$0()){if(((now-told.optLong$1(it.next$0()))>(Math.imul(24,60)*60000))){it.remove$0();
}}p.edit$0().putString$2("bountyTold",told.toString$0()).apply$0();
}
static keepPrices$3(p,prices,now){let all=Scanner.json$2(p,"trend");
let items=Scanner.json$2(p,"recipes");
let it=(((items.length$0()>0)?items:prices)).keys$0();
while(it.hasNext$0()){let k=it.next$0();
let v=prices.optDouble$2(k,0);
if((v>0)){all.put$2(k,Core.history$3(all.optJSONArray$1(k),v,now));
}}
p.edit$0().putString$2("goods",prices.toString$0()).putLong$2("goodsAt",now).putString$2("trend",all.toString$0()).apply$0();
}
static watchesPrices$1(p){return (p.getBoolean$2("flip",true)||(Scanner.list$2(p,"priceAlerts").length$0()>0));
}
static priceAlerts$2(c,now){let p=Scanner.prefs$1(c);
if(Scanner.quiet$2(p,now)){return;
}let prices=Scanner.json$2(p,"goods");
{let a=Scanner.list$2(p,"priceAlerts");
for(let i=0;(i<a.length$0());i++){let o=a.getJSONObject$1(i);
let code=o.getString$1("i");
let v=prices.optDouble$2(code,0);
if(Core.rings$2(o,v)){Scanner.show$8(c,"other",$S.hashCode$0(((("price"+code)+o.getBoolean$1("up")))),((Core.goodName$1(code)+" is at ")+$L.String.format$3($L.Locale.ENGLISH,"%.4f",[v])),((("You asked to know when it goes "+((o.getBoolean$1("up")?"above ":"below ")))+Scanner.number$1(o.getDouble$1("v")))+"."),(("Read at "+Scanner.time$1(p.getLong$2("goodsAt",now)))+"."),null,(Math.imul(12,60)*60000));
}}
p.edit$0().putString$2("priceAlerts",a.toString$0()).apply$0();
}
if(!p.getBoolean$2("flip",true)){return;
}let made=new $L.HashSet().$c();
let f=Scanner.list$2(p,"factories");
for(let i=0;(i<f.length$0());i++){made.add$1(f.getJSONObject$1(i).optString$1("itemCode"));
}let was=Scanner.json$2(p,"sides");
for(let g of Core.goods$2(Scanner.json$2(p,"recipes"),prices)){if(((g._raw||(g._from===null))||(!made.contains$1(g._from)&&!made.contains$1(g._code)))){continue;
}let before=was.optInt$1(g._code);
let side=Core.side$2(g.ratio$0(),before);
was.put$2(g._code,side);
if(((before===0)||(side===before))){continue;
}let a=Core.goodName$1(g._code);
let b=$S.toLowerCase$0(Core.goodName$1(g._from));
Scanner.show$8(c,"other",$S.hashCode$0((("side"+g._code))),((side>0)?((a+" now beats ")+b):((Core.goodName$1(g._from)+" now beats ")+$S.toLowerCase$0(a))),(((((((("Per work: "+$S.toLowerCase$0(a))+" ")+$L.String.format$3($L.Locale.ENGLISH,"%.4f",[g.perWork$0()]))+", ")+b)+" ")+$L.String.format$3($L.Locale.ENGLISH,"%.4f",[g._rawRate]))+"."),(((("Changing a factory costs "+5)+" concrete, about ")+$L.String.format$3($L.Locale.ENGLISH,"%.0f",[(5*prices.optDouble$2("concrete",0))]))+" coins."),null,(Math.imul(12,60)*60000));
}
p.edit$0().putString$2("sides",was.toString$0()).apply$0();
}
static number$1(v){return new $L.DecimalFormat().$c("0.####",new $L.DecimalFormatSymbols().$c($L.Locale.ENGLISH)).format$1(v);
}
static async run$1(c){let wl=(c.getSystemService$1("power")).newWakeLock$2(1,"lootalerts:scan");
wl.acquire$1(90000);
try{Scanner.useKey$1(Scanner.prefs$1(c));
(await Scanner.scan$4(c,new Core().$c$1(Core.remember$1(Core._NET)),null,$L.System.currentTimeMillis$0()));
$L.Widget.update$1(c);
}
finally{if(wl.isHeld$0()){wl.release$0();
}}
}
static any$1(c){let p=Scanner.prefs$1(c);
return ((((((Scanner.on$1(c)||p.getBoolean$2("slip",true))||(p.getBoolean$2("league",true)&&(Scanner.league$1(c).optJSONArray$1("rivals")!==null)))||p.getBoolean$2("barsFull",true))||p.getBoolean$2("storageFull",true))||p.getBoolean$2("bounty",true))||Scanner.watchesPrices$1(p));
}
static async scan$4(c,core,battles,now){{const $o24=Scanner._LOCK,$k24=await $J.enter($o24);try{(await Scanner.scanNow$4(c,core,battles,now));
}
finally{$J.exit($o24,$k24);}}
}
static async scanNow$4(c,core,battles,now){let p=Scanner.prefs$1(c);
let user=p.getString$2("userId",null);
if((user===null)){p.edit$0().putString$2("status","Enter your name in the game to start.").apply$0();
return;
}
let started=$L.System.currentTimeMillis$0();
let lead=(p.getInt$2("lead",20)*60000);
let next=(now+1800000);
let status$;
if(Scanner.any$1(c)){Scanner.schedule$2(c,(now+(5*60000)));
}try{let me=Scanner.player$1(p);
if(((((me===null)||!$S.equals$1(user,me._id))||$S.isEmpty$0(me._country))||((now-me._at)>60000))){try{me=(await Scanner.refreshPlayer$4(c,core,user,now));
}
catch($e25){$e25=$J.ex($e25);if($e25 instanceof $L.Exception){let e=$e25;{if(((me===null)||!$S.equals$1(user,me._id))){throw e;
}}
}else throw $e25;}
}if((battles===null)){battles=(await core.battles$2((await Scanner.countries$3(c,core,now)),now));
Scanner.saveBattles$3(p,battles,now);
}
let own=Scanner.own$3(c,core,user);
let alerted=Scanner.json$2(p,"alerted");
let looked=Scanner.json$2(p,"looked");
let minRarity=p.getInt$2("rarity",2);
Scanner.addBonuses$3(p,battles,me);
let field=Scanner.field$2(p,me);
let quiet=Scanner.quiet$2(p,now);
let found=0;
let failed=0;
let changed=($L.Math.abs$1((me.perHit$0()-p.getFloat$2("toldHit",0)))>1);
for(let b of battles){if(!Scanner.on$1(c)){break;
}let here=field.at$1(b.link$0());
let max=$J.toLong($L.Math.ceil$1((Scanner.few$1(p)*here.perHit$0())));
if((alerted.has$1(b._roundId)&&Scanner.visible$2(c,$S.hashCode$0(b._roundId)))){next=$L.Math.min$2(next,(now+300000));
if((((changed||Core.lookAgain$2(looked.optLong$1(b._roundId),now)))&&(($L.System.currentTimeMillis$0()-started)<30000))){try{let round=(await Scanner.list$8(core,p,b,false,user,minRarity,own,field));
let whole=(b._battleMayEnd?(await Scanner.list$8(core,p,b,true,user,minRarity,own,field)):null);
let now2=Core.stillOpen$5(round,whole,user,minRarity,max);
if(now2.isEmpty$0()){Scanner.manager$1(c).cancel$1($S.hashCode$0(b._roundId));
}else {Scanner.notifyBattle$5(c,b,now2,here,true);
}looked.put$2(b._roundId,now);
}
catch($e26){$e26=$J.ex($e26);if($e26 instanceof $L.Exception){let e=$e26;{failed++;
}
}else throw $e26;}
}}
let due=((b._closesAt-now)<=lead);
let prizes=null;
let open$=((due&&!quiet)&&!alerted.has$1(b._roundId));
let alert=(open$&&Core.lookAgain$2(looked.optLong$1(b._roundId),now));
if(open$){next=$L.Math.min$2(next,(now+300000));
}if((alert&&(($L.System.currentTimeMillis$0()-started)<30000))){try{prizes=Core.prizes$5((await Scanner.list$8(core,p,b,false,user,minRarity,own,field)),user,minRarity,max,false);
if(b._battleMayEnd){prizes.addAll$1(Core.prizes$5((await Scanner.list$8(core,p,b,true,user,minRarity,own,field)),user,minRarity,max,true));
}}
catch($e27){$e27=$J.ex($e27);if($e27 instanceof $L.Exception){let e=$e27;{failed++;
next=$L.Math.min$2(next,(now+(3*60000)));
}
}else throw $e27;}
}
else if(alert){next=$L.Math.min$2(next,(now+(2*60000)));
}if((prizes!==null)){if(!prizes.isEmpty$0()){Scanner.notifyBattle$5(c,b,prizes,here,false);
found++;
alerted.put$2(b._roundId,now);
}
looked.put$2(b._roundId,now);
}
if(!due){next=$L.Math.min$2(next,(b._closesAt-lead));
}}
let it=alerted.keys$0();
while(it.hasNext$0()){if(((now-alerted.optLong$1(it.next$0()))>(Math.imul(24,60)*60000))){it.remove$0();
}}it=looked.keys$0();
while(it.hasNext$0()){if(((now-looked.optLong$1(it.next$0()))>(60*60000))){it.remove$0();
}}p.edit$0().putFloat$2("toldHit",me.perHit$0()).putString$2("alerted",alerted.toString$0()).putString$2("looked",looked.toString$0()).apply$0();
if(p.getBoolean$2("slip",true)){try{next=$L.Math.min$2(next,(await Scanner.watch$6(c,core,battles,user,now,(started+45000))));
}
catch($e28){$e28=$J.ex($e28);if($e28 instanceof $L.Exception){let e=$e28;{failed++;
next=$L.Math.min$2(next,(now+(3*60000)));
}
}else throw $e28;}
}try{next=$L.Math.min$2(next,(await Scanner.fullSoon$4(c,core,user,now)));
}
catch($e29){$e29=$J.ex($e29);if($e29 instanceof $L.Exception){let e=$e29;{failed++;
}
}else throw $e29;}
if((p.getBoolean$2("bounty",true)&&!quiet)){try{Scanner.bountyAlerts$4(c,p,me,now);
}
catch($e30){$e30=$J.ex($e30);if($e30 instanceof $L.Exception){let e=$e30;{failed++;
}
}else throw $e30;}
}if(Scanner.watchesPrices$1(p)){try{if(((now-p.getLong$2("goodsAt",0))>(15*60000))){Scanner.keepPrices$3(p,(await core.prices$0()),now);
}Scanner.priceAlerts$2(c,now);
}
catch($e31){$e31=$J.ex($e31);if($e31 instanceof $L.Exception){let e=$e31;{failed++;
}
}else throw $e31;}
}status$=((((battles.size$0()+" battles checked at ")+Scanner.time$1(now))+(((failed>0)?((". "+failed)+" could not be read, retrying soon"):"")))+(((found>0)?((". "+found)+(((found===1)?" alert sent":" alerts sent"))):"")));
}
catch($e32){$e32=$J.ex($e32);if($e32 instanceof $L.Exception){let e=$e32;{next=(now+(5*60000));
status$=((("Check failed at "+Scanner.time$1(now))+": ")+(((e.getMessage$0()===null)?"no connection":e.getMessage$0())));
}
}else throw $e32;}
p.edit$0().putString$2("status",status$).apply$0();
if(Scanner.any$1(c)){Scanner.schedule$2(c,$L.Math.max$2(next,($L.System.currentTimeMillis$0()+60000)));
}}
static growth$1(c){return c.getSharedPreferences$2("growth",0);
}
static history$1(c){try{return new $L.JSONArray().$c(Scanner.growth$1(c).getString$2(Scanner.prefs$1(c).getString$2("userId",""),"[]"));
}
catch($e33){$e33=$J.ex($e33);if($e33 instanceof $L.JSONException){let e=$e33;{return new $L.JSONArray().$c();
}
}else throw $e33;}
}
static player$1(p){return Core$Player.load$1(p.getString$2("player",""));
}
static async refreshPlayer$4(c,core,id,now){let me=(await core.player$2(id,now));
let p=Scanner.prefs$1(c);
p.edit$0().putString$2("player",me.save$0().toString$0()).apply$0();
if((me._grown[0]>0)){{let g=Scanner.growth$1(c);
g.edit$0().putString$2(id,Core.addReading$3(new $L.JSONArray().$c(g.getString$2(id,"[]")),now,me._grown).toString$0()).apply$0();
}
}return me;
}
static async countries$3(c,core,now){let p=Scanner.prefs$1(c);
let m=new $L.HashMap().$c();
let saved=p.getString$2("countries",null);
if(((saved!==null)&&((now-p.getLong$2("countriesAt",0))<(((7*24)*60)*60000)))){let o=new $L.JSONObject().$c(saved);
let it=o.keys$0();
while(it.hasNext$0()){let k=it.next$0();
m.put$2(k,o.getString$1(k));
}
return m;
}
m=Core.names$1$JSONArray((await core.lands$0()));
if(!m.isEmpty$0()){p.edit$0().putString$2("countries",new $L.JSONObject().$c(m).toString$0()).putLong$2("countriesAt",now).apply$0();
}return m;
}
static quiet$2(p,now){let q=p.getInt$2("quiet",0);
if((q===0)){return false;
}let cal=$L.Calendar.getInstance$0();
cal.setTimeInMillis$1(now);
let h=cal.get$1(11);
let from=[0,23,0,1][q];
return ((((((h-from)+24))%24))<8);
}
static describe$2(prizes,me){if(prizes.isEmpty$0()){return "No better prize within your hit limit";
}let s=new $L.StringBuilder().$c();
for(let x of prizes){if((s.length$0()>0)){s.append$1(String.fromCharCode(10));
}s.append$1(x.label$0()).append$1(": ").append$1(me.needText$1(x._extra));
if(x._wholeBattle){s.append$1(", if the battle ends");
}}
return s.toString$0();
}
static time$1(t){return $L.DateFormat.getTimeInstance$1(3).format$1(new $L.Date().$c(t));
}
static channel$1(c){try{let k=$L.Class.forName$1("android.app.NotificationChannel");
let ch=k.getConstructor$1([$L.String,$L.CharSequence,$L.int]).newInstance$1(["closing",Lang.tr$1("Battles and prizes"),4]);
k.getMethod$2("enableVibration",[$L.boolean]).invoke$2(ch,[true]);
let add=$L.NotificationManager.getMethod$2("createNotificationChannel",[k]);
add.invoke$2(Scanner.manager$1(c),[ch]);
add.invoke$2(Scanner.manager$1(c),[k.getConstructor$1([$L.String,$L.CharSequence,$L.int]).newInstance$1(["other",Lang.tr$1("Bars, storage and prices"),3])]);
}
catch($e34){$e34=$J.ex($e34);if($e34 instanceof $L.Exception){let e=$e34;{throw new $L.IllegalStateException().$c(e);
}
}else throw $e34;}
}
static manager$1(c){return c.getSystemService$1("notification");
}
static builder$2(c,channel){try{return $L.Notification$Builder.getConstructor$1([$L.Context,$L.String]).newInstance$1([c,channel]);
}
catch($e35){$e35=$J.ex($e35);if($e35 instanceof $L.Exception){let e=$e35;{throw new $L.IllegalStateException().$c(e);
}
}else throw $e35;}
}
static notifyBattle$5(c,b,prizes,me,quiet){let first=prizes.get$1(0);
let mins=$L.Math.max$2(1,$J.div(((b._closesAt-$L.System.currentTimeMillis$0())),60000));
Scanner.post$9(c,"closing",$S.hashCode$0(b._roundId),((first.label$0()+": ")+me.needText$1(first._extra)),(((((((b._attacker+" vs ")+b._defender)+", closes in about ")+mins)+" min (")+Scanner.time$1(b._closesAt))+")"),((Scanner.describe$2(prizes,me)+"\n")+Scanner.healthText$2(me,b._closesAt)),b.link$0(),$L.Math.max$2(60000,((b._closesAt-$L.System.currentTimeMillis$0())+(10*60000))),quiet);
}
static healthText$2(me,closesAt){let n=me.hitsAt$1(closesAt);
return ((n<1)?"You won't have the health for a hit by then without food.":((((("You'll have health for about "+n)+(((n===1)?" hit":" hits")))+" by then, roughly ")+Core.need$1($L.Math.round$1(me.damageAt$1(closesAt))))+" damage."));
}
static show$8(c,channel,id,title,text,more,link,ttl){Scanner.post$9(c,channel,id,title,text,more,link,ttl,false);
}
static visible$2(c,id){try{for(let n of Scanner.manager$1(c).getActiveNotifications$0()){if((n.getId$0()===id)){return true;
}}}
catch($e36){$e36=$J.ex($e36);if($e36 instanceof $L.RuntimeException){let ignored=$e36;{}
}else throw $e36;}
return false;
}
static post$9(c,channel,id,title,text,more,link,ttl,quiet){Scanner.language$1(Scanner.prefs$1(c));
title=Lang.tr$1(title);
text=Lang.tr$1(text);
more=Lang.tr$1(more);
Scanner.channel$1(c);
let open$=(((link===null)?new $L.Intent().$c(c,MainActivity):new $L.Intent().$c("android.intent.action.VIEW",$L.Uri.parse$1(link)))).addFlags$1(268435456);
let pi=$L.PendingIntent.getActivity$4(c,id,open$,(134217728|67108864));
let n=Scanner.builder$2(c,channel).setSmallIcon$1(2130837506).setColor$1((-1001909)).setContentTitle$1(title).setContentText$1(text).setStyle$1(new $L.Notification$BigTextStyle().$c().bigText$1(((text+"\n")+more))).setContentIntent$1(pi).setAutoCancel$1(true).setOnlyAlertOnce$1(quiet).setCategory$1("reminder");
try{$L.Notification$Builder.getMethod$2("setTimeoutAfter",[$L.long]).invoke$2(n,[ttl]);
}
catch($e37){$e37=$J.ex($e37);if($e37 instanceof $L.Exception){let ignored=$e37;{}
}else throw $e37;}
Scanner.manager$1(c).notify$2(id,n.build$0());
}
static alarm$1(c){return $L.PendingIntent.getBroadcast$4(c,1,new $L.Intent().$c(c,$L.AlarmReceiver),(134217728|67108864));
}
static schedule$2(c,at){Scanner.prefs$1(c).edit$0().putLong$2("next",at).apply$0();
let am=c.getSystemService$1("alarm");
try{am.setExactAndAllowWhileIdle$3(0,at,Scanner.alarm$1(c));
}
catch($e38){$e38=$J.ex($e38);if($e38 instanceof $L.SecurityException){let e=$e38;{am.setAndAllowWhileIdle$3(0,at,Scanner.alarm$1(c));
}
}else throw $e38;}
}
static start$1(c){Scanner.backup$1(c);
Scanner.schedule$2(c,($L.System.currentTimeMillis$0()+5000));
}
static backup$1(c){let js=c.getSystemService$1("jobscheduler");
js.schedule$1(new $L.JobInfo$Builder().$c(1,new $L.ComponentName().$c(c,$L.BackupJob)).setPeriodic$1((15*60000)).setPersisted$1(true).setRequiredNetworkType$1(1).build$0());
}
static stop$1(c){(c.getSystemService$1("jobscheduler")).cancel$1(1);
(c.getSystemService$1("alarm")).cancel$1(Scanner.alarm$1(c));
}
}
class Scanner$Read extends $L.Object {
constructor(){super();this._text=null;this._json=null;}
$c$2(t,j){super.$c();
this._text=t;
this._json=j;
return this;}
}
class Trainer extends $L.Object {
$c$0(){super.$c();
return this;}
static average$2(m,f){let s=0;
let n=m.days$0();
for(let d=0;(d<n);d++){s=(s+f.at$1(d));
}return (s/n);
}
static traits$1(m){let t=new $L.ArrayList().$c();
let c=m._coworkers;
let with$=(c>0);
t.add$1(new Trainer$Trait().$c$4("Talks to Machines",1,(with$?0:(Math.imul(m._engine,24)*m._price)),(with$?"Only when working alone":"Doubles the engine, alone only")));
t.add$1(new Trainer$Trait().$c$4("Quick Study",1,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){return m.percent$1(($L.Math.min$2(20,($L.Math.max$2(0,m._spec)+Math.imul(2,d)))-$L.Math.min$2(20,($L.Math.max$2(0,m._spec)+d))));
}
})().$c()),"Reaches the 20% for one good twice as fast"));
t.add$1(new Trainer$Trait().$c$4("Veteran",1,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){return (((m._here+d)>=30)?m.percent$1(20):0);
}
})().$c()),"+20% after 30 days in one factory"));
t.add$1(new Trainer$Trait().$c$4("Diamond in the Rough",1,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){return m.free$1($L.Math.min$2(4,$J.div(((m._here+d)),10)));
}
})().$c()),"+1 to one stat every 10 days in one factory, up to 4. Counted as Production"));
t.add$1(new Trainer$Trait().$c$4("Late Bloomer",1,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){return m.free$1($L.Math.max$2(0,$L.Math.min$2(6,Math.imul($J.div((((m._age+d)-40)),10),2))));
}
})().$c()),"+2 for every 10 years past 40"));
t.add$1(new Trainer$Trait().$c$4("Early Bloomer",1,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){let a=(m._age+d);
return m.free$1(((a<40)?6:((a<50)?4:((a<60)?2:0))));
}
})().$c()),"+6 until 40, then less"));
t.add$1(new Trainer$Trait().$c$4("Modest",1,(m.wage$0()*0.15),"15% less pay"));
t.add$1(new Trainer$Trait().$c$4("Stockpiler",1,0,"Only helps when storage is full"));
t.add$1(new Trainer$Trait().$c$4("Salvager",1,0,"Finds toolboxes while storage is full"));
t.add$1(new Trainer$Trait().$c$4("Lucky Charm",1,0,"+3 Luck to coworkers, not in coins"));
t.add$1(new Trainer$Trait().$c$4("Recruiter",1,0,"One free scout a day, as if Management were 5 higher. Not in coins"));
t.add$1(new Trainer$Trait().$c$4("Trainer",1,0,"Coworkers can train twice a day, not in coins"));
t.add$1(new Trainer$Trait().$c$4("Old Friends",2,(with$?m.percent$1(15):0),"Beside their friend"));
t.add$1(new Trainer$Trait().$c$4("Girl Power",2,m.percent$1(Math.imul(15,$L.Math.min$2(2,c))),"Women, for each female coworker"));
t.add$1(new Trainer$Trait().$c$4("Band of Brothers",2,m.percent$1(Math.imul(15,$L.Math.min$2(2,c))),"Men, for each male coworker"));
t.add$1(new Trainer$Trait().$c$4("Specialist",2,m.both$2(3,5),"While making their good"));
t.add$1(new Trainer$Trait().$c$4("Craftsman",3,m.free$1((m._raw?(-1):3)),"+3 on manufactured goods, -1 on raw ones"));
t.add$1(new Trainer$Trait().$c$4("Laborer",3,m.free$1((m._raw?3:(-1))),"+3 on raw goods, -1 on manufactured ones"));
t.add$1(new Trainer$Trait().$c$4("Patriot",2,m.both$2(2,10),"In their homeland"));
t.add$1(new Trainer$Trait().$c$4("Expat",2,m.free$1(2),"Working abroad"));
t.add$1(new Trainer$Trait().$c$4("Statist",2,m.happiness$1(6),"With employee tax at 20% or more"));
t.add$1(new Trainer$Trait().$c$4("Handy",2,m.percent$1(40),"While holding a tool"));
t.add$1(new Trainer$Trait().$c$4("Improviser",2,m.percent$1(25),"While holding no tool"));
t.add$1(new Trainer$Trait().$c$4("Foreman",1,(c*m.happiness$1(9)),"+9 happiness for each coworker, taken as similar workers"));
t.add$1(new Trainer$Trait().$c$4("Comic",3,(with$?(m.free$1((-1))+(c*m.happiness$1(10))):0),"-1 Production, but +10 happiness for each coworker"));
t.add$1(new Trainer$Trait().$c$4("Mentor",3,(with$?(m.free$1((-1))+(c*m.free$1(2))):0),"-1 Production, but +2 for each weaker coworker. Counted as if all are"));
t.add$1(new Trainer$Trait().$c$4("Nationalist",2,(with$?m.happiness$1(10):0),"When at least half the coworkers share their nationality"));
t.add$1(new Trainer$Trait().$c$4("Cosmopolitan",2,m.free$1($L.Math.min$2(4,Math.imul(2,c))),"+2 for each foreign nationality beside them, up to 4"));
t.add$1(new Trainer$Trait().$c$4("Loner",1,(with$?0:(m.percent$1(100)+m.happiness$1(5))),(with$?"Only when working alone":"Doubles their work, alone only")));
t.add$1(new Trainer$Trait().$c$4("Sociable",3,(with$?m.percent$1(Math.imul(25,$L.Math.min$2(2,c))):m.happiness$1((-10))),"+25% for each coworker, up to 50%. Unhappy alone"));
t.add$1(new Trainer$Trait().$c$4("Rival",3,(with$?m.free$1(3):0),"+3 while a coworker makes more, -1 at the top"));
t.add$1(new Trainer$Trait().$c$4("Prima Donna",3,(with$?m.percent$1(20):0),"While paid more than every coworker, or else 10 less happiness"));
t.add$1(new Trainer$Trait().$c$4("Sweethearts",2,(with$?m.percent$1(20):0),"Beside their sweetheart. Comes only from an office romance"));
t.add$1(new Trainer$Trait().$c$4("Jinx",4,0,"-2 Luck for coworkers, not in coins"));
t.add$1(new Trainer$Trait().$c$4("Loyal",1,0,"Half the happiness losses"));
t.add$1(new Trainer$Trait().$c$4("Anchor",3,((m._happy<30)?m.percent$1((-50)):0),"Never quits, but -50% below 30 happiness"));
t.add$1(new Trainer$Trait().$c$4("Scavenger",3,m.percent$1((-25)),"Twice the toolboxes, which are not in coins"));
t.add$1(new Trainer$Trait().$c$4("Gambler",3,m.percent$1((-15)),"+3 Luck, which is not in coins"));
t.add$1(new Trainer$Trait().$c$4("Xenophobe",4,(with$?m.both$2((-2),(-5)):0),"With a foreign coworker"));
t.add$1(new Trainer$Trait().$c$4("Bully",4,(with$?(m.free$1(2)+(c*m.happiness$1((-10)))):0),"+2, but -10 happiness for coworkers, taken as similar workers"));
t.add$1(new Trainer$Trait().$c$4("Envious",4,m.happiness$1(Math.imul((-5),$L.Math.min$2(2,c))),"For each better-paid coworker"));
t.add$1(new Trainer$Trait().$c$4("Nemesis",4,(with$?m.percent$1((-15)):0),"Beside their nemesis"));
t.add$1(new Trainer$Trait().$c$4("Misandrist",4,m.percent$1(Math.imul((-15),$L.Math.min$2(2,c))),"Women, for each male coworker"));
t.add$1(new Trainer$Trait().$c$4("Misogynist",4,m.percent$1(Math.imul((-15),$L.Math.min$2(2,c))),"Men, for each female coworker"));
t.add$1(new Trainer$Trait().$c$4("Claustrophobe",4,((m._storage>=3)?0:m.percent$1((-20))),"Until storage is level 3"));
t.add$1(new Trainer$Trait().$c$4("Creature of Habit",4,0,"-30% for 3 days after each move"));
t.add$1(new Trainer$Trait().$c$4("Burnout",4,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){let n=$L.Math.min$2(3,$J.div(((m._here+d)),20));
return m.both$2((-n),Math.imul((-3),n));
}
})().$c()),"-1 to all stats every 20 days, up to 3"));
t.add$1(new Trainer$Trait().$c$4("Worn Out",4,Trainer.average$2(m,new (class extends $L.Object {
at$1(d){return m.free$1((-$L.Math.max$2(0,$L.Math.min$2(6,Math.imul($J.div((((m._age+d)-50)),10),2)))));
}
})().$c()),"-2 for every 10 years past 50"));
t.add$1(new Trainer$Trait().$c$4("Homesick",4,m.both$2((-2),(-10)),"Working abroad"));
t.add$1(new Trainer$Trait().$c$4("Tax-shy",4,m.percent$1((-10)),"-1% for each 1% of employee tax, up to 30%. Shown for 10%"));
t.add$1(new Trainer$Trait().$c$4("Greedy",4,((-m.wage$0())*0.2),"20% more pay"));
t.add$1(new Trainer$Trait().$c$4("Climber",4,(-Trainer.average$2(m,new (class extends $L.Object {
at$1(d){return ((Trainer.POINTS_PAY$1(m)*0.02)*($J.div(((m._here+d)),7)));
}
})().$c())),"Pay rises every week"));
t.add$1(new Trainer$Trait().$c$4("Flight Risk",4,0,"Quits below 50 happiness"));
for(let it=t.iterator$0();it.hasNext$0();){let x=it.next$0();
if((!m._has.contains$1(x._name)&&(Trainer.clash$2(m._has,x._name)!==null))){it.remove$0();
}}
if(((m._crew!==null)&&!m._crew.isEmpty$0())){for(let i=0;(i<t.size$0());i++){t.set$2(i,Trainer.met$2(m,t.get$1(i)));
}}$L.Collections.sort$2(t,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2(b._worth,a._worth);
}
})().$c());
return t;
}
static met$2(m,t){let has=m._has.contains$1(t._name);
let own=t._worth;
let note=t._note;
let women=0;
let men=0;
let here=0;
let away=0;
for(let c of m._crew){if((c._sex===1)){women++;
}if((c._sex===2)){men++;
}if((c._home===1)){here++;
}if((c._home===2)){away++;
}}
let n=m._crew.size$0();
let sexes=((women+men)===n);
let homes=((m._home>0)&&((here+away)===n));
if(Trainer._MEET.contains$1(t._name)){own=0;
}else if((sexes&&(($S.equals$1(t._name,"Girl Power")||$S.equals$1(t._name,"Misogynist"))))){own=m.percent$1(Math.imul((($S.equals$1(t._name,"Girl Power")?15:(-15))),$L.Math.min$2(2,women)));
}else if((sexes&&(($S.equals$1(t._name,"Band of Brothers")||$S.equals$1(t._name,"Misandrist"))))){own=m.percent$1(Math.imul((($S.equals$1(t._name,"Band of Brothers")?15:(-15))),$L.Math.min$2(2,men)));
}else if(((homes&&$S.equals$1(t._name,"Nationalist"))&&(((m._home===1)||(away===0))))){own=(((m._home===1)&&(Math.imul(here,2)>=n))?m.happiness$1(10):0);
}else if(((homes&&$S.equals$1(t._name,"Xenophobe"))&&(((m._home===1)||(here>0))))){own=(((m._home===2)||(away>0))?m.both$2((-2),(-5)):0);
}else if(((homes&&$S.equals$1(t._name,"Cosmopolitan"))&&((((m._home===1)&&(away<2))||((m._home===2)&&(away===0)))))){own=(((m._home===2)||(away>0))?m.free$1(2):0);
}let d=Trainer.team$5(m,0,0,(((has?"-":""))+t._name),null);
if(has){d[0]=(-d[0]);
d[1]=(-d[1]);
}
if($S.equals$1(t._name,"Foreman")){note="+9 happiness for each coworker";
}if($S.equals$1(t._name,"Bully")){note="+2, but -10 happiness for coworkers";
}if($S.equals$1(t._name,"Mentor")){note="-1 Production, but +2 for each weaker coworker";
}let x=new Trainer$Trait().$c$4(t._name,t._kind,((own+d[0])+d[1]),note);
x._crew=(($L.Math.abs$1(d[1])>0)?d[1]:0);
return x;
}
static sum$1(d){return (d[0]+d[1]);
}
static team$5(m,more,cut,trait,also){let out=$J.arr([2],0);
if(((m._crew===null)||m._crew.isEmpty$0())){return out;
}let was=new $L.ArrayList().$c();
was.add$1(m);
was.addAll$1(m._crew);
let any=((trait!==null)&&Trainer._MEET.contains$1($S.replace$2(trait,"-","")));
for(let c of was){for(let n of Trainer._MEET){any=!!(any|c._has.contains$1(n));
}}if(!any){return out;
}let now=new $L.ArrayList().$c(was);
let x=Trainer.copy$1(m);
let ask=(m._has.contains$1("Modest")?0.85:(m._has.contains$1("Greedy")?1.2:1));
x._production=(x._production+more);
if(((cut>0)&&(m.cheaper$1(cut)>0))){x._pay=(x._pay-(cut*ask));
}if((trait!==null)){let n=$S.replace$2(trait,"-","");
let k=($S.equals$1(n,"Modest")?0.85:($S.equals$1(n,"Greedy")?1.2:1));
if($S.startsWith$1(trait,"-")){x._has.remove$1(n);
x._pay=(x._pay/k);
}
else {x._has.add$1(n);
x._pay=(x._pay*k);
}
}
now.set$2(0,x);
let base=Trainer.bare$1(was);
let then=base.slice();
then[0]=(then[0]+more);
for(let i=1;(i<was.size$0());i++){if((was.get$1(i)===also)){let c=Trainer.copy$1(also);
c._production++;
now.set$2(i,c);
then[i]++;
}
}let a=Trainer.meet$2(was,base);
let b=Trainer.meet$2(now,then);
for(let i=0;(i<now.size$0());i++){let c=now.get$1(i);
let n=(b[i][0]-a[i][0]);
let h=(b[i][1]-a[i][1]);
let pc=(b[i][2]-a[i][2]);
if((((n===0)&&(h===0))&&(pc===0))){continue;
}let up=(((($L.Math.max$2(0,$L.Math.min$2(100,(c._happy+h)))-c._happy)+pc))/100);
let v=((6*c._price)*((((((c._production+c._extra)+n))*((c._bonus+up)))-(((c._production+c._extra))*c._bonus))));
out[((i===0)?0:1)]=(out[((i===0)?0:1)]+((i===0)?v:((v*$L.Math.min$2(c.days$0(),m.days$0()))/m.days$0())));
}
return out;
}
static bare$1(all){let n=all.size$0();
let y=$J.arr([n],0);
for(let i=0;(i<n);i++){y[i]=(all.get$1(i)._production+all.get$1(i)._extra);
}let out=y.slice();
for(let i=0;(i<n);i++){if(all.get$1(i)._has.contains$1("Rival")){let beaten=false;
for(let j=0;(j<n);j++){beaten=!!(beaten|((j!==i)&&(y[j]>(y[i]-3))));
}out[i]=(out[i]+((beaten&&(all.get$1(i)._extra>1))?(-3):1));
}
}let r=out.slice();
for(let i=0;(i<n);i++){let weaker=false;
for(let j=0;(j<n);j++){if((j!==i)){if(((all.get$1(j)._has.contains$1("Mentor")&&((r[j]+1)>(r[i]-2)))&&(all.get$1(i)._extra>=1))){out[i]=(out[i]-2);
}weaker=!!(weaker|((r[j]-2)<(r[i]+1)));
}
}if(((all.get$1(i)._has.contains$1("Mentor")&&weaker)&&(((all.get$1(i)._extra<0)||(all.get$1(i)._extra===1))))){out[i]++;
}if(all.get$1(i)._has.contains$1("Comic")){out[i]++;
}if(all.get$1(i)._has.contains$1("Bully")){out[i]=(out[i]-2);
}}
for(let k=0;(k<8);k++){let e=Trainer.meet$2(all,out);
let fits=true;
for(let i=0;(i<n);i++){fits=!!(fits&($L.Math.abs$1(((out[i]+e[i][0])-y[i]))<1.0E-9));
}if(fits){break;
}for(let i=0;(i<n);i++){if(($L.Math.abs$1(((out[i]+e[i][0])-y[i]))>=1.0E-9)){out[i]=(y[i]-e[i][0]);
break;
}
}}
return out;
}
static meet$2(all,base){let n=all.size$0();
let out=$J.arr([n,3],0);
let y=$J.arr([n],0);
for(let i=0;(i<n);i++){out[i][0]=(((all.get$1(i)._has.contains$1("Comic")?(-1):0))+((all.get$1(i)._has.contains$1("Bully")?2:0)));
y[i]=(base[i]+out[i][0]);
}
for(let i=0;(i<n);i++){let weaker=false;
for(let j=0;(j<n);j++){if((j!==i)){weaker=!!(weaker|(y[j]<y[i]));
if((all.get$1(j)._has.contains$1("Mentor")&&(y[j]>y[i]))){out[i][0]=(out[i][0]+2);
}}
}if((all.get$1(i)._has.contains$1("Mentor")&&weaker)){out[i][0]--;
}}
for(let i=0;(i<n);i++){y[i]=(base[i]+out[i][0]);
}for(let i=0;(i<n);i++){let c=all.get$1(i);
let paid=(c._production*c._pay);
let good=0;
let bad=0;
let beaten=false;
let top$=true;
let comic=false;
let richer=0;
for(let j=0;(j<n);j++){if((j!==i)){let o=all.get$1(j);
beaten=!!(beaten|(y[j]>y[i]));
top$=!!(top$&(paid>((o._production*o._pay)+1.0E-9)));
if(((o._production*o._pay)>(paid+1.0E-9))){richer++;
}if(o._has.contains$1("Foreman")){good=(good+9);
}if(o._has.contains$1("Bully")){bad=(bad+10);
}comic=!!(comic|o._has.contains$1("Comic"));
}
}if(c._has.contains$1("Rival")){out[i][0]=(out[i][0]+(beaten?3:(-1)));
}if(c._has.contains$1("Envious")){bad=(bad+Math.imul(5,$L.Math.min$2(2,richer)));
}if(c._has.contains$1("Prima Donna")){if(top$){out[i][2]=(out[i][2]+20);
}else {bad=(bad+10);
}}
out[i][1]=((good+((comic?10:0)))-(bad*((c._has.contains$1("Loyal")?0.5:1))));
}
return out;
}
static POINTS_PAY$1(m){return ((6*m._production)*m._price);
}
static clash$2(has,name$){for(let p of Trainer._PAIRS){if(($S.equals$1(p[0],name$)&&has.contains$1(p[1]))){return p[1];
}if(($S.equals$1(p[1],name$)&&has.contains$1(p[0]))){return p[0];
}}
return null;
}
static personal$1(n){return (($S.equals$1(n,"Old Friends")||$S.equals$1(n,"Sweethearts"))||$S.equals$1(n,"Nemesis"));
}
static odds$2(manage,luck){let o=[55,25,13,5,2];
let m=[0,1,0.6,0.3,0.1];
let l=[0,0.5,0.3,0.15,0.05];
let moved=0;
let all=0;
for(let i=1;(i<5);i++){let v=((m[i]*$L.Math.max$2(0,manage))+(l[i]*$L.Math.max$2(0,luck)));
o[i]=(o[i]+v);
moved=(moved+v);
}
o[0]=$L.Math.max$2(0,(o[0]-moved));
for(let v of o){all=(all+v);
}for(let i=0;(i<5);i++){o[i]=(o[i]/all);
}return o;
}
static man$4(e,f,g,coworkers){let m=new Trainer$Man().$c$0();
m._production=e.optDouble$2("p",4);
m._extra=e.optDouble$2("x",0);
m._bonus=(1+(e.optDouble$2("b",0)/100));
m._pay=e.optDouble$2("w",1);
m._happy=e.optDouble$2("h",50);
m._luck=e.optInt$2("l",1);
m._age=Trainer.age$2(e,$L.System.currentTimeMillis$0());
m._left=e.optInt$2("s",0);
m._coworkers=coworkers;
m._price=g.perWork$0();
m._raw=g._raw;
m._engine=f._engine;
m._storage=f._storage;
let t=e.optJSONArray$1("t");
for(let i=0;((t!==null)&&(i<t.length$0()));i++){m._has.add$1(t.optString$1(i));
}m._here=Trainer.hereNow$2(e,$L.System.currentTimeMillis$0());
m._gem=e.optInt$1("j");
m._sex=e.optInt$1("y");
m._home=e.optInt$1("z");
if(e.has$1("q")){m._spec=Trainer.specNow$2(e,$L.System.currentTimeMillis$0());
m._bonus=(m._bonus+(((m._spec-e.optInt$1("q")))/100));
}
return m;
}
static hereNow$2(e,now){return ((((((e.has$1("c")?e.optInt$1("c"):$L.Math.max$2(0,(e.optInt$1("q")-1))))+$L.Math.max$2(0,$J.div(((now-e.optLong$2("u",now))),86400000)))))|0);
}
static specNow$2(e,now){let t=e.optJSONArray$1("t");
let step=1;
for(let i=0;((t!==null)&&(i<t.length$0()));i++){if($S.equals$1(t.optString$1(i),"Quick Study")){step=2;
}}return (($L.Math.min$2(20,(e.optInt$1("q")+(step*$L.Math.max$2(0,$J.div(((now-e.optLong$2("u",now))),86400000))))))|0);
}
static clean$1(e){let o=new $L.JSONObject().$c();
let n=$S.trim$0(e.optString$1("n"));
let f=e.optString$1("f");
if((($S.isEmpty$0(n)||($S.length$0(n)>60))||($S.length$0(f)>80))){return null;
}o.put$2("n",n).put$2("f",f);
for(let k of [["p",0,60],["x",(-20),40],["b",(-90),400],["w",0,5],["h",0,200],["l",0,40],["a",15,120],["s",0,30],["m",0,40],["o",0,40],["g",0,200],["q",0,20],["c",0,400],["j",0,3],["y",0,2],["z",0,2],["k",(-60),60]]){let v=e.optDouble$2(k[0],NaN);
if(!$L.Double.isNaN$1(v)){o.put$2(k[0],$L.Math.max$2(k[1],$L.Math.min$2(k[2],v)));
}}
if((e.optLong$1("u")>0)){o.put$2("u",$L.Math.min$2(e.optLong$1("u"),$L.System.currentTimeMillis$0()));
}let a=e.optJSONArray$1("t");
let t=new $L.JSONArray().$c();
let known=new $L.HashSet().$c();
for(let x of Trainer.traits$1(new Trainer$Man().$c$0())){known.add$1(x._name);
}for(let i=0;((a!==null)&&(i<a.length$0()));i++){if((known.contains$1(a.optString$1(i))&&(t.length$0()<6))){t.put$1(a.optString$1(i));
}}return o.put$2("t",t);
}
static age$2(e,now){return (e.optInt$2("a",30)+(((e.optLong$1("u")>0)?(($L.Math.max$2(0,$J.div(((now-e.optLong$1("u"))),86400000)))|0):0)));
}
static adds$3(t,age,raw){let v=0;
for(let i=0;((t!==null)&&(i<t.length$0()));i++){let n=t.optString$1(i);
v=(v+(($S.equals$1(n,"Specialist")||$S.equals$1(n,"Rival"))?3:($S.equals$1(n,"Laborer")?((raw?3:(-1))):($S.equals$1(n,"Craftsman")?((raw?(-1):3)):((($S.equals$1(n,"Patriot")||$S.equals$1(n,"Expat"))||$S.equals$1(n,"Bully"))?2:($S.equals$1(n,"Homesick")?(-2):(($S.equals$1(n,"Comic")||$S.equals$1(n,"Mentor"))?(-1):($S.equals$1(n,"Cosmopolitan")?4:($S.equals$1(n,"Early Bloomer")?(((age<40)?6:((age<50)?4:((age<60)?2:0)))):($S.equals$1(n,"Late Bloomer")?$L.Math.max$2(0,$L.Math.min$2(6,Math.imul($J.div(((age-40)),10),2))):($S.equals$1(n,"Worn Out")?(-$L.Math.max$2(0,$L.Math.min$2(6,Math.imul($J.div(((age-50)),10),2)))):0)))))))))));
}
return v;
}
static pasted$2(text,firms){let out=new $L.ArrayList().$c();
let flat=(($S.length$0(text)>60000)?$S.substring$2(text,0,60000):text);
flat=$S.replaceAll$2($S.replace$2(flat,String.fromCharCode(8722),String.fromCharCode(45)),"\\s+"," ");
let up=$S.toUpperCase$1(flat,$L.Locale.ENGLISH);
if(($S.length$0(up)!==$S.length$0(flat))){flat=up;
}let known=new $L.ArrayList().$c();
for(let x of Trainer.traits$1(new Trainer$Man().$c$0())){known.add$1(x._name);
}let m=Trainer._PERSON.matcher$1(up);
let from=0;
let firm="";
while((m.find$0()&&(out.size$0()<60))){let before=$S.substring$2(up,from,m.start$0());
let cut=0;
for(let f of firms){let i=$S.lastIndexOf$1(before,($S.toUpperCase$1(f,$L.Locale.ENGLISH)+" "));
if((i<0)){continue;
}let head=Trainer._HEAD.matcher$1($S.substring$1(before,(i+$S.length$0(f))));
if(((head.find$0()&&(head.start$0()<=1))&&(((i+$S.length$0(f))+head.end$0())>cut))){firm=f;
cut=((i+$S.length$0(f))+head.end$0());
}
}
let name$=$S.trim$0($S.substring$2(flat,(from+cut),m.start$0()));
let t=new $L.JSONArray().$c();
let rest=((" "+m.group$1(8))+" ");
for(let k of known){if($S.contains$1(rest,((" "+$S.toUpperCase$1(k,$L.Locale.ENGLISH))+" "))){t.put$1(k);
}}let o=new $L.JSONObject().$c().put$2("f",firm).put$2("shown",$L.Integer.parseInt$1(m.group$1(1))).put$2("h",$L.Integer.parseInt$1(m.group$1(2))).put$2("b",$L.Double.parseDouble$1($S.replace$2(m.group$1(3),"+",""))).put$2("pf",$L.Double.parseDouble$1($S.replace$2(m.group$1(4),"+",""))).put$2("o",$L.Integer.parseInt$1(m.group$1(5))).put$2("m",$L.Integer.parseInt$1(m.group$1(6))).put$2("t",t);
let tool=Trainer._TOOL.matcher$1(rest);
o.put$2("g",(tool.find$0()?$L.Integer.parseInt$1(tool.group$1(1)):0));
if(((out.size$0()>0)||(cut>0))){if(((!$S.isEmpty$0(name$)&&($S.length$0(name$)<=40))&&$S.matches$1(name$,"[^0-9/+%]+"))){o.put$2("n",name$);
}}if(!$S.isEmpty$0(firm)){out.add$1(o);
}from=m.end$0();
}
return out;
}
static spec$6(bonus,happy,tool,has,coworkers,company){for(let v of Trainer.rest$5(bonus,happy,tool,has,coworkers)){if((((v-company)>(-1.5))&&((v-company)<21.5))){return (($L.Math.max$2(0,$L.Math.min$2(20,$L.Math.round$1((v-company)))))|0);
}}return (-1);
}
static rest$5(bonus,happy,tool,has,coworkers){let v=((bonus-((happy-50)))-tool);
if((has.contains$1("Handy")&&(tool>0))){v=(v-40);
}if((has.contains$1("Improviser")&&(tool<=0))){v=(v-25);
}if(has.contains$1("Sociable")){v=(v-Math.imul(25,$L.Math.min$2(2,coworkers)));
}if((has.contains$1("Loner")&&(coworkers===0))){v=(v-100);
}if(has.contains$1("Scavenger")){v=(v+25);
}if(has.contains$1("Gambler")){v=(v+15);
}let maybe=(((has.contains$1("Prima Donna")||has.contains$1("Veteran"))||has.contains$1("Sweethearts"))?[0,20]:(((has.contains$1("Old Friends")||has.contains$1("Girl Power"))||has.contains$1("Band of Brothers"))?[0,15,30]:(((has.contains$1("Misandrist")||has.contains$1("Misogynist"))||has.contains$1("Nemesis"))?[0,(-15),(-30)]:(has.contains$1("Claustrophobe")?[(-20),0]:[0]))));
for(let i=0;(i<maybe.length);i++){maybe[i]=(v-maybe[i]);
}return maybe;
}
static place$7(bonus,happy,tool,has,coworkers,company,spec){let best=1000000000;
for(let v of Trainer.rest$5(bonus,happy,tool,has,coworkers)){if(($L.Math.abs$1(((v-company)-spec))<$L.Math.abs$1(best))){best=((v-company)-spec);
}}return ($L.Math.round$1((best*10))/10);
}
static alike$2(was,now){if(now.has$1("n")){return ($S.equalsIgnoreCase$1(now.optString$1("n"),was.optString$1("n"))?100:0);
}let left=(now.optInt$1("m")-now.optInt$1("o"));
let v=($S.equals$1(was.optString$1("f"),now.optString$1("f"))?3:0);
if((was.has$1("o")&&(((now.optInt$1("o")<was.optInt$1("o"))||(now.optInt$1("m")<(was.optInt$1("m")-2)))))){return 0;
}if(((left>(was.optInt$1("s")+4))||(now.optInt$1("shown")<((was.optDouble$1("p")+was.optDouble$1("x"))-4)))){return 0;
}v=(v+(was.has$1("m")?(((was.optInt$1("m")===now.optInt$1("m"))?4:0)):((((was.optInt$1("s")-left)>=0)&&((was.optInt$1("s")-left)<=1))?3:0)));
let same=0;
let a=was.optJSONArray$1("t");
let b=now.optJSONArray$1("t");
for(let i=0;((a!==null)&&(i<a.length$0()));i++){for(let j=0;(j<b.length$0());j++){if($S.equals$1(a.optString$1(i),b.optString$1(j))){same++;
}}}let all=(((((a===null)?0:a.length$0()))+b.length$0())-same);
if((((a!==null)&&(a.length$0()>0))&&(same===0))){return 0;
}v=(v+((all===0)?2:$J.div(Math.imul(6,same),all)));
return (($L.Math.abs$1(((was.optDouble$1("p")+was.optDouble$1("x"))-now.optInt$1("shown")))<=3)?(v+2):v);
}
static merged$5(old,read,prices,raw,now){return Trainer.merged$7(old,read,prices,raw,0,10,now);
}
static merged$7(old,read,prices,raw,market,company,now){let who=$J.arr([read.size$0()],null);
let used=$J.arr([old.length$0()],false);
while(true){let best=5;
let r=(-1);
let o=(-1);
for(let i=0;(i<who.length);i++){for(let j=0;((who[i]===null)&&(j<used.length));j++){let v=(used[j]?0:Trainer.alike$2(old.getJSONObject$1(j),read.get$1(i)));
if((v>best)){best=v;
r=i;
o=j;
}
}
}if((r<0)){break;
}who[r]=old.getJSONObject$1(o);
used[o]=true;
}
let out=new $L.JSONArray().$c();
let added=new $L.JSONArray().$c();
let gone=new $L.JSONArray().$c();
let kept=0;
let places=new $L.HashMap().$c();
for(let i=0;(i<old.length$0());i++){if(old.getJSONObject$1(i).has$1("k")){places.put$2(old.getJSONObject$1(i).optString$1("f"),old.getJSONObject$1(i).optDouble$1("k"));
}}let names=new $L.HashSet().$c();
for(let w of who){if((w!==null)){names.add$1(w.getString$1("n"));
}}for(let i=0;(i<who.length);i++){let q=read.get$1(i);
let w=who[i];
let e=new $L.JSONObject().$c();
let f=q.getString$1("f");
let n=((w!==null)?w.getString$1("n"):q.optString$1("n"));
if((w===null)){for(let k=1;($S.isEmpty$0(n)||names.contains$1(n));k++){n=((("New at "+f)+" ")+k);
}names.add$1(n);
added.put$1(n);
}
else {kept++;
}let age=((w===null)?30:Trainer.age$2(w,now));
let shown=q.getInt$1("shown");
let t=q.getJSONArray$1("t");
let r=raw.contains$1(f);
let extra=(Trainer.adds$3(t,age,r)+(((w===null)?0:(w.optDouble$1("x")-Trainer.adds$3(w.optJSONArray$1("t"),w.optInt$2("a",30),r)))));
let p=$L.Math.max$2(0,(shown-extra));
let work=((6*shown)*((1+(q.getDouble$1("b")/100))));
let price=(prices.containsKey$1(f)?prices.get$1(f):0);
let pay=(((p>0)&&(price>0))?((((work*price)-q.getDouble$1("pf")))/(((6*p)*(((market>0)?market:price))))):(-1));
e.put$2("n",n).put$2("f",f).put$2("p",p).put$2("x",(shown-p)).put$2("b",q.getDouble$1("b")).put$2("h",q.getInt$1("h")).put$2("t",t).put$2("a",age).put$2("u",now).put$2("l",((w===null)?3:w.optInt$2("l",3))).put$2("s",$L.Math.max$2(0,(q.getInt$1("m")-q.getInt$1("o")))).put$2("m",q.getInt$1("m")).put$2("o",q.getInt$1("o")).put$2("w",($L.Math.round$1((((((pay>0)&&(pay<3))?pay:((w===null)?1:w.optDouble$2("w",1))))*1000))/1000));
e.put$2("g",q.optInt$1("g"));
let whole=(company+((places.containsKey$1(f)?places.get$1(f):0)));
if(places.containsKey$1(f)){e.put$2("k",places.get$1(f));
}for(let k of ["y","z"]){if(((w!==null)&&w.has$1(k))){e.put$2(k,w.optInt$1(k));
}}let has=new $L.HashSet().$c();
for(let k=0;(k<t.length$0());k++){has.add$1(t.getString$1(k));
}let beside=(-1);
for(let x of read){if($S.equals$1(x.getString$1("f"),f)){beside++;
}}let spec=Trainer.spec$6(q.getDouble$1("b"),q.getInt$1("h"),q.optInt$1("g"),has,beside,whole);
if((spec>=0)){e.put$2("q",spec);
}let moved=((w!==null)&&!$S.equals$1(w.optString$1("f"),f));
if(((w!==null)&&w.has$1("j"))){e.put$2("j",w.optInt$1("j"));
}let here=(((w===null)||moved)?0:Trainer.hereNow$2(w,now));
if(has.contains$1("Veteran")){let without=new $L.HashSet().$c(has);
without.remove$1("Veteran");
if(((spec>=0)&&(Trainer.spec$6(q.getDouble$1("b"),q.getInt$1("h"),q.optInt$1("g"),without,beside,whole)<0))){here=$L.Math.max$2(here,30);
}}
here=$L.Math.max$2(here,$J.div($L.Math.max$2(0,(spec-1)),((has.contains$1("Quick Study")?2:1))));
e.put$2("c",here);
out.put$1(Trainer.clean$1(e));
}
for(let j=0;(j<used.length);j++){if(!used[j]){gone.put$1(old.getJSONObject$1(j).getString$1("n"));
}}return new $L.JSONObject().$c().put$2("list",out).put$2("kept",kept).put$2("added",added).put$2("gone",gone);
}
static usualTrait$2(m,all){let s=0;
let n=0;
for(let t of all){if((((((t._kind===1)||(t._kind===2)))&&!Trainer.personal$1(t._name))&&!m._has.contains$1(t._name))){s=(s+((t._kind===1)?t._worth:(t._worth/2)));
n++;
}
}return ((n===0)?0:(s/n));
}
static usualFlaw$2(m,all){let s=0;
let n=0;
for(let t of all){if((((t._kind===4)&&!Trainer.personal$1(t._name))&&!m._has.contains$1(t._name))){s=(s+$L.Math.min$2(0,t._worth));
n++;
}
}return ((n===0)?0:(s/n));
}
static hand$5(m,tier,trait,flaw,session){let w;
if((tier===0)){w=[m.drill$1(1),m.deal$1(0.05),(m.drill$1(3)-session),0,Trainer.longShot$1(m),0,0];
}else if((tier===1)){w=[m.drill$1(2),m.deal$1(0.1),0,(m.drill$1(3)+flaw),m.drill$1(1),m.deal$1(0.15)];
}else if((tier===2)){w=[m.deal$1(0.2),Trainer.wild$3(m,trait,flaw),0];
}else if((tier===3)){w=[m.drill$1(3),trait,0];
}else {w=[m.drill$1(4),(2*trait),0];
}let s=0;
let n=0;
for(let a=0;(a<w.length);a++){for(let b=(a+1);(b<w.length);b++){for(let c=(b+1);(c<w.length);c++){s=(s+$L.Math.max$2(0,$L.Math.max$2(w[a],$L.Math.max$2(w[b],w[c]))));
n++;
}
}}return (s/n);
}
static session$2(m,from){let traits=Trainer.traits$1(m);
let trait=Trainer.usualTrait$2(m,traits);
let flaw=Trainer.usualFlaw$2(m,traits);
let each=0;
let out=0;
let odds=Trainer.odds$2(m._manage,m._luck);
for(let round=0;(round<6);round++){let s=0;
let all=0;
let whole=0;
for(let i=0;(i<5);i++){let w=(odds[i]*Trainer.hand$5(m,i,trait,flaw,each));
whole=(whole+w);
if((i>=from)){s=(s+w);
all=(all+odds[i]);
}
}
each=whole;
out=(s/all);
}
return out;
}
static wild$3(m,trait,flaw){return (((m.drill$1(2)/3)+(0.7*trait))+(0.3*flaw));
}
static longShot$1(m){return ((m.drill$1(3)*$L.Math.min$2(40,(30+m._luck)))/100);
}
static buddy$1(m){if(((m._crew===null)||m._crew.isEmpty$0())){return m.trained$1(((m._coworkers>0)?2:1));
}let s=0;
for(let c of m._crew){s=(s+(((c.trained$1(1)*$L.Math.min$2(c.days$0(),m.days$0()))/m.days$0())+Trainer.sum$1(Trainer.team$5(m,1,0,null,c))));
}return (m.trained$1(1)+(s/m._crew.size$0()));
}
static cards$6(m,tier,good,goods,bad,bads){let c=new $L.ArrayList().$c();
let s=Trainer.session$2(m,0);
let all=Trainer.traits$1(m);
let more=(("More sessions, at about "+$L.String.format$3($L.Locale.ENGLISH,"%.2f",[s]))+" each. Each also costs 10 energy");
if((tier===0)){c.add$1(new Trainer$Card().$c$3("Drill +1",m.drill$1(1),"On Production"));
c.add$1(new Trainer$Card().$c$3("Negotiation -0.05",m.deal$1(0.05),"Lower pay"));
if((m._left>0)){c.add$1(new Trainer$Card().$c$3("Cram +3",(m.drill$1(3)-s),"On Production, less the session it uses up"));
c.add$1(new Trainer$Card().$c$3("Double down",$L.Math.max$2(0,(Trainer.session$2(m,1)-s)),"A better next hand"));
}
c.add$1(new Trainer$Card().$c$3("Long shot +3",Trainer.longShot$1(m),($L.Math.min$2(40,(30+m._luck))+"% chance, on Production")));
c.add$1(new Trainer$Card().$c$3("Retrain 2",m.drill$1(2),"Into Production. Needs 3 in the stat it comes from, which loses 2"));
c.add$1(new Trainer$Card().$c$3("Health kick",0,"One more day before they retire"));
}
else if((tier===1)){c.add$1(new Trainer$Card().$c$3("Intensive drill +2",m.drill$1(2),"On Production"));
c.add$1(new Trainer$Card().$c$3("Negotiation -0.1",m.deal$1(0.1),"Lower pay"));
c.add$1(new Trainer$Card().$c$3("Long contract -0.15",m.deal$1(0.15),"Cannot be moved or fired for 10 days"));
c.add$1(new Trainer$Card().$c$4("Cut corners +3",(m.drill$1(3)+bad),((bads===0)?"Less the bad trait. Tap that trait below":"On Production, with the bad trait you chose"),(bads===0)));
c.add$1(new Trainer$Card().$c$3("Study buddy +1",Trainer.buddy$1(m),((m._crew===null)?"Both workers, if they are alike":"You and a coworker, on average")));
c.add$1(new Trainer$Card().$c$3("Reroll",s,"An average new hand"));
}
else if((tier===2)){c.add$1(new Trainer$Card().$c$3("Negotiation -0.2",m.deal$1(0.2),"Lower pay"));
c.add$1(new Trainer$Card().$c$4("Rehab",(-bad),((bads===0)?"Tap the bad trait below":"Without the bad trait you chose"),(bads===0)));
c.add$1(new Trainer$Card().$c$3("Wild card",Trainer.wild$3(m,Trainer.usualTrait$2(m,all),Trainer.usualFlaw$2(m,all)),"+2 to a random stat and a random trait, bad 3 times in 10"));
c.add$1(new Trainer$Card().$c$3("Second wind +2",(2*s),more));
}
else if((tier===3)){c.add$1(new Trainer$Card().$c$3("Intensive drill +3",m.drill$1(3),"On Production"));
c.add$1(new Trainer$Card().$c$4("New habit",good,((goods===0)?"Tap its trait below":"The trait you chose"),(goods===0)));
c.add$1(new Trainer$Card().$c$3("Second wind +3",(3*s),more));
}
else {c.add$1(new Trainer$Card().$c$3("Intensive drill +4",m.drill$1(4),"On Production"));
c.add$1(new Trainer$Card().$c$4("Two new habits",good,((goods===0)?"Tap both traits below":((goods===1)?"One trait chosen. Tap the other too":"The traits you chose")),(goods===0)));
c.add$1(new Trainer$Card().$c$3("Second wind +4",(4*s),more));
c.add$1(new Trainer$Card().$c$4("Clean slate",(-bad),((bads===0)?"Tap the bad traits below":"Without the bad traits you chose"),(bads===0)));
}
if((m._crew!==null)){for(let x of c){let plus=$S.lastIndexOf$1(x._name,String.fromCharCode(43));
let minus=$S.lastIndexOf$1(x._name,String.fromCharCode(45));
if((minus>0)){x._crew=Trainer.sum$1(Trainer.team$5(m,0,$L.Double.parseDouble$1($S.substring$1(x._name,(minus+1))),null,null));
}else if((((plus>0)&&!$S.startsWith$1(x._name,"Second"))&&!$S.startsWith$1(x._name,"Study"))){x._crew=(Trainer.sum$1(Trainer.team$5(m,$L.Integer.parseInt$1($S.substring$1(x._name,(plus+1))),0,null,null))*(($S.startsWith$1(x._name,"Long shot")?($L.Math.min$2(40,(30+m._luck))/100):1)));
}else if($S.startsWith$1(x._name,"Retrain")){x._crew=Trainer.sum$1(Trainer.team$5(m,2,0,null,null));
}}
}$L.Collections.sort$2(c,new (class extends $L.Object {
compare$2(a,b){return ((a._needs!==b._needs)?((a._needs?1:(-1))):$L.Double.compare$2(b._worth,a._worth));
}
})().$c());
return c;
}
static grown$3(m,here,age){let p=0;
let h=0;
let pc=0;
let pay=0;
if(m._has.contains$1("Early Bloomer")){p=(p+((age<40)?6:((age<50)?4:((age<60)?2:0))));
}if(m._has.contains$1("Late Bloomer")){p=(p+$L.Math.max$2(0,$L.Math.min$2(6,Math.imul($J.div(((age-40)),10),2))));
}if(m._has.contains$1("Worn Out")){p=(p-$L.Math.max$2(0,$L.Math.min$2(6,Math.imul($J.div(((age-50)),10),2))));
}if(m._has.contains$1("Diamond in the Rough")){let n=$L.Math.min$2(4,$J.div(here,10));
p=(p+((m._gem===1)?n:((m._gem===0)?(n/3):0)));
h=(h+(3*(((m._gem===3)?n:((m._gem===0)?(n/3):0)))));
}
if(m._has.contains$1("Burnout")){let n=$L.Math.min$2(3,$J.div(here,20));
p=(p-n);
h=(h-Math.imul(3,n));
}
if((m._has.contains$1("Veteran")&&(here>=30))){pc=(pc+20);
}if(m._has.contains$1("Climber")){pay=(pay+(0.02*($J.div(here,7))));
}return [p,h,pc,pay];
}
static future$2(m,energy){let n=m.days$0();
let s=0;
let step=(m._has.contains$1("Quick Study")?2:1);
let room=((m._spec<0)?0:(20-m._spec));
let now=Trainer.grown$3(m,m._here,m._age);
let later=Trainer.copy$1(m);
later._bonus=(later._bonus+(($L.Math.min$2(room,Math.imul(n,step))/100)*0.7));
let one=((m._left>0)?$L.Math.max$2(0,Trainer.session$2(later,0)):0);
for(let d=0;(d<n);d++){let g=Trainer.grown$3(m,(m._here+d),(m._age+d));
let happy=$L.Math.max$2(0,$L.Math.min$2(100,((m._happy+g[1])-now[1])));
let bonus=(m._bonus+((((((happy-m._happy)+$L.Math.min$2(room,Math.imul(d,step)))+g[2])-now[2]))/100));
if(m._has.contains$1("Anchor")){bonus=(bonus+((((happy<30)?(-0.5):0))-(((m._happy<30)?(-0.5):0))));
}s=(s+(((((6*$L.Math.max$2(1,(((m._production+m._extra)+g[0])-now[0])))*m._price)*bonus)-(((6*m._production)*(((m._pay+g[3])-now[3])))*m.paid$0()))+(one*$L.Math.min$2(m._left,d))));
}
return ((s/n)-(((10*energy)*m._left)/n));
}
static others$2(m,beside){let s=0;
let comic=false;
for(let c of beside){comic=!!(comic|c._has.contains$1("Comic"));
}for(let c of beside){let h=((((m._has.contains$1("Foreman")?9:0))+(((m._has.contains$1("Comic")&&!comic)?10:0)))-((m._has.contains$1("Bully")?10:0)));
if((c._has.contains$1("Loyal")&&(h<0))){h=(h/2);
}if((h!==0)){s=(s-c.happiness$1((-h)));
}if((m._has.contains$1("Mentor")&&(((c._production+c._extra)-2)<(m._production+m._extra)))){s=(s+c.free$1(2));
}for(let pair of ["Old Friends","Sweethearts","Nemesis"]){if((m._has.contains$1(pair)&&c._has.contains$1(pair))){s=(s+c.percent$1(($S.equals$1(pair,"Nemesis")?(-15):($S.equals$1(pair,"Sweethearts")?20:15))));
}}let good=(c._has.contains$1("Girl Power")?1:(c._has.contains$1("Band of Brothers")?2:0));
let bad=(c._has.contains$1("Misogynist")?1:(c._has.contains$1("Misandrist")?2:0));
if(((m._sex>0)&&(good>0))){s=(s+c.percent$1(((m._sex===good)?7.5:(-7.5))));
}if(((m._sex>0)&&(bad>0))){s=(s-c.percent$1(((m._sex===bad)?7.5:(-7.5))));
}if(((m._home===1)&&(c._home===1))){let more=0;
for(let x of beside){if(((x!==c)&&(x._home===1))){more++;
}}if(c._has.contains$1("Cosmopolitan")){s=(s-c.free$1(2));
}if((c._has.contains$1("Nationalist")&&(Math.imul(more,2)<beside.size$0()))){s=(s-c.happiness$1((-10)));
}if((c._has.contains$1("Xenophobe")&&(more===(beside.size$0()-1)))){s=(s-c.both$2((-2),(-5)));
}}
let pay=(c._production*c._pay);
let mine=(m._production*m._pay);
let top$=0;
let strong=0;
for(let x of beside){if((x!==c)){top$=$L.Math.max$2(top$,(x._production*x._pay));
strong=$L.Math.max$2(strong,(x._production+x._extra));
}
}if(((c._has.contains$1("Rival")&&((m._production+m._extra)>((c._production+c._extra)-3)))&&(strong<=((c._production+c._extra)-3)))){s=(s+c.free$1(4));
}if((c._has.contains$1("Envious")&&(mine>pay))){s=(s-c.happiness$1(5));
}if(((c._has.contains$1("Prima Donna")&&(mine>=pay))&&(top$<pay))){s=(s-(c.percent$1(20)+c.happiness$1(10)));
}if((m._has.contains$1("Trainer")&&(c._left>0))){s=(s+(((($L.Math.max$2(0,Trainer.session$2(c,0))*c._left)*c._left)/4)/m.days$0()));
}}
return s;
}
static unpriced$1(m){let out=new $L.ArrayList().$c();
for(let n of ["Recruiter","Lucky Charm","Jinx","Scavenger","Salvager","Gambler","Stockpiler","Loyal","Flight Risk"]){if(m._has.contains$1(n)){out.add$1(n);
}}return out;
}
static copy$1(m){let o=new Trainer$Man().$c$0();
o._production=m._production;
o._extra=m._extra;
o._bonus=m._bonus;
o._pay=m._pay;
o._happy=m._happy;
o._luck=m._luck;
o._age=m._age;
o._coworkers=m._coworkers;
o._left=m._left;
o._price=m._price;
o._market=m._market;
o._raw=m._raw;
o._engine=m._engine;
o._storage=m._storage;
o._manage=m._manage;
o._spec=m._spec;
o._has.addAll$1(m._has);
o._here=m._here;
o._gem=m._gem;
o._sex=m._sex;
o._home=m._home;
o._crew=m._crew;
return o;
}
static recruits$4(where,company,energy,hands){return Trainer.recruits$7(where,company,0,0,0,energy,hands);
}
static recruits$7(where,company,tool,cheer,extra,energy,hands){let points=[[5,6],[7,8],[10,11],[13,14],[16,17]];
let potential=[[5,8],[5,9],[5,9],[6,9],[6,10]];
let odds=Trainer.odds$2(where._manage,0);
let out=$J.arr([hands],0);
let dice=new Trainer$Dice().$c$0();
for(let h=0;(h<hands);h++){let best=(-1000000000);
for(let c=0;(c<3);c++){let r=dice.next$0();
let tier=0;
while(((tier<4)&&(r>=odds[tier]))){r=(r-odds[tier++]);
}let stat=[1,1,1];
for(let left=(dice.of$2(points[tier][0],points[tier][1])-3);(left>0);left--){stat[dice.of$2(0,2)]++;
}let m=Trainer.copy$1(where);
m._has.clear$0();
m._extra=extra;
m._spec=0;
m._here=0;
m._production=stat[0];
m._luck=stat[1];
m._happy=$L.Math.max$2(0,$L.Math.min$2(100,((50+Math.imul(3,stat[2]))+cheer)));
m._age=dice.of$2(18,45);
m._left=dice.of$2(potential[tier][0],potential[tier][1]);
m._pay=(0.7+(0.6*dice.next$0()));
m._bonus=(1+(((((company+tool)+m._happy)-50))/100));
best=$L.Math.max$2(best,Trainer.career$4(m,Trainer.trait$2(dice,(tier<2)),tool,energy));
}
out[h]=best;
}
$L.Arrays.sort$1(out);
return out;
}
static trait$2(dice,bad){let none=((dice.next$0()<0.5)?"Girl Power Misandrist":"Band of Brothers Misogynist");
let sum=0;
for(let o of Trainer._OFTEN){if((!$S.contains$1(none,o[0])&&((bad||!Trainer.flawed$1(o[0]))))){sum=(sum+o[1]);
}}let r=(dice.next$0()*sum);
for(let o of Trainer._OFTEN){if((!$S.contains$1(none,o[0])&&((bad||!Trainer.flawed$1(o[0]))))){r=(r-o[1]);
if((r<0)){return o[0];
}}
}return "Loyal";
}
static flawed$1(name$){for(let t of Trainer._NAMES){if($S.equals$1(t._name,name$)){return (t._kind===4);
}}return false;
}
static career$4(m,trait,tool,energy){let n=m.days$0();
let step=($S.equals$1(trait,"Quick Study")?2:1);
let grown=Trainer.copy$1(m);
grown._bonus=(grown._bonus+0.17);
let worth=0;
for(let t of Trainer.traits$1(grown)){if($S.equals$1(t._name,trait)){worth=((($S.equals$1(trait,"Quick Study")||($S.equals$1(trait,"Handy")&&(tool<=0)))||($S.equals$1(trait,"Improviser")&&(tool>0)))?0:(($S.equals$1(trait,"Handy")||$S.equals$1(trait,"Improviser"))?t._worth:((t._kind===2)?(t._worth/2):t._worth)));
}}grown._has.add$1(trait);
let one=$L.Math.max$2(0,Trainer.session$2(grown,0));
let s=0;
for(let d=0;(d<n);d++){s=(s+((6*((((((m._production+m._extra))*m._price)*((m._bonus+($L.Math.min$2(20,Math.imul(d,step))/100))))-((m._production*m._pay)*m.paid$0()))))+(one*$L.Math.min$2(m._left,d))));
}return (((s/n)+worth)-(((10*energy)*((m._left+1)))/n));
}
static rank$2(coins,flaw){return (((coins>=50)&&!flaw)?0:((coins>=25)?1:((coins>=10)?2:((coins>=5)?3:((coins>0.5)?4:5)))));
}
static ranked$1(men){let sum=new $L.LinkedHashMap().$c();
for(let m of men){for(let tier=0;(tier<Trainer._TIERS.length);tier++){for(let c of Trainer.cards$6(m,tier,0,0,0,0)){if(!c._needs){Trainer.add$5(sum,c._name,(c._worth*m.days$0()),($S.startsWith$1(c._name,"Cram")||$S.startsWith$1(c._name,"Long contract")),tier);
}}}for(let t of Trainer.traits$1(m)){if((!Trainer.personal$1(t._name)&&!m._has.contains$1(t._name))){Trainer.add$5(sum,t._name,(t._worth*m.days$0()),((t._kind===4)||(t._kind===3)),(-1));
}}}
let out=new $L.ArrayList().$c();
for(let x of sum.values$0()){out.add$1([x[0],(x[1]/x[4]),x[2],x[3]]);
}$L.Collections.sort$2(out,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2(b[1],a[1]);
}
})().$c());
return out;
}
static add$5(sum,name$,coins,flaw,tier){let x=sum.get$1(name$);
if((x===null)){sum.put$2(name$,[name$,coins,flaw,tier,1]);
}else {x[1]=(x[1]+coins);
x[4]=(x[4]+1);
}
}
}
class Trainer$Man extends $L.Object {
constructor(){super();this._extra=0;this._production=4;this._bonus=1;this._pay=1;this._happy=50;this._luck=1;this._age=30;this._coworkers=0;this._left=0;this._price=0;this._engine=1;this._storage=1;this._raw=true;this._market=0;this._manage=0;this._spec=(-1);this._has=new $L.HashSet().$c();this._here=0;this._sex=0;this._home=0;this._crew=null;this._gem=0;}
$c$0(){super.$c();
return this;}
paid$0(){return ((this._market>0)?this._market:this._price);
}
days$0(){return $L.Math.max$2(5,(65-this._age));
}
earns$0(){return (((6*((this._production+this._extra)))*this._bonus)*this._price);
}
wage$0(){return (((6*this._production)*this._pay)*this.paid$0());
}
profit$0(){return (this.earns$0()-this.wage$0());
}
trained$1(n){return ((6*n)*(((this._price*this._bonus)-(this._pay*this.paid$0()))));
}
drill$1(n){return (this.trained$1(n)+Trainer.sum$1(Trainer.team$5(this,n,0,null,null)));
}
deal$1(n){return (this.cheaper$1(n)+Trainer.sum$1(Trainer.team$5(this,0,n,null,null)));
}
free$1(n){return (((6*n)*this._price)*this._bonus);
}
percent$1(pc){return ((((6*((this._production+this._extra)))*this._price)*pc)/100);
}
happiness$1(n){return this.percent$1(($L.Math.max$2(0,$L.Math.min$2(100,(this._happy+n)))-this._happy));
}
both$2(n,h){return ((this.free$1(n)+this.happiness$1(h))+((((6*n)*this._price)*(($L.Math.max$2(0,$L.Math.min$2(100,(this._happy+h)))-this._happy)))/100));
}
cheaper$1(n){let ask=(this._has.contains$1("Modest")?0.85:(this._has.contains$1("Greedy")?1.2:1));
return ((((this._pay/ask)-n)<0.695)?0:((((6*this._production)*this.paid$0())*n)*ask));
}
}
class Trainer$Trait extends $L.Object {
constructor(){super();this._name=null;this._note=null;this._kind=0;this._worth=0;this._crew=0;}
$c$4(name$,kind,worth,note){super.$c();
this._name=name$;
this._kind=kind;
this._worth=worth;
this._note=note;
return this;}
}
class Trainer$OnDay extends $L.Object {
}
class Trainer$Card extends $L.Object {
constructor(){super();this._name=null;this._note=null;this._worth=0;this._crew=0;this._needs=false;}
$c$3(name$,worth,note){this.$c$4(name$,worth,note,false);
return this;}
$c$4(name$,worth,note,needs){super.$c();
this._name=name$;
this._worth=worth;
this._note=note;
this._needs=needs;
return this;}
}
class Trainer$Dice extends $L.Object {
constructor(){super();this._x=20270101;}
$c$0(){super.$c();
return this;}
next$0(){this._x=((this._x*16807)%2147483647);
return (this._x/2147483647);
}
of$2(lo,hi){return (lo+$J.toInt(((this.next$0()*(((hi-lo)+1))))));
}
}
class Worker extends $L.Object {
$c$0(){super.$c();
return this;}
static restLeft$1(every){return $L.Math.max$2(0,$L.Math.min$2(every,((Worker._done+every)-$L.System.currentTimeMillis$0())));
}
static pace$1(c){let m=Scanner.prefs$1(c).getInt$2("pace",Worker._usual);
return ((m<=0)?(30*86400000):(m*60000));
}
static wait$1(c){return Worker.restLeft$1(Worker.pace$1(c));
}
static paced$0(){{($J.notifyAll(Worker._BELL));
}
}
static inFront$0(){return (Worker._screen!==null);
}
static tell$0(){let s=Worker._screen;
if((s!==null)){s.changed$0();
}}
static open$2(c,s){let app=c.getApplicationContext$0();
{Worker._screen=s;
Worker._back=true;
if((Worker._front!==null)){($J.notifyAll(Worker._BELL));
return;
}
Worker._front=new $L.Thread().$c(new (class extends $L.Object {
async run$0(){(await Worker.rounds$1(app));
}
})().$c());
Worker._front.start$0();
}
}
static close$2(c,s){{if((Worker._screen!==s)){return;
}Worker._screen=null;
($J.notifyAll(Worker._BELL));
}
if(!$S.isEmpty$0(Worker._doing)){Scanner.finishLater$1(c);
}}
static wake$1(hard){{if(hard){Worker._strict=true;
}Worker._again=true;
($J.notifyAll(Worker._BELL));
}
}
static check$1(link){{if(!$S.isEmpty$0(Worker._checking)){return;
}Worker._checking=link;
Worker._one=link;
($J.notifyAll(Worker._BELL));
}
Worker.tell$0();
}
static next$0(){{let s=Worker._one;
Worker._one=null;
return s;
}
}
static async alone$1(c){let link=Worker.next$0();
if((link===null)){return;
}let was=Worker._doing;
Worker._doing="Checking one battle";
Worker.tell$0();
let p=Scanner.prefs$1(c);
let user=p.getString$2("userId","");
Scanner.useKey$1(p);
try{let core=new Core().$c$1(Core.patient$2(Core._NET,null));
let now=$L.System.currentTimeMillis$0();
let me=Scanner.player$1(p);
if(((me===null)||((now-me._at)>20000))){(await Scanner.refreshPlayer$4(c,core,user,now));
}let battles=(await core.battles$2((await Scanner.countries$3(c,core,now)),now));
Scanner.saveBattles$3(p,battles,now);
let l=Worker._lists;
if((l===null)){l=new Worker$Lists().$c$2(p,battles);
}if(!(await l.one$5(c,core,user,battles,link))){Worker._answer="That battle is over";
}}
catch($e39){$e39=$J.ex($e39);if($e39 instanceof $L.Exception){let e=$e39;{Worker._answer=("Could not check that battle: "+Worker.why$1(e));
}
}else throw $e39;}
Worker._checking="";
Worker._doing=was;
$L.Widget.update$1(c);
Worker.tell$0();
}
static async rounds$1(c){while(true){let look=false;
let rest=false;
let ask=false;
{const $o40=Worker._BELL,$k40=await $J.enter($o40);try{if(!Worker.inFront$0()){Worker._front=null;
Worker._one=null;
Worker._checking="";
return;
}
if((Worker._one!==null)){ask=true;
}else if((Worker._again||(Worker.wait$1(c)===0))){Worker._again=false;
}else if(Worker._back){look=true;
}else {rest=true;
try{(await $J.wait(Worker._BELL,($L.Math.min$2(Worker.wait$1(c),3600000)+1)));
}
catch($e41){$e41=$J.ex($e41);if($e41 instanceof $L.InterruptedException){let e=$e41;{Worker._front=null;
return;
}
}else throw $e41;}
}
if(!ask){Worker._back=false;
}}
finally{$J.exit($o40,$k40);}}
if(ask){{const $o42=Worker._ROUND,$k42=await $J.enter($o42);try{(await Worker.alone$1(c));
}
finally{$J.exit($o42,$k42);}}
continue;
}
if((rest||(look&&!(await Worker.fought$1(c))))){continue;
}Worker._done=$L.System.currentTimeMillis$0();
try{{const $o43=Worker._ROUND,$k43=await $J.enter($o43);try{(await Worker.round$1(c));
}
finally{$J.exit($o43,$k43);}}
}
catch($e44){$e44=$J.ex($e44);if($e44 instanceof $L.RuntimeException){let e=$e44;{Worker._doing="";
Worker._done=$L.System.currentTimeMillis$0();
}
}else throw $e44;}
}
}
static async fought$1(c){let p=Scanner.prefs$1(c);
let user=p.getString$2("userId",null);
let me=Scanner.player$1(p);
let now=$L.System.currentTimeMillis$0();
if(((((user===null)||(me===null))||!$S.equals$1(user,me._id))||((now-me._at)<20000))){return false;
}Scanner.useKey$1(p);
try{let before=me._fought;
me=(await Scanner.refreshPlayer$4(c,new Core().$c$1(Core._NET),user,now));
Worker.tell$0();
if((me._fought===before)){return false;
}p.edit$0().remove$1("wornAt").apply$0();
return (Worker.pace$1(c)<=300000);
}
catch($e45){$e45=$J.ex($e45);if($e45 instanceof $L.Exception){let e=$e45;{return false;
}
}else throw $e45;}
}
static async background$1(c){Worker._stop=false;
{const $o46=Worker._ROUND,$k46=await $J.enter($o46);try{if((((Worker._stop||Worker.inFront$0())||(Scanner.loading$1(Scanner.prefs$1(c))===0))||(Worker.restLeft$1(300000)>0))){return;
}Worker._again=false;
(await Worker.round$1(c));
}
finally{$J.exit($o46,$k46);}}
}
static stopBackground$0(){Worker._stop=true;
}
static enough$1(started){return (Worker._again||(!Worker.inFront$0()&&(($L.System.currentTimeMillis$0()-started)>480000)));
}
static http$2(c,progress){let quick=Core.patient$2(Core._NET,progress);
return Core.remember$1(new (class extends $L.Object {
async get$1(url){while(true){if(Worker.inFront$0()){if((Worker._one!==null)){(await Worker.alone$1(c));
}return (await quick.get$1(url));
}
if(Worker._stop){throw new Worker$Stopped().$c$0();
}try{return (await Core._NET.gently$1(url));
}
catch($e47){$e47=$J.ex($e47);if($e47 instanceof Core$LimitReached){let e=$e47;{if(!Worker.inFront$0()){throw e;
}}
}else throw $e47;}
}
}
})().$c());
}
static why$1(e){return ((e.getMessage$0()===null)?"no connection":e.getMessage$0());
}
static serious$1(e){if(((e instanceof Worker$Stopped)||((e instanceof Core$LimitReached)&&!Worker.inFront$0()))){throw e;
}}
static async round$1(c){let p=Scanner.prefs$1(c);
let user=p.getString$2("userId",null);
if((user===null)){return;
}let hard=Worker._strict;
let opened=Worker.inFront$0();
Worker._strict=false;
let started=$L.System.currentTimeMillis$0();
let bytes=Core._received.get$0();
let now=started;
Worker._cut=false;
let progress=new (class extends $L.Object {
constructor(){super();this._read=0;this._total=0;}
at$3(d,t,pool){this._read=d;
this._total=t;
Worker._doing=(((("Updating prizes: "+d)+" of ")+t)+" lists");
Worker.tell$0();
}
waiting$1(seconds){Worker._doing=((((((this._total===0)?"":(((("Updating prizes: "+this._read)+" of ")+this._total)+" lists. ")))+"Pausing ")+seconds)+" seconds for the game's request limit");
Worker.tell$0();
}
})().$c();
Scanner.useKey$1(p);
let core=new Core().$c$1(Worker.http$2(c,progress));
let said;
Worker._doing="Checking battles\u2026";
Worker.tell$0();
try{let me=Scanner.player$1(p);
let fought=((me===null)?(-1):me._fought);
if(((((me===null)||!$S.equals$1(user,me._id))||$S.isEmpty$0(me._country))||Worker.due$5(me._at,now,hard,60,60))){try{me=(await Scanner.refreshPlayer$4(c,core,user,now));
}
catch($e48){$e48=$J.ex($e48);if($e48 instanceof $L.Exception){let e=$e48;{Worker.serious$1(e);
}
}else throw $e48;}
}if(Worker.due$5(p.getLong$2("goodsAt",0),now,hard,3600,3600)){try{Scanner.keepPrices$3(p,(await core.prices$0()),now);
p.edit$0().remove$1("badGoods").apply$0();
}
catch($e49){$e49=$J.ex($e49);if($e49 instanceof $L.Exception){let e=$e49;{Worker.serious$1(e);
p.edit$0().putString$2("badGoods",("Could not load prices: "+Worker.why$1(e))).apply$0();
}
}else throw $e49;}
}if(Worker.due$5(p.getLong$2("scrapBidAt",0),now,hard,3600,3600)){try{p.edit$0().putFloat$2("scrapBid",(await core.bid$1("scraps"))).putLong$2("scrapBidAt",now).apply$0();
}
catch($e50){$e50=$J.ex($e50);if($e50 instanceof $L.Exception){let e=$e50;{Worker.serious$1(e);
}
}else throw $e50;}
}if((((me!==null)&&(me._fought!==fought))||Worker.due$5(p.getLong$2("wornAt",0),now,hard,3600,3600))){try{p.edit$0().putString$2("worn",(await core.worn$1(user)).toString$0()).putLong$2("wornAt",now).apply$0();
}
catch($e51){$e51=$J.ex($e51);if($e51 instanceof $L.Exception){let e=$e51;{Worker.serious$1(e);
}
}else throw $e51;}
}Worker.tell$0();
if(((p.contains$1("apiKey")&&!Core._keyRefused)&&Worker.checking$2(p,now))){(await Worker.sale$5(p,core,p.getString$2("dealCode",""),true,now));
}let ask=Scanner.league$1(c).optJSONArray$1("ask");
let first=(Worker._leagueFirst||((ask!==null)&&(ask.length$0()>0)));
if(first){(await Worker.league$4(c,core,me,hard));
}Worker._doing="Checking battles\u2026";
let battles=null;
let read=0;
try{read=$L.System.currentTimeMillis$0();
battles=(await core.battles$2((await Scanner.countries$3(c,core,read)),read));
Scanner.saveBattles$3(p,battles,read);
Worker.tell$0();
try{(await Scanner.readBonuses$5(p,core,battles,me,read));
}
catch($e52){$e52=$J.ex($e52);if($e52 instanceof $L.Exception){let e=$e52;{Worker.serious$1(e);
}
}else throw $e52;}
Worker._lists=new Worker$Lists().$c$2(p,battles);
Worker.tell$0();
let within=p.getInt$2("filterCloses",60);
let bad=(await Worker._lists.read$8(c,core,user,read,(Worker.inFront$0()?within:60),hard,started,progress));
p.edit$0().putString$2("badSnipes",bad).apply$0();
}
catch($e53){$e53=$J.ex($e53);if($e53 instanceof $L.Exception){let e=$e53;{Worker.serious$1(e);
p.edit$0().putString$2("badSnipes",("Could not load the prizes: "+Worker.why$1(e))).apply$0();
}
}else throw $e53;}
finally{Worker._lists=null;
}
Worker._doing="Updating";
Worker.tell$0();
now=$L.System.currentTimeMillis$0();
if((!Worker.enough$1(started)&&((!p.contains$1("upgrades")||Worker.due$5(p.getLong$2("recipesAt",0),now,false,86400,86400))))){try{p.edit$0().putString$2("recipes",(await core.recipes$0()).toString$0()).putString$2("upgrades",(await core.upgradeCosts$0()).toString$0()).putLong$2("recipesAt",now).apply$0();
}
catch($e54){$e54=$J.ex($e54);if($e54 instanceof $L.Exception){let e=$e54;{Worker.serious$1(e);
p.edit$0().putString$2("badGoods",("Could not load recipes: "+Worker.why$1(e))).apply$0();
}
}else throw $e54;}
}if((!Worker.enough$1(started)&&((Worker.due$5(p.getLong$2("factoriesAt",0),now,hard,3600,3600)||($S.contains$1(p.getString$2("factories",""),"itemCode")&&!$S.contains$1(p.getString$2("factories",""),"concrete\":")))))){try{p.edit$0().putString$2("factories",(await core.factories$2(user,now)).toString$0()).putLong$2("factoriesAt",now).remove$1("badFactories").apply$0();
}
catch($e55){$e55=$J.ex($e55);if($e55 instanceof $L.Exception){let e=$e55;{Worker.serious$1(e);
p.edit$0().putString$2("badFactories",("Could not load your factories: "+Worker.why$1(e))).apply$0();
}
}else throw $e55;}
}Worker.tell$0();
if(((battles!==null)&&!Worker.enough$1(started))){(await Scanner.scan$4(c,core,battles,read));
try{(await Scanner.followFights$5(c,core,user,battles,$L.System.currentTimeMillis$0()));
}
catch($e56){$e56=$J.ex($e56);if($e56 instanceof $L.Exception){let e=$e56;{Worker.serious$1(e);
}
}else throw $e56;}
Worker.tell$0();
}
if((!first&&!Worker.enough$1(started))){(await Worker.league$4(c,core,me,hard));
}if((p.contains$1("apiKey")&&!Core._keyRefused)){(await Worker.withKey$4(c,core,user,started));
}Worker._cut=Worker.enough$1(started);
said=("Last loaded at "+Scanner.time$1($L.System.currentTimeMillis$0()));
}
catch($e57){$e57=$J.ex($e57);if($e57 instanceof Worker$Stopped){let e=$e57;{Worker._cut=true;
said=(("Paused at "+Scanner.time$1($L.System.currentTimeMillis$0()))+" because the phone stopped it");
}
}else if($e57 instanceof $L.Exception){let e=$e57;{Worker._cut=!Worker.inFront$0();
said=((("Stopped at "+Scanner.time$1($L.System.currentTimeMillis$0()))+": ")+Worker.why$1(e));
}
}else throw $e57;}
Worker._done=(Worker._cut?0:$L.System.currentTimeMillis$0());
Worker._doing="";
if(!opened){let today=new $L.SimpleDateFormat().$c("yyyy-MM-dd",$L.Locale.ENGLISH).format$1(new $L.Date().$c(started));
let used=(((($S.equals$1(today,p.getString$2("usedDay",""))?p.getLong$2("used",0):0))+Core._received.get$0())-bytes);
p.edit$0().putString$2("loadSaid",said).putString$2("usedDay",today).putLong$2("used",used).apply$0();
}
$L.Widget.update$1(c);
Worker.tell$0();
}
static due$5(at,now,hard,open$,closed){return ((now-at)>(((hard?5:(Worker.inFront$0()?open$:closed)))*1000));
}
static async league$4(c,core,me,hard){let now=$L.System.currentTimeMillis$0();
let o=Scanner.league$1(c);
let ask=o.optJSONArray$1("ask");
let rivals=o.optJSONArray$1("rivals");
if(((me===null)||(rivals===null))){return;
}let fresh=((ask!==null)&&(ask.length$0()>0));
let every=((((Core.weekStart$1(now)+(7*86400000))-now)<=(6*3600000))?240:3500);
if(fresh){Worker._doing="Finding your league rivals";
Worker.tell$0();
let lost=new $L.JSONArray().$c();
let later=new $L.JSONArray().$c();
for(let i=0;(i<ask.length$0());i++){let r=null;
try{r=(await core.rival$1(ask.getString$1(i)));
if((r===null)){lost.put$1(ask.getString$1(i));
}}
catch($e58){$e58=$J.ex($e58);if($e58 instanceof Core$NotFound){let e=$e58;{lost.put$1(ask.getString$1(i));
}
}else if($e58 instanceof $L.Exception){let e=$e58;{Worker.serious$1(e);
later.put$1(ask.getString$1(i));
}
}else throw $e58;}
let twice=((r!==null)&&$S.equals$1(r[0],me._id));
for(let j=0;((r!==null)&&(j<rivals.length$0()));j++){twice=!!(twice|$S.equals$1(rivals.getJSONObject$1(j).getString$1("id"),r[0]));
}if(((r!==null)&&!twice)){rivals.put$1(new $L.JSONObject().$c().put$2("id",r[0]).put$2("name",r[1]));
}}
{let now2=Scanner.league$1(c);
if(!$S.equals$1($L.String.valueOf$1(now2.opt$1("ask")),$L.String.valueOf$1(ask))){return;
}Scanner.saveLeague$2(c,now2.put$2("rivals",rivals).put$2("ask",later).put$2("lost",lost));
}
}
else if(!Worker.due$5(o.optLong$1("read"),now,hard,every,every)){return;
}Worker._doing="Reading your league";
let data=((o.optJSONObject$1("data")===null)?new $L.JSONObject().$c():o.getJSONObject$1("data"));
let next=new $L.JSONObject().$c();
let gear=Worker.due$5(o.optLong$1("gearAt"),now,false,((every===240)?3600:21600),((every===240)?3600:21600));
let mine=data.optJSONObject$1(me._id);
next.put$2(me._id,new $L.JSONObject().$c().put$2("r",Core.addWeekReading$3(((mine===null)?null:mine.optJSONArray$1("r")),me._week,now)));
for(let i=0;(i<rivals.length$0());i++){let id=rivals.getJSONObject$1(i).getString$1("id");
let d=((data.optJSONObject$1(id)===null)?new $L.JSONObject().$c():data.getJSONObject$1(id));
try{let r=(await core.player$2(id,now));
d.put$2("p",r.save$0()).put$2("week",r._week).put$2("at",now).put$2("r",Core.addWeekReading$3(d.optJSONArray$1("r"),r._week,now));
if((gear||!d.has$1("gear"))){d.put$2("gear",(await core.worn$1(id)));
}}
catch($e59){$e59=$J.ex($e59);if($e59 instanceof $L.Exception){let e=$e59;{Worker.serious$1(e);
}
}else throw $e59;}
next.put$2(id,d);
}
{let a=Scanner.league$1(c);
if(gear){a.put$2("gearAt",now);
}Scanner.saveLeague$2(c,a.put$2("data",next).put$2("read",now));
}
Scanner.leagueAlerts$2(c,now);
Worker.tell$0();
}
static async withKey$4(c,core,user,started){let p=Scanner.prefs$1(c);
let g=Scanner.log$1(c);
let now=$L.System.currentTimeMillis$0();
if(((!p.contains$1("cookie")&&!$S.equals$1(user,"6b2da80eb8ca7d81c26d4cde"))&&!$S.equals$1(user,p.getString$2("tipsRead","")))){try{let tips=new $L.ArrayList().$c();
(await core.records$4(user,"articleTip",3,tips));
let e=p.edit$0().putString$2("tipsRead",user);
if(Core.tipped$2(tips,user)){e.putString$2("cookie","tipped");
}e.apply$0();
}
catch($e60){$e60=$J.ex($e60);if($e60 instanceof $L.Exception){let e=$e60;{Worker.serious$1(e);
}
}else throw $e60;}
}let money=Scanner.json$2(g,("diary:"+user));
let built=((!p.contains$1("upgrades")||(p.getLong$2("factoriesAt",0)===0))?null:((Scanner.list$2(p,"factories").length$0()===0)?$J.arr([2],0):Books.built$2(Scanner.list$2(p,"factories"),Scanner.json$2(p,"upgrades"))));
if(((built!==null)||money.has$1("books"))){if(((p.getBoolean$2("moneyWanted",false)||((money.optInt$1("v")<3)&&!money.has$1("bad")))||((now-money.optLong$1("tried"))>(60*60000)))){p.edit$0().putBoolean$2("moneyWanted",false).apply$0();
Worker._doing="Reading your money records";
Worker.tell$0();
let o;
try{let all=new $L.ArrayList().$c();
let whole=(await core.moneyRecords$4(user,Core.diarySince$1(money),60,all));
o=Core.addMoney$7(money,all,user,whole,built,Scanner.scrapNow$1(p),now);
if(Core.tipped$2(all,user)){p.edit$0().putString$2("cookie","tipped").apply$0();
}}
catch($e61){$e61=$J.ex($e61);if($e61 instanceof $L.Exception){let e=$e61;{Worker.serious$1(e);
o=money.put$2("bad",("Could not read your money records: "+Worker.why$1(e)));
}
}else throw $e61;}
{g.edit$0().putString$2(("diary:"+user),o.put$2("tried",now).toString$0()).apply$0();
}
Worker.tell$0();
}
}let past=Scanner.json$2(g,("past:"+user));
if(((p.getBoolean$2("pastWanted",false)||(past.optInt$1("tryVer")<5))||(((now-past.optLong$1("at"))>(Math.imul(3,60)*60000))&&((now-past.optLong$1("tried"))>(30*60000))))){p.edit$0().putBoolean$2("pastWanted",false).apply$0();
Worker._doing="Reading your gear records";
Worker.tell$0();
let o;
try{let all=new $L.ArrayList().$c();
let whole=true;
let bare=0;
for(let type of Core._GEAR_RECORDS){whole=!!(whole&(await core.records$4(user,type,20,all)));
}for(let t of all){if(($S.matches$1(t.optString$1("transactionType"),"craftItem|dismantleItem")&&Core.gearIn$1(t).isEmpty$0())){bare++;
}}o=new $L.JSONObject().$c().put$2("at",now).put$2("items",Core.stillOwned$2(all,user)).put$2("n",all.size$0()).put$2("bare",bare).put$2("cut",!whole);
let every=(await core.scrapSales$3(user,5,all));
let f=Core.flips$2(all,user);
let flips=f.put$2("at",now).put$2("cut",((!whole||!every)||f.optBoolean$1("more"))).toString$0();
{g.edit$0().putString$2(("flips:"+user),flips).apply$0();
}
}
catch($e62){$e62=$J.ex($e62);if($e62 instanceof $L.Exception){let e=$e62;{Worker.serious$1(e);
o=past.put$2("bad",("Could not read your records: "+Worker.why$1(e)));
}
}else throw $e62;}
{g.edit$0().putString$2(("past:"+user),o.put$2("tried",now).put$2("tryVer",5).toString$0()).apply$0();
}
Worker.tell$0();
}
if(!Worker.enough$1(started)){(await Worker.hours$3(p,core,started));
}let codes=new $L.LinkedHashSet().$c();
if(Worker.checking$2(p,now)){codes.add$1(p.getString$2("dealCode",""));
}for(let o of Scanner.gear$1(c)){if(Core.comparable$1(o)){codes.add$1(o.optString$1("i"));
}}let mine=new $L.HashSet().$c(codes);
let rows=Scanner.list$2(p,"snipes");
for(let i=0;(i<rows.length$0());i++){codes.add$1(rows.optJSONObject$1(i).optString$1("i"));
}for(let r=6;(r>=1);r--){codes.addAll$1($L.Arrays.asList$1(Core.pieces$1(r)));
}for(let code of codes){if(Worker.enough$1(started)){return;
}if(!(await Worker.sale$5(p,core,code,mine.contains$1(code),now))){return;
}}
}
static async hours$3(p,core,started){let all=Scanner.json$2(p,"hours");
let some=false;
let utc=$L.TimeZone.getDefault$0().getOffset$1(started);
try{for(let r=1;(r<=4);r++){for(let code of Core.pieces$1(r)){let now=$L.System.currentTimeMillis$0();
if(Worker.enough$1(started)){return;
}let last=all.optJSONObject$1("last");
if(((last!==null)&&((now-last.optLong$1(code))<(58*60000)))){continue;
}Worker._doing="Reading gear sales";
let v;
try{v=(await core.sales$2(code,now));
}
catch($e63){$e63=$J.ex($e63);if($e63 instanceof $L.Exception){let e=$e63;{Worker.serious$1(e);
return;
}
}else throw $e63;}
Core.hourly$7(all,code,v._points,v._times,Scanner.scrapNow$1(p),now,utc);
some=true;
}
}}
finally{if(some){p.edit$0().putString$2("hours",all.toString$0()).apply$0();
Worker.tell$0();
}
}
}
static book$2(c,code){if(Worker._booking){return;
}Worker._booking=true;
Worker._badBook="";
let p=Scanner.prefs$1(c);
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){try{Scanner.useKey$1(p);
let core=new Core().$c$1(Core.patient$2(Core._NET,null));
let now=$L.System.currentTimeMillis$0();
let b=(await core.book$2(code,now));
if((p.contains$1("apiKey")&&!Core._keyRefused)){try{(await core.pace$2(b,now));
}
catch($e64){$e64=$J.ex($e64);if($e64 instanceof $L.Exception){let e=$e64;{b._perDay=0;
}
}else throw $e64;}
}p.edit$0().putString$2("book",b.save$0().toString$0()).apply$0();
}
catch($e65){$e65=$J.ex($e65);if($e65 instanceof $L.Exception){let e=$e65;{Worker._badBook=("Could not read the market: "+Worker.why$1(e));
}
}else throw $e65;}
Worker._booking=false;
Worker.tell$0();
}
})().$c()).start$0();
}
static checking$2(p,now){return (Core.isGear$1(p.getString$2("dealCode",""))&&((now-p.getLong$2("dealAt",0))<86400000));
}
static async sale$5(p,core,code,deep,now){let saved=Scanner.json$2(p,"sales");
let one=saved.optJSONObject$1(code);
if(((((one!==null)&&(one.optInt$1("ver")>=3))&&((!deep||one.optBoolean$1("deep"))))&&((now-one.optLong$1("at"))<(Math.imul(((deep?3:12)),60)*60000)))){return true;
}Worker._doing="Reading gear sales";
let v;
try{v=(await core.sales$3(code,(deep?((Core.slot$1(code)===0)?4:2):1),now));
}
catch($e66){$e66=$J.ex($e66);if($e66 instanceof $L.Exception){let e=$e66;{Worker.serious$1(e);
return false;
}
}else throw $e66;}
p.edit$0().putString$2("sales",saved.put$2(code,new $L.JSONObject().$c().put$2("v",v._price).put$2("d",v._perDay).put$2("p",v._points).put$2("at",now).put$2("ver",3).put$2("deep",deep).put$2("b",Core.bargains$5(code,v._points,v._times,Scanner.scrapNow$1(p),now))).toString$0()).apply$0();
Worker.tell$0();
return true;
}
static addRows$5(rows,pool,user,rarity,reach){let held=Core.held$2(pool._ranking,user);
if((held!==null)){rows.add$1(Worker.row$3(pool,held,0));
}for(let z of Core.prizes$5(pool._ranking,user,rarity,reach,pool._whole)){rows.add$1(Worker.row$3(pool,z._code,z._extra));
}}
static row$3(pool,code,extra){return new $L.JSONObject().$c().put$2("k",Scanner.key$1(pool)).put$2("i",code).put$2("d",extra).put$2("w",pool._whole).put$2("c",pool.closesAt$0()).put$2("t",((pool._battle._attacker+" vs ")+pool._battle._defender)).put$2("l",pool._battle.link$0());
}
}
class Worker$Screen extends $L.Object {
}
class Worker$Lists extends $L.Object {
constructor(){super();this._p=null;this._open=null;this._rows=new $L.HashMap().$c();this._reads=null;this._field=null;}
$c$2(p,battles){super.$c();
this._p=p;
this._open=Core.pools$2(battles,0);
let saved=new $L.JSONArray().$c(p.getString$2("snipes","[]"));
let before=new $L.JSONObject().$c(p.getString$2("reads","{}"));
this._reads=new $L.JSONObject().$c();
let pools=new $L.JSONArray().$c();
let marks=Scanner.json$2(p,"marks");
let kept=new $L.JSONObject().$c();
for(let pool of this._open){let k=Scanner.key$1(pool);
pools.put$1(new $L.JSONObject().$c().put$2("k",k).put$2("c",pool.closesAt$0()));
if(marks.has$1(k)){kept.put$2(k,marks.get$1(k));
}if(!before.has$1(k)){continue;
}this._reads.put$2(k,before.getJSONObject$1(k));
let mine=new $L.ArrayList().$c();
for(let i=0;(i<saved.length$0());i++){let o=saved.getJSONObject$1(i);
if($S.equals$1(k,o.optString$1("k"))){mine.add$1(o.put$2("c",pool.closesAt$0()));
}}
this._rows.put$2(k,mine);
}
{p.edit$0().putString$2("pools",pools.toString$0()).putString$2("marks",kept.toString$0()).apply$0();
}
this._field=Scanner.field$2(p,Scanner.player$1(p));
this.save$0();
return this;}
save$0(){let out=new $L.JSONArray().$c();
for(let l of this._rows.values$0()){for(let o of l){out.put$1(o);
}}this._p.edit$0().putString$2("snipes",out.toString$0()).putString$2("reads",this._reads.toString$0()).apply$0();
}
good$4(pool,now,rarity,strict){let o=this._reads.optJSONObject$1(Scanner.key$1(pool));
if((((o===null)||(o.optInt$2("depth",9)>rarity))||(o.optLong$1("reach")<(0.95*Scanner.reach$3(this._p,this._field,pool._battle.link$0()))))){return false;
}let most=Core.goodFor$1((pool.closesAt$0()-now));
return ((now-o.optLong$1("at"))<=((strict?$L.Math.min$2(60000,most):most)));
}
async sameDamage$3(pool,fought,own){let o=this._reads.getJSONObject$1(Scanner.key$1(pool));
if((o.optDouble$2("fought",(-1))===fought)){return true;
}let dealt=(await own.damage$1(pool._battle._id));
let then=o.optDouble$2("mine",0);
if(((then<0)||(((then===0)?(dealt>0):(!pool._whole||($L.Math.abs$1((dealt-then))>=1)))))){return false;
}o.put$2("fought",fought);
return true;
}
async take$6(c,pool,user,rarity,own,fought){(await Scanner.seen$5(c,pool,user,rarity,own));
let l=new $L.ArrayList().$c();
let reach=Scanner.reach$3(this._p,this._field,pool._battle.link$0());
Worker.addRows$5(l,pool,user,rarity,reach);
this._rows.put$2(Scanner.key$1(pool),l);
let mine=0;
for(let e of pool._ranking){if($S.equals$1(e._user,user)){mine=(pool._whole?e._value:(-1));
}}this._reads.put$2(Scanner.key$1(pool),new $L.JSONObject().$c().put$2("at",$L.System.currentTimeMillis$0()).put$2("depth",rarity).put$2("reach",reach).put$2("fought",fought).put$2("mine",mine));
pool._ranking=null;
}
async one$5(c,core,user,battles,link){let rarity=this._p.getInt$2("filterRarity",2);
let fought=Scanner.fought$1(this._p);
let own=Scanner.own$3(c,core,user);
let found=false;
for(let pool of Core.pools$2(battles,0)){if($S.equals$1(pool._battle.link$0(),link)){pool._ranking=(await Scanner.list$8(core,this._p,pool._battle,pool._whole,user,rarity,own,this._field));
(await this.take$6(c,pool,user,rarity,own,fought));
for(let o of this._rows.get$1(Scanner.key$1(pool))){o.put$2("c",pool.closesAt$0());
}found=true;
}
}this.save$0();
return found;
}
async read$8(c,core,user,now,within,strict,started,progress){let rarity=this._p.getInt$2("filterRarity",2);
let fought=Scanner.fought$1(this._p);
let own=Scanner.own$3(c,core,user);
let need=new $L.ArrayList().$c();
for(let pool of this._open){if(((within!==0)&&((pool.closesAt$0()-now)>(within*60000)))){continue;
}if(!this.good$4(pool,now,rarity,strict)){need.add$1(pool);
continue;
}
try{if(!(await this.sameDamage$3(pool,fought,own))){need.add$1(pool);
}}
catch($e67){$e67=$J.ex($e67);if($e67 instanceof Worker$Stopped){let e=$e67;{throw e;
}
}else if($e67 instanceof $L.IOException){let e=$e67;{need.add$1(pool);
}
}else throw $e67;}
}
let failed=0;
let shown=$L.System.currentTimeMillis$0();
try{for(let i=0;(i<need.size$0());i++){if(Worker.enough$1(started)){return "";
}let pool=need.get$1(i);
try{pool._ranking=(await Scanner.list$8(core,this._p,pool._battle,pool._whole,user,rarity,own,this._field));
}
catch($e68){$e68=$J.ex($e68);if($e68 instanceof Worker$Stopped){let e=$e68;{throw e;
}
}else if($e68 instanceof Core$LimitReached){let e=$e68;{if(!Worker.inFront$0()){throw e;
}failed++;
pool._failed=true;
}
}else if($e68 instanceof $L.IOException){let e=$e68;{failed++;
pool._failed=true;
}
}else throw $e68;}
if(!pool._failed){(await this.take$6(c,pool,user,rarity,own,fought));
}if((($L.System.currentTimeMillis$0()-shown)>1500)){shown=$L.System.currentTimeMillis$0();
this.save$0();
Worker.tell$0();
}
progress.at$3((i+1),need.size$0(),pool);
}
}
finally{this.save$0();
}
if((failed===0)){this._p.edit$0().putLong$2("snipesAt",now).apply$0();
return "";
}
if((failed===need.size$0())){return "Could not read the prizes. The app keeps trying.";
}return (((failed+" of ")+need.size$0())+" prize lists could not be read, so some prizes are missing.");
}
}
class Chart extends $L.View {
constructor(){super();this._paint=new $L.Paint().$c(1);this._values=[];this._labels=[];this._bars=false;this._color=0;this._picked=(-1);this._d=0;}
$c$1(c){super.$c(c);
this._d=c.getResources$0().getDisplayMetrics$0().density;
return this;}
show$4(values,labels,bars,color){if(((values.length!==this._values.length)||(bars!==this._bars))){this._picked=(-1);
}this._values=values;
this._labels=labels;
this._bars=bars;
this._color=color;
this.invalidate$0();
}
static number$1(v){let a=$L.Math.abs$1(v);
return ((a>=1000000)?$L.String.format$3($L.Locale.ENGLISH,"%.2fM",[(v/1000000)]):((a>=10000)?$L.String.format$3($L.Locale.ENGLISH,"%.1fK",[(v/1000)]):(((a>=100)||(v===$L.Math.rint$1(v)))?$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[v]):$L.String.format$3($L.Locale.ENGLISH,"%.1f",[v]))));
}
left$0(){return (4*this._d);
}
slot$0(){return (((this.getWidth$0()-(8*this._d)))/$L.Math.max$2(1,this._values.length));
}
onDraw$1(c){let n=this._values.length;
let lo=1.7976931348623157E308;
let hi=(-1.7976931348623157E308);
for(let v of this._values){if(!$L.Double.isNaN$1(v)){lo=$L.Math.min$2(lo,v);
hi=$L.Math.max$2(hi,v);
}
}if(((n===0)||(hi<lo))){return;
}let top$=hi;
let low=lo;
if(this._bars){lo=$L.Math.min$2(0,lo);
hi=$L.Math.max$2(0,hi);
}
if(((hi-lo)<1.0E-9)){hi=(hi+1);
if(!this._bars){lo=(lo-1);
}}
let t=(24*this._d);
let b=(this.getHeight$0()-(22*this._d));
let x0=this.left$0();
let s=this.slot$0();
this._paint.setStyle$1($L.Paint$Style.STROKE);
this._paint.setStrokeWidth$1(this._d);
this._paint.setColor$1((-14800842));
for(let i=0;(i<=3);i++){let y=(t+((((b-t))*i)/3));
c.drawLine$5(x0,y,(this.getWidth$0()-(4*this._d)),y,this._paint);
}
this._paint.setTypeface$1($L.Typeface.create$2("sans-serif-condensed",0));
this._paint.setTextSize$1((12*this.getResources$0().getDisplayMetrics$0().scaledDensity));
if(this._bars){let zero=((b-((((b-t))*((0-lo)))/((hi-lo)))));
this._paint.setStyle$1($L.Paint$Style.FILL);
for(let i=0;(i<n);i++){if(!$L.Double.isNaN$1(this._values[i])){let y=((b-((((b-t))*((this._values[i]-lo)))/((hi-lo)))));
let gap=$L.Math.min$2((3*this._d),(s*0.2));
if(($L.Math.abs$1((y-zero))<this._d)){y=(zero-this._d);
}this._paint.setColor$1(((i===this._picked)?(-1):((this._values[i]<0)?(-887189):this._color)));
c.drawRect$5(((x0+(i*s))+gap),$L.Math.min$2(y,zero),((x0+(((i+1))*s))-gap),$L.Math.max$2(y,zero),this._paint);
}
}}
else {let p=new $L.Path().$c();
let on=false;
let px=0;
let py=0;
for(let i=0;(i<n);i++){if($L.Double.isNaN$1(this._values[i])){on=false;
continue;
}
let x=(x0+(((i+0.5))*s));
let y=((b-((((b-t))*((this._values[i]-lo)))/((hi-lo)))));
if(on){p.lineTo$2(x,y);
}else {p.moveTo$2(x,y);
}on=true;
if(((i===this._picked)||(this._picked<0))){px=x;
py=y;
}
}
this._paint.setStyle$1($L.Paint$Style.STROKE);
this._paint.setStrokeWidth$1((2*this._d));
this._paint.setColor$1(this._color);
c.drawPath$2(p,this._paint);
this._paint.setStyle$1($L.Paint$Style.FILL);
c.drawCircle$4(px,py,(4*this._d),this._paint);
}
this._paint.setStyle$1($L.Paint$Style.FILL);
let chosen=(((this._picked>=0)&&(this._picked<n))&&!$L.Double.isNaN$1(this._values[this._picked]));
this._paint.setColor$1((chosen?(-1):(-7102284)));
c.drawText$4((chosen?((this._labels[this._picked]+": ")+Chart.number$1(this._values[this._picked])):Lang.tr$1(((((this._bars?"Highest ":"High "))+Chart.number$1(top$))+((this._bars?"":(", low "+Chart.number$1(low))))))),x0,(14*this._d),this._paint);
this._paint.setColor$1((-7102284));
c.drawText$4(this._labels[0],x0,(this.getHeight$0()-(5*this._d)),this._paint);
let end=this._labels[(n-1)];
c.drawText$4(end,((this.getWidth$0()-(4*this._d))-this._paint.measureText$1(end)),(this.getHeight$0()-(5*this._d)),this._paint);
}
onTouchEvent$1(e){if(((e.getAction$0()!==0)||(this._values.length===0))){return super.onTouchEvent$1(e);
}let i=$L.Math.max$2(0,$L.Math.min$2((this._values.length-1),$J.toInt(((((e.getX$0()-this.left$0()))/this.slot$0())))));
this._picked=((i===this._picked)?(-1):i);
this.invalidate$0();
return true;
}
}
class Cut extends $L.Drawable {
constructor(){super();this._paint=new $L.Paint().$c(1);this._fill=0;this._line=0;this._edge=0;this._cut=0;this._width=0;}
$c$5(fill,line,edge,cut,width){super.$c();
this._fill=fill;
this._line=line;
this._edge=edge;
this._cut=cut;
this._width=width;
return this;}
draw$1(c){let b=this.getBounds$0();
let h=(this._width/2);
let l=(b.left+h);
let t=(b.top+h);
let r=(b.right-h);
let m=(b.bottom-h);
let k=$L.Math.min$2(this._cut,(((m-t))/2));
let p=new $L.Path().$c();
p.moveTo$2((l+k),t);
p.lineTo$2(r,t);
p.lineTo$2(r,(m-k));
p.lineTo$2((r-k),m);
p.lineTo$2(l,m);
p.lineTo$2(l,(t+k));
p.close$0();
this._paint.setStyle$1($L.Paint$Style.FILL);
this._paint.setColor$1(this._fill);
c.drawPath$2(p,this._paint);
this._paint.setStyle$1($L.Paint$Style.STROKE);
this._paint.setStrokeWidth$1(this._width);
this._paint.setColor$1(this._line);
c.drawPath$2(p,this._paint);
if((this._edge!==0)){this._paint.setStrokeWidth$1((this._width*2));
this._paint.setColor$1(this._edge);
c.drawLine$5(l,m,(r-k),m,this._paint);
}
}
setAlpha$1(a){}
setColorFilter$1(f){}
getOpacity$0(){return (-3);
}
}
class MainActivity$Ask extends $L.AlertDialog$Builder {
$c$1(c){super.$c(c);
return this;}
setTitle$1(t){super.setTitle$1(Lang.tr$1($S.toString$0(t)));
return this;
}
setMessage$1(t){super.setMessage$1(Lang.tr$1($S.toString$0(t)));
return this;
}
setItems$2(t,l){super.setItems$2(t,l);
return this;
}
setNegativeButton$2(t,l){super.setNegativeButton$2(Lang.tr$1($S.toString$0(t)),l);
return this;
}
setPositiveButton$2(t,l){super.setPositiveButton$2(Lang.tr$1($S.toString$0(t)),l);
return this;
}
}
class MainActivity$Words extends $L.TextView {
$c$1(c){super.$c(c);
return this;}
setText$2(t,b){super.setText$2(((typeof t==='string')?Lang.tr$1(t):t),b);
}
}
class Core$LimitReached extends $L.IOException {
constructor(){super();this._waitMs=0;}
$c$1(waitMs){super.$c("Waiting for the game's request limit to reset");
this._waitMs=waitMs;
return this;}
}
class Core$NotFound extends $L.IOException {
$c$0(){super.$c("The game has no such record");
return this;}
}
class Core$KeyNeeded extends $L.IOException {
$c$0(){super.$c("The game refused the request");
return this;}
}
class Worker$Stopped extends $L.IOException {
$c$0(){super.$c("Stopped");
return this;}
}
class MainActivity extends $L.Activity {
constructor(){super();const self$1=this;this._clock=new $L.Handler().$c();this._minute=new (class extends $L.Object {
run$0(){self$1.use$0();
self$1.render$0();
self$1._clock.postDelayed$2(this,30000);
}
})().$c();this._pages=$J.arr([MainActivity._TABS.length],null);this._tabs=$J.arr([MainActivity._TABS.length],null);this._choices=new $L.ArrayList().$c();this._opened=new $L.HashSet().$c();this._list=null;this._battery=null;this._snipes=null;this._goods=null;this._planBox=null;this._factories=null;this._crafting=null;this._tiles=null;this._gearList=null;this._priceList=null;this._logBox=null;this._holding=null;this._leagueBox=null;this._leagueNote=null;this._trainBox=null;this._sellBox=null;this._diaryBox=null;this._flipBox=null;this._dealBox=null;this._floorBox=null;this._missedBox=null;this._scroll=null;this._chart=null;this._graphStyle=null;this._current=0;this._drawn=0;this._waiting=false;this._logChart=null;this._status=null;this._strip=null;this._keyState=null;this._graphNote=null;this._loadState=null;this._playerName=null;this._gearPrices=$J.arr([7],null);this._maxNote=null;this._max=null;this._alertPrice=null;this._addStat=null;this._addCrit=null;this._rivals=null;this._leagueLevel=null;this._dealStat=null;this._dealCrit=null;this._dealAsk=null;this._pastedNote="";this._check=null;this._cookieBox=null;this._since=0;this._asking=false;this._bountyBox=null;this._contractBox=null;this._contractsSaid="";this._readingContracts=false;this._sellAmount=null;this._asked=0;this._staffBox=null;this._keepBox=null;this._trainPanel=null;this._placeBox=null;this._toolBox=null;this._bossBox=null;this._tierBox=null;this._team=null;this._rooms=null;this._teamKey="";this._placed=null;this._placeSaid="";this._inTrainer=null;this._picked=new $L.HashSet().$c();this._whoBox=null;this._planned=null;this._switched=null;this._landed=null;this._steps=null;this._stepSaid="";this._landSaid="";this._lands=null;this._planSaid="";this._planMan=null;this._plan=null;this._planNow=null;this._planDay=null;this._planNowDay=null;this._planTypical=false;this._planFor="";this._volumesSaid="";}
$c$0(){super.$c();
return this;}
dp$1(v){return $L.Math.round$1((v*this.getResources$0().getDisplayMetrics$0().density));
}
text$3(s,size,color){let t=new MainActivity$Words().$c$1(this);
t.setText$1(s);
t.setTextSize$1(size);
t.setTextColor$1(color);
return t;
}
label$3(s,size,color){let t=this.text$3($S.toUpperCase$0(Lang.tr$1(s)),size,color);
t.setTypeface$1($L.Typeface.create$2("sans-serif-condensed",1));
t.setLetterSpacing$1(0.04);
t.setSingleLine$0();
t.setEllipsize$1($L.TextUtils$TruncateAt.END);
return t;
}
number$3(s,size,color){let t=this.text$3(s,size,color);
t.setTypeface$1($L.Typeface.create$2("monospace",1));
t.setSingleLine$0();
return t;
}
box$3(fill,line,edge){return new Cut().$c$5(fill,line,edge,this.dp$1(6),this.dp$1(1));
}
column$0(){let l=new $L.LinearLayout().$c(this);
l.setOrientation$1(1);
return l;
}
across$0(){let l=new $L.LinearLayout().$c(this);
l.setGravity$1(16);
return l;
}
static share$1(weight){return new $L.LinearLayout$LayoutParams().$c(0,(-2),weight);
}
below$1(top$){let p=new $L.LinearLayout$LayoutParams().$c((-1),(-2));
p.topMargin=this.dp$1(top$);
return p;
}
panel$3(parent$,title,color){let l=this.column$0();
l.setBackground$1(this.box$3((-16052458),(-14800842),0));
l.setPadding$4(this.dp$1(12),this.dp$1(10),this.dp$1(12),this.dp$1(12));
parent$.addView$2(l,this.below$1(10));
if((title!==null)){let head=this.across$0();
let tick=new $L.View().$c(this);
tick.setBackgroundColor$1(color);
let tp=new $L.LinearLayout$LayoutParams().$c(this.dp$1(4),this.dp$1(14));
tp.rightMargin=this.dp$1(8);
head.addView$2(tick,tp);
head.addView$2(this.label$3(title,15,(-1643534)),MainActivity.share$1(1));
l.addView$1(head);
this.line$3(l,8,4);
}
return l;
}
line$3(parent$,above,under){let v=new $L.View().$c(this);
v.setBackgroundColor$1((-14800842));
let p=new $L.LinearLayout$LayoutParams().$c((-1),$L.Math.max$2(1,this.dp$1(1)));
p.topMargin=this.dp$1(above);
p.bottomMargin=this.dp$1(under);
parent$.addView$2(v,p);
}
note$3(parent$,s,color){parent$.addView$2(this.text$3(s,13,color),this.below$1(6));
}
button$2(s,l){let b=new $L.Button().$c(this);
b.setText$1($S.toUpperCase$0(Lang.tr$1(s)));
b.setTextSize$1(13);
b.setTextColor$1((-1643534));
b.setTypeface$1($L.Typeface.create$2("sans-serif-condensed",1));
b.setBackground$1(this.box$3((-15591132),(-13417894),0));
b.setMinHeight$1(this.dp$1(48));
b.setMinimumHeight$1(this.dp$1(48));
b.setMinWidth$1(0);
b.setMinimumWidth$1(0);
b.setPadding$4(this.dp$1(12),0,this.dp$1(12),0);
b.setStateListAnimator$1(null);
b.setOnClickListener$1(l);
return b;
}
field$5(value,hint,about,digits,got){const self$1=this;let e=new $L.EditText().$c(this);
e.setInputType$1(2);
e.setFilters$1([new $L.InputFilter$LengthFilter().$c(digits)]);
if((value>0)){e.setText$1($L.String.valueOf$1(value));
}this.style$3(e,hint,about);
if((got!==null)){e.addTextChangedListener$1(new (class extends $L.Object {
beforeTextChanged$4(s,a,b,c){}
onTextChanged$4(s,a,b,c){}
afterTextChanged$1(s){let v=0;
try{v=$L.Integer.parseInt$1($S.trim$0(s.toString$0()));
}
catch($e69){$e69=$J.ex($e69);if($e69 instanceof $L.NumberFormatException){let ignored=$e69;{}
}else throw $e69;}
got.changed$1(v);
}
})().$c());
}return e;
}
style$3(e,hint,about){e.setTextSize$1(15);
e.setTextColor$1((-1643534));
e.setHint$1(Lang.tr$1(hint));
e.setHintTextColor$1((-7102284));
e.setBackground$1(this.box$3((-16381940),(-14800842),0));
e.setPadding$4(this.dp$1(10),0,this.dp$1(10),0);
e.setMinHeight$1(this.dp$1(48));
e.setSingleLine$0();
e.setImeOptions$1(6);
e.setContentDescription$1(Lang.tr$1(about));
}
row$3(parent$,name$,field){let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(52));
r.addView$2(this.text$3(name$,15,(-1643534)),MainActivity.share$1(1));
r.addView$2(field,new $L.LinearLayout$LayoutParams().$c(this.dp$1(150),(-2)));
parent$.addView$2(r,this.below$1(4));
}
named$2(name$,field){let l=this.column$0();
l.addView$1(this.label$3(name$,12,(-7102284)));
l.addView$2(field,this.below$1(2));
return l;
}
choose$8(parent$,name$,names,values,key,start,colors,then){const self$1=this;let p=Scanner.prefs$1(this);
let r=this.across$0();
if((name$!==null)){r.addView$2(this.label$3(name$,12,(-7102284)),new $L.LinearLayout$LayoutParams().$c(this.dp$1(56),(-2)));
}let all=$J.arr([names.length],null);
for(let i=0;(i<names.length);i++){let value=values[i];
let t=this.label$3(names[i],13,(-7102284));
t.setGravity$1(17);
t.setMinHeight$1(this.dp$1(44));
t.setContentDescription$1(Lang.tr$1(((((name$===null)?"":(name$+": ")))+names[i])));
t.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){if((p.getInt$2(key,start)===value)){return;
}p.edit$0().putInt$2(key,value).apply$0();
self$1.render$0();
if((then!==null)){then.run$0();
}}
})().$c());
let lp=MainActivity.share$1(1);
if((i>0)){lp.leftMargin=this.dp$1(4);
}r.addView$2(t,lp);
all[i]=t;
}
parent$.addView$2(r,this.below$1(6));
let paint=new (class extends $L.Object {
run$0(){let v=p.getInt$2(key,start);
for(let i=0;(i<all.length);i++){let on=(values[i]===v);
let color=((colors.length===1)?colors[0]:colors[i]);
all[i].setTextColor$1((on?color:(-7102284)));
all[i].setBackground$1((on?self$1.box$3((((color&16777215))|637534208),color,color):self$1.box$3((-16381940),(-14800842),0)));
all[i].setSelected$1(on);
}
}
})().$c();
this._choices.add$1(paint);
paint.run$0();
}
spinner$4(items,selected,key,values){const self$1=this;let s=new $L.Spinner().$c(this);
let a=new $L.ArrayAdapter().$c(this,17367048,Lang.all$1(items));
a.setDropDownViewResource$1(17367049);
s.setAdapter$1(a);
s.setSelection$1(selected);
s.setOnItemSelectedListener$1(new (class extends $L.Object {
onItemSelected$4(p,v,pos,id){let value=((values===null)?pos:values[pos]);
let sp=Scanner.prefs$1(self$1);
if((sp.contains$1(key)&&(sp.getInt$2(key,0)===value))){return;
}let first=!sp.contains$1(key);
sp.edit$0().putInt$2(key,value).apply$0();
if(!first){self$1.settingsChanged$0();
}}
onNothingSelected$1(p){}
})().$c());
return s;
}
settingsChanged$0(){Scanner.prefs$1(this).edit$0().remove$1("alerted").remove$1("looked").apply$0();
if(Scanner.any$1(this)){Scanner.schedule$2(this,($L.System.currentTimeMillis$0()+5000));
}}
onCreate$1(b){super.onCreate$1(b);
let p=Scanner.prefs$1(this);
Scanner.language$1(p);
if((p.contains$1("foes")||p.contains$1("outsider"))){p.edit$0().remove$1("outsider").remove$1("foes").remove$1("foesAt").remove$1("hitters").remove$1("hittersAt").apply$0();
}this.begin$0();
}
begin$0(){let p=Scanner.prefs$1(this);
Scanner.channel$1(this);
this.draw$0();
this.tab$1(0);
if((($L.Build$VERSION.SDK_INT>=33)&&(this.checkSelfPermission$1("android.permission.POST_NOTIFICATIONS")!==0))){this.requestPermissions$2(["android.permission.POST_NOTIFICATIONS"],1);
}if(Scanner.any$1(this)){Scanner.backup$1(this);
}Scanner.planLoads$1(this);
this.render$0();
if((p.getString$2("userId",null)===null)){this.askName$1(null);
}}
draw$0(){const self$1=this;let p=Scanner.prefs$1(this);
this._choices.clear$0();
let root=this.column$0();
root.setBackgroundColor$1((-16381940));
root.setFocusableInTouchMode$1(true);
let bar=this.column$0();
let half=null;
bar.setPadding$4(this.dp$1(6),this.dp$1(3),this.dp$1(6),this.dp$1(6));
for(let i=0;(i<MainActivity._TABS.length);i++){let n=i;
this._tabs[i]=this.label$3(MainActivity._TABS[i],11,(-7102284));
this._tabs[i].setGravity$1(17);
this._tabs[i].setMinHeight$1(this.dp$1(44));
this._tabs[i].setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){self$1.tab$1(n);
}
})().$c());
if(((i%5)===0)){half=this.across$0();
bar.addView$2(half,this.below$1(3));
}
let lp=MainActivity.share$1(1);
if(((i%5)>0)){lp.leftMargin=this.dp$1(3);
}this._tabs[i].setContentDescription$1(Lang.tr$1(MainActivity._TABS[i]));
half.addView$2(this._tabs[i],lp);
this._pages[i]=this.column$0();
}
root.addView$1(bar);
let top$=this.across$0();
top$.setPadding$4(this.dp$1(10),0,this.dp$1(6),this.dp$1(4));
let said=this.column$0();
this._strip=this.text$3("",14,(-1643534));
this._strip.setTypeface$1($L.Typeface.create$2("sans-serif-condensed",1));
said.addView$1(this._strip);
this._status=this.text$3("",12,(-7102284));
this._status.setMaxLines$1(3);
said.addView$1(this._status);
top$.addView$2(said,MainActivity.share$1(1));
this._check=this.button$2("Refresh",new (class extends $L.Object {
onClick$1(v){self$1.save$0();
self$1.reread$1(true);
}
})().$c());
top$.addView$2(this._check,new $L.LinearLayout$LayoutParams().$c((-2),(-2)));
root.addView$1(top$);
this.line$3(root,2,0);
this._cookieBox=this.column$0();
this._cookieBox.setPadding$4(this.dp$1(10),0,this.dp$1(10),0);
this._asking=false;
root.addView$1(this._cookieBox);
this._scroll=new $L.ScrollView().$c(this);
let all=this.column$0();
all.setPadding$4(this.dp$1(10),0,this.dp$1(10),this.dp$1(28));
for(let page of this._pages){all.addView$1(page);
}this._scroll.addView$1(all);
root.addView$2(this._scroll,new $L.LinearLayout$LayoutParams().$c((-1),0,1));
this.buildSnipes$1(p);
let whose=this.panel$3(this._pages[1],null,0);
this.choose$8(whose,null,["My country and allies","World"],[0,1],"battlesAll",0,[(-887189)],null);
this._list=this.column$0();
this._pages[1].addView$1(this._list);
this._bountyBox=this.column$0();
this._contractBox=this.column$0();
this.panel$3(this._pages[2],"Open bounties",(-12723049)).addView$1(this._bountyBox);
this.panel$3(this._pages[2],"Contracts for units",(-10836491)).addView$1(this._contractBox);
this.buildLeague$1(p);
this.buildGear$1(p);
this.buildGrowth$0();
this.buildSell$1(p);
this.buildDiary$1(p);
this._factories=this.column$0();
this._goods=this.column$0();
this._pages[6].addView$1(this._factories);
this.buildTrainer$1(p);
this.buildBuilder$1(p);
this.buildPriceAlerts$1(p);
this._pages[6].addView$1(this._goods);
this.buildSettings$1(p);
this.setContentView$1(root);
this._drawn=1;
}
buildSnipes$1(p){const self$1=this;this._battery=this.panel$3(this._pages[0],"Battery saving is on",(-887189));
this.note$3(this._battery,"Your phone may hold back background loading and alerts. Set this app's battery use to Unrestricted.",(-1643534));
let two=this.across$0();
two.addView$2(this.button$2("Open settings",new (class extends $L.Object {
onClick$1(v){self$1.appSettings$0();
}
})().$c()),MainActivity.share$1(1));
let gap=MainActivity.share$1(1);
gap.leftMargin=this.dp$1(8);
two.addView$2(this.button$2("Not now",new (class extends $L.Object {
onClick$1(v){p.edit$0().putBoolean$2("batteryHidden",true).apply$0();
self$1.render$0();
}
})().$c()),gap);
this._battery.addView$2(two,this.below$1(8));
let reread=new (class extends $L.Object {
run$0(){self$1.reread$1(false);
}
})().$c();
this._holding=this.column$0();
this._pages[0].addView$1(this._holding);
let f=this.panel$3(this._pages[0],null,0);
if(!p.contains$1("lighter")){p.edit$0().putBoolean$2("lighter",true).putInt$2("filterCloses",60).apply$0();
}if(!p.contains$1("few")){p.edit$0().putBoolean$2("few",true).putInt$2("hits",3).putInt$2("filterCloses",60).apply$0();
}let known=false;
for(let v of MainActivity._CLOSES){known=!!(known|(v===p.getInt$2("filterCloses",60)));
}if(!known){p.edit$0().putInt$2("filterCloses",60).apply$0();
}this.choose$8(f,"Prizes",["Any","Rare+","Epic+","Leg+","Myth"],[2,3,4,5,6],"filterRarity",2,[(-1643534),(-10836491),(-4160260),(-1001909),(-887189)],reread);
this.choose$8(f,"Closes",["Any","5m","15m","30m","1h"],MainActivity._CLOSES,"filterCloses",60,[(-1001909)],reread);
this.choose$8(f,"Sort",["Value","Least dmg","Soonest"],[0,1,2],"filterSort",0,[(-1001909)],null);
let boxes=this.across$0();
let right=MainActivity.share$1(1);
right.leftMargin=this.dp$1(8);
boxes.addView$2(this.named$2("Most damage",this.field$5(p.getInt$2("filterDamage",0),"No limit","Most damage needed",9,new (class extends $L.Object {
changed$1(v){p.edit$0().putInt$2("filterDamage",v).apply$0();
self$1.renderSnipes$2(p,Scanner.player$1(p));
}
})().$c())),MainActivity.share$1(1));
boxes.addView$2(this.named$2("Health to spend",this.field$5(p.getInt$2("planHealth",0),"What I have","Health to spend",4,new (class extends $L.Object {
changed$1(v){p.edit$0().putInt$2("planHealth",v).apply$0();
self$1.renderSnipes$2(p,Scanner.player$1(p));
}
})().$c())),right);
f.addView$2(boxes,this.below$1(8));
let plan=this.panel$3(this._pages[0],"Best plan for your health",(-12723049));
this._planBox=this.column$0();
plan.addView$1(this._planBox);
this._snipes=this.column$0();
this._pages[0].addView$1(this._snipes);
}
buildGrowth$0(){this._tiles=this.column$0();
this._pages[5].addView$1(this._tiles);
let l=this.panel$3(this._pages[5],"Snipe profit",(-1001909));
this.choose$8(l,null,["Today","24 h","7 days","30 days","All"],[(-1),1,7,30,0],"logDays",7,[(-1001909)],null);
this.choose$8(l,null,["Bars","Running total"],[0,1],"logLine",0,[(-1643534)],null);
this._logChart=new Chart().$c$1(this);
l.addView$2(this._logChart,new $L.LinearLayout$LayoutParams().$c((-1),this.dp$1(170)));
this._logBox=this.column$0();
l.addView$1(this._logBox);
let g=this.panel$3(this._pages[5],"Growth over time",(-12723049));
this.choose$8(g,null,["Income","Worth","Damage","XP","Works"],[0,1,2,3,4],"graph",0,MainActivity._GRAPH_COLOR,null);
this.choose$8(g,null,["24 h","7 days","30 days","All"],[1,7,30,0],"graphDays",7,[(-1643534)],null);
this._graphStyle=this.column$0();
this.choose$8(this._graphStyle,null,["Bars","Running total"],[0,1],"graphLine",0,[(-1643534)],null);
g.addView$1(this._graphStyle);
this._chart=new Chart().$c$1(this);
g.addView$2(this._chart,new $L.LinearLayout$LayoutParams().$c((-1),this.dp$1(210)));
this._graphNote=this.text$3("",13,(-7102284));
g.addView$2(this._graphNote,this.below$1(6));
}
buildSettings$1(p){const self$1=this;let page=this._pages[9];
let who=this.panel$3(page,"Player",(-10836491));
this._playerName=this.text$3("",16,(-1643534));
who.addView$1(this._playerName);
who.addView$2(this.button$2("Change player",new (class extends $L.Object {
onClick$1(v){self$1.askName$1(null);
}
})().$c()),this.below$1(8));
let tongue=this.panel$3(page,"Language",(-1001909));
this.choose$8(tongue,null,["English","Portugu\u00eas"],[0,1],"language",(Lang._pt?1:0),[(-1001909)],new (class extends $L.Object {
run$0(){self$1.save$0();
Scanner.language$1(p);
self$1.draw$0();
self$1.tab$1(9);
self$1.render$0();
$L.Widget.update$1(self$1);
}
})().$c());
let view=this.panel$3(page,"Tabs",(-10836491));
this.choose$8(view,null,["All","Simple"],[0,1],"simple",0,[(-10836491)],new (class extends $L.Object {
run$0(){self$1.tab$1(9);
}
})().$c());
this.note$3(view,"Simple shows only Snipes, Battles, Growth and Settings. Nothing is deleted, and alerts stay as you set them.",(-7102284));
let open$=this.panel$3(page,"Update while the app is open",(-12723049));
this.choose$8(open$,null,["5m","15m","1h","Never"],[5,15,60,0],"pace",Worker._usual,[(-12723049)],new (class extends $L.Object {
run$0(){Worker.paced$0();
}
})().$c());
this.note$3(open$,"How often battles and prizes are read by themselves. Coming back to the app before that reads only your health. Press Refresh before you snipe, because prizes move. Alerts keep their own checks.",(-7102284));
let load=this.panel$3(page,"Load data while the app is closed",(-12723049));
this.choose$8(load,null,["Off","Wi-Fi only","Wi-Fi and data"],[0,1,2],"load",1,[(-12723049)],new (class extends $L.Object {
run$0(){Scanner.planLoads$1(self$1);
}
})().$c());
this.note$3(load,"About every 15 minutes the app slowly reads what needs it: prizes, your battles, factories and figures. Android decides the exact times and waits longer while the phone sleeps.",(-7102284));
this._loadState=this.text$3("",13,(-1643534));
load.addView$2(this._loadState,this.below$1(6));
let set=this.panel$3(page,"Alerts",(-1001909));
this.row$3(set,"Before battles close",this.toggle$3("on",true,"Tell me before battles close"));
this.row$3(set,"When a prize I hold is in danger or lost",this.toggle$3("slip",true,"Tell me when a prize I hold is in danger or lost"));
this.row$3(set,"When I may lose, or lose, my league place",this.toggle$3("league",true,"Tell me when I may lose or lose my league place"));
this.row$3(set,"When a bar is about to fill",this.toggle$3("barsFull",true,"Tell me when health, energy or hunger is about to fill"));
this.row$3(set,"When factory storage fills",this.toggle$3("storageFull",true,"Tell me two hours before factory storage is full"));
this.row$3(set,"When a bounty makes your hits pay for themselves",this.toggle$3("bounty",true,"Tell me when a bounty makes my hits pay for themselves"));
this.row$3(set,"When steel or another good starts to beat its raw material",this.toggle$3("flip",true,"Tell me when a finished good starts or stops beating its raw material"));
this.line$3(set,6,2);
let leadNames=$J.arr([MainActivity._LEADS.length],null);
let li=2;
for(let i=0;(i<MainActivity._LEADS.length);i++){leadNames[i]=(MainActivity._LEADS[i]+" min");
if((MainActivity._LEADS[i]===p.getInt$2("lead",20))){li=i;
}}
this.row$3(set,"How long before closing",this.spinner$4(leadNames,li,"lead",MainActivity._LEADS));
this._max=this.field$5(Scanner.few$1(p),"3","Most hits I will spend",3,null);
this.row$3(set,"Most hits I will spend",this._max);
this._max.addTextChangedListener$1(new (class extends $L.Object {
beforeTextChanged$4(s,x,y,z){}
onTextChanged$4(s,x,y,z){}
afterTextChanged$1(s){if((self$1._maxNote!==null)){self$1.limit$1(p);
}}
})().$c());
this._maxNote=this.text$3("",12,(-7102284));
set.addView$1(this._maxNote);
this.row$3(set,"Lowest prize",this.spinner$4(["Uncommon","Rare","Epic","Legendary","Mythic"],(p.getInt$2("rarity",2)-2),"rarity",[2,3,4,5,6]));
this.row$3(set,"Quiet hours",this.spinner$4(["Off","23:00 to 07:00","00:00 to 08:00","01:00 to 09:00"],p.getInt$2("quiet",0),"quiet",null));
let test=this.button$2("Send a test alert",null);
test.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){let c=self$1;
if((($L.Build$VERSION.SDK_INT>=33)&&(self$1.checkSelfPermission$1("android.permission.POST_NOTIFICATIONS")!==0))){self$1.say$1("Notifications are blocked. Allow them for Loot Alerts in the app settings.");
self$1.open$1(new $L.Intent().$c("android.settings.APPLICATION_DETAILS_SETTINGS",$L.Uri.parse$1(("package:"+self$1.getPackageName$0()))));
return;
}
let link="https://app.warera.io";
try{link=new $L.JSONArray().$c(p.getString$2("list","[]")).getJSONObject$1(0).getString$1("l");
}
catch($e70){$e70=$J.ex($e70);if($e70 instanceof $L.JSONException){let ignored=$e70;{}
}else throw $e70;}
Scanner.show$8(c,"closing",7,"Test alert","Tap to open the battle that closes next",("Real alerts name the prize and the damage needed."+(((Scanner.player$1(p)===null)?"":("\n"+Scanner.usual$2(p,Scanner.player$1(p)).spread$0())))),link,(10*60000));
}
})().$c());
set.addView$2(test,this.below$1(8));
let keys=this.panel$3(page,"API key (optional)",(-4160260));
this.note$3(keys,"Reads real gear sales, and your own records of gear won, bought, crafted, sold and scrapped. It may also raise the request limit. It stays on this phone and is sent only to War Era.",(-7102284));
let key=new $L.EditText().$c(this);
key.setInputType$1(((1|128)|524288));
this.style$3(key,"Paste your key","API key");
key.setSaveEnabled$1(false);
keys.addView$2(key,this.below$1(8));
let keyRow=this.across$0();
let saveKey=this.button$2("Test and save",null);
let dropKey=this.button$2("Remove key",null);
keyRow.addView$2(saveKey,MainActivity.share$1(1));
let gap=MainActivity.share$1(1);
gap.leftMargin=this.dp$1(8);
keyRow.addView$2(dropKey,gap);
keys.addView$2(keyRow,this.below$1(8));
this._keyState=this.text$3("",14,(-1643534));
keys.addView$2(this._keyState,this.below$1(6));
dropKey.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){p.edit$0().remove$1("apiKey").remove$1("sales").apply$0();
Scanner.useKey$1(p);
key.setText$1("");
self$1.render$0();
}
})().$c());
saveKey.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){const self$2=this;let k=$S.trim$0(key.getText$0().toString$0());
if(!Core.validKey$1(k)){self$1._keyState.setText$1("That does not look like a key. Copy it again from the game.");
return;
}
saveKey.setEnabled$1(false);
self$1._keyState.setText$1("Testing the key\u2026");
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$3=this;let said;
Core._apiKey=k;
Core._keyRefused=false;
try{(await new Core().$c$1(Core._NET).sales$2("gun",$L.System.currentTimeMillis$0()));
if(Core._keyRefused){throw new Core$KeyNeeded().$c$0();
}p.edit$0().putString$2("apiKey",k).putBoolean$2("pastWanted",true).apply$0();
said=null;
}
catch($e71){$e71=$J.ex($e71);if($e71 instanceof Core$KeyNeeded){let e=$e71;{said="The game refused this key, so it was not saved.";
}
}else if($e71 instanceof $L.Exception){let e=$e71;{said="Could not test the key, so it was not saved. Check your connection and try again.";
}
}else throw $e71;}
Scanner.useKey$1(p);
let message=said;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){saveKey.setEnabled$1(true);
if((message===null)){key.setText$1("");
self$1.render$0();
self$1.reread$1(false);
}
else {self$1._keyState.setText$1(message);
}}
})().$c());
}
})().$c()).start$0();
}
})().$c());
let gear=this.panel$3(page,"Gear prices, in coins",(-1001909));
this.note$3(gear,"Used to sort snipes by value when a piece has no recent sale. Empty follows the market: with an API key, the average of the latest sales. Type a price to use your own.",(-7102284));
for(let k=2;(k<=6);k++){let rarity=k;
let e=this.field$5(0,"Unknown",(Core._RARITY[k]+" price"),9,null);
e.setInputType$1((2|8192));
if(Scanner.gearPriceSet$2(p,k)){e.setText$1(MainActivity.close$1(Scanner.setPrice$2(p,k)));
}e.addTextChangedListener$1(new (class extends $L.Object {
beforeTextChanged$4(s,x,y,z){}
onTextChanged$4(s,x,y,z){}
afterTextChanged$1(s){let v=MainActivity.typed$1(e);
let to=p.edit$0().remove$1(("gear"+rarity));
if((v>0)){to.putFloat$2(("gearPrice"+rarity),v).apply$0();
}else {to.remove$1(("gearPrice"+rarity)).apply$0();
}}
})().$c());
this._gearPrices[k]=e;
this.row$3(gear,Core._RARITY[k],e);
}
gear.addView$2(this.button$2("Open the simulator",new (class extends $L.Object {
onClick$1(v){self$1.open$1(new $L.Intent().$c("android.intent.action.VIEW",$L.Uri.parse$1("https://sim.warera.app/battleintel")));
}
})().$c()),this.below$1(8));
let copy=this.panel$3(page,"Copy to another device",(-12723049));
this.note$3(copy,"Save a file here, send it to your computer or phone, and open it there on this same screen. It holds your settings, growth history, battle log, gear you added and this week's league names. Your API key is not in it.",(-7102284));
let copyRow=this.across$0();
copyRow.addView$2(this.button$2("Save a copy",new (class extends $L.Object {
onClick$1(v){self$1.save$0();
self$1.saveCopy$0();
}
})().$c()),MainActivity.share$1(1));
let apart=MainActivity.share$1(1);
apart.leftMargin=this.dp$1(8);
copyRow.addView$2(this.button$2("Open a copy",new (class extends $L.Object {
onClick$1(v){self$1.openCopy$0();
}
})().$c()),apart);
copy.addView$2(copyRow,this.below$1(8));
let about=this.panel$3(page,"About these numbers",(-7102284));
this.note$3(about,"Hits are an average of your attack, precision and crits, with no battle bonus counted, so you may need fewer. Closing times are the earliest possible: a round runs longer if the losing side scores. Your growth history is kept only on this phone, and removing the app deletes it.",(-7102284));
this.note$3(about,"Loot Alerts is unofficial. It uses the game's public data and never signs in.",(-7102284));
about.addView$2(this.button$2("Battery and app settings",new (class extends $L.Object {
onClick$1(v){self$1.appSettings$0();
}
})().$c()),this.below$1(8));
let coffee=this.panel$3(page,"Buy the dev a cookie",(-1001909));
this.note$3(coffee,"Loot Alerts is free. If it helped you, you can tip its article in the game with your coins. Tips unlock nothing.",(-7102284));
coffee.addView$2(this.button$2("Open the tip page",this.opens$1(("https://capitaobanano.github.io/loot-alerts/tip.html"+((Lang._pt?"?pt":""))))),this.below$1(8));
}
saveCopy$0(){if((Scanner.prefs$1(this).getString$2("userId",null)===null)){this.askName$1(null);
return;
}
this.ask$2(new $L.Intent().$c("android.intent.action.CREATE_DOCUMENT").setType$1("application/json").putExtra$2("android.intent.extra.TITLE",MainActivity.copyName$0()),21);
}
static copyName$0(){return (("loot-alerts-"+new $L.SimpleDateFormat().$c("yyyy-MM-dd",$L.Locale.ENGLISH).format$1(new $L.Date().$c()))+".json");
}
openCopy$0(){this.ask$2(new $L.Intent().$c("android.intent.action.OPEN_DOCUMENT").setType$1("*/*"),22);
}
ask$2(i,what){try{this.startActivityForResult$2(i.addCategory$1("android.intent.category.OPENABLE"),what);
}
catch($e72){$e72=$J.ex($e72);if($e72 instanceof $L.ActivityNotFoundException){let e=$e72;{this.say$1("This phone has no app for choosing files");
}
}else throw $e72;}
}
say$1(s){$L.Toast.makeText$3(this,Lang.tr$1(s),1).show$0();
}
onActivityResult$3(what,how,got){super.onActivityResult$3(what,how,got);
let at=(((how===(-1))&&(got!==null))?got.getData$0():null);
if((at===null)){return;
}try{if((what===21)){let out=this.getContentResolver$0().openOutputStream$2(at,"wt");
try{out.write$1($S.getBytes$1(this.copyText$0(),"UTF-8"));
}
finally{out.close$0();
}
this.say$1("Copy saved. Open it on the other device in Settings.");
}
else if((what===22)){let in$=this.getContentResolver$0().openInputStream$1(at);
let all=new $L.ByteArrayOutputStream().$c();
try{let b=$J.arr([16384],0);
for(let n;(((n=in$.read$1(b))>0)&&(all.size$0()<5000000));){all.write$3(b,0,n);
}}
finally{in$.close$0();
}
this.useCopy$1(all.toString$1("UTF-8"));
}
}
catch($e73){$e73=$J.ex($e73);if($e73 instanceof $L.Exception){let e=$e73;{this.say$1(((what===21)?"The copy could not be saved there. Try another folder.":"That file could not be read."));
}
}else throw $e73;}
}
copyText$0(){return Copy.make$2(this,$L.System.currentTimeMillis$0()).toString$0();
}
useCopy$1(text){const self$1=this;let o;
try{o=Copy.read$1(text);
}
catch($e74){$e74=$J.ex($e74);if($e74 instanceof $L.JSONException){let e=$e74;{this.say$1("That is not a copy from Loot Alerts. Its name starts with loot-alerts and ends in .json.");
return;
}
}else throw $e74;}
let growth=o.optJSONArray$1("growth");
let fights=o.optJSONObject$1("fights");
let mine=Scanner.prefs$1(this).getString$2("userId","");
let name$=o.optString$1("name");
new MainActivity$Ask().$c$1(this).setTitle$1("Use this copy?").setMessage$1((((((((((("From "+name$)+", saved ")+new $L.SimpleDateFormat().$c("d MMM HH:mm",Lang.locale$0()).format$1(new $L.Date().$c(o.optLong$1("at"))))+", with ")+(((growth===null)?0:growth.length$0())))+" growth readings and ")+(((fights===null)?0:fights.length$0())))+" battles.\n\n")+((($S.isEmpty$0(mine)||$S.equals$1(mine,o.optString$1("user")))?"":(((("The app will then follow "+name$)+" instead of ")+Scanner.prefs$1(this).getString$2("name",""))+".\n\n"))))+"Its settings replace the ones here. Its history is added to what is already here.")).setNegativeButton$2("Cancel",null).setPositiveButton$2("Use it",new (class extends $L.Object {
onClick$2(d,w){self$1.takeCopy$1(o);
}
})().$c()).show$0();
}
takeCopy$1(o){try{Copy.use$3(this,o,$L.System.currentTimeMillis$0());
}
catch($e75){$e75=$J.ex($e75);if($e75 instanceof $L.JSONException){let e=$e75;{this.say$1("Part of that copy is damaged, so not all of it was taken.");
}
}else throw $e75;}
this._max.setText$1($L.String.valueOf$1(Scanner.few$1(Scanner.prefs$1(this))));
this.recreate$0();
}
toggle$3(key,start,about){const self$1=this;let p=Scanner.prefs$1(this);
let sw=new $L.Switch().$c(this);
sw.setMinHeight$1(this.dp$1(48));
sw.setContentDescription$1(Lang.tr$1(about));
sw.setChecked$1(p.getBoolean$2(key,start));
sw.setOnCheckedChangeListener$1(new (class extends $L.Object {
onCheckedChanged$2(v,on){p.edit$0().putBoolean$2(key,on).apply$0();
if(Scanner.any$1(self$1)){Scanner.start$1(self$1);
}else {Scanner.stop$1(self$1);
}self$1.render$0();
}
})().$c());
return sw;
}
appSettings$0(){this.open$1(new $L.Intent().$c("android.settings.APPLICATION_DETAILS_SETTINGS",$L.Uri.parse$1(("package:"+this.getPackageName$0()))));
}
open$1(i){try{this.startActivity$1(i);
}
catch($e76){$e76=$J.ex($e76);if($e76 instanceof $L.ActivityNotFoundException){let e=$e76;{this.say$1("No app can open this");
}
}else throw $e76;}
}
opens$1(link){const self$1=this;return new (class extends $L.Object {
onClick$1(v){self$1.open$1(new $L.Intent().$c("android.intent.action.VIEW",$L.Uri.parse$1(link)));
}
})().$c();
}
limit$1(p){let me=Scanner.player$1(p);
let n=$J.toInt(MainActivity.typed$1(this._max));
if((me===null)){this._maxNote.setText$1("");
return;
}
let unit=$L.Math.round$1(Scanner.unitBonus$1(p));
me=Scanner.usual$2(p,me);
this._maxNote.setText$1(((((("For you about "+Core.need$1($L.Math.round$1(((((n>0)?n:Scanner.few$1(p)))*me.perHit$0()))))+" damage")+(((unit>0)?((", with the "+unit)+"% of your unit's headquarters. Each battle adds its own bonus to that"):"")))+". ")+me.spread$0()));
}
save$0(){let p=Scanner.prefs$1(this);
let m;
try{m=$L.Math.max$2(1,$L.Math.min$2(999,$L.Integer.parseInt$1($S.trim$0(this._max.getText$0().toString$0()))));
}
catch($e77){$e77=$J.ex($e77);if($e77 instanceof $L.NumberFormatException){let e=$e77;{m=3;
}
}else throw $e77;}
if((m!==Scanner.few$1(p))){p.edit$0().putInt$2("hits",m).apply$0();
this.settingsChanged$0();
}
this._max.setText$1($L.String.valueOf$1(m));
}
askName$1(problem){const self$1=this;let in$=new $L.EditText().$c(this);
in$.setSingleLine$0();
in$.setInputType$1((1|524288));
in$.setText$1(Scanner.prefs$1(this).getString$2("name",""));
in$.setHint$1(Lang.tr$1("Exactly as in the game"));
in$.setSelection$1(in$.length$0());
in$.setContentDescription$1(Lang.tr$1("Your name in the game"));
let box=new $L.FrameLayout().$c(this);
box.setPadding$4(this.dp$1(20),this.dp$1(8),this.dp$1(20),0);
box.addView$1(in$);
new MainActivity$Ask().$c$1(this).setTitle$1("Your name in the game").setMessage$1(((problem===null)?"The app reads your public stats to work out how much damage and how many hits each prize needs.":problem)).setView$1(box).setNegativeButton$2("Cancel",null).setPositiveButton$2("Find me",new (class extends $L.Object {
onClick$2(d,w){let name$=$S.trim$0(in$.getText$0().toString$0());
if(($S.length$0(name$)<2)){self$1.askName$1("Type at least 2 letters.");
}else {self$1.find$1(name$);
}}
})().$c()).show$0();
}
find$1(name$){const self$1=this;this._status.setText$1((("Looking for "+name$)+"\u2026"));
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let got=null;
try{let core=new Core().$c$1(Core._NET);
got=(await core.findPlayers$1(name$));
}
catch($e78){$e78=$J.ex($e78);if($e78 instanceof $L.Exception){let ignored=$e78;{}
}else throw $e78;}
let found=got;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1.render$0();
if((found===null)){self$1.askName$1("Could not reach the game. Check your connection and try again.");
}else if(((found.size$0()===1)&&$S.equalsIgnoreCase$1(found.get$1(0)[1],name$))){self$1.use$1(found.get$1(0));
}else if(found.isEmpty$0()){self$1.askName$1((("No player found called "+name$)+"."));
}else {self$1.choose$1(found);
}}
})().$c());
}
})().$c()).start$0();
}
choose$1(found){const self$1=this;let names=$J.arr([found.size$0()],null);
for(let i=0;(i<names.length);i++){names[i]=found.get$1(i)[1];
}new MainActivity$Ask().$c$1(this).setTitle$1("Which one is you?").setItems$2(names,new (class extends $L.Object {
onClick$2(d,i){self$1.use$1(found.get$1(i));
}
})().$c()).setNegativeButton$2("Try another name",new (class extends $L.Object {
onClick$2(d,w){self$1.askName$1(null);
}
})().$c()).show$0();
}
use$1(player){Scanner.become$3(Scanner.prefs$1(this),player[0],player[1]);
this.render$0();
this.reread$1(false);
}
reread$1(hard){if((Scanner.prefs$1(this).getString$2("userId",null)===null)){this.askName$1(null);
return;
}
Worker.wake$1(hard);
}
changed$0(){const self$1=this;{if(this._waiting){return;
}this._waiting=true;
}
this.runOnUiThread$1(new (class extends $L.Object {
run$0(){const self$2=this;let since=($L.System.currentTimeMillis$0()-self$1._drawn);
let now=new (class extends $L.Object {
run$0(){{self$1._waiting=false;
}
if((!self$1.isFinishing$0()&&!self$1.isDestroyed$0())){self$1.render$0();
}}
})().$c();
if((since>=1200)){now.run$0();
}else {self$1.said$0();
self$1._clock.postDelayed$2(now,(1200-since));
}
}
})().$c());
}
onPause$0(){super.onPause$0();
if((this._drawn===0)){return;
}this._clock.removeCallbacks$1(this._minute);
this.use$0();
this._since=0;
this.save$0();
Worker.close$2(this,this);
}
onResume$0(){super.onResume$0();
if((this._drawn===0)){return;
}this._clock.postDelayed$2(this._minute,30000);
this._since=$L.System.currentTimeMillis$0();
this.render$0();
Worker.open$2(this,this);
}
use$0(){let p=Scanner.prefs$1(this);
let now=$L.System.currentTimeMillis$0();
if(((this._since>0)&&!p.contains$1("cookie"))){p.edit$0().putLong$2("openFor",Core.used$3(p.getLong$2("openFor",0),this._since,now)).apply$0();
}this._since=now;
}
cookie$3(p,me,now){const self$1=this;if(this._asking){if($S.equals$1("tipped",p.getString$2("cookie",""))){this._asking=false;
this._cookieBox.removeAllViews$0();
}
return;
}
if(((p.contains$1("cookie")||(me===null))||(p.getLong$2("openFor",0)<1800000))){return;
}let user=p.getString$2("userId",null);
let steps=Core.plan$4(Scanner.aims$2(p,now),me,0,Scanner.hitCost$2(p,me))._steps;
if(!Core.cookie$6(p.getLong$2("openFor",0),false,user,((p.contains$1("apiKey")&&!Core._keyRefused)&&!$S.equals$1(user,p.getString$2("tipsRead",""))),(steps.isEmpty$0()?0:steps.get$1(0)._closes),now)){return;
}this._asking=true;
this._cookieBox.removeAllViews$0();
let l=this.panel$3(this._cookieBox,null,(-1001909));
l.addView$1(this.text$3("Enjoying the app? Buy the dev a cookie! (5 BTC in game currency)",15,(-1643534)));
let row=this.across$0();
row.addView$2(this.button$2("Buy a cookie",new (class extends $L.Object {
onClick$1(v){self$1.answered$2(p,"given");
self$1.open$1(new $L.Intent().$c("android.intent.action.VIEW",$L.Uri.parse$1("https://app.warera.io/article/6b380fc09f0c15ff6496811c")));
}
})().$c()),MainActivity.share$1(1));
let right=MainActivity.share$1(1);
right.leftMargin=this.dp$1(8);
row.addView$2(this.button$2("No thanks",new (class extends $L.Object {
onClick$1(v){const self$2=this;self$1.answered$2(p,"closed");
let bye=self$1.text$3("That's okay! If you change your mind, you can find it in Settings. Happy sniping!",14,(-12723049));
bye.setPadding$4(self$1.dp$1(12),self$1.dp$1(8),self$1.dp$1(12),self$1.dp$1(8));
self$1._cookieBox.addView$1(bye);
self$1._clock.postDelayed$2(new (class extends $L.Object {
run$0(){if(!self$1._asking){self$1._cookieBox.removeAllViews$0();
}}
})().$c(),8000);
}
})().$c()),right);
l.addView$2(row,this.below$1(8));
}
answered$2(p,how){p.edit$0().putString$2("cookie",how).remove$1("openFor").apply$0();
this._asking=false;
this._cookieBox.removeAllViews$0();
}
hidden$1(n){return ((((((((n===2)||(n===3))||(n===4))||(n===6))||(n===7))||(n===8)))&&(Scanner.prefs$1(this).getInt$2("simple",0)===1));
}
tab$1(n){if(this.hidden$1(n)){n=0;
}let moved=(this._current!==n);
this._current=n;
Worker._leagueFirst=(n===3);
for(let i=0;(i<MainActivity._TABS.length);i++){this._pages[i].setVisibility$1(((i===n)?0:8));
let color=MainActivity._TAB_COLOR[i];
this._tabs[i].setVisibility$1((this.hidden$1(i)?8:0));
this._tabs[i].setTextColor$1(((i===n)?color:(-7102284)));
this._tabs[i].setBackground$1(((i===n)?this.box$3((((color&16777215))|637534208),color,color):this.box$3((-16052458),(-14800842),0)));
this._tabs[i].setSelected$1((i===n));
}
this.page$0();
if(moved){this._scroll.scrollTo$2(0,0);
}if((n===2)){this.readContracts$0();
}}
page$0(){let p=Scanner.prefs$1(this);
if((this._current===0)){this.renderSnipes$2(p,Scanner.player$1(p));
}else if((this._current===1)){this.renderBattles$1(p);
}else if((this._current===2)){this.renderBounty$1(p);
}else if((this._current===3)){this.renderLeague$1(p);
}else if((this._current===4)){this.renderGear$1(p);
this.renderFloors$1(p);
this.renderDeal$1(p);
this.renderFlips$1(p);
this.renderMissed$1(p);
this.renderCrafting$1(p);
}
else if((this._current===5)){this.renderGrowth$1(p);
this.renderLog$1(p);
}
else if((this._current===6)){this.renderSell$1(p);
this.renderDiary$1(p);
this.renderFactories$1(p);
this.renderPriceAlerts$1(p);
this.renderGoods$1(p);
}
else if((this._current===7)){this.renderStaff$1(p);
this.renderKeep$1(p);
this.renderPlaces$1(p);
this.renderTools$1(p);
this.renderBoss$1(p);
this.renderTrainer$1(p);
this.renderTiers$1(p);
}
else if((this._current===8)){this.renderBuild$1(p);
}else {this.renderSettings$1(p);
}}
render$0(){if((this._drawn===0)){return;
}this._drawn=$L.System.currentTimeMillis$0();
let p=Scanner.prefs$1(this);
let pm=this.getSystemService$1("power");
this._battery.setVisibility$1(((pm.isIgnoringBatteryOptimizations$1(this.getPackageName$0())||p.getBoolean$2("batteryHidden",false))?8:0));
for(let r of this._choices){r.run$0();
}let me=Scanner.player$1(p);
let now=$L.System.currentTimeMillis$0();
if((p.getString$2("userId",null)===null)){this._strip.setText$1("Who are you in the game?");
}else if((me===null)){this._strip.setText$1(p.getString$2("name",""));
}else {let n=me.hitsAt$1(now);
let s=new $L.SpannableStringBuilder().$c();
MainActivity.part$3(s,(((Core.exact$1(me.healthAt$1(now))+"/")+Core.most$1(me._maxHealth))+" HP"),(-12723049));
MainActivity.part$3(s,(n+(((n===1)?" HIT":" HITS"))),(-1001909));
MainActivity.part$3(s,(Core.brief$1($L.Math.round$1(Scanner.usual$2(p,me).damageAt$1(now)))+" DMG"),(-887189));
this.limit$1(p);
if((me._bars[1]!==null)){MainActivity.part$3(s,(Core.exact$1(me.barAt$2(1,now))+" EN"),(-10836491));
}this._strip.setText$1(s);
}
if(!$S.isEmpty$0(Worker._answer)){this.say$1(Worker._answer);
Worker._answer="";
}
this.said$0();
this.cookie$3(p,me,now);
this.page$0();
}
said$0(){let p=Scanner.prefs$1(this);
let doing=Worker._doing;
let last=p.getLong$2("last",0);
let next=p.getLong$2("next",0);
this._status.setText$1((!$S.isEmpty$0(doing)?doing:((last===0)?p.getString$2("status",""):(("Battles read at "+Scanner.time$1(last))+((!Scanner.any$1(this)?". Alerts are off":((next>$L.System.currentTimeMillis$0())?(". Next alert check at "+Scanner.time$1(next)):"")))))));
}
static part$3(s,text,color){if((s.length$0()>0)){s.append$1("   ");
}let from=s.length$0();
s.append$1(Lang.tr$1(text));
s.setSpan$4(new $L.ForegroundColorSpan().$c(color),from,s.length$0(),0);
}
static left$1(ms){let m=$J.div(ms,60000);
return ((m<1)?"NOW":((m>=60)?(((($J.div(m,60))+"h ")+((m%60)))+"m"):(m+"m")));
}
static cap$1(s){return ($S.toUpperCase$0($S.substring$2(s,0,1))+$S.substring$1(s,1));
}
renderSnipes$2(p,me){const self$1=this;if((this._current!==0)){return;
}this._snipes.removeAllViews$0();
this._planBox.removeAllViews$0();
this._holding.removeAllViews$0();
if((me!==null)){this.renderHolds$2(p,me);
}let problem=p.getString$2("badSnipes","");
if(!$S.isEmpty$0(problem)){this.note$3(this._snipes,problem,(-887189));
}if((Core._keyRefused&&p.contains$1("apiKey"))){this.note$3(this._holding,"The game no longer accepts your API key. Make a new one in the game and add it in Settings.",(-887189));
}if(((me===null)||!p.contains$1("snipes"))){if($S.isEmpty$0(problem)){this.note$3(this._snipes,"Prizes appear here as they load.",(-1643534));
}return;
}
let now=$L.System.currentTimeMillis$0();
let rarity=p.getInt$2("filterRarity",2);
let within=p.getInt$2("filterCloses",60);
let most=p.getInt$2("filterDamage",0);
let sort=p.getInt$2("filterSort",0);
let reach=new $L.ArrayList().$c();
let far=new $L.ArrayList().$c();
let holds=Scanner.json$2(p,"holds");
let field=Scanner.field$2(p,me);
let reads;
let unread=0;
try{reads=new $L.JSONObject().$c(p.getString$2("reads","{}"));
let pools=new $L.JSONArray().$c(p.getString$2("pools","[]"));
for(let i=0;(i<pools.length$0());i++){let o=pools.getJSONObject$1(i);
let r=reads.optJSONObject$1(o.getString$1("k"));
let left=(o.getLong$1("c")-now);
if((((left>0)&&(((within===0)||(left<=(within*60000)))))&&(((r===null)||(r.optInt$2("depth",9)>rarity))))){unread++;
}}
let a=Scanner.prizes$1(p);
for(let i=0;(i<a.length$0());i++){let o=a.getJSONObject$1(i);
let left=(o.getLong$1("c")-now);
if(((((left<((-2)*60000))||(Core.rarity$1(o.getString$1("i"))<rarity))||(((within>0)&&(left>(within*60000)))))||!Core.open$2(o,holds))){continue;
}if((((most>0)&&(o.getLong$1("d")>most))||(o.getLong$1("d")>Scanner.reach$3(p,field,o.optString$1("l"))))){continue;
}else if((field.at$1(o.optString$1("l")).hitsFor$1(o.getLong$1("d"))<=me.hitsAt$1(o.getLong$1("c")))){reach.add$1(o);
}else {far.add$1(o);
}}
}
catch($e79){$e79=$J.ex($e79);if($e79 instanceof $L.JSONException){let e=$e79;{return;
}
}else throw $e79;}
let order=new (class extends $L.Object {
compare$2(x,y){if((sort===2)){return $L.Long.compare$2(x.optLong$1("c"),y.optLong$1("c"));
}if((sort===0)){let k=$L.Double.compare$2((Scanner.gain$3(p,y,holds)/field.at$1(y.optString$1("l")).hitsFor$1(y.optLong$1("d"))),(Scanner.gain$3(p,x,holds)/field.at$1(x.optString$1("l")).hitsFor$1(x.optLong$1("d"))));
if((k!==0)){return k;
}}
return $L.Long.compare$2(x.optLong$1("d"),y.optLong$1("d"));
}
})().$c();
$L.Collections.sort$2(reach,order);
$L.Collections.sort$2(far,order);
let open$=new $L.ArrayList().$c(reach);
open$.addAll$1(far);
this.renderPlan$4(p,me,open$,holds);
if((unread>0)){this.note$3(this._snipes,((unread+(((unread===1)?" prize list is":" prize lists are")))+" not read yet."),(-1001909));
}this.section$9(p,"Within your health",(-12723049),(("No prize within "+Scanner.few$1(p))+" hits fits your health and filters right now."),reach,me,now,reads,holds);
this.section$9(p,"Needs more health or food",(-1001909),null,far,me,now,reads,holds);
this.note$3(this._snipes,(("Only prizes within "+Scanner.few$1(p))+" hits are read and shown. Change that under Most hits I will spend in Settings. How often they are read is also there."),(-7102284));
this.note$3(this._snipes,"Hits count your damage bonus for the side named with it, such as your unit, alliance and orders. One hit can still be about 10% more or less. Prices with ~ come from Settings. The others are recent sales in the game.",(-7102284));
}
checkNow$3(parent$,link,at){const self$1=this;let old=($L.System.currentTimeMillis$0()-at);
let busy=$S.equals$1(link,Worker._checking);
let t=this.label$3((busy?"Checking":(((at>0)&&(old<60000))?"Just checked":"Check now")),12,(busy?(-1001909):(-10836491)));
t.setGravity$1(16);
t.setMinHeight$1(this.dp$1(36));
t.setPadding$4(0,0,this.dp$1(16),0);
t.setContentDescription$1(Lang.tr$1("Read only this battle again"));
t.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){Worker.check$1(link);
}
})().$c());
parent$.addView$2(t,new $L.LinearLayout$LayoutParams().$c((-2),(-2)));
}
renderHolds$2(p,me){const self$1=this;let now=$L.System.currentTimeMillis$0();
let holds=Scanner.json$2(p,"holds");
let pools=Scanner.list$2(p,"pools");
let all=new $L.ArrayList().$c();
for(let i=0;(i<pools.length$0());i++){let h=holds.optJSONObject$1(pools.optJSONObject$1(i).optString$1("k"));
if(((h===null)||!h.has$1("t"))){continue;
}try{h.put$2("c",pools.optJSONObject$1(i).optLong$1("c"));
}
catch($e80){$e80=$J.ex($e80);if($e80 instanceof $L.JSONException){let e=$e80;{continue;
}
}else throw $e80;}
if((h.optLong$1("c")>(now-(10*60000)))){all.add$1(h);
}}
if(all.isEmpty$0()){return;
}$L.Collections.sort$2(all,new (class extends $L.Object {
compare$2(x,y){return $L.Long.compare$2(x.optLong$1("c"),y.optLong$1("c"));
}
})().$c());
let sum=0;
let safe=0;
let gone=0;
let held=0;
let danger=false;
for(let h of all){let v=Scanner.worth$2(p,h.optString$1("i"));
if(h.optBoolean$1("gone")){gone=(gone+v);
continue;
}
held++;
sum=(sum+v);
danger=!!(danger|(h.optInt$1("risk")===3));
if((h.optInt$1("risk")===1)){safe=(safe+v);
}}
let costs=Core.heldCosts$2(all,Scanner.json$2(Scanner.log$1(this),("fights:"+p.getString$2("userId",""))));
let spent=0;
for(let c of costs){if(!$L.Double.isNaN$1(c)){spent=(spent+c);
}}let box=this.panel$3(this._holding,(("Prizes you hold ("+held)+")"),((danger||(held<all.size$0()))?(-887189):(-10836491)));
this.entry$6(box,"Total value",(MainActivity.much$1(sum)+" coins"),(-1643534),(-1001909),16);
this.entry$6(box,"Safe so far",(MainActivity.much$1(safe)+" coins"),(-7102284),(-12723049),14);
this.entry$6(box,"Total cost",(MainActivity.much$1(spent)+" coins"),(-7102284),(-887189),14);
if((gone>0)){this.entry$6(box,"Lost, still open to win back",(MainActivity.much$1(gone)+" coins"),(-7102284),(-887189),14);
}this.line$3(box,6,4);
let n=0;
for(let h of all){if((++n>20)){this.note$3(box,(("And "+((all.size$0()-20)))+" more."),(-7102284));
break;
}
let k=Core.rarity$1(h.optString$1("i"));
let risk=h.optInt$1("risk");
let cushion=h.optInt$1("cush");
let closes=h.optLong$1("c");
let lost=h.optLong$1("lost");
let old=$J.div(((now-h.optLong$1("at"))),60000);
let out=h.optBoolean$1("gone");
let likely=(((!out&&(risk===3))&&(lost>0))&&(lost<now));
if((n>1)){this.line$3(box,6,4);
}let r=this.across$0();
let name$=this.column$0();
name$.addView$1(this.label$3(((MainActivity._SHORT[k]+" ")+Core.itemName$1(h.optString$1("i"))),14,(out?(-7102284):MainActivity._RARITY_COLOR[k])));
name$.addView$1(this.text$3((h.optString$1("t")+((h.optBoolean$1("w")?", whole battle":", this round"))),12,(-7102284)));
r.addView$2(name$,MainActivity.share$1(1));
let state=this.column$0();
let a=this.label$3((out?"LOST":(likely?"LIKELY LOST":MainActivity._RISK[risk])),14,((out||likely)?(-887189):MainActivity._RISK_COLOR[risk]));
let b=this.text$3((((closes<=now)?"closing now":("closes in "+MainActivity.left$1((closes-now))))),12,(-7102284));
a.setGravity$1(5);
b.setGravity$1(5);
b.setSingleLine$0();
state.addView$1(a);
state.addView$1(b);
r.addView$2(state,new $L.LinearLayout$LayoutParams().$c(this.dp$1(110),(-2)));
let one=this.column$0();
one.setMinimumHeight$1(this.dp$1(48));
one.addView$1(r);
let scraps=(Core._SCRAPS[k]*Scanner.scrapNow$1(p));
one.addView$1(this.text$3(((("Worth "+MainActivity.much$1(Scanner.worth$2(p,h.optString$1("i"))))+" coins")+(((scraps>0)?((((", or "+MainActivity.much$1(scraps))+" as ")+Core._SCRAPS[k])+" scraps"):""))),13,(out?(-7102284):(-1001909))));
let cost=costs[(n-1)];
let left=(Scanner.worth$2(p,h.optString$1("i"))-cost);
one.addView$1(this.text$3(($L.Double.isNaN$1(cost)?"Cost not known yet":((("Cost "+MainActivity.much$1(cost))+" coins")+((out?", spent":(((", so "+(((left<0)?"-":"+")))+MainActivity.much$1($L.Math.abs$1(left)))+" if you keep it"))))),13,($L.Double.isNaN$1(cost)?(-7102284):((out||(left<0))?(-887189):(-12723049)))));
let s=new $L.StringBuilder().$c();
if(out){s.append$1("Lost by ").append$1(Scanner.time$1(h.optLong$1("lostAt"))).append$1(".");
let hits=Scanner.field$2(p,me).at$1(h.optString$1("l")).hitsFor$1(h.optLong$1("back"));
if((h.optLong$1("back")<=0)){s.append$1(" It is out of reach now.");
}else {s.append$1(" To win it back: ").append$1(Core.need$1(h.optLong$1("back"))).append$1(" damage, ").append$1(hits).append$1(((hits===1)?" hit.":" hits."));
}}
else if(likely){s.append$1("It was to be lost at about ").append$1(Scanner.time$1(lost)).append$1(" and has not been read since.");
}else if(!h.has$1("cush")){s.append$1("Not read closely yet.");
}else {s.append$1(((cushion===1)?"Lost if 1 player passes you.":(("Lost if "+cushion)+" players pass you.")));
if((h.optLong$1("gap")>0)){s.append$1(" The next needs ").append$1(Core.need$1(h.optLong$1("gap"))).append$1(" damage.");
}if((h.optInt$1("near")>0)){s.append$1(" ").append$1(h.optInt$1("near")).append$1(((h.optInt$1("near")===1)?" is":" are")).append$1(" within ").append$1(Core.need$1($L.Math.round$1((3*Scanner.field$2(p,me).at$1(h.optString$1("l")).perHit$0())))).append$1(" damage of you, about 3 hits.");
}if((risk===0)){s.append$1(" Their pace shows after the next reading.");
}else if((risk===3)){s.append$1(" At this pace, lost at about ").append$1(Scanner.time$1(lost)).append$1(".");
}else {s.append$1(((h.optInt$1("gain")===0)?" Nobody is on pace to pass you before it closes.":(((" "+h.optInt$1("gain"))+(((h.optInt$1("gain")===1)?" is":" are")))+" on pace to pass you before it closes.")));
}s.append$1(" ").append$1(Scanner.safer$2(h,me));
}
if((old>=3)){s.append$1(" Read ").append$1(old).append$1("m ago.");
}one.addView$1(this.text$3(s.toString$0(),13,((out||(risk===3))?(-1643534):(-7102284))));
if(h.has$1("was")){let w=Core.rarity$1(h.optString$1("was"));
one.addView$1(this.text$3((((((("You lost the "+$S.toLowerCase$1(Core._RARITY[w],$L.Locale.ENGLISH))+" ")+$S.toLowerCase$1(Core.itemName$1(h.optString$1("was")),$L.Locale.ENGLISH))+" here by ")+Scanner.time$1(h.optLong$1("wasAt")))+"."),13,(-887189)));
}
this.checkNow$3(one,h.optString$1("l"),h.optLong$1("at"));
one.setOnClickListener$1(this.opens$1(h.optString$1("l")));
box.addView$1(one);
}
this.note$3(box,"Based on how fast players behind you gained in the last minutes. Someone new can still hit hard at the end, so SAFE is not a promise. Rounds can also run past the time shown.",(-7102284));
this.note$3(box,"Cost is the ammo and gear wear of your hits. A round prize carries its round's hits, and a battle prize the rest. When one battle gives you both, they share that round's cost.",(-7102284));
this.note$3(box,"Worth is what a new piece sells for, from recent sales if you use an API key, or else the gear prices in Settings. Stats can move it up or down.",(-7102284));
}
renderPlan$4(p,me,open$,holds){let each=Scanner.hitCost$2(p,me);
let aims=Scanner.aims$3(p,open$,holds);
let health=p.getInt$2("planHealth",0);
let plan=Core.plan$4(aims,me,health,each);
let cost=((((("Each hit costs about "+$L.String.format$3($L.Locale.ENGLISH,"%.2f",[each]))+" coins in ammo and gear wear, or ")+$L.String.format$3($L.Locale.ENGLISH,"%.2f",[((each/$L.Math.max$2(1,Scanner.usual$2(p,me).perHit$0()))*1000)]))+" for each 1,000 damage. ")+Scanner.usual$2(p,me).spread$0());
if(plan._steps.isEmpty$0()){this.note$3(this._planBox,(aims.isEmpty$0()?"No prizes fit your filters yet.":((health>0)?"No prize is worth it for that much health.":"No prize pays with the health you will have in time. Type a higher number in Health to spend to plan with food.")),(-1643534));
this.note$3(this._planBox,cost,(-7102284));
return;
}
let sum=this.across$0();
this.fact$4(sum,"Profit",("+"+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[plan._net])),(-12723049));
let damage=0;
for(let s of plan._steps){damage=(damage+s._damage);
}this.fact$4(sum,"Damage",Core.brief$1(damage),(-1643534));
this.fact$4(sum,"Hits",$L.String.valueOf$1(plan._hits),(-1001909));
let now=$L.System.currentTimeMillis$0();
let needs=(plan._hits*me.healthPerHit$0());
let got=me.healthAt$1(now);
this.fact$4(sum,((health>0)?"To spend":"Health now"),((health>0)?$L.String.valueOf$1(health):Core.exact$1(got)),(-887189));
this._planBox.addView$2(sum,this.below$1(8));
if((health<=0)){this.note$3(this._planBox,((("The whole plan uses "+Core.exact$1(needs))+" health.")+(((got>=needs)?" You have enough now.":((((" You have "+Core.exact$1(got))+" now and get ")+Core.exact$1(me._regen))+" an hour, so each prize says from when you can go for it.")))),((got>=needs)?(-7102284):(-1001909)));
}let reads=Scanner.json$2(p,"reads");
let n=0;
let used=0;
for(let s of plan._steps){if((++n>12)){this.note$3(this._planBox,(("And "+((plan._steps.size$0()-12)))+" more."),(-7102284));
break;
}
this.line$3(this._planBox,4,0);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(52));
r.addView$2(this.number$3($L.String.valueOf$1(n),14,(-7102284)),new $L.LinearLayout$LayoutParams().$c(this.dp$1(26),(-2)));
let what=this.column$0();
for(let a of s._aims){let k=Core.rarity$1(a._row.optString$1("i"));
what.addView$1(this.label$3((((Core._RARITY[k]+" ")+Core.itemName$1(a._row.optString$1("i")))+((a._whole?" (battle)":" (round)"))),14,MainActivity._RARITY_COLOR[k]));
}
let where=this.text$3(s._aims.get$1(0)._row.optString$1("t"),12,(-7102284));
where.setSingleLine$0();
where.setEllipsize$1($L.TextUtils$TruncateAt.END);
what.addView$1(where);
let said=new $L.HashSet().$c();
for(let a of s._aims){let have=Core.heldBeside$2(a._row,holds);
if(said.add$1((have+a._whole))){this.holdNote$3(what,have,a._whole);
}}
r.addView$2(what,MainActivity.share$1(1));
let by=this.column$0();
by.setGravity$1(5);
let hits=this.number$3((s._hits+(((s._hits===1)?" hit":" hits"))),14,(-1643534));
hits.setGravity$1(5);
by.addView$1(hits);
let need=this.text$3((Core.need$1(s._damage)+" dmg"),13,(-1001909));
let when=this.text$3(("by "+Scanner.time$1(s._closes)),12,(-7102284));
need.setGravity$1(5);
when.setGravity$1(5);
by.addView$1(need);
used=(used+s._hits);
let ready=((health>0)?0:me.readyAt$1(used));
if((ready>now)){let from=this.text$3(("from "+Scanner.time$1(ready)),12,(-1001909));
from.setGravity$1(5);
by.addView$1(from);
}
by.addView$1(when);
let seen=reads.optJSONObject$1(s._aims.get$1(0)._row.optString$1("k"));
this.checkNow$3(what,s._aims.get$1(0)._battle,((seen===null)?0:seen.optLong$1("at")));
r.addView$2(by,new $L.LinearLayout$LayoutParams().$c((-2),(-2)));
r.setOnClickListener$1(this.opens$1(s._aims.get$1(0)._battle));
this._planBox.addView$1(r);
}
this.note$3(this._planBox,(cost+" So watch the damage rather than the hits: stop once you have done it. Other players can still pass you, so hit late and check the battle first."),(-7102284));
}
fact$4(parent$,name$,value,color){let l=this.column$0();
l.addView$1(this.label$3(name$,12,(-7102284)));
l.addView$1(this.number$3(value,18,color));
parent$.addView$2(l,MainActivity.share$1(1));
}
cell$3(t,r,width){t.setGravity$1(5);
r.addView$2(t,new $L.LinearLayout$LayoutParams().$c(this.dp$1(width),(-2)));
return t;
}
holdNote$3(box,have,whole){if(!$S.isEmpty$0(have)){box.addView$1(this.text$3((((("You would win this instead of the "+$S.toLowerCase$1(Core._RARITY[Core.rarity$1(have)],$L.Locale.ENGLISH))+" ")+$S.toLowerCase$1(Core.itemName$1(have),$L.Locale.ENGLISH))+((whole?": the whole battle gives one prize.":": each round gives one prize."))),12,(-10836491)));
}}
section$9(p,title,color,empty,rows,me,now,reads,holds){if((rows.isEmpty$0()&&(empty===null))){return;
}let box=this.panel$3(this._snipes,(title+((rows.isEmpty$0()?"":((" ("+rows.size$0())+")")))),color);
let field=Scanner.field$2(p,me);
if(rows.isEmpty$0()){this.note$3(box,empty,(-1643534));
return;
}
let h=this.across$0();
h.addView$2(this.label$3("Prize",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("Hits",12,(-7102284)),h,74);
this.cell$3(this.label$3("Closes",12,(-7102284)),h,62);
this.cell$3(this.label$3("Coins",12,(-7102284)),h,48);
box.addView$1(h);
for(let i=0;(i<$L.Math.min$2(30,rows.size$0()));i++){let o=rows.get$1(i);
let read=reads.optJSONObject$1(o.optString$1("k"));
let code=o.optString$1("i");
let k=Core.rarity$1(code);
let d=o.optLong$1("d");
let left=(o.optLong$1("c")-now);
let old=((read===null)?0:$J.div(((now-read.optLong$2("at",now))),60000));
this.line$3(box,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let mark=new $L.View().$c(this);
mark.setBackgroundColor$1(MainActivity._RARITY_COLOR[k]);
let mp=new $L.LinearLayout$LayoutParams().$c(this.dp$1(3),this.dp$1(36));
mp.rightMargin=this.dp$1(8);
r.addView$2(mark,mp);
let name$=this.column$0();
name$.addView$1(this.label$3(((MainActivity._SHORT[k]+" ")+Core.itemName$1(code)),14,MainActivity._RARITY_COLOR[k]));
let bonus=field.says$2(o.optString$1("l"),o.optString$1("t"));
let here=field.at$1(o.optString$1("l"));
let where=this.text$3((((o.optString$1("t")+((o.optBoolean$1("w")?", whole battle":", this round")))+(($S.isEmpty$0(bonus)?"":(", "+bonus))))+(((old>=5)?((", read "+old)+"m ago"):""))),12,(-7102284));
where.setMaxLines$1(3);
where.setEllipsize$1($L.TextUtils$TruncateAt.END);
name$.addView$1(where);
this.holdNote$3(name$,Core.heldBeside$2(o,holds),o.optBoolean$1("w"));
this.checkNow$3(name$,o.optString$1("l"),((read===null)?0:read.optLong$1("at")));
r.addView$2(name$,MainActivity.share$1(1));
let hits=this.column$0();
let a=this.number$3($L.String.valueOf$1(((d<=(here._attack*0.5))?1:here.hitsFor$1(d))),15,(-1643534));
let b=this.text$3((Core.need$1(d)+" dmg"),12,(-7102284));
a.setGravity$1(5);
b.setGravity$1(5);
b.setSingleLine$0();
hits.addView$1(a);
hits.addView$1(b);
r.addView$2(hits,new $L.LinearLayout$LayoutParams().$c(this.dp$1(74),(-2)));
let time=this.column$0();
let in$=this.number$3(MainActivity.left$1(left),13,((left<=(15*60000))?(-887189):((left<=(30*60000))?(-1001909):(-1643534))));
let at=this.text$3(Scanner.time$1(o.optLong$1("c")),12,(-7102284));
in$.setGravity$1(5);
at.setGravity$1(5);
at.setSingleLine$0();
time.addView$1(in$);
time.addView$1(at);
r.addView$2(time,new $L.LinearLayout$LayoutParams().$c(this.dp$1(62),(-2)));
let sold=Scanner.salePrice$2(p,code);
let price=Scanner.gearPrice$2(p,k);
this.cell$3(this.number$3(((sold>0)?$L.String.format$3($L.Locale.ENGLISH,"%.1f",[sold]):((price>0)?("~"+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[price])):"?")),13,(-1001909)),r,48);
r.setOnClickListener$1(this.opens$1(o.optString$1("l")));
box.addView$1(r);
}
if((rows.size$0()>30)){this.note$3(box,(("And "+((rows.size$0()-30)))+" more. Use the filters to narrow the list."),(-7102284));
}}
renderBattles$1(p){const self$1=this;this._list.removeAllViews$0();
let me=Scanner.player$1(p);
let box=this.panel$3(this._list,"Open battles, closing first",(-887189));
try{let field=Scanner.field$2(p,me);
let a=new $L.JSONArray().$c(p.getString$2("list","[]"));
let rows=Scanner.prizes$1(p);
let holds=Scanner.json$2(p,"holds");
let prizes=new $L.HashMap().$c();
for(let i=0;(i<rows.length$0());i++){let o=rows.getJSONObject$1(i);
if((!Core.open$2(o,holds)||(o.optLong$1("d")>Scanner.reach$3(p,field,o.optString$1("l"))))){continue;
}if(!prizes.containsKey$1(o.optString$1("l"))){prizes.put$2(o.optString$1("l"),new $L.ArrayList().$c());
}prizes.get$1(o.optString$1("l")).add$1(o);
}
let now=$L.System.currentTimeMillis$0();
let first=true;
let ours=((p.getInt$2("battlesAll",0)===1)?null:Scanner.friends$1(p));
for(let i=0;(i<a.length$0());i++){let o=a.getJSONObject$1(i);
let left=(o.getLong$1("c")-now);
if(((left<((-10)*60000))||(((ours!==null)&&!ours.contains$1(o.optString$1("x")))&&!ours.contains$1(o.optString$1("y"))))){continue;
}if(!first){this.line$3(box,3,3);
}first=false;
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(52));
let name$=this.column$0();
let t=this.label$3(o.getString$1("t"),14,(-1643534));
name$.addView$1(t);
let bonus=((field===null)?"":field.says$2(o.optString$1("l"),o.optString$1("t")));
if(!$S.isEmpty$0(bonus)){name$.addView$1(this.text$3(("Your damage: "+bonus),12,(-7102284)));
}let got=prizes.get$1(o.getString$1("l"));
if(((got!==null)&&(me!==null))){$L.Collections.sort$2(got,new (class extends $L.Object {
compare$2(x,y){return $L.Long.compare$2(x.optLong$1("d"),y.optLong$1("d"));
}
})().$c());
let s=new $L.SpannableStringBuilder().$c();
let done=new $L.HashSet().$c();
for(let z of got){let k=Core.rarity$1(z.optString$1("i"));
let n=field.at$1(o.optString$1("l")).hitsFor$1(z.optLong$1("d"));
if(done.add$1(k)){MainActivity.part$3(s,(((((MainActivity._SHORT[k]+" ")+n)+" (")+Core.brief$1(z.optLong$1("d")))+")"),MainActivity._RARITY_COLOR[k]);
}}
let v=this.text$3("",12,(-7102284));
v.setText$1(s);
name$.addView$1(v);
}
r.addView$2(name$,MainActivity.share$1(1));
let side=this.column$0();
let in$=this.number$3(MainActivity.left$1(left),14,((left<=(15*60000))?(-887189):((left<=(30*60000))?(-1001909):(-1643534))));
let score=this.text$3(o.getString$1("s"),12,(-7102284));
in$.setGravity$1(5);
score.setGravity$1(5);
side.addView$1(in$);
side.addView$1(score);
r.addView$2(side,new $L.LinearLayout$LayoutParams().$c(this.dp$1(84),(-2)));
r.setOnClickListener$1(this.opens$1(o.optString$1("l")));
box.addView$1(r);
}
if(first){this.note$3(box,(((a.length$0()>0)&&(ours!==null))?"No open battle has your country or an ally in it right now.":"Battles appear here once they are loaded."),(-7102284));
}}
catch($e81){$e81=$J.ex($e81);if($e81 instanceof $L.JSONException){let ignored=$e81;{}
}else throw $e81;}
this.note$3(this._list,"The colored numbers are the hits, and in brackets the damage, needed for the cheapest prize of each rarity, in the round or the whole battle.",(-7102284));
}
renderBounty$1(p){this._bountyBox.removeAllViews$0();
let me=Scanner.player$1(p);
let now=$L.System.currentTimeMillis$0();
if((me===null)){this.note$3(this._bountyBox,"Bounties appear here once your player is loaded.",(-7102284));
return;
}
let all=Scanner.bounties$3(p,me,now);
let good=0;
for(let o of all){if(o.worth$0()){good++;
}}if(all.isEmpty$0()){this.note$3(this._bountyBox,"No battle pays a bounty right now.",(-7102284));
}else {let b=all.get$1(0);
this._bountyBox.addView$2(this.text$3((b._against?"Every open bounty is against your country or its friends.":((good===0)?"No bounty covers your hits right now.":((good===1)?"1 bounty covers your hits. Go now.":(good+" bounties cover your hits. Go for the first one.")))),15,((good>0)?(-12723049):(-1001909))),this.below$1(4));
this.note$3(this._bountyBox,(((("A hit costs you "+MainActivity.number4$1(b._cost))+" and brings ")+MainActivity.number4$1(b._cases))+" in cases. Gear prizes come on top."),(-7102284));
this.four$4(this._bountyBox,["Per 1K","Left","A hit pays","After costs"],(-7102284),(-1));
}
for(let o of all){this.line$3(this._bountyBox,4,4);
let c=this.column$0();
let r=this.across$0();
c.setMinimumHeight$1(this.dp$1(56));
r.addView$2(this.text$3(("For "+o._side),14,(o._against?(-887189):(-1643534))),MainActivity.share$1(1));
let left=(o._closes-now);
r.addView$2(this.number$3(MainActivity.left$1(left),13,((left<=(15*60000))?(-887189):((left<=(30*60000))?(-1001909):(-1643534)))),new $L.LinearLayout$LayoutParams().$c((-2),(-2)));
c.addView$1(r);
c.addView$1(this.text$3((o._title+(((o._bonus!==0)?(((", your damage "+(((o._bonus>0)?"+":"")))+$L.Math.round$1(o._bonus))+"%"):""))),12,(-7102284)));
this.four$4(c,[Scanner.number$1(o._rate),$L.String.format$3($L.Locale.ENGLISH,"%,d",[$L.Math.round$1(o._pool)]),MainActivity.number4$1(o._pays),((((o.net$0()>0)?"+":""))+MainActivity.number4$1(o.net$0()))],(-1643534),(((o.net$0()>=0)&&!o._against)?3:(-1)));
c.addView$1(this.text$3((o._against?"Against your country or its friends":((o._now===0)?(("No health for a hit now. "+o.most$0())+" hits empty the pool"):(((((("Your "+o._now)+(((o._now===1)?" hit now: about ":" hits now: about ")))+MainActivity.two$1(o.take$0()))+" coins. ")+$L.String.format$3($L.Locale.ENGLISH,"%,d",[o.most$0()]))+" hits empty the pool"))),12,(o._against?(-887189):(-7102284))));
c.setOnClickListener$1(this.opens$1(o._link));
this._bountyBox.addView$1(c);
}
if(!all.isEmpty$0()){this.note$3(this._bountyBox,"Everyone on that side takes from the same pool, so a small one can be gone before you arrive. Tap a bounty to open the battle.",(-7102284));
}this._contractBox.removeAllViews$0();
if(!$S.isEmpty$0(this._contractsSaid)){this.note$3(this._contractBox,this._contractsSaid,(-1001909));
}let a=Scanner.list$2(p,"contracts");
let list=Scanner.list$2(p,"list");
let any=false;
for(let i=0;(i<a.length$0());i++){let o=a.optJSONObject$1(i);
let at=null;
if((o.optLong$1("e")<now)){continue;
}for(let j=0;(j<list.length$0());j++){if($S.equals$1(list.optJSONObject$1(j).optString$1("b"),o.optString$1("b"))){at=list.optJSONObject$1(j);
}}let t=((at===null)?"":at.optString$1("t"));
let vs=$S.indexOf$1(t," vs ");
if(any){this.line$3(this._contractBox,4,4);
}any=true;
let r=this.across$0();
r.addView$2(this.text$3(((vs<0)?"Battle":("For "+((o.optBoolean$1("a")?$S.substring$2(t,0,vs):$S.substring$1(t,(vs+4)))))),14,(-1643534)),MainActivity.share$1(1));
r.addView$2(this.number$3(MainActivity.left$1((o.optLong$1("e")-now)),13,(-887189)),new $L.LinearLayout$LayoutParams().$c((-2),(-2)));
this._contractBox.addView$1(r);
let d=o.optDouble$1("d");
this._contractBox.addView$1(this.text$3(((((((Core.brief$1($L.Math.round$1(d))+" damage for ")+$L.Math.round$1(((d/1000)*o.optDouble$1("k"))))+" coins, ")+Scanner.number$1(o.optDouble$1("k")))+" per 1K")+((o.optBoolean$1("p")?". Only for units with a good reputation":""))),12,(-7102284)));
r.setOnClickListener$1(this.opens$1(("https://app.warera.io/battle/"+o.optString$1("b"))));
}
if((!any&&$S.isEmpty$0(this._contractsSaid))){this.note$3(this._contractBox,"No contract is up for auction right now.",(-7102284));
}this.note$3(this._contractBox,"Countries auction these to units for 5 to 25 minutes, and the unit must do all of the damage. Bids are made in the game.",(-7102284));
}
static number4$1(v){return $L.String.format$3($L.Locale.ENGLISH,(($L.Math.abs$1(v)<0.1)?"%.3f":"%.2f"),[v]);
}
readContracts$0(){const self$1=this;let p=Scanner.prefs$1(this);
if((this._readingContracts||(($L.System.currentTimeMillis$0()-p.getLong$2("contractsAt",0))<60000))){return;
}this._readingContracts=true;
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let bad="";
let now=$L.System.currentTimeMillis$0();
try{p.edit$0().putString$2("contracts",Bounty.contracts$2((await new Core().$c$1(Core._NET).call$2("mercenaryContractAuction.getPaginatedAuctions",new $L.JSONObject().$c().put$2("limit",50))),now).toString$0()).putLong$2("contractsAt",now).apply$0();
}
catch($e82){$e82=$J.ex($e82);if($e82 instanceof $L.Exception){let e=$e82;{bad="Could not load the contracts.";
}
}else throw $e82;}
let said=bad;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){self$1._readingContracts=false;
self$1._contractsSaid=said;
if(((!self$1.isFinishing$0()&&!self$1.isDestroyed$0())&&(self$1._current===2))){self$1.page$0();
}}
})().$c());
}
})().$c()).start$0();
}
buildLeague$1(p){const self$1=this;this._leagueBox=this.column$0();
this._pages[3].addView$1(this._leagueBox);
let box=this.panel$3(this._pages[3],"Your group this week",(-10836491));
this._leagueNote=this.column$0();
box.addView$1(this._leagueNote);
this._rivals=new $L.EditText().$c(this);
this._rivals.setInputType$1(((1|131072)|524288));
this.style$3(this._rivals,"Names, separated by commas","Names of the other players in your league group");
this._rivals.setSingleLine$1(false);
this._rivals.setMinLines$1(3);
this._rivals.setGravity$1(48);
this._rivals.setPadding$4(this.dp$1(10),this.dp$1(8),this.dp$1(10),this.dp$1(8));
let known=Scanner.league$1(this).optJSONArray$1("rivals");
let s=new $L.StringBuilder().$c();
for(let i=0;((known!==null)&&(i<known.length$0()));i++){s.append$1(((i===0)?"":", ")).append$1(known.optJSONObject$1(i).optString$1("name"));
}this._rivals.setText$1(s.toString$0());
box.addView$2(this._rivals,this.below$1(8));
box.addView$2(this.button$2("Paste league",new (class extends $L.Object {
onClick$1(v){self$1.pasteLeague$0();
}
})().$c()),this.below$1(8));
box.addView$2(this.button$2("Save names",new (class extends $L.Object {
onClick$1(v){self$1._pastedNote="";
Scanner.leagueNames$2(self$1,Core.names$1$String(self$1._rivals.getText$0().toString$0()));
if(Scanner.any$1(self$1)){Scanner.start$1(self$1);
}self$1.render$0();
self$1.reread$1(false);
}
})().$c()),this.below$1(8));
let pay=this.panel$3(this._pages[3],"Group rewards",(-1001909));
this.note$3(pay,"The whole group shares one multiplier, set by the group's level. Type the level the game shows beside the countdown. Fill in the coins only if they differ from the app's.",(-7102284));
let r=new $L.LinearLayout().$c(this);
this._leagueLevel=this.field$5(MainActivity.groupLevel$2(p,"leagueLevel"),"Automatic","Level of your league group",3,new (class extends $L.Object {
changed$1(v){self$1.groupLevel$3(p,"leagueLevel",v);
}
})().$c());
r.addView$2(this.named$2("Group level",this._leagueLevel),MainActivity.share$1(1));
let lp=MainActivity.share$1(1);
lp.leftMargin=this.dp$1(8);
r.addView$2(this.named$2("1st place coins",this.field$5(MainActivity.groupLevel$2(p,"leagueFirst"),"Automatic","Coins the game shows for first place",5,new (class extends $L.Object {
changed$1(v){self$1.groupLevel$3(p,"leagueFirst",v);
}
})().$c())),lp);
pay.addView$2(r,this.below$1(8));
}
pasteLeague$0(){let board=this.getSystemService$1("clipboard");
let clip=((board===null)?null:board.getPrimaryClip$0());
let text=(((clip===null)||(clip.getItemCount$0()===0))?null:clip.getItemAt$1(0).coerceToText$1(this));
this.fillLeague$1(((text===null)?"":$S.toString$0(text)));
}
fillLeague$1(text){let p=Scanner.prefs$1(this);
let names=Core.pasted$2(text,p.getString$2("name",""));
let level=Core.pastedLevel$1(text);
if(names.isEmpty$0()){this._pastedNote="No names found in what you copied. Copy the names, or the text of the League page, first.";
}else {let s=new $L.StringBuilder().$c();
for(let n of names){s.append$1(((s.length$0()===0)?"":", ")).append$1(n);
}this._rivals.setText$1(s.toString$0());
if((level>0)){this._leagueLevel.setText$1($L.String.valueOf$1(level));
}this._pastedNote=((((("Found "+names.size$0())+(((names.size$0()===1)?" name":" names")))+(((level>0)?(" and level "+level):"")))+". Check them, then tap Save names.")+(((names.size$0()<9)?" A full group has 9 rivals. Names made only of digits may be missing.":((names.size$0()>9)?" A group has 9 rivals at most, so remove what is not a name.":""))));
}
this.renderLeague$1(p);
}
static groupLevel$2(p,key){return ((p.getLong$2((key+"At"),0)===Core.weekStart$1($L.System.currentTimeMillis$0()))?p.getInt$2(key,0):0);
}
groupLevel$3(p,key,v){p.edit$0().putInt$2(key,v).putLong$2((key+"At"),Core.weekStart$1($L.System.currentTimeMillis$0())).apply$0();
if((this._current===3)){this.renderLeague$1(p);
}}
static nth$1(n){return (n+(((n===1)?"st":((n===2)?"nd":((n===3)?"rd":"th")))));
}
renderLeague$1(p){this._leagueBox.removeAllViews$0();
this._leagueNote.removeAllViews$0();
let now=$L.System.currentTimeMillis$0();
let end=(Core.weekStart$1(now)+(7*86400000));
let me=Scanner.player$1(p);
let o=Scanner.league$1(this);
let lost=o.optJSONArray$1("lost");
let ask=o.optJSONArray$1("ask");
let all=((me===null)?new $L.ArrayList().$c():Scanner.group$3(this,me,now));
this.note$3(this._leagueNote,"War Era's public data does not say who is in your group, so type the names once a week, from the League tab on your profile in the game. Groups change every Monday at 00:00 UTC, and the list then starts empty.",(-7102284));
this.note$3(this._leagueNote,"Quicker: copy the names, or the text of that page, and tap Paste league.",(-7102284));
if(!$S.isEmpty$0(this._pastedNote)){this.note$3(this._leagueNote,this._pastedNote,(-1001909));
}if(((ask!==null)&&(ask.length$0()>0))){this.note$3(this._leagueNote,(("Looking up "+ask.length$0())+(((ask.length$0()===1)?" name\u2026":" names\u2026"))),(-1001909));
}for(let i=0;((lost!==null)&&(i<lost.length$0()));i++){this.note$3(this._leagueNote,(("No player is called \""+lost.optString$1(i))+"\". Check the spelling: 0 and O, or I and l, are easy to mix up."),(-887189));
}if((all.size$0()<2)){let box=this.panel$3(this._leagueBox,"Weekly league",(-10836491));
this.note$3(box,((me===null)?"Your league appears here once your stats are loaded.":"Add the players in your group below. The app then follows their damage, build and gear, and works out what each place takes."),(-1643534));
return;
}
let mine=null;
for(let r of all){if(r._me){mine=r;
}}let place=Core.place$1(all);
let each=Scanner.hitCost$2(p,me);
let myHits=Core.hitsUntil$3(me,now,end);
let myMost=(myHits*me.perHit$0());
let box=this.panel$3(this._leagueBox,"Weekly league",(-10836491));
let sum=this.across$0();
this.fact$4(sum,"Your place",((MainActivity.nth$1(place)+" of ")+all.size$0()),((place<=3)?(-1001909):(-1643534)));
this.fact$4(sum,"Damage",Core.brief$1($L.Math.round$1(mine._week)),(-1643534));
this.fact$4(sum,"Ends in",((((end-now)>=86400000)?((($J.div(((end-now)),86400000)+"d ")+$J.div((((end-now))%86400000),3600000))+"h"):MainActivity.left$1((end-now)))),(-1643534));
box.addView$2(sum,this.below$1(8));
if((all.size$0()<10)){this.note$3(box,(("You entered "+((all.size$0()-1)))+" of 9 rivals. Places can be wrong until all are in."),(-1001909));
}let keep=Core.forPlace$5(all,place,1,now,end);
let sure=Core.forPlace$5(all,place,2,now,end);
this.note$3(box,((("To still be "+MainActivity.nth$1(place))+" at the end: ")+(((keep===0)?"nothing more, if everyone keeps their pace.":(me.needText$1(keep)+" more, if everyone keeps their pace.")))),((keep===0)?(-12723049):(-1643534)));
this.note$3(box,((sure===0)?"Nobody behind you can catch up any more, even with all their health and food.":((("To be out of everyone's reach: "+me.needText$1(sure))+" more.")+(((sure>myMost)?" That is more than your health and food allow.":"")))),((sure===0)?(-12723049):(-1643534)));
for(let k=(place-1);(k>=1);k=((k>1)?1:0)){let d=Core.forPlace$5(all,k,0,now,end);
let by=Core.enoughAt$4(me,d,now,end);
this.note$3(box,((((("To pass "+MainActivity.nth$1(k))+" now: ")+me.needText$1(d))+". ")+(((by===0)?"Your health and food do not allow that before the end.":((by===now)?"You have the health and food for it now.":(("Your health and food allow that from "+Scanner.day$1(by))+"."))))),(-1643534));
}
this.note$3(box,(((((("Until the end you can do about "+Core.need$1($L.Math.round$1(myMost)))+" more damage (")+myHits)+" hits) with all your health and food. Your pace is ")+Core.brief$1($L.Math.round$1((mine._pace*86400000))))+" a day."),(-7102284));
let t=this.panel$3(this._leagueBox,"What each place takes",(-1001909));
let typed=MainActivity.groupLevel$2(p,"leagueLevel");
let level=((typed>0)?typed:Core.groupLevel$1(all));
let times=Core.times$2(level,MainActivity.groupLevel$2(p,"leagueFirst"));
this.note$3(t,((((("Level "+level)+" group: rewards x")+$L.String.format$3($L.Locale.ENGLISH,"%.2f",[times]))+".")+(((typed>0)?"":" The level is a guess from the players' average. Type the real one below."))),((typed>0)?(-1643534):(-1001909)));
let h=this.across$0();
h.addView$2(this.label$3("Place",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("Pays",12,(-7102284)),h,62);
this.cell$3(this.label$3("Take now",12,(-7102284)),h,82);
this.cell$3(this.label$3("Hold to end",12,(-7102284)),h,88);
t.addView$1(h);
let c1=Scanner.price$2(p,"case1");
let c2=Scanner.price$2(p,"case2");
let best=0;
let bestPlace=0;
for(let k=8;(k>=1);k--){let pays=MainActivity.pays$4(times,k,c1,c2);
let hold=Core.forPlace$5(all,k,1,now,end);
let net=(pays-((me.hitsFor$1(hold)*each)*(((hold===0)?0:1))));
if(((hold<=myMost)&&(net>best))){best=net;
bestPlace=k;
}
}
for(let k=1;(k<=8);k++){let take=Core.forPlace$5(all,k,0,now,end);
let hold=Core.forPlace$5(all,k,1,now,end);
let far=(hold>myMost);
this.line$3(t,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let name$=this.column$0();
name$.addView$1(this.label$3(MainActivity.nth$1(k),14,((k===place)?(-12723049):((k<=3)?(-1001909):(-1643534)))));
if((k===place)){name$.addView$1(this.text$3("you",12,(-12723049)));
}else if(far){name$.addView$1(this.text$3("too far",12,(-887189)));
}else if((k===bestPlace)){name$.addView$1(this.text$3("best value",12,(-1001909)));
}r.addView$2(name$,MainActivity.share$1(1));
let cases=Core.prize$3((16*times),Core._LEAGUE_CASES,k);
let elite=Core.prize$3((2*times),Core._LEAGUE_ELITE,k);
this.two$5(r,MainActivity.amount$1(MainActivity.pays$4(times,k,c1,c2)),(((cases+elite)===0)?"":((cases+(((elite>0)?("+"+elite):"")))+" cases")),62,(-1643534));
this.two$5(r,((take===0)?"0":Core.need$1(take)),((take===0)?"":(Core.need$1(me.hitsFor$1(take))+(((me.hitsFor$1(take)===1)?" hit":" hits")))),82,((take===0)?(-12723049):(-1643534)));
this.two$5(r,((hold===0)?"0":Core.need$1(hold)),((hold===0)?"":(Core.need$1(me.hitsFor$1(hold))+(((me.hitsFor$1(hold)===1)?" hit":" hits")))),88,((hold===0)?(-12723049):(far?(-887189):(-1643534))));
t.addView$1(r);
}
if((bestPlace>0)){this.note$3(t,(((("Best value: "+MainActivity.nth$1(bestPlace))+", worth about ")+MainActivity.amount$1(best))+" coins after ammo and gear wear."),(-1001909));
}this.note$3(t,"Pays is in coins, with cases at today's price. Take now is the damage to be there this moment. Hold to end also covers what the others will add at their pace. Hits are averages, so watch the damage.",(-7102284));
let g=this.panel$3(this._leagueBox,"Your rivals",(-887189));
let n=0;
for(let r of all){n++;
if((n>1)){this.line$3(g,5,4);
}this.rival$7(g,r,mine,n,me,now,end);
}
this.note$3(g,"Tap a player for their build and gear. DANGER: passes you before the end at both paces. WATCH: could, by spending all health and food. SAFE: cannot. The most a player can do assumes cooked fish, their gear now and no battle bonus, so it is an estimate.",(-7102284));
}
static pays$4(times,k,case1,case2){return ((Core.prize$3((150*times),Core._LEAGUE_COINS,k)+(Core.prize$3((16*times),Core._LEAGUE_CASES,k)*case1))+(Core.prize$3((2*times),Core._LEAGUE_ELITE,k)*case2));
}
two$5(r,top$,under,width,color){let l=this.column$0();
let a=this.number$3(top$,13,color);
a.setGravity$1(5);
l.addView$1(a);
if(!$S.isEmpty$0(under)){let b=this.text$3(under,12,(-7102284));
b.setGravity$1(5);
l.addView$1(b);
}
r.addView$2(l,new $L.LinearLayout$LayoutParams().$c(this.dp$1(width),(-2)));
}
rival$7(g,r,mine,n,me,now,end){const self$1=this;let key=("league "+r._id);
let top$=this.across$0();
top$.setMinimumHeight$1(this.dp$1(48));
let name$=this.column$0();
name$.addView$1(this.text$3(((n+". ")+r._name),14,(r._me?(-12723049):(-1643534))));
let gap=$L.Math.round$1((r._week-mine._week));
let lv=(((r._p===null)||(r._p._level===0))?"":(("Level "+r._p._level)+", "));
name$.addView$1(this.text$3((r._me?(lv+"you"):(lv+(((gap>=0)?(Core.need$1(gap)+" ahead"):(Core.need$1((-gap))+" behind"))))),12,(-7102284)));
top$.addView$2(name$,MainActivity.share$1(1));
let risk=(r._me?0:Core.threat$4(mine,r,now,end));
this.two$5(top$,Core.brief$1($L.Math.round$1(r._week)),(Core.brief$1($L.Math.round$1((r._pace*86400000)))+"/day"),74,(-1643534));
this.cell$3(this.label$3((r._me?"":((r._week>mine._week)?"AHEAD":MainActivity._RISK[risk])),13,((r._week>mine._week)?(-10836491):MainActivity._RISK_COLOR[risk])),top$,66);
g.addView$1(top$);
if(r._me){return;
}let meets=((r._week>mine._week)?Core.meet$4(r,mine,now,end):Core.meet$4(mine,r,now,end));
if((meets>0)){this.note$3(g,(((((r._week>mine._week)?"At both paces you pass them ":"At both paces they pass you "))+Scanner.day$1(meets))+"."),((r._week>mine._week)?(-12723049):(-887189)));
}let more=this.column$0();
if((r._p===null)){this.note$3(more,"Not read yet.",(-7102284));
}else {let hits=Core.hitsUntil$3(r._p,now,end);
this.note$3(more,((((((((((((((("Level "+r._p._level)+(((r._p._level>50)?((((" ("+((r._p._level-50)))+" mastery points, league rating ")+Core.rating$1(r._p._level))+")"):"")))+". ")+$L.Math.round$1(r._p._attack))+" attack, ")+$L.Math.round$1((100*r._p._precision)))+"% precision, ")+$L.Math.round$1((100*r._p._crit)))+"% crit, ")+$L.Math.round$1((100*r._p._critDamage)))+"% crit damage, ")+$L.Math.round$1((100*r._p._armor)))+"% armor, ")+$L.Math.round$1((100*r._p._dodge)))+"% dodge."),(-1643534));
this.note$3(more,(((((((((("About "+Core.need$1($L.Math.round$1(r._p.perHit$0())))+" a hit, against your ")+Core.need$1($L.Math.round$1(me.perHit$0())))+". Health now: ")+Core.exact$1(r._p.healthAt$1(now)))+" of ")+Core.most$1(r._p._maxHealth))+", ")+r._p.hitsAt$1(now))+(((r._p.hitsAt$1(now)===1)?" hit.":" hits."))),(-1643534));
let most=(hits*r._p.perHit$0());
this.note$3(more,((((("The most they can add until the end: about "+Core.need$1($L.Math.round$1(most)))+" damage (")+hits)+" hits).")+(((r._week>mine._week)?"":(((r._week+most)>mine._week)?((" Enough to pass you, unless you add "+me.needText$1(($L.Math.round$1(((r._week+most)-mine._week))+1)))+"."):" Not enough to pass you.")))),(-1643534));
let s=new $L.StringBuilder().$c();
for(let slot of ["weapon","helmet","chest","gloves","pants","boots"]){let i=((r._gear===null)?null:r._gear.optJSONObject$1(slot));
if(((i===null)||!Core.isGear$1(i.optString$1("code")))){continue;
}let c=i.optString$1("code");
let st=Core.statsText$2(c,Core.stats$1(i));
s.append$1(((s.length$0()===0)?"":"\n")).append$1(Core._RARITY[Core.rarity$1(c)]).append$1(" ").append$1(Core.itemName$1(c)).append$1(($S.isEmpty$0(st)?"":(": "+st))).append$1(", ").append$1(Core.condition$1(i)).append$1("% left");
}
let ammo=((r._gear===null)?"":r._gear.optString$2("ammo",""));
this.note$3(more,((s.length$0()===0)?"No gear worn.":($J.str(s)+((($S.isEmpty$0(ammo)||$S.equals$1(ammo,"null"))?"\nNo ammo":("\n"+Core.goodName$1(ammo)))))),(-7102284));
this.note$3(more,(("Read at "+Scanner.time$1(r._at))+"."),(-7102284));
}
more.setVisibility$1((this._opened.contains$1(key)?0:8));
g.addView$1(more);
top$.setOnClickListener$1(new (class extends $L.Object {
onClick$1(x){let show=self$1._opened.add$1(key);
if(!show){self$1._opened.remove$1(key);
}more.setVisibility$1((show?0:8));
}
})().$c());
}
buildGear$1(p){const self$1=this;let mine=this.panel$3(this._pages[4],"Scrap or sell",(-4160260));
this.choose$8(mine,null,["All","Com","Unc","Rare","Epic","Leg+"],[0,1,2,3,4,5],"gearRarity",0,[(-1643534),(-1643534),MainActivity._RARITY_COLOR[2],(-10836491),(-4160260),(-1001909)],null);
this.choose$8(mine,null,["All","Sell","Scrap"],[0,1,2],"gearDo",0,[(-1643534),(-12723049),(-1001909)],null);
this._gearList=this.column$0();
mine.addView$1(this._gearList);
let add=this.panel$3(this._pages[4],"Add a spare piece",(-10836491));
this.choose$8(add,null,["Com","Unc","Rare","Epic","Leg","Myth"],[1,2,3,4,5,6],"addRarity",3,[(-1643534),MainActivity._RARITY_COLOR[2],(-10836491),(-4160260),(-1001909),(-887189)],null);
this.choose$8(add,null,["Weapon","Helmet","Chest"],[0,1,2],"addPiece",0,[(-1643534)],null);
this.choose$8(add,null,["Gloves","Pants","Boots"],[3,4,5],"addPiece",0,[(-1643534)],null);
let st=this.across$0();
this._addStat=new $L.EditText().$c(this);
this._addCrit=new $L.EditText().$c(this);
for(let e of [this._addStat,this._addCrit]){e.setInputType$1(2);
}this.style$3(this._addStat,"Armor","Main stat of the piece");
this.style$3(this._addCrit,"Crit %","Critical chance of the weapon");
st.addView$2(this._addStat,MainActivity.share$1(1));
let gap=MainActivity.share$1(1);
gap.leftMargin=this.dp$1(8);
st.addView$2(this._addCrit,gap);
gap=MainActivity.share$1(1);
gap.leftMargin=this.dp$1(8);
st.addView$2(this.button$2("Add",new (class extends $L.Object {
onClick$1(v){let slot=p.getInt$2("addPiece",0);
let stats=new $L.JSONArray().$c();
try{stats.put$1($L.Integer.parseInt$1($S.trim$0(self$1._addStat.getText$0().toString$0())));
if((slot===0)){stats.put$1($L.Integer.parseInt$1($S.trim$0(self$1._addCrit.getText$0().toString$0())));
}}
catch($e83){$e83=$J.ex($e83);if($e83 instanceof $L.NumberFormatException){let e=$e83;{self$1.say$1(((slot===0)?"Type its attack and crit first":"Type its stat first"));
return;
}
}else throw $e83;}
Scanner.addGear$4(self$1,Core.pieces$1(p.getInt$2("addRarity",3))[slot],100,stats);
self$1._addStat.setText$1("");
self$1._addCrit.setText$1("");
self$1.render$0();
}
})().$c()),gap);
add.addView$2(st,this.below$1(8));
this.buildFlips$1(p);
this._crafting=this.column$0();
this._pages[4].addView$1(this._crafting);
}
static amount$1(v){return $L.String.format$3($L.Locale.ENGLISH,((v<100)?"%.1f":"%.0f"),[v]);
}
static close$1(v){return $L.String.format$3($L.Locale.ENGLISH,"%.3f",[v]);
}
sorter$3(p,name$,by){const self$1=this;let now=p.getInt$2("gearSort",0);
let t=this.label$3((name$+(((now===by)?" \u25bc":((now===(-by))?" \u25b2":"")))),12,(($L.Math.abs$1(now)===by)?(-4160260):(-7102284)));
t.setMinHeight$1(this.dp$1(48));
t.setGravity$1(16);
t.setContentDescription$1(Lang.tr$1(("Sort by "+name$)));
t.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){p.edit$0().putInt$2("gearSort",((now===by)?(-by):((now===(-by))?0:by))).apply$0();
self$1.render$0();
}
})().$c());
return t;
}
sortCell$3(t,r,width){t.setGravity$1((5|16));
r.addView$2(t,new $L.LinearLayout$LayoutParams().$c(this.dp$1(width),(-2)));
}
renderGear$1(p){const self$1=this;this._gearList.removeAllViews$0();
this._addStat.setHint$1(Lang.tr$1(MainActivity._STAT_NAME[p.getInt$2("addPiece",0)]));
this._addCrit.setVisibility$1(((p.getInt$2("addPiece",0)===0)?0:8));
let box=this._gearList;
let scrap=Scanner.scrapNow$1(p);
let all=new $L.ArrayList().$c();
let skipped=0;
for(let o of Scanner.gear$1(this)){if(!Core.comparable$1(o)){skipped++;
continue;
}
let q=new Core$Piece().$c$0();
q._item=o;
q._rarity=Core.rarity$1(o.optString$1("i"));
q._scraps=Core.scrapsAt$2(q._rarity,o.optInt$1("s"));
q._scrapped=(q._scraps*scrap);
q._market=Scanner.market$2(p,o);
if((q._market!==null)){q._sold=q._market._price;
q._real=q._market._exact;
}
else {q._sold=Scanner.usedPrice$4(p,o.optString$1("i"),o.optInt$1("s"),scrap)[0];
}q._does=Core.sellOrScrap$2(q._scrapped,q._sold);
all.add$1(q);
}
if((!((scrap>0))||all.isEmpty$0())){this.note$3(box,(((scrap>0)&&(skipped>0))?"No spare pieces at full durability.":"Your spare gear appears here once it is loaded."),(-7102284));
}else {let rows=Core.sift$4(all,p.getInt$2("gearRarity",0),p.getInt$2("gearDo",0),p.getInt$2("gearSort",0));
let h=this.across$0();
h.addView$2(this.sorter$3(p,"Piece",1),MainActivity.share$1(1));
this.sortCell$3(this.sorter$3(p,"Scraps",2),h,60);
this.sortCell$3(this.sorter$3(p,"Market",3),h,70);
this.sortCell$3(this.sorter$3(p,"Do",4),h,54);
box.addView$1(h);
if(rows.isEmpty$0()){this.note$3(box,((("None of your "+all.size$0())+(((all.size$0()===1)?" piece fits":" pieces fit")))+" these filters."),(-1643534));
}let guessed=false;
let shown=0;
for(let q of rows){if((++shown>60)){this.note$3(box,(("And "+((rows.size$0()-60)))+" more. Use the filters to narrow the list."),(-7102284));
break;
}
let o=q._item;
let code=o.optString$1("i");
let from=o.optString$1("from");
let key=o.optString$1("k");
let k=q._rarity;
let v=q._does;
let n=q._scraps;
let scrapped=q._scrapped;
let sold=[q._sold,(q._real?1:0)];
guessed=!!(guessed|(!q._real&&(q._sold>0)));
this.line$3(box,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let name$=this.column$0();
name$.addView$1(this.label$3(((MainActivity._SHORT[k]+" ")+Core.itemName$1(code)),14,MainActivity._RARITY_COLOR[k]));
let st=Core.statsText$2(code,o.optJSONArray$1("st"));
name$.addView$1(this.text$3(($S.isEmpty$0(st)?"stats unknown":st),12,(-1643534)));
name$.addView$1(this.text$3(($S.equals$1(from,"loot")?"won":($S.equals$1(from,"past")?"in your bag":"added")),12,(-7102284)));
r.addView$2(name$,MainActivity.share$1(1));
this.cell$3(this.number$3(MainActivity.close$1(scrapped),12,(-1643534)),r,60);
this.cell$3(this.number$3(((sold[0]<=0)?"?":((((sold[1]===0)?"~":""))+MainActivity.close$1(sold[0]))),12,(-1643534)),r,70);
this.cell$3(this.label$3(MainActivity._VERDICT[v],14,MainActivity._VERDICT_COLOR[v]),r,54);
box.addView$1(r);
let more=this.column$0();
more.addView$1(this.text$3(((((((("Scraps now: "+$L.Math.round$1(n))+", worth ")+MainActivity.close$1(scrapped))+" coins. Sell it only above ")+MainActivity.close$1(scrapped))+".")+(((q._market!==null)?MainActivity.sales$2(code,q._market):((sold[0]>0)?((" Too few recent sales have "+(($S.isEmpty$0(st)?"known stats to compare":"stats like these")))+", so the market price is an average or the one set in Settings. Check it in the game first."):" No price is known for this piece.")))),12,(-7102284)));
more.addView$2(this.button$2("Take off the list",new (class extends $L.Object {
onClick$1(x){Scanner.dropGear$2(self$1,o);
self$1.render$0();
}
})().$c()),this.below$1(6));
more.setVisibility$1((this._opened.contains$1(key)?0:8));
box.addView$1(more);
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(x){let show=self$1._opened.add$1(key);
if(!show){self$1._opened.remove$1(key);
}more.setVisibility$1((show?0:8));
}
})().$c());
}
this.note$3(box,(("In coins. Market is what new pieces with the same stats last sold for. Tap a piece to see those sales, or to take it off the list. Tap a column to sort by it."+((guessed?" Prices with ~ are estimates, so check those in the game when the two numbers are close.":"")))+" Market tax is not counted."),(-7102284));
}
let past=Scanner.json$2(Scanner.log$1(this),("past:"+p.getString$2("userId","")));
this.note$3(box,("Only spare pieces at 100% durability."+(((skipped===0)?"":(((" "+skipped)+(((skipped===1)?" worn or equipped piece is":" worn or equipped pieces are")))+" left out.")))),(-7102284));
if(!p.contains$1("apiKey")){this.note$3(box,"Without an API key the app only sees the prizes you win from now on. Take off what you sell, scrap or use, and add the rest below.",(-7102284));
}else {if(past.has$1("bad")){this.note$3(box,past.optString$1("bad"),(-887189));
}if(past.has$1("items")){this.note$3(box,((((((("From "+past.optInt$1("n"))+" of your records, read at ")+Scanner.time$1(past.optLong$1("at")))+".")+((past.optBoolean$1("cut")?" There are more records than the app reads, so old pieces may be missing.":"")))+(((past.optInt$1("bare")>0)?((" "+past.optInt$1("bare"))+" did not say which piece they were about."):"")))+" Check the list against your bag: the records do not show if you have used a spare piece since, so take those off."),(-7102284));
}box.addView$2(this.button$2("Read my records again",new (class extends $L.Object {
onClick$1(v){p.edit$0().putBoolean$2("pastWanted",true).apply$0();
self$1.reread$1(false);
}
})().$c()),this.below$1(8));
}
}
static sales$2(code,m){let s=new $L.StringBuilder().$c((m._exact?" Last sales with the same stats: ":((m._sales.size$0()===1)?" Only one recent sale has the same stats: ":" No recent sale has exactly these stats. The closest: ")));
for(let i=0;(i<m._sales.size$0());i++){let d=m._sales.get$1(i);
s.append$1(((i===0)?"":(m._exact?", ":"; "))).append$1(MainActivity.close$1(d[0]));
if((!m._exact&&(m._sales.size$0()>1))){s.append$1(" (").append$1(Core.statsText$2(code,new $L.JSONArray().$c().put$1($J.toInt(d[1])).put$1($J.toInt(d[2])))).append$1(")");
}}
return s.append$1(((m._sales.size$0()===1)?".":". Market is the middle one.")).toString$0();
}
buildFlips$1(p){const self$1=this;let box=this.panel$3(this._pages[4],"Flip: deal checker",(-12723049));
this.note$3(box,"War Era's public data does not list gear that is for sale. Find a piece in the game's market, then check its price here.",(-7102284));
let chosen=new (class extends $L.Object {
run$0(){p.edit$0().putString$2("dealCode",MainActivity.dealCode$1(p)).putLong$2("dealAt",$L.System.currentTimeMillis$0()).apply$0();
Worker.wake$1(false);
}
})().$c();
this.choose$8(box,null,["Com","Unc","Rare","Epic","Leg","Myth"],[1,2,3,4,5,6],"dealRarity",3,[(-1643534),MainActivity._RARITY_COLOR[2],(-10836491),(-4160260),(-1001909),(-887189)],chosen);
this.choose$8(box,null,["Weapon","Helmet","Chest"],[0,1,2],"dealPiece",4,[(-1643534)],chosen);
this.choose$8(box,null,["Gloves","Pants","Boots"],[3,4,5],"dealPiece",4,[(-1643534)],chosen);
let st=this.across$0();
this._dealStat=new $L.EditText().$c(this);
this._dealCrit=new $L.EditText().$c(this);
this._dealAsk=new $L.EditText().$c(this);
this.style$3(this._dealStat,"Armor","Main stat of the piece for sale");
this.style$3(this._dealCrit,"Crit %","Critical chance of the weapon for sale");
this.style$3(this._dealAsk,"Price","Asking price");
this._dealStat.setInputType$1(2);
this._dealCrit.setInputType$1(2);
this._dealAsk.setInputType$1((2|8192));
let typed=new (class extends $L.Object {
beforeTextChanged$4(s,a,b,c){}
onTextChanged$4(s,a,b,c){}
afterTextChanged$1(s){if((self$1._current===4)){self$1.renderDeal$1(p);
}}
})().$c();
for(let e of [this._dealStat,this._dealCrit,this._dealAsk]){let lp=MainActivity.share$1(1);
if((e!==this._dealStat)){lp.leftMargin=this.dp$1(8);
}st.addView$2(e,lp);
e.addTextChangedListener$1(typed);
}
box.addView$2(st,this.below$1(8));
this._dealBox=this.column$0();
box.addView$1(this._dealBox);
box.addView$2(this.button$2("Open this piece in the market",new (class extends $L.Object {
onClick$1(v){chosen.run$0();
try{self$1.startActivity$1(new $L.Intent().$c("android.intent.action.VIEW",$L.Uri.parse$1(("https://app.warera.io/market/equipments?item="+MainActivity.dealCode$1(p)))));
}
catch($e84){$e84=$J.ex($e84);if($e84 instanceof $L.ActivityNotFoundException){let e=$e84;{self$1.say$1("No app can open the game's site");
}
}else throw $e84;}
}
})().$c()),this.below$1(8));
this._floorBox=this.column$0();
this._missedBox=this.column$0();
let track=this.panel$3(this._pages[4],"Flip: bought and scrapped",(-12723049));
this.choose$8(track,null,["24 h","7 days","All"],[1,7,0],"flipDays",7,[(-1643534)],new (class extends $L.Object {
run$0(){self$1.renderFlips$1(p);
}
})().$c());
this._flipBox=this.column$0();
track.addView$1(this._flipBox);
this.panel$3(this._pages[4],"Flip: buy below",(-1001909)).addView$1(this._floorBox);
let missing=this.panel$3(this._pages[4],"Flip: missed bargains",(-887189));
this.choose$8(missing,null,["All","Com","Unc","Rare","Epic"],[0,1,2,3,4],"missedRarity",0,[(-1001909),MainActivity._RARITY_COLOR[1],MainActivity._RARITY_COLOR[2],MainActivity._RARITY_COLOR[3],MainActivity._RARITY_COLOR[4]],null);
missing.addView$1(this._missedBox);
}
static dealCode$1(p){return Core.pieces$1(p.getInt$2("dealRarity",3))[p.getInt$2("dealPiece",4)];
}
static typed$1(e){try{return $L.Double.parseDouble$1($S.replace$2($S.trim$0(e.getText$0().toString$0()),String.fromCharCode(44),String.fromCharCode(46)));
}
catch($e85){$e85=$J.ex($e85);if($e85 instanceof $L.NumberFormatException){let x=$e85;{return 0;
}
}else throw $e85;}
}
renderDeal$1(p){this._dealBox.removeAllViews$0();
let slot=p.getInt$2("dealPiece",4);
let rarity=p.getInt$2("dealRarity",3);
this._dealStat.setHint$1(Lang.tr$1(MainActivity._STAT_NAME[slot]));
this._dealCrit.setVisibility$1(((slot===0)?0:8));
let scrap=Scanner.scrapNow$1(p);
let ask=MainActivity.typed$1(this._dealAsk);
if((scrap<=0)){this.note$3(this._dealBox,"Prices are still loading.",(-7102284));
return;
}
let code=MainActivity.dealCode$1(p);
let sold=Scanner.sale$2(p,code);
let stats=new $L.JSONArray().$c().put$1($J.toInt(MainActivity.typed$1(this._dealStat)));
if((slot===0)){stats.put$1($J.toInt(MainActivity.typed$1(this._dealCrit)));
}let full=((MainActivity.typed$1(this._dealStat)>0)&&(((slot!==0)||(MainActivity.typed$1(this._dealCrit)>0))));
let m=(((sold===null)||!full)?null:Core.market$2(sold.optJSONArray$1("p"),stats));
let d=Core.deal$4(rarity,scrap,m,ask);
let name$=((Core._RARITY[rarity]+" ")+Core.itemName$1(code));
if((ask>0)){let sure=((d._does===1)&&(ask<d._scrapped));
let r=this.across$0();
r.addView$2(this.label$3(((d._does===1)?"BUY":((d._does===2)?"MAYBE":"SKIP")),22,((d._does===1)?(-12723049):((d._does===2)?(-1001909):(-887189)))),MainActivity.share$1(1));
r.addView$1(this.number$3(((((d.profit$1(ask)>0)?"+":""))+MainActivity.close$1(d.profit$1(ask))),18,((d.profit$1(ask)>0)?(-12723049):(-887189))));
this._dealBox.addView$2(r,this.below$1(8));
this.note$3(this._dealBox,((d._does===0)?"It costs as much as it is worth, or more.":(sure?((((("Even as scraps it brings "+MainActivity.close$1(d._scrapped))+", so ")+MainActivity.close$1((d._scrapped-ask)))+" more than you pay.")+((d.asScraps$0()?"":((" Selling it on may bring "+MainActivity.close$1(d._sold))+".")))):((d._does===1)?(("You earn this only by selling it on. As scraps it brings "+MainActivity.close$1(d._scrapped))+"."):(("The market price is an estimate, so look at the sales below first. As scraps it brings "+MainActivity.close$1(d._scrapped))+".")))),(-1643534));
}
this.note$3(this._dealBox,((((((((name$+((full?(", "+Core.statsText$2(code,stats)):"")))+": buy below ")+MainActivity.close$1(d._value))+" (")+((d.asScraps$0()?"its scraps":"what it sells for")))+"). Scraps: ")+MainActivity.close$1(d._scrapped))+"."),((ask>0)?(-7102284):(-1643534)));
if((m!==null)){this.note$3(this._dealBox,$S.trim$0(MainActivity.sales$2(code,m)),(-7102284));
}else if(!p.contains$1("apiKey")){this.note$3(this._dealBox,"Without an API key only the scrap value is known. Add one in Settings to compare with sales.",(-1001909));
}else if(((sold===null)||(sold.optInt$1("ver")<3))){this.note$3(this._dealBox,"Reading its sales\u2026",(-1001909));
}else if(!full){this.note$3(this._dealBox,"Type its stats to compare with sales.",(-7102284));
}else {this.note$3(this._dealBox,"Too few recent sales are close to these stats, so only the scraps count.",(-7102284));
}if(((sold!==null)&&(sold.optDouble$1("d")>0))){this.note$3(this._dealBox,(("About "+$L.Math.round$1(sold.optDouble$1("d")))+" are sold a day, with any stats."),(-7102284));
}}
renderFlips$1(p){const self$1=this;this._flipBox.removeAllViews$0();
if(!p.contains$1("apiKey")){this.note$3(this._flipBox,"This needs an API key, which you can add in Settings.",(-7102284));
return;
}
let user=p.getString$2("userId","");
let o=Scanner.json$2(Scanner.log$1(this),("flips:"+user));
let past=Scanner.json$2(Scanner.log$1(this),("past:"+user));
if(past.has$1("bad")){this.note$3(this._flipBox,past.optString$1("bad"),(-887189));
}let done=o.optJSONArray$1("done");
if((done===null)){if(!past.has$1("bad")){this.note$3(this._flipBox,"Reading your gear records",(-1001909));
}return;
}
let days=p.getInt$2("flipDays",7);
let since=((days===0)?0:($L.System.currentTimeMillis$0()-(days*86400000)));
let scrap=Scanner.scrapNow$1(p);
let all=Core.sum$3(done,0,since);
if((all._n===0)){this.note$3(this._flipBox,"No piece you bought was scrapped in this time.",(-1643534));
}else {let sum=this.across$0();
this.fact$4(sum,"Profit so far",((((all.profit$0()>0)?"+":""))+MainActivity.close$1(all.profit$0())),((all.profit$0()>=0)?(-12723049):(-887189)));
this.fact$4(sum,"Paid",MainActivity.close$1(all._paid),(-1643534));
this.fact$4(sum,"Sold for",MainActivity.close$1(all._got),(-1001909));
this._flipBox.addView$2(sum,this.below$1(8));
let h=this.across$0();
h.addView$2(this.label$3("Pieces",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("Scraps",12,(-7102284)),h,64);
this.cell$3(this.label$3("Paid",12,(-7102284)),h,64);
this.cell$3(this.label$3("Profit",12,(-7102284)),h,72);
this._flipBox.addView$1(h);
for(let k=1;(k<=6);k++){let f=Core.sum$3(done,k,since);
if((f._n===0)){continue;
}this.line$3(this._flipBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(36));
r.addView$2(this.label$3(((f._n+" ")+Core._RARITY[k]),14,MainActivity._RARITY_COLOR[k]),MainActivity.share$1(1));
this.cell$3(this.number$3(Core.need$1($L.Math.round$1(f._scraps)),14,(-1643534)),r,64);
this.cell$3(this.number$3(MainActivity.close$1(f._paid),14,(-7102284)),r,64);
this.cell$3(((f._sold>0)?this.number$3(((((f.profit$0()>0)?"+":""))+MainActivity.close$1(f.profit$0())),14,((f.profit$0()>=0)?(-12723049):(-887189))):this.number$3("-",14,(-7102284))),r,72);
this._flipBox.addView$1(r);
}
this.line$3(this._flipBox,3,3);
this.note$3(this._flipBox,(((((Core.need$1($L.Math.round$1(all._sold))+" of ")+Core.need$1($L.Math.round$1(all._scraps)))+" scraps sold")+(((all._sold>0)?(((", at "+$L.String.format$3($L.Locale.ENGLISH,"%.3f",[(all._got/all._sold)]))+" each. The pieces they came from cost ")+MainActivity.close$1(all._cost)):"")))+"."),(-1643534));
if((($L.Math.round$1(all.left$0())>0)&&(scrap>0))){let more=((all.left$0()*scrap)-((all._paid-all._cost)));
this.note$3(this._flipBox,((((((Core.need$1($L.Math.round$1(all.left$0()))+" scraps are not sold yet. Now they would bring ")+MainActivity.close$1((all.left$0()*scrap)))+", a profit of ")+(((more>0)?"+":"")))+MainActivity.close$1(more))+"."),(-1001909));
}
}
let open$=o.optInt$1("open");
if((open$>0)){this.note$3(this._flipBox,((((open$+(((open$===1)?" piece you bought is":" pieces you bought are")))+" neither scrapped nor resold. Paid: ")+MainActivity.close$1(o.optDouble$1("openPaid")))+"."),(-7102284));
}let worn=Core.sum$3(o.optJSONArray$1("worn"),0,since);
if((worn._n>0)){this.note$3(this._flipBox,((((((worn._n+(((worn._n===1)?" piece you bought was":" pieces you bought were")))+" worn when scrapped, so left out. Paid: ")+MainActivity.close$1(worn._paid))+". Scraps: about ")+Core.need$1($L.Math.round$1(worn._scraps)))+"."),(-7102284));
}let other=o.optInt$1("other");
let bare=o.optInt$1("bare");
if((other>0)){this.note$3(this._flipBox,((other+(((other===1)?" other scrapped piece was":" other scrapped pieces were")))+" not found among your purchases, so left out."),(-7102284));
}if((bare>0)){this.note$3(this._flipBox,((bare+(((bare===1)?" scrapping record did":" scrapping records did")))+" not say which piece it was about."),(-1001909));
}this.note$3(this._flipBox,"Only counts pieces you bought, then scrapped at 100% durability, then sold as scraps. When you sell scraps, the ones from bought pieces count as sold first, never more than you had. Scraps you used for crafting still show as not sold.",(-7102284));
this.note$3(this._flipBox,((("Read at "+Scanner.time$1(o.optLong$1("at")))+".")+((o.optBoolean$1("cut")?" There are more records than the app reads, so old flips may be missing.":""))),(-7102284));
this._flipBox.addView$2(this.button$2("Read my records again",new (class extends $L.Object {
onClick$1(v){p.edit$0().putBoolean$2("pastWanted",true).apply$0();
self$1.reread$1(false);
}
})().$c()),this.below$1(8));
}
renderFloors$1(p){this._floorBox.removeAllViews$0();
let scrap=Scanner.scrapNow$1(p);
if((scrap<=0)){this.note$3(this._floorBox,"Prices are still loading.",(-7102284));
return;
}
let h=this.across$0();
h.addView$2(this.label$3("Any piece",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("Scraps",12,(-7102284)),h,70);
this.cell$3(this.label$3("Buy below",12,(-7102284)),h,96);
this._floorBox.addView$1(h);
for(let k=1;(k<=6);k++){this.line$3(this._floorBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(36));
r.addView$2(this.label$3(Core._RARITY[k],14,MainActivity._RARITY_COLOR[k]),MainActivity.share$1(1));
this.cell$3(this.number$3($L.String.valueOf$1(Core._SCRAPS[k]),14,(-7102284)),r,70);
this.cell$3(this.number$3(MainActivity.close$1((Core._SCRAPS[k]*scrap)),14,(-12723049)),r,96);
this._floorBox.addView$1(r);
}
this.note$3(this._floorBox,(("At 100% durability, any piece cheaper than this earns by scrapping it. Scraps at "+MainActivity.close$1(scrap))+", the best offer from buyers. The game shows prices with your country's market tax in them, so compare with the price you see."),(-7102284));
}
renderHours$1(p){const self$1=this;let all=Scanner.json$2(p,"hours");
let pick=p.getInt$2("missedRarity",0);
let seen=0;
this._missedBox.addView$2(this.label$3("Best hours to trade",14,(-1001909)),this.below$1(4));
let v=Core.missedByHour$3(all,pick,false);
let coins=Core.missedByHour$3(all,pick,true);
let l=$J.arr([24],null);
let best=new $L.ArrayList().$c();
for(let h=0;(h<24);h++){l[h]=(((((h<10)?"0":""))+h)+":00");
if(!$L.Double.isNaN$1(v[h])){seen++;
if((v[h]>0)){best.add$1(h);
}}
}
if((seen===0)){this.note$3(this._missedBox,"Sales are read once an hour from now on. The hours fill in while the app is open or loads in the background.",(-7102284));
return;
}
let by=v;
$L.Collections.sort$2(best,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2(by[b],by[a]);
}
})().$c());
let c=new Chart().$c$1(this);
c.show$4(v,l,true,((pick===0)?(-1001909):MainActivity._RARITY_COLOR[pick]));
this._missedBox.addView$2(c,new $L.LinearLayout$LayoutParams().$c((-1),this.dp$1(150)));
this.note$3(this._missedBox,"Missed bargains an hour, by your time of day. Tap a bar to read it.",(-7102284));
for(let i=0;(i<$L.Math.min$2(3,best.size$0()));i++){let h=best.get$1(i);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(34));
r.addView$2(this.label$3(((((l[h]+" to ")+((((((h+1))%24)<10)?"0":"")))+(((h+1))%24))+":00"),14,((i===0)?(-12723049):(-1643534))),MainActivity.share$1(1));
this.two$5(r,(MainActivity.amount$1(v[h])+" an hour"),(("worth "+MainActivity.amount$1(coins[h]))+" coins"),130,((i===0)?(-12723049):(-1643534)));
this._missedBox.addView$1(r);
}
let sum=0;
let part=$J.arr([(4+1)],0);
for(let r=1;(r<=4);r++){for(let x of Core.missedByHour$3(all,r,false)){if(!$L.Double.isNaN$1(x)){part[r]=(part[r]+x);
}}sum=(sum+part[r]);
}
if((sum>0)){this.line$3(this._missedBox,4,4);
for(let r=1;(r<=4);r++){let x=this.across$0();
x.setMinimumHeight$1(this.dp$1(28));
x.addView$2(this.label$3(Core._RARITY[r],13,MainActivity._RARITY_COLOR[r]),MainActivity.share$1(1));
x.addView$1(this.number$3($L.String.format$3($L.Locale.ENGLISH,"%.0f%% of them",[((100*part[r])/sum)]),13,(-1643534)));
this._missedBox.addView$1(x);
}
}
this.note$3(this._missedBox,((((seen<24)?(("Seen "+seen)+" of 24 hours so far. "):""))+"It gets better with every day. Hours with no bar had no bargain or are not seen yet."),((seen<24)?(-1001909):(-7102284)));
this.line$3(this._missedBox,6,4);
}
renderMissed$1(p){const self$1=this;this._missedBox.removeAllViews$0();
if(!p.contains$1("apiKey")){this.note$3(this._missedBox,"This needs an API key, which you can add in Settings.",(-7102284));
return;
}
if(Core._keyRefused){this.note$3(this._missedBox,"The game no longer accepts your API key. Make a new one in the game and add it in Settings.",(-887189));
}this.renderHours$1(p);
let all=Scanner.sales$1(p);
let rows=new $L.ArrayList().$c();
let read=0;
let it=all.keys$0();
while(it.hasNext$0()){let code=it.next$0();
let one=Scanner.sale$2(p,code);
let b=((one===null)?null:one.optJSONObject$1("b"));
if((((b===null)||!Core.isGear$1(code))||(Core.rarity$1(code)>4))){continue;
}read++;
if((b.optInt$1("n")>0)){rows.add$1([code,b,((b.optDouble$1("sum")/$L.Math.max$2(1,b.optDouble$1("hours")))*24)]);
}}
$L.Collections.sort$2(rows,new (class extends $L.Object {
compare$2(a,b){return $L.Double.compare$2(b[2],a[2]);
}
})().$c());
if((read<Math.imul(6,4))){this.note$3(this._missedBox,(((("Sales read for "+read)+" of ")+Math.imul(6,4))+" pieces so far."),(-1001909));
}if(rows.isEmpty$0()){if((read>0)){this.note$3(this._missedBox,"No recent sale was below what the piece was worth.",(-1643534));
}return;
}
this.note$3(this._missedBox,"Pieces that sold for less than they were worth. Watch the top ones in the market.",(-7102284));
for(let i=0;(i<$L.Math.min$2((this._opened.contains$1("all missed")?36:8),rows.size$0()));i++){let code=rows.get$1(i)[0];
let key=("missed "+code);
let b=rows.get$1(i)[1];
this.line$3(this._missedBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let l=this.column$0();
l.addView$1(this.label$3(((Core._RARITY[Core.rarity$1(code)]+" ")+Core.itemName$1(code)),14,MainActivity._RARITY_COLOR[Core.rarity$1(code)]));
let hours=b.optDouble$1("hours");
l.addView$1(this.text$3(((((b.optInt$1("n")+" of ")+b.optInt$1("of"))+" sales in ")+(((hours<48)?(MainActivity.amount$1(hours)+" h"):($L.Math.round$1((hours/24))+" days")))),12,(-7102284)));
r.addView$2(l,MainActivity.share$1(1));
this.two$5(r,("+"+MainActivity.close$1((b.optDouble$1("sum")/b.optInt$1("n")))),"each, average",104,(-12723049));
this._missedBox.addView$1(r);
let more=this.column$0();
let best=b.optJSONArray$1("best");
for(let j=0;((best!==null)&&(j<best.length$0()));j++){let q=best.optJSONArray$1(j);
let st=new $L.JSONArray().$c();
for(let k=4;(k<q.length$0());k++){st.put$1(q.opt$1(k));
}let stats=Core.statsText$2(code,st);
this.note$3(more,((((((((($S.isEmpty$0(stats)?"":(stats+": ")))+"sold for ")+MainActivity.close$1(q.optDouble$1(0)))+", worth ")+MainActivity.close$1(q.optDouble$1(1)))+(((q.optInt$1(2)===1)?" as scraps":" on the market")))+(((q.optLong$1(3)>0)?(", "+Scanner.day$1(q.optLong$1(3))):"")))+"."),(-7102284));
}
more.setVisibility$1((this._opened.contains$1(key)?0:8));
this._missedBox.addView$1(more);
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(x){let show=self$1._opened.add$1(key);
if(!show){self$1._opened.remove$1(key);
}more.setVisibility$1((show?0:8));
}
})().$c());
}
if((rows.size$0()>8)){this._missedBox.addView$2(this.button$2((this._opened.contains$1("all missed")?"Show fewer":("Show all "+rows.size$0())),new (class extends $L.Object {
onClick$1(v){if(!self$1._opened.remove$1("all missed")){self$1._opened.add$1("all missed");
}self$1.renderMissed$1(Scanner.prefs$1(self$1));
}
})().$c()),this.below$1(8));
}this.note$3(this._missedBox,"Worth is the scraps at the price when read, or the middle price of at least three other sales with the same stats. Tap a piece for its best ones. These are already sold, and other players look for them too.",(-7102284));
}
static since$1(days){if((days===0)){return 0;
}if((days>0)){return ($L.System.currentTimeMillis$0()-(days*86400000));
}let c=$L.Calendar.getInstance$0();
c.set$2(11,0);
c.set$2(12,0);
c.set$2(13,0);
c.set$2(14,0);
return c.getTimeInMillis$0();
}
renderLog$1(p){const self$1=this;this._logBox.removeAllViews$0();
let days=p.getInt$2("logDays",7);
let fights=Scanner.json$2(Scanner.log$1(this),("fights:"+p.getString$2("userId","")));
let l=Core.log$5$JSONObject$long$Priced$double$double(fights,MainActivity.since$1(days),Scanner.priced$1(p),Scanner.price$2(p,"case1"),Scanner.price$2(p,"case2"));
this._logChart.setVisibility$1(((l._battles===0)?8:0));
if((((l._battles===0)&&(days===(-1)))&&(fights.length$0()>0))){this.note$3(this._logBox,"No battles yet today.",(-1643534));
return;
}
if((l._battles===0)){this.note$3(this._logBox,"Battles you fight in are logged here from now on. Prizes are added when a round or battle ends.",(-1643534));
return;
}
let sum=this.across$0();
this.fact$4(sum,"Profit",$L.String.format$3($L.Locale.ENGLISH,"%+.1f",[l.net$0()]),((l.net$0()>=0)?(-12723049):(-887189)));
this.fact$4(sum,"Won",MainActivity.amount$1(l.earned$0()),(-1643534));
this.fact$4(sum,"Spent",MainActivity.amount$1(l._spent),(-1643534));
this._logBox.addView$2(sum,this.below$1(8));
this.note$3(this._logBox,((((((((l._battles+(((l._battles===1)?" battle, ":" battles, ")))+l._hits)+(((l._hits===1)?" hit, ":" hits, ")))+Core.need$1($L.Math.round$1(l._damage)))+" damage, ")+Core.exact$1(l._health))+" health. ")+(((l._hits===0)?"":(($L.String.format$3($L.Locale.ENGLISH,"%+.2f",[(l.net$0()/l._hits)])+" coins a hit")+(((l._damage<1)?".":($L.String.format$3($L.Locale.ENGLISH,", %+.2f",[((l.net$0()/l._damage)*1000)])+" for each 1,000 damage."))))))),(-1643534));
this.drawLog$3(p,fights,days);
this.renderRecord$1(Core.record$2(fights,MainActivity.since$1(days)));
for(let k=6;(k>=1);k--){if((l._won[k]>0)){this.fromTo$3(((l._won[k]+" ")+$S.toLowerCase$0(Core._RARITY[k])),l._coins[k],MainActivity._RARITY_COLOR[k]);
}}if((l._caseCount>0)){this.fromTo$3((l._caseCount+(((l._caseCount===1)?" case":" cases"))),l._cases,(-1643534));
}if((l._money>0.005)){this.fromTo$3("Bounty and contract money",l._money,(-1643534));
}if((l._empty>0)){this.fromTo$3(((l._empty+(((l._empty===1)?" battle":" battles")))+" with nothing won"),(-l._emptySpent),(-887189));
}let last=new $L.ArrayList().$c();
let it=fights.keys$0();
while(it.hasNext$0()){let id=it.next$0();
let o=fights.optJSONObject$1(id);
if((o!==null)){last.add$1(o);
}}
$L.Collections.sort$2(last,new (class extends $L.Object {
compare$2(x,y){return $L.Long.compare$2(y.optLong$1("at"),x.optLong$1("at"));
}
})().$c());
for(let i=0;(i<$L.Math.min$2(8,last.size$0()));i++){let o=last.get$1(i);
let one=new $L.JSONObject().$c();
try{one.put$2("x",o);
}
catch($e86){$e86=$J.ex($e86);if($e86 instanceof $L.JSONException){let e=$e86;{continue;
}
}else throw $e86;}
let b=Core.log$5$JSONObject$long$Priced$double$double(one,0,Scanner.priced$1(p),Scanner.price$2(p,"case1"),Scanner.price$2(p,"case2"));
this.line$3(this._logBox,3,3);
let r=this.across$0();
let name$=this.column$0();
name$.addView$1(this.label$3(($S.isEmpty$0(o.optString$1("t"))?"Battle":o.optString$1("t")),13,(-1643534)));
let got=new $L.StringBuilder().$c((((o.optInt$1("hits")+(((o.optInt$1("hits")===1)?" hit, ":" hits, ")))+Core.need$1($L.Math.round$1(o.optDouble$2("dmg",0))))+" damage"));
let loot=o.optJSONArray$1("loot");
for(let j=0;((loot!==null)&&(j<loot.length$0()));j++){let code=loot.optJSONObject$1(j).optString$1("i");
got.append$1(", ").append$1($S.toLowerCase$0(Core._RARITY[Core.rarity$1(code)])).append$1(" ").append$1(Core.itemName$1(code));
}
if((b._caseCount>0)){got.append$1(", ").append$1(b._caseCount).append$1(((b._caseCount===1)?" case":" cases"));
}if((o.optInt$1("ph")>0)){got.append$1(", predicted ").append$1(Core.need$1($L.Math.round$1(o.optDouble$2("pd",0)))).append$1(((o.optInt$1("ph")===o.optInt$1("hits"))?"":((" for "+o.optInt$1("ph"))+(((o.optInt$1("ph")===1)?" of them":" of the hits")))));
}if(!o.has$1("ended")){got.append$1(", still open");
}name$.addView$1(this.text$3(got.toString$0(),12,(-7102284)));
r.addView$2(name$,MainActivity.share$1(1));
this.cell$3(this.number$3($L.String.format$3($L.Locale.ENGLISH,"%+.1f",[b.net$0()]),13,((b.net$0()>=0)?(-12723049):(-887189))),r,70);
this._logBox.addView$1(r);
}
this.note$3(this._logBox,"Spent is ammo and gear wear when you hit. Won is at today's prices. Health is not priced, because it refills.",(-7102284));
}
drawLog$3(p,fights,days){let now=$L.System.currentTimeMillis$0();
let first=now;
let it=fights.keys$0();
while(it.hasNext$0()){let o=fights.optJSONObject$1(it.next$0());
if(((o!==null)&&(o.optLong$1("at")>0))){first=$L.Math.min$2(first,o.optLong$1("at"));
}}
let edges=MainActivity.borders$3(days,first,now);
edges[0]=$L.Math.min$2(edges[0],((days===0)?first:MainActivity.since$1(days)));
let v;
try{v=Core.profits$5(fights,edges,Scanner.priced$1(p),Scanner.price$2(p,"case1"),Scanner.price$2(p,"case2"));
}
catch($e87){$e87=$J.ex($e87);if($e87 instanceof $L.JSONException){let e=$e87;{return;
}
}else throw $e87;}
let total=(p.getInt$2("logLine",0)===1);
let f=new $L.SimpleDateFormat().$c((((days===1)||(days===(-1)))?"HH:mm":"d MMM"),Lang.locale$0());
let names=$J.arr([v.length],null);
for(let i=0;(i<v.length);i++){names[i]=f.format$1(new $L.Date().$c(edges[i]));
if((total&&(i>0))){v[i]=(v[i]+v[(i-1)]);
}}
this._logChart.show$4(v,names,!total,(-1001909));
this._logChart.setContentDescription$1(Lang.tr$1((total?"Snipe profit, added up":"Snipe profit over time")));
}
renderRecord$1(r){this.line$3(this._logBox,8,6);
this._logBox.addView$1(this.label$3("Predicted and real",14,(-1001909)));
let prizes=((r._shown[1]+r._shown[2])+r._shown[3]);
if(((r._hits===0)&&(prizes===0))){this.note$3(this._logBox,"This fills in from your next fights: the damage the app expected beside what you did, and which prizes you held really came.",(-7102284));
this.line$3(this._logBox,8,4);
return;
}
if((r._hits>0)){let off=((((r._did/r._said)-1))*100);
this.note$3(this._logBox,((((((((("A hit was predicted at "+Core.need$1($L.Math.round$1((r._said/r._hits))))+" damage and did ")+Core.need$1($L.Math.round$1((r._did/r._hits))))+", ")+((($L.Math.abs$1(off)<0.5)?"the same":($L.String.format$3($L.Locale.ENGLISH,"%.0f",[$L.Math.abs$1(off)])+(((off>0)?"% more":"% less"))))))+", over ")+r._hits)+(((r._hits===1)?" hit.":" hits.")))+(((r._hits<50)?" Crits and misses make this jump until about 50 hits.":""))),(-1643534));
}
for(let k=1;(k<=3);k++){if((r._shown[k]>0)){let row=this.across$0();
row.addView$2(this.label$3(("Prizes last shown as "+MainActivity._RISK[k]),13,MainActivity._RISK_COLOR[k]),MainActivity.share$1(1));
this.cell$3(this.number$3((((r._came[k]+" of ")+r._shown[k])+" came"),13,(-1643534)),row,110);
this._logBox.addView$2(row,this.below$1(4));
}
}this.line$3(this._logBox,8,4);
}
fromTo$3(name$,coins,color){let r=this.across$0();
r.addView$2(this.label$3(name$,13,color),MainActivity.share$1(1));
this.cell$3(this.number$3($L.String.format$3($L.Locale.ENGLISH,"%+.1f",[coins]),13,(-1643534)),r,80);
this._logBox.addView$2(r,this.below$1(4));
}
static sellCode$1(p){return p.getString$2("bookCode","scraps");
}
goodCodes$1(p){const self$1=this;let codes=new $L.ArrayList().$c();
let it=Scanner.json$2(p,"goods").keys$0();
while(it.hasNext$0()){codes.add$1(it.next$0());
}if(codes.isEmpty$0()){codes.addAll$1($L.Arrays.asList$1(["iron","steel","limestone","concrete","lead","lightAmmo","scraps","case1","case2"]));
}$L.Collections.sort$2(codes,new (class extends $L.Object {
compare$2(x,y){return $S.compareTo$1(Core.goodName$1(x),Core.goodName$1(y));
}
})().$c());
return codes;
}
buildSell$1(p){const self$1=this;let box=this.panel$3(this._pages[6],"Sell now or wait",(-12723049));
let codes=this.goodCodes$1(p);
if(!codes.contains$1(MainActivity.sellCode$1(p))){codes.add$1(MainActivity.sellCode$1(p));
}let names=$J.arr([codes.size$0()],null);
for(let i=0;(i<names.length);i++){names[i]=Core.goodName$1(codes.get$1(i));
}let r=this.across$0();
let good=new $L.Spinner().$c(this);
let a=new $L.ArrayAdapter().$c(this,17367048,Lang.all$1(names));
a.setDropDownViewResource$1(17367049);
good.setAdapter$1(a);
good.setSelection$1(codes.indexOf$1(MainActivity.sellCode$1(p)));
good.setMinimumHeight$1(this.dp$1(48));
good.setContentDescription$1(Lang.tr$1("Good to sell"));
good.setOnItemSelectedListener$1(new (class extends $L.Object {
onItemSelected$4(q,v,pos,id){if($S.equals$1(codes.get$1(pos),MainActivity.sellCode$1(p))){return;
}p.edit$0().putString$2("bookCode",codes.get$1(pos)).apply$0();
self$1.market$1$SharedPreferences(p);
}
onNothingSelected$1(q){}
})().$c());
r.addView$2(good,MainActivity.share$1(1));
this._sellAmount=new $L.EditText().$c(this);
this._sellAmount.setInputType$1(2);
this.style$3(this._sellAmount,"How many","How many you want to sell");
this._sellAmount.addTextChangedListener$1(new (class extends $L.Object {
beforeTextChanged$4(s,x,y,z){}
onTextChanged$4(s,x,y,z){}
afterTextChanged$1(s){if((self$1._current!==6)){return;
}let now=$L.System.currentTimeMillis$0();
let b=Core$Book.load$1(Scanner.json$2(p,"book"));
if((((MainActivity.typed$1(self$1._sellAmount)>0)&&((!$S.equals$1(b._code,MainActivity.sellCode$1(p))||((now-b._at)>60000))))&&((now-self$1._asked)>15000))){self$1._asked=now;
self$1.market$1$SharedPreferences(p);
}
else {self$1.renderSell$1(p);
}}
})().$c());
let right=MainActivity.share$1(1);
right.leftMargin=this.dp$1(8);
r.addView$2(this._sellAmount,right);
box.addView$2(r,this.below$1(8));
this._sellBox=this.column$0();
box.addView$1(this._sellBox);
box.addView$2(this.button$2("Read the market now",new (class extends $L.Object {
onClick$1(v){self$1.market$1$SharedPreferences(p);
}
})().$c()),this.below$1(8));
}
market$1$SharedPreferences(p){Worker.book$2(this,MainActivity.sellCode$1(p));
this.renderSell$1(p);
}
renderSell$1(p){this._sellBox.removeAllViews$0();
let b=Core$Book.load$1(Scanner.json$2(p,"book"));
let n=MainActivity.typed$1(this._sellAmount);
if(Worker._booking){this.note$3(this._sellBox,"Reading the market\u2026",(-1001909));
}else if(!$S.isEmpty$0(Worker._badBook)){this.note$3(this._sellBox,Worker._badBook,(-887189));
}if(!$S.equals$1(b._code,MainActivity.sellCode$1(p))){if(!Worker._booking){this.note$3(this._sellBox,"Type how many you have. The app then reads who is buying now, and tells you whether a sell order is worth the wait.",(-7102284));
}return;
}
if((n>0)){let s=Core.sellNow$2(b,n);
if((s._sold<=0)){this.note$3(this._sellBox,"Nobody is buying this now, so only a sell order can work.",(-1643534));
}else {let top$=this.across$0();
top$.addView$2(this.label$3(((s._does===1)?"SELL NOW":"PLACE AN ORDER"),20,((s._does===1)?(-12723049):(-1001909))),MainActivity.share$1(1));
this._sellBox.addView$2(top$,this.below$1(8));
let sum=this.across$0();
this.fact$4(sum,"Now",MainActivity.much$1(s._now),((s._does===1)?(-12723049):(-1643534)));
this.fact$4(sum,"With an order",((s._price>0)?MainActivity.much$1(s._order):"?"),((s._does===2)?(-1001909):(-1643534)));
this.fact$4(sum,"Difference",((s._price>0)?((((s.gain$0()>0)?"+":""))+MainActivity.much$1(s.gain$0())):"?"),(-7102284));
this._sellBox.addView$2(sum,this.below$1(8));
if((s._sold<n)){this.note$3(this._sellBox,(((((("Buyers want only "+Core.need$1($J.toLong(s._sold)))+" of your ")+Core.need$1($J.toLong(n)))+" now")+((b._moreBuy?", in the 100 best orders the game lists":"")))+". Both totals are for that many."),(-1001909));
}this.note$3(this._sellBox,((s._last<(b.bid$0()-(0.001/2)))?(((((("Now: from "+MainActivity.close$1(b.bid$0()))+" down to ")+MainActivity.close$1(s._last))+", on average ")+MainActivity.close$1((s._now/s._sold)))+" each."):(("Now: "+MainActivity.close$1(b.bid$0()))+" each.")),(-1643534));
}
if((s._price>0)){this.note$3(this._sellBox,(s._first?(("Order: "+MainActivity.close$1(s._price))+" each. That would be the cheapest offer, so it sells first until someone goes lower."):((((("Order: "+MainActivity.close$1(s._price))+" each, beside ")+((((b._sell.size$0()===1)&&b._moreSell)?"at least ":"")))+Core.need$1($J.toLong(s._ahead)))+" already offered at that price.")),(-1643534));
if((s._days>0)){this.note$3(this._sellBox,(("At the latest pace, that takes at least "+MainActivity.lasting$1(s._days))+"."),(-1643534));
}if((s._sold>0)){this.note$3(this._sellBox,((s._does===1)?(("Waiting would bring only "+MainActivity.percent$1(s.part$0()))+" more, and the price can fall meanwhile."):(("Waiting would bring "+MainActivity.percent$1(s.part$0()))+" more, if the price holds.")),(-7102284));
}}
this.line$3(this._sellBox,8,4);
}
let h=this.across$0();
h.addView$2(this.label$3("Buyers",12,(-12723049)),MainActivity.share$1(1));
h.addView$2(this.label$3("Sellers",12,(-887189)),MainActivity.share$1(1));
this._sellBox.addView$2(h,this.below$1(8));
if((b._buy.isEmpty$0()&&b._sell.isEmpty$0())){this.note$3(this._sellBox,"There are no orders for this good now.",(-7102284));
}for(let i=0;((i<4)&&(((i<b._buy.size$0())||(i<b._sell.size$0()))));i++){let r=this.across$0();
r.addView$2(this.number$3(((i<b._buy.size$0())?((MainActivity.close$1(b._buy.get$1(i)[0])+"  x ")+Core.need$1($J.toLong(b._buy.get$1(i)[1]))):""),13,(-1643534)),MainActivity.share$1(1));
r.addView$2(this.number$3(((i<b._sell.size$0())?((MainActivity.close$1(b._sell.get$1(i)[0])+"  x ")+Core.need$1($J.toLong(b._sell.get$1(i)[1]))):""),13,(-1643534)),MainActivity.share$1(1));
this._sellBox.addView$2(r,this.below$1(3));
}
if((b._perDay>0)){this.note$3(this._sellBox,(((("All players trade about "+Core.need$1($L.Math.round$1(b._perDay)))+" a day, judged from the last ")+MainActivity.lasting$1((b._over/24)))+"."),(-7102284));
}else if(!p.contains$1("apiKey")){this.note$3(this._sellBox,"With an API key the app can also say how long an order may take.",(-7102284));
}this.note$3(this._sellBox,(("Read at "+Scanner.time$1(b._at))+". Orders change all the time, so check the price in the game before you sell. Market tax is not counted."),((($L.System.currentTimeMillis$0()-b._at)>(5*60000))?(-1001909):(-7102284)));
}
static much$1(v){return (($L.Math.abs$1(v)<10000)?$L.String.format$3($L.Locale.ENGLISH,"%,.2f",[v]):$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[v]));
}
static percent$1(v){return $L.String.format$3($L.Locale.ENGLISH,"%.1f%%",[(v*100)]);
}
static lasting$1(days){let min=$L.Math.max$2(1,$L.Math.round$1((days*1440)));
let hours=$L.Math.round$1((days*24));
return ((min<90)?(min+(((min===1)?" minute":" minutes"))):((hours<48)?(hours+" hours"):($L.Math.round$1(days)+" days")));
}
buildDiary$1(p){let box=this.panel$3(this._pages[6],"My accounts",(-1001909));
this.choose$8(box,null,["Profit","Capital","Ledger","Coins"],[0,1,2,3],"booksView",0,[(-12723049),(-10836491),(-4160260),(-1001909)],null);
this.choose$8(box,null,["Today","Yesterday","7 days","30 days"],[0,1,7,30],"diaryDays",0,[(-1643534)],null);
this._diaryBox=this.column$0();
box.addView$1(this._diaryBox);
}
static account$1(code){for(let a of MainActivity._ACCOUNTS){if($S.equals$1(a[0],code)){return a[1];
}}return code;
}
entry$5(name$,value,nameColor,color,size){this.entry$6(this._diaryBox,name$,value,nameColor,color,size);
}
entry$6(box,name$,value,nameColor,color,size){let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(28));
r.addView$2(this.label$3(name$,size,nameColor),MainActivity.share$1(1));
r.addView$1(this.number$3(value,size,color));
box.addView$1(r);
}
renderProfit$1(a){let in$=Books.income$1(a);
let out=Books.expenses$1(a);
let profit=(in$-out);
let sum=this.across$0();
this.fact$4(sum,"Income",MainActivity.much$1(in$),(-12723049));
this.fact$4(sum,"Expenses",MainActivity.much$1(out),(-887189));
this.fact$4(sum,"Profit",MainActivity.signed$1(profit),((profit>=0)?(-12723049):(-887189)));
this._diaryBox.addView$2(sum,this.below$1(8));
this.line$3(this._diaryBox,8,4);
for(let k of Books._INCOME){let v=(-Books.net$2(a,k));
if((v!==0)){this.entry$5(MainActivity.account$1(k),MainActivity.signed$1(v),(-1643534),((v>=0)?(-12723049):(-887189)),14);
}}
for(let k of Books._EXPENSE){let v=(-Books.net$2(a,k));
if((v!==0)){this.entry$5(MainActivity.account$1(k),MainActivity.signed$1(v),(-1643534),((v>=0)?(-12723049):(-887189)),14);
}}
if(((in$===0)&&(out===0))){this.note$3(this._diaryBox,"No income or expenses in this time.",(-7102284));
}this._diaryBox.addView$2(this.label$3("Turned into things you own",12,(-10836491)),this.below$1(12));
this.line$3(this._diaryBox,4,4);
let steel=Books.net$2(a,"#steel");
let concrete=Books.net$2(a,"#concrete");
this.entry$5("Factories",MainActivity.signed$1(Books.net$2(a,"factories")),(-1643534),(-10836491),14);
if(((steel>0)||(concrete>0))){this._diaryBox.addView$1(this.text$3(((("Put in: "+(((steel>0)?(Core.need$1($L.Math.round$1(steel))+" steel"):"")))+((((steel>0)&&(concrete>0))?" + ":"")))+(((concrete>0)?(Core.need$1($L.Math.round$1(concrete))+" concrete"):""))),12,(-7102284)));
}this.entry$5("Goods",MainActivity.signed$1(Books.net$2(a,"stock")),(-1643534),(-10836491),14);
this.entry$5("Gear",MainActivity.signed$1(Books.net$2(a,"gear")),(-1643534),(-10836491),14);
this.entry$5("Coins",MainActivity.signed$1(Books.net$2(a,"cash")),(-1643534),(-10836491),14);
this.line$3(this._diaryBox,4,4);
this.entry$5("Together, your profit",MainActivity.signed$1(profit),(-1643534),((profit>=0)?(-12723049):(-887189)),14);
this.note$3(this._diaryBox,"Steel and concrete put into a factory are an investment, not an expense. Gear and goods count at what you paid, and become a gain or a loss when you sell, scrap or wear them out. What your factories make and battles give counts as income when sold.",(-7102284));
}
renderCapital$6(p,a,start,end,less,now){let me=Scanner.player$1(p);
if(((me===null)||(me._grown[0]<=0))){this.note$3(this._diaryBox,"Your figures appear here once they are loaded.",(-7102284));
return;
}
let g=me._grown;
this._diaryBox.addView$2(this.label$3("What you own now",12,(-10836491)),this.below$1(10));
this.line$3(this._diaryBox,4,4);
this.entry$5("Factories",MainActivity.much$1(g[2]),(-1643534),(-1643534),14);
this.entry$5("Gear",MainActivity.much$1(g[4]),(-1643534),(-1643534),14);
this.entry$5("Coins",MainActivity.much$1(g[1]),(-1643534),(-1643534),14);
this.entry$5("Goods",MainActivity.much$1(g[3]),(-1643534),(-1643534),14);
this.line$3(this._diaryBox,4,4);
this.entry$5("Own capital",MainActivity.much$1(g[0]),(-1643534),(-12723049),16);
this.entry$5("Debts",MainActivity.much$1(0),(-7102284),(-7102284),14);
this._diaryBox.addView$2(this.label$3("Why it changed",12,(-10836491)),this.below$1(12));
this.line$3(this._diaryBox,4,4);
let h=Scanner.history$1(this);
let first=Books.readingAt$2(h,start);
let last=((end>=now)?null:Books.readingAt$2(h,end));
if(((first===null)||((end<now)&&(last===null)))){this.note$3(this._diaryBox,"The app has no reading of your wealth from the start of this time, so it cannot compare yet.",(-7102284));
}else {let from=first.optDouble$1(1);
let to=((last===null)?g[0]:last.optDouble$1(1));
let profit=(Books.income$1(a)-Books.expenses$1(a));
let rest=((to-from)-profit);
this.entry$5("Own capital at the start",MainActivity.much$1(from),(-1643534),(-1643534),14);
this.entry$5("Profit in the books",MainActivity.signed$1(profit),(-1643534),((profit>=0)?(-12723049):(-887189)),14);
this.entry$5("Not in the books",MainActivity.signed$1(rest),(-1643534),((rest>=0)?(-12723049):(-887189)),14);
this.line$3(this._diaryBox,4,4);
this.entry$5("Own capital at the end",MainActivity.much$1(to),(-1643534),(-12723049),14);
if(less){this.note$3(this._diaryBox,(("Compared since "+new $L.SimpleDateFormat().$c("d MMMM",Lang.locale$0()).format$1(new $L.Date().$c(start)))+", the first day with a reading of your wealth."),(-1001909));
}}
this.note$3(this._diaryBox,"The game has no loans, so all you own is your own capital. The game values it at today's prices. Not in the books: coins from missions, battles and level-ups, changes in prices, prizes and goods not sold on the day you got them, and wear on gear you still use.",(-7102284));
}
renderLedger$1(a){let h=this.across$0();
h.addView$2(this.label$3("Account",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("Debit",12,(-7102284)),h,74);
this.cell$3(this.label$3("Credit",12,(-7102284)),h,74);
this._diaryBox.addView$2(h,this.below$1(10));
let debit=0;
let credit=0;
for(let k of MainActivity._ACCOUNTS){let v=a.get$1(k[0]);
if((v===null)){continue;
}debit=(debit+v[0]);
credit=(credit+v[1]);
this.line$3(this._diaryBox,2,2);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(32));
r.addView$2(this.label$3(k[1],13,(-1643534)),MainActivity.share$1(1));
this.cell$3(this.number$3(((v[0]>0)?MainActivity.much$1(v[0]):"-"),13,((v[0]>0)?(-1643534):(-7102284))),r,74);
this.cell$3(this.number$3(((v[1]>0)?MainActivity.much$1(v[1]):"-"),13,((v[1]>0)?(-1643534):(-7102284))),r,74);
this._diaryBox.addView$1(r);
}
this.line$3(this._diaryBox,4,4);
let r=this.across$0();
r.addView$2(this.label$3("Total",14,(-1643534)),MainActivity.share$1(1));
this.cell$3(this.number$3(MainActivity.much$1(debit),13,(-12723049)),r,74);
this.cell$3(this.number$3(MainActivity.much$1(credit),13,(-12723049)),r,74);
this._diaryBox.addView$1(r);
this.note$3(this._diaryBox,"Debit is where value went, credit is where it came from. Every entry has both, so the totals are always equal. Buying steel is a debit to goods and a credit to coins. Upgrading a factory with it is a debit to factories and a credit to goods.",(-7102284));
}
static flowName$1(kind){return ($S.equals$1(kind,"gear")?"Gear":($S.equals$1(kind,"wage")?"Wages":($S.equals$1(kind,"donation")?"Donations":($S.equals$1(kind,"articleTip")?"Article tips":($S.equals$1(kind,"applicationFee")?"Application fees":($S.equals$1(kind,"other")?"Other":Core.goodName$1(kind)))))));
}
static signed$1(v){return ((((v>0)?"+":""))+MainActivity.much$1(v));
}
renderDiary$1(p){const self$1=this;this._diaryBox.removeAllViews$0();
if(!p.contains$1("apiKey")){this.note$3(this._diaryBox,"Coins in and out, day by day, from your own records. This needs an API key, which you can add in Settings.",(-7102284));
return;
}
let o=Scanner.json$2(Scanner.log$1(this),("diary:"+p.getString$2("userId","")));
if(o.has$1("bad")){this.note$3(this._diaryBox,o.optString$1("bad"),(-887189));
}if(!o.has$1("days")){if(!o.has$1("bad")){this.note$3(this._diaryBox,(Core._keyRefused?"The game refuses your API key. Add it again in Settings.":"Reading your money records"),(-1001909));
}return;
}
let pick=p.getInt$2("diaryDays",0);
let skip=((pick===1)?1:0);
let days=$L.Math.max$2(1,pick);
let noon=$L.Calendar.getInstance$0();
noon.set$2(11,12);
noon.set$2(12,0);
noon.set$2(13,0);
let view=p.getInt$2("booksView",0);
let from=o.optLong$1("from");
let start=((noon.getTimeInMillis$0()-((((skip+days)-1))*86400000))-(12*3600000));
start=(start-(start%60000));
if((view!==3)){let books=o.optJSONObject$1("books");
if((books===null)){this.note$3(this._diaryBox,"Reading your money records",(-1001909));
return;
}
let a=Books.sum$4(books,skip,days,noon.getTimeInMillis$0());
if((view===0)){this.renderProfit$1(a);
}else if((view===1)){let end=(start+(days*86400000));
let back=days;
while(((back>1)&&(Books.readingAt$2(Scanner.history$1(this),(end-(back*86400000)))===null))){back--;
}this.renderCapital$6(p,Books.sum$4(books,skip,back,noon.getTimeInMillis$0()),(end-(back*86400000)),end,(back<days),$L.System.currentTimeMillis$0());
}
else {this.renderLedger$1(a);
}if((view===0)){this.note$3(this._diaryBox,"The game does not say when you upgraded, so steel counts as put in when you bought it, up to what your factories hold.",(-7102284));
}this.readAgain$4(p,o,from,start);
return;
}
let rows=Core.flows$4(o,skip,days,noon.getTimeInMillis$0());
let in$=0;
let out=0;
for(let f of rows){in$=(in$+f._in);
out=(out+f._out);
}
let sum=this.across$0();
this.fact$4(sum,"In",MainActivity.much$1(in$),(-12723049));
this.fact$4(sum,"Out",MainActivity.much$1(out),(-887189));
this.fact$4(sum,"Left",MainActivity.signed$1((in$-out)),((in$>=out)?(-12723049):(-887189)));
this._diaryBox.addView$2(sum,this.below$1(8));
if(rows.isEmpty$0()){this.note$3(this._diaryBox,"No coins came in or went out in this time.",(-1643534));
}else {this.line$3(this._diaryBox,8,6);
let h=this.across$0();
h.addView$2(this.label$3("From",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("In",12,(-7102284)),h,72);
this.cell$3(this.label$3("Out",12,(-7102284)),h,72);
this.cell$3(this.label$3("Left",12,(-7102284)),h,78);
this._diaryBox.addView$1(h);
}
for(let f of rows){this.line$3(this._diaryBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(40));
r.addView$2(this.label$3(MainActivity.flowName$1(f._kind),14,(-1643534)),MainActivity.share$1(1));
this.cell$3(this.number$3(((f._in>0)?MainActivity.much$1(f._in):"-"),13,((f._in>0)?(-1643534):(-7102284))),r,72);
this.cell$3(this.number$3(((f._out>0)?MainActivity.much$1(f._out):"-"),13,((f._out>0)?(-1643534):(-7102284))),r,72);
this.cell$3(this.number$3(MainActivity.signed$1(f.net$0()),13,((f.net$0()>=0)?(-12723049):(-887189))),r,78);
this._diaryBox.addView$1(r);
if($S.matches$1(f._kind,"wage|donation|articleTip|applicationFee|other")){continue;
}let key=("diary "+f._kind);
let more=this.column$0();
if((f._sold>0)){more.addView$1(this.text$3((((("Sold "+Core.need$1($L.Math.round$1(f._sold)))+", on average for ")+MainActivity.close$1((f._in/f._sold)))+" each"),12,(-7102284)));
}if((f._bought>0)){more.addView$1(this.text$3((((("Bought "+Core.need$1($L.Math.round$1(f._bought)))+", on average for ")+MainActivity.close$1((f._out/f._bought)))+" each"),12,(-7102284)));
}more.setVisibility$1((this._opened.contains$1(key)?0:8));
this._diaryBox.addView$1(more);
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(x){let show=self$1._opened.add$1(key);
if(!show){self$1._opened.remove$1(key);
}more.setVisibility$1((show?0:8));
}
})().$c());
}
if((o.optInt$1("odd")>0)){this.note$3(this._diaryBox,(o.optInt$1("odd")+(((o.optInt$1("odd")===1)?" record could not be read and is left out.":" records could not be read and are left out."))),(-1001909));
}this.note$3(this._diaryBox,"Only coins that moved, whatever they were for. Tap a good to see how many you sold and bought, and the average price. Coins from missions, battles and level-ups are not in these records.",(-7102284));
this.readAgain$4(p,o,from,start);
}
readAgain$4(p,o,from,start){const self$1=this;if((from>start)){this.note$3(this._diaryBox,(("The app has your records only since "+new $L.SimpleDateFormat().$c("d MMMM",Lang.locale$0()).format$1(new $L.Date().$c(from)))+", so earlier coins are missing here."),(-1001909));
}this.note$3(this._diaryBox,(("Read at "+Scanner.time$1(o.optLong$1("at")))+"."),(-7102284));
this._diaryBox.addView$2(this.button$2("Read my money records again",new (class extends $L.Object {
onClick$1(v){p.edit$0().putBoolean$2("moneyWanted",true).apply$0();
self$1.reread$1(false);
}
})().$c()),this.below$1(8));
}
buildPriceAlerts$1(p){const self$1=this;let box=this.panel$3(this._pages[6],"Price alerts",(-887189));
this._priceList=this.column$0();
box.addView$1(this._priceList);
let codes=this.goodCodes$1(p);
let names=$J.arr([codes.size$0()],null);
let at=0;
for(let i=0;(i<names.length);i++){names[i]=Core.goodName$1(codes.get$1(i));
if($S.equals$1(codes.get$1(i),"steel")){at=i;
}}
let good=new $L.Spinner().$c(this);
let a=new $L.ArrayAdapter().$c(this,17367048,names);
a.setDropDownViewResource$1(17367049);
good.setAdapter$1(a);
good.setSelection$1(at);
good.setMinimumHeight$1(this.dp$1(48));
good.setContentDescription$1(Lang.tr$1("Good to watch"));
box.addView$2(good,this.below$1(8));
this.choose$8(box,null,["Goes above","Goes below"],[1,0],"alertUp",1,[(-12723049),(-887189)],null);
let r=this.across$0();
this._alertPrice=new $L.EditText().$c(this);
this._alertPrice.setInputType$1((2|8192));
this.style$3(this._alertPrice,"Price","Price to be told at");
r.addView$2(this._alertPrice,MainActivity.share$1(1));
let right=MainActivity.share$1(1);
right.leftMargin=this.dp$1(8);
r.addView$2(this.button$2("Add alert",new (class extends $L.Object {
onClick$1(v){let d;
try{d=$L.Double.parseDouble$1($S.replace$2($S.trim$0(self$1._alertPrice.getText$0().toString$0()),String.fromCharCode(44),String.fromCharCode(46)));
}
catch($e88){$e88=$J.ex($e88);if($e88 instanceof $L.NumberFormatException){let e=$e88;{d=0;
}
}else throw $e88;}
if(!((d>0))){self$1.say$1("Type a price first");
return;
}
{try{p.edit$0().putString$2("priceAlerts",Scanner.list$2(p,"priceAlerts").put$1(new $L.JSONObject().$c().put$2("i",codes.get$1(good.getSelectedItemPosition$0())).put$2("up",(p.getInt$2("alertUp",1)===1)).put$2("v",d)).toString$0()).apply$0();
}
catch($e89){$e89=$J.ex($e89);if($e89 instanceof $L.JSONException){let ignored=$e89;{}
}else throw $e89;}
}
self$1._alertPrice.setText$1("");
Scanner.start$1(self$1);
self$1.render$0();
}
})().$c()),right);
box.addView$2(r,this.below$1(8));
}
renderPriceAlerts$1(p){const self$1=this;this._priceList.removeAllViews$0();
let a=Scanner.list$2(p,"priceAlerts");
if((a.length$0()===0)){this.note$3(this._priceList,"Pick a good and a price, and the app tells you when the market gets there.",(-7102284));
}for(let i=0;(i<a.length$0());i++){let it=a.optJSONObject$1(i).optString$1("i");
let v=a.optJSONObject$1(i).optDouble$1("v");
let up=a.optJSONObject$1(i).optBoolean$1("up");
let r=this.across$0();
let name$=this.column$0();
name$.addView$1(this.label$3(((Core.goodName$1(it)+((up?" above ":" below ")))+Scanner.number$1(v)),14,(up?(-12723049):(-887189))));
name$.addView$1(this.text$3((("Now "+MainActivity.coins$1(Scanner.price$2(p,it)))+((a.optJSONObject$1(i).optBoolean$2("armed",true)?"":". Told you, waiting for it to move back"))),12,(-7102284)));
r.addView$2(name$,MainActivity.share$1(1));
r.addView$2(this.button$2("Remove",new (class extends $L.Object {
onClick$1(x){{let now=Scanner.list$2(p,"priceAlerts");
let left=new $L.JSONArray().$c();
let gone=false;
for(let j=0;(j<now.length$0());j++){let o=now.optJSONObject$1(j);
if((((!gone&&$S.equals$1(o.optString$1("i"),it))&&(o.optDouble$1("v")===v))&&(o.optBoolean$1("up")===up))){gone=true;
}else {left.put$1(o);
}}
p.edit$0().putString$2("priceAlerts",left.toString$0()).apply$0();
}
self$1.render$0();
}
})().$c()),new $L.LinearLayout$LayoutParams().$c((-2),(-2)));
this._priceList.addView$2(r,this.below$1(6));
}
}
renderGrowth$1(p){this._tiles.removeAllViews$0();
let me=Scanner.player$1(p);
let h=Scanner.history$1(this);
let now=$L.System.currentTimeMillis$0();
let box=this.panel$3(this._tiles,((me===null)?"Player":((me._name+", level ")+me._level)),(-12723049));
if(((me===null)||(me._grown[0]<=0))){this.note$3(box,"Your figures appear here once they are loaded.",(-7102284));
}
else {let g=me._grown;
let cells=[["Net worth",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[0]]),MainActivity.delta$3(h,0,now)],["Money",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[1]]),MainActivity.delta$3(h,1,now)],["Damage",Chart.number$1(g[5]),MainActivity.delta$3(h,5,now)],["XP",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[6]]),MainActivity.delta$3(h,6,now)],["Factories",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[2]]),MainActivity.delta$3(h,2,now)],["Goods and gear",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[(g[3]+g[4])]),null],["Works",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[7]]),MainActivity.delta$3(h,7,now)],["Cases opened",$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[8]]),MainActivity.delta$3(h,8,now)]];
for(let i=0;(i<cells.length);i=(i+2)){let r=new $L.LinearLayout().$c(this);
for(let j=i;(j<(i+2));j++){let t=this.column$0();
t.setBackground$1(this.box$3((-15591132),(-14800842),0));
t.setPadding$4(this.dp$1(10),this.dp$1(6),this.dp$1(10),this.dp$1(6));
t.addView$1(this.label$3(cells[j][0],12,(-7102284)));
t.addView$1(this.number$3(cells[j][1],18,(-1643534)));
let s=((cells[j][2]===null)?"":cells[j][2]);
t.addView$1(this.text$3(s,12,($S.startsWith$1(s,"+")?(-12723049):($S.startsWith$1(s,"-")?(-887189):(-7102284)))));
let lp=new $L.LinearLayout$LayoutParams().$c(0,(-1),1);
if((j>i)){lp.leftMargin=this.dp$1(6);
}r.addView$2(t,lp);
}
box.addView$2(r,this.below$1(6));
}
let ranks="";
for(let k of [9,10,11]){if((g[k]>0)){ranks+=((((($S.isEmpty$0(ranks)?"":"   "))+Core._GROWN[k])+" ")+$L.String.format$3($L.Locale.ENGLISH,"%,.0f",[g[k]]));
}}if(!$S.isEmpty$0(ranks)){this.note$3(box,ranks,(-1643534));
}let days=((me._created>0)?(((now-me._created))/86400000):0);
if((days>=1)){this.note$3(box,((((((((("Since you joined "+$J.toInt(days))+(((days<2)?" day":" days")))+" ago, on average ")+Chart.number$1((g[0]/days)))+" coins of worth, ")+Chart.number$1((g[5]/days)))+" damage and ")+Chart.number$1((g[6]/days)))+" XP a day."),(-7102284));
}let bars=this.panel$3(this._tiles,"Bars",(-10836491));
let colors=[(-12723049),(-10836491),(-1001909)];
for(let i=0;(i<Core._BARS.length);i++){if((me._bars[i]===null)){continue;
}let v=me.barAt$2(i,now);
let most=me._bars[i][1];
let full=(v>=(most-1.0E-6));
let r=this.across$0();
r.addView$2(this.label$3(Core._BARS[i][1],13,(-1643534)),new $L.LinearLayout$LayoutParams().$c(this.dp$1(64),(-2)));
for(let c=0;(c<10);c++){let seg=new $L.View().$c(this);
seg.setBackgroundColor$1(((((v/most)*10)>=(c+0.5))?colors[i]:(-14800842)));
let lp=new $L.LinearLayout$LayoutParams().$c(0,this.dp$1(10),1);
lp.rightMargin=this.dp$1(2);
r.addView$2(seg,lp);
}
this.cell$3(this.number$3(((Core.exact$1(v)+"/")+Core.most$1(most)),13,(-1643534)),r,88);
bars.addView$2(r,this.below$1(8));
bars.addView$1(this.text$3((full?(("Full, losing "+Core.exact$1(me._bars[i][2]))+" an hour"):("Full "+MainActivity.when$2(me.fullAt$1(i),now))),12,(full?(-887189):(-7102284))));
}
}
this.renderGraph$3(p,h,now);
}
static delta$3(h,figure,now){let v=Core.change$4(h,figure,(now-86400000),now);
if($L.Double.isNaN$1(v)){return "";
}let from=$L.Math.max$2((now-86400000),h.optJSONArray$1(0).optLong$1(0));
let to=h.optJSONArray$1((h.length$0()-1)).optLong$1(0);
let min=$L.Math.max$2(1,$J.div(((to-from)),60000));
let over=((min<60)?(min+" min"):($L.Math.round$1((min/60))+" h"));
return ((((((v>0.04)?"+":""))+((($L.Math.abs$1(v)<0.05)?"No change":Chart.number$1(v))))+" in ")+over);
}
static borders$3(days,first,now){if((days===1)){let edges=$J.arr([13],0);
for(let i=0;(i<=12);i++){edges[i]=(now-(Math.imul(((12-i)),2)*3600000));
}return edges;
}
let c=$L.Calendar.getInstance$0();
c.setTimeInMillis$1(now);
if((days!==(-1))){c.set$2(11,0);
}c.set$2(12,0);
c.set$2(13,0);
c.set$2(14,0);
let step=1;
let n=((days===(-1))?(c.get$1(11)+1):days);
if((days===0)){n=(($L.Math.max$2(7,($J.div(((now-first)),86400000)+2)))|0);
if((n>60)){step=7;
n=$L.Math.min$2(104,($J.div(n,7)+1));
}
}
let edges=$J.arr([(n+1)],0);
edges[n]=now;
for(let i=(n-1);(i>=0);i--){edges[i]=c.getTimeInMillis$0();
if((days===(-1))){c.add$2(11,(-1));
}else {c.add$2(5,(-step));
}}
return edges;
}
renderGraph$3(p,h,now){let which=p.getInt$2("graph",0);
let days=p.getInt$2("graphDays",7);
let figure=MainActivity._GRAPH_OF[which];
let first=((h.length$0()===0)?now:h.optJSONArray$1(0).optLong$1(0));
let total=((which!==1)&&(p.getInt$2("graphLine",0)===1));
let line=((which===1)||total);
this._graphStyle.setVisibility$1(((which===1)?8:0));
if((h.length$0()<2)){this._chart.setVisibility$1(8);
this._graphNote.setText$1("The graph starts with your first reading today and fills in from here, because the game does not give past figures. It needs a second reading to draw anything.");
return;
}
this._chart.setVisibility$1(0);
let edges;
let format;
if((which===1)){edges=[((days===0)?first:(now-(days*86400000)))];
format="d MMM";
}
else {edges=MainActivity.borders$3(days,first,now);
format=((days===1)?"HH:mm":"d MMM");
}
if(line){let end=$L.Math.min$2(now,h.optJSONArray$1((h.length$0()-1)).optLong$1(0));
let from=$L.Math.min$2(end,$L.Math.max$2(first,edges[0]));
edges=$J.arr([61],0);
for(let i=0;(i<=60);i++){edges[i]=(from+$J.div((((end-from))*i),60));
}format=(((end-from)<(2*86400000))?"EEE HH:mm":(((end-from)<(9*86400000))?"d MMM HH:mm":"d MMM"));
}
let f=new $L.SimpleDateFormat().$c(format,Lang.locale$0());
let n=(line?edges.length:(edges.length-1));
let v=$J.arr([n],0);
let l=$J.arr([n],null);
for(let i=0;(i<n);i++){v[i]=(line?(Core.figureAt$3(h,figure,edges[i])-((total?Core.figureAt$3(h,figure,edges[0]):0))):Core.change$4(h,figure,edges[i],edges[(i+1)]));
l[i]=f.format$1(new $L.Date().$c(edges[i]));
}
this._chart.show$4(v,l,!line,MainActivity._GRAPH_COLOR[which]);
let from=$L.Math.max$2(first,edges[0]);
let to=$L.Math.min$2(now,h.optJSONArray$1((h.length$0()-1)).optLong$1(0));
let all=Core.change$4(h,figure,from,to);
let span=(((to-from))/86400000);
let unit=[" coins"," coins"," damage"," XP"," works"][which];
let s=($L.Double.isNaN$1(all)?"No readings in this range yet.":((((((((all>0)?"+":""))+Chart.number$1(all))+unit)+" in this range")+(((span>=1)?((", about "+Chart.number$1((all/span)))+" a day"):"")))+"."));
if((which<=1)){s+=" Net worth counts money, factories, goods and gear, so spending on food or ammo and price changes move it too.";
}if(total){s+=" The line adds everything up from the start of the range.";
}this._graphNote.setText$1((s+" Tap the graph to read a value."));
this._chart.setContentDescription$1(Lang.tr$1(((["Income","Net worth","Damage","XP","Works"][which]+" graph. ")+s)));
}
static coins$1(v){return $L.String.format$3($L.Locale.ENGLISH,((v<1)?"%.4f":((v<10)?"%.3f":"%.2f")),[v]);
}
static allGoods$1(p){try{return Core.goods$2(new $L.JSONObject().$c(p.getString$2("recipes","{}")),new $L.JSONObject().$c(p.getString$2("goods","{}")));
}
catch($e90){$e90=$J.ex($e90);if($e90 instanceof $L.JSONException){let e=$e90;{return new $L.ArrayList().$c();
}
}else throw $e90;}
}
decimal$4(p,key,start,about){const self$1=this;let e=this.field$5(0,"0",about,6,null);
e.setInputType$1((2|8192));
let v=p.getFloat$2(key,start);
e.setText$1(((v===$L.Math.round$1(v))?$L.String.valueOf$1($L.Math.round$1(v)):$L.String.valueOf$1($J.d(v))));
e.addTextChangedListener$1(new (class extends $L.Object {
beforeTextChanged$4(s,a,b,c){}
onTextChanged$4(s,a,b,c){}
afterTextChanged$1(s){let v=0;
try{v=$L.Float.parseFloat$1($S.replace$2($S.trim$0(s.toString$0()),String.fromCharCode(44),String.fromCharCode(46)));
}
catch($e91){$e91=$J.ex($e91);if($e91 instanceof $L.NumberFormatException){let ignored=$e91;{}
}else throw $e91;}
p.edit$0().putFloat$2(key,v).apply$0();
if((self$1._current===7)){self$1.renderTrainer$1(p);
}}
})().$c());
return e;
}
four$5(box,p,names,keys,start){let r=new $L.LinearLayout().$c(this);
for(let i=0;(i<names.length);i++){let lp=MainActivity.share$1(1);
if((i>0)){lp.leftMargin=this.dp$1(6);
}r.addView$2(this.named$2(names[i],this.decimal$4(p,keys[i],start[i],names[i])),lp);
}
box.addView$2(r,this.below$1(8));
}
staff$1(p){return Scanner.list$2(Scanner.log$1(this),("staff:"+p.getString$2("userId","")));
}
keep$2(p,a){Scanner.log$1(this).edit$0().putString$2(("staff:"+p.getString$2("userId","")),a.toString$0()).apply$0();
this.render$0();
}
renderStaff$1(p){const self$1=this;this._staffBox.removeAllViews$0();
let a=this.staff$1(p);
let mine=Scanner.list$2(p,"factories");
let by=new $L.HashMap().$c();
for(let g of MainActivity.allGoods$1(p)){by.put$2(g._code,g);
}let where=new $L.HashMap().$c();
let count=new $L.HashMap().$c();
for(let i=0;(i<mine.length$0());i++){where.put$2(mine.optJSONObject$1(i).optString$1("name"),i);
}for(let i=0;(i<a.length$0());i++){let f=a.optJSONObject$1(i).optString$1("f");
count.put$2(f,(((count.containsKey$1(f)?count.get$1(f):0))+1));
}
let me=Scanner.player$1(p);
let market=MainActivity.market$1$Collection(by.values$0());
let rows=new $L.ArrayList().$c();
let sum=0;
let left=0;
let lost=0;
let men=$J.arr([a.length$0()],null);
for(let i=0;(i<men.length);i++){let e=a.optJSONObject$1(i);
let at=where.get$1(e.optString$1("f"));
let f=((at===null)?null:Core$Factory.parse$2(mine.optJSONObject$1(at),0));
if(((f!==null)&&by.containsKey$1(f._item))){men[i]=MainActivity.fit$3(Trainer.man$4(e,f,by.get$1(f._item),(count.get$1(e.optString$1("f"))-1)),me,market);
}}
MainActivity.meet$2(men,a);
for(let i=0;(i<a.length$0());i++){let e=a.optJSONObject$1(i);
let at=where.get$1(e.optString$1("f"));
let f=((at===null)?null:Core$Factory.parse$2(mine.optJSONObject$1(at),0));
let g=((f===null)?null:by.get$1(f._item));
if((g===null)){rows.add$1([e,NaN,0,e.optInt$1("s"),i]);
left=(left+e.optInt$1("s"));
lost++;
continue;
}
let m=men[i];
let one=((m._left>0)?Trainer.session$2(m,0):0);
sum=(sum+m.profit$0());
left=(left+m._left);
rows.add$1([e,m.profit$0(),one,m._left,i]);
}
$L.Collections.sort$2(rows,new (class extends $L.Object {
compare$2(x,y){return $L.Double.compare$2(y[2],x[2]);
}
})().$c());
if((a.length$0()===0)){this.note$3(this._staffBox,"Paste your employees here to see what each earns and who to train first. You can also fill in the Trainer below and tap Save as employee.",(-7102284));
return;
}
let top$=this.across$0();
this.fact$4(top$,"Employees",$L.String.valueOf$1(a.length$0()),(-1643534));
this.fact$4(top$,"Profit a day",MainActivity.two$1(sum),((sum>=0)?(-12723049):(-887189)));
this.fact$4(top$,"Sessions left",$L.String.valueOf$1(left),(-1001909));
this._staffBox.addView$2(top$,this.below$1(6));
for(let x of rows){let e=x[0];
this.line$3(this._staffBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let l=this.column$0();
l.addView$1(this.label$3(e.optString$1("n"),14,($S.equals$1(e.optString$1("n"),p.getString$2("trWho",""))?(-1001909):(-1643534))));
let known=!$L.Double.isNaN$1(x[1]);
l.addView$1(this.text$3((e.optString$1("f")+((known?((", "+MainActivity.two$1(x[1]))+" a day"):""))),12,(-7102284)));
r.addView$2(l,MainActivity.share$1(1));
this.two$5(r,((x[3]===0)?"Trained":(known?MainActivity.plus$1(x[2]):"?")),((x[3]===0)?"":(("a session, "+$J.str(x[3]))+" left")),116,((x[3]===0)?(-7102284):(-12723049)));
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){self$1.load$3(p,e,where);
}
})().$c());
this._staffBox.addView$1(r);
}
if((lost>0)){this.note$3(this._staffBox,((lost+(((lost===1)?" employee works":" employees work")))+" in a factory the app does not know, or its prices are still loading."),(-1001909));
}this.note$3(this._staffBox,"Those who gain most from a session come first. Tap one to open them in the Trainer. The app cannot read employees from the game, so paste them again after a training.",(-7102284));
}
static market$1$Collection(goods){let raw=new $L.ArrayList().$c();
for(let g of goods){if((g._raw&&(g.perWork$0()>0))){raw.add$1(g.perWork$0());
}}$L.Collections.sort$1(raw);
return (raw.isEmpty$0()?0:raw.get$1($J.div(raw.size$0(),2)));
}
static fit$3(m,me,market){m._market=market;
m._manage=((me===null)?0:me._manage);
return m;
}
static meet$2(men,a){for(let i=0;(i<men.length);i++){if((men[i]===null)){continue;
}let crew=new $L.ArrayList().$c();
for(let j=0;(j<men.length);j++){if((((j!==i)&&(men[j]!==null))&&$S.equals$1(a.optJSONObject$1(j).optString$1("f"),a.optJSONObject$1(i).optString$1("f")))){crew.add$1(men[j]);
}}men[i]._crew=crew;
}
}
static company$1(me){return Math.imul(2,(((me===null)?1:me._boss)));
}
renderKeep$1(p){const self$1=this;this._keepBox.removeAllViews$0();
let a=this.staff$1(p);
let mine=Scanner.list$2(p,"factories");
let by=new $L.HashMap().$c();
for(let g of MainActivity.allGoods$1(p)){by.put$2(g._code,g);
}let me=Scanner.player$1(p);
if(((((a.length$0()===0)||(mine.length$0()===0))||by.isEmpty$0())||(me===null))){this.note$3(this._keepBox,((a.length$0()===0)?"Paste your employees first.":"This needs your factories and prices, which are still loading."),(-7102284));
return;
}
let where=new $L.HashMap().$c();
let count=new $L.HashMap().$c();
for(let i=0;(i<mine.length$0());i++){where.put$2(mine.optJSONObject$1(i).optString$1("name"),i);
}for(let i=0;(i<a.length$0());i++){let f=a.optJSONObject$1(i).optString$1("f");
count.put$2(f,(((count.containsKey$1(f)?count.get$1(f):0))+1));
}
let market=MainActivity.market$1$Collection(by.values$0());
let best=0;
for(let i=0;(i<mine.length$0());i++){let g=by.get$1(mine.optJSONObject$1(i).optString$1("itemCode"));
if((g!==null)){best=$L.Math.max$2(best,g.perWork$0());
}}
let energy=((me._work*best)/10);
let rows=new $L.ArrayList().$c();
if((MainActivity._RECRUITS.size$0()>60)){MainActivity._RECRUITS.clear$0();
}let men=$J.arr([a.length$0()],null);
for(let i=0;(i<men.length);i++){let e=a.optJSONObject$1(i);
let at=where.get$1(e.optString$1("f"));
let f=((at===null)?null:Core$Factory.parse$2(mine.optJSONObject$1(at),0));
if(((f!==null)&&by.containsKey$1(f._item))){men[i]=MainActivity.fit$3(Trainer.man$4(e,f,by.get$1(f._item),(count.get$1(e.optString$1("f"))-1)),me,market);
}}
MainActivity.meet$2(men,a);
for(let i=0;(i<a.length$0());i++){let e=a.optJSONObject$1(i);
if((men[i]===null)){continue;
}let f=Core$Factory.parse$2(mine.optJSONObject$1(where.get$1(e.optString$1("f"))),0);
let g=by.get$1(f._item);
let crew=new $L.ArrayList().$c();
let cheer=0;
let extra=0;
let comic=false;
for(let j=0;(j<men.length);j++){if((((j!==i)&&(men[j]!==null))&&$S.equals$1(a.optJSONObject$1(j).optString$1("f"),e.optString$1("f")))){crew.add$1(men[j]);
if(men[j]._has.contains$1("Foreman")){cheer=(cheer+9);
}if(men[j]._has.contains$1("Bully")){cheer=(cheer-10);
}if(men[j]._has.contains$1("Mentor")){extra=(extra+2);
}comic=!!(comic|men[j]._has.contains$1("Comic"));
}
}if(comic){cheer=(cheer+10);
}let beside=(count.get$1(e.optString$1("f"))-1);
let m=men[i];
let shape=MainActivity.fit$3(new Trainer$Man().$c$0(),me,market);
shape._price=g.perWork$0();
shape._raw=g._raw;
shape._engine=f._engine;
shape._storage=f._storage;
shape._coworkers=beside;
let key=((((((((((((((((((((((((f._item+"/")+$L.Math.round$1((shape._price*2000)))+"/")+$L.Math.round$1((market*2000)))+"/")+me._manage)+"/")+$L.Math.round$1((energy*50)))+"/")+beside)+"/")+f._engine)+"/")+f._storage)+"/")+e.optInt$1("g"))+"/")+$J.d(cheer))+"/")+$J.d(extra))+"/")+$J.d(e.optDouble$2("k",0)))+"/")+me._boss);
let hands=MainActivity._RECRUITS.get$1(key);
if((hands===null)){hands=Trainer.recruits$7(shape,(MainActivity.company$1(me)+e.optDouble$2("k",0)),e.optInt$1("g"),cheer,extra,energy,200);
MainActivity._RECRUITS.put$2(key,hands);
}
let others=Trainer.others$2(m,crew);
let now=(Trainer.future$2(m,energy)+others);
let sum=0;
let better=0;
for(let v of hands){sum=(sum+v);
if((v>now)){better++;
}}
rows.add$1([e.optString$1("n"),e.optString$1("f"),now,(sum/hands.length),(better/hands.length),others,m,e]);
}
$L.Collections.sort$2(rows,new (class extends $L.Object {
compare$2(x,y){let k=$L.Double.compare$2(y[4],x[4]);
return ((k!==0)?k:$L.Double.compare$2((x[2]-x[3]),(y[2]-y[3])));
}
})().$c());
let out=0;
let low=0;
for(let x of rows){if((x[4]>=0.9)){out++;
}else if((x[4]>0.5)){low++;
}}
let top$=this.across$0();
this.fact$4(top$,"Replace",$L.String.valueOf$1(out),((out>0)?(-887189):(-12723049)));
this.fact$4(top$,"Below average",$L.String.valueOf$1(low),((low>0)?(-1001909):(-12723049)));
this.fact$4(top$,"Keep",$L.String.valueOf$1(((rows.size$0()-out)-low)),(-12723049));
this._keepBox.addView$2(top$,this.below$1(6));
for(let x of rows){this.line$3(this._keepBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let l=this.column$0();
l.addView$1(this.label$3(x[0],14,(-1643534)));
l.addView$1(this.text$3((((($J.str(x[1])+". Brings ")+MainActivity.two$1(x[2]))+" a day from now on, a recruit ")+MainActivity.two$1(x[3])),12,(-7102284)));
let m=x[6];
let e=x[7];
if(($L.Math.abs$1(x[5])>=0.005)){l.addView$1(this.text$3((("Of that, "+MainActivity.plus$1(x[5]))+" through coworkers"),12,((x[5]>0)?(-12723049):(-887189))));
}let more=Trainer.unpriced$1(m);
if(!more.isEmpty$0()){let names=new $L.StringBuilder().$c();
for(let t of more){names.append$1(((names.length$0()===0)?"":", ")).append$1(Lang.tr$1(t));
}l.addView$1(this.text$3(("Not in the figure: "+$J.str(names)),12,(-10836491)));
}
if((m._has.contains$1("Diamond in the Rough")&&(m._gem===0))){l.addView$1(this.text$3("Tap, and set in the Trainer which stat Diamond in the Rough gives",12,(-1001909)));
}r.addView$2(l,MainActivity.share$1(1));
let places=where;
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){self$1.load$3(p,e,places);
}
})().$c());
let s=x[4];
this.two$5(r,((s>=0.9)?"Replace":((s>0.5)?"Below average":"Keep")),($L.Math.round$1((s*100))+"% of hands better"),124,((s>=0.9)?(-887189):((s>0.5)?(-1001909):(-12723049))));
this._keepBox.addView$1(r);
}
this.note$3(this._keepBox,"Replace: at least 9 in 10 hands of three hold somebody who brings more over a whole career. Below average: more than half do, so replace only for a candidate you really like.",(-7102284));
this.note$3(this._keepBox,"Counted for both: every training session left, the energy it costs at what your own work earns, traits that change with age or days here, what coworkers gain or lose, and the 20% for one good that grows over 20 days. A recruit takes over the same tool. Recruits are dealt as the game does with your Management, and hiring is counted like one session.",(-7102284));
this.note$3(this._keepBox,"Firing is for good. Hiring is free, and a new hand of three costs 10 energy. Not counted: coworkers are unhappy for a while after somebody is fired. Estimates, so look at the candidates before you let anyone go.",(-7102284));
}
load$3(p,e,where){const self$1=this;let d=p.edit$0().putString$2("trWho",e.optString$1("n"));
let k=[["trProd","p"],["trBonus","b"],["trPay","w"],["trHappy","h"],["trLuck","l"],["trAge","a"],["trLeft","s"],["trFree","x"]];
d.putFloat$2("trAge",Trainer.age$2(e,$L.System.currentTimeMillis$0()));
for(let s of k){if($S.equals$1(s[1],"a")){continue;
}else if(e.has$1(s[1])){d.putFloat$2(s[0],e.optDouble$1(s[1]));
}else if($S.equals$1(s[0],"trFree")){d.putFloat$2(s[0],0);
}}d.putFloat$2("trDays",Trainer.hereNow$2(e,$L.System.currentTimeMillis$0()));
d.putFloat$2("trSpec",(e.has$1("q")?Trainer.specNow$2(e,$L.System.currentTimeMillis$0()):0));
if(e.has$1("q")){d.putFloat$2("trBonus",((e.optDouble$1("b")+Trainer.specNow$2(e,$L.System.currentTimeMillis$0()))-e.optInt$1("q")));
}let with$=(-1);
let a=this.staff$1(p);
for(let i=0;(i<a.length$0());i++){if($S.equals$1(a.optJSONObject$1(i).optString$1("f"),e.optString$1("f"))){with$++;
}}d.putFloat$2("trWith",$L.Math.max$2(0,with$));
if(where.containsKey$1(e.optString$1("f"))){d.putInt$2("trFactory",where.get$1(e.optString$1("f")));
}d.apply$0();
this._picked.clear$0();
this.draw$0();
this.tab$1(7);
this.render$0();
this._scroll.post$1(new (class extends $L.Object {
run$0(){self$1._scroll.smoothScrollTo$2(0,self$1._trainPanel.getTop$0());
}
})().$c());
}
saveEmployee$1(p){const self$1=this;let in$=new $L.EditText().$c(this);
in$.setSingleLine$0();
in$.setInputType$1((1|524288));
in$.setText$1(p.getString$2("trWho",""));
in$.setHint$1(Lang.tr$1("Their name"));
in$.setSelection$1(in$.length$0());
let box=new $L.FrameLayout().$c(this);
box.setPadding$4(this.dp$1(20),this.dp$1(8),this.dp$1(20),0);
box.addView$1(in$);
new MainActivity$Ask().$c$1(this).setTitle$1("Save as employee").setMessage$1("An employee with the same name is replaced.").setView$1(box).setNegativeButton$2("Cancel",null).setPositiveButton$2("Save",new (class extends $L.Object {
onClick$2(d,w){let n=$S.trim$0(in$.getText$0().toString$0());
let mine=Scanner.list$2(p,"factories");
let a=self$1.staff$1(p);
let out=new $L.JSONArray().$c();
if(($S.isEmpty$0(n)||(mine.length$0()===0))){self$1.say$1("Type their name first");
return;
}
try{let e=new $L.JSONObject().$c().put$2("n",n).put$2("f",mine.optJSONObject$1($L.Math.min$2(p.getInt$2("trFactory",0),(mine.length$0()-1))).optString$1("name"));
let k=[["trProd","p"],["trBonus","b"],["trPay","w"],["trHappy","h"],["trLuck","l"],["trAge","a"],["trLeft","s"],["trFree","x"]];
let usual=[4,0,1,50,1,30,4,0];
for(let i=0;(i<k.length);i++){e.put$2(k[i][1],($L.Math.round$1((p.getFloat$2(k[i][0],usual[i])*1000))/1000));
}e.put$2("u",$L.System.currentTimeMillis$0()).put$2("c",$L.Math.round$1(p.getFloat$2("trDays",0)));
for(let i=0;(i<a.length$0());i++){if(((($S.equals$1(a.getJSONObject$1(i).optString$1("n"),n)||$S.equals$1(a.getJSONObject$1(i).optString$1("n"),p.getString$2("trWho",""))))&&a.getJSONObject$1(i).has$1("m"))){let most=a.getJSONObject$1(i).optInt$1("m");
e.put$2("m",most).put$2("o",$L.Math.max$2(0,(most-e.optInt$1("s"))));
if(a.getJSONObject$1(i).has$1("j")){e.put$2("j",a.getJSONObject$1(i).optInt$1("j"));
}if(a.getJSONObject$1(i).has$1("g")){e.put$2("g",a.getJSONObject$1(i).optInt$1("g"));
}for(let c of ["y","z"]){if(a.getJSONObject$1(i).has$1(c)){e.put$2(c,a.getJSONObject$1(i).optInt$1(c));
}}}
}let spec=$L.Math.round$1(p.getFloat$2("trSpec",0));
e.put$2("q",spec);
let has=new $L.HashSet().$c();
let beside=0;
for(let i=0;(i<a.length$0());i++){let o=a.getJSONObject$1(i);
if((!$S.equals$1(o.optString$1("n"),n)&&!$S.equals$1(o.optString$1("n"),p.getString$2("trWho","")))){if($S.equals$1(o.optString$1("f"),e.optString$1("f"))){beside++;
}continue;
}
let t=o.optJSONArray$1("t");
for(let q=0;((t!==null)&&(q<t.length$0()));q++){has.add$1(t.optString$1(q));
}}
let place=Trainer.place$7(e.getDouble$1("b"),e.getDouble$1("h"),e.optInt$1("g"),has,beside,MainActivity.company$1(Scanner.player$1(p)),spec);
if(((spec>0)&&($L.Math.abs$1(place)<40))){e.put$2("k",place);
for(let i=0;(i<a.length$0());i++){if($S.equals$1(a.getJSONObject$1(i).optString$1("f"),e.optString$1("f"))){a.getJSONObject$1(i).put$2("k",place);
}}}
let there=false;
for(let i=0;(i<a.length$0());i++){if(($S.equals$1(a.getJSONObject$1(i).optString$1("n"),n)||($S.startsWith$1(a.getJSONObject$1(i).optString$1("n"),"New at ")&&$S.equals$1(a.getJSONObject$1(i).optString$1("n"),p.getString$2("trWho",""))))){out.put$1(Trainer.clean$1(e.put$2("t",a.getJSONObject$1(i).optJSONArray$1("t"))));
there=true;
}
else {out.put$1(a.get$1(i));
}}if(!there){out.put$1(Trainer.clean$1(e));
}p.edit$0().putString$2("trWho",n).apply$0();
self$1.keep$2(p,out);
}
catch($e92){$e92=$J.ex($e92);if($e92 instanceof $L.JSONException){let e=$e92;{self$1.say$1("Could not save that");
}
}else throw $e92;}
}
})().$c()).show$0();
}
pasteStaff$0(){let board=this.getSystemService$1("clipboard");
let clip=((board===null)?null:board.getPrimaryClip$0());
let text=(((clip===null)||(clip.getItemCount$0()===0))?null:clip.getItemAt$1(0).coerceToText$1(this));
this.fillStaff$1(((text===null)?"":$S.toString$0(text)));
}
fillStaff$1(text){const self$1=this;let p=Scanner.prefs$1(this);
let mine=Scanner.list$2(p,"factories");
let by=new $L.HashMap().$c();
for(let g of MainActivity.allGoods$1(p)){by.put$2(g._code,g);
}if(((mine.length$0()===0)||by.isEmpty$0())){this.say$1("Your factories and prices are still loading. Try again in a moment");
return;
}
let firms=new $L.ArrayList().$c();
let prices=new $L.HashMap().$c();
let raw=new $L.HashSet().$c();
for(let i=0;(i<mine.length$0());i++){let f=Core$Factory.parse$2(mine.optJSONObject$1(i),0);
let g=by.get$1(f._item);
firms.add$1(f._name);
if((g!==null)){prices.put$2(f._name,g.perWork$0());
if(g._raw){raw.add$1(f._name);
}}
}
try{let read=Trainer.pasted$2(text,firms);
if(read.isEmpty$0()){new MainActivity$Ask().$c$1(this).setTitle$1("No employees found").setMessage$1("Open the simulator, load your name, and go to Economy, Workforce. Then select all the text on that page, copy it, and come back here.").setPositiveButton$2("OK",null).show$0();
return;
}
let got=Trainer.merged$7(this.staff$1(p),read,prices,raw,MainActivity.market$1$Collection(by.values$0()),MainActivity.company$1(Scanner.player$1(p)),$L.System.currentTimeMillis$0());
let s=new $L.StringBuilder().$c((("Found "+read.size$0())+(((read.size$0()===1)?" employee. ":" employees. "))));
s.append$1(got.optInt$1("kept")).append$1(" recognised from your list.");
let added=got.getJSONArray$1("added");
let gone=got.getJSONArray$1("gone");
if((added.length$0()>0)){s.append$1("\n\nNew: ").append$1(MainActivity.names$1(added)).append$1(".\nThe copy has no names, ages or luck, so tap each new one and fill those in.");
}if((gone.length$0()>0)){s.append$1("\n\nNo longer there: ").append$1(MainActivity.names$1(gone)).append$1(".");
}new MainActivity$Ask().$c$1(this).setTitle$1("Save these employees?").setMessage$1(s.toString$0()).setNegativeButton$2("Cancel",null).setPositiveButton$2("Save",new (class extends $L.Object {
onClick$2(d,w){self$1.keep$2(p,got.optJSONArray$1("list"));
}
})().$c()).show$0();
}
catch($e93){$e93=$J.ex($e93);if($e93 instanceof $L.JSONException){let e=$e93;{this.say$1("Could not read that text");
}
}else if($e93 instanceof $L.NumberFormatException){let e=$e93;{this.say$1("Could not read that text");
}
}else throw $e93;}
}
static names$1(a){let s=new $L.StringBuilder().$c();
for(let i=0;(i<a.length$0());i++){s.append$1(((i===0)?"":", ")).append$1(a.optString$1(i));
}return s.toString$0();
}
removeEmployee$1(p){let n=p.getString$2("trWho","");
let a=this.staff$1(p);
let out=new $L.JSONArray().$c();
for(let i=0;(i<a.length$0());i++){if(!$S.equals$1(a.optJSONObject$1(i).optString$1("n"),n)){out.put$1(a.optJSONObject$1(i));
}}if((out.length$0()===a.length$0())){this.say$1("Tap an employee in the list first");
return;
}
p.edit$0().remove$1("trWho").apply$0();
this.keep$2(p,out);
this.say$1((n+" is off your list"));
}
buildTrainer$1(p){const self$1=this;this._staffBox=this.column$0();
let people=this.panel$3(this._pages[7],"My employees",(-12723049));
let two=this.across$0();
two.addView$2(this.button$2("Open the simulator",this.opens$1("https://sim.warera.app/economy/workforce")),MainActivity.share$1(1));
let beside=MainActivity.share$1(1);
beside.leftMargin=this.dp$1(8);
two.addView$2(this.button$2("Paste employees",new (class extends $L.Object {
onClick$1(v){self$1.pasteStaff$0();
}
})().$c()),beside);
people.addView$2(two,this.below$1(6));
this.note$3(people,"Load your name there and open Economy, Workforce. Select all the text, copy it, and tap Paste employees here.",(-7102284));
people.addView$1(this._staffBox);
this._keepBox=this.column$0();
this.panel$3(this._pages[7],"Keep or replace",(-887189)).addView$1(this._keepBox);
let move=this.panel$3(this._pages[7],"Who works where",(-12723049));
move.addView$1(this.button$2("Find the best places",new (class extends $L.Object {
onClick$1(v){self$1.findPlaces$1(p);
}
})().$c()));
this._placeBox=this.column$0();
move.addView$1(this._placeBox);
this._toolBox=this.column$0();
this.panel$3(this._pages[7],"Who holds which tool",(-1001909)).addView$1(this._toolBox);
let boss=this.panel$3(this._pages[7],"Is a manager worth it?",(-10836491));
this.four$5(boss,p,["Management points","Wage a day"],["mgPoints","mgWage"],[11,5.1]);
this._bossBox=this.column$0();
boss.addView$1(this._bossBox);
let box=this.panel$3(this._pages[7],"Trainer",(-4160260));
this._trainPanel=box;
this.note$3(box,"Which training card is worth most. The game's public data does not show employees, so copy the numbers from the Train screen.",(-7102284));
this.four$5(box,p,["Production","Bonus %","Pay x","Happy"],["trProd","trBonus","trPay","trHappy"],[4,0,1,50]);
this.four$5(box,p,["Luck","Age","Coworkers","Sessions"],["trLuck","trAge","trWith","trLeft"],[1,30,0,4]);
this.four$5(box,p,["From traits","Days here","Specialized %"],["trFree","trDays","trSpec"],[0,0,0]);
this.choose$8(box,null,["Com","Unc","Rare","Epic","Leg"],[0,1,2,3,4],"trTier",0,[(-7102284),(-12723049),(-10836491),(-4160260),(-1001909)],null);
let keep=this.across$0();
keep.addView$2(this.button$2("Save as employee",new (class extends $L.Object {
onClick$1(v){self$1.saveEmployee$1(p);
}
})().$c()),MainActivity.share$1(1));
let gap=MainActivity.share$1(1);
gap.leftMargin=this.dp$1(8);
keep.addView$2(this.button$2("Remove employee",new (class extends $L.Object {
onClick$1(v){self$1.removeEmployee$1(p);
}
})().$c()),gap);
box.addView$2(keep,this.below$1(8));
this._trainBox=this.column$0();
box.addView$1(this._trainBox);
let tiers=this.panel$3(this._pages[7],"Card tier list",(-887189));
this.choose$8(tiers,null,["The one in the Trainer","Everyone in training"],[0,1],"trAll",1,[(-887189)],null);
this._tierBox=this.column$0();
tiers.addView$1(this._tierBox);
}
team$1(p){let a=this.staff$1(p);
let mine=Scanner.list$2(p,"factories");
let key=(((((($S.hashCode$0(a.toString$0())+"/")+$S.hashCode$0(mine.toString$0()))+"/")+p.getLong$2("goodsAt",0))+"/")+$J.div($L.System.currentTimeMillis$0(),86400000));
if($S.equals$1(key,this._teamKey)){return !this._team.isEmpty$0();
}this._teamKey=key;
this._placed=null;
this._team=new $L.ArrayList().$c();
this._rooms=new $L.ArrayList().$c();
let by=new $L.HashMap().$c();
for(let g of MainActivity.allGoods$1(p)){by.put$2(g._code,g);
}for(let i=0;(i<mine.length$0());i++){let f=Core$Factory.parse$2(mine.optJSONObject$1(i),0);
let g=by.get$1(f._item);
if((g===null)){continue;
}let r=new Crew$Room().$c$0();
r._name=f._name;
r._item=f._item;
r._price=g.perWork$0();
r._raw=g._raw;
r._engine=f._engine;
r._storage=f._storage;
for(let j=0;(j<a.length$0());j++){if(($S.equals$1(a.optJSONObject$1(j).optString$1("f"),f._name)&&a.optJSONObject$1(j).has$1("k"))){r._place=a.optJSONObject$1(j).optDouble$1("k");
}}this._rooms.add$1(r);
}
let men=this.crew$3(p,a,by);
for(let i=0;(i<men.length);i++){if((men[i]!==null)){let o=new Crew$One().$c$0();
o._m=men[i];
o._name=a.optJSONObject$1(i).optString$1("n");
o._tool=a.optJSONObject$1(i).optDouble$2("g",0);
o._at=(-1);
for(let r=0;(r<this._rooms.size$0());r++){if($S.equals$1(this._rooms.get$1(r)._name,a.optJSONObject$1(i).optString$1("f"))){o._at=r;
}}if((o._at>=0)){this._team.add$1(o);
}}
}Crew.learn$2(this._team,this._rooms);
return !this._team.isEmpty$0();
}
findPlaces$1(p){const self$1=this;if(!this.team$1(p)){this._placeSaid="Paste your employees first.";
this.page$0();
return;
}
this._placeSaid="Trying places\u2026";
this._placed=null;
this.page$0();
let all=this._team;
let at=this._rooms;
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;try{(await $L.Thread.sleep$1(50));
}
catch($e94){$e94=$J.ex($e94);if($e94 instanceof $L.InterruptedException){let ignored=$e94;{}
}else throw $e94;}
let best=Crew.places$2(all,at);
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1._placeSaid="";
if((all===self$1._team)){self$1._placed=best;
}self$1.page$0();
}
})().$c());
}
})().$c()).start$0();
}
renderPlaces$1(p){this._placeBox.removeAllViews$0();
let known=this.team$1(p);
if(!$S.isEmpty$0(this._placeSaid)){this.note$3(this._placeBox,this._placeSaid,(-1001909));
}if((this._placed===null)){if($S.isEmpty$0(this._placeSaid)){this.note$3(this._placeBox,(known?"Tries every swap of your employees between your factories, with what each trait does to the people beside them.":"Paste your employees first."),(-7102284));
}return;
}
let now=Crew.now$1(this._team);
let moved=0;
for(let i=0;(i<now.length);i++){if((now[i]!==this._placed[i])){moved++;
}}let gain=(Crew.total$4(this._team,this._rooms,this._placed,true)-Crew.total$4(this._team,this._rooms,now,true));
if(((moved===0)||(gain<0.3))){this._placeBox.addView$2(this.text$3("Everybody is where they should be.",15,(-12723049)),this.below$1(8));
this._placed=now;
moved=0;
}
else {this._placeBox.addView$2(this.text$3(((((("Move "+moved)+(((moved===1)?" person":" people")))+" for about ")+MainActivity.plus$1(gain))+" a day."),15,(-12723049)),this.below$1(8));
let was=$J.arr([now.length],0);
let will=$J.arr([now.length],0);
for(let r=0;(r<this._rooms.size$0());r++){for(let k=0;(k<2);k++){let w=((k===0)?now:this._placed);
let here=new $L.ArrayList().$c();
for(let i=0;(i<w.length);i++){if((w[i]===r)){here.add$1(this._team.get$1(i));
}}let v=Crew.earn$4(here,this._rooms.get$1(r),r,true);
for(let i=0,n=0;(i<w.length);i++){if((w[i]===r)){(((k===0)?was:will))[i]=v[n++];
}}}
}for(let i=0;(i<now.length);i++){if((now[i]!==this._placed[i])){this.line$3(this._placeBox,3,3);
let r=this.across$0();
let c=this.column$0();
c.addView$1(this.label$3(this._team.get$1(i)._name,14,(-1643534)));
c.addView$1(this.text$3(((this._rooms.get$1(now[i])._name+" \u2192 ")+this._rooms.get$1(this._placed[i])._name),12,(-1001909)));
c.addView$1(this.text$3(this.why$3(i,now,this._placed),12,(-7102284)));
r.addView$2(c,MainActivity.share$1(1));
this.cell$3(this.number$3(MainActivity.plus$1((will[i]-was[i])),14,((will[i]>=was[i])?(-12723049):(-887189))),r,72);
this._placeBox.addView$1(r);
}
}}
let ask=new $L.StringBuilder().$c();
for(let o of this._team){if(((o._m._home===0)&&(((o._m._has.contains$1("Cosmopolitan")||o._m._has.contains$1("Xenophobe"))||o._m._has.contains$1("Nationalist"))))){ask.append$1(((ask.length$0()===0)?"":", ")).append$1(o._name);
}}if((ask.length$0()>0)){this.note$3(this._placeBox,(("These depend on nationality, which is not filled in: "+$J.str(ask))+". Open each employee in the Trainer and set Works in, also for those beside them."),(-1001909));
}this._placeBox.addView$2(this.label$3("Who works well together",14,(-1001909)),this.below$1(12));
for(let r=0;(r<this._rooms.size$0());r++){let who=new $L.StringBuilder().$c();
for(let i=0;(i<this._placed.length);i++){if((this._placed[i]===r)){who.append$1(((who.length$0()===0)?"":", ")).append$1(this._team.get$1(i)._name);
}}this.line$3(this._placeBox,3,3);
this._placeBox.addView$1(this.label$3(this._rooms.get$1(r)._name,14,(-1643534)));
this._placeBox.addView$1(this.text$3(((who.length$0()===0)?"Nobody":who.toString$0()),12,(-7102284)));
let ties=Crew.ties$4(this._team,this._rooms,this._placed,r);
if(ties.isEmpty$0()){this._placeBox.addView$1(this.text$3("No trait here depends on the others.",12,(-7102284)));
}for(let t of ties){this._placeBox.addView$1(this.text$3(((((Lang.tr$1(t[1])+" (")+$J.str(t[0]))+"): ")+MainActivity.plus$1(t[2])),12,((t[2]>0.005)?(-12723049):((t[2]<(-0.005))?(-887189):(-7102284)))));
}}
this.note$3(this._placeBox,"Coins a day, on average over the next 30 days. A move sets the up to 20% for one good back to zero, and that is counted. Everyone abroad counts as from a different country, because the app does not know which.",(-7102284));
}
why$3(i,now,then){let o=this._team.get$1(i);
let a=this._rooms.get$1(now[i]);
let b=this._rooms.get$1(then[i]);
let s=new $L.StringBuilder().$c();
let was=new $L.HashMap().$c();
for(let t of Crew.ties$4(this._team,this._rooms,now,now[i])){if($S.equals$1(t[0],o._name)){was.put$2(t[1],t[2]);
}}for(let t of Crew.ties$4(this._team,this._rooms,then,then[i])){if($S.equals$1(t[0],o._name)){let d=(t[2]-((was.containsKey$1(t[1])?was.get$1(t[1]):0)));
if((d>0.2)){s.append$1(Lang.tr$1(($J.str(t[1])+" pays more here"))).append$1(" (").append$1(MainActivity.plus$1(d)).append$1("). ");
}}
}if((b._price>(a._price*1.02))){s.append$1(Lang.tr$1("Its good sells better.")).append$1(" ");
}if((b._place>(a._place+1))){s.append$1(Lang.tr$1((("The factory adds "+MainActivity.two$1((b._place-a._place)))+"% more."))).append$1(" ");
}if((s.length$0()===0)){let in$=new $L.StringBuilder().$c();
for(let j=0;(j<now.length);j++){if(((then[j]===now[i])&&(now[j]!==now[i]))){in$.append$1(((in$.length$0()===0)?"":", ")).append$1(this._team.get$1(j)._name);
}}s.append$1(((in$.length$0()===0)?Lang.tr$1("Works better beside the people there."):Lang.tr$1((("Makes room for "+$J.str(in$))+"."))));
}
return $S.trim$0(s.toString$0());
}
renderTools$1(p){const self$1=this;this._toolBox.removeAllViews$0();
if(!this.team$1(p)){this.note$3(this._toolBox,"Paste your employees first.",(-7102284));
return;
}
let seen=false;
let saved=this.staff$1(p);
for(let i=0;(i<saved.length$0());i++){seen=!!(seen|saved.optJSONObject$1(i).has$1("g"));
}if(!seen){this.note$3(this._toolBox,"Your saved employees are from before the app could see tools. Copy them again from the simulator and tap Paste employees.",(-1001909));
return;
}
let best=Crew.tools$1(this._team);
let gain=0;
let order=new $L.ArrayList().$c();
for(let i=0;(i<best.length);i++){order.add$1(i);
gain=(gain+(Crew.percent$1(this._team.get$1(i))*((this._team.get$1(i).tool$1(best[i])-this._team.get$1(i).tool$1(this._team.get$1(i)._tool)))));
}
$L.Collections.sort$2(order,new (class extends $L.Object {
compare$2(a,b){let k=$L.Double.compare$2(best[b],best[a]);
return ((k!==0)?k:$L.Double.compare$2(Crew.percent$1(self$1._team.get$1(b)),Crew.percent$1(self$1._team.get$1(a))));
}
})().$c());
this._toolBox.addView$2(this.text$3(((gain<0.05)?"The tools are with the right people.":(("Swapping tools brings about "+MainActivity.plus$1(gain))+" a day.")),15,((gain<0.05)?(-12723049):(-1001909))),this.below$1(4));
let next=null;
let most=0;
for(let i of order){let o=this._team.get$1(i);
let one=Crew.percent$1(o);
if((best[i]<=0)){let v=(one*((o.tool$1(10.7)-o.tool$1(0))));
if((v>most)){most=v;
next=o;
}
}
let change=($L.Math.abs$1((best[i]-o._tool))>0.01);
this.line$3(this._toolBox,3,3);
let r=this.across$0();
let c=this.column$0();
c.addView$1(this.label$3(o._name,14,(change?(-1001909):(-1643534))));
c.addView$1(this.text$3(Lang.tr$1((o._m._has.contains$1("Handy")?"Handy adds 40% with any tool.":(o._m._has.contains$1("Improviser")?"Improviser makes 25% more without a tool.":(("Each 1% brings "+MainActivity.number4$1(one))+" a day.")))),12,(-7102284)));
r.addView$2(c,MainActivity.share$1(1));
this.two$5(r,((best[i]>0)?(("+"+$L.Math.round$1(best[i]))+"%"):"None"),(change?(((o._tool>0)?(("now +"+$L.Math.round$1(o._tool))+"%"):"now none")):""),90,(change?(-12723049):(-1643534)));
this._toolBox.addView$1(r);
}
if((next!==null)){this._toolBox.addView$2(this.text$3((((("The next tool goes to "+next._name)+": about ")+MainActivity.plus$1(most))+" a day for a common find."),14,(-12723049)),this.below$1(8));
}this.note$3(this._toolBox,"A tool pays most with those who make the most work at the best price. It lasts 500 working hours, about 21 days, whoever holds it.",(-7102284));
let one=((next===null)?0:Crew.percent$1(next));
let steel=Scanner.price$2(p,"steel");
if((one>0)){this._toolBox.addView$2(this.label$3("Craft one for them",14,(-1001909)),this.below$1(10));
this.four$4(this._toolBox,["Rarity","Tool scraps","Brings","Per scrap"],(-7102284),(-1));
for(let k=1;(k<=6);k++){let v=(((one*((next.tool$1(Crew._BOOST[k])-next.tool$1(0))))*$L.Math.min$2(20.833333333333332,next._m.days$0()))-(Core._STEEL[k]*steel));
this.four$4(this._toolBox,[MainActivity._SHORT[k],$L.String.valueOf$1(Core._SCRAPS[k]),MainActivity.whole$1(v),MainActivity.two$1((v/Core._SCRAPS[k]))],(-1643534),((k===1)?3:(-1)));
}
this.note$3(this._toolBox,"Coins over its life, after the steel. Common ones give the most for each scrap, until everybody has a tool.",(-7102284));
}
}
renderBoss$1(p){this._bossBox.removeAllViews$0();
if(!this.team$1(p)){this.note$3(this._bossBox,"Paste your employees first.",(-7102284));
return;
}
let points=p.getFloat$2("mgPoints",11);
let wage=p.getFloat$2("mgWage",5.1);
let top$=(-1000000000);
let at=(-1);
for(let r=0;(r<this._rooms.size$0());r++){let v=(Crew.manager$3(this._team,r,points)-wage);
if((v>top$)){top$=v;
at=r;
}
}
if((at<0)){return;
}this._bossBox.addView$2(this.text$3(((top$<=0)?"No. This manager costs more than they add in every factory.":((top$<(wage*0.1))?(((("Hardly. The best place is "+this._rooms.get$1(at)._name)+", for only ")+MainActivity.plus$1(top$))+" a day."):(((("Yes, in "+this._rooms.get$1(at)._name)+": about ")+MainActivity.plus$1(top$))+" a day."))),15,((top$<=0)?(-887189):((top$<(wage*0.1))?(-1001909):(-12723049)))),this.below$1(8));
this.four$4(this._bossBox,["Factory","Adds","After wage"],(-7102284),(-1));
for(let r=0;(r<this._rooms.size$0());r++){let v=Crew.manager$3(this._team,r,points);
let x=this.across$0();
x.addView$2(this.text$3(this._rooms.get$1(r)._name,13,((v>wage)?(-12723049):(-1643534))),MainActivity.share$1(1));
for(let t of [MainActivity.two$1(v),MainActivity.plus$1((v-wage))]){let n=this.number$3(t,13,((v>wage)?(-12723049):(-1643534)));
n.setGravity$1(8388613);
x.addView$2(n,MainActivity.share$1(1));
}
this._bossBox.addView$2(x,this.below$1(6));
}
this.note$3(this._bossBox,"The most a manager is worth is what they add. That is 2% of what the employees of one factory make before bonuses, for each Management point. The engine gets nothing. So a manager pays more the better your staff is trained.",(-7102284));
this.note$3(this._bossBox,"In January 2027 a manager cost about 0.46 a day for each point. Put in the wage you are asked.",(-7102284));
}
renderTiers$1(p){this._tierBox.removeAllViews$0();
let men=new $L.ArrayList().$c();
let all=(p.getInt$2("trAll",1)===1);
if((all&&this.team$1(p))){for(let o of this._team){if((o._m._left>0)){men.add$1(o._m);
}}}if((men.isEmpty$0()&&(this._inTrainer!==null))){men.add$1(this._inTrainer);
all=false;
}
if(men.isEmpty$0()){this.note$3(this._tierBox,"This needs your factories and prices, which are still loading.",(-7102284));
return;
}
let days=0;
for(let m of men){days=(days+m.days$0());
}this.note$3(this._tierBox,(all?(((("Average for the "+men.size$0())+" employees with trainings left, over about ")+$J.div(days,men.size$0()))+" more days of work."):(("For the employee in the Trainer, over "+days)+" more days of work.")),(-7102284));
let list=Trainer.ranked$1(men);
for(let k=0;(k<Trainer._RANKS.length);k++){let s=new $L.SpannableStringBuilder().$c();
for(let x of list){if((Trainer.rank$2(x[1],x[2])===k)){let tier=x[3];
if((s.length$0()>0)){MainActivity.part$3(s," \u00b7 ",(-7102284));
}MainActivity.part$3(s,(Lang.tr$1(x[0])+" "),((tier<0)?(x[2]?(-887189):(-1643534)):((tier===0)?(-7102284):MainActivity._RARITY_COLOR[(tier+1)])));
MainActivity.part$3(s,$L.String.valueOf$1($L.Math.round$1(x[1])),((k===5)?(-887189):(-12723049)));
}
}if((s.length$0()===0)){continue;
}this.line$3(this._tierBox,4,4);
let r=this.across$0();
r.setGravity$1(48);
let t=this.label$3(Trainer._RANKS[k],18,MainActivity._RANK_COLOR[k]);
let v=this.text$3("",13,(-1643534));
v.setText$1(s);
r.addView$2(t,new $L.LinearLayout$LayoutParams().$c(this.dp$1(40),(-2)));
r.addView$2(v,MainActivity.share$1(1));
this._tierBox.addView$1(r);
}
this.note$3(this._tierBox,"Coins over the rest of their career, compared with taking nothing. S: 50 or more with no drawback. A: 25 or more, also with a drawback. B: 10 or more. C: 5 or more. D: less. NO: nothing or a loss.",(-7102284));
this.note$3(this._tierBox,"Cards have the color of their rarity, traits are white, and red ones have a drawback. Traits with a condition count as if it holds. Talks to Machines and Loner only pay for somebody who works alone.",(-7102284));
}
renderTrainer$1(p){const self$1=this;this._trainBox.removeAllViews$0();
let mine=Scanner.list$2(p,"factories");
let by=new $L.HashMap().$c();
for(let g of MainActivity.allGoods$1(p)){by.put$2(g._code,g);
}if(((mine.length$0()===0)||by.isEmpty$0())){this.note$3(this._trainBox,"This needs your factories and prices, which are still loading.",(-7102284));
return;
}
let at=$L.Math.min$2(p.getInt$2("trFactory",0),(mine.length$0()-1));
let f=Core$Factory.parse$2(mine.optJSONObject$1(at),0);
let g=by.get$1(f._item);
let names=$J.arr([mine.length$0()],null);
for(let i=0;(i<names.length);i++){let o=Core$Factory.parse$2(mine.optJSONObject$1(i),0);
names[i]=(((((o._name+" (")+Core.goodName$1(o._item))+", engine ")+o._engine)+")");
names[i]=Lang.tr$1(names[i]);
}
this._trainBox.addView$2(this.button$2(f._name,new (class extends $L.Object {
onClick$1(v){const self$2=this;new MainActivity$Ask().$c$1(self$1).setTitle$1("Where they will work").setItems$2(names,new (class extends $L.Object {
onClick$2(d,i){p.edit$0().putInt$2("trFactory",i).apply$0();
self$1.renderTrainer$1(p);
}
})().$c()).show$0();
}
})().$c()),this.below$1(8));
this.note$3(this._trainBox,(((((Core.goodName$1(f._item)+", engine ")+f._engine)+", storage ")+f._storage)+". Tap to change the factory."),(-7102284));
if((g===null)){this.note$3(this._trainBox,"There is no price for this good yet.",(-887189));
return;
}
let m=new Trainer$Man().$c$0();
m._production=p.getFloat$2("trProd",4);
m._bonus=(1+(p.getFloat$2("trBonus",0)/100));
m._pay=p.getFloat$2("trPay",1);
m._happy=p.getFloat$2("trHappy",50);
m._luck=$J.toInt(p.getFloat$2("trLuck",1));
m._age=$J.toInt(p.getFloat$2("trAge",30));
m._coworkers=$J.toInt(p.getFloat$2("trWith",0));
m._left=$J.toInt(p.getFloat$2("trLeft",4));
m._extra=p.getFloat$2("trFree",0);
m._price=g.perWork$0();
m._raw=g._raw;
m._engine=f._engine;
m._storage=f._storage;
MainActivity.fit$3(m,Scanner.player$1(p),MainActivity.market$1$Collection(by.values$0()));
this._inTrainer=m;
let known=this.staff$1(p);
for(let i=0;(i<known.length$0());i++){if($S.equals$1(known.optJSONObject$1(i).optString$1("n"),p.getString$2("trWho",""))){let t=known.optJSONObject$1(i).optJSONArray$1("t");
for(let j=0;((t!==null)&&(j<t.length$0()));j++){m._has.add$1(t.optString$1(j));
}m._gem=known.optJSONObject$1(i).optInt$1("j");
if(known.optJSONObject$1(i).has$1("q")){m._spec=Trainer.specNow$2(known.optJSONObject$1(i),$L.System.currentTimeMillis$0());
}}
}m._here=$J.toInt(p.getFloat$2("trDays",0));
if(m._has.contains$1("Diamond in the Rough")){let stats=["Not known yet","Production","Luck","Happiness"];
this._trainBox.addView$2(this.button$2(("Diamond in the Rough gives: "+stats[m._gem]),new (class extends $L.Object {
onClick$1(v){const self$2=this;new MainActivity$Ask().$c$1(self$1).setTitle$1("Which stat does it add to?").setItems$2(Lang.all$1(stats),new (class extends $L.Object {
onClick$2(d,i){self$1.mark$3(p,"j",i);
}
})().$c()).show$0();
}
})().$c()),this.below$1(8));
}
let who=null;
for(let i=0;(i<known.length$0());i++){if($S.equals$1(known.optJSONObject$1(i).optString$1("n"),p.getString$2("trWho",""))){who=known.optJSONObject$1(i);
}}if((who!==null)){let sexes=["Not known yet","Woman","Man"];
let homes=["Not known yet","Their own country","Abroad"];
let r=this.across$0();
r.addView$2(this.button$2(("Sex: "+sexes[who.optInt$1("y")]),new (class extends $L.Object {
onClick$1(v){self$1.ask$4(p,"Sex","y",sexes);
}
})().$c()),MainActivity.share$1(1));
let gap=MainActivity.share$1(1);
gap.leftMargin=this.dp$1(8);
r.addView$2(this.button$2(("Works in: "+homes[who.optInt$1("z")]),new (class extends $L.Object {
onClick$1(v){self$1.ask$4(p,"Where do they work?","z",homes);
}
})().$c()),gap);
this._trainBox.addView$2(r,this.below$1(8));
this.note$3(this._trainBox,"Some traits of coworkers depend on these two.",(-7102284));
}
let crew=new $L.ArrayList().$c();
let beside=new $L.StringBuilder().$c();
for(let i=0;(i<known.length$0());i++){let e=known.optJSONObject$1(i);
if(((e===who)||!$S.equals$1(e.optString$1("f"),f._name))){continue;
}crew.add$1(MainActivity.fit$3(Trainer.man$4(e,f,g,m._coworkers),Scanner.player$1(p),m._market));
beside.append$1(((beside.length$0()===0)?"":", ")).append$1(e.optString$1("n"));
}
if((!crew.isEmpty$0()&&(crew.size$0()===m._coworkers))){m._crew=crew;
this.note$3(this._trainBox,(("Coworkers counted: "+$J.str(beside))+"."),(-7102284));
}
else if((m._coworkers>0)){this.note$3(this._trainBox,"Coworkers are not counted, because this factory does not have that many saved employees.",(-1001909));
}this.note$3(this._trainBox,(((((("Earns "+MainActivity.two$1(m.earns$0()))+" and costs ")+MainActivity.two$1(m.wage$0()))+", so ")+MainActivity.two$1(m.profit$0()))+" a day for you."),((m.profit$0()<0)?(-887189):(-1643534)));
let traits=Trainer.traits$1(m);
let good=0;
let bad=0;
let goods=0;
let bads=0;
for(let t of traits){if(this._picked.contains$1(t._name)){if((t._kind===4)){bad=(bad+t._worth);
bads++;
}
else {good=(good+t._worth);
goods++;
}
}
}let tier=p.getInt$2("trTier",0);
this._trainBox.addView$2(this.label$3((Trainer._TIERS[tier]+" cards, best first"),14,(-1001909)),this.below$1(10));
for(let c of Trainer.cards$6(m,tier,good,goods,bad,bads)){this.line$3(this._trainBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(44));
let l=this.column$0();
l.addView$1(this.label$3(c._name,14,(-1643534)));
l.addView$1(this.text$3((c._note+"."),12,(-7102284)));
if(($L.Math.abs$1(c._crew)>=0.005)){l.addView$1(this.text$3((("Of that, "+MainActivity.plus$1(c._crew))+" through coworkers"),12,((c._crew>0)?(-12723049):(-887189))));
}r.addView$2(l,MainActivity.share$1(1));
this.cell$3(this.number$3((c._needs?"?":MainActivity.plus$1(c._worth)),14,(c._needs?(-7102284):((c._worth>0.005)?(-12723049):((c._worth<(-0.005))?(-887189):(-7102284))))),r,72);
this._trainBox.addView$1(r);
}
this.note$3(this._trainBox,"Coins a day, compared with no card. Pick the highest one in your hand.",(-7102284));
this._trainBox.addView$2(this.label$3("Traits, best first",14,(-1001909)),this.below$1(12));
this.note$3(this._trainBox,("Tap the traits named on your cards."+((m._has.isEmpty$0()?"":" Traits that cannot go with theirs are left out."))),(-7102284));
let all=this._opened.contains$1("all traits");
let n=0;
for(let t of traits){let on=this._picked.contains$1(t._name);
if(((!all&&!on)&&(n>=8))){continue;
}n++;
this.line$3(this._trainBox,3,3);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(48));
let l=this.column$0();
l.addView$1(this.label$3((t._name+((on?" (chosen)":(m._has.contains$1(t._name)?" (has it)":"")))),14,(on?(-1001909):((t._kind===1)?(-12723049):((t._kind===4)?(-887189):((t._kind===3)?(-10836491):(-1643534)))))));
l.addView$1(this.text$3((t._note+"."),12,(-7102284)));
if(($L.Math.abs$1(t._crew)>=0.005)){l.addView$1(this.text$3((("Of that, "+MainActivity.plus$1(t._crew))+" through coworkers"),12,((t._crew>0)?(-12723049):(-887189))));
}r.addView$2(l,MainActivity.share$1(1));
this.cell$3(this.number$3(MainActivity.plus$1(t._worth),14,((t._worth>0.005)?(-12723049):((t._worth<(-0.005))?(-887189):(-7102284)))),r,72);
r.setContentDescription$1(Lang.tr$1(((((t._name+", ")+MainActivity.plus$1(t._worth))+" coins a day")+((on?", chosen":"")))));
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){if(!self$1._picked.remove$1(t._name)){self$1._picked.add$1(t._name);
}self$1.renderTrainer$1(p);
}
})().$c());
this._trainBox.addView$1(r);
}
this._trainBox.addView$2(this.button$2((all?"Show fewer":(("Show all "+traits.size$0())+" traits")),new (class extends $L.Object {
onClick$1(v){if(!self$1._opened.remove$1("all traits")){self$1._opened.add$1("all traits");
}self$1.renderTrainer$1(p);
}
})().$c()),this.below$1(8));
this.note$3(this._trainBox,"Estimates, averaged until they turn 65, a day being a year. Traits with a condition count as if it holds. Luck, toolboxes and recruits have no price here.",(-7102284));
}
ask$4(p,title,key,names){const self$1=this;new MainActivity$Ask().$c$1(this).setTitle$1(title).setItems$2(Lang.all$1(names),new (class extends $L.Object {
onClick$2(d,i){self$1.mark$3(p,key,i);
}
})().$c()).show$0();
}
mark$3(p,key,value){let a=this.staff$1(p);
try{for(let i=0;(i<a.length$0());i++){if($S.equals$1(a.getJSONObject$1(i).optString$1("n"),p.getString$2("trWho",""))){a.getJSONObject$1(i).put$2(key,value);
}}}
catch($e95){$e95=$J.ex($e95);if($e95 instanceof $L.JSONException){let e=$e95;{return;
}
}else throw $e95;}
this.keep$2(p,a);
}
static two$1(v){return $L.String.format$3($L.Locale.ENGLISH,"%.2f",[v]);
}
static plus$1(v){return (($L.Math.abs$1(v)<0.005)?"0":((((v>0)?"+":""))+MainActivity.two$1(v)));
}
shop$1(p){let work=0;
for(let g of MainActivity.allGoods$1(p)){if(g._raw){work=$L.Math.max$2(work,g.perWork$0());
}}let s=new Builder$Shop().$c$3(Scanner.json$2(p,"goods"),Scanner.sales$1(p),((work>0)?work:0.1));
s._bounty=(1000*p.getFloat$2("bBounty",0.014));
return s;
}
buildBuilder$1(p){const self$1=this;let who=this.panel$3(this._pages[8],"Player",(-10836491));
this._whoBox=this.column$0();
who.addView$1(this._whoBox);
let two=this.across$0();
two.addView$2(this.button$2("Me",new (class extends $L.Object {
onClick$1(v){let id=p.getString$2("userId",null);
if((id===null)){self$1.askName$1(null);
}else {self$1.readFighter$1(id);
}}
})().$c()),MainActivity.share$1(1));
let beside=MainActivity.share$1(1);
beside.leftMargin=this.dp$1(8);
two.addView$2(this.button$2("Another player",new (class extends $L.Object {
onClick$1(v){self$1.askFighter$1(null);
}
})().$c()),beside);
who.addView$2(two,this.below$1(8));
let box=this.panel$3(this._pages[8],"What for",(-1001909));
let ends=this.text$3("",13,(-1643534));
let bar=new $L.SeekBar().$c(this);
let say=new (class extends $L.Object {
run$0(){let war=(p.getInt$2("bKind",0)===1);
let at=p.getInt$2((war?"bWar":"bEco"),0);
if((bar.getProgress$0()!==at)){bar.setProgress$1(at);
}ends.setText$1(Lang.tr$1((war?((at===0)?"Most profit: fights for cases and prizes":((at===20)?"Most damage: for bounties and contracts":(("Mix: "+Math.imul(at,5))+"% of the way from most profit to most damage"))):((at===0)?"Most production: no fighting":((at===20)?"Even: the most damage your income still pays for":(("Mix: up to "+Math.imul(at,5))+"% of the income goes into fighting"))))));
}
})().$c();
this.choose$8(box,null,["Economy","War"],[0,1],"bKind",0,[(-12723049),(-887189)],new (class extends $L.Object {
run$0(){say.run$0();
self$1._plan=null;
self$1.page$0();
}
})().$c());
bar.setMax$1(20);
bar.setMinimumHeight$1(this.dp$1(48));
bar.setContentDescription$1(Lang.tr$1("From income to damage"));
box.addView$2(bar,this.below$1(8));
box.addView$2(ends,this.below$1(2));
bar.setOnSeekBarChangeListener$1(new (class extends $L.Object {
onProgressChanged$3(b,v,user){if(!user){return;
}p.edit$0().putInt$2(((p.getInt$2("bKind",0)===1)?"bWar":"bEco"),v).apply$0();
say.run$0();
}
onStartTrackingTouch$1(b){}
onStopTrackingTouch$1(b){if((Scanner.json$2(p,"fighter").optInt$1("v")===2)){self$1.findBuild$1(p);
}}
})().$c());
say.run$0();
this.choose$8(box,"Change",["Both","Skills","Gear"],[0,1,2],"bWhat",0,[(-10836491)],null);
this.choose$8(box,"Up to",["Rare","Epic","Leg","Mythic"],[3,4,5,6],"bRare",4,[(-10836491),(-4160260),(-1001909),(-887189)],null);
this.choose$8(box,"Pill?",["Whichever","Yes","No"],[0,1,2],"bPill",0,[(-10836491)],null);
this.choose$8(box,null,["Keep my factories","Factories may change"],[0,1],"bKeep",1,[(-10836491)],null);
this.four$5(box,p,["Battle bonus %","Fights a day","Bounty per 1K"],["bBattle","bFights","bBounty"],[50,3,0.014]);
this.note$3(box,"In War the factories always stay. A bounty of 0.014 is the average of all fights, since many pay none. Put in 0.025 if you only fight where one is open.",(-7102284));
box.addView$2(this.button$2("Find the best build",new (class extends $L.Object {
onClick$1(v){self$1.findBuild$1(p);
}
})().$c()),this.below$1(8));
this._planned=this.column$0();
this.panel$3(this._pages[8],"Best build",(-12723049)).addView$1(this._planned);
let when=this.panel$3(this._pages[8],"When to switch",(-4160260));
when.addView$1(this.button$2("Compare levels 10 to 50",new (class extends $L.Object {
onClick$1(v){self$1.findSwitch$1(p);
}
})().$c()));
this._switched=this.column$0();
when.addView$1(this._switched);
let land=this.panel$3(this._pages[8],"Which country",(-10836491));
land.addView$1(this.button$2("Compare countries",new (class extends $L.Object {
onClick$1(v){self$1.findLand$1(p);
}
})().$c()));
this._landed=this.column$0();
land.addView$1(this._landed);
}
wish$1(p){let w=new Builder$Wish().$c$0();
w._rarity=p.getInt$2("bRare",4);
w._pill=p.getInt$2("bPill",0);
w._skills=(p.getInt$2("bWhat",0)!==2);
w._gear=(p.getInt$2("bWhat",0)!==1);
w._keep=((p.getInt$2("bKind",0)===1)||(p.getInt$2("bKeep",1)===0));
w._battle=p.getFloat$2("bBattle",50);
w._fights=$L.Math.max$2(1,p.getFloat$2("bFights",3));
return w;
}
askFighter$1(problem){const self$1=this;let in$=new $L.EditText().$c(this);
in$.setSingleLine$0();
in$.setInputType$1((1|524288));
in$.setHint$1(Lang.tr$1("Exactly as in the game"));
in$.setContentDescription$1(Lang.tr$1("Name of the player"));
let box=new $L.FrameLayout().$c(this);
box.setPadding$4(this.dp$1(20),this.dp$1(8),this.dp$1(20),0);
box.addView$1(in$);
new MainActivity$Ask().$c$1(this).setTitle$1("Name of the player").setMessage$1(((problem===null)?"The app reads the public skills and gear of this player.":problem)).setView$1(box).setNegativeButton$2("Cancel",null).setPositiveButton$2("Find",new (class extends $L.Object {
onClick$2(d,w){let name$=$S.trim$0(in$.getText$0().toString$0());
if(($S.length$0(name$)<2)){self$1.askFighter$1("Type at least 2 letters.");
}else {self$1.findFighter$1(name$);
}}
})().$c()).show$0();
}
findFighter$1(name$){const self$1=this;this._planSaid=(("Looking for "+name$)+"\u2026");
this.page$0();
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let got=null;
try{got=(await new Core().$c$1(Core._NET).findPlayers$1(name$));
}
catch($e96){$e96=$J.ex($e96);if($e96 instanceof $L.Exception){let ignored=$e96;{}
}else throw $e96;}
let found=got;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){const self$3=this;if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1._planSaid="";
self$1.page$0();
if((found===null)){self$1.askFighter$1("Could not reach the game. Check your connection and try again.");
}else if(found.isEmpty$0()){self$1.askFighter$1((("No player found called "+name$)+"."));
}else if((found.size$0()===1)){self$1.readFighter$1(found.get$1(0)[0]);
}else {let names=$J.arr([found.size$0()],null);
for(let i=0;(i<names.length);i++){names[i]=found.get$1(i)[1];
}new MainActivity$Ask().$c$1(self$1).setTitle$1("Which one?").setItems$2(names,new (class extends $L.Object {
onClick$2(d,i){self$1.readFighter$1(found.get$1(i)[0]);
}
})().$c()).setNegativeButton$2("Cancel",null).show$0();
}
}
})().$c());
}
})().$c()).start$0();
}
readFighter$1(id){const self$1=this;let p=Scanner.prefs$1(this);
this._planSaid="Reading skills and gear\u2026";
this.page$0();
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let bad="";
try{let core=new Core().$c$1(Core._NET);
let u=(await core.call$2("user.getUserById",new $L.JSONObject().$c().put$2("userId",id)));
let gear=(await core.worn$1(id));
let f=Builder$Fighter.parse$3(u,gear,self$1.shop$1(p)).save$0();
if((!$S.equals$1(id,p.getString$2("userId",null))||(Scanner.list$2(p,"factories").length$0()===0))){f.put$2("fs",(await core.factories$2(id,$L.System.currentTimeMillis$0())));
}p.edit$0().putString$2("fighter",f.toString$0()).apply$0();
}
catch($e97){$e97=$J.ex($e97);if($e97 instanceof $L.Exception){let e=$e97;{bad="Could not read this player. Check your connection and try again.";
}
}else throw $e97;}
let said=bad;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1._planSaid=said;
if($S.isEmpty$0(said)){self$1._plan=null;
self$1._steps=null;
self$1._lands=null;
}
self$1.page$0();
}
})().$c());
}
})().$c()).start$0();
}
findBuild$1(p){const self$1=this;let shop=this.shop$1(p);
let f=Builder$Fighter.load$2(Scanner.json$2(p,"fighter"),shop);
if((f===null)){this._planSaid="Choose a player first.";
this.page$0();
return;
}
this.own$3(p,f,shop);
let war=(p.getInt$2("bKind",0)===1);
let slide=(p.getInt$2((war?"bWar":"bEco"),0)/20);
let w=this.wish$1(p);
this._plan=null;
this._planSaid="Trying builds\u2026";
this.page$0();
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;try{(await $L.Thread.sleep$1(60));
}
catch($e98){$e98=$J.ex($e98);if($e98 instanceof $L.InterruptedException){let ignored=$e98;{}
}else throw $e98;}
let best=(war?Builder.war$4(f,shop,w,slide):(w._skills?Builder.economy$4(f,shop,w,slide):MainActivity.gearOnly$4(f,shop,w,slide)));
let now=Builder.now$2(f,w);
now._pill=best._pill;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1._plan=best;
self$1._planNow=now;
self$1._planMan=f;
self$1._planSaid="";
self$1._planTypical=shop._typical;
self$1._planFor=f._name;
self$1._planDay=Builder.day$5(f,best,shop,w._battle,w._fights);
self$1._planNowDay=Builder.day$5(f,now,shop,w._battle,w._fights);
self$1.page$0();
}
})().$c());
}
})().$c()).start$0();
}
static gearOnly$4(f,shop,w,slide){let q=Builder.now$2(f,w);
q._rest=true;
if((slide<=0)){return q;
}w._part=0;
w._goal=1;
w._budget=((-((1-slide)))*Builder.day$5(f,q,shop,0,1).of$1(1));
return Builder.best$3(f,shop,w);
}
own$3(p,f,shop){let me=$S.equals$1(f._id,p.getString$2("userId",""));
let at=((me&&(Scanner.list$2(p,"factories").length$0()>0))?Scanner.list$2(p,"factories"):Scanner.json$2(p,"fighter").optJSONArray$1("fs"));
let a=this.staff$1(p);
if((at===null)){at=new $L.JSONArray().$c();
}let by=new $L.HashMap().$c();
for(let g of MainActivity.allGoods$1(p)){by.put$2(g._code,g);
}let men=(me?this.crew$3(p,a,by):$J.arr([0],null));
let known=0;
for(let m of men){if((m!==null)){known++;
}}f._guessed=(known===0);
f._sites=$J.arr([at.length$0()],0);
let sum=0;
let pays=0;
for(let i=0;(i<at.length$0());i++){let c=Core$Factory.parse$2(at.optJSONObject$1(i),0);
let g=by.get$1(c._item);
let rate=((g===null)?(shop._work*0.9):g.perWork$0());
let v=(Math.imul(c._engine,24)*rate);
if((known===0)){v=(v+(((3*5)*rate)/0.1));
f._crew=(f._crew+(3*(((((0.02*6)*6)*rate)+0.03))));
}
for(let j=0;(j<men.length);j++){if(((men[j]!==null)&&$S.equals$1(a.optJSONObject$1(j).optString$1("f"),c._name))){v=(v+men[j].profit$0());
f._crew=(f._crew+(men[j].percent$1(2)+0.03));
}
}f._sites[i]=(-v);
sum=(sum+v);
pays++;
}
$L.Arrays.sort$1(f._sites);
for(let i=0;(i<f._sites.length);i++){f._sites[i]=(-f._sites[i]);
}let typical=(shop._work*((Math.imul(3,24)+((3*5)/0.1))));
f._fresh=((pays>0)?$L.Math.min$2(typical,((0.8*sum)/pays)):typical);
f._build=(50*Scanner.price$2(p,"concrete"));
f._fit=(160*Scanner.price$2(p,"steel"));
}
crew$3(p,a,by){let mine=Scanner.list$2(p,"factories");
let where=new $L.HashMap().$c();
let count=new $L.HashMap().$c();
for(let i=0;(i<mine.length$0());i++){let f=Core$Factory.parse$2(mine.optJSONObject$1(i),0);
where.put$2(f._name,f);
}
for(let i=0;(i<a.length$0());i++){let f=a.optJSONObject$1(i).optString$1("f");
count.put$2(f,(((count.containsKey$1(f)?count.get$1(f):0))+1));
}
let men=$J.arr([a.length$0()],null);
let market=MainActivity.market$1$Collection(by.values$0());
for(let i=0;(i<men.length);i++){let e=a.optJSONObject$1(i);
let f=where.get$1(e.optString$1("f"));
if(((f!==null)&&by.containsKey$1(f._item))){men[i]=MainActivity.fit$3(Trainer.man$4(e,f,by.get$1(f._item),(count.get$1(e.optString$1("f"))-1)),Scanner.player$1(p),market);
}}
MainActivity.meet$2(men,a);
return men;
}
findSwitch$1(p){const self$1=this;let shop=this.shop$1(p);
let f=Builder$Fighter.load$2(Scanner.json$2(p,"fighter"),shop);
if((f===null)){this._stepSaid="Choose a player first.";
this.page$0();
return;
}
this.own$3(p,f,shop);
let w=this.wish$1(p);
this._steps=null;
this._stepSaid="Trying builds for each level\u2026";
this.page$0();
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let out=$J.arr([9],null);
for(let i=0;(i<out.length);i++){try{(await $L.Thread.sleep$1(40));
}
catch($e99){$e99=$J.ex($e99);if($e99 instanceof $L.InterruptedException){let ignored=$e99;{}
}else throw $e99;}
out[i]=Builder.at$4(f,shop,w,(10+Math.imul(5,i)));
}
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1._steps=out;
self$1._stepSaid="";
self$1.page$0();
}
})().$c());
}
})().$c()).start$0();
}
findLand$1(p){const self$1=this;let shop=this.shop$1(p);
let f=Builder$Fighter.load$2(Scanner.json$2(p,"fighter"),shop);
let me=Scanner.player$1(p);
if(((f===null)||(me===null))){this._landSaid="Choose a player first.";
this.page$0();
return;
}
this.own$3(p,f,shop);
let w=this.wish$1(p);
let q=((((this._plan!==null)&&(this._planMan!==null))&&$S.equals$1(this._planMan._id,f._id))?this._plan.copy$0():Builder.now$2(f,w));
q._rest=false;
this._landSaid="Reading countries and battles\u2026";
this.page$0();
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let got=null;
try{let core=new Core().$c$1(Core._NET);
let now=$L.System.currentTimeMillis$0();
got=Builder.lands$6((await core.lands$0()),(await core.battles$2((await Scanner.countries$3(self$1,core,now)),now)),me._country,Scanner.json$2(p,"unit"),Scanner.json$2(p,"places"),20);
Builder.judge$5(got,f,q,shop,w._fights);
}
catch($e100){$e100=$J.ex($e100);if($e100 instanceof $L.Exception){let ignored=$e100;{got=null;
}
}else throw $e100;}
let found=got;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){if((self$1.isFinishing$0()||self$1.isDestroyed$0())){return;
}self$1._lands=found;
self$1._landSaid=((found===null)?"Could not reach the game. Check your connection and try again.":"");
self$1.page$0();
}
})().$c());
}
})().$c()).start$0();
}
renderSwitch$0(){this._switched.removeAllViews$0();
if(!$S.isEmpty$0(this._stepSaid)){this.note$3(this._switched,this._stepSaid,(-1001909));
}if((this._steps===null)){if($S.isEmpty$0(this._stepSaid)){this.note$3(this._switched,"Finds the best economy, mixed and war build for each level with today's prices, and where one overtakes the other.",(-7102284));
}return;
}
let mixed=0;
let war=0;
for(let i=(this._steps.length-1);((i>=0)&&(this._steps[i][3]>=((0.15*4)*((10+Math.imul(5,i))))));i--){mixed=(10+Math.imul(5,i));
}for(let i=(this._steps.length-1);((i>=0)&&(this._steps[i][3]>=((0.5*4)*((10+Math.imul(5,i))))));i--){war=(10+Math.imul(5,i));
}let first=((mixed===0)?war:mixed);
if((first===0)){this._switched.addView$2(this.text$3("Stay with an economy build up to level 50.",15,(-12723049)),this.below$1(8));
}else {if((first>10)){this._switched.addView$2(this.text$3((("Economy build up to about level "+((first-5)))+"."),15,(-12723049)),this.below$1(8));
}if((war!==first)){this._switched.addView$2(this.text$3((("Mixed build from about level "+first)+"."),15,(-1001909)),this.below$1(4));
}if((war>0)){this._switched.addView$2(this.text$3((("War build from about level "+war)+"."),15,(-887189)),this.below$1(4));
}}
this.four$4(this._switched,["Level","Economy","Best mix","War","In war"],(-7102284),(-1));
for(let i=0;(i<this._steps.length);i++){let v=this._steps[i];
let best=((v[1]>=v[2])?((v[1]>(v[0]*1.001))?2:1):3);
this.four$4(this._switched,[$L.String.valueOf$1((10+Math.imul(5,i))),MainActivity.whole$1(v[0]),MainActivity.whole$1(v[1]),MainActivity.whole$1(v[2]),($L.Math.round$1(((v[3]/(Math.imul(4,((10+Math.imul(5,i))))))*100))+"%")],(-1643534),best);
}
this.note$3(this._switched,"Coins a day, factories included. Economy never fights, Best mix is the most profitable of all builds, and War puts every point into fighting but keeps the factories. In war is the share of points the best mix puts into fighting.",(-7102284));
this.note$3(this._switched,"It uses your factories as they are today, and the battle bonus, fights a day and bounty set above. Past level 50 you get mastery points, which favour war.",(-7102284));
}
four$4(box,names,color,best){let r=this.across$0();
for(let i=0;(i<names.length);i++){let t=((color===(-7102284))?this.text$3(names[i],12,(-7102284)):((i===0)?this.text$3(names[i],13,(-7102284)):this.number$3(names[i],13,((i===best)?(-12723049):color))));
t.setGravity$1(((i===0)?8388611:8388613));
r.addView$2(t,MainActivity.share$1(1));
}
box.addView$2(r,this.below$1(6));
}
renderLands$0(){this._landed.removeAllViews$0();
if(!$S.isEmpty$0(this._landSaid)){this.note$3(this._landed,this._landSaid,(-1001909));
}if((this._lands===null)){if($S.isEmpty$0(this._landSaid)){this.note$3(this._landed,"Compares what this build would earn as a citizen of each country: the free skills of its alliance and the bonus in the five battles that suit it best now.",(-7102284));
}return;
}
let mine=null;
for(let l of this._lands){if(l._ours){mine=l;
}}if((mine===null)){return;
}let gain=(this._lands.get$1(0)._day.left$0()-mine._day.left$0());
let least=$L.Math.max$2(15,(0.1*$L.Math.abs$1(mine._day.left$0())));
this._landed.addView$2(this.text$3(((gain<least)?(("Stay in "+mine._name)+". No country earns much more."):(((this._lands.get$1(0)._name+" would earn about ")+$L.Math.round$1(gain))+" a day more.")),15,((gain<least)?(-12723049):(-1001909))),this.below$1(8));
let n=0;
for(let l of this._lands){n++;
if(((n>6)&&!l._ours)){continue;
}this.line$3(this._landed,3,3);
let r=this.across$0();
let c=this.column$0();
r.setMinimumHeight$1(this.dp$1(44));
c.addView$1(this.text$3(((n+". ")+l._name),14,(l._ours?(-1001909):(-1643534))));
c.addView$1(this.text$3(((((("+"+$L.Math.round$1(l._bonus))+"% in battle, ")+l._citizens)+" active")+((l._enemy?", at war with yours":""))),12,(l._enemy?(-887189):(-7102284))));
r.addView$2(c,MainActivity.share$1(1));
this.two$5(r,MainActivity.whole$1(l._day.left$0()),(l._ours?"now":MainActivity.whole$1((l._day.left$0()-mine._day.left$0()))),90,((l._day.left$0()>mine._day.left$0())?(-12723049):(-1643534)));
this._landed.addView$1(r);
}
this.note$3(this._landed,"Coins a day. A change locks you in for 30 days, and wars, alliances and bonuses change faster than that, so a small lead is not worth a move. Orders of a unit are not counted, and your unit may not take you along.",(-7102284));
}
versus$6(box,name$,now,best,color,bold){let r=this.across$0();
r.addView$2((bold?this.label$3(name$,12,(-7102284)):this.text$3(name$,13,(-7102284))),MainActivity.share$1(1.25));
let a=(bold?this.label$3(now,12,(-7102284)):this.text$3(now,13,(-1643534)));
let b=(bold?this.label$3(best,12,(-7102284)):this.text$3(best,13,color));
a.setGravity$1(8388613);
b.setGravity$1(8388613);
let apart=MainActivity.share$1(1);
apart.leftMargin=this.dp$1(8);
r.addView$2(a,MainActivity.share$1(1));
r.addView$2(b,apart);
box.addView$2(r,this.below$1(4));
}
static piece$1(q){return ((q===null)?"None":(((MainActivity._SHORT[q._rarity]+" ")+q._a)+(((q._b>0)?("/"+q._b):""))));
}
static whole$1(v){return (($L.Math.round$1(v)===0)?"0":$L.String.format$3($L.Locale.ENGLISH,"%+,d",[$L.Math.round$1(v)]));
}
renderBuild$1(p){this._whoBox.removeAllViews$0();
let who=Scanner.json$2(p,"fighter");
if((who.optInt$1("v")===2)){this._whoBox.addView$1(this.text$3(who.optString$1("n"),16,(-1643534)));
this.note$3(this._whoBox,(((("Level "+who.optInt$1("lv"))+", ")+who.optInt$1("p"))+" skill points."),(-7102284));
}
else {this.note$3(this._whoBox,"Choose yourself or another player. The app reads their public skills and gear and looks for a better build.",(-7102284));
}this.renderSwitch$0();
this.renderLands$0();
this._planned.removeAllViews$0();
if(!$S.isEmpty$0(this._planSaid)){this.note$3(this._planned,this._planSaid,(-1001909));
}if((this._plan===null)){if($S.isEmpty$0(this._planSaid)){this.note$3(this._planned,"Pick what matters to you above and tap Find the best build.",(-7102284));
}return;
}
let a=this._planNowDay;
let b=this._planDay;
this._planned.addView$2(this.label$3(this._planFor,14,(-1643534)),this.below$1(4));
this.versus$6(this._planned,"Skills","Now","Best",(-7102284),true);
for(let i=0;(i<13);i++){let x=this._planNow._skill[i];
let y=this._plan._skill[i];
let m=this._planNow._mastery[i];
let n=this._plan._mastery[i];
if(((((x+y)+m)+n)===0)){continue;
}this.versus$6(this._planned,Builder._NAMES[i],(x+(((m>0)?(" +"+m):""))),(y+(((n>0)?(" +"+n):""))),(((y+n)>(x+m))?(-12723049):(((y+n)<(x+m))?(-887189):(-1643534))),false);
}
let owns=((this._planMan===null)?0:this._planMan._sites.length);
let more=((2+this._plan._skill[12])-owns);
if((more>0)){this.note$3(this._planned,(((((("Needs "+more)+" more ")+(((more===1)?"factory":"factories")))+". The next one costs about ")+$L.Math.round$1(((this._planMan._build*((owns+1)))+this._planMan._fit)))+" coins with engine level 3 and room for three."),(-1001909));
}if(!this._plan._rest){this.line$3(this._planned,8,4);
this.versus$6(this._planned,"Gear","Now","Best",(-7102284),true);
for(let i=0;(i<6);i++){this.versus$6(this._planned,Builder._SLOTS[i],(((i===0)&&(this._planNow._gear[0]!==null))?((((Core.goodName$1(Core.itemName$1(this._planNow._gear[0]._code))+" ")+this._planNow._gear[0]._a)+"/")+this._planNow._gear[0]._b):MainActivity.piece$1(this._planNow._gear[i])),(((i===0)&&(this._plan._gear[0]!==null))?((((Core.goodName$1(Core.itemName$1(this._plan._gear[0]._code))+" ")+this._plan._gear[0]._a)+"/")+this._plan._gear[0]._b):MainActivity.piece$1(this._plan._gear[i])),((this._plan._gear[i]===null)?(-7102284):MainActivity._RARITY_COLOR[this._plan._gear[i]._rarity]),false);
}this.versus$6(this._planned,"Ammo",((this._planNow._ammo===0)?"None":Core.goodName$1(Builder._AMMO[this._planNow._ammo])),((this._plan._ammo===0)?"None":Core.goodName$1(Builder._AMMO[this._plan._ammo])),(-1643534),false);
this.versus$6(this._planned,"Food",Core.goodName$1(Builder._FOOD[this._planNow._food]),Core.goodName$1(Builder._FOOD[this._plan._food]),(-1643534),false);
this.versus$6(this._planned,"Pill",(this._planNow._pill?"Yes":"No"),(this._plan._pill?"Yes":"No"),(-1643534),false);
}
this.line$3(this._planned,8,4);
this.versus$6(this._planned,"A day","Now","Best",(-7102284),true);
this.versus$6(this._planned,"Damage",Core.brief$1($L.Math.round$1(a._damage)),Core.brief$1($L.Math.round$1(b._damage)),((b._damage>a._damage)?(-12723049):(-887189)),false);
this.versus$6(this._planned,"Hits",$L.String.valueOf$1($L.Math.round$1(a._hits)),$L.String.valueOf$1($L.Math.round$1(b._hits)),(-1643534),false);
this.versus$6(this._planned,"Cases",$L.String.valueOf$1($L.Math.round$1(a._cases)),$L.String.valueOf$1($L.Math.round$1(b._cases)),(-1643534),false);
this.versus$6(this._planned,"Own work",MainActivity.whole$1(a._work),MainActivity.whole$1(b._work),(-1643534),false);
this.versus$6(this._planned,"Factories",MainActivity.whole$1(a._factories),MainActivity.whole$1(b._factories),(-1643534),false);
this.versus$6(this._planned,"From cases",MainActivity.whole$1(a._caseCoins),MainActivity.whole$1(b._caseCoins),(-1643534),false);
this.versus$6(this._planned,"Gear prizes",MainActivity.whole$1(a._prizes),MainActivity.whole$1(b._prizes),(-1643534),false);
this.versus$6(this._planned,"Bounties",MainActivity.whole$1(a._bounty),MainActivity.whole$1(b._bounty),(-1643534),false);
this.versus$6(this._planned,"Gear wear",MainActivity.whole$1((-a._gear)),MainActivity.whole$1((-b._gear)),(-1643534),false);
this.versus$6(this._planned,"Ammo, food, pill",MainActivity.whole$1((((-a._ammo)-a._food)-a._pill)),MainActivity.whole$1((((-b._ammo)-b._food)-b._pill)),(-1643534),false);
this.versus$6(this._planned,"Result",MainActivity.whole$1(a.left$0()),MainActivity.whole$1(b.left$0()),((b.left$0()>=0)?(-12723049):(-887189)),false);
if(!this._plan._rest){this.versus$6(this._planned,"Of that, fighting",MainActivity.whole$1(a.war$0()),MainActivity.whole$1(b.war$0()),((b.war$0()>=0)?(-12723049):(-887189)),false);
this.versus$6(this._planned,"Pays from a bounty of",((a.even$0()<=0)?"Any":$L.String.format$3($L.Locale.ENGLISH,"%.3f",[a.even$0()])),((b.even$0()<=0)?"Any":$L.String.format$3($L.Locale.ENGLISH,"%.3f",[b.even$0()])),(-1643534),false);
this.note$3(this._planned,"The bounty is per 1K damage: from that price on the fighting costs nothing.",(-7102284));
}
this.note$3(this._planned,"Gear wear is counted at market price, also for pieces they won or crafted.",(-7102284));
this.note$3(this._planned,(((this._planMan!==null)&&this._planMan._guessed)?"Factories count with three ordinary employees each, because the staff is not known.":"Factories count with your saved employees as they are now."),(-7102284));
this.note$3(this._planned,"Prizes and bounties are averages of about 170 finished fights, so a single day can be very different. Small fights are the least certain.",(-7102284));
if(this._planTypical){this.note$3(this._planned,"Some gear prices are typical ones from January 2027. With an API key in Settings the app uses today's sales.",(-1001909));
}}
renderFactories$1(p){this._factories.removeAllViews$0();
let box=this.panel$3(this._factories,"My factories",(-1001909));
if(!$S.isEmpty$0(p.getString$2("badFactories",""))){this.note$3(box,p.getString$2("badFactories",""),(-887189));
}let all=MainActivity.allGoods$1(p);
let by=new $L.HashMap().$c();
for(let g of all){by.put$2(g._code,g);
}let total=0;
try{let concrete=new $L.JSONObject().$c(p.getString$2("goods","{}")).optDouble$2("concrete",0);
let a=new $L.JSONArray().$c(p.getString$2("factories","[]"));
if(((a.length$0()===0)||all.isEmpty$0())){this.note$3(box,"Your factories appear here once they are loaded.",(-7102284));
return;
}
let now=$L.System.currentTimeMillis$0();
let best=all.get$1(0);
for(let i=0;(i<a.length$0());i++){let f=Core$Factory.parse$2(a.getJSONObject$1(i),now);
let g=by.get$1(f._item);
let day=f.perDay$1(g);
let gain=(f.perDay$1(best)-day);
total=(total+day);
if((i>0)){this.line$3(box,6,6);
}let r=this.across$0();
r.addView$2(this.label$3(f._name,14,(-1643534)),MainActivity.share$1(1));
r.addView$1(this.number$3(((g===null)?"?":($L.String.format$3($L.Locale.ENGLISH,"%.1f",[day])+" a day")),14,(-12723049)));
box.addView$1(r);
let full=f.fullAt$0();
let store=this.across$0();
let part=(f.storedAt$1(now)/f.most$0());
let used=new $L.View().$c(this);
let free=new $L.View().$c(this);
used.setBackgroundColor$1(((part>=0.9)?(-887189):(-1001909)));
free.setBackgroundColor$1((-14800842));
store.addView$2(used,new $L.LinearLayout$LayoutParams().$c(0,this.dp$1(5),$L.Math.max$2(0.01,part)));
store.addView$2(free,new $L.LinearLayout$LayoutParams().$c(0,this.dp$1(5),$L.Math.max$2(0.01,(1-part))));
box.addView$2(store,this.below$1(6));
box.addView$2(this.text$3((((((((Core.goodName$1(f._item)+", engine ")+f._engine)+". Storage ")+$L.Math.round$1(f.storedAt$1(now)))+" of ")+$L.Math.round$1(f.most$0()))+(((full<=now)?", full: the engine has stopped":((", full "+MainActivity.when$2(full,now))+" or sooner")))),12,((full<=now)?(-887189):(-7102284))),this.below$1(4));
let cost=(5*concrete);
let days=((gain>0)?(cost/gain):1.7976931348623157E308);
if(((g!==null)&&(g!==best))){box.addView$1(this.text$3(((days<=14)?(((((((Core.goodName$1(best._code)+" earns ")+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[gain]))+" more a day. Changing costs about ")+$L.String.format$3($L.Locale.ENGLISH,"%.0f",[cost]))+" coins and pays back in ")+$J.toInt($L.Math.ceil$1(days)))+(((days<=1)?" day":" days"))):(((("Keep it. "+Core.goodName$1(best._code))+" earns only ")+$L.String.format$3($L.Locale.ENGLISH,"%.2f",[gain]))+" more a day")),12,((days<=14)?(-1001909):(-7102284))));
}}
}
catch($e101){$e101=$J.ex($e101);if($e101 instanceof $L.JSONException){let e=$e101;{return;
}
}else throw $e101;}
this.line$3(box,6,4);
this.note$3(box,(("All engines: about "+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[total]))+" coins a day. Your own work and your employees add to this. Wages, tax and employee bonuses are not counted, and changing a good may reset those bonuses."),(-7102284));
}
renderCrafting$1(p){this._crafting.removeAllViews$0();
let box=this.panel$3(this._crafting,"Crafting",(-4160260));
let scrap;
let steel;
try{let g=new $L.JSONObject().$c(p.getString$2("goods","{}"));
scrap=g.optDouble$2("scraps",0);
steel=g.optDouble$2("steel",0);
}
catch($e102){$e102=$J.ex($e102);if($e102 instanceof $L.JSONException){let e=$e102;{return;
}
}else throw $e102;}
if((!((scrap>0))||!((steel>0)))){this.note$3(box,"Crafting costs appear here once they are loaded.",(-7102284));
return;
}
let key=(p.contains$1("apiKey")&&!Core._keyRefused);
let h=this.across$0();
h.addView$2(this.label$3("Random craft",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("Cost",12,(-7102284)),h,64);
this.cell$3(this.label$3("Sells",12,(-7102284)),h,64);
this.cell$3(this.label$3("Gain",12,(-7102284)),h,68);
box.addView$1(h);
for(let r=6;(r>=2);r--){let codes=Core.pieces$1(r);
let worth=$J.arr([6],0);
let real=0;
for(let i=0;(i<6);i++){worth[i]=Scanner.worth$2(p,codes[i]);
if((Scanner.salePrice$2(p,codes[i])>0)){real++;
}}
let cost=Core.craftCost$4(r,scrap,steel,false);
let value=Core.craftWorth$1(worth);
let gain=(value-cost);
this.line$3(box,3,3);
let row=this.across$0();
row.setMinimumHeight$1(this.dp$1(36));
row.addView$2(this.label$3(Core._RARITY[r],14,MainActivity._RARITY_COLOR[r]),MainActivity.share$1(1));
this.cell$3(this.number$3($L.String.format$3($L.Locale.ENGLISH,"%.1f",[cost]),13,(-1643534)),row,64);
this.cell$3(this.number$3(((((real===6)?"":"~"))+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[value])),13,(-1643534)),row,64);
this.cell$3(this.number$3($L.String.format$3($L.Locale.ENGLISH,"%+.1f",[gain]),13,(($L.Math.abs$1(gain)<(0.02*cost))?(-1001909):((gain>0)?(-12723049):(-887189)))),row,68);
box.addView$1(row);
if((real===6)){let top$=0;
let s=new $L.StringBuilder().$c();
for(let i=0;(i<6);i++){if((worth[i]>worth[top$])){top$=i;
}let d=Scanner.salesPerDay$2(p,codes[i]);
s.append$1(String.fromCharCode(10)).append$1(MainActivity.cap$1(Core.itemName$1(codes[i]))).append$1(": ").append$1($L.String.format$3($L.Locale.ENGLISH,((worth[i]<100)?"%.1f":"%.0f"),[worth[i]])).append$1(" coins").append$1(((d<0)?"":((", "+(((d>=10)?($L.Math.round$1(d)+""):$L.String.format$3($L.Locale.ENGLISH,"%.1f",[d]))))+" sold a day")));
}
let chosen=(worth[top$]-Core.craftCost$4(r,scrap,steel,true));
box.addView$1(this.text$3(((((("Choosing the "+Core.itemName$1(codes[top$]))+": ")+(((chosen>=0)?"gains ":"loses ")))+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[$L.Math.abs$1(chosen)]))+$J.str(s)),12,(-7102284)));
}
}
this.note$3(box,(("A random craft gives the weapon 30% of the time and each other piece 14%. "+((key?"":"Add an API key in Settings to see real prices and sales a day. ")))+"Prices with ~ come from Settings. Market tax is not counted."),(-7102284));
}
static when$2(t,now){if((t===9223372036854775807)){return "never";
}return (((((t-now)<(20*3600000))?"at ":(new $L.SimpleDateFormat().$c("EEEE",Lang.locale$0()).format$1(new $L.Date().$c(t))+" at ")))+Scanner.time$1(t));
}
renderGoods$1(p){const self$1=this;this._goods.removeAllViews$0();
let box=this.panel$3(this._goods,"What to make",(-12723049));
let all=MainActivity.allGoods$1(p);
let goodsProblem=p.getString$2("badGoods","");
if(!$S.isEmpty$0(goodsProblem)){this.note$3(box,goodsProblem,(-887189));
}if(all.isEmpty$0()){if($S.isEmpty$0(goodsProblem)){this.note$3(box,"Prices appear here once they are loaded.",(-7102284));
}return;
}
let best=all.get$1(0).perWork$0();
let h=this.across$0();
h.addView$2(this.label$3("Good",12,(-7102284)),MainActivity.share$1(1));
this.cell$3(this.label$3("A point",12,(-7102284)),h,58);
this.cell$3(this.label$3("Price",12,(-7102284)),h,52);
this.cell$3(this.label$3("24h",12,(-7102284)),h,50);
this.cell$3(this.label$3("A day",12,(-7102284)),h,52);
let trend=Scanner.json$2(p,"trend");
let volume=Scanner.json$2(p,"volumes");
box.addView$1(h);
for(let g of all){this.line$3(box,2,2);
let r=this.across$0();
r.setMinimumHeight$1(this.dp$1(44));
r.addView$2(this.label$3(Core.goodName$1(g._code),14,(-1643534)),MainActivity.share$1(1));
let k=(g.perWork$0()/best);
let color=((k>=0.95)?(-12723049):((k>=0.75)?(-13654668):(-1001909)));
let e=this.cell$3(this.number$3($L.String.format$3($L.Locale.ENGLISH,"%.4f",[g.perWork$0()]),13,color),r,58);
e.setBackgroundColor$1((((color&16777215))|(((k>=0.95)?855638016:335544320))));
e.setPadding$4(0,this.dp$1(3),this.dp$1(4),this.dp$1(3));
this.cell$3(this.number$3(MainActivity.coins$1(g._price),13,(-1643534)),r,52);
let move=Core.move$2(trend.optJSONArray$1(g._code),24);
let sold=volume.optDouble$2(g._code,0);
this.cell$3(this.number$3(($L.Double.isNaN$1(move)?"-":$L.String.format$3($L.Locale.ENGLISH,"%+.1f%%",[move])),12,($L.Double.isNaN$1(move)?(-7102284):((move>0.05)?(-12723049):((move<(-0.05))?(-887189):(-7102284))))),r,50);
this.cell$3(this.number$3(((sold<=0)?"-":Chart.number$1(sold)),12,(-7102284)),r,52);
box.addView$1(r);
let more=this.column$0();
more.setVisibility$1((this._opened.contains$1(g._code)?0:8));
if(this._opened.contains$1(g._code)){this.more$3(more,g,trend.optJSONArray$1(g._code));
}box.addView$1(more);
r.setOnClickListener$1(new (class extends $L.Object {
onClick$1(v){let show=self$1._opened.add$1(g._code);
if(!show){self$1._opened.remove$1(g._code);
}more.removeAllViews$0();
if(show){self$1.more$3(more,g,trend.optJSONArray$1(g._code));
}more.setVisibility$1((show?0:8));
}
})().$c());
}
if(p.contains$1("apiKey")){box.addView$2(this.button$2(($S.isEmpty$0(this._volumesSaid)?"Load how much is traded":this._volumesSaid),new (class extends $L.Object {
onClick$1(v){self$1.readVolumes$1(p);
}
})().$c()),this.below$1(8));
}else {this.note$3(box,"With an API key in Settings the app can also show how much of each good is traded a day.",(-7102284));
}this.note$3(box,(("A point is what one point of work earns after buying the ingredients. 24h is how the price moved since yesterday, and A day is how many are traded. Tap a good for its recipe and its price over time. Wages and tax are not counted. Prices read at "+Scanner.time$1(p.getLong$2("goodsAt",0)))+"."),(-7102284));
this.note$3(box,"The app collects the price history itself, so the move appears after one day, and the graph grows up to 30 days.",(-7102284));
}
more$3(box,g,h){if(!g._raw){let raw=$S.substring$1(g._recipe,($S.indexOf$1(g._recipe,String.fromCharCode(32))+1));
box.addView$1(this.text$3((((((((((((g._recipe+" + ")+$J.toLong(g._work))+" work. Sells for ")+MainActivity.coins$1(g._price))+", costs ")+MainActivity.coins$1(g.breakEven$0()))+". ")+MainActivity.cap$1(raw))+" earns ")+MainActivity.coins$1(g._rawRate))+" per work."),12,(-7102284)));
box.addView$1(this.text$3(((Lang.tr$1("Against its raw good:")+" ")+$L.String.format$3($L.Locale.ENGLISH,"%.3f",[g.ratio$0()])),12,(($L.Math.abs$1((g.ratio$0()-1))<0.01)?(-1001909):((g.ratio$0()>1)?(-12723049):(-887189)))));
}
if(((h===null)||(h.length$0()<3))){this.note$3(box,"The graph appears once the app has read a few prices.",(-7102284));
return;
}
let week=Core.move$2(h,168);
if(!$L.Double.isNaN$1(week)){box.addView$1(this.text$3($L.String.format$3($L.Locale.ENGLISH,"%+.1f%% in 7 days",[week]),12,((week>=0)?(-12723049):(-887189))));
}let v=$J.arr([h.length$0()],0);
let at=$J.arr([v.length],null);
let f=new $L.SimpleDateFormat().$c("d MMM HH:mm",$L.Locale.ENGLISH);
for(let i=0;(i<v.length);i++){v[i]=(h.optJSONArray$1(i).optDouble$1(1)/100000);
at[i]=f.format$1(new $L.Date().$c((h.optJSONArray$1(i).optLong$1(0)*3600000)));
}
let c=new Chart().$c$1(this);
box.addView$2(c,new $L.LinearLayout$LayoutParams().$c((-1),this.dp$1(120)));
c.show$4(v,at,false,(-12723049));
}
readVolumes$1(p){const self$1=this;if($S.startsWith$1(this._volumesSaid,"Reading")){return;
}this._volumesSaid="Reading trades\u2026";
this.page$0();
let all=MainActivity.allGoods$1(p);
new $L.Thread().$c(new (class extends $L.Object {
async run$0(){const self$2=this;let out=Scanner.json$2(p,"volumes");
let said="";
try{Scanner.useKey$1(p);
let core=new Core().$c$1(Core.patient$2(Core._NET,null));
for(let g of all){let b=new Core$Book().$c$0();
b._code=g._code;
(await core.pace$2(b,$L.System.currentTimeMillis$0()));
if((b._perDay>0)){out.put$2(g._code,$L.Math.round$1(b._perDay));
}}
}
catch($e103){$e103=$J.ex($e103);if($e103 instanceof $L.Exception){let e=$e103;{said="Could not read the trades. Tap to try again";
}
}else throw $e103;}
p.edit$0().putString$2("volumes",out.toString$0()).apply$0();
let done=said;
self$1.runOnUiThread$1(new (class extends $L.Object {
run$0(){self$1._volumesSaid=done;
if((!self$1.isFinishing$0()&&!self$1.isDestroyed$0())){self$1.page$0();
}}
})().$c());
}
})().$c()).start$0();
}
renderSettings$1(p){for(let k=2;(k<=6);k++){this._gearPrices[k].setHint$1(MainActivity.close$1(Scanner.marketPrice$2(p,k)));
}this._playerName.setText$1(p.getString$2("name","Not chosen yet"));
this._keyState.setText$1((!p.contains$1("apiKey")?"No key saved. The app works without one.":(Core._keyRefused?"The game refused your saved key. The app is working without it. Paste a new one or remove it.":"Key saved.")));
let today=new $L.SimpleDateFormat().$c("yyyy-MM-dd",$L.Locale.ENGLISH).format$1(new $L.Date().$c());
let used=($S.equals$1(today,p.getString$2("usedDay",""))?p.getLong$2("used",0):0);
this._loadState.setText$1(((Scanner.loading$1(p)===0)?"Off. Prizes and figures are read only while the app is open.":(((p.getString$2("loadSaid","Not loaded yet")+". Data used in the background today: ")+$L.String.format$3($L.Locale.ENGLISH,"%.1f",[(used/1048576)]))+" MB.")));
}
}
R$color._window_bg=0;
R$drawable._ic_bg=0;
R$drawable._ic_fg=0;
R$drawable._ic_stat=0;
R$drawable._widget_back=0;
R$id._health=0;
R$id._prize=0;
R$id._snipe=0;
R$id._time=0;
R$id._where=0;
R$id._widget=0;
R$layout._widget=0;
R$mipmap._ic_launcher=0;
R$style._App=0;
R$xml._widget=0;
Builder$Search._LIMIT=0;
Core$Deal._SKIP=0;
Core$Deal._BUY=0;
Core$Deal._MAYBE=0;
Trainer$Man._POINTS=0;
Bonus._OWN=0;
Bonus._ALLIANCE=0;
Bonus._PACT=0;
Bonus._CUT_OFF=0;
Bonus._LEVEL=0;
Bonus._SHARE=0;
Books._CASH=null;
Books._STOCK=null;
Books._GEAR=null;
Books._FACTORIES=null;
Books._MADE=null;
Books._PRIZES=null;
Books._TRADE=null;
Books._CASES=null;
Books._PAY=null;
Books._USED=null;
Books._WEAR=null;
Books._GIFTS=null;
Books._FEES=null;
Books._OWNED=null;
Books._INCOME=null;
Books._EXPENSE=null;
Books._STEEL=null;
Books._CONCRETE=null;
Books._REFUND=0;
Books._UPGRADES=null;
Builder._ATTACK=0;
Builder._PRECISION=0;
Builder._CRIT=0;
Builder._CRIT_DAMAGE=0;
Builder._ARMOR=0;
Builder._DODGE=0;
Builder._HEALTH=0;
Builder._LOOT=0;
Builder._HUNGER=0;
Builder._ENERGY=0;
Builder._PRODUCTION=0;
Builder._MANAGEMENT=0;
Builder._COMPANIES=0;
Builder._SKILLS=0;
Builder._NAMES=null;
Builder._KEYS=null;
Builder._BASE=null;
Builder._STEP=null;
Builder._SLOTS=null;
Builder._AMMO=null;
Builder._FOOD=null;
Builder._AMMO_BONUS=null;
Builder._FOOD_HEALS=null;
Builder._PROFIT=0;
Builder._BUDGET=0;
Builder._DAMAGE=0;
Builder._ALL=0;
Builder._MADE=0;
Builder._WAR=0;
Builder._REAL_DROPS=0;
Builder._ELITE=0;
Builder._BOUNTY=0;
Builder._PRIZES=null;
Builder._TYPICAL=null;
Builder._GOODS=null;
Builder._GOODS_PRICE=null;
Builder._RESOURCE=null;
Builder._RAISES=null;
Copy._SWITCHES=null;
Copy._NUMBERS=null;
Copy._TRAINER=null;
Copy._LEAGUE=null;
Core._API=null;
Core._LINK=null;
Core._TICK_MS=0;
Core._GOAL=0;
Core._RARITY=null;
Core._WORTH=0;
Core._MONEY=0;
Core._COMPANIES=0;
Core._ITEMS=0;
Core._GEAR=0;
Core._DAMAGE=0;
Core._XP=0;
Core._WORKS=0;
Core._CASES=0;
Core._RANK_WORTH=0;
Core._RANK_DAMAGE=0;
Core._RANK_LEVEL=0;
Core._GROWN=null;
Core._DAY=0;
Core._BARS=null;
Core._HOUR=0;
Core._AGAIN=0;
Core._GEAR_PRICE=null;
Core._SCRAPS=null;
Core._STEEL=null;
Core._WEAPONS=null;
Core._STORAGE_PER_LEVEL=0;
Core._CHANGE_CONCRETE=0;
Core._SALES_READ=0;
Core._PREDICTED=null;
Core._STATS=null;
Core._UNKNOWN=0;
Core._SELL=0;
Core._SCRAP=0;
Core._EITHER=0;
Core._HOURLY=0;
Core._SCRAP_SALES=null;
Core._FLIPS=0;
Core._BY_RARITY=0;
Core._BY_SCRAPS=0;
Core._BY_MARKET=0;
Core._BY_DO=0;
Core._GEAR_RECORDS=null;
Core._rest=0;
Core._ORDERS=0;
Core._TICK=0;
Core._AT_ONCE=0;
Core._ORDER=0;
Core._PAYS=null;
Core._DIARY=0;
Core._OVERLAP=0;
Core._DEV=null;
Core._ARTICLE=null;
Core._COOKIE_AFTER=0;
Core._ONE_TICK=0;
Core._LEAGUE_COINS=null;
Core._LEAGUE_CASES=null;
Core._LEAGUE_ELITE=null;
Core._COINS1=0;
Core._CASES1=0;
Core._ELITE1=0;
Core._FOOD=0;
Core._NOW=0;
Core._AT_PACE=0;
Core._AT_MOST=0;
Core._PAGE=null;
Core._AMOUNT=null;
Core._DATE=null;
Core._CHECKING=0;
Core._SAFE=0;
Core._WATCH=0;
Core._DANGER=0;
Core._PACE=0;
Core._apiKey=null;
Core._keyRefused=false;
Core._keyGoesTo=null;
Core._RESERVE=0;
Core._received=null;
Core._NET=null;
Crew._TIES=null;
Crew._DAYS=0;
Crew._BOOST=null;
Crew._TOOL_DAYS=0;
Lang._pt=false;
Lang._EXACT=null;
Lang._LOOSE=null;
Lang._FORMS=null;
Lang._KNOWN=null;
Lang._missed=null;
Lang._ready=false;
Lang._BETWEEN=null;
Pt._TEXTS=null;
Scanner._CHANNEL=null;
Scanner._OTHER=null;
Scanner._MIN=0;
Scanner._MAX_GAP=0;
Scanner._LOCK=null;
Scanner._salesRead=null;
Scanner._LOAD_OFF=0;
Scanner._LOAD_WIFI=0;
Scanner._LOAD_ANY=0;
Scanner._LOAD_JOB=0;
Scanner._FINISH_JOB=0;
Scanner._MARKS=null;
Scanner._OWN=null;
Scanner._LOG=null;
Scanner._HOLDS=null;
Scanner._ALERTS=null;
Trainer._GOOD=0;
Trainer._SOMETIMES=0;
Trainer._MIXED=0;
Trainer._BAD=0;
Trainer._MEET=null;
Trainer._PAIRS=null;
Trainer._OFTEN=null;
Trainer._TIERS=null;
Trainer._PERSON=null;
Trainer._TOOL=null;
Trainer._HEAD=null;
Trainer._NAMES=null;
Trainer._RANKS=null;
Worker._ROUND=null;
Worker._BELL=null;
Worker._EVERY=0;
Worker._LONGEST=0;
Worker._GLANCE=0;
Worker._done=0;
Worker._cut=false;
Worker._back=false;
Worker._usual=0;
Worker._screen=null;
Worker._again=false;
Worker._strict=false;
Worker._stop=false;
Worker._front=null;
Worker._doing=null;
Worker._one=null;
Worker._checking=null;
Worker._answer=null;
Worker._lists=null;
Worker._leagueFirst=false;
Worker._booking=false;
Worker._badBook=null;
MainActivity._BACK=0;
MainActivity._PANEL=0;
MainActivity._RAISED=0;
MainActivity._LINE=0;
MainActivity._TEXT=0;
MainActivity._DIM=0;
MainActivity._GOLD=0;
MainActivity._GREEN=0;
MainActivity._RED=0;
MainActivity._BLUE=0;
MainActivity._PURPLE=0;
MainActivity._LEADS=null;
MainActivity._RARITY_COLOR=null;
MainActivity._SHORT=null;
MainActivity._CLOSES=null;
MainActivity._TABS=null;
MainActivity._TAB_COLOR=null;
MainActivity._SNIPES=0;
MainActivity._BATTLES=0;
MainActivity._BOUNTY=0;
MainActivity._LEAGUE=0;
MainActivity._GEAR=0;
MainActivity._GROWTH=0;
MainActivity._ECONOMY=0;
MainActivity._STAFF=0;
MainActivity._BUILD=0;
MainActivity._SETTINGS=0;
MainActivity._SAVE_COPY=0;
MainActivity._OPEN_COPY=0;
MainActivity._RISK=null;
MainActivity._RISK_COLOR=null;
MainActivity._HITS_W=0;
MainActivity._CLOSES_W=0;
MainActivity._COINS_W=0;
MainActivity._STAT_NAME=null;
MainActivity._VERDICT=null;
MainActivity._VERDICT_COLOR=null;
MainActivity._PROFIT=0;
MainActivity._CAPITAL=0;
MainActivity._LEDGER=0;
MainActivity._COINS=0;
MainActivity._ACCOUNTS=null;
MainActivity._GRAPH_COLOR=null;
MainActivity._GRAPH_OF=null;
MainActivity._RECRUITS=null;
MainActivity._RANK_COLOR=null;
MainActivity._STAFF_NET=0;
R$color._window_bg=2131165184;
R$drawable._ic_bg=2130837504;
R$drawable._ic_fg=2130837505;
R$drawable._ic_stat=2130837506;
R$drawable._widget_back=2130837507;
R$id._health=2131230725;
R$id._prize=2131230722;
R$id._snipe=2131230721;
R$id._time=2131230724;
R$id._where=2131230723;
R$id._widget=2131230720;
R$layout._widget=2130968576;
R$mipmap._ic_launcher=2130903040;
R$style._App=2131099648;
R$xml._widget=2131034112;
Builder$Search._LIMIT=(-2);
Core$Deal._SKIP=0;
Core$Deal._BUY=1;
Core$Deal._MAYBE=2;
Trainer$Man._POINTS=(24/4);
Bonus._OWN=20;
Bonus._ALLIANCE=20;
Bonus._PACT=10;
Bonus._CUT_OFF=(-25);
Bonus._LEVEL=5;
Bonus._SHARE=10;
Books._CASH="cash";
Books._STOCK="stock";
Books._GEAR="gear";
Books._FACTORIES="factories";
Books._MADE="made";
Books._PRIZES="prizes";
Books._TRADE="trade";
Books._CASES="cases";
Books._PAY="pay";
Books._USED="used";
Books._WEAR="wear";
Books._GIFTS="gifts";
Books._FEES="fees";
Books._OWNED=["cash","stock","gear","factories"];
Books._INCOME=["made","prizes","trade","cases","pay"];
Books._EXPENSE=["used","wear","gifts","fees"];
Books._STEEL="#steel";
Books._CONCRETE="#concrete";
Books._REFUND=0.8;
Books._UPGRADES=["automatedEngine","storage","breakRoom"];
Builder._ATTACK=0;
Builder._PRECISION=1;
Builder._CRIT=2;
Builder._CRIT_DAMAGE=3;
Builder._ARMOR=4;
Builder._DODGE=5;
Builder._HEALTH=6;
Builder._LOOT=7;
Builder._HUNGER=8;
Builder._ENERGY=9;
Builder._PRODUCTION=10;
Builder._MANAGEMENT=11;
Builder._COMPANIES=12;
Builder._SKILLS=13;
Builder._NAMES=["Attack","Precision","Crit","Crit damage","Armor","Dodge","Health","Loot","Hunger","Energy","Production","Management","Companies"];
Builder._KEYS=["attack","precision","criticalChance","criticalDamages","armor","dodge","health","lootChance","hunger","energy","production","management","companies"];
Builder._BASE=[100,50,10,100,0,0,100,5,4,100,30,0,2];
Builder._STEP=[25,5,5,20,6,4,10,2,1,10,3,1,1];
Builder._SLOTS=["Weapon","Helmet","Chest","Gloves","Pants","Boots"];
Builder._AMMO=["","lightAmmo","ammo","heavyAmmo"];
Builder._FOOD=["bread","steak","cookedFish"];
Builder._AMMO_BONUS=[0,0.1,0.2,0.4];
Builder._FOOD_HEALS=[0.1,0.15,0.2];
Builder._PROFIT=0;
Builder._BUDGET=1;
Builder._DAMAGE=2;
Builder._ALL=0;
Builder._MADE=1;
Builder._WAR=2;
Builder._REAL_DROPS=0.85;
Builder._ELITE=0.0036;
Builder._BOUNTY=14;
Builder._PRIZES=[[0.002,11.6],[0.02,35],[0.15,67],[1.63,203],[2.53,243],[4.92,404],[7,557]];
Builder._TYPICAL="knife:34/5/1.8,39/5/2.2;gun:55/8/4.3,60/10/4.4;rifle:82/15/13,86/14/13.5,89/13/13.3;sniper:105/17/44,115/20/60.3,120/18/58;tank:154/34/162.7,161/27/142.9,169/26/150.9,168/32/169;jet:221/47/420,249/47/430,282/48/480;helmet1:1/1.5,8/1.5,15/1.5;helmet2:16/4.3,23/4.3,30/4.5;helmet3:31/13,41/13,50/17.7;helmet4:73/48,80/57.5,90/74.4;helmet5:92/117.8,101/120.8,110/147.3;helmet6:128/346,135/355,142/373;gloves1:1/1.4,3/1.5,5/1.5;gloves2:6/4.3,8/4.3,10/5;gloves3:11/13,13/13.1,15/18.2;gloves4:21/42.8,23/49.9,25/62.5;gloves5:31/146,34/159.6,40/192.4;gloves6:52/389,55/406,60/454.5;chest1:1/1.4,3/1.5,5/1.5;chest2:6/4.3,8/4.3,10/4.4;chest3:11/12.9,13/13.3,15/16.2;chest4:22/45.4,26/53.9,30/71.9;chest5:38/119,43/136.8,50/154.8;chest6:62/350,68/350,69/355;pants1:1/1.4,3/1.5,5/1.5;pants2:6/4.3,8/4.3,10/4.3;pants3:11/13,13/13.7,15/18.4;pants4:21/45.7,26/57.8,30/71.4;pants5:37/119,44/136,50/157.8;pants6:61/350,68/355,70/383;boots1:1/1.4,3/1.5,5/1.5;boots2:6/4.3,8/4.3,10/4.3;boots3:11/13,13/13,15/17.5;boots4:21/47.1,23/54,25/68;boots5:32/157.2,35/177.6,40/217;boots6:52/430,56/481.9,60/579.5";
Builder._GOODS=["lightAmmo","ammo","heavyAmmo","bread","steak","cookedFish","cocain","case1","case2","scraps"];
Builder._GOODS_PRICE=[0.206,0.8,3,1.55,4,8.4,34,3.7,27,0.236];
Builder._RESOURCE=["lithium","diamonds","rareEarths","coal","uranium","gold"];
Builder._RAISES=[9,6,10,1,7,11];
Copy._SWITCHES=["on","slip","league","barsFull","storageFull","flip","bounty"];
Copy._NUMBERS=[["hits",1,999],["lead",10,60],["quiet",0,3],["rarity",2,6],["filterRarity",2,6],["filterCloses",0,60],["filterSort",0,2],["filterDamage",0,999999999],["planHealth",0,9999],["gear2",0,999999],["gear3",0,999999],["gear4",0,999999],["gear5",0,999999],["gear6",0,999999],["logDays",(-1),30],["diaryDays",0,30],["booksView",0,3],["graph",0,4],["graphDays",0,30],["graphLine",0,1],["logLine",0,1],["simple",0,1],["trTier",0,4],["battlesAll",0,1],["bKind",0,1],["bEco",0,20],["bWar",0,20],["bWhat",0,2],["bRare",3,6],["bPill",0,2],["bKeep",0,1]];
Copy._TRAINER=["trProd","trBonus","trPay","trHappy","trLuck","trAge","trWith","trLeft","gearPrice2","gearPrice3","gearPrice4","gearPrice5","gearPrice6"];
Copy._LEAGUE=["leagueLevel","leagueFirst"];
Core._API="https://api2.warera.io/trpc/";
Core._LINK="https://app.warera.io/battle/";
Core._TICK_MS=120000;
Core._GOAL=300;
Core._RARITY=["Any","Common","Uncommon","Rare","Epic","Legendary","Mythic"];
Core._WORTH=0;
Core._MONEY=1;
Core._COMPANIES=2;
Core._ITEMS=3;
Core._GEAR=4;
Core._DAMAGE=5;
Core._XP=6;
Core._WORKS=7;
Core._CASES=8;
Core._RANK_WORTH=9;
Core._RANK_DAMAGE=10;
Core._RANK_LEVEL=11;
Core._GROWN=["Net worth","Money","Factories","Goods","Gear","Damage","XP","Works","Cases opened","Wealth rank","Damage rank","Level rank"];
Core._DAY=86400000;
Core._BARS=[["health","Health"],["energy","Energy"],["hunger","Hunger"]];
Core._HOUR=3600000;
Core._AGAIN=(5*60000);
Core._GEAR_PRICE=[0,0,4,14,55,135,490];
Core._SCRAPS=[0,6,18,54,162,486,1458];
Core._STEEL=[0,1,2,4,8,16,32];
Core._WEAPONS=[null,"knife","gun","rifle","sniper","tank","jet"];
Core._STORAGE_PER_LEVEL=200;
Core._CHANGE_CONCRETE=5;
Core._SALES_READ=100;
Core._PREDICTED=["ph","pd","pa","pr"];
Core._STATS=[["attack","criticalChance"],["criticalDamages"],["armor"],["precision"],["armor"],["dodge"]];
Core._UNKNOWN=0;
Core._SELL=1;
Core._SCRAP=2;
Core._EITHER=3;
Core._HOURLY=4;
Core._SCRAP_SALES="trading";
Core._FLIPS=4000;
Core._BY_RARITY=1;
Core._BY_SCRAPS=2;
Core._BY_MARKET=3;
Core._BY_DO=4;
Core._GEAR_RECORDS=["battleLoot","openCase","craftItem","itemMarket","dismantleItem"];
Core._rest=2000;
Core._ORDERS=100;
Core._TICK=0.001;
Core._AT_ONCE=1;
Core._ORDER=2;
Core._PAYS=["trading","itemMarket","wage","donation","articleTip","applicationFee","openCase","craftItem","dismantleItem"];
Core._DIARY=3;
Core._OVERLAP=600000;
Core._DEV="6b2da80eb8ca7d81c26d4cde";
Core._ARTICLE="https://app.warera.io/article/6b380fc09f0c15ff6496811c";
Core._COOKIE_AFTER=(30*60000);
Core._ONE_TICK=35000;
Core._LEAGUE_COINS=[1,0.7,0.5,0.36,0.28,0.2,0.14,0.1];
Core._LEAGUE_CASES=[1,0.75,0.5];
Core._LEAGUE_ELITE=[1,0.5];
Core._COINS1=150;
Core._CASES1=16;
Core._ELITE1=2;
Core._FOOD=0.2;
Core._NOW=0;
Core._AT_PACE=1;
Core._AT_MOST=2;
Core._PAGE=new $L.HashSet().$c($L.Arrays.asList$1($S.split$1(("weekly league|league|leagues|level|account|home|skills|missions|milestones|transac|transac.|transactions|companies|articles|referrals|logs|inventory|mu|battles|market|citizen since|last connection|now|summary|copy|copy text|select all|search|share|translate|listen|rewards of this group, raised by its level and|mastery|mastery."),"\\|")));
Core._AMOUNT="[x\u00d7]?[0-9][0-9.,]*[kKmM]?|(?:[0-9]+[dhms])+";
Core._DATE="(?i)(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]* [0-9]{1,2}(?:, ?[0-9]{4})?|[0-9]{1,2}:[0-9]{2}.*";
Core._CHECKING=0;
Core._SAFE=1;
Core._WATCH=2;
Core._DANGER=3;
Core._PACE=90000;
Core._keyGoesTo="https://api2.warera.io/trpc/";
Core._RESERVE=20;
Core._received=new $L.AtomicLong().$c();
Core._NET=new Core$Net().$c$0();
Crew._TIES=$L.Arrays.asList$1(["Foreman","Comic","Bully","Mentor","Rival","Prima Donna","Envious","Cosmopolitan","Xenophobe","Nationalist","Sociable","Loner","Girl Power","Band of Brothers","Misandrist","Misogynist","Claustrophobe","Craftsman","Laborer","Talks to Machines"]);
Crew._DAYS=30;
Crew._BOOST=[0,4.5,9.5,16.5,25.5,38,55.5];
Crew._TOOL_DAYS=(500/24);
Lang._EXACT=new $L.HashMap().$c();
Lang._LOOSE=new $L.HashMap().$c();
Lang._FORMS=new $L.ArrayList().$c();
Lang._KNOWN=new $L.HashMap().$c();
Lang._BETWEEN=["; ",", ",": "," + "];
Pt._TEXTS=["Snipes","Snipes","Battles","Batalhas","League","Liga","Gear","Equip","Growth","Perfil","Growth over time","Evolu\u00e7\u00e3o","Eco","Eco","Set","Def","Settings","Defini\u00e7\u00f5es","Economy","Economia","Refresh","Atualizar","Change player","Mudar jogador","Battery saving is on","Poupan\u00e7a de bateria ligada","Your phone may hold back background loading and alerts. Set this app's battery use to Unrestricted","O telem\u00f3vel pode travar o carregamento em segundo plano e os alertas. Define o uso de bateria desta app como Sem restri\u00e7\u00f5es","Your phone may hold back background loading and alerts","O telem\u00f3vel pode travar o carregamento em segundo plano e os alertas","Set this app's battery use to Unrestricted","Define o uso de bateria desta app como Sem restri\u00e7\u00f5es","Alerts are off","Os alertas est\u00e3o desligados","Your browser can warn you when a prize is in reach, while this tab stays open","O browser pode avisar-te quando um pr\u00e9mio est\u00e1 ao teu alcance, enquanto este separador estiver aberto","Turn on","Ligar","Open settings","Abrir defini\u00e7\u00f5es","Not now","Agora n\u00e3o","Allow alerts","Permitir alertas","Your browser blocks alerts from this page. Allow notifications for it in the browser settings","O browser bloqueia os alertas desta p\u00e1gina. Permite as notifica\u00e7\u00f5es nas defini\u00e7\u00f5es do browser","Your browser blocks alerts from this page","O browser bloqueia os alertas desta p\u00e1gina","Allow notifications for it in the browser settings","Permite as notifica\u00e7\u00f5es nas defini\u00e7\u00f5es do browser","The browser did not allow reading what you copied. Paste it into the names box instead","O browser n\u00e3o deixou ler o que copiaste. Cola na caixa dos nomes","The browser did not allow reading what you copied","O browser n\u00e3o deixou ler o que copiaste","Paste it into the names box instead","Cola na caixa dos nomes","Loot Alerts is already open in another tab. Close that one, then reload this page","O Loot Alerts j\u00e1 est\u00e1 aberto noutro separador. Fecha-o e recarrega esta p\u00e1gina","Loot Alerts is already open in another tab","O Loot Alerts j\u00e1 est\u00e1 aberto noutro separador","Close that one, then reload this page","Fecha-o e recarrega esta p\u00e1gina","Prizes","Pr\u00e9mios","Closes","Fecha","Sort","Ordem","Any","Todos","Rare+","Raro+","Epic+","\u00c9pico+","Leg+","Lend+","Myth","M\u00edt","Com","Com","Unc","Inc","Rare","Raro","Epic","\u00c9pico","Leg","Lend","Common","Comum","Uncommon","Incomum","Legendary","Lend\u00e1rio","Mythic","M\u00edtico","Value","Valor","Least dmg","Menos dano","Soonest","Mais cedo","Most damage","Dano m\u00e1ximo","No limit","Sem limite","Most damage needed","Dano m\u00e1ximo necess\u00e1rio","Health to spend","Vida a gastar","What I have","A que tenho","Best plan for your health","Melhor plano para a tua vida","Snipe profit","Lucro dos snipes","Today","Hoje","24 h","24 h","# days","# dias","All","Tudo","Income","Ganhos","Worth","Valor","Damage","Dano","Works","Trab.","Player","Jogador","Language","Idioma","Load data while the app is closed","Carregar dados com a app fechada","Off","Desligado","Wi-Fi only","S\u00f3 Wi-Fi","Wi-Fi and data","Wi-Fi e dados","About every 15 minutes the app slowly reads what needs it: prizes, your battles, factories and figures. Android decides the exact times and waits longer while the phone sleeps","Mais ou menos a cada 15 minutos, a app l\u00ea devagar o que precisa: pr\u00e9mios, as tuas batalhas, f\u00e1bricas e n\u00fameros. O Android decide a hora exata e espera mais enquanto o telem\u00f3vel dorme","About every 15 minutes the app slowly reads what needs it: prizes, your battles, factories and figures","Mais ou menos a cada 15 minutos, a app l\u00ea devagar o que precisa: pr\u00e9mios, as tuas batalhas, f\u00e1bricas e n\u00fameros","Android decides the exact times and waits longer while the phone sleeps","O Android decide a hora exata e espera mais enquanto o telem\u00f3vel dorme","Alerts","Alertas","Before battles close","Antes de as batalhas fecharem","Tell me before battles close","Avisar-me antes de as batalhas fecharem","When a prize I hold is in danger or lost","Quando um pr\u00e9mio meu est\u00e1 em perigo ou perdido","Tell me when a prize I hold is in danger or lost","Avisar-me quando um pr\u00e9mio meu est\u00e1 em perigo ou perdido","When I may lose, or lose, my league place","Quando posso perder, ou perco, o meu lugar na liga","Tell me when I may lose or lose my league place","Avisar-me quando posso perder, ou perco, o meu lugar na liga","When a bar is about to fill","Quando uma barra est\u00e1 quase cheia","Tell me when health, energy or hunger is about to fill","Avisar-me quando a vida, a energia ou a fome est\u00e1 quase cheia","When factory storage fills","Quando o armaz\u00e9m de uma f\u00e1brica enche","Tell me two hours before factory storage is full","Avisar-me duas horas antes de o armaz\u00e9m encher","When steel or another good starts to beat its raw material","Quando o a\u00e7o ou outro produto passa a render mais do que a mat\u00e9ria-prima","Tell me when a finished good starts or stops beating its raw material","Avisar-me quando um produto passa ou deixa de render mais do que a mat\u00e9ria-prima","How long before closing","Quanto tempo antes de fechar","# min","# min","Most hits I will spend","M\u00e1ximo de hits que gasto","Lowest prize","Pr\u00e9mio m\u00ednimo","Quiet hours","Horas de sil\u00eancio","23:00 to 07:00","23:00 \u00e0s 07:00","00:00 to 08:00","00:00 \u00e0s 08:00","01:00 to 09:00","01:00 \u00e0s 09:00","Send a test alert","Enviar alerta de teste","Notifications are blocked. Allow them for Loot Alerts in the app settings","As notifica\u00e7\u00f5es est\u00e3o bloqueadas. Permite-as para o Loot Alerts nas defini\u00e7\u00f5es de apps","Notifications are blocked","As notifica\u00e7\u00f5es est\u00e3o bloqueadas","Allow them for Loot Alerts in the app settings","Permite-as para o Loot Alerts nas defini\u00e7\u00f5es de apps","Test alert","Alerta de teste","Tap to open the battle that closes next","Toca para abrir a pr\u00f3xima batalha a fechar","Click to open the battle that closes next","Clica para abrir a pr\u00f3xima batalha a fechar","Real alerts name the prize and the damage needed","Os alertas reais dizem o pr\u00e9mio e o dano necess\u00e1rio","API key (optional)","Chave API (opcional)","API key","Chave API","Reads real gear sales, and your own records of gear won, bought, crafted, sold and scrapped. It may also raise the request limit. It stays on this phone and is sent only to War Era","L\u00ea vendas reais de equipamento e os teus registos de pe\u00e7as ganhas, compradas, fabricadas, vendidas e desmanchadas. Tamb\u00e9m pode aumentar o limite de pedidos. Fica neste telem\u00f3vel e s\u00f3 \u00e9 enviada ao War Era","Reads real gear sales, and your own records of gear won, bought, crafted, sold and scrapped","L\u00ea vendas reais de equipamento e os teus registos de pe\u00e7as ganhas, compradas, fabricadas, vendidas e desmanchadas","It may also raise the request limit","Tamb\u00e9m pode aumentar o limite de pedidos","It stays on this phone and is sent only to War Era","Fica neste telem\u00f3vel e s\u00f3 \u00e9 enviada ao War Era","It stays in this browser and is sent only to War Era","Fica neste browser e s\u00f3 \u00e9 enviada ao War Era","Paste your key","Cola a tua chave","Test and save","Testar e guardar","Remove key","Remover chave","That does not look like a key. Copy it again from the game","Isso n\u00e3o parece uma chave. Copia-a outra vez do jogo","That does not look like a key","Isso n\u00e3o parece uma chave","Copy it again from the game","Copia-a outra vez do jogo","Testing the key\u2026","A testar a chave\u2026","The game refused this key, so it was not saved","O jogo recusou esta chave, por isso n\u00e3o foi guardada","Could not test the key, so it was not saved. Check your connection and try again","N\u00e3o foi poss\u00edvel testar a chave, por isso n\u00e3o foi guardada. Verifica a liga\u00e7\u00e3o e tenta de novo","Could not test the key, so it was not saved","N\u00e3o foi poss\u00edvel testar a chave, por isso n\u00e3o foi guardada","Check your connection and try again","Verifica a liga\u00e7\u00e3o e tenta de novo","Key saved","Chave guardada","No key saved. The app works without one","Nenhuma chave guardada. A app funciona sem ela","No key saved","Nenhuma chave guardada","The app works without one","A app funciona sem ela","The game refused your saved key. The app is working without it. Paste a new one or remove it","O jogo recusou a tua chave guardada. A app est\u00e1 a funcionar sem ela. Cola uma nova ou remove-a","The game refused your saved key","O jogo recusou a tua chave guardada","The app is working without it","A app est\u00e1 a funcionar sem ela","Paste a new one or remove it","Cola uma nova ou remove-a","Gear prices, in coins","Pre\u00e7os do equipamento, em moedas","Used to sort snipes by value when a piece has no recent sale. Empty follows the market: with an API key, the average of the latest sales. Type a price to use your own","Servem para ordenar os snipes por valor quando uma pe\u00e7a n\u00e3o tem vendas recentes. Vazio segue o mercado: com uma chave API, a m\u00e9dia das \u00faltimas vendas. Escreve um pre\u00e7o para usares o teu","Used to sort snipes by value when a piece has no recent sale","Servem para ordenar os snipes por valor quando uma pe\u00e7a n\u00e3o tem vendas recentes","Empty follows the market: with an API key, the average of the latest sales","Vazio segue o mercado: com uma chave API, a m\u00e9dia das \u00faltimas vendas","Type a price to use your own","Escreve um pre\u00e7o para usares o teu","Unknown","Desconhecido","* price","Pre\u00e7o: *","Open the simulator","Abrir o simulador","Copy to another device","Copiar para outro dispositivo","Save a file here, send it to your computer or phone, and open it there on this same screen. It holds your settings, growth history, battle log, gear you added and this week's league names. Your API key is not in it","Guarda aqui um ficheiro, envia-o para o computador ou telem\u00f3vel e abre-o l\u00e1 neste mesmo ecr\u00e3. Leva as tuas defini\u00e7\u00f5es, hist\u00f3rico, registo de batalhas, pe\u00e7as que juntaste e os nomes da liga desta semana. A chave API n\u00e3o vai inclu\u00edda","Save a file here, send it to your computer or phone, and open it there on this same screen","Guarda aqui um ficheiro, envia-o para o computador ou telem\u00f3vel e abre-o l\u00e1 neste mesmo ecr\u00e3","It holds your settings, growth history, battle log, gear you added and this week's league names","Leva as tuas defini\u00e7\u00f5es, hist\u00f3rico, registo de batalhas, pe\u00e7as que juntaste e os nomes da liga desta semana","Your API key is not in it","A chave API n\u00e3o vai inclu\u00edda","Save a copy","Guardar c\u00f3pia","Open a copy","Abrir c\u00f3pia","This phone has no app for choosing files","Este telem\u00f3vel n\u00e3o tem uma app para escolher ficheiros","Copy saved. Open it on the other device in Settings","C\u00f3pia guardada. Abre-a no outro dispositivo, em Defini\u00e7\u00f5es","Copy saved","C\u00f3pia guardada","Open it on the other device in Settings","Abre-a no outro dispositivo, em Defini\u00e7\u00f5es","The copy could not be saved there. Try another folder","N\u00e3o foi poss\u00edvel guardar a c\u00f3pia a\u00ed. Tenta outra pasta","The copy could not be saved there","N\u00e3o foi poss\u00edvel guardar a c\u00f3pia a\u00ed","Try another folder","Tenta outra pasta","That file could not be read","N\u00e3o foi poss\u00edvel ler esse ficheiro","That is not a copy from Loot Alerts. Its name starts with loot-alerts and ends in .json","Isso n\u00e3o \u00e9 uma c\u00f3pia do Loot Alerts. O nome come\u00e7a por loot-alerts e acaba em .json","That is not a copy from Loot Alerts","Isso n\u00e3o \u00e9 uma c\u00f3pia do Loot Alerts","Its name starts with loot-alerts and ends in .json","O nome come\u00e7a por loot-alerts e acaba em .json","Use this copy?","Usar esta c\u00f3pia?","From *, saved *, with # growth readings and # battles","De *, guardada a *, com # leituras do perfil e # batalhas","The app will then follow * instead of *","A app passa a seguir * em vez de *","Its settings replace the ones here. Its history is added to what is already here","As defini\u00e7\u00f5es dela substituem as que est\u00e3o aqui. O hist\u00f3rico junta-se ao que j\u00e1 c\u00e1 est\u00e1","Its settings replace the ones here","As defini\u00e7\u00f5es dela substituem as que est\u00e3o aqui","Its history is added to what is already here","O hist\u00f3rico junta-se ao que j\u00e1 c\u00e1 est\u00e1","Cancel","Cancelar","Use it","Usar","Part of that copy is damaged, so not all of it was taken","Parte dessa c\u00f3pia est\u00e1 danificada, por isso n\u00e3o foi tudo copiado","About these numbers","Sobre estes n\u00fameros","Hits are an average of your attack, precision and crits, with no battle bonus counted, so you may need fewer. Closing times are the earliest possible: a round runs longer if the losing side scores. Your growth history is kept only on this phone, and removing the app deletes it","Os hits s\u00e3o uma m\u00e9dia do teu ataque, precis\u00e3o e cr\u00edticos, sem contar b\u00f3nus de batalha, por isso podes precisar de menos. As horas de fecho s\u00e3o as mais cedo poss\u00edveis: a ronda dura mais se o lado a perder pontuar. O teu hist\u00f3rico s\u00f3 est\u00e1 guardado neste telem\u00f3vel, e remover a app apaga-o","Hits are an average of your attack, precision and crits, with no battle bonus counted, so you may need fewer","Os hits s\u00e3o uma m\u00e9dia do teu ataque, precis\u00e3o e cr\u00edticos, sem contar b\u00f3nus de batalha, por isso podes precisar de menos","Closing times are the earliest possible: a round runs longer if the losing side scores","As horas de fecho s\u00e3o as mais cedo poss\u00edveis: a ronda dura mais se o lado a perder pontuar","Your growth history is kept only on this phone, and removing the app deletes it","O teu hist\u00f3rico s\u00f3 est\u00e1 guardado neste telem\u00f3vel, e remover a app apaga-o","Your settings and growth history are kept only in this browser, and clearing the browser's data deletes them","As tuas defini\u00e7\u00f5es e o hist\u00f3rico s\u00f3 est\u00e3o guardados neste browser, e limpar os dados do browser apaga-os","Loot Alerts is unofficial. It uses the game's public data and never signs in","O Loot Alerts n\u00e3o \u00e9 oficial. Usa os dados p\u00fablicos do jogo e nunca inicia sess\u00e3o","Loot Alerts is unofficial","O Loot Alerts n\u00e3o \u00e9 oficial","It uses the game's public data and never signs in","Usa os dados p\u00fablicos do jogo e nunca inicia sess\u00e3o","Battery and app settings","Bateria e defini\u00e7\u00f5es da app","Buy the dev a cookie","Paga uma bolacha ao dev","Enjoying the app? Buy the dev a cookie! (5 BTC in game currency)","Est\u00e1s a gostar da app? Paga uma bolacha ao dev! (5 BTC em moeda do jogo)","Enjoying the app?","Est\u00e1s a gostar da app?","Buy the dev a cookie! (5 BTC in game currency)","Paga uma bolacha ao dev! (5 BTC em moeda do jogo)","Buy a cookie","Pagar uma bolacha","No thanks","N\u00e3o, obrigado","That's okay! If you change your mind, you can find it in Settings. Happy sniping!","N\u00e3o faz mal! Se mudares de ideias, est\u00e1 nas Defini\u00e7\u00f5es. Bons snipes!","That's okay!","N\u00e3o faz mal!","If you change your mind, you can find it in Settings","Se mudares de ideias, est\u00e1 nas Defini\u00e7\u00f5es","Happy sniping!","Bons snipes!","Loot Alerts is free. If it helped you, you can tip its article in the game with your coins. Tips unlock nothing","O Loot Alerts \u00e9 gr\u00e1tis. Se te ajudou, podes dar uma gorjeta ao artigo no jogo com as tuas moedas. As gorjetas n\u00e3o desbloqueiam nada","Loot Alerts is free","O Loot Alerts \u00e9 gr\u00e1tis","If it helped you, you can tip its article in the game with your coins","Se te ajudou, podes dar uma gorjeta ao artigo no jogo com as tuas moedas","Tips unlock nothing","As gorjetas n\u00e3o desbloqueiam nada","Open the tip page","Abrir p\u00e1gina da gorjeta","No app can open this","Nenhuma app consegue abrir isto","Exactly as in the game","Exatamente como no jogo","Your name in the game","O teu nome no jogo","The app reads your public stats to work out how much damage and how many hits each prize needs","A app l\u00ea as tuas estat\u00edsticas p\u00fablicas para calcular quanto dano e quantos hits precisa cada pr\u00e9mio","Find me","Procurar","Type at least 2 letters","Escreve pelo menos 2 letras","Looking for *\u2026","\u00c0 procura de *\u2026","Could not reach the game. Check your connection and try again","N\u00e3o foi poss\u00edvel contactar o jogo. Verifica a liga\u00e7\u00e3o e tenta de novo","Could not reach the game","N\u00e3o foi poss\u00edvel contactar o jogo","No player found called *","N\u00e3o h\u00e1 nenhum jogador chamado *","Which one is you?","Qual deles \u00e9s tu?","Try another name","Tentar outro nome","Who are you in the game?","Quem \u00e9s tu no jogo?","Not chosen yet","Ainda n\u00e3o escolhido","Close","Fechar","# HP","# VIDA","#/# HP","#/# VIDA","# HIT","# HIT","# HITS","# HITS","# DMG","# DANO","# EN","# EN","For you about # damage","Para ti, cerca de # de dano","One hit does about # on average: # on a miss, # normally, # with a crit","Um hit d\u00e1 em m\u00e9dia cerca de #: # se falhar, # normal, # com cr\u00edtico","Battles read at *. Alerts are off","Batalhas lidas \u00e0s *. Alertas desligados","Battles read at *","Batalhas lidas \u00e0s *","Battles read at *. Next alert check at *","Batalhas lidas \u00e0s *. Pr\u00f3xima verifica\u00e7\u00e3o \u00e0s *","Next alert check at *","Pr\u00f3xima verifica\u00e7\u00e3o \u00e0s *","NOW","AGORA","Checking battles\u2026","A ver as batalhas\u2026","Updating prizes: # of # lists","A atualizar pr\u00e9mios: # de # listas","Pausing # seconds for the game's request limit","Pausa de # segundos por causa do limite de pedidos do jogo","Updating","A atualizar","Finding your league rivals","\u00c0 procura dos teus rivais da liga","Reading your league","A ler a tua liga","Reading your gear records","A ler os teus registos de equipamento","Reading gear sales","A ler vendas de equipamento","Enter your name in the game to start","Escreve o teu nome no jogo para come\u00e7ar","# battles checked at *","# batalhas verificadas \u00e0s *","# could not be read, retrying soon","# n\u00e3o foram lidas, nova tentativa em breve","# alert sent","# alerta enviado","# alerts sent","# alertas enviados","Check failed at *: *","A verifica\u00e7\u00e3o falhou \u00e0s *: *","no connection","sem liga\u00e7\u00e3o","The game server did not answer","O servidor do jogo n\u00e3o respondeu","The game server answered #","O servidor do jogo respondeu #","The answer was cut off","A resposta veio cortada","The game refused the request","O jogo recusou o pedido","The game refused *","O jogo recusou *","The game has no such record","O jogo n\u00e3o tem esse registo","Waiting for the game's request limit to reset","\u00c0 espera que o limite de pedidos do jogo recomece","Last loaded at *","\u00daltimo carregamento \u00e0s *","Paused at * because the phone stopped it","Parou \u00e0s * porque o telem\u00f3vel o interrompeu","Paused at * because the browser stopped it","Parou \u00e0s * porque o browser o interrompeu","Stopped at *: *","Parou \u00e0s *: *","Not loaded yet","Ainda n\u00e3o carregado","Data used in the background today: # MB","Dados usados hoje em segundo plano: # MB","Off. Prizes and figures are read only while the app is open","Desligado. Os pr\u00e9mios e n\u00fameros s\u00f3 s\u00e3o lidos com a app aberta","Prizes and figures are read only while the app is open","Os pr\u00e9mios e n\u00fameros s\u00f3 s\u00e3o lidos com a app aberta","Could not load prices: *","N\u00e3o foi poss\u00edvel carregar os pre\u00e7os: *","Could not load the prizes: *","N\u00e3o foi poss\u00edvel carregar os pr\u00e9mios: *","Could not load recipes: *","N\u00e3o foi poss\u00edvel carregar as receitas: *","Could not load your factories: *","N\u00e3o foi poss\u00edvel carregar as tuas f\u00e1bricas: *","Could not read your records: *","N\u00e3o foi poss\u00edvel ler os teus registos: *","Could not read the prizes. The app keeps trying","N\u00e3o foi poss\u00edvel ler os pr\u00e9mios. A app continua a tentar","Could not read the prizes","N\u00e3o foi poss\u00edvel ler os pr\u00e9mios","The app keeps trying","A app continua a tentar","# of # prize lists could not be read, so some prizes are missing","N\u00e3o foi poss\u00edvel ler # de # listas de pr\u00e9mios, por isso faltam alguns pr\u00e9mios","Prizes appear here as they load","Os pr\u00e9mios aparecem aqui \u00e0 medida que carregam","# prize list is not read yet","Falta ler # lista de pr\u00e9mios","# prize lists are not read yet","Falta ler # listas de pr\u00e9mios","Within your health","Ao alcance da tua vida","Within your health (#)","Ao alcance da tua vida (#)","Needs more health or food","Precisa de mais vida ou comida","Needs more health or food (#)","Precisa de mais vida ou comida (#)","Prices with ~ come from Settings. The others are recent sales in the game","Os pre\u00e7os com ~ v\u00eam das Defini\u00e7\u00f5es. Os outros s\u00e3o vendas recentes no jogo","Prices with ~ come from Settings","Os pre\u00e7os com ~ v\u00eam das Defini\u00e7\u00f5es","The others are recent sales in the game","Os outros s\u00e3o vendas recentes no jogo","CHECKING","A VER","SAFE","SEGURO","WATCH","ATEN\u00c7\u00c3O","DANGER","PERIGO","AHEAD","\u00c0 FRENTE","Total value","Valor total","Safe so far","Seguro at\u00e9 agora","Worth # coins","Vale # moedas","Worth # coins, or # as # scraps","Vale # moedas, ou # em # sucatas","Worth is what a new piece sells for, from recent sales if you use an API key, or else the gear prices in Settings. Stats can move it up or down","O valor \u00e9 o pre\u00e7o de venda de uma pe\u00e7a nova, das vendas recentes se usares uma chave API, ou ent\u00e3o dos pre\u00e7os de equipamento nas Defini\u00e7\u00f5es. Os atributos podem subi-lo ou baix\u00e1-lo","Worth is what a new piece sells for, from recent sales if you use an API key, or else the gear prices in Settings","O valor \u00e9 o pre\u00e7o de venda de uma pe\u00e7a nova, das vendas recentes se usares uma chave API, ou ent\u00e3o dos pre\u00e7os de equipamento nas Defini\u00e7\u00f5es","Stats can move it up or down","Os atributos podem subi-lo ou baix\u00e1-lo","Prizes you hold (#)","Pr\u00e9mios que tens (#)","And # more","E mais #","And # more. Use the filters to narrow the list","E mais #. Usa os filtros para encurtar a lista","Use the filters to narrow the list","Usa os filtros para encurtar a lista","whole battle","batalha inteira","this round","esta ronda","closing now","a fechar agora","closes in *","fecha em *","Not read closely yet","Ainda n\u00e3o foi lido ao pormenor","Lost if 1 player passes you","Perdes se 1 jogador te passar","Lost if # players pass you","Perdes se # jogadores te passarem","The next needs # damage","O seguinte precisa de # de dano","# is within # damage of you, about 3 hits","# est\u00e1 a menos de # de dano de ti, cerca de 3 hits","# are within # damage of you, about 3 hits","# est\u00e3o a menos de # de dano de ti, cerca de 3 hits","Their pace shows after the next reading","O ritmo deles aparece depois da pr\u00f3xima leitura","At this pace, lost at about *","A este ritmo, perdes por volta das *","Nobody is on pace to pass you before it closes","Ningu\u00e9m tem ritmo para te passar antes de fechar","# is on pace to pass you before it closes","# tem ritmo para te passar antes de fechar","# are on pace to pass you before it closes","# t\u00eam ritmo para te passar antes de fechar","Read #m ago","Lido h\u00e1 # min","read #m ago","lido h\u00e1 # min","Based on how fast players behind you gained in the last minutes. Someone new can still hit hard at the end, so SAFE is not a promise. Rounds can also run past the time shown","Com base no ritmo dos jogadores atr\u00e1s de ti nos \u00faltimos minutos. Algu\u00e9m novo ainda pode bater forte no fim, por isso SEGURO n\u00e3o \u00e9 uma promessa. As rondas tamb\u00e9m podem passar da hora indicada","Based on how fast players behind you gained in the last minutes","Com base no ritmo dos jogadores atr\u00e1s de ti nos \u00faltimos minutos","Someone new can still hit hard at the end, so SAFE is not a promise","Algu\u00e9m novo ainda pode bater forte no fim, por isso SEGURO n\u00e3o \u00e9 uma promessa","Rounds can also run past the time shown","As rondas tamb\u00e9m podem passar da hora indicada","Each hit costs about # coins in ammo and gear wear, or # for each 1,000 damage","Cada hit custa cerca de # moedas em muni\u00e7\u00e3o e desgaste, ou # por cada 1000 de dano","No prizes fit your filters yet","Ainda n\u00e3o h\u00e1 pr\u00e9mios com estes filtros","No prize is worth it for that much health","Nenhum pr\u00e9mio compensa com essa vida","No prize pays with the health you will have in time. Type a higher number in Health to spend to plan with food","Nenhum pr\u00e9mio compensa com a vida que ter\u00e1s a tempo. Escreve um n\u00famero maior em Vida a gastar para planear com comida","No prize pays with the health you will have in time","Nenhum pr\u00e9mio compensa com a vida que ter\u00e1s a tempo","Type a higher number in Health to spend to plan with food","Escreve um n\u00famero maior em Vida a gastar para planear com comida","Profit","Lucro","Hits","Hits","Health","Vida","* (battle)","* (batalha)","* (round)","* (ronda)","# hit","# hit","# hits","# hits","# dmg","# dano","by *","at\u00e9 \u00e0s *","So watch the damage rather than the hits: stop once you have done it. Other players can still pass you, so hit late and check the battle first","Por isso guia-te pelo dano e n\u00e3o pelos hits: para quando o tiveres feito. Outros jogadores ainda te podem passar, por isso bate tarde e v\u00ea a batalha primeiro","So watch the damage rather than the hits: stop once you have done it","Por isso guia-te pelo dano e n\u00e3o pelos hits: para quando o tiveres feito","Other players can still pass you, so hit late and check the battle first","Outros jogadores ainda te podem passar, por isso bate tarde e v\u00ea a batalha primeiro","Prize","Pr\u00e9mio","Coins","Moedas","held","teu","You would win this instead of the *: each round gives one prize","Ganhavas isto em vez do que tens (*): cada ronda d\u00e1 um pr\u00e9mio","You would win this instead of the *: the whole battle gives one prize","Ganhavas isto em vez do que tens (*): a batalha inteira d\u00e1 um pr\u00e9mio","Flip: bought and scrapped","Revenda: comprado e desfeito","7 days","7 dias","No piece you bought was scrapped in this time","Nenhuma pe\u00e7a comprada foi desfeita neste per\u00edodo","Paid","Pago","Sold for","Vendido por","Profit so far","Lucro at\u00e9 agora","Pieces","Pe\u00e7as","# of # scraps sold","# de # sucatas vendidas","# of # scraps sold, at # each. The pieces they came from cost #","# de # sucatas vendidas, a # cada. As pe\u00e7as de onde vieram custaram #","# of # scraps sold, at # each","# de # sucatas vendidas, a # cada","The pieces they came from cost #","As pe\u00e7as de onde vieram custaram #","# scraps are not sold yet. Now they would bring #, a profit of #","# sucatas ainda n\u00e3o vendidas. Agora dariam #, um lucro de #","# scraps are not sold yet","# sucatas ainda n\u00e3o vendidas","Now they would bring #, a profit of #","Agora dariam #, um lucro de #","# scraps are not sold yet. Now they would bring #, a profit of *","# sucatas ainda n\u00e3o vendidas. Agora dariam #, um lucro de *","Now they would bring #, a profit of *","Agora dariam #, um lucro de *","# piece you bought is neither scrapped nor resold. Paid: #","# pe\u00e7a comprada ainda n\u00e3o foi desfeita nem revendida. Pago: #","# piece you bought is neither scrapped nor resold","# pe\u00e7a comprada ainda n\u00e3o foi desfeita nem revendida","Paid: #","Pago: #","# pieces you bought are neither scrapped nor resold. Paid: #","# pe\u00e7as compradas ainda n\u00e3o foram desfeitas nem revendidas. Pago: #","# pieces you bought are neither scrapped nor resold","# pe\u00e7as compradas ainda n\u00e3o foram desfeitas nem revendidas","Only counts pieces you bought, then scrapped at 100% durability, then sold as scraps. When you sell scraps, the ones from bought pieces count as sold first, never more than you had. Scraps you used for crafting still show as not sold","S\u00f3 conta pe\u00e7as que compraste, depois desfizeste com 100% de durabilidade e depois vendeste em sucata. Quando vendes sucata, a das pe\u00e7as compradas conta como vendida primeiro, nunca mais do que tinhas. A sucata que usaste para fabricar continua a aparecer como n\u00e3o vendida","Only counts pieces you bought, then scrapped at 100% durability, then sold as scraps","S\u00f3 conta pe\u00e7as que compraste, depois desfizeste com 100% de durabilidade e depois vendeste em sucata","When you sell scraps, the ones from bought pieces count as sold first, never more than you had","Quando vendes sucata, a das pe\u00e7as compradas conta como vendida primeiro, nunca mais do que tinhas","Scraps you used for crafting still show as not sold","A sucata que usaste para fabricar continua a aparecer como n\u00e3o vendida","There are more records than the app reads, so old flips may be missing","H\u00e1 mais registos do que a app l\u00ea, por isso podem faltar revendas antigas","# piece you bought was worn when scrapped, so left out. Paid: #. Scraps: about #","# pe\u00e7a comprada estava gasta quando foi desfeita, por isso fica de fora. Pago: #. Sucata: cerca de #","# piece you bought was worn when scrapped, so left out","# pe\u00e7a comprada estava gasta quando foi desfeita, por isso fica de fora","Scraps: about #","Sucata: cerca de #","# pieces you bought were worn when scrapped, so left out. Paid: #. Scraps: about #","# pe\u00e7as compradas estavam gastas quando foram desfeitas, por isso ficam de fora. Pago: #. Sucata: cerca de #","# pieces you bought were worn when scrapped, so left out","# pe\u00e7as compradas estavam gastas quando foram desfeitas, por isso ficam de fora","# other scrapped piece was not found among your purchases, so left out","# outra pe\u00e7a desfeita n\u00e3o est\u00e1 nas tuas compras, por isso fica de fora","# other scrapped pieces were not found among your purchases, so left out","# outras pe\u00e7as desfeitas n\u00e3o est\u00e3o nas tuas compras, por isso ficam de fora","# scrapping record did not say which piece it was about","# registo de sucata n\u00e3o dizia de que pe\u00e7a se tratava","# scrapping records did not say which piece it was about","# registos de sucata n\u00e3o diziam de que pe\u00e7a se tratava","# Common","# comuns","# Uncommon","# incomuns","# Rare","# raras","# Epic","# \u00e9picas","# Legendary","# lend\u00e1rias","# Mythic","# m\u00edticas","Open battles, closing first","Batalhas abertas, a fechar primeiro","Battles appear here once they are loaded","As batalhas aparecem aqui depois de carregadas","The colored numbers are the hits, and in brackets the damage, needed for the cheapest prize of each rarity, in the round or the whole battle","Os n\u00fameros a cores s\u00e3o os hits e, entre par\u00eanteses, o dano, para o pr\u00e9mio mais barato de cada raridade, na ronda ou na batalha inteira","# to #","# a #","Unc # (#)","Inc # (#)","Rare # (#)","Raro # (#)","Epic # (#)","\u00c9pico # (#)","Leg # (#)","Lend # (#)","Mythic # (#)","M\u00edtico # (#)","Com # (#)","Com # (#)","Your group this week","O teu grupo esta semana","Names, separated by commas","Nomes, separados por v\u00edrgulas","Names of the other players in your league group","Nomes dos outros jogadores do teu grupo","Paste league","Colar liga","Save names","Guardar nomes","Group rewards","Recompensas do grupo","The whole group shares one multiplier, set by the group's level. Type the level the game shows beside the countdown. Fill in the coins only if they differ from the app's","O grupo todo tem o mesmo multiplicador, definido pelo n\u00edvel do grupo. Escreve o n\u00edvel que o jogo mostra ao lado da contagem. Preenche as moedas s\u00f3 se forem diferentes das da app","The whole group shares one multiplier, set by the group's level","O grupo todo tem o mesmo multiplicador, definido pelo n\u00edvel do grupo","Type the level the game shows beside the countdown","Escreve o n\u00edvel que o jogo mostra ao lado da contagem","Fill in the coins only if they differ from the app's","Preenche as moedas s\u00f3 se forem diferentes das da app","Automatic","Autom\u00e1tico","Level of your league group","N\u00edvel do teu grupo da liga","Group level","N\u00edvel do grupo","1st place coins","Moedas do 1.\u00ba","Coins the game shows for first place","Moedas que o jogo mostra para o primeiro lugar","No names found in what you copied. Copy the names, or the text of the League page, first","N\u00e3o encontrei nomes no que copiaste. Copia primeiro os nomes ou o texto da p\u00e1gina da Liga","No names found in what you copied","N\u00e3o encontrei nomes no que copiaste","Copy the names, or the text of the League page, first","Copia primeiro os nomes ou o texto da p\u00e1gina da Liga","Found # name. Check them, then tap Save names","Encontrei # nome. Confirma e toca em Guardar nomes","Found # name","Encontrei # nome","Check them, then tap Save names","Confirma e toca em Guardar nomes","Found # names. Check them, then tap Save names","Encontrei # nomes. Confirma e toca em Guardar nomes","Found # names","Encontrei # nomes","Found # name and level #","Encontrei # nome e o n\u00edvel #","Found # names and level #","Encontrei # nomes e o n\u00edvel #","Check them, then click Save names","Confirma e clica em Guardar nomes","A full group has 9 rivals. Names made only of digits may be missing","Um grupo completo tem 9 rivais. Podem faltar nomes s\u00f3 com algarismos","A full group has 9 rivals","Um grupo completo tem 9 rivais","Names made only of digits may be missing","Podem faltar nomes s\u00f3 com algarismos","A group has 9 rivals at most, so remove what is not a name","Um grupo tem no m\u00e1ximo 9 rivais, por isso tira o que n\u00e3o for um nome","War Era's public data does not say who is in your group, so type the names once a week, from the League tab on your profile in the game. Groups change every Monday at 00:00 UTC, and the list then starts empty","Os dados p\u00fablicos do War Era n\u00e3o dizem quem est\u00e1 no teu grupo, por isso escreve os nomes uma vez por semana, a partir do separador Liga do teu perfil no jogo. Os grupos mudam todas as segundas \u00e0s 00:00 UTC, e a lista recome\u00e7a vazia","War Era's public data does not say who is in your group, so type the names once a week, from the League tab on your profile in the game","Os dados p\u00fablicos do War Era n\u00e3o dizem quem est\u00e1 no teu grupo, por isso escreve os nomes uma vez por semana, a partir do separador Liga do teu perfil no jogo","Groups change every Monday at 00:00 UTC, and the list then starts empty","Os grupos mudam todas as segundas \u00e0s 00:00 UTC, e a lista recome\u00e7a vazia","Quicker: copy the names, or the text of that page, and tap Paste league","Mais r\u00e1pido: copia os nomes, ou o texto dessa p\u00e1gina, e toca em Colar liga","Quicker: copy the names, or the text of that page, and click Paste league","Mais r\u00e1pido: copia os nomes, ou o texto dessa p\u00e1gina, e clica em Colar liga","Looking up # name\u2026","A procurar # nome\u2026","Looking up # names\u2026","A procurar # nomes\u2026","No player is called \"*\". Check the spelling: 0 and O, or I and l, are easy to mix up","Nenhum jogador se chama \"*\". Verifica a escrita: 0 e O, ou I e l, confundem-se facilmente","No player is called \"*\"","Nenhum jogador se chama \"*\"","Check the spelling: 0 and O, or I and l, are easy to mix up","Verifica a escrita: 0 e O, ou I e l, confundem-se facilmente","Weekly league","Liga semanal","Your league appears here once your stats are loaded","A tua liga aparece aqui depois de carregadas as tuas estat\u00edsticas","Add the players in your group below. The app then follows their damage, build and gear, and works out what each place takes","Junta em baixo os jogadores do teu grupo. A app segue o dano, os pontos e o equipamento deles e calcula o que custa cada lugar","Add the players in your group below","Junta em baixo os jogadores do teu grupo","The app then follows their damage, build and gear, and works out what each place takes","A app segue o dano, os pontos e o equipamento deles e calcula o que custa cada lugar","Your place","O teu lugar","#st of #","#.\u00ba de #","#nd of #","#.\u00ba de #","#rd of #","#.\u00ba de #","#th of #","#.\u00ba de #","#st","#.\u00ba","#nd","#.\u00ba","#rd","#.\u00ba","#th","#.\u00ba","Ends in","Acaba em","You entered # of 9 rivals. Places can be wrong until all are in","Escreveste # de 9 rivais. Os lugares podem estar errados at\u00e9 estarem todos","You entered # of 9 rivals","Escreveste # de 9 rivais","Places can be wrong until all are in","Os lugares podem estar errados at\u00e9 estarem todos","To still be * at the end: nothing more, if everyone keeps their pace","Para continuares em * no fim: nada mais, se todos mantiverem o ritmo","To still be * at the end: * more, if everyone keeps their pace","Para continuares em * no fim: mais *, se todos mantiverem o ritmo","Nobody behind you can catch up any more, even with all their health and food","Ningu\u00e9m atr\u00e1s de ti te pode apanhar, mesmo com toda a vida e comida","To be out of everyone's reach: * more","Para ficares fora do alcance de todos: mais *","That is more than your health and food allow","Isso \u00e9 mais do que a tua vida e comida permitem","To pass * now: *","Para passares o * agora: *","Your health and food do not allow that before the end","A tua vida e comida n\u00e3o chegam para isso antes do fim","You have the health and food for it now","Tens vida e comida para isso agora","Your health and food allow that from *","A tua vida e comida permitem isso a partir de *","Until the end you can do about # more damage (# hits) with all your health and food. Your pace is # a day","At\u00e9 ao fim podes fazer mais cerca de # de dano (# hits) com toda a tua vida e comida. O teu ritmo \u00e9 de # por dia","Until the end you can do about # more damage (# hits) with all your health and food","At\u00e9 ao fim podes fazer mais cerca de # de dano (# hits) com toda a tua vida e comida","Your pace is # a day","O teu ritmo \u00e9 de # por dia","# damage (# hit)","# de dano (# hit)","# damage (# hits)","# de dano (# hits)","# damage (about # hit)","# de dano (cerca de # hit)","# damage (about # hits)","# de dano (cerca de # hits)","What each place takes","O que custa cada lugar","Level # group: rewards x#","Grupo de n\u00edvel #: recompensas x#","The level is a guess from the players' average. Type the real one below","O n\u00edvel \u00e9 uma estimativa pela m\u00e9dia dos jogadores. Escreve o verdadeiro em baixo","The level is a guess from the players' average","O n\u00edvel \u00e9 uma estimativa pela m\u00e9dia dos jogadores","Type the real one below","Escreve o verdadeiro em baixo","Place","Lugar","Pays","Paga","Take now","Tomar j\u00e1","Hold to end","At\u00e9 ao fim","you","tu","too far","longe demais","best value","melhor valor","# cases","# caixas","#+# cases","#+# caixas","# case","# caixa","Best value: *, worth about # coins after ammo and gear wear","Melhor valor: *, vale cerca de # moedas depois de muni\u00e7\u00e3o e desgaste","Pays is in coins, with cases at today's price. Take now is the damage to be there this moment. Hold to end also covers what the others will add at their pace. Hits are averages, so watch the damage","Paga est\u00e1 em moedas, com as caixas ao pre\u00e7o de hoje. Tomar j\u00e1 \u00e9 o dano para l\u00e1 estares neste momento. At\u00e9 ao fim tamb\u00e9m cobre o que os outros v\u00e3o somar ao ritmo deles. Os hits s\u00e3o m\u00e9dias, por isso guia-te pelo dano","Pays is in coins, with cases at today's price","Paga est\u00e1 em moedas, com as caixas ao pre\u00e7o de hoje","Take now is the damage to be there this moment","Tomar j\u00e1 \u00e9 o dano para l\u00e1 estares neste momento","Hold to end also covers what the others will add at their pace","At\u00e9 ao fim tamb\u00e9m cobre o que os outros v\u00e3o somar ao ritmo deles","Hits are averages, so watch the damage","Os hits s\u00e3o m\u00e9dias, por isso guia-te pelo dano","Your rivals","Os teus rivais","Tap a player for their build and gear. DANGER: passes you before the end at both paces. WATCH: could, by spending all health and food. SAFE: cannot. The most a player can do assumes cooked fish, their gear now and no battle bonus, so it is an estimate","Toca num jogador para veres os pontos e o equipamento. PERIGO: passa-te antes do fim ao ritmo dos dois. ATEN\u00c7\u00c3O: pode passar, se gastar toda a vida e comida. SEGURO: n\u00e3o consegue. O m\u00e1ximo de um jogador assume peixe cozinhado, o equipamento de agora e nenhum b\u00f3nus de batalha, por isso \u00e9 uma estimativa","Tap a player for their build and gear","Toca num jogador para veres os pontos e o equipamento","DANGER: passes you before the end at both paces","PERIGO: passa-te antes do fim ao ritmo dos dois","WATCH: could, by spending all health and food","ATEN\u00c7\u00c3O: pode passar, se gastar toda a vida e comida","SAFE: cannot","SEGURO: n\u00e3o consegue","The most a player can do assumes cooked fish, their gear now and no battle bonus, so it is an estimate","O m\u00e1ximo de um jogador assume peixe cozinhado, o equipamento de agora e nenhum b\u00f3nus de batalha, por isso \u00e9 uma estimativa","Click a player for their build and gear","Clica num jogador para veres os pontos e o equipamento","Level #, you","N\u00edvel #, tu","Level #, # ahead","N\u00edvel #, # \u00e0 frente","Level #, # behind","N\u00edvel #, # atr\u00e1s","# ahead","# \u00e0 frente","# behind","# atr\u00e1s","#/day","#/dia","At both paces you pass them *","Ao ritmo dos dois, passas-lhe \u00e0 frente *","At both paces they pass you *","Ao ritmo dos dois, passa-te \u00e0 frente *","Not read yet","Ainda n\u00e3o foi lido","Level # (# mastery points, league rating #)","N\u00edvel # (# pontos de mestria, classifica\u00e7\u00e3o de liga #)","Level #","N\u00edvel #","# attack, #% precision, #% crit, #% crit damage, #% armor, #% dodge","# de ataque, #% de precis\u00e3o, #% de cr\u00edtico, #% de dano cr\u00edtico, #% de armadura, #% de esquiva","About # a hit, against your #","Cerca de # por hit, contra os teus #","Health now: # of #, # hit","Vida agora: # de #, # hit","Health now: # of #, # hits","Vida agora: # de #, # hits","The most they can add until the end: about # damage (# hits)","O m\u00e1ximo que pode somar at\u00e9 ao fim: cerca de # de dano (# hits)","Enough to pass you, unless you add *","Chega para te passar, a n\u00e3o ser que fa\u00e7as mais *","Not enough to pass you","N\u00e3o chega para te passar","#% left","#% restante","No gear worn","Sem equipamento","No ammo","Sem muni\u00e7\u00e3o","Read at *","Lido \u00e0s *","Scrap or sell","Desmanchar ou vender","Sell","Vender","Scrap","Sucata","Add a spare piece","Juntar uma pe\u00e7a de reserva","Weapon","Arma","Helmet","Capacete","Chest","Colete","Gloves","Luvas","Pants","Cal\u00e7as","Boots","Botas","Knife","Faca","Gun","Pistola","Rifle","Espingarda","Sniper","Sniper","Tank","Tanque","Jet","Jato","Attack","Ataque","Crit %","Cr\u00edtico %","Crit dmg %","Dano cr\u00edt. %","Armor","Armadura","Precision %","Precis\u00e3o %","Dodge %","Esquiva %","Main stat of the piece","Atributo principal da pe\u00e7a","Critical chance of the weapon","Probabilidade de cr\u00edtico da arma","Main stat of the piece for sale","Atributo principal da pe\u00e7a \u00e0 venda","Critical chance of the weapon for sale","Probabilidade de cr\u00edtico da arma \u00e0 venda","Asking price","Pre\u00e7o pedido","Price","Pre\u00e7o","Add","Juntar","Type its attack and crit first","Escreve primeiro o ataque e o cr\u00edtico","Type its stat first","Escreve primeiro o atributo","OPEN","ABRIR","SCRAP","SUCATA","SELL","VENDER","EITHER","TANTO FAZ","Sort by *","Ordenar por *","No spare pieces at full durability","N\u00e3o h\u00e1 pe\u00e7as de reserva com a durabilidade completa","Your spare gear appears here once it is loaded","As tuas pe\u00e7as de reserva aparecem aqui depois de carregadas","Piece","Pe\u00e7a","Scraps","Sucata","Market","Mercado","Do","Fazer","None of your # piece fits these filters","A tua # pe\u00e7a n\u00e3o cabe nestes filtros","None of your # pieces fit these filters","Nenhuma das tuas # pe\u00e7as cabe nestes filtros","stats unknown","atributos desconhecidos","won","ganha","in your bag","na tua mochila","added","juntada por ti","# attack","# de ataque","#% crit","#% de cr\u00edtico","#% crit damage","#% de dano cr\u00edtico","#% precision","#% de precis\u00e3o","#% dodge","#% de esquiva","# armor","# de armadura","Scraps now: #, worth # coins","Sucata agora: #, vale # moedas","Sell it only above #","S\u00f3 a vendas acima de #","Too few recent sales have known stats to compare, so the market price is an average or the one set in Settings","H\u00e1 poucas vendas recentes com atributos conhecidos para comparar, por isso o pre\u00e7o de mercado \u00e9 uma m\u00e9dia ou o das Defini\u00e7\u00f5es","Too few recent sales have stats like these, so the market price is an average or the one set in Settings","H\u00e1 poucas vendas recentes com atributos parecidos, por isso o pre\u00e7o de mercado \u00e9 uma m\u00e9dia ou o das Defini\u00e7\u00f5es","Check it in the game first","Confirma primeiro no jogo","No price is known for this piece","N\u00e3o se conhece o pre\u00e7o desta pe\u00e7a","Take off the list","Tirar da lista","In coins. Market is what new pieces with the same stats last sold for. Tap a piece to see those sales, or to take it off the list. Tap a column to sort by it","Em moedas. Mercado \u00e9 por quanto se venderam pe\u00e7as novas com os mesmos atributos. Toca numa pe\u00e7a para veres essas vendas ou para a tirares da lista. Toca numa coluna para ordenar por ela","In coins","Em moedas","Market is what new pieces with the same stats last sold for","Mercado \u00e9 por quanto se venderam pe\u00e7as novas com os mesmos atributos","Tap a piece to see those sales, or to take it off the list","Toca numa pe\u00e7a para veres essas vendas ou para a tirares da lista","Tap a column to sort by it","Toca numa coluna para ordenar por ela","Click a piece to see those sales, or to take it off the list. Click a column to sort by it","Clica numa pe\u00e7a para veres essas vendas ou para a tirares da lista. Clica numa coluna para ordenar por ela","Click a piece to see those sales, or to take it off the list","Clica numa pe\u00e7a para veres essas vendas ou para a tirares da lista","Click a column to sort by it","Clica numa coluna para ordenar por ela","Prices with ~ are estimates, so check those in the game when the two numbers are close","Os pre\u00e7os com ~ s\u00e3o estimativas, por isso confirma-os no jogo quando os dois n\u00fameros s\u00e3o pr\u00f3ximos","Market tax is not counted","O imposto de mercado n\u00e3o est\u00e1 contado","Only spare pieces at 100% durability","S\u00f3 pe\u00e7as de reserva com 100% de durabilidade","# worn or equipped piece is left out","# pe\u00e7a usada ou equipada fica de fora","# worn or equipped pieces are left out","# pe\u00e7as usadas ou equipadas ficam de fora","Without an API key the app only sees the prizes you win from now on. Take off what you sell, scrap or use, and add the rest below","Sem uma chave API, a app s\u00f3 v\u00ea os pr\u00e9mios que ganhares a partir de agora. Tira o que venderes, desmanchares ou usares, e junta o resto em baixo","Without an API key the app only sees the prizes you win from now on","Sem uma chave API, a app s\u00f3 v\u00ea os pr\u00e9mios que ganhares a partir de agora","Take off what you sell, scrap or use, and add the rest below","Tira o que venderes, desmanchares ou usares, e junta o resto em baixo","From # of your records, read at *","De # dos teus registos, lidos \u00e0s *","There are more records than the app reads, so old pieces may be missing","H\u00e1 mais registos do que a app l\u00ea, por isso podem faltar pe\u00e7as antigas","# did not say which piece they were about","# n\u00e3o diziam de que pe\u00e7a eram","Check the list against your bag: the records do not show if you have used a spare piece since, so take those off","Compara a lista com a tua mochila: os registos n\u00e3o mostram se j\u00e1 usaste uma pe\u00e7a de reserva, por isso tira essas","Read my records again","Ler os meus registos outra vez","Last sales with the same stats: *","\u00daltimas vendas com os mesmos atributos: *","Only one recent sale has the same stats: *","S\u00f3 uma venda recente tem os mesmos atributos: *","No recent sale has exactly these stats","Nenhuma venda recente tem exatamente estes atributos","The closest: *","As mais pr\u00f3ximas: *","Market is the middle one","Mercado \u00e9 o valor do meio","Flip: deal checker","Revenda: ver neg\u00f3cio","War Era's public data does not list gear that is for sale. Find a piece in the game's market, then check its price here","Os dados p\u00fablicos do War Era n\u00e3o mostram o equipamento \u00e0 venda. Procura uma pe\u00e7a no mercado do jogo e v\u00ea aqui se o pre\u00e7o compensa","War Era's public data does not list gear that is for sale","Os dados p\u00fablicos do War Era n\u00e3o mostram o equipamento \u00e0 venda","Find a piece in the game's market, then check its price here","Procura uma pe\u00e7a no mercado do jogo e v\u00ea aqui se o pre\u00e7o compensa","Open this piece in the market","Abrir esta pe\u00e7a no mercado","No app can open the game's site","Nenhuma app consegue abrir o site do jogo","Flip: buy below","Revenda: comprar abaixo de","Flip: missed bargains","Revenda: pechinchas perdidas","Prices are still loading","Os pre\u00e7os ainda est\u00e3o a carregar","BUY","COMPRAR","MAYBE","TALVEZ","SKIP","PASSAR","It costs as much as it is worth, or more","Custa tanto como vale, ou mais","Even as scraps it brings #, so # more than you pay","Mesmo como sucata rende #, ou seja, mais # do que pagas","Selling it on may bring #","Revender pode render #","You earn this only by selling it on. As scraps it brings #","S\u00f3 ganhas isto se a revenderes. Como sucata rende #","You earn this only by selling it on","S\u00f3 ganhas isto se a revenderes","As scraps it brings #","Como sucata rende #","The market price is an estimate, so look at the sales below first. As scraps it brings #","O pre\u00e7o de mercado \u00e9 uma estimativa, por isso v\u00ea primeiro as vendas em baixo. Como sucata rende #","The market price is an estimate, so look at the sales below first","O pre\u00e7o de mercado \u00e9 uma estimativa, por isso v\u00ea primeiro as vendas em baixo","*: buy below # (its scraps)","*: comprar abaixo de # (a sucata)","*: buy below # (what it sells for)","*: comprar abaixo de # (o que rende \u00e0 venda)","Scraps: #","Sucata: #","Without an API key only the scrap value is known. Add one in Settings to compare with sales","Sem uma chave API s\u00f3 se sabe o valor da sucata. Junta uma nas Defini\u00e7\u00f5es para comparar com vendas","Without an API key only the scrap value is known","Sem uma chave API s\u00f3 se sabe o valor da sucata","Add one in Settings to compare with sales","Junta uma nas Defini\u00e7\u00f5es para comparar com vendas","Reading its sales\u2026","A ler as vendas desta pe\u00e7a\u2026","Type its stats to compare with sales","Escreve os atributos para comparar com vendas","Too few recent sales are close to these stats, so only the scraps count","H\u00e1 poucas vendas recentes com atributos pr\u00f3ximos, por isso s\u00f3 conta a sucata","About # are sold a day, with any stats","Vendem-se cerca de # por dia, com quaisquer atributos","Any piece","Qualquer pe\u00e7a","Buy below","Abaixo de","At 100% durability, any piece cheaper than this earns by scrapping it. Scraps at #, the best offer from buyers. The game shows prices with your country's market tax in them, so compare with the price you see","Com 100% de durabilidade, qualquer pe\u00e7a mais barata do que isto d\u00e1 lucro em sucata. Sucata a #, a melhor oferta dos compradores. O jogo mostra os pre\u00e7os j\u00e1 com o imposto de mercado do teu pa\u00eds, por isso compara com o pre\u00e7o que v\u00eas","At 100% durability, any piece cheaper than this earns by scrapping it","Com 100% de durabilidade, qualquer pe\u00e7a mais barata do que isto d\u00e1 lucro em sucata","Scraps at #, the best offer from buyers","Sucata a #, a melhor oferta dos compradores","The game shows prices with your country's market tax in them, so compare with the price you see","O jogo mostra os pre\u00e7os j\u00e1 com o imposto de mercado do teu pa\u00eds, por isso compara com o pre\u00e7o que v\u00eas","This needs an API key, which you can add in Settings","Isto precisa de uma chave API, que podes juntar nas Defini\u00e7\u00f5es","Sales read for # of 36 pieces so far","Vendas lidas de # de 36 pe\u00e7as at\u00e9 agora","No recent sale was below what the piece was worth","Nenhuma venda recente ficou abaixo do valor da pe\u00e7a","Pieces that sold for less than they were worth. Watch the top ones in the market","Pe\u00e7as vendidas por menos do que valiam. Fica atento \u00e0s primeiras no mercado","Pieces that sold for less than they were worth","Pe\u00e7as vendidas por menos do que valiam","Watch the top ones in the market","Fica atento \u00e0s primeiras no mercado","# of # sales in # h","# de # vendas em # h","# of # sales in # days","# de # vendas em # dias","each, average","cada, em m\u00e9dia","sold for #","vendida por #","worth # as scraps","valia # em sucata","worth # on the market","valia # no mercado","Show fewer","Mostrar menos","Show all #","Mostrar os #","Show all # traits","Mostrar os # tra\u00e7os","Worth is the scraps at the price when read, or the middle price of at least three other sales with the same stats. Tap a piece for its best ones. These are already sold, and other players look for them too","O valor \u00e9 a sucata ao pre\u00e7o da altura, ou o pre\u00e7o do meio de pelo menos tr\u00eas outras vendas com os mesmos atributos. Toca numa pe\u00e7a para veres as melhores. Estas j\u00e1 foram vendidas, e outros jogadores tamb\u00e9m as procuram","Worth is the scraps at the price when read, or the middle price of at least three other sales with the same stats","O valor \u00e9 a sucata ao pre\u00e7o da altura, ou o pre\u00e7o do meio de pelo menos tr\u00eas outras vendas com os mesmos atributos","Tap a piece for its best ones","Toca numa pe\u00e7a para veres as melhores","These are already sold, and other players look for them too","Estas j\u00e1 foram vendidas, e outros jogadores tamb\u00e9m as procuram","Click a piece for its best ones","Clica numa pe\u00e7a para veres as melhores","Case #","Caixa #","Case1","Caixa 1","Case2","Caixa 2","Case 1","Caixa 1","Case 2","Caixa 2","Sells for","Vende-se por","common #%","comum #%","uncommon #%","incomum #%","rare #%","raro #%","epic #%","\u00e9pico #%","legendary #%","lend\u00e1rio #%","mythic #%","m\u00edtico #%","Crafting","Fabrico","Crafting costs appear here once they are loaded","Os custos de fabrico aparecem aqui depois de carregados","Random craft","Fabrico aleat\u00f3rio","Cost","Custo","Sells","Vende","Gain","Ganho","# coins","# moedas","# sold a day","# vendidas por dia","Choosing the *: gains #","Escolher *: ganha #","Choosing the *: loses #","Escolher *: perde #","A random craft gives the weapon 30% of the time and each other piece 14%","Um fabrico aleat\u00f3rio d\u00e1 a arma 30% das vezes e cada outra pe\u00e7a 14%","Add an API key in Settings to see real prices and sales a day","Junta uma chave API nas Defini\u00e7\u00f5es para veres pre\u00e7os reais e vendas por dia","No battles yet today","Hoje ainda n\u00e3o h\u00e1 batalhas","Battles you fight in are logged here from now on. Prizes are added when a round or battle ends","As batalhas em que lutares ficam registadas aqui a partir de agora. Os pr\u00e9mios juntam-se quando a ronda ou a batalha acaba","Battles you fight in are logged here from now on","As batalhas em que lutares ficam registadas aqui a partir de agora","Prizes are added when a round or battle ends","Os pr\u00e9mios juntam-se quando a ronda ou a batalha acaba","Won","Ganho","Spent","Gasto","# battle, # hit, # damage, # health","# batalha, # hit, # de dano, # de vida","# battle, # hits, # damage, # health","# batalha, # hits, # de dano, # de vida","# battles, # hits, # damage, # health","# batalhas, # hits, # de dano, # de vida","# battles, # hit, # damage, # health","# batalhas, # hit, # de dano, # de vida","# coins a hit, # for each 1,000 damage","# moedas por hit, # por cada 1000 de dano","# coins a hit","# moedas por hit","# common","# comum","# uncommon","# incomum","# rare","# raro","# epic","# \u00e9pico","# legendary","# lend\u00e1rio","# mythic","# m\u00edtico","Bounty and contract money","Recompensas e contratos","# battle with nothing won","# batalha sem nada ganho","# battles with nothing won","# batalhas sem nada ganho","Battle","Batalha","# damage","# de dano","still open","ainda aberta","Spent is ammo and gear wear when you hit. Won is at today's prices. Health is not priced, because it refills","Gasto \u00e9 muni\u00e7\u00e3o e desgaste quando bates. Ganho est\u00e1 aos pre\u00e7os de hoje. A vida n\u00e3o tem pre\u00e7o, porque recupera","Spent is ammo and gear wear when you hit","Gasto \u00e9 muni\u00e7\u00e3o e desgaste quando bates","Won is at today's prices","Ganho est\u00e1 aos pre\u00e7os de hoje","Health is not priced, because it refills","A vida n\u00e3o tem pre\u00e7o, porque recupera","*, level #","*, n\u00edvel #","Your figures appear here once they are loaded","Os teus n\u00fameros aparecem aqui depois de carregados","Net worth","Patrim\u00f3nio","Money","Dinheiro","Factories","F\u00e1bricas","Goods and gear","Bens e equipamento","Goods","Bens","Cases opened","Caixas abertas","Wealth rank #   Damage rank #   Level rank #","Posi\u00e7\u00e3o: riqueza #   dano #   n\u00edvel #","Wealth rank #","Posi\u00e7\u00e3o em riqueza #","Damage rank #","Posi\u00e7\u00e3o em dano #","Level rank #","Posi\u00e7\u00e3o em n\u00edvel #","Since you joined # day ago, on average # coins of worth, # damage and # XP a day","Desde que entraste h\u00e1 # dia, em m\u00e9dia # moedas de patrim\u00f3nio, # de dano e # XP por dia","Since you joined # days ago, on average # coins of worth, # damage and # XP a day","Desde que entraste h\u00e1 # dias, em m\u00e9dia # moedas de patrim\u00f3nio, # de dano e # XP por dia","Bars","Barras","Energy","Energia","Hunger","Fome","Full, losing # an hour","Cheia, a perder # por hora","Full *","Cheia *","full * or sooner","cheio * ou antes","at *","\u00e0s *","* at *","* \u00e0s *","* at about *","* por volta das *","never","nunca","No change in # min","Sem mudan\u00e7a em # min","No change in # h","Sem mudan\u00e7a em # h","# in # min","# em # min","# in # h","# em # h","The graph starts with your first reading today and fills in from here, because the game does not give past figures. It needs a second reading to draw anything","O gr\u00e1fico come\u00e7a com a tua primeira leitura de hoje e vai-se enchendo, porque o jogo n\u00e3o d\u00e1 n\u00fameros antigos. Precisa de uma segunda leitura para desenhar alguma coisa","The graph starts with your first reading today and fills in from here, because the game does not give past figures","O gr\u00e1fico come\u00e7a com a tua primeira leitura de hoje e vai-se enchendo, porque o jogo n\u00e3o d\u00e1 n\u00fameros antigos","It needs a second reading to draw anything","Precisa de uma segunda leitura para desenhar alguma coisa","No readings in this range yet","Ainda n\u00e3o h\u00e1 leituras neste per\u00edodo","# coins in this range","# moedas neste per\u00edodo","# damage in this range","# de dano neste per\u00edodo","# XP in this range","# XP neste per\u00edodo","# works in this range","# trabalhos neste per\u00edodo","# coins in this range, about # a day","# moedas neste per\u00edodo, cerca de # por dia","# damage in this range, about # a day","# de dano neste per\u00edodo, cerca de # por dia","# XP in this range, about # a day","# XP neste per\u00edodo, cerca de # por dia","# works in this range, about # a day","# trabalhos neste per\u00edodo, cerca de # por dia","Net worth counts money, factories, goods and gear, so spending on food or ammo and price changes move it too","O patrim\u00f3nio conta dinheiro, f\u00e1bricas, bens e equipamento, por isso gastos em comida ou muni\u00e7\u00e3o e mudan\u00e7as de pre\u00e7o tamb\u00e9m o mexem","Running total","Acumulado","The line adds everything up from the start of the range","A linha soma tudo desde o in\u00edcio do per\u00edodo","Tap the graph to read a value","Toca no gr\u00e1fico para leres um valor","Click the graph to read a value","Clica no gr\u00e1fico para leres um valor","Income graph","Gr\u00e1fico de ganhos","Net worth graph","Gr\u00e1fico de patrim\u00f3nio","Damage graph","Gr\u00e1fico de dano","XP graph","Gr\u00e1fico de XP","Works graph","Gr\u00e1fico de trabalhos","Highest #","M\u00e1ximo #","High #, low #","M\u00e1ximo #, m\u00ednimo #","Price alerts","Alertas de pre\u00e7o","Good to watch","Produto a vigiar","Goes above","Passa acima de","Goes below","Desce abaixo de","Price to be told at","Pre\u00e7o para o aviso","Add alert","Juntar alerta","Type a price first","Escreve primeiro um pre\u00e7o","Pick a good and a price, and the app tells you when the market gets there","Escolhe um produto e um pre\u00e7o, e a app avisa-te quando o mercado l\u00e1 chegar","* above #","* acima de #","* below #","* abaixo de #","Now #","Agora #","Told you, waiting for it to move back","J\u00e1 avisei, \u00e0 espera que volte atr\u00e1s","Remove","Remover","Trainer","Treinador","Which training card is worth most. The game's public data does not show employees, so copy the numbers from the Train screen","Que carta de treino vale mais. Os dados p\u00fablicos do jogo n\u00e3o mostram os empregados, por isso copia os n\u00fameros do ecr\u00e3 de treino","Which training card is worth most","Que carta de treino vale mais","The game's public data does not show employees, so copy the numbers from the Train screen","Os dados p\u00fablicos do jogo n\u00e3o mostram os empregados, por isso copia os n\u00fameros do ecr\u00e3 de treino","Production","Produ\u00e7\u00e3o","Bonus %","B\u00f3nus %","Pay x","Sal\u00e1rio x","Happy","Felicidade","Luck","Sorte","Age","Idade","Coworkers","Colegas","Sessions","Sess\u00f5es","This needs your factories and prices, which are still loading","Isto precisa das tuas f\u00e1bricas e dos pre\u00e7os, que ainda est\u00e3o a carregar","Where they will work","Onde vai trabalhar","* (*, engine #)","* (*, motor #)","*, engine #, storage #","*, motor #, armaz\u00e9m #","Tap to change the factory","Toca para mudar a f\u00e1brica","Click to change the factory","Clica para mudar a f\u00e1brica","There is no price for this good yet","Ainda n\u00e3o h\u00e1 pre\u00e7o para este produto","Earns # and costs #, so # a day for you","Rende # e custa #, ou seja, # por dia para ti","Common cards, best first","Cartas comuns, melhores primeiro","Uncommon cards, best first","Cartas incomuns, melhores primeiro","Rare cards, best first","Cartas raras, melhores primeiro","Epic cards, best first","Cartas \u00e9picas, melhores primeiro","Legendary cards, best first","Cartas lend\u00e1rias, melhores primeiro","Coins a day, compared with no card. Pick the highest one in your hand","Moedas por dia, em compara\u00e7\u00e3o com nenhuma carta. Escolhe a mais alta da tua m\u00e3o","Coins a day, compared with no card","Moedas por dia, em compara\u00e7\u00e3o com nenhuma carta","Pick the highest one in your hand","Escolhe a mais alta da tua m\u00e3o","Traits, best first","Tra\u00e7os, melhores primeiro","Tap the traits named on your cards","Toca nos tra\u00e7os que aparecem nas tuas cartas","Click the traits named on your cards","Clica nos tra\u00e7os que aparecem nas tuas cartas","* (chosen)","* (escolhido)","*, # coins a day","*, # moedas por dia","*, # coins a day, chosen","*, # moedas por dia, escolhido","Estimates, averaged until they turn 65, a day being a year. Traits with a condition count as if it holds. Luck, toolboxes and recruits have no price here","Estimativas, em m\u00e9dia at\u00e9 aos 65 anos, em que um dia \u00e9 um ano. Os tra\u00e7os com uma condi\u00e7\u00e3o contam como se ela se cumprisse. Sorte, caixas de ferramentas e recrutas n\u00e3o t\u00eam pre\u00e7o aqui","Estimates, averaged until they turn 65, a day being a year","Estimativas, em m\u00e9dia at\u00e9 aos 65 anos, em que um dia \u00e9 um ano","Traits with a condition count as if it holds","Os tra\u00e7os com uma condi\u00e7\u00e3o contam como se ela se cumprisse","Luck, toolboxes and recruits have no price here","Sorte, caixas de ferramentas e recrutas n\u00e3o t\u00eam pre\u00e7o aqui","My factories","As minhas f\u00e1bricas","Your factories appear here once they are loaded","As tuas f\u00e1bricas aparecem aqui depois de carregadas","# a day","# por dia","*, engine #. Storage # of #, full: the engine has stopped","*, motor #. Armaz\u00e9m # de #, cheio: o motor parou","*, engine #","*, motor #","Storage # of #, full: the engine has stopped","Armaz\u00e9m # de #, cheio: o motor parou","Storage # of #, full * or sooner","Armaz\u00e9m # de #, cheio * ou antes","* earns # more a day","* rende mais # por dia","Changing costs about # coins and pays back in # day","Mudar custa cerca de # moedas e paga-se em # dia","Changing costs about # coins and pays back in # days","Mudar custa cerca de # moedas e paga-se em # dias","Keep it","Deixa estar","* earns only # more a day","* rende s\u00f3 mais # por dia","All engines: about # coins a day. Your own work and your employees add to this. Wages, tax and employee bonuses are not counted, and changing a good may reset those bonuses","Todos os motores: cerca de # moedas por dia. O teu trabalho e os teus empregados somam a isto. Sal\u00e1rios, impostos e b\u00f3nus de empregados n\u00e3o est\u00e3o contados, e mudar de produto pode apagar esses b\u00f3nus","All engines: about # coins a day","Todos os motores: cerca de # moedas por dia","Your own work and your employees add to this","O teu trabalho e os teus empregados somam a isto","Wages, tax and employee bonuses are not counted, and changing a good may reset those bonuses","Sal\u00e1rios, impostos e b\u00f3nus de empregados n\u00e3o est\u00e3o contados, e mudar de produto pode apagar esses b\u00f3nus","What to make","O que produzir","Prices appear here once they are loaded","Os pre\u00e7os aparecem aqui depois de carregados","Good","Produto","Per work","Por trab.","Vs raw","Vs mat.","raw","mat.","# work","# trabalho","Sells for #, costs #","Vende-se por #, custa #","* earns # per work","* rende # por trabalho","Per work is what one point of work earns after buying ingredients. Vs raw divides the price by the full cost: above 1.000, the finished good beats making its raw material. Tap a finished good for its recipe. Wages, tax and employee bonuses are not counted","Por trab. \u00e9 o que rende um ponto de trabalho depois de comprar os ingredientes. Vs mat. divide o pre\u00e7o pelo custo total: acima de 1,000, o produto rende mais do que a mat\u00e9ria-prima. Toca num produto para veres a receita. Sal\u00e1rios, impostos e b\u00f3nus de empregados n\u00e3o est\u00e3o contados","Per work is what one point of work earns after buying ingredients","Por trab. \u00e9 o que rende um ponto de trabalho depois de comprar os ingredientes","Vs raw divides the price by the full cost: above 1.000, the finished good beats making its raw material","Vs mat. divide o pre\u00e7o pelo custo total: acima de 1,000, o produto rende mais do que a mat\u00e9ria-prima","Tap a finished good for its recipe","Toca num produto para veres a receita","Wages, tax and employee bonuses are not counted","Sal\u00e1rios, impostos e b\u00f3nus de empregados n\u00e3o est\u00e3o contados","Click a finished good for its recipe","Clica num produto para veres a receita","Iron","Ferro","Steel","A\u00e7o","Limestone","Calc\u00e1rio","Concrete","Bet\u00e3o","Lead","Chumbo","Wood","Madeira","Paper","Papel","Fish","Peixe","Cooked fish","Peixe cozinhado","Steak","Bife","Livestock","Gado","Bread","P\u00e3o","Grain","Cereal","Petroleum","Petr\u00f3leo","Oil","\u00d3leo","Light ammo","Muni\u00e7\u00e3o leve","Ammo","Muni\u00e7\u00e3o","Heavy ammo","Muni\u00e7\u00e3o pesada","Mysterious plant","Planta misteriosa","Pill","Comprimido","# iron","# ferro","# steel","# a\u00e7o","# limestone","# calc\u00e1rio","# concrete","# bet\u00e3o","# lead","# chumbo","# wood","# madeira","# fish","# peixe","# livestock","# gado","# grain","# cereal","# petroleum","# petr\u00f3leo","# mysterious plant","# planta misteriosa","On Production","Na Produ\u00e7\u00e3o","Lower pay","Sal\u00e1rio mais baixo","On Production, less the session it uses up","Na Produ\u00e7\u00e3o, menos a sess\u00e3o que gasta","A better next hand","Uma pr\u00f3xima m\u00e3o melhor","#% chance, on Production","#% de hip\u00f3tese, na Produ\u00e7\u00e3o","Into Production. Needs 3 in the stat it comes from, which loses 2","Para a Produ\u00e7\u00e3o. Precisa de 3 no atributo de origem, que perde 2","Into Production","Para a Produ\u00e7\u00e3o","Needs 3 in the stat it comes from, which loses 2","Precisa de 3 no atributo de origem, que perde 2","One more day before they retire","Mais um dia antes de se reformar","Cannot be moved or fired for 10 days","N\u00e3o pode ser movido nem despedido durante 10 dias","Less the bad trait. Tap that trait below","Menos o tra\u00e7o mau. Toca nesse tra\u00e7o em baixo","Less the bad trait","Menos o tra\u00e7o mau","Tap that trait below","Toca nesse tra\u00e7o em baixo","Click that trait below","Clica nesse tra\u00e7o em baixo","On Production, with the bad trait you chose","Na Produ\u00e7\u00e3o, com o tra\u00e7o mau que escolheste","Both workers, if they are alike","Os dois trabalhadores, se forem parecidos","An average new hand","Uma m\u00e3o nova m\u00e9dia","Tap the bad trait below","Toca no tra\u00e7o mau em baixo","Click the bad trait below","Clica no tra\u00e7o mau em baixo","Without the bad trait you chose","Sem o tra\u00e7o mau que escolheste","More sessions, at about # each. Each also costs 10 energy","Mais sess\u00f5es, a cerca de # cada. Cada uma tamb\u00e9m custa 10 de energia","More sessions, at about # each","Mais sess\u00f5es, a cerca de # cada","Each also costs 10 energy","Cada uma tamb\u00e9m custa 10 de energia","Tap its trait below","Toca no tra\u00e7o em baixo","Click its trait below","Clica no tra\u00e7o em baixo","The trait you chose","O tra\u00e7o que escolheste","Tap both traits below","Toca nos dois tra\u00e7os em baixo","Click both traits below","Clica nos dois tra\u00e7os em baixo","One trait chosen. Tap the other too","Um tra\u00e7o escolhido. Toca tamb\u00e9m no outro","One trait chosen","Um tra\u00e7o escolhido","Tap the other too","Toca tamb\u00e9m no outro","Click the other too","Clica tamb\u00e9m no outro","The traits you chose","Os tra\u00e7os que escolheste","Tap the bad traits below","Toca nos tra\u00e7os maus em baixo","Click the bad traits below","Clica nos tra\u00e7os maus em baixo","Without the bad traits you chose","Sem os tra\u00e7os maus que escolheste","Drill #","Treino #","Negotiation #","Negocia\u00e7\u00e3o #","Cram #","Maratona #","Double down","Dobrar a aposta","Long shot #","Tiro no escuro #","Retrain #","Reconverter #","Health kick","Vida saud\u00e1vel","Intensive drill #","Treino intensivo #","Long contract #","Contrato longo #","Cut corners #","Atalhos #","Study buddy #","Parceiro de estudo #","Reroll","Nova m\u00e3o","Rehab","Reabilita\u00e7\u00e3o","Wild card","Carta ao acaso","Second wind #","Segundo f\u00f4lego #","New habit","Novo h\u00e1bito","Two new habits","Dois novos h\u00e1bitos","Clean slate","Folha limpa","Talks to Machines","Fala com M\u00e1quinas","Quick Study","Aprende Depressa","Veteran","Veterano","Diamond in the Rough","Diamante em Bruto","Late Bloomer","Talento Tardio","Early Bloomer","Talento Precoce","Modest","Modesto","Stockpiler","Acumulador","Salvager","Recuperador","Lucky Charm","Amuleto da Sorte","Recruiter","Recrutador","Old Friends","Velhos Amigos","Girl Power","Poder Feminino","Band of Brothers","Irm\u00e3os de Armas","Specialist","Especialista","Craftsman","Artes\u00e3o","Laborer","Oper\u00e1rio","Patriot","Patriota","Expat","Expatriado","Statist","Estatista","Loyal","Leal","Anchor","\u00c2ncora","Scavenger","Respigador","Gambler","Jogador de Sorte","Xenophobe","Xen\u00f3fobo","Bully","Rufia","Envious","Invejoso","Nemesis","N\u00e9mesis","Misandrist","Mis\u00e2ndrico","Misogynist","Mis\u00f3gino","Claustrophobe","Claustrof\u00f3bico","Creature of Habit","Animal de H\u00e1bitos","Burnout","Esgotamento","Worn Out","Desgastado","Homesick","Saudoso","Tax-shy","Foge aos Impostos","Greedy","Ganancioso","Climber","Carreirista","Flight Risk","Risco de Fuga","Only when working alone","S\u00f3 quando trabalha sozinho","Doubles the engine, alone only","Duplica o motor, s\u00f3 se estiver sozinho","Reaches the 20% for one good twice as fast","Chega aos 20% de um produto duas vezes mais depressa","+20% after 30 days in one factory","+20% ao fim de 30 dias na mesma f\u00e1brica","+2 for every 10 years past 40","+2 por cada 10 anos depois dos 40","+6 until 40, then less","+6 at\u00e9 aos 40, depois menos","15% less pay","Menos 15% de sal\u00e1rio","Only helps when storage is full","S\u00f3 ajuda quando o armaz\u00e9m est\u00e1 cheio","+3 Luck to coworkers, not in coins","+3 de Sorte aos colegas, n\u00e3o conta em moedas","Beside their friend","Ao lado do amigo","Women, for each female coworker","Mulheres, por cada colega mulher","Men, for each male coworker","Homens, por cada colega homem","While making their good","Enquanto faz o seu produto","+3 on manufactured goods, -1 on raw ones","+3 em produtos fabricados, -1 em mat\u00e9rias-primas","+3 on raw goods, -1 on manufactured ones","+3 em mat\u00e9rias-primas, -1 em produtos fabricados","In their homeland","No seu pa\u00eds","Working abroad","A trabalhar no estrangeiro","With employee tax at 20% or more","Com imposto de empregados de 20% ou mais","Half the happiness losses","Metade das perdas de felicidade","Never quits, but -50% below 30 happiness","Nunca se demite, mas -50% abaixo de 30 de felicidade","Twice the toolboxes, which are not in coins","O dobro das caixas de ferramentas, que n\u00e3o contam em moedas","+3 Luck, which is not in coins","+3 de Sorte, que n\u00e3o conta em moedas","With a foreign coworker","Com um colega estrangeiro","+2, but -10 happiness for coworkers, taken as similar workers","+2, mas -10 de felicidade para os colegas, contados como trabalhadores iguais","For each better-paid coworker","Por cada colega mais bem pago","Beside their nemesis","Ao lado do rival","Women, for each male coworker","Mulheres, por cada colega homem","Men, for each female coworker","Homens, por cada colega mulher","Until storage is level 3","At\u00e9 o armaz\u00e9m ser de n\u00edvel 3","-30% for 3 days after each move","-30% durante 3 dias depois de cada mudan\u00e7a","-1 to all stats every 20 days, up to 3","-1 em todos os atributos a cada 20 dias, at\u00e9 3","-2 for every 10 years past 50","-2 por cada 10 anos depois dos 50","20% more pay","Mais 20% de sal\u00e1rio","Pay rises every week","O sal\u00e1rio sobe todas as semanas","Quits below 50 happiness","Demite-se abaixo de 50 de felicidade","You dropped to place # in the league","Desceste para o lugar # na liga","To be * again: *","Para voltares ao *: *","* may pass you in the league","* pode passar-te na liga","At both paces, *","Ao ritmo dos dois, *","They are # damage behind your place #","Est\u00e1 a # de dano do teu lugar #","Your * is in danger","Pr\u00e9mio em perigo: *","At this pace you lose it at about *","A este ritmo, perde-lo por volta das *","closes * at the earliest","fecha \u00e0s * no m\u00ednimo","You lost the *","Perdeste o pr\u00e9mio: *","No prize that good is left in reach","J\u00e1 n\u00e3o h\u00e1 um pr\u00e9mio t\u00e3o bom ao teu alcance","* again: *","* outra vez: *","You are first","Est\u00e1s em primeiro","* would move you up # place","* faziam-te subir # lugar","* would move you up # places","* faziam-te subir # lugares","* is full","* cheia","* are full","* cheias","* is almost full","* quase cheia","* are almost full","* quase cheias","* and *","* e *","* and * and *","*, * e *","* fills at *","* enche \u00e0s *","After that you lose # an hour","Depois disso perdes # por hora","* is full and its engine has stopped","* est\u00e1 cheia e o motor parou","* fills by *","* enche at\u00e9 \u00e0s *","A factory's storage is nearly full","O armaz\u00e9m de uma f\u00e1brica est\u00e1 quase cheio","# factories are nearly full","# f\u00e1bricas est\u00e3o quase cheias","* is at #","* est\u00e1 a #","You asked to know when it goes above #","Pediste para saber quando passasse acima de #","You asked to know when it goes below #","Pediste para saber quando descesse abaixo de #","* now beats *","* j\u00e1 rende mais do que *","Per work: * #, * #","Por trabalho: * #, * #","Changing a factory costs # concrete, about # coins","Mudar uma f\u00e1brica custa # de bet\u00e3o, cerca de # moedas","No better prize within your hit limit","N\u00e3o h\u00e1 pr\u00e9mio melhor dentro do teu limite de hits","if the battle ends","se a batalha acabar","closes in about # min (*)","fecha em cerca de # min (*)","You won't have the health for a hit by then without food","At\u00e9 l\u00e1 n\u00e3o ter\u00e1s vida para um hit sem comida","You'll have health for about # hit by then, roughly # damage","At\u00e9 l\u00e1 ter\u00e1s vida para cerca de # hit, mais ou menos # de dano","You'll have health for about # hits by then, roughly # damage","At\u00e9 l\u00e1 ter\u00e1s vida para cerca de # hits, mais ou menos # de dano","Battles and prizes","Batalhas e pr\u00e9mios","Bars, storage and prices","Barras, armaz\u00e9ns e pre\u00e7os","Open the app to start","Abre a app para come\u00e7ar","No snipe pays right now","Agora nenhum snipe compensa","Read *","Lido \u00e0s *","# hit (# damage)","# hit (# de dano)","# hits (# damage)","# hits (# de dano)","* \u25bc","* \u25bc","# (*)","# (*)","* \u25b2","* \u25b2","Sell now or wait","Vender j\u00e1 ou esperar","Good to sell","Produto a vender","How many","Quantidade","How many you want to sell","Quantos queres vender","Read the market now","Ler o mercado agora","Reading the market\u2026","A ler o mercado\u2026","Could not read the market: *","N\u00e3o foi poss\u00edvel ler o mercado: *","Type how many you have. The app then reads who is buying now, and tells you whether a sell order is worth the wait","Escreve quantos tens. A app l\u00ea quem est\u00e1 a comprar agora e diz-te se vale a pena esperar com uma ordem de venda","Type how many you have","Escreve quantos tens","The app then reads who is buying now, and tells you whether a sell order is worth the wait","A app l\u00ea quem est\u00e1 a comprar agora e diz-te se vale a pena esperar com uma ordem de venda","Nobody is buying this now, so only a sell order can work","Ningu\u00e9m est\u00e1 a comprar isto agora, por isso s\u00f3 d\u00e1 com uma ordem de venda","SELL NOW","VENDE J\u00c1","PLACE AN ORDER","P\u00d5E UMA ORDEM","With an order","Com uma ordem","Difference","Diferen\u00e7a","Buyers want only # of your # now. Both totals are for that many","Os compradores s\u00f3 querem # dos teus # agora. Os dois totais s\u00e3o para essa quantidade","Buyers want only # of your # now","Os compradores s\u00f3 querem # dos teus # agora","Both totals are for that many","Os dois totais s\u00e3o para essa quantidade","Buyers want only # of your # now, in the 100 best orders the game lists","Os compradores s\u00f3 querem # dos teus # agora, nas 100 melhores ordens que o jogo mostra","Now: # each","Agora: # cada","Now: from # down to #, on average # each","Agora: de # at\u00e9 #, em m\u00e9dia # cada","Order: # each. That would be the cheapest offer, so it sells first until someone goes lower","Ordem: # cada. Seria a oferta mais barata, por isso vende primeiro at\u00e9 algu\u00e9m baixar mais","Order: # each","Ordem: # cada","That would be the cheapest offer, so it sells first until someone goes lower","Seria a oferta mais barata, por isso vende primeiro at\u00e9 algu\u00e9m baixar mais","Order: # each, beside # already offered at that price","Ordem: # cada, ao lado de # j\u00e1 \u00e0 venda a esse pre\u00e7o","Order: # each, beside at least # already offered at that price","Ordem: # cada, ao lado de pelo menos # j\u00e1 \u00e0 venda a esse pre\u00e7o","At the latest pace, that takes at least *","Ao ritmo mais recente, isso demora pelo menos *","Waiting would bring only #% more, and the price can fall meanwhile","Esperar s\u00f3 renderia mais #%, e o pre\u00e7o pode descer entretanto","Waiting would bring #% more, if the price holds","Esperar renderia mais #%, se o pre\u00e7o se mantiver","Buyers","Compradores","Sellers","Vendedores","There are no orders for this good now","Agora n\u00e3o h\u00e1 ordens para este produto","All players trade about # a day, judged from the last *","Todos os jogadores juntos trocam cerca de # por dia, a julgar pelos \u00faltimos *","# minute","# minuto","# minutes","# minutos","With an API key the app can also say how long an order may take","Com uma chave da API, a app tamb\u00e9m pode dizer quanto tempo uma ordem pode demorar","Read at *. Orders change all the time, so check the price in the game before you sell","Lido \u00e0s *. As ordens est\u00e3o sempre a mudar, por isso confirma o pre\u00e7o no jogo antes de venderes","Orders change all the time, so check the price in the game before you sell","As ordens est\u00e3o sempre a mudar, por isso confirma o pre\u00e7o no jogo antes de venderes","Money diary","Di\u00e1rio de moedas","Yesterday","Ontem","Donations","Doa\u00e7\u00f5es","Article tips","Gorjetas de artigos","Application fees","Taxas de candidatura","Wages","Sal\u00e1rios","Other","Outros","Coins in and out, day by day, from your own records. This needs an API key, which you can add in Settings","Moedas que entram e saem, dia a dia, segundo os teus registos. Isto precisa de uma chave da API, que podes adicionar nas Defini\u00e7\u00f5es","Coins in and out, day by day, from your own records","Moedas que entram e saem, dia a dia, segundo os teus registos","The game refuses your API key. Add it again in Settings","O jogo recusa a tua chave da API. Adiciona-a outra vez nas Defini\u00e7\u00f5es","The game refuses your API key","O jogo recusa a tua chave da API","Add it again in Settings","Adiciona-a outra vez nas Defini\u00e7\u00f5es","Reading your money records","A ler os teus registos de moedas","Could not read your money records: *","N\u00e3o foi poss\u00edvel ler os teus registos de moedas: *","No coins came in or went out in this time","N\u00e3o entraram nem sa\u00edram moedas neste per\u00edodo","From","Origem","In","Entrou","Out","Saiu","Left","Saldo","Sold #, on average for # each","Vendidos #, em m\u00e9dia a # cada","Bought #, on average for # each","Comprados #, em m\u00e9dia a # cada","The app has your records only since *, so earlier coins are missing here","A app s\u00f3 tem os teus registos desde *, por isso faltam aqui as moedas anteriores","# record could not be read and is left out","# registo n\u00e3o foi lido e ficou de fora","# records could not be read and are left out","# registos n\u00e3o foram lidos e ficaram de fora","Tap a good to see how many you sold and bought, and the average price. Coins from missions, battles and level-ups are not in these records. What you paid for gear and scraps you still have counts as out, so a single day can look worse than it was","Toca num produto para ver quantos vendeste e compraste, e o pre\u00e7o m\u00e9dio. As moedas de miss\u00f5es, batalhas e subidas de n\u00edvel n\u00e3o est\u00e3o nestes registos. O que pagaste por equipamento e sucata que ainda tens conta como sa\u00edda, por isso um dia sozinho pode parecer pior do que foi","Tap a good to see how many you sold and bought, and the average price","Toca num produto para ver quantos vendeste e compraste, e o pre\u00e7o m\u00e9dio","Coins from missions, battles and level-ups are not in these records","As moedas de miss\u00f5es, batalhas e subidas de n\u00edvel n\u00e3o est\u00e3o nestes registos","What you paid for gear and scraps you still have counts as out, so a single day can look worse than it was","O que pagaste por equipamento e sucata que ainda tens conta como sa\u00edda, por isso um dia sozinho pode parecer pior do que foi","Read my money records again","Ler outra vez os meus registos de moedas","# hours","# horas","Click a good to see how many you sold and bought, and the average price","Clica num produto para ver quantos vendeste e compraste, e o pre\u00e7o m\u00e9dio","My accounts","As minhas contas","Capital","Capital","Ledger","Raz\u00e3o","Goods made and sold","Produtos feitos e vendidos","Prizes sold","Pr\u00e9mios vendidos","Flips and resales","Flips e revendas","Tips and wages","Gorjetas e sal\u00e1rios","Food, ammo and pills","Comida, muni\u00e7\u00f5es e p\u00edlulas","Gear worn out","Equipamento gasto","Gifts","Ofertas","Wages and fees paid","Sal\u00e1rios e taxas pagos","Expenses","Gastos","No income or expenses in this time","Sem rendimentos nem gastos neste per\u00edodo","Turned into things you own","Transformado em coisas tuas","Put in: # steel","Investido: # de a\u00e7o","Put in: # concrete","Investido: # de bet\u00e3o","Put in: # steel + # concrete","Investido: # de a\u00e7o + # de bet\u00e3o","Together, your profit","Em conjunto, o teu lucro","Steel and concrete put into a factory are an investment, not an expense. Gear and goods count at what you paid, and become a gain or a loss when you sell, scrap or wear them out. What your factories make and battles give counts as income when sold","A\u00e7o e bet\u00e3o metidos numa f\u00e1brica s\u00e3o um investimento, n\u00e3o um gasto. Equipamento e produtos contam pelo que pagaste, e passam a ganho ou perda quando os vendes, desfazes ou gastas. O que as tuas f\u00e1bricas fazem e as batalhas d\u00e3o conta como rendimento quando \u00e9 vendido","Steel and concrete put into a factory are an investment, not an expense","A\u00e7o e bet\u00e3o metidos numa f\u00e1brica s\u00e3o um investimento, n\u00e3o um gasto","Gear and goods count at what you paid, and become a gain or a loss when you sell, scrap or wear them out","Equipamento e produtos contam pelo que pagaste, e passam a ganho ou perda quando os vendes, desfazes ou gastas","What your factories make and battles give counts as income when sold","O que as tuas f\u00e1bricas fazem e as batalhas d\u00e3o conta como rendimento quando \u00e9 vendido","The game does not say when you upgraded, so steel counts as put in when you bought it, up to what your factories hold","O jogo n\u00e3o diz quando fizeste melhorias, por isso o a\u00e7o conta como investido quando o compraste, at\u00e9 ao que as tuas f\u00e1bricas t\u00eam","What you own now","O que tens agora","Own capital","Capital pr\u00f3prio","Debts","D\u00edvidas","Why it changed","Porque mudou","The app has no reading of your wealth from the start of this time, so it cannot compare yet","A app n\u00e3o tem nenhuma leitura da tua riqueza do in\u00edcio deste per\u00edodo, por isso ainda n\u00e3o pode comparar","Own capital at the start","Capital pr\u00f3prio no in\u00edcio","Profit in the books","Lucro nas contas","Not in the books","Fora das contas","Own capital at the end","Capital pr\u00f3prio no fim","The game has no loans, so all you own is your own capital. The game values it at today's prices. Not in the books: coins from missions, battles and level-ups, changes in prices, prizes and goods not sold on the day you got them, and wear on gear you still use","O jogo n\u00e3o tem empr\u00e9stimos, por isso tudo o que tens \u00e9 capital pr\u00f3prio. O jogo avalia-o aos pre\u00e7os de hoje. Fora das contas: moedas de miss\u00f5es, batalhas e subidas de n\u00edvel, mudan\u00e7as de pre\u00e7o, pr\u00e9mios e produtos que n\u00e3o vendeste no dia em que os recebeste, e o desgaste do equipamento que ainda usas","The game has no loans, so all you own is your own capital","O jogo n\u00e3o tem empr\u00e9stimos, por isso tudo o que tens \u00e9 capital pr\u00f3prio","The game values it at today's prices","O jogo avalia-o aos pre\u00e7os de hoje","Not in the books: coins from missions, battles and level-ups, changes in prices, prizes and goods not sold on the day you got them, and wear on gear you still use","Fora das contas: moedas de miss\u00f5es, batalhas e subidas de n\u00edvel, mudan\u00e7as de pre\u00e7o, pr\u00e9mios e produtos que n\u00e3o vendeste no dia em que os recebeste, e o desgaste do equipamento que ainda usas","Account","Conta","Debit","D\u00e9bito","Credit","Cr\u00e9dito","Total","Total","Debit is where value went, credit is where it came from. Every entry has both, so the totals are always equal. Buying steel is a debit to goods and a credit to coins. Upgrading a factory with it is a debit to factories and a credit to goods","O d\u00e9bito \u00e9 para onde foi o valor, o cr\u00e9dito \u00e9 de onde veio. Cada lan\u00e7amento tem os dois, por isso os totais s\u00e3o sempre iguais. Comprar a\u00e7o \u00e9 um d\u00e9bito em produtos e um cr\u00e9dito em moedas. Melhorar uma f\u00e1brica com ele \u00e9 um d\u00e9bito em f\u00e1bricas e um cr\u00e9dito em produtos","Debit is where value went, credit is where it came from","O d\u00e9bito \u00e9 para onde foi o valor, o cr\u00e9dito \u00e9 de onde veio","Every entry has both, so the totals are always equal","Cada lan\u00e7amento tem os dois, por isso os totais s\u00e3o sempre iguais","Buying steel is a debit to goods and a credit to coins","Comprar a\u00e7o \u00e9 um d\u00e9bito em produtos e um cr\u00e9dito em moedas","Upgrading a factory with it is a debit to factories and a credit to goods","Melhorar uma f\u00e1brica com ele \u00e9 um d\u00e9bito em f\u00e1bricas e um cr\u00e9dito em produtos","Only coins that moved, whatever they were for. Tap a good to see how many you sold and bought, and the average price. Coins from missions, battles and level-ups are not in these records","S\u00f3 moedas que se mexeram, fosse para o que fosse. Toca num produto para ver quantos vendeste e compraste, e o pre\u00e7o m\u00e9dio. As moedas de miss\u00f5es, batalhas e subidas de n\u00edvel n\u00e3o est\u00e3o nestes registos","Only coins that moved, whatever they were for","S\u00f3 moedas que se mexeram, fosse para o que fosse","Compared since *, the first day with a reading of your wealth","Comparado desde *, o primeiro dia com uma leitura da tua riqueza","Hits count your damage bonus for the side named with it, such as your unit, alliance and orders. One hit can still be about 10% more or less","Os hits contam com o teu b\u00f3nus de dano para o lado indicado, como o da tua unidade, alian\u00e7a e ordens. Um hit pode ainda assim dar cerca de 10% a mais ou a menos","Hits count your damage bonus for the side named with it, such as your unit, alliance and orders","Os hits contam com o teu b\u00f3nus de dano para o lado indicado, como o da tua unidade, alian\u00e7a e ordens","One hit can still be about 10% more or less","Um hit pode ainda assim dar cerca de 10% a mais ou a menos","Your damage: *","O teu dano: *","#% for *","#% por *","#%","#%","For you about # damage, with the #% of your unit's headquarters. Each battle adds its own bonus to that","Para ti, cerca de # de dano, com os #% do quartel-general da tua unidade. Cada batalha junta a isso o seu pr\u00f3prio b\u00f3nus","For you about # damage, with the #% of your unit's headquarters","Para ti, cerca de # de dano, com os #% do quartel-general da tua unidade","Each battle adds its own bonus to that","Cada batalha junta a isso o seu pr\u00f3prio b\u00f3nus","My country and allies","O meu pa\u00eds e aliados","World","Mundo","No open battle has your country or an ally in it right now","Agora nenhuma batalha aberta tem o teu pa\u00eds ou um aliado","No prize within # hits fits your health and filters right now","Agora nenhum pr\u00e9mio at\u00e9 # hits cabe na tua vida e nos teus filtros","Only prizes within # hits are read and shown. Change that under Most hits I will spend in Settings. How often they are read is also there","S\u00f3 se leem e mostram pr\u00e9mios at\u00e9 # hits. Muda isso em M\u00e1ximo de hits que gasto, nas Defini\u00e7\u00f5es. A frequ\u00eancia das leituras tamb\u00e9m est\u00e1 l\u00e1","Only prizes within # hits are read and shown","S\u00f3 se leem e mostram pr\u00e9mios at\u00e9 # hits","Change that under Most hits I will spend in Settings","Muda isso em M\u00e1ximo de hits que gasto, nas Defini\u00e7\u00f5es","How often they are read is also there","A frequ\u00eancia das leituras tamb\u00e9m est\u00e1 l\u00e1","Best hours to trade","Melhores horas para negociar","Sales are read once an hour from now on. The hours fill in while the app is open or loads in the background","A partir de agora as vendas leem-se uma vez por hora. As horas preenchem-se enquanto a app est\u00e1 aberta ou carrega em segundo plano","Sales are read once an hour from now on","A partir de agora as vendas leem-se uma vez por hora","The hours fill in while the app is open or loads in the background","As horas preenchem-se enquanto a app est\u00e1 aberta ou carrega em segundo plano","Missed bargains an hour, by your time of day. Tap a bar to read it","Pechinchas perdidas por hora, na tua hora local. Toca numa barra para a leres","Missed bargains an hour, by your time of day","Pechinchas perdidas por hora, na tua hora local","Tap a bar to read it","Toca numa barra para a leres","Missed bargains an hour, by your time of day. Click a bar to read it","Pechinchas perdidas por hora, na tua hora local. Clica numa barra para a leres","Click a bar to read it","Clica numa barra para a leres","# an hour","# por hora","worth # coins","valem # moedas","#% of them","#% delas","Seen # of 24 hours so far","Vistas # de 24 horas at\u00e9 agora","It gets better with every day. Hours with no bar had no bargain or are not seen yet","Melhora a cada dia. As horas sem barra n\u00e3o tiveram pechinchas ou ainda n\u00e3o foram vistas","It gets better with every day","Melhora a cada dia","Hours with no bar had no bargain or are not seen yet","As horas sem barra n\u00e3o tiveram pechinchas ou ainda n\u00e3o foram vistas","Sales read for # of # pieces so far","Vendas lidas de # de # pe\u00e7as at\u00e9 agora","My employees","Os meus empregados","Paste your employees here to see what each earns and who to train first. You can also fill in the Trainer below and tap Save as employee","Cola aqui os teus empregados para veres quanto cada um rende e quem treinar primeiro. Tamb\u00e9m podes preencher o Treinador abaixo e tocar em Guardar empregado","Paste your employees here to see what each earns and who to train first","Cola aqui os teus empregados para veres quanto cada um rende e quem treinar primeiro","You can also fill in the Trainer below and tap Save as employee","Tamb\u00e9m podes preencher o Treinador abaixo e tocar em Guardar empregado","Paste your employees here to see what each earns and who to train first. You can also fill in the Trainer below and click Save as employee","Cola aqui os teus empregados para veres quanto cada um rende e quem treinar primeiro. Tamb\u00e9m podes preencher o Treinador abaixo e clicar em Guardar empregado","You can also fill in the Trainer below and click Save as employee","Tamb\u00e9m podes preencher o Treinador abaixo e clicar em Guardar empregado","Employees","Empregados","Profit a day","Lucro por dia","Sessions left","Sess\u00f5es por usar","Trained","Treinado","a session, # left","por sess\u00e3o, faltam #","*, # a day","*, # por dia","Those who gain most from a session come first. Tap one to open them in the Trainer. The app cannot read employees from the game, so paste them again after a training","Primeiro os que mais ganham com uma sess\u00e3o. Toca num para o abrires no Treinador. A app n\u00e3o consegue ler os empregados do jogo, por isso cola-os de novo depois de um treino","Those who gain most from a session come first","Primeiro os que mais ganham com uma sess\u00e3o","Tap one to open them in the Trainer","Toca num para o abrires no Treinador","The app cannot read employees from the game, so paste them again after a training","A app n\u00e3o consegue ler os empregados do jogo, por isso cola-os de novo depois de um treino","Those who gain most from a session come first. Click one to open them in the Trainer. The app cannot read employees from the game, so paste them again after a training","Primeiro os que mais ganham com uma sess\u00e3o. Clica num para o abrires no Treinador. A app n\u00e3o consegue ler os empregados do jogo, por isso cola-os de novo depois de um treino","Click one to open them in the Trainer","Clica num para o abrires no Treinador","# employee works in a factory the app does not know, or its prices are still loading","# empregado trabalha numa f\u00e1brica que a app n\u00e3o conhece, ou os pre\u00e7os ainda est\u00e3o a carregar","# employees work in a factory the app does not know, or its prices are still loading","# empregados trabalham numa f\u00e1brica que a app n\u00e3o conhece, ou os pre\u00e7os ainda est\u00e3o a carregar","The game no longer accepts your API key. Make a new one in the game and add it in Settings","O jogo j\u00e1 n\u00e3o aceita a tua chave API. Cria uma nova no jogo e adiciona-a nas Defini\u00e7\u00f5es","The game no longer accepts your API key","O jogo j\u00e1 n\u00e3o aceita a tua chave API","Make a new one in the game and add it in Settings","Cria uma nova no jogo e adiciona-a nas Defini\u00e7\u00f5es","Their name","O nome dele","Save as employee","Guardar empregado","Remove employee","Tirar empregado","An employee with the same name is replaced","Um empregado com o mesmo nome \u00e9 substitu\u00eddo","Save","Guardar","Type their name first","Escreve primeiro o nome","Could not save that","N\u00e3o deu para guardar","Tap an employee in the list first","Toca primeiro num empregado da lista","Click an employee in the list first","Clica primeiro num empregado da lista","* is off your list","* saiu da tua lista","Production from traits","Produ\u00e7\u00e3o dos tra\u00e7os","Handy","Habilidoso","While holding a tool","Com uma ferramenta na m\u00e3o","Improviser","Improvisador","While holding no tool","Sem nenhuma ferramenta","Foreman","Encarregado","+9 happiness for each coworker, taken as similar workers","+9 de felicidade por cada colega, contados como trabalhadores iguais","Comic","C\u00f3mico","-1 Production, but +10 happiness for each coworker","-1 de Produ\u00e7\u00e3o, mas +10 de felicidade por cada colega","Mentor","Mentor","-1 Production, but +2 for each weaker coworker. Counted as if all are","-1 de Produ\u00e7\u00e3o, mas +2 por cada colega mais fraco. Conta como se todos fossem","-1 Production, but +2 for each weaker coworker","-1 de Produ\u00e7\u00e3o, mas +2 por cada colega mais fraco","Counted as if all are","Conta como se todos fossem","Nationalist","Nacionalista","When at least half the coworkers share their nationality","Quando pelo menos metade dos colegas s\u00e3o da mesma nacionalidade","Cosmopolitan","Cosmopolita","+2 for each foreign nationality beside them, up to 4","+2 por cada nacionalidade estrangeira ao lado, at\u00e9 4","Loner","Solit\u00e1rio","Doubles their work, alone only","Duplica o trabalho, s\u00f3 quando est\u00e1 sozinho","Sociable","Soci\u00e1vel","+25% for each coworker, up to 50%. Unhappy alone","+25% por cada colega, at\u00e9 50%. Infeliz sozinho","+25% for each coworker, up to 50%","+25% por cada colega, at\u00e9 50%","Unhappy alone","Infeliz sozinho","Rival","Rival","+3 while a coworker makes more, -1 at the top","+3 enquanto um colega produz mais, -1 no topo","Prima Donna","Prima-dona","While paid more than every coworker, or else 10 less happiness","Enquanto ganha mais do que todos os colegas, sen\u00e3o menos 10 de felicidade","Sweethearts","Namorados","Beside their sweetheart. Comes only from an office romance","Ao lado do seu par. S\u00f3 vem de um romance no trabalho","Beside their sweetheart","Ao lado do seu par","Comes only from an office romance","S\u00f3 vem de um romance no trabalho","Jinx","Azarento","-2 Luck for coworkers, not in coins","-2 de Sorte aos colegas, n\u00e3o conta em moedas","Paste employees","Colar empregados","Load your name there and open Economy, Workforce. Select all the text, copy it, and tap Paste employees here","Carrega l\u00e1 o teu nome e abre Economy, Workforce. Seleciona todo o texto, copia-o e toca aqui em Colar empregados","Load your name there and open Economy, Workforce","Carrega l\u00e1 o teu nome e abre Economy, Workforce","Select all the text, copy it, and tap Paste employees here","Seleciona todo o texto, copia-o e toca aqui em Colar empregados","Load your name there and open Economy, Workforce. Select all the text, copy it, and click Paste employees here","Carrega l\u00e1 o teu nome e abre Economy, Workforce. Seleciona todo o texto, copia-o e clica aqui em Colar empregados","Select all the text, copy it, and click Paste employees here","Seleciona todo o texto, copia-o e clica aqui em Colar empregados","No employees found","Nenhum empregado encontrado","Open the simulator, load your name, and go to Economy, Workforce. Then select all the text on that page, copy it, and come back here","Abre o simulador, carrega o teu nome e vai a Economy, Workforce. Depois seleciona todo o texto dessa p\u00e1gina, copia-o e volta aqui","Open the simulator, load your name, and go to Economy, Workforce","Abre o simulador, carrega o teu nome e vai a Economy, Workforce","Then select all the text on that page, copy it, and come back here","Depois seleciona todo o texto dessa p\u00e1gina, copia-o e volta aqui","Save these employees?","Guardar estes empregados?","Found # employee","Encontrado # empregado","Found # employees","Encontrados # empregados","# recognised from your list","# reconhecidos da tua lista","New: *","Novos: *","The copy has no names, ages or luck, so tap each new one and fill those in","A c\u00f3pia n\u00e3o traz nomes, idades nem sorte, por isso toca em cada um dos novos e preenche isso","The copy has no names, ages or luck, so click each new one and fill those in","A c\u00f3pia n\u00e3o traz nomes, idades nem sorte, por isso clica em cada um dos novos e preenche isso","No longer there: *","J\u00e1 l\u00e1 n\u00e3o est\u00e3o: *","Could not read that text","N\u00e3o deu para ler esse texto","Your factories and prices are still loading. Try again in a moment","As tuas f\u00e1bricas e pre\u00e7os ainda est\u00e3o a carregar. Tenta de novo daqui a pouco","Your factories and prices are still loading","As tuas f\u00e1bricas e pre\u00e7os ainda est\u00e3o a carregar","Try again in a moment","Tenta de novo daqui a pouco","The browser did not allow reading what you copied. Allow it for this site and try again","O browser n\u00e3o deixou ler o que copiaste. Permite-o para este site e tenta de novo","Allow it for this site and try again","Permite-o para este site e tenta de novo","New at * #","Novo em * #","Update while the app is open","Atualizar com a app aberta","How often battles and prizes are read by themselves. Coming back to the app before that reads only your health. Press Refresh before you snipe, because prizes move. Alerts keep their own checks","De quanto em quanto tempo as batalhas e os pr\u00e9mios s\u00e3o lidos sozinhos. Voltar \u00e0 app antes disso l\u00ea s\u00f3 a tua vida. Carrega em Atualizar antes de atacar, porque os pr\u00e9mios mudam. Os alertas t\u00eam as suas pr\u00f3prias verifica\u00e7\u00f5es","How often battles and prizes are read by themselves","De quanto em quanto tempo as batalhas e os pr\u00e9mios s\u00e3o lidos sozinhos","Coming back to the app before that reads only your health","Voltar \u00e0 app antes disso l\u00ea s\u00f3 a tua vida","Press Refresh before you snipe, because prizes move","Carrega em Atualizar antes de atacar, porque os pr\u00e9mios mudam","Alerts keep their own checks","Os alertas t\u00eam as suas pr\u00f3prias verifica\u00e7\u00f5es","Never","Nunca","Check now","Ver agora","Checking","A ver","Just checked","Visto agora","Read only this battle again","Ler de novo s\u00f3 esta batalha","Checking one battle","A ver uma batalha","That battle is over","Essa batalha acabou","Could not check that battle: *","N\u00e3o deu para ver essa batalha: *","Lost, still open to win back","Perdido, ainda d\u00e1 para recuperar","LOST","PERDIDO","LIKELY LOST","TALVEZ PERDIDO","Lost by *","Perdido at\u00e9 \u00e0s *","It is out of reach now","Agora est\u00e1 fora de alcance","To win it back: # damage, # hit","Para recuperar: # de dano, # hit","To win it back: # damage, # hits","Para recuperar: # de dano, # hits","It was to be lost at about * and has not been read since","Ia perder-se por volta das * e n\u00e3o foi lido desde ent\u00e3o","You lost the * here by *","Perdeste aqui: *, at\u00e9 \u00e0s *","Health now","Vida agora","To spend","A gastar","The whole plan uses # health","O plano todo usa # de vida","You have enough now","J\u00e1 tens que chegue","You have # now and get # an hour, so each prize says from when you can go for it","Tens # agora e ganhas # por hora, por isso cada pr\u00e9mio diz a partir de quando podes ir","from *","desde as *","Tabs","Separadores","Simple","Simples","Simple shows only Snipes, Battles, Growth and Settings. Nothing is deleted, and alerts stay as you set them","Simples mostra s\u00f3 Snipes, Batalhas, Perfil e Defini\u00e7\u00f5es. Nada \u00e9 apagado e os alertas ficam como os puseste","Simple shows only Snipes, Battles, Growth and Settings","Simples mostra s\u00f3 Snipes, Batalhas, Perfil e Defini\u00e7\u00f5es","Nothing is deleted, and alerts stay as you set them","Nada \u00e9 apagado e os alertas ficam como os puseste","Snipe profit, added up","Lucro dos snipes, somado","Snipe profit over time","Lucro dos snipes ao longo do tempo","Predicted and real","Previsto e real","This fills in from your next fights: the damage the app expected beside what you did, and which prizes you held really came","Enche-se com os teus pr\u00f3ximos combates: o dano que a app esperava ao lado do que fizeste, e que pr\u00e9mios teus vieram mesmo","A hit was predicted at # damage and did #, #% more, over # hit","Previa-se # de dano por hit e deste #, mais #%, em # hit","A hit was predicted at # damage and did #, #% more, over # hits","Previa-se # de dano por hit e deste #, mais #%, em # hits","A hit was predicted at # damage and did #, #% less, over # hit","Previa-se # de dano por hit e deste #, menos #%, em # hit","A hit was predicted at # damage and did #, #% less, over # hits","Previa-se # de dano por hit e deste #, menos #%, em # hits","A hit was predicted at # damage and did #, the same, over # hits","Previa-se # de dano por hit e deste #, igual, em # hits","Crits and misses make this jump until about 50 hits","Cr\u00edticos e falhas fazem isto saltar at\u00e9 uns 50 hits","Prizes last shown as SAFE","Pr\u00e9mios vistos como SEGURO","Prizes last shown as WATCH","Pr\u00e9mios vistos como ATEN\u00c7\u00c3O","Prizes last shown as DANGER","Pr\u00e9mios vistos como PERIGO","# of # came","vieram # de #","predicted #","previsto #","predicted # for # of the hits","previsto # para # dos hits","predicted # for # of them","previsto # para # deles","Staff","Staff","Total cost","Custo total","Cost not known yet","Custo ainda n\u00e3o conhecido","Cost # coins, spent","Custou # moedas, gastas","Cost # coins, so +# if you keep it","Custou # moedas, ou seja +# se o mantiveres","Cost # coins, so -# if you keep it","Custou # moedas, ou seja -# se o mantiveres","Cost is the ammo and gear wear of your hits. A round prize carries its round's hits, and a battle prize the rest. When one battle gives you both, they share that round's cost","O custo \u00e9 a muni\u00e7\u00e3o e o desgaste dos teus hits. Um pr\u00e9mio de ronda leva os hits dessa ronda, e um de batalha leva o resto. Quando uma batalha te d\u00e1 os dois, dividem o custo dessa ronda","Cost is the ammo and gear wear of your hits","O custo \u00e9 a muni\u00e7\u00e3o e o desgaste dos teus hits","A round prize carries its round's hits, and a battle prize the rest","Um pr\u00e9mio de ronda leva os hits dessa ronda, e um de batalha leva o resto","When one battle gives you both, they share that round's cost","Quando uma batalha te d\u00e1 os dois, dividem o custo dessa ronda","Coworkers can train twice a day, not in coins","Os colegas podem treinar duas vezes por dia, sem valor em moedas","One free scout a day, as if Management were 5 higher. Not in coins","Uma procura gr\u00e1tis por dia, como se Management fosse 5 mais alto. Sem valor em moedas","One free scout a day, as if Management were 5 higher","Uma procura gr\u00e1tis por dia, como se Management fosse 5 mais alto","Not in coins","Sem valor em moedas","+1 to one stat every 10 days in one factory, up to 4. Counted as Production","+1 num atributo a cada 10 dias na mesma f\u00e1brica, at\u00e9 4. Contado como Produ\u00e7\u00e3o","+1 to one stat every 10 days in one factory, up to 4","+1 num atributo a cada 10 dias na mesma f\u00e1brica, at\u00e9 4","Counted as Production","Contado como Produ\u00e7\u00e3o","Finds toolboxes while storage is full","Encontra caixas de ferramentas com o armaz\u00e9m cheio","-1% for each 1% of employee tax, up to 30%. Shown for 10%","-1% por cada 1% de imposto dos empregados, at\u00e9 30%. Mostrado para 10%","-1% for each 1% of employee tax, up to 30%","-1% por cada 1% de imposto dos empregados, at\u00e9 30%","Shown for 10%","Mostrado para 10%","+2 to a random stat and a random trait, bad 3 times in 10","+2 num atributo ao acaso e um tra\u00e7o ao acaso, mau 3 em cada 10 vezes","Keep or replace","Manter ou trocar","Replace","Trocar","Keep","Manter","Below average","Abaixo da m\u00e9dia","Paste your employees first","Cola primeiro os teus empregados","Brings # a day from now on, a recruit #","Rende # por dia daqui para a frente, um recruta #","#% of hands better","#% s\u00e3o melhores","Replace: at least 9 in 10 hands of three hold somebody who brings more over a whole career. Below average: more than half do, so replace only for a candidate you really like","Trocar: pelo menos 9 em cada 10 m\u00e3os de tr\u00eas t\u00eam algu\u00e9m que rende mais numa carreira inteira. Abaixo da m\u00e9dia: mais de metade t\u00eam, por isso troca s\u00f3 por um candidato de que gostes mesmo","Replace: at least 9 in 10 hands of three hold somebody who brings more over a whole career","Trocar: pelo menos 9 em cada 10 m\u00e3os de tr\u00eas t\u00eam algu\u00e9m que rende mais numa carreira inteira","Below average: more than half do, so replace only for a candidate you really like","Abaixo da m\u00e9dia: mais de metade t\u00eam, por isso troca s\u00f3 por um candidato de que gostes mesmo","Traits that cannot go with theirs are left out","Os tra\u00e7os que n\u00e3o podem ir com os deles ficam de fora","* (has it)","* (j\u00e1 tem)","Counted for both: every training session left, the energy it costs at what your own work earns, traits that change with age or days here, what coworkers gain or lose, and the 20% for one good that grows over 20 days. A recruit takes over the same tool. Recruits are dealt as the game does with your Management, and hiring is counted like one session","Contado para os dois: cada sess\u00e3o de treino por fazer, a energia que custa ao que o teu trabalho rende, os tra\u00e7os que mudam com a idade ou os dias aqui, o que os colegas ganham ou perdem, e os 20% de um bem que crescem em 20 dias. Um recruta fica com a mesma ferramenta. Os recrutas saem como no jogo com o teu Management, e contratar conta como uma sess\u00e3o","Counted for both: every training session left, the energy it costs at what your own work earns, traits that change with age or days here, what coworkers gain or lose, and the 20% for one good that grows over 20 days","Contado para os dois: cada sess\u00e3o de treino por fazer, a energia que custa ao que o teu trabalho rende, os tra\u00e7os que mudam com a idade ou os dias aqui, o que os colegas ganham ou perdem, e os 20% de um bem que crescem em 20 dias","A recruit takes over the same tool","Um recruta fica com a mesma ferramenta","Recruits are dealt as the game does with your Management, and hiring is counted like one session","Os recrutas saem como no jogo com o teu Management, e contratar conta como uma sess\u00e3o","Of that, # through coworkers","Disso, # atrav\u00e9s dos colegas","Not in the figure: *","Fora da conta: *","Tap, and set in the Trainer which stat Diamond in the Rough gives","Toca e diz no Treinador que atributo d\u00e1 o Diamante em Bruto","Click, and set in the Trainer which stat Diamond in the Rough gives","Clica e diz no Treinador que atributo d\u00e1 o Diamante em Bruto","Days in factory","Dias na f\u00e1brica","Diamond in the Rough gives: *","Diamante em Bruto d\u00e1: *","Which stat does it add to?","A que atributo soma?","Not known yet","Ainda n\u00e3o sei","Happiness","Felicidade","Firing is for good. Hiring is free, and a new hand of three costs 10 energy. Not counted: coworkers are unhappy for a while after somebody is fired. Estimates, so look at the candidates before you let anyone go","Despedir \u00e9 definitivo. Contratar \u00e9 gr\u00e1tis, e uma nova m\u00e3o de tr\u00eas custa 10 de energia. N\u00e3o contado: os colegas ficam infelizes algum tempo depois de um despedimento. S\u00e3o estimativas, por isso v\u00ea os candidatos antes de mandares algu\u00e9m embora","Firing is for good","Despedir \u00e9 definitivo","Hiring is free, and a new hand of three costs 10 energy","Contratar \u00e9 gr\u00e1tis, e uma nova m\u00e3o de tr\u00eas custa 10 de energia","Not counted: coworkers are unhappy for a while after somebody is fired","N\u00e3o contado: os colegas ficam infelizes algum tempo depois de um despedimento","Estimates, so look at the candidates before you let anyone go","S\u00e3o estimativas, por isso v\u00ea os candidatos antes de mandares algu\u00e9m embora","From traits","De tra\u00e7os","Days here","Dias aqui","Specialized %","Especializ. %","Sex","Sexo","Sex: *","Sexo: *","Woman","Mulher","Man","Homem","Works in: *","Trabalha: *","Where do they work?","Onde trabalha?","Their own country","No seu pa\u00eds","Abroad","No estrangeiro","Some traits of coworkers depend on these two","Alguns tra\u00e7os dos colegas dependem destes dois","+9 happiness for each coworker","+9 de felicidade por cada colega","+2, but -10 happiness for coworkers","+2, mas -10 de felicidade para os colegas","You and a coworker, on average","Este e um colega, em m\u00e9dia","Coworkers counted: *","Colegas contados: *","Coworkers are not counted, because this factory does not have that many saved employees","Os colegas n\u00e3o contam, porque esta f\u00e1brica n\u00e3o tem tantos trabalhadores guardados","Build","Build","What for","Para qu\u00ea","Best build","Melhor build","Me","Eu","Another player","Outro jogador","Goal","Objetivo","Most profit","Mais lucro","Budget","Or\u00e7amento","Change","Mudar","Both","Ambos","Skills","Habilidades","Max gear","M\u00e1x.","Pill?","P\u00edlula?","Whichever","Tanto faz","Yes","Sim","No","N\u00e3o","Battle bonus %","B\u00f3nus batalha %","Fights a day","Lutas por dia","Budget a day","Or\u00e7am. por dia","Budget finds the most damage for a day that loses no more than the coins above. With 0 the day has to pay for itself","O Or\u00e7amento procura o maior dano num dia que n\u00e3o perca mais do que as moedas acima. Com 0 o dia tem de se pagar a si pr\u00f3prio","Budget finds the most damage for a day that loses no more than the coins above","O Or\u00e7amento procura o maior dano num dia que n\u00e3o perca mais do que as moedas acima","With 0 the day has to pay for itself","Com 0 o dia tem de se pagar a si pr\u00f3prio","Find the best build","Encontrar a melhor build","Name of the player","Nome do jogador","The app reads the public skills and gear of this player","A app l\u00ea as habilidades e o equipamento p\u00fablicos deste jogador","Find","Procurar","Which one?","Qual deles?","Reading skills and gear\u2026","A ler habilidades e equipamento\u2026","Could not read this player. Check your connection and try again","N\u00e3o foi poss\u00edvel ler este jogador. Verifica a liga\u00e7\u00e3o e tenta de novo","Could not read this player","N\u00e3o foi poss\u00edvel ler este jogador","Choose a player first","Escolhe primeiro um jogador","Trying builds\u2026","A experimentar builds\u2026","Level #, # points to place, # in Companies stays","N\u00edvel #, # pontos para distribuir, # em Empresas mant\u00e9m-se","Choose yourself or another player. The app reads their public skills and gear and looks for a better build","Escolhe-te a ti ou a outro jogador. A app l\u00ea as habilidades e o equipamento p\u00fablicos e procura uma build melhor","Choose yourself or another player","Escolhe-te a ti ou a outro jogador","The app reads their public skills and gear and looks for a better build","A app l\u00ea as habilidades e o equipamento p\u00fablicos e procura uma build melhor","Pick what matters to you above and tap Find the best build","Escolhe acima o que te importa e toca em Encontrar a melhor build","Pick what matters to you above and click Find the best build","Escolhe acima o que te importa e clica em Encontrar a melhor build","Now","Agora","Best","Melhor","Precision","Precis\u00e3o","Crit","Cr\u00edtico","Crit damage","Dano cr\u00edtico","Dodge","Esquiva","Loot","Saque","Management","Gest\u00e3o","None","Nada","Com #","Com #","Unc #","Inc #","Rare #","Raro #","Epic #","\u00c9pico #","Leg #","Lend #","Mythic #","M\u00edtico #","Knife #/#","Faca #/#","Gun #/#","Pistola #/#","Rifle #/#","Espingarda #/#","Sniper #/#","Sniper #/#","Tank #/#","Tanque #/#","Jet #/#","Jato #/#","Food","Comida","A day","Por dia","Cases","Caixas","Own work","Trabalho pr\u00f3prio","From cases","Das caixas","Gear prizes","Pr\u00e9mios de equip.","Bounties","Bounties","Gear wear","Desgaste","Ammo, food, pill","Muni\u00e7\u00e3o, comida, comp.","Result","Resultado","Gear wear is counted at market price, also for pieces they won or crafted. What factories earn is not in the result","O desgaste conta ao pre\u00e7o de mercado, tamb\u00e9m nas pe\u00e7as que ganharam ou fabricaram. O que as f\u00e1bricas rendem n\u00e3o entra no resultado","Gear wear is counted at market price, also for pieces they won or crafted","O desgaste conta ao pre\u00e7o de mercado, tamb\u00e9m nas pe\u00e7as que ganharam ou fabricaram","What factories earn is not in the result","O que as f\u00e1bricas rendem n\u00e3o entra no resultado","Prizes and bounties are averages of about 170 finished fights, so a single day can be very different. Small fights are the least certain","Os pr\u00e9mios e as recompensas s\u00e3o m\u00e9dias de cerca de 170 lutas terminadas, por isso um dia pode ser muito diferente. As lutas pequenas s\u00e3o as menos certas","Prizes and bounties are averages of about 170 finished fights, so a single day can be very different","Os pr\u00e9mios e as recompensas s\u00e3o m\u00e9dias de cerca de 170 lutas terminadas, por isso um dia pode ser muito diferente","Small fights are the least certain","As lutas pequenas s\u00e3o as menos certas","Some gear prices are typical ones from January 2027. With an API key in Settings the app uses today's sales","Alguns pre\u00e7os de equipamento s\u00e3o os t\u00edpicos de janeiro de 2027. Com uma chave API nas Defini\u00e7\u00f5es a app usa as vendas de hoje","Some gear prices are typical ones from January 2027","Alguns pre\u00e7os de equipamento s\u00e3o os t\u00edpicos de janeiro de 2027","With an API key in Settings the app uses today's sales","Com uma chave API nas Defini\u00e7\u00f5es a app usa as vendas de hoje","Bounty","Bounties","Open bounties","Bounties abertas","Contracts for units","Contratos para unidades","Bounties appear here once your player is loaded","As bounties aparecem aqui quando o teu jogador estiver carregado","No battle pays a bounty right now","Nenhuma batalha paga bounty neste momento","Every open bounty is against your country or its friends","Todas as bounties abertas s\u00e3o contra o teu pa\u00eds ou os seus amigos","No bounty covers your hits right now","Nenhuma bounty cobre os teus golpes neste momento","1 bounty covers your hits. Go now","1 bounty cobre os teus golpes. Vai agora","1 bounty covers your hits","1 bounty cobre os teus golpes","Go now","Vai agora","# bounties cover your hits. Go for the first one","# bounties cobrem os teus golpes. Vai \u00e0 primeira","# bounties cover your hits","# bounties cobrem os teus golpes","Go for the first one","Vai \u00e0 primeira","A hit costs you # and brings # in cases. Gear prizes come on top","Um golpe custa-te # e traz # em caixas. Os pr\u00e9mios de equipamento s\u00e3o \u00e0 parte","A hit costs you # and brings # in cases","Um golpe custa-te # e traz # em caixas","Gear prizes come on top","Os pr\u00e9mios de equipamento s\u00e3o \u00e0 parte","Per 1K","Por 1K","A hit pays","Por golpe","After costs","Ap\u00f3s custos","For *","Por *","*, your damage +#%","*, o teu dano +#%","*, your damage -#%","*, o teu dano -#%","Against your country or its friends","Contra o teu pa\u00eds ou os seus amigos","No health for a hit now. # hits empty the pool","Sem vida para um golpe agora. # golpes esvaziam o pr\u00e9mio","No health for a hit now","Sem vida para um golpe agora","# hits empty the pool","# golpes esvaziam o pr\u00e9mio","Your # hit now: about # coins. # hits empty the pool","O teu # golpe agora: cerca de # moedas. # golpes esvaziam o pr\u00e9mio","Your # hit now: about # coins","O teu # golpe agora: cerca de # moedas","Your # hits now: about # coins. # hits empty the pool","Os teus # golpes agora: cerca de # moedas. # golpes esvaziam o pr\u00e9mio","Your # hits now: about # coins","Os teus # golpes agora: cerca de # moedas","Everyone on that side takes from the same pool, so a small one can be gone before you arrive. Tap a bounty to open the battle","Todos desse lado tiram do mesmo pr\u00e9mio, por isso um pequeno pode acabar antes de chegares. Toca numa bounty para abrir a batalha","Everyone on that side takes from the same pool, so a small one can be gone before you arrive","Todos desse lado tiram do mesmo pr\u00e9mio, por isso um pequeno pode acabar antes de chegares","Tap a bounty to open the battle","Toca numa bounty para abrir a batalha","Everyone on that side takes from the same pool, so a small one can be gone before you arrive. Click a bounty to open the battle","Todos desse lado tiram do mesmo pr\u00e9mio, por isso um pequeno pode acabar antes de chegares. Clica numa bounty para abrir a batalha","Click a bounty to open the battle","Clica numa bounty para abrir a batalha","# damage for # coins, # per 1K","# de dano por # moedas, # por 1K","# damage for # coins, # per 1K. Only for units with a good reputation","# de dano por # moedas, # por 1K. S\u00f3 para unidades com boa reputa\u00e7\u00e3o","Only for units with a good reputation","S\u00f3 para unidades com boa reputa\u00e7\u00e3o","No contract is up for auction right now","N\u00e3o h\u00e1 contratos em leil\u00e3o neste momento","Could not load the contracts","N\u00e3o foi poss\u00edvel carregar os contratos","Countries auction these to units for 5 to 25 minutes, and the unit must do all of the damage. Bids are made in the game","Os pa\u00edses leiloam-nos a unidades durante 5 a 25 minutos, e a unidade tem de fazer o dano todo. As licita\u00e7\u00f5es fazem-se no jogo","Countries auction these to units for 5 to 25 minutes, and the unit must do all of the damage","Os pa\u00edses leiloam-nos a unidades durante 5 a 25 minutos, e a unidade tem de fazer o dano todo","Bids are made in the game","As licita\u00e7\u00f5es fazem-se no jogo","When a bounty makes your hits pay for themselves","Quando uma bounty faz os teus golpes pagarem-se","Tell me when a bounty makes my hits pay for themselves","Avisar quando uma bounty faz os meus golpes pagarem-se","Bounty for *","Bounty por *","# for 1,000 damage, # coins left","# por 1.000 de dano, restam # moedas","Your # hits would bring about # coins from it","Os teus # golpes renderiam cerca de # moedas dela","Level #, # skill points","N\u00edvel #, # pontos de skill","Most profit: fights for cases and prizes","Mais lucro: luta por caixas e pr\u00e9mios","Most damage: for bounties and contracts","Dano m\u00e1ximo: para bounties e contratos","Mix: #% of the way from most profit to most damage","Misto: #% do caminho entre mais lucro e dano m\u00e1ximo","Most production: no fighting","Mais produ\u00e7\u00e3o: sem lutar","Even: the most damage your income still pays for","Equil\u00edbrio: o maior dano que o teu rendimento ainda paga","Mix: up to #% of the income goes into fighting","Misto: at\u00e9 #% do rendimento vai para a luta","From income to damage","Do rendimento ao dano","Up to","At\u00e9","Keep my factories","Manter f\u00e1bricas","Factories may change","Podem mudar","Bounty per 1K","Bounty por 1K","In War the factories always stay. A bounty of 0.014 is the average of all fights, since many pay none. Put in 0.025 if you only fight where one is open","Em Guerra as f\u00e1bricas ficam sempre. Uma bounty de 0.014 \u00e9 a m\u00e9dia de todas as lutas, porque muitas n\u00e3o pagam nada. P\u00f5e 0.025 se s\u00f3 lutas onde h\u00e1 uma aberta","In War the factories always stay","Em Guerra as f\u00e1bricas ficam sempre","A bounty of 0.014 is the average of all fights, since many pay none","Uma bounty de 0.014 \u00e9 a m\u00e9dia de todas as lutas, porque muitas n\u00e3o pagam nada","Put in 0.025 if you only fight where one is open","P\u00f5e 0.025 se s\u00f3 lutas onde h\u00e1 uma aberta","When to switch","Quando mudar","Compare levels 10 to 50","Comparar n\u00edveis 10 a 50","Trying builds for each level\u2026","A testar builds para cada n\u00edvel\u2026","Finds the best economy, mixed and war build for each level with today's prices, and where one overtakes the other","Encontra a melhor build de economia, mista e de guerra para cada n\u00edvel com os pre\u00e7os de hoje, e onde uma ultrapassa a outra","Stay with an economy build up to level 50","Fica com uma build de economia at\u00e9 ao n\u00edvel 50","Economy build up to about level #","Build de economia at\u00e9 cerca do n\u00edvel #","Mixed build from about level #","Build mista a partir de cerca do n\u00edvel #","War build from about level #","Build de guerra a partir de cerca do n\u00edvel #","Best mix","Misto","In war","Em guerra","Coins a day, factories included. Economy never fights, Best mix is the most profitable of all builds, and War puts every point into fighting but keeps the factories. In war is the share of points the best mix puts into fighting","Moedas por dia, com as f\u00e1bricas. Economia nunca luta, Misto \u00e9 a mais lucrativa de todas as builds, e Guerra p\u00f5e todos os pontos na luta mas mant\u00e9m as f\u00e1bricas. Em guerra \u00e9 a parte dos pontos que o misto p\u00f5e na luta","Coins a day, factories included","Moedas por dia, com as f\u00e1bricas","Economy never fights, Best mix is the most profitable of all builds, and War puts every point into fighting but keeps the factories","Economia nunca luta, Misto \u00e9 a mais lucrativa de todas as builds, e Guerra p\u00f5e todos os pontos na luta mas mant\u00e9m as f\u00e1bricas","In war is the share of points the best mix puts into fighting","Em guerra \u00e9 a parte dos pontos que o misto p\u00f5e na luta","It uses your factories as they are today, and the battle bonus, fights a day and bounty set above. Past level 50 you get mastery points, which favour war","Usa as tuas f\u00e1bricas como est\u00e3o hoje, e o b\u00f3nus de batalha, lutas por dia e bounty definidos acima. Depois do n\u00edvel 50 recebes pontos de mestria, que favorecem a guerra","It uses your factories as they are today, and the battle bonus, fights a day and bounty set above","Usa as tuas f\u00e1bricas como est\u00e3o hoje, e o b\u00f3nus de batalha, lutas por dia e bounty definidos acima","Past level 50 you get mastery points, which favour war","Depois do n\u00edvel 50 recebes pontos de mestria, que favorecem a guerra","Which country","Que pa\u00eds","Compare countries","Comparar pa\u00edses","Reading countries and battles\u2026","A ler pa\u00edses e batalhas\u2026","Compares what this build would earn as a citizen of each country: the free skills of its alliance and the bonus in the five battles that suit it best now","Compara o que esta build ganharia como cidad\u00e3o de cada pa\u00eds: as skills gr\u00e1tis da alian\u00e7a e o b\u00f3nus nas cinco batalhas que mais lhe conv\u00eam agora","Stay in *. No country earns much more","Fica em *. Nenhum pa\u00eds rende muito mais","Stay in *","Fica em *","No country earns much more","Nenhum pa\u00eds rende muito mais","* would earn about # a day more","* renderia cerca de # por dia a mais","+#% in battle, # active","+#% em batalha, # ativos","+#% in battle, # active, at war with yours","+#% em batalha, # ativos, em guerra com o teu","now","agora","Coins a day. A change locks you in for 30 days, and wars, alliances and bonuses change faster than that, so a small lead is not worth a move. Orders of a unit are not counted, and your unit may not take you along","Moedas por dia. Uma mudan\u00e7a prende-te durante 30 dias, e guerras, alian\u00e7as e b\u00f3nus mudam mais depressa, por isso uma pequena vantagem n\u00e3o vale a mudan\u00e7a. As ordens de unidade n\u00e3o contam, e a tua unidade pode n\u00e3o ir contigo","Coins a day","Moedas por dia","A change locks you in for 30 days, and wars, alliances and bonuses change faster than that, so a small lead is not worth a move","Uma mudan\u00e7a prende-te durante 30 dias, e guerras, alian\u00e7as e b\u00f3nus mudam mais depressa, por isso uma pequena vantagem n\u00e3o vale a mudan\u00e7a","Orders of a unit are not counted, and your unit may not take you along","As ordens de unidade n\u00e3o contam, e a tua unidade pode n\u00e3o ir contigo","Companies","Empresas","Needs # more factory. The next one costs about # coins with engine level 3 and room for three","Precisa de mais # f\u00e1brica. A pr\u00f3xima custa cerca de # moedas com motor n\u00edvel 3 e lugar para tr\u00eas","Needs # more factory","Precisa de mais # f\u00e1brica","The next one costs about # coins with engine level 3 and room for three","A pr\u00f3xima custa cerca de # moedas com motor n\u00edvel 3 e lugar para tr\u00eas","Needs # more factories. The next one costs about # coins with engine level 3 and room for three","Precisa de mais # f\u00e1bricas. A pr\u00f3xima custa cerca de # moedas com motor n\u00edvel 3 e lugar para tr\u00eas","Needs # more factories","Precisa de mais # f\u00e1bricas","Of that, fighting","Disso, a luta","Pays from a bounty of","Paga-se com bounty de","The bounty is per 1K damage: from that price on the fighting costs nothing","A bounty \u00e9 por 1K de dano: a partir desse pre\u00e7o a luta n\u00e3o custa nada","Factories count with three ordinary employees each, because the staff is not known","As f\u00e1bricas contam com tr\u00eas empregados normais cada, porque a equipa n\u00e3o \u00e9 conhecida","Factories count with your saved employees as they are now","As f\u00e1bricas contam com os teus empregados guardados como est\u00e3o agora","War","Guerra","Level","N\u00edvel","Who works where","Quem trabalha onde","Find the best places","Encontrar os melhores lugares","Trying places\u2026","A testar lugares\u2026","Tries every swap of your employees between your factories, with what each trait does to the people beside them","Testa todas as trocas dos teus empregados entre as tuas f\u00e1bricas, com o que cada tra\u00e7o faz a quem est\u00e1 ao lado","Everybody is where they should be","Todos est\u00e3o onde devem estar","Move # person for about # a day","Muda # pessoa por cerca de # por dia","Move # people for about # a day","Muda # pessoas por cerca de # por dia","Its good sells better","O produto vende-se melhor","The factory adds #% more","A f\u00e1brica d\u00e1 mais #%","* pays more here","* rende mais aqui","Works better beside the people there","Trabalha melhor ao lado das pessoas de l\u00e1","Makes room for *","D\u00e1 lugar a *","Who works well together","Quem trabalha bem junto","No trait here depends on the others","Aqui nenhum tra\u00e7o depende dos outros","Nobody","Ningu\u00e9m","Coins a day, on average over the next 30 days. A move sets the up to 20% for one good back to zero, and that is counted. Everyone abroad counts as from a different country, because the app does not know which","Moedas por dia, em m\u00e9dia nos pr\u00f3ximos 30 dias. Uma mudan\u00e7a p\u00f5e a zero os at\u00e9 20% por um s\u00f3 produto, e isso est\u00e1 contado. Quem est\u00e1 no estrangeiro conta como de um pa\u00eds diferente, porque a app n\u00e3o sabe qual","Coins a day, on average over the next 30 days","Moedas por dia, em m\u00e9dia nos pr\u00f3ximos 30 dias","A move sets the up to 20% for one good back to zero, and that is counted","Uma mudan\u00e7a p\u00f5e a zero os at\u00e9 20% por um s\u00f3 produto, e isso est\u00e1 contado","Everyone abroad counts as from a different country, because the app does not know which","Quem est\u00e1 no estrangeiro conta como de um pa\u00eds diferente, porque a app n\u00e3o sabe qual","Who holds which tool","Quem usa que ferramenta","The tools are with the right people","As ferramentas est\u00e3o com as pessoas certas","Swapping tools brings about # a day","Trocar ferramentas rende cerca de # por dia","Handy adds 40% with any tool","Habilidoso d\u00e1 mais 40% com qualquer ferramenta","Improviser makes 25% more without a tool","Improvisador faz mais 25% sem ferramenta","Each 1% brings # a day","Cada 1% rende # por dia","now +#%","agora +#%","now none","agora nenhuma","The next tool goes to *: about # a day for a common find","A pr\u00f3xima ferramenta vai para *: cerca de # por dia com uma comum","A tool pays most with those who make the most work at the best price. It lasts 500 working hours, about 21 days, whoever holds it","Uma ferramenta rende mais com quem faz mais trabalho ao melhor pre\u00e7o. Dura 500 horas de trabalho, cerca de 21 dias, seja quem for que a use","A tool pays most with those who make the most work at the best price","Uma ferramenta rende mais com quem faz mais trabalho ao melhor pre\u00e7o","It lasts 500 working hours, about 21 days, whoever holds it","Dura 500 horas de trabalho, cerca de 21 dias, seja quem for que a use","Craft one for them","Fabricar uma para eles","Rarity","Raridade","Tool scraps","Sucata ferr.","Brings","Rende","Per scrap","Por sucata","Coins over its life, after the steel. Common ones give the most for each scrap, until everybody has a tool","Moedas durante a sua vida, ap\u00f3s o a\u00e7o. As comuns rendem mais por cada sucata, at\u00e9 todos terem uma ferramenta","Coins over its life, after the steel","Moedas durante a sua vida, ap\u00f3s o a\u00e7o","Common ones give the most for each scrap, until everybody has a tool","As comuns rendem mais por cada sucata, at\u00e9 todos terem uma ferramenta","Is a manager worth it?","Vale a pena um gestor?","Management points","Pontos de gest\u00e3o","Wage a day","Sal\u00e1rio por dia","No. This manager costs more than they add in every factory","N\u00e3o. Este gestor custa mais do que d\u00e1 em todas as f\u00e1bricas","This manager costs more than they add in every factory","Este gestor custa mais do que d\u00e1 em todas as f\u00e1bricas","Hardly. The best place is *, for only # a day","Quase nada. O melhor lugar \u00e9 *, por s\u00f3 # por dia","Hardly","Quase nada","The best place is *, for only # a day","O melhor lugar \u00e9 *, por s\u00f3 # por dia","Yes, in *: about # a day","Sim, em *: cerca de # por dia","Factory","F\u00e1brica","Adds","D\u00e1","After wage","Ap\u00f3s sal\u00e1rio","The most a manager is worth is what they add. That is 2% of what the employees of one factory make before bonuses, for each Management point. The engine gets nothing. So a manager pays more the better your staff is trained","O m\u00e1ximo que um gestor vale \u00e9 o que ele d\u00e1. S\u00e3o 2% do que os empregados de uma f\u00e1brica fazem antes dos b\u00f3nus, por cada ponto de gest\u00e3o. O motor n\u00e3o ganha nada. Por isso um gestor rende mais quanto melhor treinada for a equipa","The most a manager is worth is what they add","O m\u00e1ximo que um gestor vale \u00e9 o que ele d\u00e1","That is 2% of what the employees of one factory make before bonuses, for each Management point","S\u00e3o 2% do que os empregados de uma f\u00e1brica fazem antes dos b\u00f3nus, por cada ponto de gest\u00e3o","The engine gets nothing","O motor n\u00e3o ganha nada","So a manager pays more the better your staff is trained","Por isso um gestor rende mais quanto melhor treinada for a equipa","In January 2027 a manager cost about 0.46 a day for each point. Put in the wage you are asked","Em janeiro de 2027 um gestor custava cerca de 0.46 por dia por ponto. P\u00f5e o sal\u00e1rio que te pedirem","In January 2027 a manager cost about 0.46 a day for each point","Em janeiro de 2027 um gestor custava cerca de 0.46 por dia por ponto","Put in the wage you are asked","P\u00f5e o sal\u00e1rio que te pedirem","Card tier list","Tier list das cartas","The one in the Trainer","O do Treinador","Everyone in training","Todos em treino","Average for the # employees with trainings left, over about # more days of work","M\u00e9dia dos # empregados com treinos por fazer, ao longo de cerca de # dias de trabalho","For the employee in the Trainer, over # more days of work","Para o empregado do Treinador, ao longo de mais # dias de trabalho","Coins over the rest of their career, compared with taking nothing. S: 50 or more with no drawback. A: 25 or more, also with a drawback. B: 10 or more. C: 5 or more. D: less. NO: nothing or a loss","Moedas durante o resto da carreira, comparado com n\u00e3o escolher nada. S: 50 ou mais sem desvantagem. A: 25 ou mais, tamb\u00e9m com desvantagem. B: 10 ou mais. C: 5 ou mais. D: menos. N\u00c3O: nada ou preju\u00edzo","Coins over the rest of their career, compared with taking nothing","Moedas durante o resto da carreira, comparado com n\u00e3o escolher nada","S: 50 or more with no drawback","S: 50 ou mais sem desvantagem","A: 25 or more, also with a drawback","A: 25 ou mais, tamb\u00e9m com desvantagem","B: 10 or more","B: 10 ou mais","C: 5 or more","C: 5 ou mais","D: less","D: menos","NO: nothing or a loss","N\u00c3O: nada ou preju\u00edzo","Cards have the color of their rarity, traits are white, and red ones have a drawback. Traits with a condition count as if it holds. Talks to Machines and Loner only pay for somebody who works alone","As cartas t\u00eam a cor da sua raridade, os tra\u00e7os s\u00e3o brancos, e os vermelhos t\u00eam desvantagem. Tra\u00e7os com condi\u00e7\u00e3o contam como se ela se cumprisse. Fala com M\u00e1quinas e Solit\u00e1rio s\u00f3 rendem a quem trabalha sozinho","Cards have the color of their rarity, traits are white, and red ones have a drawback","As cartas t\u00eam a cor da sua raridade, os tra\u00e7os s\u00e3o brancos, e os vermelhos t\u00eam desvantagem","Talks to Machines and Loner only pay for somebody who works alone","Fala com M\u00e1quinas e Solit\u00e1rio s\u00f3 rendem a quem trabalha sozinho","A point","Por ponto","Load how much is traded","Carregar quanto \u00e9 negociado","Reading trades\u2026","A ler neg\u00f3cios\u2026","Could not read the trades. Tap to try again","N\u00e3o foi poss\u00edvel ler os neg\u00f3cios. Toca para tentar de novo","Could not read the trades","N\u00e3o foi poss\u00edvel ler os neg\u00f3cios","Tap to try again","Toca para tentar de novo","Could not read the trades. Click to try again","N\u00e3o foi poss\u00edvel ler os neg\u00f3cios. Clica para tentar de novo","Click to try again","Clica para tentar de novo","With an API key in Settings the app can also show how much of each good is traded a day","Com uma chave API nas Defini\u00e7\u00f5es a app tamb\u00e9m mostra quanto de cada produto \u00e9 negociado por dia","A point is what one point of work earns after buying the ingredients. 24h is how the price moved since yesterday, and A day is how many are traded. Tap a good for its recipe and its price over time. Wages and tax are not counted. Prices read at *","Por ponto \u00e9 o que um ponto de trabalho rende ap\u00f3s comprar os ingredientes. 24h \u00e9 quanto o pre\u00e7o mudou desde ontem, e Por dia \u00e9 quantos s\u00e3o negociados. Toca num produto para ver a receita e o pre\u00e7o ao longo do tempo. Sal\u00e1rios e impostos n\u00e3o contam. Pre\u00e7os lidos \u00e0s *","A point is what one point of work earns after buying the ingredients","Por ponto \u00e9 o que um ponto de trabalho rende ap\u00f3s comprar os ingredientes","24h is how the price moved since yesterday, and A day is how many are traded","24h \u00e9 quanto o pre\u00e7o mudou desde ontem, e Por dia \u00e9 quantos s\u00e3o negociados","Tap a good for its recipe and its price over time","Toca num produto para ver a receita e o pre\u00e7o ao longo do tempo","Wages and tax are not counted","Sal\u00e1rios e impostos n\u00e3o contam","Prices read at *","Pre\u00e7os lidos \u00e0s *","A point is what one point of work earns after buying the ingredients. 24h is how the price moved since yesterday, and A day is how many are traded. Click a good for its recipe and its price over time. Wages and tax are not counted. Prices read at *","Por ponto \u00e9 o que um ponto de trabalho rende ap\u00f3s comprar os ingredientes. 24h \u00e9 quanto o pre\u00e7o mudou desde ontem, e Por dia \u00e9 quantos s\u00e3o negociados. Clica num produto para ver a receita e o pre\u00e7o ao longo do tempo. Sal\u00e1rios e impostos n\u00e3o contam. Pre\u00e7os lidos \u00e0s *","Click a good for its recipe and its price over time","Clica num produto para ver a receita e o pre\u00e7o ao longo do tempo","The app collects the price history itself, so the move appears after one day, and the graph grows up to 30 days","A app recolhe ela pr\u00f3pria o hist\u00f3rico de pre\u00e7os, por isso a varia\u00e7\u00e3o aparece ap\u00f3s um dia, e o gr\u00e1fico cresce at\u00e9 30 dias","Against its raw good:","Face \u00e0 mat\u00e9ria-prima:","#% in 7 days","#% em 7 dias","The graph appears once the app has read a few prices","O gr\u00e1fico aparece quando a app tiver lido alguns pre\u00e7os","Your saved employees are from before the app could see tools. Copy them again from the simulator and tap Paste employees","Os teus empregados guardados s\u00e3o de antes de a app ver ferramentas. Copia-os de novo do simulador e toca em Colar empregados","Your saved employees are from before the app could see tools","Os teus empregados guardados s\u00e3o de antes de a app ver ferramentas","Copy them again from the simulator and tap Paste employees","Copia-os de novo do simulador e toca em Colar empregados","Your saved employees are from before the app could see tools. Copy them again from the simulator and click Paste employees","Os teus empregados guardados s\u00e3o de antes de a app ver ferramentas. Copia-os de novo do simulador e clica em Colar empregados","Copy them again from the simulator and click Paste employees","Copia-os de novo do simulador e clica em Colar empregados","These depend on nationality, which is not filled in: *. Open each employee in the Trainer and set Works in, also for those beside them","Estes dependem da nacionalidade, que n\u00e3o est\u00e1 preenchida: *. Abre cada empregado no Treinador e define Trabalha em, tamb\u00e9m para quem est\u00e1 ao lado","These depend on nationality, which is not filled in: *","Estes dependem da nacionalidade, que n\u00e3o est\u00e1 preenchida: *","Open each employee in the Trainer and set Works in, also for those beside them","Abre cada empregado no Treinador e define Trabalha em, tamb\u00e9m para quem est\u00e1 ao lado"];
Scanner._CHANNEL="closing";
Scanner._OTHER="other";
Scanner._MIN=60000;
Scanner._MAX_GAP=(30*60000);
Scanner._LOCK=new $L.Object().$c();
Scanner._LOAD_OFF=0;
Scanner._LOAD_WIFI=1;
Scanner._LOAD_ANY=2;
Scanner._LOAD_JOB=2;
Scanner._FINISH_JOB=3;
Scanner._MARKS=new $L.Object().$c();
Scanner._OWN=new $L.Object().$c();
Scanner._LOG=new $L.Object().$c();
Scanner._HOLDS=new $L.Object().$c();
Scanner._ALERTS=new $L.Object().$c();
Trainer._GOOD=1;
Trainer._SOMETIMES=2;
Trainer._MIXED=3;
Trainer._BAD=4;
Trainer._MEET=new $L.HashSet().$c($L.Arrays.asList$1(["Foreman","Comic","Bully","Mentor","Rival","Prima Donna","Envious"]));
Trainer._PAIRS=[["Handy","Improviser"],["Loner","Sociable"],["Cosmopolitan","Xenophobe"],["Comic","Bully"],["Craftsman","Laborer"],["Expat","Homesick"],["Statist","Tax-shy"],["Diamond in the Rough","Burnout"],["Greedy","Modest"],["Flight Risk","Anchor"],["Lucky Charm","Jinx"],["Scavenger","Handy"],["Nationalist","Cosmopolitan"],["Loyal","Flight Risk"],["Late Bloomer","Worn Out"],["Early Bloomer","Late Bloomer"],["Veteran","Burnout"],["Foreman","Bully"],["Mentor","Bully"],["Prima Donna","Modest"],["Climber","Modest"],["Envious","Modest"],["Patriot","Expat"],["Xenophobe","Expat"],["Stockpiler","Claustrophobe"],["Loner","Comic"],["Loner","Foreman"],["Loner","Mentor"],["Loner","Trainer"],["Loner","Lucky Charm"],["Talks to Machines","Sociable"],["Talks to Machines","Comic"],["Talks to Machines","Foreman"],["Talks to Machines","Mentor"],["Talks to Machines","Trainer"],["Talks to Machines","Lucky Charm"]];
Trainer._OFTEN=[["Handy",5],["Improviser",5],["Nationalist",10],["Xenophobe",10],["Cosmopolitan",10],["Loner",5],["Sociable",10],["Comic",10],["Mentor",2],["Foreman",5],["Rival",5],["Prima Donna",5],["Bully",5],["Envious",10],["Girl Power",5],["Band of Brothers",5],["Misandrist",5],["Misogynist",5],["Specialist",10],["Craftsman",10],["Laborer",10],["Quick Study",10],["Stockpiler",10],["Talks to Machines",5],["Claustrophobe",5],["Early Bloomer",5],["Veteran",5],["Creature of Habit",10],["Diamond in the Rough",2],["Burnout",2],["Late Bloomer",5],["Worn Out",10],["Patriot",10],["Homesick",10],["Expat",10],["Tax-shy",10],["Statist",10],["Greedy",10],["Modest",10],["Climber",10],["Loyal",5],["Flight Risk",10],["Anchor",5],["Scavenger",2],["Salvager",5],["Gambler",10],["Lucky Charm",5],["Jinx",10],["Recruiter",2],["Trainer",5]];
Trainer._TIERS=["Common","Uncommon","Rare","Epic","Legendary"];
Trainer._PERSON=$L.Pattern.compile$1("PRODUCTION ?([0-9]+) ?HAPPINESS ?([0-9]+) ?PRODUCTION BONUS ?([-+]?[0-9.]+) ?% ?([-+]?[0-9.]+) ?G ?([0-9]+) ?/ ?([0-9]+) ?[^0-9]{0,3}([0-9]+) ?%(.*?)([0-9]+) ?PP/D");
Trainer._TOOL=$L.Pattern.compile$1("TOOL ?[+]([0-9]+) ?%");
Trainer._HEAD=$L.Pattern.compile$1(" ?[0-9] ?/ ?[0-9] ?([-+][0-9.]+)?");
Trainer._NAMES=Trainer.traits$1(new Trainer$Man().$c$0());
Trainer._RANKS=["S","A","B","C","D","NO"];
Worker._ROUND=new $L.Object().$c();
Worker._BELL=new $L.Object().$c();
Worker._EVERY=300000;
Worker._LONGEST=(8*60000);
Worker._GLANCE=20000;
Worker._usual=5;
Worker._doing="";
Worker._checking="";
Worker._answer="";
Worker._badBook="";
MainActivity._BACK=(-16381940);
MainActivity._PANEL=(-16052458);
MainActivity._RAISED=(-15591132);
MainActivity._LINE=(-14800842);
MainActivity._TEXT=(-1643534);
MainActivity._DIM=(-7102284);
MainActivity._GOLD=(-1001909);
MainActivity._GREEN=(-12723049);
MainActivity._RED=(-887189);
MainActivity._BLUE=(-10836491);
MainActivity._PURPLE=(-4160260);
MainActivity._LEADS=[10,15,20,30,45,60];
MainActivity._RARITY_COLOR=[0,(-7102284),(-11746422),(-10836491),(-4160260),(-1001909),(-887189)];
MainActivity._SHORT=["","Com","Unc","Rare","Epic","Leg","Mythic"];
MainActivity._CLOSES=[0,5,15,30,60];
MainActivity._TABS=["Snipes","Battles","Bounty","League","Gear","Growth","Economy","Staff","Build","Settings"];
MainActivity._TAB_COLOR=[(-1001909),(-887189),(-12723049),(-10836491),(-4160260),(-12723049),(-1001909),(-4160260),(-887189),(-10836491)];
MainActivity._SNIPES=0;
MainActivity._BATTLES=1;
MainActivity._BOUNTY=2;
MainActivity._LEAGUE=3;
MainActivity._GEAR=4;
MainActivity._GROWTH=5;
MainActivity._ECONOMY=6;
MainActivity._STAFF=7;
MainActivity._BUILD=8;
MainActivity._SETTINGS=9;
MainActivity._SAVE_COPY=21;
MainActivity._OPEN_COPY=22;
MainActivity._RISK=["CHECKING","SAFE","WATCH","DANGER"];
MainActivity._RISK_COLOR=[(-7102284),(-12723049),(-1001909),(-887189)];
MainActivity._HITS_W=74;
MainActivity._CLOSES_W=62;
MainActivity._COINS_W=48;
MainActivity._STAT_NAME=["Attack","Crit dmg %","Armor","Precision %","Armor","Dodge %"];
MainActivity._VERDICT=["?","SELL","SCRAP","EITHER"];
MainActivity._VERDICT_COLOR=[(-7102284),(-12723049),(-1001909),(-10836491)];
MainActivity._PROFIT=0;
MainActivity._CAPITAL=1;
MainActivity._LEDGER=2;
MainActivity._COINS=3;
MainActivity._ACCOUNTS=[["cash","Coins"],["stock","Goods"],["gear","Gear"],["factories","Factories"],["made","Goods made and sold"],["prizes","Prizes sold"],["trade","Flips and resales"],["cases","Cases opened"],["pay","Tips and wages"],["used","Food, ammo and pills"],["wear","Gear worn out"],["gifts","Gifts"],["fees","Wages and fees paid"]];
MainActivity._GRAPH_COLOR=[(-12723049),(-1001909),(-887189),(-4160260),(-10836491)];
MainActivity._GRAPH_OF=[0,0,5,6,7];
MainActivity._RECRUITS=new $L.HashMap().$c();
MainActivity._RANK_COLOR=[(-1001909),(-4160260),(-10836491),(-12723049),(-7102284),(-887189)];
MainActivity._STAFF_NET=5;
// What the browser version does in its own way: requests, alerts, timing and starting up.
'use strict';

// ---- requests ----
// A web page cannot read how much of the game's allowance is left, and an open game tab uses the same one.
// So this counts for itself, across reloads: at most 80 requests in any 60 seconds of the 100 the game allows.
const $sent = {
  MOST: 80, SPAN: 60000, at: null,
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
const $shown = new Map(); // alerts on the screen now
Scanner.visible$2 = (c, id) => $shown.has(id);
Scanner.post$9 = (c, channel, id, title, text, more, link, ttl, quiet) => {
  if ($can() !== 'granted') return;
  Scanner.language$1(Scanner.prefs$1(c)); title = Lang.tr$1(title); text = Lang.tr$1(text); more = Lang.tr$1(more);
  let n; try { n = new Notification(title, { body: text + (more ? '\n' + more : ''), tag: 'loot' + id, icon: 'icon.png', silent: quiet }); } catch (e) { return; }
  $shown.set(id, n); n.onclose = () => { if ($shown.get(id) === n) $shown.delete(id); };
  n.onclick = () => { n.close(); if (link && /^https:\/\/app\.warera\.io(\/|$)/.test(link)) window.open(link, '_blank', 'noopener'); else window.focus(); };
  setTimeout(() => { n.close(); n.onclose(); }, Math.min(ttl, 2147483647));
};
const $ask = async () => { const r = typeof Notification === 'undefined' ? 'denied' : await Notification.requestPermission(); if (r !== 'granted') $tell('Your browser blocks alerts from this page. Allow notifications for it in the browser settings.'); $app.render$0(); return r === 'granted'; };

// ---- timing: while this tab is open, shown or hidden ----
let $next = 0;
Scanner.schedule$2 = (c, at) => { Scanner.prefs$1(c).edit$0().putLong$2('next', at).apply$0(); clearTimeout($next); $next = setTimeout(() => Scanner.run$1(c).catch(e => console.error(e)), Math.max(1000, at - Date.now())); };
Scanner.backup$1 = Scanner.planLoads$1 = () => { };
Scanner.stop$1 = () => clearTimeout($next);
const $load = c => { if (document.hidden && Worker.wait$1(c) <= 0) Worker.background$1(c).catch(e => console.error(e)); };
Scanner.finishLater$1 = c => { setTimeout($load, 5000, c); };

// ---- wording and the few parts that need a browser's own way ----
const $said = [
  ['Battery saving is on', 'Alerts are off'], ["Your phone may hold back background loading and alerts. Set this app's battery use to Unrestricted.", 'Your browser can warn you when a prize is in reach, while this tab stays open.'],
  ['Open settings', 'Turn on'], ['Battery and app settings', 'Allow alerts'],
  ['Your growth history is kept only on this phone, and removing the app deletes it.', "Your settings and growth history are kept only in this browser, and clearing the browser's data deletes them."],
  ['It stays on this phone and is sent only to War Era.', 'It stays in this browser and is sent only to War Era.'], [' because the phone stopped it', ' because the browser stopped it'],
  ['Tap ', 'Click '], [' tap ', ' click '],
];
const $translate = Lang.tr$1;
Lang.tr$1 = s => { if (typeof s === 'string') for (const [a, b] of $said) if (s.includes(a)) s = s.split(a).join(b); return $translate(s); };
$J.words = s => Lang.tr$1(s);
const $tell = s => $L.Toast.makeText$3(null, Lang.tr$1(s)).show$0();
class WebApp extends MainActivity {
  getSystemService$1(name) { return name === 'power' ? new Proxy({}, { get: (t, k) => k === 'isIgnoringBatteryOptimizations$1' ? () => $can() === 'granted' : $nothing[k] }) : $nothing; }
  appSettings$0() { $ask(); }
  isFinishing$0() { return false; }
  recreate$0() { location.reload(); }
  draw$0() {
    super.draw$0();
    this._pages.forEach(p => p.el.classList.add('page')); this._pages[1].el.classList.add('rows');
    document.querySelector('#app > .lin').classList.add('root'); document.documentElement.lang = Lang._pt ? 'pt' : 'en';
    // Loading follows the tab here, so the phone's Wi-Fi choice has no use.
    for (const p of this._pages[this._pages.length - 1].el.children) { const t = p.querySelector('.text'); if (t && t.textContent === Lang.tr$1('Load data while the app is closed').toUpperCase()) p.classList.add('gone'); }
  }
  saveCopy$0() {
    if (Scanner.prefs$1(this).getString$2('userId', null) == null) { this.askName$1(null); return; }
    const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([this.copyText$0()], { type: 'application/json' })); a.download = MainActivity.copyName$0(); a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 60000);
  }
  openCopy$0() {
    const i = document.createElement('input'); i.type = 'file'; i.accept = '.json,.txt,application/json';
    i.onchange = async () => { const f = i.files[0]; if (!f) return; if (f.size > 5e6) this.useCopy$1(''); else this.useCopy$1(await f.text()); }; i.click();
  }
  async pasteStaff$0() { let s = ''; try { s = await navigator.clipboard.readText(); } catch (e) { $tell('The browser did not allow reading what you copied. Allow it for this site and try again.'); return; } this.fillStaff$1(s); }
  async pasteLeague$0() { let s = ''; try { s = await navigator.clipboard.readText(); } catch (e) { $tell('The browser did not allow reading what you copied. Paste it into the names box instead.'); return; } this.fillLeague$1(s); }
}
let $app;
const $start = () => {
  Worker._usual = 60; // a tab stays open for hours
  // A browser may drop a tab in the background to save memory, and load the page again when it is shown. That is no new start.
  try { if (document.wasDiscarded) Worker._done = Math.min(Date.now(), Number(sessionStorage.getItem('loot-alerts-done')) || 0); } catch (e) { }
  $app = new WebApp().$c$0();
  $app.onCreate$1(null);
  const show = () => { if (document.hidden) { try { sessionStorage.setItem('loot-alerts-done', String(Worker._done)); } catch (e) { } $app.onPause$0(); } else $app.onResume$0(); };
  document.addEventListener('visibilitychange', show);
  addEventListener('pagehide', () => { if ($app._drawn) $app.save$0(); });
  if (!document.hidden) $app.onResume$0();
  if (Scanner.any$1($app)) Scanner.schedule$2($app, Date.now() + 5 * 60000);
  setInterval($load, 15 * 60000, $app);
};
// Two open copies would spend the request limit twice and overwrite each other's records.
if ($web) {
  if (navigator.locks) navigator.locks.request('loot-alerts', { ifAvailable: true }, l => {
    if (!l) { Scanner.language$1(new $L.Context().getSharedPreferences$2('loot', 0)); document.getElementById('app').textContent = Lang.tr$1('Loot Alerts is already open in another tab. Close that one, then reload this page.'); return; }
    $start(); return new Promise(() => { });
  }); else $start();
}
