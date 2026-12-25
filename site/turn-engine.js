/* Turn engine: reference rules for the turn order app.
   Pure functions, no UI. Works in a browser (window.TurnEngine) and in Node (require). */
(function (root) {
  'use strict';

  /* Mix level -> d. d is the largest number of places that a player can move
     between two rounds. Result: a player waits at least (n-1-d) and at most
     (n-1+d) turns of other players. This is true for each player, always. */
  function reach(mix, n) {
    if (n < 2 || mix === 'same') return 0;
    if (mix === 'storm') return n - 1;
    if (mix === 'shake') return n - 2;
    return Math.min(n - 2, Math.max(1, Math.floor(n / 3))); // 'stir'
  }

  /* Pick one order with equal probability from all orders that obey the rules.
     Method: count the possible endings for each (set of placed players, last player),
     then walk forward and use these counts as weights. No retry loop is necessary.
       players    active players (ids)
       prev       last round, players in turn order ([] = first round)
       pairsUsed  Set of "a>b": b followed a in the last round
       leads      {id: number of rounds that this player started}
       opt        {mix, fairStart, newNeighbors}
     Priority when rules conflict: mix, then fair start, then new neighbors. */
  function nextRound(players, prev, pairsUsed, leads, opt, rnd) {
    const n = players.length, d = reach(opt.mix, n), full = (1 << n) - 1;
    const stay = prev.filter(p => players.includes(p));
    const rank = players.map(p => stay.indexOf(p));
    const last = stay[stay.length - 1];
    if (opt.mix === 'same' && !stay.length) return players.slice();
    // Players that come back have no old place: they can go anywhere.
    const newcomers = rank.some(r => r < 0);
    const canStand = (i, pos) => rank[i] < 0 || Math.abs(pos - rank[i]) <= d + (newcomers ? n - stay.length : 0);

    let due = []; // fair start only: the players with the fewest starts
    const attempt = (starters, avoidPairs, keepFree) => {
      const memo = new Map();
      const ok = (from, i) => !avoidPairs || !pairsUsed.has(from + '>' + players[i]);
      const count = (mask, prevI, pos) => {
        if (mask === full) return 1;
        const key = mask * 16 + prevI + 1;
        if (memo.has(key)) return memo.get(key);
        let sum = 0;
        for (let i = 0; i < n; i++) sum += weight(mask, prevI, pos, i);
        memo.set(key, sum);
        return sum;
      };
      const weight = (mask, prevI, pos, i) => {
        if (mask & (1 << i) || !canStand(i, pos)) return 0;
        if (pos === 0 && starters && !starters.includes(players[i])) return 0;
        // The next starter must not be last now: a last player cannot start the next round.
        if (keepFree && pos === n - 1 && due.length && due.includes(players[i]) &&
            (due.length === 1 || (due.length === 2 && starters === due))) return 0;
        const from = prevI < 0 ? last : players[prevI];
        if (from !== undefined && !ok(from, i)) return 0;
        return count(mask | (1 << i), i, pos + 1);
      };
      if (!count(0, -1, 0)) return null;
      const out = [];
      let mask = 0, prevI = -1;
      for (let pos = 0; pos < n; pos++) {
        let r = rnd() * count(mask, prevI, pos), pick = -1;
        for (let i = 0; i < n; i++) {
          const w = weight(mask, prevI, pos, i);
          if (!w) continue;
          pick = i;
          if ((r -= w) < 0) break;
        }
        out.push(players[pick]);
        mask |= 1 << pick;
        prevI = pick;
      }
      return out;
    };

    // Fair start: the player with the fewest starts goes first, if the mix permits it.
    const groups = [null];
    if (opt.fairStart && opt.mix !== 'same') {
      const byLeads = [...new Set(players.map(p => leads[p] || 0))].sort((a, b) => a - b);
      groups.unshift(...byLeads.map(v => players.filter(p => (leads[p] || 0) === v)));
      due = groups[0];
    }
    for (const g of groups) {
      // With 3 players or fewer, only two circles exist. The new neighbors rule has no meaning there.
      const fresh = opt.newNeighbors && opt.mix !== 'same' && n > 3;
      const r = (fresh && attempt(g, true, true)) || attempt(g, false, true) || attempt(g, false, false);
      if (r) return r;
    }
    return players.slice();
  }

  /* "b followed a" pairs of one round. The step from the round before also counts. */
  function pairsOf(prevLast, order) {
    const s = new Set();
    (prevLast === undefined ? order : [prevLast, ...order]).forEach((p, i, a) => { if (i) s.add(a[i - 1] + '>' + p); });
    return s;
  }

  /* Stream form: no rounds. waited = {id: turns of others since the last own turn}.
     The mix gives the same shortest and longest wait as in the round form. */
  function nextInStream(players, waited, opt, rnd) {
    const n = players.length, d = reach(opt.mix, n), min = n - 1 - d, max = n - 1 + d;
    const w = p => waited[p] === undefined ? n - 1 : waited[p];
    const late = players.filter(p => w(p) >= max).sort((a, b) => w(b) - w(a));
    if (late.length && max > 0) return late[0];
    let pool = players.filter(p => w(p) >= min);
    if (!pool.length) pool = players;
    let r = rnd() * pool.reduce((s, p) => s + w(p) + 1, 0);
    for (const p of pool) if ((r -= w(p) + 1) < 0) return p;
    return pool[pool.length - 1];
  }

  const api = { reach, nextRound, pairsOf, nextInStream };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.TurnEngine = api;
})(typeof window !== 'undefined' ? window : globalThis);
