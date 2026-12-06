import { chromium } from "playwright";
import path from "node:path";

const root = path.dirname(new URL(import.meta.url).pathname);
const out = path.join(root, "shots");

const browser = await chromium.launch();
const context = await browser.newContext({
  viewport: { width: 1400, height: 1960 },
  deviceScaleFactor: 3,
});
const page = await context.newPage();

await page.goto(`file://${path.join(root, "notifications.html")}`);
await page.evaluate(() => document.fonts.ready);
await page.waitForTimeout(250);

const report = await page.evaluate(() => ({
  fontLoaded: document.fonts.check('14px "JetBrains Mono"'),
  persianLoaded: document.fonts.check('14px "Vazirmatn"'),
  screens: [...document.querySelectorAll(".screen")].map((screen) => {
    const rect = screen.getBoundingClientRect();
    return {
      id: screen.id,
      width: Math.round(rect.width),
      height: Math.round(rect.height),
      scrollWidth: screen.scrollWidth,
      scrollHeight: screen.scrollHeight,
    };
  }),
}));
console.log(report);

const shots = [
  ["notif-lock", "notif-01-lock"],
  ["notif-shade-collapsed", "notif-02-shade-collapsed"],
  ["notif-shade-expanded", "notif-03-shade-expanded"],
  ["notif-heads-up", "notif-04-heads-up"],
];

for (const [id, name] of shots) {
  const el = page.locator(`#${id}`);
  await el.scrollIntoViewIfNeeded();
  await el.screenshot({ path: path.join(out, `${name}.png`) });
}

await browser.close();
