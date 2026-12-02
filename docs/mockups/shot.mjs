import { chromium } from "playwright";
import path from "node:path";

const root = path.dirname(new URL(import.meta.url).pathname);
const out = path.join(root, "shots");

const browser = await chromium.launch();
const context = await browser.newContext({
  viewport: { width: 1400, height: 2100 },
  deviceScaleFactor: 3,
});
const page = await context.newPage();

await page.goto(`file://${path.join(root, "mockups.html")}`);
await page.evaluate(() => document.fonts.ready);
await page.waitForTimeout(250);

const report = await page.evaluate(() => {
  const scroller = document.querySelector("#main-collapsed .main-scroll");
  const card = document.querySelector("#main-collapsed .code-card").getBoundingClientRect();
  const screen = document.querySelector("#main-collapsed").getBoundingClientRect();
  return {
    fontLoaded: document.fonts.check('14px "JetBrains Mono"'),
    collapsedScrollHeight: scroller.scrollHeight,
    collapsedClientHeight: scroller.clientHeight,
    codeCardBottomGap: Math.round(screen.bottom - card.bottom),
  };
});
console.log(report);

const shots = [
  ["main-collapsed", "01-main-collapsed"],
  ["main-expanded", "02-main-expanded"],
  ["history", "03-balance-history"],
  ["guide", "04-setup"],
  ["settings", "06-settings"],
  ["notifications", "05-notifications"],
];

for (const [id, name] of shots) {
  const el = page.locator(`#${id}`);
  await el.scrollIntoViewIfNeeded();
  await el.screenshot({ path: path.join(out, `${name}.png`) });
}

// Expanded state scrolled to the end: the last messages, "show less", and code card.
const expanded = page.locator("#main-expanded");
await expanded.scrollIntoViewIfNeeded();
await expanded.locator(".main-scroll").evaluate((el) => {
  el.scrollTop = el.scrollHeight;
});
await page.waitForTimeout(120);
await expanded.screenshot({ path: path.join(out, "03-main-expanded-end.png") });

await browser.close();
