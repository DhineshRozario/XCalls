{
// The tabs of the home page. Without scripts, all parts show below each other and the links still work.
const byId = id => document.getElementById(id);
const strip = byId("tabs"), tabs = [...strip.children], panels = [...document.querySelectorAll(".panel")];
const calm = matchMedia("(prefers-reduced-motion:reduce)").matches;
strip.setAttribute("role", "tablist");
tabs.forEach(tab => {
  const panel = byId(tab.hash.slice(1));
  tab.role = "tab"; tab.id = `tab-${panel.id}`; tab.setAttribute("aria-controls", panel.id);
  panel.setAttribute("role", "tabpanel"); panel.setAttribute("aria-labelledby", tab.id);
});
const [before, after] = byId("next").querySelectorAll("a"), dots = document.querySelector(".dots");
dots.innerHTML = "<i></i>".repeat(tabs.length);

const open = panel => {
  panels.forEach(p => p.classList.toggle("on", p === panel));
  const at = tabs.findIndex(tab => tab.hash === `#${panel.id}`);
  tabs.forEach((tab, i) => {
    tab.setAttribute("aria-selected", i === at);
    tab.tabIndex = i === Math.max(at, 0) ? 0 : -1;
    dots.children[i].classList.toggle("on", i === at);
  });
  document.querySelectorAll("#links a").forEach(a => a.hash === `#${panel.id}` ? a.setAttribute("aria-current", "true") : a.removeAttribute("aria-current"));
  if (at >= 0) strip.scrollTo({ left: tabs[at].offsetLeft - (strip.clientWidth - tabs[at].offsetWidth) / 2, behavior: calm ? "auto" : "smooth" });
  const label = (link, tab, text) => { link.style.visibility = tab ? "" : "hidden"; if (tab) { link.href = tab.hash; link.textContent = text(tab.textContent); } };
  label(before, tabs[at - 1], name => `← ${name}`); // nothing before the first tab, and none for Contact and Get started
  label(after, at < 0 ? tabs[0] : tabs[at + 1], name => `${name} →`);
};

/** Opens what the address names: a tab, or a part inside one. */
const follow = first => {
  let target = null;
  try { target = byId(decodeURIComponent(location.hash.slice(1))); } catch {}
  const panel = target?.closest(".panel") ?? panels[0];
  open(panel);
  const behavior = first === true || calm ? "instant" : "smooth";
  if (!target) return; // the plain address: stay where the page is
  if (!panel.contains(target)) scrollTo({ top: 0, behavior }); // the name of the app at the top
  else if (target !== panel) {
    for (let e = target; e !== panel; e = e.parentElement) if (e.tagName === "DETAILS") e.open = true;
    target.scrollIntoView({ behavior });
  } else {
    // The tabs go right under the bar. Never glide back up through a long part.
    const top = strip.parentElement.offsetTop - document.querySelector(".bar").offsetHeight;
    scrollTo({ top, behavior: scrollY > top ? "instant" : behavior });
  }
};
// Every link to a part of this page, so that the browser does not jump before the part shows.
document.addEventListener("click", e => {
  const link = e.target.closest('a[href^="#"]');
  if (!link || link.id === "up" || e.ctrlKey || e.metaKey || e.shiftKey) return;
  e.preventDefault();
  if (link.hash !== location.hash) history.pushState(null, "", link.hash);
  follow();
  // Continue reading there, also with a keyboard or a screen reader.
  if (!link.closest("#tabs")) { const p = document.querySelector(".panel.on"); p.tabIndex = -1; p.focus({ preventScroll: true }); }
});
addEventListener("popstate", follow); addEventListener("hashchange", follow);
strip.addEventListener("keydown", e => {
  const now = tabs.indexOf(document.activeElement);
  const to = { ArrowRight: now + 1, ArrowLeft: now - 1, Home: 0, End: tabs.length - 1 }[e.key];
  if (now < 0 || to === undefined) return;
  e.preventDefault(); const tab = tabs[(to + tabs.length) % tabs.length]; tab.click(); tab.focus();
});
// A swipe on a touch screen, unless it moves something that scrolls sideways itself.
let from = null;
const main = strip.parentElement;
main.addEventListener("touchstart", e => {
  from = e.touches.length === 1 && !e.target.closest(".tabs,.table,.pictures") ? e.touches[0] : null;
}, { passive: true });
main.addEventListener("touchend", e => {
  if (!from) return;
  const x = e.changedTouches[0].clientX - from.clientX, y = e.changedTouches[0].clientY - from.clientY;
  if (Math.abs(x) < 80 || Math.abs(y) > Math.abs(x) / 2) return;
  const link = x < 0 ? after : before;
  if (link.style.visibility !== "hidden") link.click();
}, { passive: true });

// The kinds of rules.
const kinds = [...document.querySelectorAll(".kind")];
const chips = kinds.map(kind => {
  const b = document.createElement("button"); b.type = "button"; b.textContent = kind.dataset.kind;
  b.onclick = () => { kinds.forEach(k => k.classList.toggle("on", k === kind)); chips.forEach(c => c.setAttribute("aria-pressed", c === b)); };
  byId("kinds").append(b); return b;
});
chips[3].click();

// Open or close every help topic.
const all = byId("all"), topics = [...byId("help").querySelectorAll("details")];
all.onclick = () => {
  const show = all.getAttribute("aria-expanded") === "false";
  topics.forEach(t => { t.open = show; }); all.setAttribute("aria-expanded", show); all.textContent = show ? "Close all" : "Open all";
};

// Who calls, when, the step that decides (as numbered in the list), the result and why.
const calls = [
  ["+1 202 555 0123", "A number you do not know, at 02:00", 6, "block", "Blocked", "Your +1 rule works from 22:00 to 07:00."],
  ["The same number", "Again, at 14:00", 8, "silence", "Silenced", "The rule is resting, so your choice for unknown callers decides."],
  ["Your sister", "At 02:05", 3, "rings", "Rings", "She is on your exception list, which wins over every rule."],
  ["A friend in New York", "A saved contact with a +1 number, at 23:00", 5, "rings", "Rings", "Rules do not apply to saved contacts, unless you want that."],
  ["Hidden number", "At any time", 2, "block", "Blocked", "Your choice for callers who hide their number."]];
const answer = byId("answer"), steps = document.querySelector(".steps");
const buttons = calls.map(([who, when, step, kind, result, why]) => {
  const b = document.createElement("button"); b.type = "button";
  b.innerHTML = `<b>${who}</b><span>${when}</span>`;
  b.onclick = () => {
    buttons.forEach(x => x.setAttribute("aria-pressed", x === b));
    answer.hidden = false; answer.innerHTML = `<b class="${kind}">${result}</b>${why}`;
    steps.classList.add("live");
    [...steps.children].forEach((li, i) => { li.classList.toggle("past", i < step - 1); li.classList.toggle("hit", i === step - 1); });
  };
  byId("callers").append(b); return b;
});
buttons[0].click();
follow(true);
}
