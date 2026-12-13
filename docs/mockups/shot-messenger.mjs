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

await page.goto(`file://${path.join(root, "messenger.html")}`);
await page.evaluate(() => document.fonts.ready);
await page.waitForTimeout(250);

const report = await page.evaluate(() => {
  const screens = [...document.querySelectorAll("[data-screen]")].map((el) => ({
    id: el.id,
    w: el.getBoundingClientRect().width,
    h: el.getBoundingClientRect().height,
  }));
  const overflow = [...document.querySelectorAll("[data-screen]")].flatMap((el) => {
    const bad = [];
    if (el.scrollWidth > el.clientWidth + 1) bad.push(`${el.id}: horizontal ${el.scrollWidth}/${el.clientWidth}`);
    if (el.scrollHeight > el.clientHeight + 1) bad.push(`${el.id}: vertical ${el.scrollHeight}/${el.clientHeight}`);
    return bad;
  });
  return {
    fontLoaded: document.fonts.check('14px "JetBrains Mono"'),
    persianLoaded: document.fonts.check('14px "Vazirmatn"'),
    screens,
    overflow,
  };
});
console.log(JSON.stringify(report, null, 2));

const shots = [
  ["msgs-all", "msg-01-all"],
  ["msgs-unknown", "msg-02-unknown"],
  ["msgs-blocked", "msg-03-blocked"],
  ["msgs-empty", "msg-04-empty"],
  ["msgs-search", "msg-05-search"],
  ["convo-main", "msg-06-conversation"],
  ["convo-otp", "msg-07-otp"],
  ["convo-persian", "msg-08-persian"],
  ["msg-actions", "msg-09-message-actions"],
  ["thread-actions", "msg-10-thread-actions"],
  ["confirm-delete", "msg-11-delete-confirm"],
  ["new-message", "msg-12-new-message"],
  ["settings", "msg-13-settings"],
];

for (const [id, name] of shots) {
  const el = page.locator(`#${id}`);
  await el.scrollIntoViewIfNeeded();
  await el.screenshot({ path: path.join(out, `${name}.png`) });
}

await browser.close();
