'use strict';
const $ = id => document.getElementById(id);
const HEX = { white: '#FFFFFF', orange: '#FF6A13', blue: '#0056B8', black: '#0A0A0C' };
const BASE = new URL('.', document.currentScript.src).href;
const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
const token = (id, attr = '') => `<svg ${attr}><use href="${BASE}symbols.svg#token-${id}"/></svg>`;

/* Texts that the script writes. The page itself has one HTML file for each language. */
const TEXT = {
  en: {
    free: 'Free for Android 8.0 or later',
    notYet: 'Free for Android 8.0 or later. The first version is not ready yet.',
    notYetLead: 'The first version is not ready yet. Until then, watch the video or print the tokens.',
    follow: 'Follow the project on GitHub', print: 'Print the tokens', download: 'Download the app',
    size: 'The download is approximately 4 MB.',
    names: { moon: 'Moon', duck: 'Duck', key: 'Key', umbrella: 'Umbrella', cactus: 'Cactus' },
    round: 'Round', now: (n, name) => `Round ${n}. It is the turn of ${name}.`,
    fresh: n => `<b>Round ${n}:</b> the order is new.`,
    styles: [
      ['Seat order', 'The classic, without changes. The app only marks whose turn it is.'],
      ['Drift', 'Small changes in each round. You move only a few places, and all players see the order of the full round.'],
      ['Bluff', 'A new order for each round, and only the next player shows. Good for Bluff and other quick games with many rounds.'],
      ['Strategy', 'A new order for each round, and all players see it. After each round, the app waits, so that you can count points.'],
      ['Storm', 'Pure luck, no preview. You can even have the last turn of a round and the first turn of the next.'],
      ['Stream', 'No rounds and no preview. It can be your turn again at almost any time, so all players stay awake.'],
    ],
    least: 'turns of others between your turns, at least', most: 'turns of others between your turns, at most',
    twice: 'two turns in a row', possible: 'Possible', never: 'Never',
    rowStream: 'The turns go from left to right, row after row.',
    rowRound: 'Each row is one round, from the first turn to the last.',
    follows: name => `The example follows <b>${name}</b>. Tap a different token to follow it.`,
  },
  de: {
    free: 'Kostenlos für Android ab 8.0',
    notYet: 'Kostenlos für Android ab 8.0. Die erste Version ist noch nicht fertig.',
    notYetLead: 'Die erste Version ist noch nicht fertig. Bis dahin kannst du das Video ansehen oder die Spielmarken drucken.',
    follow: 'Dem Projekt auf GitHub folgen', print: 'Marken drucken', download: 'App herunterladen',
    size: 'Der Download hat etwa 4 MB.',
    names: { moon: 'Mond', duck: 'Ente', key: 'Schlüssel', umbrella: 'Schirm', cactus: 'Kaktus' },
    round: 'Runde', now: (n, name) => `Runde ${n}. Am Zug: ${name}.`,
    fresh: n => `<b>Runde ${n}:</b> Die Reihenfolge ist neu.`,
    styles: [
      ['Sitzordnung', 'Der Klassiker, ohne Änderung. Die App zeigt nur, wer am Zug ist.'],
      ['Drift', 'Kleine Änderungen in jeder Runde. Du rückst nur um wenige Plätze, und alle sehen die Reihenfolge der ganzen Runde.'],
      ['Bluff', 'Jede Runde eine neue Reihenfolge, und nur der Nächste ist zu sehen. Gut für Bluff und andere schnelle Spiele mit vielen Runden.'],
      ['Strategie', 'Jede Runde eine neue Reihenfolge, und alle sehen sie. Nach jeder Runde wartet die App, damit ihr Punkte zählen könnt.'],
      ['Sturm', 'Reines Glück, keine Vorschau. Du kannst sogar den letzten Zug einer Runde und den ersten der nächsten haben.'],
      ['Strom', 'Keine Runden, keine Vorschau. Du kannst fast jederzeit wieder dran sein. So bleiben alle wach.'],
    ],
    least: 'Züge der anderen zwischen deinen Zügen, mindestens', most: 'Züge der anderen zwischen deinen Zügen, höchstens',
    twice: 'zwei Züge nacheinander', possible: 'Möglich', never: 'Nie',
    rowStream: 'Die Züge laufen von links nach rechts, Zeile für Zeile.',
    rowRound: 'Jede Zeile ist eine Runde, vom ersten bis zum letzten Zug.',
    follows: name => `Das Beispiel folgt der Marke <b>${name}</b>. Tippe auf eine andere Marke, um ihr zu folgen.`,
  },
}[document.documentElement.lang];

/* Download button. Without an answer from GitHub, the link to the releases page stays. */
{
  const REPO = 'dennisklein/zigzug-app';
  const each = (key, fn) => document.querySelectorAll(`[data-${key}]`).forEach(fn);
  fetch(`https://api.github.com/repos/${REPO}/releases/latest`).then(async res => {
    if (res.status === 404) {
      each('status', e => e.textContent = TEXT.notYet);
      each('lead', e => e.textContent = TEXT.notYetLead);
      each('file', e => { e.textContent = TEXT.follow; e.href = `https://github.com/${REPO}`; });
      each('get', e => { e.textContent = TEXT.print; e.href = '#tokens'; });
      return;
    }
    if (!res.ok) return;
    const release = await res.json();
    const apk = release.assets.find(a => a.name === 'zigzug.apk');
    if (!apk) return;
    const size = (apk.size / 1e6).toLocaleString(document.documentElement.lang, { maximumFractionDigits: 1 });
    const facts = `Version ${release.tag_name.replace(/^v/, '')}, ${size} MB`;
    each('status', e => e.textContent = `${TEXT.free}. ${facts}.`);
    each('lead', e => e.textContent = `${facts}.`);
    each('file', e => {
      e.textContent = TEXT.download;
      e.href = `https://github.com/${REPO}/releases/latest/download/zigzug.apk`;
    });
  }).catch(() => {});
}

/* Video: the tall version for phones. The choice stays when the phone turns. */
{
  const film = $('film'), start = $('start');
  if (matchMedia('(max-width: 700px)').matches) {
    document.documentElement.classList.add('tall');
    film.poster = `${BASE}media/bluff-tall.jpg`;
    $('size').textContent = TEXT.size;
  }
  film.controls = false;
  start.hidden = false;
  start.onclick = () => { film.controls = true; film.play(); film.focus(); };
  film.addEventListener('play', () => { start.hidden = true; });
}

/* Demo table: five players, "Bluff" style. */
{
  const INK = {
    moon: ['black', 'white'], duck: ['blue', 'orange'], key: ['orange', 'blue'],
    umbrella: ['white', 'black'], cactus: ['orange', 'black'],
  };
  const ids = Object.keys(INK), style = { mix: 'shake', fairStart: true, newNeighbors: true };
  const angle = id => (180 + 72 * ids.indexOf(id)) % 360;
  const phone = $('phone'), table = $('table'), W = 360, H = 720;
  const leads = {};
  let order = [], prev = [], pairs = new Set(), turn = 0, round = 0, ready = 0;
  const rows = [];

  // Point on the screen edge in the direction of a seat, in percent.
  const edge = id => {
    const a = angle(id) * Math.PI / 180, dx = Math.sin(a), dy = -Math.cos(a);
    const k = Math.min(133 / Math.max(1e-6, Math.abs(dx)), 310 / Math.max(1e-6, Math.abs(dy)));
    const x = Math.abs(dy * k) > 309 ? Math.max(-80, Math.min(80, dx * k)) : dx * k;
    return [50 + 100 * x / W, 50 + 100 * dy * k / H];
  };
  const at = id => { const [x, y] = edge(id); return `left:${x}%;top:${y}%`; };
  const turned = id => `rotate:${angle(id) - 180}deg`;

  const newRound = () => {
    order = TurnEngine.nextRound(ids, prev, pairs, leads, style, Math.random);
    pairs = TurnEngine.pairsOf(prev[prev.length - 1], order);
    prev = order;
    leads[order[0]] = (leads[order[0]] || 0) + 1;
    turn = 0; round++;
    rows.push(order);
  };

  ids.forEach(id => {
    const a = angle(id) * Math.PI / 180;
    table.insertAdjacentHTML('beforeend',
      `<div class="seat" data-id="${id}" style="left:${50 + 41 * Math.sin(a)}%;top:${50 - 43 * Math.cos(a)}%">${token(id, `style="${turned(id)}"`)}</div>`);
  });

  const face = () => {
    const now = order[turn], next = order[turn + 1], [ground, ink] = INK[now];
    const text = ground === 'white' || ground === 'orange' ? HEX.black : HEX.white;
    return `<span class="face" style="background:${HEX[ground]};color:${text}">
      <span class="turn" style="${turned(now)}"><svg class="main" fill="${HEX[ink]}"><use href="${BASE}symbols.svg#${now}"/></svg><span class="name">${TEXT.names[now]}</span></span>
      ${next ? `<span class="ring" style="${at(next)}"></span>` : ''}
      ${ids.filter(id => id !== now).map(id => token(id, `class="edge ${order.indexOf(id) < turn ? 'done' : ''}" style="${at(id)};${turned(id)}"`)).join('')}</span>`;
  };
  const count = () => `<span class="face" style="background:${HEX.black}"><span class="count">${TEXT.round}<b>${round}</b></span>
      ${ids.map(id => token(id, `class="edge" style="${at(id)};${turned(id)}"`)).join('')}</span>`;

  const show = (html, from) => {
    const old = [...phone.children];
    phone.insertAdjacentHTML('beforeend', html);
    const el = phone.lastElementChild;
    const clean = () => old.forEach(e => e.remove());
    if (calm || !old.length) return clean();
    const [x, y] = from ? edge(from) : [50, 50];
    el.animate([{ clipPath: `circle(8% at ${x}% ${y}%)` }, { clipPath: `circle(125% at ${x}% ${y}%)` }],
      { duration: 320, easing: 'ease-out' }).finished.then(clean, clean);
  };
  const paint = () => {
    const now = order[turn];
    table.querySelectorAll('.seat').forEach(e => e.classList.toggle('on', e.dataset.id === now));
    $('rounds').innerHTML = rows.slice(-2).map((row, r, all) => {
      const last = r === all.length - 1;
      return `<div class="round">${round - all.length + 1 + r}${row.map((id, i) =>
        last && i > turn + 1 ? '<i></i>' : token(id, `class="${last && i === turn ? '' : 'past'}"`)).join('')}</div>`;
    }).join('');
    $('live').textContent = TEXT.now(round, TEXT.names[now]);
  };

  phone.onclick = () => {
    if (performance.now() < ready) return;
    ready = performance.now() + 340;
    if (turn < order.length - 1) {
      turn++;
      show(face(), order[turn]);
    } else {
      newRound();
      $('hint').innerHTML = TEXT.fresh(round);
      show(count());
      ready += 760;
      setTimeout(() => show(face(), order[0]), 1000);
    }
    paint();
  };
  document.querySelector('.demo').hidden = false;
  newRound();
  show(face());
  paint();
}

/* Game styles: an example of five rounds for each style. */
{
  const STYLES = [
    { mix: 'same' },
    { mix: 'stir' },
    { mix: 'shake', fairStart: true, newNeighbors: true },
    { mix: 'shake', fairStart: true },
    { mix: 'storm' },
    { mix: 'shake', stream: true },
  ].map((rules, i) => ({ ...rules, name: TEXT.styles[i][0], text: TEXT.styles[i][1] }));
  const ids = ['moon', 'duck', 'key', 'umbrella', 'cactus'], n = ids.length, ROUNDS = 5;
  let style = STYLES[2], follow = 'duck', rounds = [];

  const deal = () => {
    rounds = [];
    if (style.stream) {
      const waited = {}, all = [];
      for (let t = 0; t < ROUNDS * n; t++) {
        const id = TurnEngine.nextInStream(ids, waited, style, Math.random);
        for (const other in waited) waited[other]++;
        waited[id] = 0;
        all.push(id);
      }
      for (let r = 0; r < ROUNDS; r++) rounds.push(all.slice(r * n, r * n + n));
      return;
    }
    let prev = [], pairs = new Set();
    const leads = {};
    for (let r = 0; r < ROUNDS; r++) {
      const order = TurnEngine.nextRound(ids, prev, pairs, leads, style, Math.random);
      leads[order[0]] = (leads[order[0]] || 0) + 1;
      pairs = TurnEngine.pairsOf(prev[prev.length - 1], order);
      prev = order;
      rounds.push(order);
    }
  };
  const draw = () => {
    const X = i => 62 + i * 68, Y = r => 34 + r * 62;
    let lines = '', tokens = '';
    if (!style.stream) for (let r = 0; r < ROUNDS - 1; r++) {
      const a = X(rounds[r].indexOf(follow)), b = X(rounds[r + 1].indexOf(follow)), m = (Y(r) + Y(r + 1)) / 2;
      lines += `M${a} ${Y(r)}C${a} ${m} ${b} ${m} ${b} ${Y(r + 1)}`;
    }
    rounds.forEach((order, r) => {
      if (!style.stream) tokens += `<text x="8" y="${Y(r) + 6}" fill="currentColor" font-size="16" font-weight="700">${r + 1}</text>`;
      order.forEach((id, i) => {
        tokens += `<g class="n" data-id="${id}"><svg x="${X(i) - 24}" y="${Y(r) - 22}" width="48" height="43" opacity="${id === follow ? 1 : .32}"><use href="${BASE}symbols.svg#token-${id}"/></svg></g>`;
      });
    });
    const svg = $('braid');
    svg.setAttribute('viewBox', `0 0 360 ${Y(ROUNDS - 1) + 32}`);
    svg.innerHTML = `<path d="${lines}" fill="none" stroke="#FF6A13" stroke-width="7" stroke-linecap="round"/>${tokens}`;
    $('cap').innerHTML = `${style.stream ? TEXT.rowStream : TEXT.rowRound} ${TEXT.follows(TEXT.names[follow])}`;
  };
  const update = () => {
    const d = TurnEngine.reach(style.mix, n);
    document.querySelectorAll('#chips button').forEach((b, i) => b.setAttribute('aria-pressed', STYLES[i] === style));
    $('sname').textContent = style.name;
    $('stext').textContent = style.text;
    $('facts').innerHTML = [
      [TEXT.least, n - 1 - d],
      [TEXT.most, n - 1 + d],
      [TEXT.twice, d === n - 1 ? TEXT.possible : TEXT.never],
    ].map(([t, v]) => `<div><dt>${t}</dt><dd>${v}</dd></div>`).join('');
    deal();
    draw();
  };
  $('chips').innerHTML = STYLES.map(s => `<button type="button">${s.name}</button>`).join('');
  $('chips').onclick = e => {
    const i = [...$('chips').children].indexOf(e.target);
    if (i >= 0) { style = STYLES[i]; update(); }
  };
  $('again').onclick = () => { deal(); draw(); };
  $('braid').onclick = e => {
    const n = e.target.closest('.n');
    if (n) { follow = n.dataset.id; draw(); }
  };
  document.querySelector('.lab').hidden = false;
  update();
}
