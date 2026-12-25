const { chromium } = require('playwright');

function wrap(w, h, defs, body) {
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" xmlns="http://www.w3.org/2000/svg">
<defs>
<filter id="grain"><feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="2" stitchTiles="stitch"/><feColorMatrix type="saturate" values="0"/></filter>
<filter id="soft" x="-20%" y="-20%" width="140%" height="140%"><feDropShadow dx="0" dy="6" stdDeviation="8" flood-color="#000" flood-opacity="0.35"/></filter>
<radialGradient id="vig" cx="50%" cy="36%" r="78%"><stop offset="52%" stop-color="#000" stop-opacity="0"/><stop offset="100%" stop-color="#000" stop-opacity="0.42"/></radialGradient>
${defs}
</defs>
${body}
<rect width="${w}" height="${h}" filter="url(#grain)" opacity="0.5" style="mix-blend-mode:soft-light"/>
<rect width="${w}" height="${h}" fill="url(#vig)"/>
</svg>`;
}

// ---- athlete silhouette (overhead press), origin at feet midpoint (fx,fy), unit u ----
function athlete(fx, fy, u, fill) {
  return `<g fill="${fill}" filter="url(#soft)">
    <circle cx="${fx}" cy="${fy - u * 10.2}" r="${u * 1.9}"/>
    <path d="M${fx - u * 2.7} ${fy - u * 8} Q${fx} ${fy - u * 9} ${fx + u * 2.7} ${fy - u * 8} L${fx + u * 1.5} ${fy - u * 1} L${fx - u * 1.5} ${fy - u * 1} Z"/>
    <path d="M${fx - u * 1.8} ${fy - u * 7.6} L${fx - u * 3.1} ${fy - u * 9.6} L${fx - u * 3.5} ${fy - u * 12.2}" stroke="${fill}" stroke-width="${u * 1.5}" fill="none" stroke-linecap="round"/>
    <path d="M${fx + u * 1.8} ${fy - u * 7.6} L${fx + u * 3.1} ${fy - u * 9.6} L${fx + u * 3.5} ${fy - u * 12.2}" stroke="${fill}" stroke-width="${u * 1.5}" fill="none" stroke-linecap="round"/>
    <rect x="${fx - u * 5}" y="${fy - u * 12.9}" width="${u * 10}" height="${u * 0.9}" rx="${u * 0.4}"/>
    <circle cx="${fx - u * 4.6}" cy="${fy - u * 12.45}" r="${u * 1.6}"/>
    <circle cx="${fx + u * 4.6}" cy="${fy - u * 12.45}" r="${u * 1.6}"/>
    <path d="M${fx - u * 1} ${fy - u * 1} L${fx - u * 2.2} ${fy + u * 0.2}" stroke="${fill}" stroke-width="${u * 2}" fill="none" stroke-linecap="round"/>
    <path d="M${fx + u * 1} ${fy - u * 1} L${fx + u * 2.2} ${fy + u * 0.2}" stroke="${fill}" stroke-width="${u * 2}" fill="none" stroke-linecap="round"/>
  </g>
  <g stroke="rgba(255,214,160,.55)" stroke-width="${u * 0.5}" fill="none" stroke-linecap="round">
    <path d="M${fx - u * 1.9} ${fy - u * 7.6} L${fx - u * 3.2} ${fy - u * 11.8}"/>
    <path d="M${fx + u * 1.9} ${fy - u * 7.6} L${fx + u * 3.2} ${fy - u * 11.8}"/>
  </g>`;
}

// Motif: transparent background, just the painted subject (glows on a card's right side).
function motif(defs, body) {
  const w = 560, h = 360;
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" xmlns="http://www.w3.org/2000/svg">
<defs>
<filter id="soft" x="-30%" y="-30%" width="160%" height="160%"><feDropShadow dx="0" dy="6" stdDeviation="9" flood-color="#000" flood-opacity="0.3"/></filter>
${defs}
</defs>
${body}
</svg>`;
}

const T = 540, TH = 320, H = 1040, HH = 440;

const art = {
  tile_train: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F0AE5E"/><stop offset=".5" stop-color="#B86A58"/><stop offset="1" stop-color="#2E2250"/></linearGradient>
     <radialGradient id="sun" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#FDEBC0"/><stop offset="1" stop-color="#FDEBC0" stop-opacity="0"/></radialGradient>
     <linearGradient id="fig" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3a2e55"/><stop offset="1" stop-color="#130f26"/></linearGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     <circle cx="415" cy="120" r="150" fill="url(#sun)"/><circle cx="415" cy="120" r="52" fill="#FBE4B0"/>
     <path d="M0 250 L120 120 L210 230 L320 140 L430 250 L540 180 L540 320 L0 320Z" fill="#3c2c54" opacity=".75"/>
     <path d="M0 300 L150 180 L270 290 L400 200 L540 300 L540 320 L0 320Z" fill="#231a38"/>
     <path d="M150 180 L186 230 L114 230Z" fill="#F0E4D0" opacity=".85"/>
     <ellipse cx="270" cy="300" rx="95" ry="12" fill="#000" opacity=".35"/>
     ${athlete(270, 298, 15, 'url(#fig)')}`),

  tile_fuel: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F6D6A0"/><stop offset="1" stop-color="#E49E60"/></linearGradient>
     <radialGradient id="greens" cx="42%" cy="35%" r="75%"><stop offset="0" stop-color="#9BC06E"/><stop offset="1" stop-color="#4E7A3C"/></radialGradient>
     <linearGradient id="bowl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F3ECDB"/><stop offset="1" stop-color="#CFBD9C"/></linearGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     <circle cx="430" cy="92" r="46" fill="#FBE7B4"/>
     <rect y="214" width="${T}" height="106" fill="#BC7E47"/><rect y="214" width="${T}" height="10" fill="#A96F3C"/>
     <ellipse cx="270" cy="232" rx="210" ry="20" fill="#000" opacity=".2"/>
     <path d="M150 188 a120 120 0 0 0 240 0 Z" fill="url(#bowl)" filter="url(#soft)"/>
     <ellipse cx="270" cy="188" rx="120" ry="30" fill="#BBA985"/>
     <ellipse cx="270" cy="184" rx="110" ry="26" fill="url(#greens)"/>
     <circle cx="226" cy="178" r="17" fill="#E8B24C"/><circle cx="220" cy="172" r="6" fill="#F6D98C"/>
     <circle cx="312" cy="190" r="14" fill="#C0453A"/><circle cx="307" cy="185" r="5" fill="#E07A66"/>
     <circle cx="270" cy="172" r="10" fill="#EBD9A2"/>
     <path d="M214 178 q14 -18 36 -8" stroke="#53803f" stroke-width="4" fill="none"/>
     <path d="M250 158 q9 -16 -3 -30 M288 152 q10 -16 0 -32" stroke="#fff" stroke-opacity=".4" stroke-width="3" fill="none" stroke-linecap="round"/>
     <circle cx="470" cy="206" r="24" fill="#D98C3E"/><circle cx="462" cy="198" r="8" fill="#E9B16A" opacity=".7"/>`),

  tile_mobility: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#6E9A74"/><stop offset="1" stop-color="#2F4F3A"/></linearGradient>
     <radialGradient id="gl" cx="50%" cy="40%" r="60%"><stop offset="0" stop-color="#CFE3C2" stop-opacity=".5"/><stop offset="1" stop-color="#CFE3C2" stop-opacity="0"/></radialGradient>
     <linearGradient id="fig" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#20362A"/><stop offset="1" stop-color="#12201A"/></linearGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     <circle cx="270" cy="150" r="150" fill="url(#gl)"/>
     <g fill="url(#fig)" filter="url(#soft)">
       <circle cx="252" cy="96" r="26"/>
       <path d="M224 134 Q270 120 318 138 L306 250 L240 250 Z"/>
       <path d="M300 150 Q214 150 196 176" stroke="url(#fig)" stroke-width="22" fill="none" stroke-linecap="round"/>
       <path d="M214 176 Q250 150 286 162" stroke="url(#fig)" stroke-width="18" fill="none" stroke-linecap="round"/>
       <path d="M248 250 L240 300 M298 250 L306 300" stroke="url(#fig)" stroke-width="24" fill="none" stroke-linecap="round"/>
     </g>
     <path d="M196 176 l-10 -6 m10 6 l-2 -11" stroke="#CFE3C2" stroke-opacity=".55" stroke-width="4" fill="none" stroke-linecap="round"/>`),

  tile_speak: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5E8A66"/><stop offset="1" stop-color="#2F5C44"/></linearGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     <g stroke="#F5F1E8" stroke-opacity=".9" stroke-width="7" stroke-linecap="round">
      ${[0.3, 0.55, 0.85, 0.65, 0.95, 0.5, 0.75, 0.4].map((v, i) => `<line x1="${120 + i * 38}" y1="${160 - v * 70}" x2="${120 + i * 38}" y2="${160 + v * 70}"/>`).join('')}
     </g>
     <circle cx="270" cy="160" r="150" fill="none" stroke="#fff" stroke-opacity=".12" stroke-width="3"/>`),

  tile_hydrate: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5E86A8"/><stop offset="1" stop-color="#2F5272"/></linearGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     <path d="M0 180 Q135 150 270 180 T540 180 L540 320 L0 320Z" fill="#497AA0"/>
     <path d="M0 220 Q135 195 270 220 T540 220 L540 320 L0 320Z" fill="#3C6388" opacity=".8"/>
     <path d="M270 70 C300 118 322 150 322 178 a52 52 0 0 1 -104 0 c0 -28 22 -60 52 -108 Z" fill="#DCE9F2" filter="url(#soft)"/>
     <ellipse cx="252" cy="150" rx="12" ry="26" fill="#fff" opacity=".5"/>`),

  tile_breathe: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3AA0A2"/><stop offset="1" stop-color="#17434B"/></linearGradient>
     <radialGradient id="orb" cx="50%" cy="46%" r="52%"><stop offset="0" stop-color="#F7E8C8"/><stop offset="60%" stop-color="#8FD0CE" stop-opacity=".5"/><stop offset="100%" stop-color="#8FD0CE" stop-opacity="0"/></radialGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     ${[150, 110, 72].map(r => `<ellipse cx="270" cy="162" rx="${r * 1.4}" ry="${r}" fill="none" stroke="#fff" stroke-opacity=".28" stroke-width="2.5"/>`).join('')}
     <circle cx="270" cy="150" r="78" fill="url(#orb)"/>
     <circle cx="270" cy="150" r="30" fill="#F5F1E8"/>`),

  tile_coach: wrap(T, TH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#6E5A86"/><stop offset="1" stop-color="#3A2E52"/></linearGradient>`,
    `<rect width="${T}" height="${TH}" fill="url(#s)"/>
     <circle cx="120" cy="80" r="2.5" fill="#EDE6D8"/><circle cx="430" cy="60" r="2" fill="#EDE6D8"/><circle cx="360" cy="110" r="1.6" fill="#EDE6D8"/>
     <path d="M270 70 L120 320 L420 320 Z" fill="#D4A547" opacity=".22"/>
     <rect x="246" y="86" width="48" height="210" rx="6" fill="#F0E8DA" filter="url(#soft)"/>
     <rect x="246" y="140" width="48" height="34" fill="#C2544A"/><rect x="246" y="208" width="48" height="34" fill="#C2544A"/>
     <rect x="236" y="74" width="68" height="18" rx="5" fill="#D4A547"/>
     <circle cx="270" cy="70" r="20" fill="#F7E6B2"/>`),

  hero_restore: wrap(H, HH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3A3C78"/><stop offset=".6" stop-color="#262A5A"/><stop offset="1" stop-color="#12163A"/></linearGradient>
     <radialGradient id="moon" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#F3ECD2"/><stop offset=".5" stop-color="#E7E0C4"/><stop offset="1" stop-color="#E7E0C4" stop-opacity="0"/></radialGradient>`,
    `<rect width="${H}" height="${HH}" fill="url(#s)"/>
     ${Array.from({ length: 36 }).map(() => { const x = Math.random() * H, y = Math.random() * HH * 0.7, r = Math.random() * 1.6 + 0.4; return `<circle cx="${x.toFixed(0)}" cy="${y.toFixed(0)}" r="${r.toFixed(1)}" fill="#EDE6D8" opacity="${(Math.random() * 0.6 + 0.3).toFixed(2)}"/>`; }).join('')}
     <circle cx="800" cy="150" r="120" fill="url(#moon)"/>
     <circle cx="800" cy="150" r="62" fill="#F1EAD0"/><circle cx="772" cy="138" r="54" fill="#2A2C58"/>
     <path d="M0 330 Q520 300 1040 335 L1040 440 L0 440Z" fill="#1A1E44"/>
     <path d="M0 360 Q520 335 1040 365 L1040 440 L0 440Z" fill="#141736"/>
     <g stroke="#E7E0C4" stroke-opacity=".25" stroke-width="3" stroke-linecap="round"><path d="M120 395 h150"/><path d="M160 415 h220"/></g>`),

  hero_sustain: wrap(H, HH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#A9C48C"/><stop offset="1" stop-color="#6E8C5A"/></linearGradient>
     <radialGradient id="sun" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#F6E6A8"/><stop offset="1" stop-color="#F6E6A8" stop-opacity="0"/></radialGradient>`,
    `<rect width="${H}" height="${HH}" fill="url(#s)"/>
     <circle cx="840" cy="120" r="150" fill="url(#sun)"/><circle cx="840" cy="120" r="54" fill="#F2DE94"/>
     <path d="M0 250 Q260 210 520 250 T1040 250 L1040 440 L0 440Z" fill="#8CAC72"/>
     <path d="M0 300 Q260 270 520 305 T1040 300 L1040 440 L0 440Z" fill="#6E9153"/>
     <path d="M120 150 C320 250 180 330 420 400 C640 462 520 420 980 430" fill="none" stroke="#C9E0EC" stroke-width="16" stroke-linecap="round" opacity=".85"/>
     <circle cx="150" cy="168" r="8" fill="#D4A547"/><circle cx="300" cy="300" r="8" fill="#D4A547"/><circle cx="520" cy="392" r="8" fill="#D4A547"/><circle cx="820" cy="420" r="8" fill="#D4A547"/>`),

  hero_train: wrap(H, HH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F0AE5E"/><stop offset=".5" stop-color="#B86A58"/><stop offset="1" stop-color="#2A1F46"/></linearGradient>
     <radialGradient id="sun" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#FDEBC0"/><stop offset="1" stop-color="#FDEBC0" stop-opacity="0"/></radialGradient>
     <linearGradient id="fig" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3a2e55"/><stop offset="1" stop-color="#120e24"/></linearGradient>`,
    `<rect width="${H}" height="${HH}" fill="url(#s)"/>
     <circle cx="820" cy="150" r="190" fill="url(#sun)"/><circle cx="820" cy="150" r="60" fill="#FBE4B0"/>
     <path d="M0 330 L220 170 L380 300 L560 180 L760 330 L1040 240 L1040 440 L0 440Z" fill="#3c2c54" opacity=".75"/>
     <path d="M0 380 L260 250 L470 370 L700 270 L1040 380 L1040 440 L0 440Z" fill="#231a38"/>
     <path d="M260 250 L300 312 L220 312Z" fill="#F0E4D0" opacity=".85"/>
     <ellipse cx="300" cy="392" rx="120" ry="14" fill="#000" opacity=".35"/>
     ${athlete(300, 390, 20, 'url(#fig)')}`),

  hero_fuel: wrap(H, HH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F6D6A0"/><stop offset="1" stop-color="#E49E60"/></linearGradient>
     <radialGradient id="greens" cx="42%" cy="35%" r="75%"><stop offset="0" stop-color="#9BC06E"/><stop offset="1" stop-color="#4E7A3C"/></radialGradient>
     <linearGradient id="bowl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F3ECDB"/><stop offset="1" stop-color="#CFBD9C"/></linearGradient>`,
    `<rect width="${H}" height="${HH}" fill="url(#s)"/>
     <circle cx="840" cy="120" r="64" fill="#FBE7B4"/>
     <rect y="300" width="${H}" height="140" fill="#BC7E47"/><rect y="300" width="${H}" height="12" fill="#A96F3C"/>
     <ellipse cx="520" cy="322" rx="340" ry="26" fill="#000" opacity=".2"/>
     <path d="M360 262 a160 160 0 0 0 320 0 Z" fill="url(#bowl)" filter="url(#soft)"/>
     <ellipse cx="520" cy="262" rx="160" ry="40" fill="#BBA985"/>
     <ellipse cx="520" cy="256" rx="146" ry="34" fill="url(#greens)"/>
     <circle cx="462" cy="248" r="22" fill="#E8B24C"/><circle cx="454" cy="240" r="8" fill="#F6D98C"/>
     <circle cx="576" cy="264" r="19" fill="#C0453A"/><circle cx="569" cy="258" r="7" fill="#E07A66"/>
     <circle cx="520" cy="240" r="13" fill="#EBD9A2"/>
     <path d="M260 236 q9 -20 -3 -40 M300 230 q10 -20 0 -42" stroke="#fff" stroke-opacity=".4" stroke-width="4" fill="none" stroke-linecap="round"/>
     <circle cx="770" cy="286" r="30" fill="#D98C3E"/><circle cx="760" cy="276" r="10" fill="#E9B16A" opacity=".7"/>`),

  hero_push: wrap(H, HH,
    `<linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F0C25A"/><stop offset="1" stop-color="#D98A3C"/></linearGradient>
     <radialGradient id="sun" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#FDF0C8"/><stop offset="1" stop-color="#FDF0C8" stop-opacity="0"/></radialGradient>`,
    `<rect width="${H}" height="${HH}" fill="url(#s)"/>
     <circle cx="300" cy="150" r="200" fill="url(#sun)"/><circle cx="300" cy="150" r="70" fill="#FBEBB8"/>
     <g transform="translate(770,150) rotate(14)"><path d="M0 -58 L46 0 L0 62 L-46 0 Z" fill="#2B4A74" filter="url(#soft)"/><path d="M0 -58 L0 62 M-46 0 L46 0" stroke="#1C3357" stroke-width="3"/><circle cx="0" cy="3" r="7" fill="#D4A547"/><path d="M0 62 Q-34 130 -90 180" stroke="#30507C" stroke-width="3" fill="none"/></g>
     <path d="M0 330 Q520 295 1040 335 L1040 440 L0 440Z" fill="#C98A34"/>
     <path d="M0 370 Q520 345 1040 375 L1040 440 L0 440Z" fill="#B0762A"/>`),

  motif_recovery: motif(
    `<radialGradient id="g" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#F6D98C"/><stop offset="1" stop-color="#F6D98C" stop-opacity="0"/></radialGradient>`,
    `<circle cx="400" cy="150" r="150" fill="url(#g)"/><circle cx="400" cy="150" r="58" fill="#F2C86A"/>
     <path d="M200 300 Q320 232 440 288 T640 300 L640 360 L200 360Z" fill="#CB7A52" opacity=".85"/>`),

  motif_water: motif('',
    `<path d="M160 232 Q280 202 400 232 T640 232 L640 360 L160 360Z" fill="#5E86A8"/>
     <path d="M160 272 Q280 247 400 272 T640 272 L640 360 L160 360Z" fill="#3C6388"/>
     <path d="M400 108 C432 158 456 196 456 226 a56 56 0 0 1 -112 0 c0 -30 24 -68 56 -118Z" fill="#DCE9F2" filter="url(#soft)"/>
     <ellipse cx="380" cy="196" rx="12" ry="26" fill="#fff" opacity=".5"/>`),

  motif_garmin: motif('',
    `<g fill="none" stroke-linecap="round">
       <circle cx="400" cy="180" r="92" stroke="#2A3550" stroke-width="18"/>
       <circle cx="400" cy="180" r="92" stroke="#6E9A74" stroke-width="18" stroke-dasharray="430 578" transform="rotate(-90 400 180)"/>
       <circle cx="400" cy="180" r="64" stroke="#2A3550" stroke-width="18"/>
       <circle cx="400" cy="180" r="64" stroke="#D4A547" stroke-width="18" stroke-dasharray="300 402" transform="rotate(-90 400 180)"/>
       <circle cx="400" cy="180" r="36" stroke="#2A3550" stroke-width="18"/>
       <circle cx="400" cy="180" r="36" stroke="#CB7A52" stroke-width="18" stroke-dasharray="150 226" transform="rotate(-90 400 180)"/>
     </g>`),

  motif_session: motif('',
    `<circle cx="470" cy="120" r="44" fill="#E7C98A" opacity=".8"/>
     <path d="M180 320 L300 170 L380 270 L470 160 L600 320 Z" fill="#3c2c54"/>
     <path d="M300 170 L338 222 L262 222Z" fill="#F0E4D0" opacity=".85"/>`),

  motif_meditation: motif(
    `<radialGradient id="o" cx="50%" cy="46%" r="52%"><stop offset="0" stop-color="#F7E8C8"/><stop offset="55%" stop-color="#9385CC" stop-opacity=".6"/><stop offset="100%" stop-color="#9385CC" stop-opacity="0"/></radialGradient>`,
    `${[150, 110, 74].map(r => `<circle cx="400" cy="180" r="${r}" fill="none" stroke="#C9BEE6" stroke-opacity=".3" stroke-width="2.5"/>`).join('')}
     <circle cx="400" cy="180" r="100" fill="url(#o)"/><circle cx="400" cy="180" r="34" fill="#F5F1E8"/>`),

  motif_fuel: motif(
    `<linearGradient id="bw" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F3ECDB"/><stop offset="1" stop-color="#CFBD9C"/></linearGradient>
     <radialGradient id="gr" cx="42%" cy="35%" r="75%"><stop offset="0" stop-color="#9BC06E"/><stop offset="1" stop-color="#4E7A3C"/></radialGradient>`,
    `<path d="M300 180 a100 100 0 0 0 200 0 Z" fill="url(#bw)" filter="url(#soft)"/>
     <ellipse cx="400" cy="180" rx="100" ry="26" fill="#BBA985"/>
     <ellipse cx="400" cy="176" rx="90" ry="22" fill="url(#gr)"/>
     <circle cx="366" cy="172" r="14" fill="#E8B24C"/><circle cx="438" cy="184" r="12" fill="#C0453A"/><circle cx="400" cy="166" r="9" fill="#EBD9A2"/>`),

  motif_supplement: motif('',
    `<path d="M360 240 C360 160 440 120 500 120 C500 200 420 240 360 240Z" fill="#6E9A74" filter="url(#soft)"/>
     <path d="M360 240 C390 200 440 160 500 120" stroke="#3F6147" stroke-width="4" fill="none"/>
     <g transform="rotate(35 410 210)"><rect x="372" y="196" width="76" height="34" rx="17" fill="#E6B24C"/><rect x="372" y="196" width="38" height="34" rx="17" fill="#F0E8DA"/></g>`),

  motif_progress: motif('',
    `<g fill="#EDE6D8"><circle cx="320" cy="90" r="2.5"/><circle cx="430" cy="70" r="2"/><circle cx="500" cy="120" r="2.4"/><circle cx="380" cy="140" r="1.8"/></g>
     <polyline points="320,90 380,140 430,70 500,120" fill="none" stroke="#D4A547" stroke-opacity=".6" stroke-width="2"/>
     <path d="M240 320 L360 180 L440 260 L520 170 L600 320 Z" fill="#2A3550"/>
     <path d="M360 180 L398 232 L322 232Z" fill="#9FB0C8" opacity=".6"/>`),

  motif_body: motif('',
    `<g fill="#3a4a63" filter="url(#soft)">
       <circle cx="400" cy="96" r="26"/>
       <rect x="372" y="128" width="56" height="120" rx="20"/>
       <rect x="378" y="240" width="18" height="90" rx="9"/><rect x="404" y="240" width="18" height="90" rx="9"/>
       <rect x="356" y="140" width="16" height="80" rx="8"/><rect x="428" y="140" width="16" height="80" rx="8"/>
     </g>`),

  motif_mood: motif('',
    `<path d="M300 258 A110 110 0 0 1 500 258" fill="none" stroke="#D4A547" stroke-opacity=".5" stroke-width="3"/>
     <circle cx="400" cy="150" r="30" fill="#F2C86A"/>
     <g fill="#9385CC">${[320, 360, 400, 440, 480].map(x => `<circle cx="${x}" cy="300" r="7"/>`).join('')}</g>`),

  motif_coach: motif('',
    `<path d="M400 120 L300 330 L500 330 Z" fill="#D4A547" opacity=".22"/>
     <rect x="384" y="150" width="32" height="180" rx="5" fill="#F0E8DA" filter="url(#soft)"/>
     <rect x="384" y="196" width="32" height="26" fill="#C2544A"/><rect x="384" y="252" width="32" height="26" fill="#C2544A"/>
     <rect x="376" y="140" width="48" height="16" rx="5" fill="#D4A547"/>
     <circle cx="400" cy="136" r="16" fill="#F7E6B2"/>`),
};

(async () => {
  const b = await chromium.launch();
  for (const [name, svg] of Object.entries(art)) {
    const m = svg.match(/width="(\d+)" height="(\d+)"/);
    const w = +m[1], h = +m[2];
    const isMotif = name.startsWith('motif_');
    const p = await b.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 2 });
    const bg = isMotif ? 'transparent' : '#000';
    await p.setContent(`<!doctype html><html><head><style>*{margin:0;padding:0}html,body{width:${w}px;height:${h}px;overflow:hidden;background:${bg}}</style></head><body>${svg}</body></html>`);
    await p.waitForTimeout(150);
    const el = await p.$('svg');
    await el.screenshot({ path: `app/src/main/res/drawable-nodpi/${name}.png`, omitBackground: isMotif });
    await p.close();
    console.log('rendered', name, w + 'x' + h);
  }
  await b.close();
})();
