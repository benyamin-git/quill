import { chromium } from "playwright";
import path from "node:path";

const root = path.dirname(new URL(import.meta.url).pathname);
const out = path.join(root, "shots");

const browser = await chromium.launch();
const context = await browser.newContext({
  viewport: { width: 940, height: 5200 },
  deviceScaleFactor: 3,
});
const page = await context.newPage();

await page.goto(`file://${path.join(root, "ui-fixes.html")}`);
await page.evaluate(() => document.fonts.ready);
await page.waitForTimeout(250);

const report = await page.evaluate(() => {
  const screens = [...document.querySelectorAll("[data-screen]")].map((el) => ({
    id: el.id,
    w: Math.round(el.getBoundingClientRect().width),
    h: Math.round(el.getBoundingClientRect().height),
  }));
  const overflow = [...document.querySelectorAll("[data-screen]")].flatMap((el) => {
    const bad = [];
    if (el.scrollWidth > el.clientWidth + 1) bad.push(`${el.id}: horizontal ${el.scrollWidth}/${el.clientWidth}`);
    if (el.scrollHeight > el.clientHeight + 1) bad.push(`${el.id}: vertical ${el.scrollHeight}/${el.clientHeight}`);
    return bad;
  });
  const cap = document.querySelector("#fix-home-clipped .msg-cap");
  const defaultCap = document.querySelector("#fix-home .msg-cap");
  const strip = document.querySelector("#fix-home-banks .bank-strip");
  const grain = document.querySelector("#fix-home .backdrop");
  const selected = [...document.querySelectorAll("#fix-msgs-select .thread.selected")];
  const selectedBg = selected.length ? getComputedStyle(selected[0]).backgroundColor : null;
  return {
    fontLoaded: document.fonts.check('14px "JetBrains Mono"'),
    persianLoaded: document.fonts.check('14px "Vazirmatn"'),
    screens,
    overflow,
    chevrons: document.querySelectorAll(".expand-btn, .expand").length,
    grainOpacity: grain ? getComputedStyle(grain, "::before").opacity : null,
    defaultCapOverflow: defaultCap ? defaultCap.scrollHeight - defaultCap.clientHeight : null,
    clippedCapOverflow: cap ? cap.scrollHeight - cap.clientHeight : null,
    clippedCapMasked: cap ? getComputedStyle(cap).maskImage !== "none" : null,
    bankStripScrollable: strip ? strip.scrollWidth > strip.clientWidth : null,
    selectedRows: selected.length,
    selectedBg,
    menuRows: document.querySelectorAll("#fix-msgs-more .menu-row").length,
    dialogTitle: document.querySelector("#fix-msgs-delete .dialog h2")?.textContent,
  };
});
console.log(JSON.stringify(report, null, 2));

const shots = [
  ["fix-home", "fix-01-home"],
  ["fix-home-clipped", "fix-02-home-clipped"],
  ["fix-home-banks", "fix-03-home-banks"],
  ["fix-home-large", "fix-04-home-large"],
  ["fix-home-empty", "fix-05-home-empty"],
  ["fix-msgs", "fix-06-messages"],
  ["fix-msgs-more", "fix-07-more-menu"],
  ["fix-msgs-select", "fix-08-select"],
  ["fix-msgs-select-unknown", "fix-09-select-unknown"],
  ["fix-msgs-delete", "fix-10-delete"],
];

for (const [id, name] of shots) {
  const el = page.locator(`#${id}`);
  await el.scrollIntoViewIfNeeded();
  await el.screenshot({ path: path.join(out, `${name}.png`) });
}

await browser.close();
