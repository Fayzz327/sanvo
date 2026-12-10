// Variables used by Scriptable.
// These must be at the very top of the file. Do not edit.
// icon-color: deep-green; icon-glyph: download;

/**
 * Sanvo 1-Tap Installer / Updater for iPhone (Scriptable)
 * Paste only this short file once in Scriptable and press Run.
 * It installs Sanvo.js + caches all 320 concepts x 10 languages for offline use.
 */
const BASE = "https://raw.githubusercontent.com/Fayzz327/sanvo/main";

async function installSanvo() {
  let fm;
  try {
    fm = FileManager.iCloud();
    fm.documentsDirectory();
  } catch (e) {
    fm = FileManager.local();
  }
  const localFM = FileManager.local();

  const jsReq = new Request(`${BASE}/Sanvo.js`);
  jsReq.timeoutInterval = 15;
  const jsCode = await jsReq.loadString();
  if (!jsCode || jsCode.length < 500) {
    throw new Error("Gagal download Sanvo.js dari GitHub.");
  }
  fm.writeString(fm.joinPath(fm.documentsDirectory(), "Sanvo.js"), jsCode);

  const jsonReq = new Request(`${BASE}/ios-app/Shared/vocab.json`);
  jsonReq.timeoutInterval = 15;
  const vocabRaw = await jsonReq.loadString();
  if (vocabRaw && vocabRaw.startsWith("[")) {
    localFM.writeString(localFM.joinPath(localFM.documentsDirectory(), "sanvo_vocab_cache_v3.json"), vocabRaw);
  }

  const a = new Alert();
  a.title = "\u2705 Sanvo Berhasil Dipasang!";
  a.message = "1) Buka script 'Sanvo' di daftar Scriptable & Run sekali.\n2) Pasang widget Scriptable di Home Screen / Lock Screen dan pilih script 'Sanvo'.\n\nBerjalan selamanya, gratis, tanpa PC & tanpa 7 hari expired.";
  a.addAction("OK");
  await a.presentAlert();
}

(async () => {
  try {
    await installSanvo();
  } catch (err) {
    const e = new Alert();
    e.title = "Gagal Install Sanvo";
    e.message = String(err && err.message ? err.message : err);
    e.addAction("OK");
    await e.presentAlert();
  } finally {
    Script.complete();
  }
})();
