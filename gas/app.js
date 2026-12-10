/* やりたいこと100 本体（GASのローダーから読み込まれる）。合言葉とシートIDはローダー側にだけ置く */
(function (KEY, SHEET_ID, LOAD) {
const SHEET = 'items';
const book_ = () => SpreadsheetApp.openById(SHEET_ID);
const HEAD = ['id', '内容', 'カテゴリ', '状態(0まだ/1調べた/2計画中/3達成)', '達成日'];

const SEED = [
  [1, "FXで月給を超える", "お金"],
  [2, "海外ディズニー制覇", "旅"],
  [3, "クラブ33に行きたい", "旅"],
  [4, "ミラコスタの良い部屋に泊まる", "旅"],
  [5, "娘の結婚式に出る", "家族"],
  [6, "一棟貸しのビーチリゾート（ヴィラ）に泊まる", "旅"],
  [7, "グランピング行く", "体験"],
  [8, "中東に旅行する", "旅"],
  [9, "温泉宿の部屋食でゆっくり", "旅"],
  [10, "海外ドラマ（24とか）を一気見する", "趣味"],
  [11, "シックスパックのムキムキになる", "自分磨き"],
  [12, "VRの世界で友達100人つくる", "趣味"],
  [13, "エアロバイクをゲットする", "自分磨き"],
  [14, "本格的に英会話をする", "自分磨き"],
  [15, "推しに赤スパする", "趣味"],
  [16, "月給レベルの寄付をする", "お金"],
  [17, "父のFXで100万超えのエントリーをする", "お金"],
  [18, "アメリカ横断（色々な街に行く）", "旅"],
  [19, "切り抜き動画をYouTubeにUPする", "趣味"],
  [20, "室内体験型の謎解きに行く", "体験"],
  [21, "ホラーハウス（歩くやつ）いく", "体験"],
  [22, "気球に乗る", "体験"],
  [23, "タイに行く", "旅"],
  [24, "カンボジアに行く", "旅"],
  [25, "インドに行く", "旅"],
  [26, "スリランカに行く", "旅"],
  [27, "モルディブ行く", "旅"],
  [28, "北欧に行く", "旅"],
  [29, "ドバイに行く", "旅"],
  [30, "高いホテルスイーツ（ホテルニューオータニ）のメロンショートケーキを食べる", "食"],
  [31, "高いホテルのスイートルームに泊まる", "旅"],
  [32, "ディズニークルーズ乗る", "旅"],
  [33, "生ハムの原木買う", "食"],
  [34, "家系図を作る", "家族"],
  [35, "脱毛する", "自分磨き"],
  [36, "ヘリコプター乗る", "体験"],
  [37, "寝具をグレードアップ", "自分磨き"],
  [38, "遺伝子検査する", "自分磨き"],
  [39, "おでん屋さんのおでん食べる", "食"],
  [40, "相撲見に行く", "体験"],
  [41, "手づかみで食べる海鮮（テーブルに直置きのやつ）", "食"],
  [42, "観光特急電車にのってみる", "旅"],
  [43, "キャンピングカーで旅をする", "旅"],
  [44, "セグウェイツアーに参加", "体験"],
  [45, "乗馬体験", "体験"],
  [46, "バギー運転", "体験"],
  [47, "JCBザ・クラス", "お金"],
  [48, "ケルン大聖堂みてみたい", "旅"],
  [49, "呪いの子見に行きたい", "趣味"],
  [50, "ハリポタスタジオツアー行きたい", "体験"],
  [51, "福岡の屋台でおでん or ラーメン", "食"],
  [52, "コミケいく", "趣味"],
  [53, "耳クソ取ってくれる店", "体験"],
  [54, "屋形船で呑む", "食"],
  [55, "蓬莱軒いく", "食"],
  [56, "観光地をレンタサイクルで走る", "旅"],
  [57, "Reminiscence 食べに行く（名古屋）", "食"],
  [58, "万博で食べたチェリーアイス（イタリア）また食べる", "食"],
  [59, "お抹茶体験", "体験"],
  [60, "すや本店で栗ぜんざいを食べる", "食"]
];

function setup() {
  const ss = book_();
  const sh = ss.getSheetByName(SHEET) || ss.insertSheet(SHEET);
  if (sh.getLastRow() > 1) { Logger.log('すでにデータがあります'); return; }
  sh.getRange(1, 1, 1, HEAD.length).setValues([HEAD]).setFontWeight('bold');
  sh.getRange(2, 1, SEED.length, 5).setValues(SEED.map(r => [r[0], r[1], r[2], 0, '']));
  sh.setFrozenRows(1);
  sh.autoResizeColumns(1, 5);
}

function sheet_() { return book_().getSheetByName(SHEET); }

function readAll_() {
  const sh = sheet_(), n = sh.getLastRow() - 1;
  if (n < 1) return [];
  return sh.getRange(2, 1, n, 5).getValues()
    .filter(r => r[0] !== '' && r[1] !== '')
    .map(r => ({ id: Number(r[0]), t: String(r[1]), c: String(r[2] || '体験'), s: Number(r[3]) || 0,
                 d: r[4] instanceof Date ? Utilities.formatDate(r[4], 'Asia/Tokyo', 'yyyy/MM/dd') : String(r[4] || '') }));
}

function rowOf_(id) {
  const sh = sheet_(), n = sh.getLastRow() - 1;
  if (n < 1) return -1;
  const ids = sh.getRange(2, 1, n, 1).getValues();
  for (let i = 0; i < ids.length; i++) if (Number(ids[i][0]) === Number(id)) return i + 2;
  return -1;
}

function locked_(fn) {
  const lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try { fn(); SpreadsheetApp.flush(); } finally { lock.releaseLock(); }
  return readAll_();
}

function check_(k) { if (k !== KEY) throw new Error('合言葉が違います'); }

function setStatus_(id, s) {
  const r = rowOf_(id); if (r < 0) return;
  s = Math.max(0, Math.min(3, Number(s)));
  const today = Utilities.formatDate(new Date(), 'Asia/Tokyo', 'yyyy/MM/dd');
  sheet_().getRange(r, 4, 1, 2).setValues([[s, s === 3 ? today : '']]);
}

/* ---- Web画面から呼ぶ関数（google.script.run） ---- */
function apiSet(k, id, s) { check_(k); return locked_(() => setStatus_(id, s)); }
function apiAdd(k, t, c) {
  check_(k);
  return locked_(() => {
    const items = readAll_(); if (items.length >= 100) return;
    const next = items.reduce((m, i) => Math.max(m, i.id), 0) + 1;
    sheet_().appendRow([next, String(t).slice(0, 80), c, 0, '']);
  });
}
function apiEdit(k, id, t, c) {
  check_(k);
  return locked_(() => { const r = rowOf_(id); if (r > 0) sheet_().getRange(r, 2, 1, 2).setValues([[String(t).slice(0, 80), c]]); });
}
function apiDelete(k, id) {
  check_(k);
  return locked_(() => { const r = rowOf_(id); if (r > 0) sheet_().deleteRow(r); });
}

/* ---- 入口：画面 or ウィジェット用JSON ---- */
function doGet(e) {
  const p = e.parameter || {};
  if (p.k !== KEY) {
    if (p.api) return json_({ error: 'key' });
    return HtmlService.createHtmlOutput('<p style="font:16px sans-serif;padding:24px">合言葉付きのURLで開いてください。</p>');
  }
  if (p.api === 'list') return json_({ items: readAll_() });
  if (p.api === 'set') return json_({ items: locked_(() => setStatus_(p.id, p.s)) });
  const t = HtmlService.createTemplate(LOAD('Index.html'));
  t.key = KEY;
  t.data = JSON.stringify(readAll_()).replace(/</g, '\\u003c');
  return t.evaluate()
    .setTitle('やりたいこと100')
    .addMetaTag('viewport', 'width=device-width, initial-scale=1');
}

function json_(o) { return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON); }

return { doGet, setup, apiSet, apiAdd, apiEdit, apiDelete };
})
