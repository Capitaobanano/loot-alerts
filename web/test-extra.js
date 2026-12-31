// What only the checks need from Java.
$L.URLDecoder = { decode$2: s => decodeURIComponent(s.replace(/\+/g, ' ')) };
$L.HashMap.prototype.keySet$0 = function () { const l = new $L.LinkedHashSet().$c(); l.s = new Set(this.m.keys()); return l; };
$L.HashSet.prototype.toString$0 = function () { return '[' + [...this.s].map($J.str).join(', ') + ']'; };
$L.Arrays.toString$1 = a => '[' + a.map($J.str).join(', ') + ']';
$L.Double.isInfinite$1 = d => Math.abs(d) === Infinity;
$L.System = { ...$L.System, nanoTime$0: () => performance.now() * 1e6, exit$1: () => { }, out: { println$1: s => console.log($J.str(s)) } };
// The same sequence as Java's own Random, so both versions are checked with the same numbers.
$L.Random = class extends $L.Object {
  $c(seed) { this.s = (BigInt(seed) ^ 0x5DEECE66Dn) & (1n << 48n) - 1n; return this; }
  bits(n) { this.s = this.s * 0x5DEECE66Dn + 0xBn & (1n << 48n) - 1n; return Number(BigInt.asIntN(32, this.s >> BigInt(48 - n))); }
  nextInt$1(n) { if ((n & -n) === n) return Number(BigInt(n) * BigInt(this.bits(31)) >> 31n); let b, v; do { b = this.bits(31); v = b % n; } while (b - v + n - 1 > 2147483647); return v; }
  nextDouble$0() { return (this.bits(26) * 134217728 + this.bits(27)) / 9007199254740992; } nextBoolean$0() { return this.bits(1) !== 0; }
};
