{
// The way back to the top.
const up = document.getElementById("up");
const scrolled = () => { up.hidden = scrollY < 500; }; scrolled(); addEventListener("scroll", scrolled, { passive: true });
}
