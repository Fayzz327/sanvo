// Variables used by Scriptable.
// These must be at the very top of the file. Do not edit.
// icon-color: deep-green; icon-glyph: terminal;

/**
 * Sanvo v3 for iPhone (Scriptable) -- 100% Free Forever (No 7-day expiry)
 * - 10 Languages (EN, ID, JA, ZH, RU, AR, DE, FR, IT, JV) with free From -> To & Swap
 * - Per-word curated Visual Illustration Cards rendered via DrawContext
 * - Auto-caches 320-concept x 10-language vocab.json from GitHub for full offline use
 * - Per-language SRS (Box 0-5), Daily Streak, Quiz Mode, Flashcards, Custom Words, Search
 * - Lock Screen (Rectangular, Inline, Circular) & Home Screen (Small, Medium, Large)
 * - 4 Themes: terminal (default), sticky, gradient, flashcard
 */

const VOCAB_URL = "https://raw.githubusercontent.com/Fayzz327/sanvo/main/ios-app/Shared/vocab.json";
const VOCAB_CACHE_FILE = "sanvo_vocab_cache_v3.json";
const STATE_FILE = "sanvo_state_v3.json";

const LANGS = {
  en: { name: "Inggris (English)", short: "Inggris", code: "EN" },
  id: { name: "Indonesia", short: "Indonesia", code: "ID" },
  ja: { name: "Jepang (\u65E5\u672C\u8A9E)", short: "Jepang", code: "JA" },
  zh: { name: "Mandarin (\u4E2D\u6587)", short: "Mandarin", code: "ZH" },
  ru: { name: "Rusia (\u0420\u0443\u0441\u0441\u043A\u0438\u0439)", short: "Rusia", code: "RU" },
  ar: { name: "Arab (\u0627\u0644\u0639\u0631\u0628\u064A\u0629)", short: "Arab", code: "AR" },
  de: { name: "Jerman (Deutsch)", short: "Jerman", code: "DE" },
  fr: { name: "Prancis (Fran\u00E7ais)", short: "Prancis", code: "FR" },
  it: { name: "Italia (Italiano)", short: "Italia", code: "IT" },
  jv: { name: "Jawa (Ngoko)", short: "Jawa", code: "JV" },
};

const TOPICS = {
  daily: "Daily Life",
  tech: "Technology",
  academic: "Academic",
  business: "Business",
  travel: "Travel",
  emotions: "Emotions",
};

const LEVEL_GROUPS = {
  starter: { label: "Just starting (A1-C1)", levels: ["A1", "A2", "B1", "B2", "C1"] },
  intermediate: { label: "Intermediate (B1-C1)", levels: ["B1", "B2", "C1"] },
  advanced: { label: "I know it well (B2-C1)", levels: ["B2", "C1"] },
};

const LEVEL_RANK = { A1: 1, A2: 2, B1: 3, B2: 4, C1: 5 };
const SRS_INTERVAL_DAYS = [0, 1, 3, 7, 14, 30];

const DEFAULT_STATE = {
  learnLang: "en",
  nativeLang: "id",
  topics: ["daily", "tech", "academic"],
  levelGroup: "starter",
  dailyGoal: 15,
  intervalMin: 1,
  theme: "terminal",
  srs: {},
  customVocab: [],
  todayDate: "",
  todayWords: [],
  todayDone: [],
  manualOffset: 0,
  streak: 0,
  lastActiveDate: "",
  quizCorrectTotal: 0,
  quizTotal: 0,
};

// Built-in offline starter fallback (used only if very first launch has no internet)
const FALLBACK_CONCEPTS = [
  {
    id: "breakfast",
    topic: "daily",
    level: "A1",
    pos: "noun",
    v: { e: "\uD83C\uDF73", sf: "fork.knife", c: "F59E0B", bg: "2A1A06" },
    t: {
      en: { w: "breakfast", r: "brekfest", x: "I eat eggs for breakfast.", xr: "" },
      id: { w: "sarapan", r: "", x: "Aku makan telur untuk sarapan.", xr: "" },
      ja: { w: "\u671D\u3054\u306F\u3093", r: "\u3042\u3055\u3054\u306F\u3093 \u00B7 asagohan", x: "\u671D\u3054\u306F\u3093\u306B\u5375\u3092\u98DF\u3079\u307E\u3059\u3002", xr: "asagohan ni tamago o tabemasu." },
    },
  },
  {
    id: "device",
    topic: "tech",
    level: "A1",
    pos: "noun",
    v: { e: "\uD83D\uDCF1", sf: "iphone", c: "38BDF8", bg: "082233" },
    t: {
      en: { w: "device", r: "divais", x: "Sync your notes on every device.", xr: "" },
      id: { w: "perangkat", r: "", x: "Sinkronkan catatanmu di setiap perangkat.", xr: "" },
    },
  },
  {
    id: "research",
    topic: "academic",
    level: "A1",
    pos: "noun",
    v: { e: "\uD83D\uDD2C", sf: "magnifyingglass", c: "38BDF8", bg: "082233" },
    t: {
      en: { w: "research", r: "riserc", x: "She is doing research on sleep.", xr: "" },
      id: { w: "penelitian", r: "", x: "Dia sedang melakukan penelitian tentang tidur.", xr: "" },
    },
  },
  {
    id: "journey",
    topic: "travel",
    level: "A1",
    pos: "noun",
    v: { e: "\uD83E\uDDED", sf: "map.fill", c: "2DD4BF", bg: "082624" },
    t: {
      en: { w: "journey", r: "jerni", x: "The journey took six hours.", xr: "" },
      id: { w: "perjalanan", r: "", x: "Perjalanan itu memakan waktu enam jam.", xr: "" },
    },
  },
  {
    id: "grateful",
    topic: "emotions",
    level: "A2",
    pos: "adj",
    v: { e: "\uD83D\uDE4F", sf: "heart.fill", c: "4ADE80", bg: "0A2918" },
    t: {
      en: { w: "grateful", r: "greitful", x: "I am grateful for your help.", xr: "" },
      id: { w: "bersyukur", r: "", x: "Aku bersyukur atas bantuanmu.", xr: "" },
    },
  },
];

// ==================== File & Vocab Cache ====================
function getFM() {
  return FileManager.local();
}

function getPath(name) {
  const fm = getFM();
  return fm.joinPath(fm.documentsDirectory(), name);
}

async function loadConcepts(forceRefresh = false) {
  const fm = getFM();
  const cachePath = getPath(VOCAB_CACHE_FILE);

  if (!forceRefresh && fm.fileExists(cachePath)) {
    try {
      const cached = JSON.parse(fm.readString(cachePath));
      if (Array.isArray(cached) && cached.length > 0) return cached;
    } catch (e) {
      // fall through to network fetch
    }
  }

  try {
    const req = new Request(VOCAB_URL);
    req.timeoutInterval = 10;
    const data = await req.loadJSON();
    if (Array.isArray(data) && data.length > 0) {
      fm.writeString(cachePath, JSON.stringify(data));
      return data;
    }
  } catch (e) {
    // offline fallback below
  }

  if (fm.fileExists(cachePath)) {
    try {
      const cached = JSON.parse(fm.readString(cachePath));
      if (Array.isArray(cached) && cached.length > 0) return cached;
    } catch (e) {
      // ignore
    }
  }

  return FALLBACK_CONCEPTS;
}

function loadState() {
  const fm = getFM();
  const path = getPath(STATE_FILE);
  if (fm.fileExists(path)) {
    try {
      const parsed = JSON.parse(fm.readString(path));
      const merged = {
        ...DEFAULT_STATE,
        ...parsed,
        topics: Array.isArray(parsed.topics) && parsed.topics.length ? parsed.topics : [...DEFAULT_STATE.topics],
        srs: parsed.srs && typeof parsed.srs === "object" ? parsed.srs : {},
        customVocab: Array.isArray(parsed.customVocab) ? parsed.customVocab : [],
        todayWords: Array.isArray(parsed.todayWords) ? parsed.todayWords : [],
        todayDone: Array.isArray(parsed.todayDone) ? parsed.todayDone : [],
      };
      if (!LANGS[merged.learnLang]) merged.learnLang = "en";
      if (!LANGS[merged.nativeLang]) merged.nativeLang = "id";
      if (merged.learnLang === merged.nativeLang) {
        merged.nativeLang = merged.learnLang === "id" ? "en" : "id";
      }
      return merged;
    } catch (e) {
      // fall through
    }
  }
  return {
    ...DEFAULT_STATE,
    topics: [...DEFAULT_STATE.topics],
    srs: {},
    customVocab: [],
    todayWords: [],
    todayDone: [],
  };
}

function saveState(state) {
  const fm = getFM();
  fm.writeString(getPath(STATE_FILE), JSON.stringify(state, null, 2));
}

// ==================== Date & SRS Engine ====================
function formatDate(d) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function getTodayKey() {
  return formatDate(new Date());
}

function addDaysKey(baseStr, days) {
  const parts = baseStr.split("-").map(Number);
  const d = new Date(parts[0], parts[1] - 1, parts[2]);
  d.setDate(d.getDate() + days);
  return formatDate(d);
}

function daysBetween(a, b) {
  if (!a || !b) return 999;
  const pa = a.split("-").map(Number);
  const pb = b.split("-").map(Number);
  const ta = new Date(pa[0], pa[1] - 1, pa[2]).getTime();
  const tb = new Date(pb[0], pb[1] - 1, pb[2]).getTime();
  return Math.round((tb - ta) / (24 * 60 * 60 * 1000));
}

function posLabel(pos) {
  const map = {
    noun: "kata benda",
    verb: "kata kerja",
    adj: "kata sifat",
    adv: "kata keterangan",
  };
  return map[pos] || pos || "kata";
}

function resolveConcept(concept, learnLang, nativeLang) {
  const t = concept.t || {};
  const src = t[learnLang] || t.en || { w: concept.id, r: "", x: "", xr: "" };
  const dst = t[nativeLang] || t.id || t.en || { w: concept.id, r: "", x: "", xr: "" };
  const v = concept.v || { e: "\u2728", sf: "sparkles", c: "4ADE80", bg: "0C291E" };
  return {
    conceptId: concept.id,
    word: src.w || concept.id,
    phonetic: src.r || "",
    pos: posLabel(concept.pos),
    meaning: dst.w || concept.id,
    example: src.x || "",
    exampleReading: src.xr || "",
    exampleTranslation: dst.x || "",
    topic: concept.topic || "daily",
    level: concept.level || "A1",
    visual: {
      e: v.e || "\u2728",
      sf: v.sf || "sparkles",
      c: v.c || "4ADE80",
      bg: v.bg || "0C291E",
    },
  };
}

function getAllEntries(state, concepts) {
  const seen = new Set();
  const list = [];

  const matchingCustom = (state.customVocab || []).filter(
    (c) =>
      (c.learnLang === state.learnLang && c.nativeLang === state.nativeLang) ||
      (c.learnLang === state.nativeLang && c.nativeLang === state.learnLang)
  );

  for (const c of matchingCustom) {
    const cid = c.conceptId;
    if (seen.has(cid.toLowerCase())) continue;
    seen.add(cid.toLowerCase());
    const concept = {
      id: cid,
      topic: "custom",
      level: c.level || "B1",
      pos: "custom",
      v: { e: c.emoji || "\u2728", sf: "star.fill", c: "4ADE80", bg: "0C291E" },
      t: {
        [c.learnLang]: { w: c.word, r: c.phonetic || "", x: c.example || c.word, xr: "" },
        [c.nativeLang]: { w: c.meaning, r: "", x: c.exampleTranslation || c.meaning, xr: "" },
      },
    };
    list.push(resolveConcept(concept, state.learnLang, state.nativeLang));
  }

  for (const concept of concepts) {
    if (seen.has(concept.id.toLowerCase())) continue;
    seen.add(concept.id.toLowerCase());
    list.push(resolveConcept(concept, state.learnLang, state.nativeLang));
  }

  return list;
}

function srsKey(conceptId, learnLang) {
  return `${learnLang}:${conceptId}`;
}

function getSrsBox(state, conceptId) {
  const rec = state.srs[srsKey(conceptId, state.learnLang)];
  return (rec && rec.box) || 0;
}

function recordActivity(state) {
  const today = getTodayKey();
  if (state.lastActiveDate === today) return;
  const diff = daysBetween(state.lastActiveDate, today);
  state.streak = diff === 1 ? (state.streak || 0) + 1 : 1;
  state.lastActiveDate = today;
}

function promoteWord(state, conceptId) {
  const today = getTodayKey();
  const key = srsKey(conceptId, state.learnLang);
  const current = getSrsBox(state, conceptId);
  const nextBox = Math.min(SRS_INTERVAL_DAYS.length - 1, current + 1);
  state.srs[key] = {
    box: nextBox,
    nextDue: addDaysKey(today, SRS_INTERVAL_DAYS[nextBox]),
    lastSeen: today,
  };
  if (!state.todayDone.includes(conceptId)) {
    state.todayDone.push(conceptId);
  }
  recordActivity(state);
  saveState(state);
}

function demoteWord(state, conceptId) {
  const today = getTodayKey();
  const key = srsKey(conceptId, state.learnLang);
  state.srs[key] = {
    box: 0,
    nextDue: today,
    lastSeen: today,
  };
  state.todayDone = state.todayDone.filter((id) => id !== conceptId);
  recordActivity(state);
  saveState(state);
}

function countMastered(state) {
  const prefix = `${state.learnLang}:`;
  return Object.entries(state.srs).filter(
    ([k, rec]) => k.startsWith(prefix) && rec && rec.box >= 1
  ).length;
}

function hashSeed(str) {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

function buildDailyDeck(state, concepts, forceRebuild = false) {
  const today = getTodayKey();
  const all = getAllEntries(state, concepts);
  const byId = new Map(all.map((e) => [e.conceptId, e]));
  const allowedLevels = (LEVEL_GROUPS[state.levelGroup] || LEVEL_GROUPS.starter).levels;

  if (!forceRebuild && state.todayDate === today && state.todayWords.length > 0) {
    const existing = state.todayWords.map((id) => byId.get(id)).filter(Boolean);
    if (existing.length > 0) return existing;
  }

  const pool = all.filter(
    (v) => v.topic === "custom" || (state.topics.includes(v.topic) && allowedLevels.includes(v.level))
  );
  const activePool = pool.length ? pool : all;
  const seed = `${today}:${state.learnLang}`;

  const dueReview = activePool
    .filter((v) => {
      const rec = state.srs[srsKey(v.conceptId, state.learnLang)];
      return rec && rec.box > 0 && rec.nextDue <= today;
    })
    .sort((a, b) => hashSeed(seed + a.conceptId) - hashSeed(seed + b.conceptId));

  const newWords = activePool
    .filter((v) => getSrsBox(state, v.conceptId) === 0)
    .sort((a, b) => {
      const rd = (LEVEL_RANK[a.level] || 1) - (LEVEL_RANK[b.level] || 1);
      if (rd !== 0) return rd;
      return hashSeed(seed + a.conceptId) - hashSeed(seed + b.conceptId);
    });

  let selected = [...dueReview, ...newWords].slice(0, state.dailyGoal);
  if (selected.length < state.dailyGoal) {
    const chosen = new Set(selected.map((v) => v.conceptId));
    const extras = activePool
      .filter((v) => !chosen.has(v.conceptId))
      .sort((a, b) => hashSeed(seed + a.conceptId) - hashSeed(seed + b.conceptId));
    selected = [...selected, ...extras].slice(0, Math.min(state.dailyGoal, activePool.length));
  }

  state.todayDate = today;
  state.todayWords = selected.map((v) => v.conceptId);
  state.todayDone = [];
  state.manualOffset = 0;
  saveState(state);
  return selected;
}

function getCurrentWordInfo(state, concepts) {
  const deck = buildDailyDeck(state, concepts);
  const doneSet = new Set(state.todayDone);
  const remaining = deck.filter((v) => !doneSet.has(v.conceptId));
  const doneCount = deck.length - remaining.length;

  const activeList = remaining.length > 0 ? remaining : deck;
  const intervalMs = Math.max(1, state.intervalMin) * 60 * 1000;
  const slot = Math.floor(Date.now() / intervalMs);
  const idx = (((slot + (state.manualOffset || 0)) % activeList.length) + activeList.length) % activeList.length;

  const entry = activeList[idx];
  const nextWords = [];
  for (let i = 1; i <= Math.min(4, activeList.length - 1); i++) {
    nextWords.push(activeList[(idx + i) % activeList.length]);
  }

  const lCode = LANGS[state.learnLang].code;
  const nCode = LANGS[state.nativeLang].code;

  return {
    entry,
    box: getSrsBox(state, entry.conceptId),
    doneCount,
    totalCount: deck.length,
    allDone: remaining.length === 0,
    deck,
    nextWords,
    streak: state.streak || 0,
    pairBadge: `${lCode}\u2192${nCode}`,
  };
}

// ==================== Visual Illustration Renderer ====================
function drawVisualBadge(visual, px = 112) {
  const ctx = new DrawContext();
  ctx.size = new Size(px, px);
  ctx.opaque = false;
  ctx.respectScreenScale = true;

  const pad = 3;
  const r = px * 0.26;
  const rect = new Rect(pad, pad, px - pad * 2, px - pad * 2);
  const path = new Path();
  path.addRoundedRect(rect, r, r);

  ctx.addPath(path);
  ctx.setFillColor(new Color("#" + (visual.bg || "0C291E")));
  ctx.fillPath();

  // Subtle top highlight wash
  const glowPath = new Path();
  glowPath.addRoundedRect(rect, r, r);
  ctx.addPath(glowPath);
  ctx.setFillColor(new Color("#" + (visual.c || "4ADE80"), 0.2));
  ctx.fillPath();

  // Glowing border
  ctx.addPath(path);
  ctx.setStrokeColor(new Color("#" + (visual.c || "4ADE80"), 0.72));
  ctx.setLineWidth(Math.max(2, Math.round(px * 0.03)));
  ctx.strokePath();

  // Centered emoji
  const fontSize = Math.round(px * 0.52);
  ctx.setFont(Font.systemFont(fontSize));
  ctx.setTextAlignedCenter();
  ctx.setTextColor(Color.white());
  const yOffset = Math.round((px - fontSize * 1.18) / 2);
  ctx.drawTextInRect(visual.e || "\u2728", new Rect(0, yOffset, px, fontSize * 1.35));

  return ctx.getImage();
}

function addVisualToStack(stack, visual, ptSize) {
  const img = stack.addImage(drawVisualBadge(visual, ptSize * 2));
  img.imageSize = new Size(ptSize, ptSize);
  img.cornerRadius = Math.round(ptSize * 0.26);
}

function safeSymbol(name) {
  return SFSymbol.named(name) || SFSymbol.named("sparkles");
}

// ==================== Widget Renderers ====================
function buildLockScreenInline(info) {
  const w = new ListWidget();
  const e = info.entry;
  const t = w.addText(`${e.visual.e} ${e.word} = ${e.meaning}`);
  t.font = Font.mediumSystemFont(13);
  return w;
}

function buildLockScreenRectangular(info) {
  const w = new ListWidget();
  w.setPadding(2, 2, 2, 2);
  const e = info.entry;

  const top = w.addStack();
  top.layoutHorizontally();
  top.centerAlignContent();

  const sym = safeSymbol(e.visual.sf);
  if (sym) {
    const icon = top.addImage(sym.image);
    icon.imageSize = new Size(12, 12);
    top.addSpacer(4);
  }

  const wordText = top.addText(e.word);
  wordText.font = new Font("Menlo-Bold", 14);
  wordText.lineLimit = 1;
  wordText.minimumScaleFactor = 0.65;

  top.addSpacer();
  const lvl = top.addText(e.level);
  lvl.font = new Font("Menlo", 10);
  lvl.textOpacity = 0.7;

  const meta = e.phonetic ? `/${e.phonetic}/ \u00B7 ${e.meaning}` : `${info.pairBadge} \u00B7 ${e.meaning}`;
  const phon = w.addText(meta);
  phon.font = Font.semiboldSystemFont(11);
  phon.lineLimit = 1;
  phon.minimumScaleFactor = 0.72;

  const ex = w.addText(e.exampleTranslation || e.example);
  ex.font = Font.systemFont(10);
  ex.textOpacity = 0.82;
  ex.lineLimit = 1;
  ex.minimumScaleFactor = 0.74;

  return w;
}

function buildLockScreenCircular(info) {
  const w = new ListWidget();
  const e = info.entry;
  const sym = safeSymbol(e.visual.sf);
  if (sym) {
    const icon = w.addImage(sym.image);
    icon.imageSize = new Size(15, 15);
    icon.centerAlignImage();
  }
  const t2 = w.addText(e.word);
  t2.font = Font.semiboldSystemFont(10);
  t2.lineLimit = 1;
  t2.minimumScaleFactor = 0.5;
  t2.centerAlignText();
  return w;
}

function addTrafficLights(stack) {
  const colors = ["#ff5f56", "#ffbd2e", "#27c93f"];
  for (let i = 0; i < colors.length; i++) {
    const sym = SFSymbol.named("circle.fill");
    const img = stack.addImage(sym.image);
    img.imageSize = new Size(8, 8);
    img.tintColor = new Color(colors[i]);
    if (i < colors.length - 1) stack.addSpacer(4);
  }
}

function actionUrl(action, extra = "") {
  try {
    const base = URLScheme.forRunningScript();
    const sep = base.includes("?") ? "&" : "?";
    return `${base}${sep}action=${encodeURIComponent(action)}${extra}`;
  } catch (e) {
    return "";
  }
}

function addWidgetActionBar(container, entry, style = "terminal", isMedium = false) {
  const bar = container.addStack();
  bar.layoutHorizontally();
  bar.centerAlignContent();
  bar.spacing = isMedium ? 5 : 8;

  const isLight = style === "sticky";
  const primaryBg =
    style === "terminal" || style === "flashcard"
      ? new Color("#16a34a", 0.92)
      : style === "sticky"
        ? new Color("#16a34a")
        : new Color("#ffffff", 0.92);
  const primaryText = style === "gradient" ? new Color("#4c1d95") : Color.white();
  const secondaryBg = isLight ? new Color("#1f2937", 0.1) : new Color("#ffffff", 0.12);
  const secondaryText = isLight ? new Color("#1f2937") : new Color("#f1f5f9");

  const buttons = [
    { label: "\u2713 Hafal", url: actionUrl("known", `&cid=${encodeURIComponent(entry.conceptId)}`), primary: true },
    { label: "\u2192 Next", url: actionUrl("next"), primary: false },
    { label: "\u26A1 Kuis", url: actionUrl("quiz"), primary: false },
    { label: "\u2699 Menu", url: actionUrl("menu"), primary: false },
  ];

  for (const b of buttons) {
    const pill = bar.addStack();
    pill.layoutHorizontally();
    pill.centerAlignContent();
    pill.backgroundColor = b.primary ? primaryBg : secondaryBg;
    pill.cornerRadius = isMedium ? 7 : 9;
    pill.setPadding(isMedium ? 4 : 6, isMedium ? 7 : 10, isMedium ? 4 : 6, isMedium ? 7 : 10);
    if (b.url) pill.url = b.url;

    const txt = pill.addText(b.label);
    txt.font = Font.semiboldSystemFont(isMedium ? 10 : 12);
    txt.textColor = b.primary ? primaryText : secondaryText;
    txt.lineLimit = 1;
    txt.minimumScaleFactor = 0.75;
  }
}

function appendLargeQueue(w, info, isDark = true) {
  w.addSpacer(6);
  const divider = w.addStack();
  divider.size = new Size(280, 1);
  divider.backgroundColor = isDark ? new Color("#ffffff", 0.14) : new Color("#000000", 0.12);
  w.addSpacer(5);

  const label = w.addText("NEXT TODAY");
  label.font = new Font("Menlo-Bold", 10);
  label.textColor = isDark ? new Color("#8ba89c") : new Color("#6b7280");
  w.addSpacer(3);

  for (const item of info.nextWords) {
    const row = w.addStack();
    row.layoutHorizontally();
    row.centerAlignContent();
    const ico = row.addText(`${item.visual.e} `);
    ico.font = Font.systemFont(12);
    const wTxt = row.addText(item.word);
    wTxt.font = new Font("Menlo-Bold", 12);
    wTxt.textColor = isDark ? new Color("#f8fafc") : new Color("#111827");
    wTxt.lineLimit = 1;
    row.addSpacer(5);
    const mTxt = row.addText(`\u2014 ${item.meaning}`);
    mTxt.font = Font.systemFont(12);
    mTxt.textColor = isDark ? new Color("#94a3b8") : new Color("#4b5563");
    mTxt.lineLimit = 1;
    row.addSpacer();
    const lv = row.addText(item.level);
    lv.font = new Font("Menlo", 10);
    lv.textColor = isDark ? new Color("#4ade80") : new Color("#6b7280");
    w.addSpacer(2);
  }
}

function buildTerminalWidget(info, family, state) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#090d10"), new Color("#0c1d18"), new Color("#0a0e12")];
  grad.locations = [0.0, 0.55, 1.0];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(isMedium ? 8 : isSmall ? 11 : 14, isSmall ? 11 : 15, isMedium ? 8 : isSmall ? 11 : 14, isSmall ? 11 : 15);

  const header = w.addStack();
  header.layoutHorizontally();
  header.centerAlignContent();
  addTrafficLights(header);
  if (!isSmall) {
    header.addSpacer(6);
    const pair = header.addText(info.pairBadge);
    pair.font = new Font("Menlo-Bold", 9);
    pair.textColor = new Color("#4ade80");
  }
  header.addSpacer();
  const streakStr = info.streak > 0 && !isSmall ? ` \u00B7 \uD83D\uDD25${info.streak}` : "";
  const progress = header.addText(`words ${info.doneCount}/${info.totalCount}${streakStr}`);
  progress.font = new Font("Menlo", isSmall ? 9 : 10);
  progress.textColor = new Color("#8ba89c");

  w.addSpacer(isMedium ? 2 : 5);

  // Word + Visual Badge row
  const mid = w.addStack();
  mid.layoutHorizontally();
  mid.centerAlignContent();

  const left = mid.addStack();
  left.layoutVertically();

  const cmdText = info.allDone
    ? "~ % sanvo --done \u2713"
    : info.box > 0
      ? `~ % sanvo --${state.learnLang} --srs-lv${info.box}`
      : `~ % sanvo --${state.learnLang} --today`;
  const cmd = left.addText(cmdText);
  cmd.font = new Font("Menlo", isSmall || isMedium ? 9 : 11);
  cmd.textColor = new Color("#889992");
  cmd.lineLimit = 1;

  left.addSpacer(2);

  const wordRow = left.addStack();
  wordRow.layoutHorizontally();
  wordRow.centerAlignContent();

  const arrow = wordRow.addText("> ");
  arrow.font = new Font("Menlo-Bold", isSmall ? 15 : isMedium ? 18 : 22);
  arrow.textColor = new Color("#4ade80");

  const wordTxt = wordRow.addText(e.word);
  wordTxt.font = new Font("Menlo-Bold", isSmall ? 15 : isMedium ? 18 : 22);
  wordTxt.textColor = new Color("#ffffff");
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.56;

  wordRow.addSpacer(4);
  const cursor = wordRow.addStack();
  cursor.size = new Size(isSmall ? 6 : isMedium ? 8 : 9, isSmall ? 15 : isMedium ? 18 : 22);
  cursor.backgroundColor = new Color("#4ade80");
  cursor.cornerRadius = 1;

  left.addSpacer(2);

  const metaTxt = e.phonetic ? `# ${e.phonetic}  [${e.level}]` : `# ${e.pos}  [${e.level}]`;
  const phon = left.addText(metaTxt);
  phon.font = new Font("Menlo", isSmall || isMedium ? 10 : 12);
  phon.textColor = new Color("#9ca3af");
  phon.lineLimit = 1;
  phon.minimumScaleFactor = 0.72;

  left.addSpacer(1);

  const meaning = left.addText(`// ${e.meaning}`);
  meaning.font = new Font("Menlo-Bold", isSmall || isMedium ? 11 : 13);
  meaning.textColor = new Color("#4ade80");
  meaning.lineLimit = isSmall ? 2 : 1;
  meaning.minimumScaleFactor = 0.75;

  mid.addSpacer();
  addVisualToStack(mid, e.visual, isSmall ? 32 : isMedium ? 46 : 54);

  if (!isSmall) {
    w.addSpacer(isMedium ? 2 : 4);
    const ex = w.addText(`// ${e.example}`);
    ex.font = new Font("Menlo", isMedium ? 10 : 11);
    ex.textColor = new Color("#e2e8f0");
    ex.lineLimit = isMedium ? 1 : 2;
    ex.minimumScaleFactor = 0.72;

    if (isLarge && e.exampleReading) {
      const exR = w.addText(`// (${e.exampleReading})`);
      exR.font = new Font("Menlo", 10);
      exR.textColor = new Color("#8ba89c");
      exR.lineLimit = 1;
      exR.minimumScaleFactor = 0.72;
    }

    if (e.exampleTranslation) {
      const exId = w.addText(`// \u21B3 ${e.exampleTranslation}`);
      exId.font = new Font("Menlo", isMedium ? 9 : 11);
      exId.textColor = new Color("#94a3b8");
      exId.lineLimit = isMedium ? 1 : 2;
      exId.minimumScaleFactor = 0.72;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(w, info, true);
  }

  w.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(w, e, "terminal", isMedium);
  }
  return w;
}

function buildStickyWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#f97316"), new Color("#ec4899")];
  grad.locations = [0, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(8, 8, 8, 8);

  const note = w.addStack();
  note.layoutVertically();
  note.backgroundColor = new Color("#fef9c3");
  note.cornerRadius = 12;
  note.setPadding(isMedium ? 8 : 11, 11, isMedium ? 8 : 11, 11);

  const mid = note.addStack();
  mid.layoutHorizontally();
  mid.centerAlignContent();

  const left = mid.addStack();
  left.layoutVertically();

  const top = left.addStack();
  top.layoutHorizontally();
  const wordTxt = top.addText(e.word);
  wordTxt.font = Font.boldSystemFont(isSmall ? 16 : isMedium ? 18 : 21);
  wordTxt.textColor = new Color("#1f2937");
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.65;
  top.addSpacer();
  if (!isSmall) {
    const count = top.addText(`${info.pairBadge} \u00B7 ${info.doneCount}/${info.totalCount}`);
    count.font = Font.mediumSystemFont(10);
    count.textColor = new Color("#6b7280");
  }

  const subMeta = e.phonetic ? `/${e.phonetic}/ \u00B7 ${e.level}` : `${e.pos} \u00B7 ${e.level}`;
  const phon = left.addText(subMeta);
  phon.font = Font.italicSystemFont(isSmall ? 10 : 11);
  phon.textColor = new Color("#6b7280");
  phon.lineLimit = 1;

  const meaning = left.addText(`= ${e.meaning}`);
  meaning.font = Font.semiboldSystemFont(isSmall ? 12 : 14);
  meaning.textColor = new Color("#111827");
  meaning.lineLimit = isMedium ? 1 : 2;

  mid.addSpacer(6);
  addVisualToStack(mid, e.visual, isSmall ? 32 : isMedium ? 44 : 52);

  if (!isSmall) {
    note.addSpacer(2);
    const ex = note.addText(e.example);
    ex.font = Font.systemFont(isMedium ? 10 : 11);
    ex.textColor = new Color("#374151");
    ex.lineLimit = isMedium ? 1 : 2;
    ex.minimumScaleFactor = 0.75;
    if (e.exampleTranslation) {
      const exId = note.addText(`\u21B3 ${e.exampleTranslation}`);
      exId.font = Font.italicSystemFont(isMedium ? 9 : 11);
      exId.textColor = new Color("#6b7280");
      exId.lineLimit = isMedium ? 1 : 2;
      exId.minimumScaleFactor = 0.75;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(note, info, false);
  }

  note.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(note, e, "sticky", isMedium);
  }
  return w;
}

function buildGradientWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#4c1d95"), new Color("#9333ea"), new Color("#ec4899")];
  grad.locations = [0, 0.55, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(isMedium ? 10 : 14, isSmall ? 11 : 15, isMedium ? 10 : 14, isSmall ? 11 : 15);

  const mid = w.addStack();
  mid.layoutHorizontally();
  mid.centerAlignContent();

  const left = mid.addStack();
  left.layoutVertically();

  const top = left.addStack();
  top.layoutHorizontally();
  top.centerAlignContent();
  const wordTxt = top.addText(e.word);
  wordTxt.font = Font.boldSystemFont(isSmall ? 17 : isMedium ? 20 : 24);
  wordTxt.textColor = Color.white();
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.62;
  if (!isSmall) {
    top.addSpacer(6);
    const badge = top.addText(`${info.pairBadge} \u00B7 ${info.doneCount}/${info.totalCount}`);
    badge.font = Font.semiboldSystemFont(10);
    badge.textColor = new Color("#ffffff", 0.82);
  }

  const phon = left.addText(e.phonetic ? `/${e.phonetic}/ \u00B7 ${e.level}` : `${e.pos} \u00B7 ${e.level}`);
  phon.font = Font.systemFont(isSmall ? 11 : 12);
  phon.textColor = new Color("#ffffff", 0.78);
  phon.lineLimit = 1;

  const meaning = left.addText(e.meaning);
  meaning.font = Font.boldSystemFont(isSmall ? 14 : 16);
  meaning.textColor = Color.white();
  meaning.lineLimit = isMedium ? 1 : 2;

  mid.addSpacer();
  addVisualToStack(mid, e.visual, isSmall ? 32 : isMedium ? 46 : 54);

  if (!isSmall) {
    w.addSpacer(2);
    const ex = w.addText(e.example);
    ex.font = Font.systemFont(isMedium ? 10 : 12);
    ex.textColor = new Color("#ffffff", 0.92);
    ex.lineLimit = isMedium ? 1 : 2;
    ex.minimumScaleFactor = 0.75;
    if (e.exampleTranslation) {
      const exId = w.addText(`\u21B3 ${e.exampleTranslation}`);
      exId.font = Font.italicSystemFont(isMedium ? 9 : 11);
      exId.textColor = new Color("#ffffff", 0.78);
      exId.lineLimit = isMedium ? 1 : 2;
      exId.minimumScaleFactor = 0.75;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(w, info, true);
  }

  w.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(w, e, "gradient", isMedium);
  }
  return w;
}

function buildFlashcardWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#0a1612"), new Color("#11291f"), new Color("#0c1c16")];
  grad.locations = [0, 0.6, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(isMedium ? 10 : 14, isSmall ? 11 : 15, isMedium ? 10 : 14, isSmall ? 11 : 15);

  const top = w.addStack();
  top.layoutHorizontally();
  const tag = top.addText(`${info.pairBadge} \u00B7 ${e.level}`);
  tag.font = Font.semiboldSystemFont(isSmall ? 9 : 10);
  tag.textColor = new Color("#6ee7b7");
  top.addSpacer();
  const prog = top.addText(`${info.doneCount}/${info.totalCount}`);
  prog.font = Font.mediumSystemFont(isSmall ? 9 : 10);
  prog.textColor = new Color("#9ca3af");

  w.addSpacer(isMedium ? 3 : 6);

  const mid = w.addStack();
  mid.layoutHorizontally();
  mid.centerAlignContent();
  const left = mid.addStack();
  left.layoutVertically();

  const wordTxt = left.addText(e.word);
  wordTxt.font = Font.boldSystemFont(isSmall ? 18 : isMedium ? 21 : 25);
  wordTxt.textColor = Color.white();
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.6;

  const meaning = left.addText(e.meaning);
  meaning.font = Font.boldSystemFont(isSmall ? 13 : 15);
  meaning.textColor = new Color("#34d399");
  meaning.lineLimit = isMedium ? 1 : 2;

  mid.addSpacer();
  addVisualToStack(mid, e.visual, isSmall ? 32 : isMedium ? 46 : 54);

  if (!isSmall) {
    w.addSpacer(2);
    const prefix = e.phonetic ? `/${e.phonetic}/ \u2014 ` : "";
    const sub = w.addText(`${prefix}${e.example}`);
    sub.font = Font.systemFont(isMedium ? 10 : 11);
    sub.textColor = new Color("#e5e7eb");
    sub.lineLimit = isMedium ? 1 : 2;
    sub.minimumScaleFactor = 0.75;
    if (e.exampleTranslation) {
      const subId = w.addText(`\u21B3 ${e.exampleTranslation}`);
      subId.font = Font.italicSystemFont(isMedium ? 9 : 11);
      subId.textColor = new Color("#9ca3af");
      subId.lineLimit = isMedium ? 1 : 2;
      subId.minimumScaleFactor = 0.75;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(w, info, true);
  }

  w.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(w, e, "flashcard", isMedium);
  }
  return w;
}

function createWidget(state, concepts) {
  const info = getCurrentWordInfo(state, concepts);
  const family = config.widgetFamily || "medium";
  const param = (args.widgetParameter || "").trim().toLowerCase();
  const theme = ["terminal", "sticky", "gradient", "flashcard"].includes(param)
    ? param
    : state.theme;

  let widget;
  if (family === "accessoryInline") {
    widget = buildLockScreenInline(info);
  } else if (family === "accessoryRectangular") {
    widget = buildLockScreenRectangular(info);
  } else if (family === "accessoryCircular") {
    widget = buildLockScreenCircular(info);
  } else if (theme === "sticky") {
    widget = buildStickyWidget(info, family);
  } else if (theme === "gradient") {
    widget = buildGradientWidget(info, family);
  } else if (theme === "flashcard") {
    widget = buildFlashcardWidget(info, family);
  } else {
    widget = buildTerminalWidget(info, family, state);
  }

  const refreshMs = Math.max(1, state.intervalMin) * 60 * 1000;
  widget.refreshAfterDate = new Date(Date.now() + refreshMs);
  return widget;
}

// ==================== Interactive Flows ====================
function shuffle(arr) {
  const a = [...arr];
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

async function runQuizMode(state, concepts) {
  const info = getCurrentWordInfo(state, concepts);
  const all = getAllEntries(state, concepts);
  const questions = shuffle(info.deck).slice(0, Math.min(5, info.deck.length));
  let score = 0;

  for (let i = 0; i < questions.length; i++) {
    const q = questions[i];
    const seen = new Set([q.meaning.toLowerCase()]);
    const distractors = [];
    for (const cand of shuffle(all)) {
      if (cand.meaning && !seen.has(cand.meaning.toLowerCase())) {
        seen.add(cand.meaning.toLowerCase());
        distractors.push(cand.meaning);
        if (distractors.length === 3) break;
      }
    }
    const options = shuffle([q.meaning, ...distractors]);

    const a = new Alert();
    a.title = `Kuis ${i + 1}/${questions.length} \u00B7 ${q.word}`;
    a.message = `${q.phonetic ? "/" + q.phonetic + "/ \u00B7 " : ""}${q.pos} [${q.level}]\nPilih arti dalam ${LANGS[state.nativeLang].short}:`;
    options.forEach((opt) => a.addAction(opt));
    a.addCancelAction("Keluar Kuis");

    const picked = await a.presentSheet();
    if (picked === -1) break;

    state.quizTotal = (state.quizTotal || 0) + 1;
    const isRight = options[picked] === q.meaning;
    const res = new Alert();
    const exLine = q.exampleTranslation ? `"${q.example}"\n\u21B3 ${q.exampleTranslation}` : `"${q.example}"`;
    if (isRight) {
      score++;
      state.quizCorrectTotal = (state.quizCorrectTotal || 0) + 1;
      promoteWord(state, q.conceptId);
      const box = getSrsBox(state, q.conceptId);
      res.title = `${q.visual.e} \u2713 Benar! (${q.word} = ${q.meaning})`;
      res.message = `${exLine}\n\nSRS naik ke Lv ${box} (ulang ${SRS_INTERVAL_DAYS[box]} hari lagi).`;
    } else {
      demoteWord(state, q.conceptId);
      res.title = `${q.visual.e} \u2717 Kurang tepat`;
      res.message = `${q.word} = ${q.meaning}\n${exLine}\n\nDiulang hari ini (SRS Lv 0).`;
    }
    res.addAction(i < questions.length - 1 ? "Lanjut \u2192" : "Lihat Skor");
    await res.presentAlert();
  }

  const done = new Alert();
  done.title = `Selesai! Skor ${score}/${questions.length}`;
  done.message = `\uD83D\uDD25 Streak: ${state.streak} hari\nTotal hafal (${LANGS[state.learnLang].code}): ${countMastered(state)} kata`;
  done.addAction("OK");
  await done.presentAlert();
}

async function runFlashcardMode(state, concepts) {
  const info = getCurrentWordInfo(state, concepts);
  const cards = info.deck.filter((v) => !state.todayDone.includes(v.conceptId));
  const list = cards.length ? cards : info.deck;

  for (let i = 0; i < list.length; i++) {
    const c = list[i];
    const front = new Alert();
    front.title = `${c.visual.e} Flashcard ${i + 1}/${list.length}`;
    front.message = `${c.word}\n${c.phonetic ? "/" + c.phonetic + "/ \u00B7 " : ""}${c.pos} [${c.level}]`;
    front.addAction("Lihat Arti");
    front.addCancelAction("Tutup");
    if ((await front.presentAlert()) === -1) break;

    const back = new Alert();
    back.title = `${c.visual.e} ${c.word} = ${c.meaning}`;
    const fcEx = c.exampleTranslation ? `"${c.example}"\n\u21B3 ${c.exampleTranslation}` : `"${c.example}"`;
    back.message = `${fcEx}\n\nSRS saat ini: Lv ${getSrsBox(state, c.conceptId)}`;
    back.addAction("\u2713 Sudah Hafal (Naik SRS)");
    back.addAction("\u21BA Masih Lupa (Ulang Hari Ini)");
    back.addCancelAction("Tutup");
    const step2 = await back.presentAlert();
    if (step2 === -1) break;
    if (step2 === 0) promoteWord(state, c.conceptId);
    else demoteWord(state, c.conceptId);
  }
}

async function pickLanguagePair(state, concepts) {
  const langKeys = Object.keys(LANGS);
  while (true) {
    const a = new Alert();
    a.title = `Bahasa: ${LANGS[state.learnLang].short} \u2192 ${LANGS[state.nativeLang].short}`;
    a.message = "Pilih bahasa yang dipelajari dan bahasa terjemahan.";
    a.addAction(`\uD83D\uDD04 Tukar Arah (${LANGS[state.nativeLang].code} \u2192 ${LANGS[state.learnLang].code})`);
    a.addAction(`Bahasa Dipelajari: ${LANGS[state.learnLang].name}`);
    a.addAction(`Bahasa Terjemahan: ${LANGS[state.nativeLang].name}`);
    a.addCancelAction("Selesai");

    const choice = await a.presentSheet();
    if (choice === -1) break;

    if (choice === 0) {
      const tmp = state.learnLang;
      state.learnLang = state.nativeLang;
      state.nativeLang = tmp;
      buildDailyDeck(state, concepts, true);
    } else if (choice === 1 || choice === 2) {
      const pick = new Alert();
      pick.title = choice === 1 ? "Pilih Bahasa Dipelajari" : "Pilih Bahasa Terjemahan";
      langKeys.forEach((k) => {
        const mark = (choice === 1 ? state.learnLang : state.nativeLang) === k ? "\u2713 " : "";
        pick.addAction(`${mark}${LANGS[k].name}`);
      });
      pick.addCancelAction("Batal");
      const li = await pick.presentSheet();
      if (li >= 0) {
        const chosen = langKeys[li];
        if (choice === 1) {
          if (chosen === state.nativeLang) state.nativeLang = state.learnLang;
          state.learnLang = chosen;
        } else {
          if (chosen === state.learnLang) state.learnLang = state.nativeLang;
          state.nativeLang = chosen;
        }
        buildDailyDeck(state, concepts, true);
      }
    }
  }
}

async function addCustomWord(state) {
  const a = new Alert();
  a.title = `Tambah Kata (${LANGS[state.learnLang].code}\u2192${LANGS[state.nativeLang].code})`;
  a.addTextField(`Kata (${LANGS[state.learnLang].short})`, "");
  a.addTextField(`Arti (${LANGS[state.nativeLang].short})`, "");
  a.addTextField("Cara baca / romaji (opsional)", "");
  a.addTextField("Emoji visual (opsional, cth: \u2728)", "");
  a.addTextField("Contoh kalimat (opsional)", "");
  a.addTextField("Terjemahan kalimat (opsional)", "");
  a.addAction("Simpan");
  a.addCancelAction("Batal");

  if ((await a.presentAlert()) === -1) return;

  const word = a.textFieldValue(0).trim();
  const meaning = a.textFieldValue(1).trim();
  if (!word || !meaning) return;

  const cid = `custom_${word.toLowerCase()}_${state.learnLang}`;
  const item = {
    conceptId: cid,
    learnLang: state.learnLang,
    nativeLang: state.nativeLang,
    word,
    phonetic: a.textFieldValue(2).trim(),
    emoji: a.textFieldValue(3).trim() || "\u2728",
    meaning,
    example: a.textFieldValue(4).trim() || word,
    exampleTranslation: a.textFieldValue(5).trim() || meaning,
    level: "B1",
  };

  state.customVocab = [item, ...(state.customVocab || []).filter((x) => x.conceptId !== cid)];
  if (!state.todayWords.includes(cid)) state.todayWords.unshift(cid);
  saveState(state);
}

async function searchVocab(state, concepts) {
  const a = new Alert();
  a.title = "Cari Kosakata";
  a.addTextField("Ketik kata atau arti...", "");
  a.addAction("Cari");
  a.addCancelAction("Batal");
  if ((await a.presentAlert()) === -1) return;

  const q = a.textFieldValue(0).trim().toLowerCase();
  if (!q) return;
  const matches = getAllEntries(state, concepts)
    .filter(
      (v) =>
        v.word.toLowerCase().includes(q) ||
        v.meaning.toLowerCase().includes(q) ||
        v.phonetic.toLowerCase().includes(q)
    )
    .slice(0, 12);

  const res = new Alert();
  res.title = `Hasil "${q}" (${matches.length})`;
  res.message = matches.length
    ? matches.map((v) => `${v.visual.e} ${v.word}${v.phonetic ? " /" + v.phonetic + "/" : ""} = ${v.meaning} [${v.level}]`).join("\n")
    : "Tidak ditemukan.";
  res.addAction("OK");
  await res.presentAlert();
}

async function pickTopics(state, concepts) {
  const keys = Object.keys(TOPICS);
  while (true) {
    const a = new Alert();
    a.title = "Toggle Topik";
    keys.forEach((k) => {
      const on = state.topics.includes(k);
      a.addAction(`${on ? "\u2713" : "\u25CB"} ${TOPICS[k]}`);
    });
    a.addCancelAction("Simpan");
    const idx = await a.presentSheet();
    if (idx === -1) break;
    const key = keys[idx];
    if (state.topics.includes(key)) {
      if (state.topics.length > 1) state.topics = state.topics.filter((t) => t !== key);
    } else {
      state.topics.push(key);
    }
  }
  buildDailyDeck(state, concepts, true);
}

async function showMenu(state, conceptsRef, requestPreview) {
  while (true) {
    const concepts = conceptsRef.current;
    const totalWords = getAllEntries(state, concepts).length;
    const mastered = countMastered(state);
    const acc = state.quizTotal ? Math.round((state.quizCorrectTotal / state.quizTotal) * 100) : 0;

    const a = new Alert();
    a.title = `Menu Sanvo (${LANGS[state.learnLang].code}\u2192${LANGS[state.nativeLang].code})`;
    a.message =
      `\uD83D\uDD25 Streak: ${state.streak} hari \u00B7 Hafal: ${mastered}/${totalWords} \u00B7 Kuis: ${acc}%\n` +
      `Topik: ${state.topics.map((t) => TOPICS[t]).join(", ")}\n` +
      `Level: ${LEVEL_GROUPS[state.levelGroup].label}\n` +
      `Target: ${state.dailyGoal}/hari \u00B7 Rotasi: ${state.intervalMin} mnt \u00B7 Tema: ${state.theme}`;

    a.addAction("\uD83C\uDF10 Ubah Bahasa (10 Bahasa)");
    a.addAction("\uD83C\uDCCF Mode Flashcard");
    a.addAction("\u2795 Tambah Kosakata Sendiri");
    a.addAction("\uD83D\uDD0D Cari Kosakata");
    a.addAction("\uD83D\uDC41 Preview Widget (Large)");
    a.addAction("\uD83D\uDCDA Pilih Topik");
    a.addAction("\uD83C\uDFAF Pilih Level (A1-C1)");
    a.addAction("\uD83D\uDD22 Target Kata / Hari (5/10/15/20)");
    a.addAction("\u23F1 Interval Ganti Kata");
    a.addAction("\uD83C\uDFA8 Tema Widget (Terminal / Sticky / Gradient / Flashcard)");
    a.addAction("\uD83D\uDD04 Sync Data 10 Bahasa dari GitHub");
    a.addAction("\uD83D\uDD00 Acak Ulang Deck Hari Ini");
    a.addDestructiveAction(`Reset Progres SRS (${LANGS[state.learnLang].short})`);
    a.addCancelAction("Kembali");

    const choice = await a.presentSheet();
    if (choice === -1) break;

    if (choice === 0) await pickLanguagePair(state, concepts);
    else if (choice === 1) await runFlashcardMode(state, concepts);
    else if (choice === 2) await addCustomWord(state);
    else if (choice === 3) await searchVocab(state, concepts);
    else if (choice === 4) { requestPreview(); break; }
    else if (choice === 5) await pickTopics(state, concepts);
    else if (choice === 6) {
      const la = new Alert();
      la.title = "Pilih Level";
      const keys = Object.keys(LEVEL_GROUPS);
      keys.forEach((k) => la.addAction(LEVEL_GROUPS[k].label));
      la.addCancelAction("Batal");
      const li = await la.presentSheet();
      if (li >= 0) {
        state.levelGroup = keys[li];
        buildDailyDeck(state, concepts, true);
      }
    } else if (choice === 7) {
      const ga = new Alert();
      ga.title = "Target kata per hari";
      const opts = [5, 10, 15, 20];
      opts.forEach((n) => ga.addAction(`${n} kata / hari`));
      ga.addCancelAction("Batal");
      const gi = await ga.presentSheet();
      if (gi >= 0) {
        state.dailyGoal = opts[gi];
        buildDailyDeck(state, concepts, true);
      }
    } else if (choice === 8) {
      const ia = new Alert();
      ia.title = "Interval Ganti Kata";
      ia.message = "iOS membatasi refresh otomatis widget ~5-15 mnt. Pilih 1 menit untuk rotasi tercepat.";
      const opts = [1, 5, 10, 15, 30, 60];
      opts.forEach((m) => ia.addAction(m === 1 ? "Continuous (~1 menit)" : `${m} menit`));
      ia.addCancelAction("Batal");
      const ii = await ia.presentSheet();
      if (ii >= 0) {
        state.intervalMin = opts[ii];
        saveState(state);
      }
    } else if (choice === 9) {
      const ta = new Alert();
      ta.title = "Pilih Tema Widget";
      const opts = ["terminal", "sticky", "gradient", "flashcard"];
      ta.addAction("Terminal (vibes kode)");
      ta.addAction("Sticky Note (catatan kuning)");
      ta.addAction("Gradient (ungu-pink modern)");
      ta.addAction("Flashcard (hijau gelap)");
      ta.addCancelAction("Batal");
      const ti = await ta.presentSheet();
      if (ti >= 0) {
        state.theme = opts[ti];
        saveState(state);
      }
    } else if (choice === 10) {
      conceptsRef.current = await loadConcepts(true);
      const ok = new Alert();
      ok.title = "Sinkronisasi Selesai";
      ok.message = `Tersimpan ${conceptsRef.current.length} konsep x 10 bahasa untuk mode offline.`;
      ok.addAction("OK");
      await ok.presentAlert();
    } else if (choice === 11) {
      buildDailyDeck(state, concepts, true);
    } else if (choice === 12) {
      const confirm = new Alert();
      confirm.title = `Reset progres SRS ${LANGS[state.learnLang].short}?`;
      confirm.message = "Bahasa lain dan kata custom tetap aman.";
      confirm.addDestructiveAction("Ya, Reset");
      confirm.addCancelAction("Batal");
      if ((await confirm.presentAlert()) === 0) {
        const prefix = `${state.learnLang}:`;
        for (const k of Object.keys(state.srs)) {
          if (k.startsWith(prefix)) delete state.srs[k];
        }
        state.todayDone = [];
        state.streak = 0;
        state.quizCorrectTotal = 0;
        state.quizTotal = 0;
        buildDailyDeck(state, concepts, true);
      }
    }
  }
}

async function presentApp(state, conceptsRef) {
  let previewRequested = false;
  const table = new UITable();
  table.showSeparators = true;

  function render() {
    table.removeAllRows();
    const concepts = conceptsRef.current;
    const info = getCurrentWordInfo(state, concepts);
    const e = info.entry;
    const doneSet = new Set(state.todayDone);

    const hero = new UITableRow();
    hero.isHeader = true;
    hero.height = 114;
    const heroEx = e.exampleTranslation ? `"${e.example}"\n\u21B3 ${e.exampleTranslation}` : `"${e.example}"`;
    const hCell = hero.addText(
      `${e.visual.e} > ${e.word}  [${info.pairBadge} \u00B7 ${e.level} \u00B7 Lv${info.box}]`,
      `${e.phonetic ? "/" + e.phonetic + "/ " : ""}(${e.pos}) = ${e.meaning}\n${heroEx}`
    );
    hCell.titleFont = new Font("Menlo-Bold", 16);
    hCell.subtitleFont = Font.systemFont(13);
    table.addRow(hero);

    const actRow = new UITableRow();
    actRow.height = 48;

    const btnKnown = actRow.addButton(doneSet.has(e.conceptId) ? "\u21BA Ulangi" : "\u2713 Hafal");
    btnKnown.dismissOnTap = false;
    btnKnown.onTap = () => {
      if (doneSet.has(e.conceptId)) demoteWord(state, e.conceptId);
      else promoteWord(state, e.conceptId);
      render();
      table.reload();
    };

    const btnNext = actRow.addButton("\u2192 Next");
    btnNext.dismissOnTap = false;
    btnNext.onTap = () => {
      state.manualOffset = (state.manualOffset || 0) + 1;
      saveState(state);
      render();
      table.reload();
    };

    const btnQuiz = actRow.addButton("\u26A1 Kuis");
    btnQuiz.dismissOnTap = false;
    btnQuiz.onTap = async () => {
      await runQuizMode(state, conceptsRef.current);
      render();
      table.reload();
    };

    const btnLang = actRow.addButton(`\uD83C\uDF10 ${info.pairBadge}`);
    btnLang.dismissOnTap = false;
    btnLang.onTap = async () => {
      await pickLanguagePair(state, conceptsRef.current);
      render();
      table.reload();
    };

    const btnMenu = actRow.addButton("\u2699 Menu");
    btnMenu.dismissOnTap = false;
    btnMenu.onTap = async () => {
      await showMenu(state, conceptsRef, () => {
        previewRequested = true;
      });
      if (previewRequested) {
        const tip = new Alert();
        tip.title = "Preview Siap";
        tip.message = "Tap tombol X di kiri atas untuk langsung melihat preview widget.";
        tip.addAction("OK");
        await tip.presentAlert();
      }
      render();
      table.reload();
    };

    table.addRow(actRow);

    const prevRow = new UITableRow();
    prevRow.height = 42;
    prevRow.dismissOnSelect = true;
    prevRow.onSelect = () => {
      previewRequested = true;
    };
    const pCell = prevRow.addText(
      `Preview Widget (${state.theme}) \u2014 Tap untuk lihat kartu + gambar`
    );
    pCell.titleFont = Font.semiboldSystemFont(13);
    pCell.titleColor = new Color("#4ade80");
    table.addRow(prevRow);

    const sec = new UITableRow();
    sec.isHeader = true;
    const streakLabel = info.streak > 0 ? ` \u00B7 \uD83D\uDD25${info.streak} hari` : "";
    sec.addText(
      `Deck Hari Ini (${info.doneCount}/${info.totalCount}${streakLabel}) \u2014 ${concepts.length} konsep`
    );
    table.addRow(sec);

    for (const item of info.deck) {
      const isDone = doneSet.has(item.conceptId);
      const box = getSrsBox(state, item.conceptId);
      const row = new UITableRow();
      row.height = 72;
      row.dismissOnSelect = false;
      row.onSelect = () => {
        if (isDone) demoteWord(state, item.conceptId);
        else promoteWord(state, item.conceptId);
        render();
        table.reload();
      };
      const subText = item.exampleTranslation
        ? `${item.meaning} \u2014 ${item.example} (${item.exampleTranslation})`
        : `${item.meaning} \u2014 ${item.example}`;
      const cell = row.addText(
        `${isDone ? "\u2713" : "\u25CB"} ${item.visual.e} ${item.word} ${item.phonetic ? "/" + item.phonetic + "/ " : ""}[${item.level} \u00B7 Lv${box}]`,
        subText
      );
      cell.titleFont = Font.semiboldSystemFont(15);
      cell.subtitleFont = Font.systemFont(12);
      if (isDone) cell.titleColor = new Color("#16a34a");
      table.addRow(row);
    }
  }

  render();
  await table.present(false);

  if (previewRequested) {
    const w = createWidget(state, conceptsRef.current);
    await w.presentLarge();
  }
}

// ==================== Entry Point ====================
async function main() {
  const state = loadState();
  const conceptsRef = { current: await loadConcepts(false) };
  const shortcutArg = String(args.shortcutParameter || "").trim().toLowerCase();

  if (config.runsWithSiri || shortcutArg === "shortcut" || shortcutArg === "speak") {
    state.manualOffset = (state.manualOffset || 0) + 1;
    saveState(state);
    const info = getCurrentWordInfo(state, conceptsRef.current);
    const e = info.entry;
    if (shortcutArg === "speak") {
      Script.setShortcutOutput(e.word);
    } else {
      Script.setShortcutOutput(
        `${e.visual.e} [${info.pairBadge}] ${e.word}${e.phonetic ? " (/" + e.phonetic + "/)" : ""} = ${e.meaning}\n"${e.example}"${e.exampleTranslation ? `\n\u21B3 ${e.exampleTranslation}` : ""}`
      );
    }
    Script.complete();
    return;
  }

  if (config.runsInWidget) {
    const widget = createWidget(state, conceptsRef.current);
    Script.setWidget(widget);
    Script.complete();
    return;
  }

  const q = args.queryParameters || {};
  const action = String(q.action || "").trim().toLowerCase();
  if (action === "known") {
    const targetId = q.cid ? decodeURIComponent(String(q.cid)) : getCurrentWordInfo(state, conceptsRef.current).entry.conceptId;
    promoteWord(state, targetId);
    Script.setWidget(createWidget(state, conceptsRef.current));
    await presentApp(state, conceptsRef);
  } else if (action === "next") {
    state.manualOffset = (state.manualOffset || 0) + 1;
    saveState(state);
    Script.setWidget(createWidget(state, conceptsRef.current));
    await presentApp(state, conceptsRef);
  } else if (action === "quiz") {
    await runQuizMode(state, conceptsRef.current);
    Script.setWidget(createWidget(state, conceptsRef.current));
  } else if (action === "menu") {
    let wantPreview = false;
    await showMenu(state, conceptsRef, () => {
      wantPreview = true;
    });
    Script.setWidget(createWidget(state, conceptsRef.current));
    if (wantPreview) {
      await createWidget(state, conceptsRef.current).presentLarge();
    }
  } else {
    await presentApp(state, conceptsRef);
    Script.setWidget(createWidget(state, conceptsRef.current));
  }
  Script.complete();
}

main();
