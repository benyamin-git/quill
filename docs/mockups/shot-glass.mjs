import { chromium } from "playwright";
import path from "node:path";

const root = path.dirname(new URL(import.meta.url).pathname);
const out = path.join(root, "shots");

const browser = await chromium.launch();
const context = await browser.newContext({
  viewport: { width: 920, height: 990 },
  deviceScaleFactor: 3,
});
const page = await context.newPage();

await page.goto(`file://${path.join(root, "glass.html")}`);
await page.evaluate(() => document.fonts.ready);
await page.waitForTimeout(250);

const report = await page.evaluate(() => {
  const screen = document.querySelector("#glass-home").getBoundingClientRect();
  const code = document.querySelector("#glass-home .code-card").getBoundingClientRect();
  const panels = document.querySelectorAll("#glass-home .glass-panel");
  const blurred = [...panels].filter((el) => {
    return getComputedStyle(el).backdropFilter !== "none";
  }).length;
  const backs = document.querySelectorAll("#glass-home .backdrop");
  const faded = document.querySelector("#glass-home .msg-clip");
  const expand = document.querySelector("#glass-home .expand-btn");
  return {
    fontLoaded: document.fonts.check('14px "JetBrains Mono"'),
    vazirLoaded: document.fonts.check('14px "Vazirmatn"'),
    blurSupported: CSS.supports("backdrop-filter", "blur(1px)"),
    glassPanels: panels.length,
    blurredPanels: blurred,
    backdropLayers: backs.length,
    codeCardBottomGap: Math.round(screen.bottom - code.bottom),
    fadeMasked: getComputedStyle(faded).maskImage !== "none",
    expandLabel: expand.getAttribute("aria-label"),
    expandedCards: document.querySelectorAll("#glass-home-expanded .msg").length,
  };
});
console.log(report);

const shots = [
  ["glass-home", "glass-01-home"],
  ["glass-home-empty", "glass-03-home-empty"],
];

for (const [id, name] of shots) {
  const el = page.locator(`#${id}`);
  await el.scrollIntoViewIfNeeded();
  await el.screenshot({ path: path.join(out, `${name}.png`) });
}

// Expanded state scrolled to the end: the "show less" chevron and pinned code card.
const expanded = page.locator("#glass-home-expanded");
await expanded.scrollIntoViewIfNeeded();
await expanded.locator(".main-scroll").evaluate((el) => {
  el.scrollTop = el.scrollHeight;
});
await page.waitForTimeout(120);
await expanded.screenshot({ path: path.join(out, "glass-02-home-expanded.png") });

await browser.close();
