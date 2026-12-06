// Takes store screenshots of every BPK in apps/<slug>/*.bpk by loading the packaged app in Chromium.
//   node _tools/shoot.mjs [--only slug]        (run from bpk_samples/, then: python3 _tools/make_media.py)
// Each app is seeded with realistic data so listings look lived-in, then shot in 5 styles.
import { chromium } from "playwright";
import fs from "node:fs"; import path from "node:path"; import os from "node:os"; import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const ROOT = path.join(path.dirname(fileURLToPath(import.meta.url)), "..");
const only = process.argv.includes("--only") ? process.argv[process.argv.indexOf("--only") + 1] : null;
const day = (d) => new Date(Date.now() + d * 864e5).toISOString().slice(0, 10);
const now = () => Date.now();

/* ------------------------- seed data (written to localStorage as {v: ...}) ------------------------- */
const SEEDS = {
  notepad: () => ({ cur: "n1", docs: [
    { id: "n1", title: "Trip checklist", t: now(), text: "Packing\n- Passport and tickets\n- Chargers and power bank\n- Camera\n- Sunscreen\n\nBefore leaving\n1. Water the plants\n2. Lock the windows\n3. Download offline maps\n\nBudget: UGX 1,200,000" },
    { id: "n2", title: "Meeting notes", t: now() - 1e5, text: "Agenda\n- Roadmap review\n- Launch checklist\n- Budget" },
    { id: "n3", title: "Ideas", t: now() - 2e5, text: "A habit tracker with streaks and a weekly heatmap." }] }),
  tasks: () => ({ tasks: [
    { id: "a1", title: "Finish the project proposal", done: false, star: true, day: true, due: day(0), t: now() },
    { id: "a2", title: "Buy groceries", done: false, star: false, day: true, due: day(0), t: now() - 1 },
    { id: "a3", title: "Call the bank about the card", done: false, star: true, day: false, due: day(1), t: now() - 2 },
    { id: "a4", title: "Book dentist appointment", done: false, star: false, day: false, due: day(3), t: now() - 3 },
    { id: "a5", title: "Reply to Sarah's email", done: true, star: false, day: true, due: day(0), t: now() - 4 },
    { id: "a6", title: "Plan weekend hike", done: false, star: false, day: false, due: "", t: now() - 5 },
    { id: "a7", title: "Renew Bluebird feedback survey", done: true, star: false, day: true, due: day(-1), t: now() - 6 }] }),
  stickynotes: () => ({ notes: [
    { id: "s1", text: "Pick up the parcel before 5pm", c: 0, pin: true, t: now() },
    { id: "s2", text: "Wi-Fi: coffee-corner\nPass: bluebird2026", c: 3, pin: false, t: now() - 1 },
    { id: "s3", text: "Ideas for Saturday:\n- Market\n- Long walk\n- Movie night", c: 2, pin: false, t: now() - 2 },
    { id: "s4", text: "Mum's birthday on the 18th", c: 1, pin: true, t: now() - 3 },
    { id: "s5", text: "Read: Atomic Habits (ch. 4)", c: 4, pin: false, t: now() - 4 },
    { id: "s6", text: "Water bill due Friday", c: 5, pin: false, t: now() - 5 }] }),
  wallet: () => { const m = new Date().toISOString().slice(0, 7); const d = (n) => m + "-" + String(n).padStart(2, "0");
    return { cur: "UGX", tx: [
      { id: "w1", date: d(1), cat: "Salary", note: "Monthly salary", amt: 2400000 }, { id: "w2", date: d(2), cat: "Rent", note: "December rent", amt: -750000 },
      { id: "w3", date: d(2), cat: "Food", note: "Groceries", amt: -128000 }, { id: "w4", date: d(3), cat: "Transport", note: "Boda & taxi", amt: -46000 },
      { id: "w5", date: d(3), cat: "Bills", note: "Internet", amt: -95000 }, { id: "w6", date: d(4), cat: "Fun", note: "Cinema", amt: -38000 },
      { id: "w7", date: d(4), cat: "Food", note: "Lunch", amt: -22000 }, { id: "w8", date: d(4), cat: "Health", note: "Pharmacy", amt: -54000 },
      { id: "w9", date: d(4), cat: "Shopping", note: "Headphones", amt: -160000 }] }; },
  boards: () => ({ cards: [
    { id: "b1", col: "todo", title: "Plan the week", tag: 0 }, { id: "b2", col: "todo", title: "Write release notes", tag: 2 }, { id: "b3", col: "todo", title: "Collect user feedback", tag: 4 },
    { id: "b4", col: "doing", title: "Design the home screen", tag: 3 }, { id: "b5", col: "doing", title: "Fix the sync bug", tag: 2 },
    { id: "b6", col: "done", title: "Install Bluebird", tag: 1 }, { id: "b7", col: "done", title: "Set up the repo", tag: 0 }, { id: "b8", col: "done", title: "Draft the privacy policy", tag: 1 }] }),
  game2048: () => ({ score: 1844, best: 3260, board: [[2, 4, 16, 64], [0, 2, 32, 128], [4, 8, 64, 256], [2, 16, 128, 512]] }),
  converter: () => ({ cat: "Length" }),
};

/* ------------------------- second-state interactions ------------------------- */
const CLICK = async (page, sel, opt = {}) => { try { await page.locator(sel).first().click({ timeout: 2500, ...opt }); await page.waitForTimeout(120); } catch { console.warn("   (skip click)", sel); } };
const FILL = async (page, sel, v) => { try { await page.locator(sel).first().fill(v, { timeout: 2500 }); } catch { console.warn("   (skip fill)", sel); } };
const drag = async (page, pts) => { await page.mouse.move(...pts[0]); await page.mouse.down(); for (const p of pts.slice(1)) await page.mouse.move(...p, { steps: 6 }); await page.mouse.up(); };
const STATE_B = {
  notepad: async (p) => { await CLICK(p, 'button[title="Documents"]'); await CLICK(p, 'button[title="Find"]'); await FILL(p, '.findbar input[placeholder="Find"]', "Water"); },
  calculator: async (p) => { await CLICK(p, 'button:has-text("Scientific")'); for (const k of ["9", "√"]) await CLICK(p, `.keys .key:visible:text-is("${k}")`); await CLICK(p, '.keys .key:visible:text-is("×")'); await CLICK(p, '.keys .key:visible:text-is("7")'); await CLICK(p, '.keys .key:visible:text-is("=")'); },
  tasks: async (p) => { await CLICK(p, '.nav-item:has-text("Important")'); },
  clock: async (p) => { await CLICK(p, '.tab:has-text("Stopwatch")'); await CLICK(p, 'button:has-text("Start")'); await p.waitForTimeout(1500); await CLICK(p, 'button:has-text("Lap")'); await p.waitForTimeout(900); await CLICK(p, 'button:has-text("Lap")'); await p.waitForTimeout(700); },
  paint: async (p) => { const b = await p.locator("canvas").boundingBox(); if (!b) return; const X = (f) => b.x + b.width * f, Y = (f) => b.y + b.height * f;
    await CLICK(p, 'button[aria-label="#0067c0"]'); await CLICK(p, 'button[title="rect"]'); await drag(p, [[X(.1), Y(.2)], [X(.42), Y(.62)]]);
    await CLICK(p, 'button[aria-label="#e3008c"]'); await CLICK(p, 'button[title="ellipse"]'); await drag(p, [[X(.5), Y(.15)], [X(.88), Y(.7)]]);
    await CLICK(p, 'button[aria-label="#107c10"]'); await CLICK(p, 'button[title="line"]'); await drag(p, [[X(.08), Y(.82)], [X(.9), Y(.9)]]);
    await CLICK(p, 'button[aria-label="#fce100"]'); await CLICK(p, 'button[title="fill"]'); await p.mouse.click(X(.2), Y(.4)); },
  stickynotes: async (p) => { await CLICK(p, 'button[title="New note"]'); await FILL(p, ".note textarea", "Buy flowers 🌷"); },
  // one click only: the first click is always safe, so the board shows a clean opening (never a lost game)
  minesweeper: async (p) => { await CLICK(p, '.seg button:has-text("medium")'); await p.locator("button.cell").nth(66).click({ timeout: 1500 }).catch(() => {}); },
  game2048: async (p) => { for (const k of ["ArrowLeft", "ArrowUp", "ArrowRight", "ArrowDown", "ArrowLeft", "ArrowUp"]) { await p.keyboard.press(k); await p.waitForTimeout(60); } },
  markdownpad: async (p) => { await CLICK(p, '.seg button:has-text("Preview")'); },
  converter: async (p) => { await CLICK(p, '.nav-item:has-text("Temperature")'); await FILL(p, 'input[aria-label="Value"]', "36.6"); },
  wallet: async (p) => { await CLICK(p, 'button:has-text("Add")'); await FILL(p, '.dialog input[placeholder="Amount"]', "45000"); await FILL(p, '.dialog input[placeholder^="Note"]', "Coffee with friends"); await CLICK(p, '.dialog button:has-text("Save")'); await p.waitForTimeout(300); },
  boards: async (p) => { await FILL(p, '.lane input[placeholder="Add a card"]', "Ship version 1.1"); },
};
const STATE_A_EXTRA = {
  calculator: async (p) => { for (const k of ["1", "2", "×", "3", "4", "="]) await CLICK(p, `.keys .key:visible:text-is("${k}")`); },
  clock: async () => {},
  paint: async (p) => { const b = await p.locator("canvas").boundingBox(); if (!b) return; const X = (f) => b.x + b.width * f, Y = (f) => b.y + b.height * f;
    await CLICK(p, 'button[aria-label="#c42b1c"]'); await drag(p, [[X(.12), Y(.6)], [X(.2), Y(.3)], [X(.3), Y(.5)], [X(.38), Y(.2)], [X(.5), Y(.55)], [X(.62), Y(.25)], [X(.74), Y(.6)], [X(.86), Y(.3)]]);
    await CLICK(p, 'button[aria-label="#0067c0"]'); await drag(p, [[X(.1), Y(.8)], [X(.3), Y(.7)], [X(.55), Y(.85)], [X(.9), Y(.72)]]); },
  minesweeper: async (p) => { await p.locator("button.cell").nth(40).click({ timeout: 1500 }).catch(() => {}); },
};

const SHOTS = [
  { name: "desktop-light", caption: "Light theme", vp: { width: 1100, height: 690 }, scheme: "light", state: "A" },
  { name: "desktop-dark", caption: "Dark theme", vp: { width: 1100, height: 690 }, scheme: "dark", state: "B" },
  { name: "phone-light", caption: "Made for phones", vp: { width: 400, height: 820 }, scheme: "light", state: "A" },
  { name: "phone-dark", caption: "Dark on the go", vp: { width: 400, height: 820 }, scheme: "dark", state: "B" },
  { name: "desktop-feature", caption: "Everything in one window", vp: { width: 1100, height: 690 }, scheme: "light", state: "B" },
];

const browser = await chromium.launch({ executablePath: process.env.CHROME_BIN || undefined });
for (const slug of fs.readdirSync(path.join(ROOT, "apps")).sort()) {
  if (only && slug !== only) continue;
  const dir = path.join(ROOT, "apps", slug); const bpk = fs.readdirSync(dir).find((f) => f.endsWith(".bpk")); if (!bpk) continue;
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), "bpk-")); execFileSync("unzip", ["-q", path.join(dir, bpk), "-d", tmp]);
  const manifest = JSON.parse(fs.readFileSync(path.join(tmp, "manifest.json"), "utf8"));
  const raw = path.join(dir, "media", "_raw"); fs.rmSync(raw, { recursive: true, force: true }); fs.mkdirSync(raw, { recursive: true });
  const written = [];
  for (const [i, s] of SHOTS.entries()) {
    const ctx = await browser.newContext({ viewport: s.vp, colorScheme: s.scheme, deviceScaleFactor: 1, hasTouch: s.vp.width < 600 });
    const page = await ctx.newPage();
    const seed = SEEDS[slug] ? SEEDS[slug]() : {};
    await page.addInitScript(({ id, seed }) => {
      let a = 7; Math.random = () => { a |= 0; a = (a + 0x6d2b79f5) | 0; let t = Math.imul(a ^ (a >>> 15), 1 | a); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
      for (const k in seed) localStorage.setItem(id + ":" + k, JSON.stringify({ v: seed[k] }));
    }, { id: manifest.id, seed });
    await page.goto("file://" + path.join(tmp, "app/index.html")); await page.waitForTimeout(500);
    if (s.state === "A" && STATE_A_EXTRA[slug]) await STATE_A_EXTRA[slug](page);
    if (s.state === "B" && STATE_B[slug]) await STATE_B[slug](page);
    await page.waitForTimeout(400);
    const file = path.join(raw, `shot-${i + 1}.png`); await page.screenshot({ path: file });
    written.push({ file: `media/shot-${i + 1}.webp`, caption: s.caption, style: s.name }); await ctx.close();
  }
  fs.writeFileSync(path.join(dir, "media", "shots.json"), JSON.stringify(written, null, 2) + "\n");
  fs.rmSync(tmp, { recursive: true, force: true }); console.log("shot", slug, "x" + written.length);
}
await browser.close();
