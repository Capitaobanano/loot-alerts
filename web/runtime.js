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
