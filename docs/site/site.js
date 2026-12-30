{
// The menu on small screens, and the way back to the top.
const menu = document.getElementById("menu"), links = document.getElementById("links"), up = document.getElementById("up");
const showMenu = open => { links.classList.toggle("open", open); menu.setAttribute("aria-expanded", open); };
menu.onclick = () => showMenu(!links.classList.contains("open"));
document.addEventListener("click", e => { if (!menu.contains(e.target)) showMenu(false); });
document.addEventListener("keydown", e => { if (e.key === "Escape") showMenu(false); });
const scrolled = () => { up.hidden = scrollY < 500; }; scrolled(); addEventListener("scroll", scrolled, { passive: true });
}
