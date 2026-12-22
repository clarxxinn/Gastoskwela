const menu = document.querySelector('#menu');
menu.hidden = false;
menu.addEventListener('click', () => {
  menu.setAttribute('aria-expanded', menu.getAttribute('aria-expanded') !== 'true');
});
document.addEventListener('click', event => {
  if (!menu.contains(event.target)) menu.setAttribute('aria-expanded', 'false');
});
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && menu.getAttribute('aria-expanded') === 'true') {
    menu.setAttribute('aria-expanded', 'false');
    menu.focus();
  }
});
document.querySelector('.install').addEventListener('click', () => {
  document.querySelector('#install').open = true;
});

const reduced = matchMedia('(prefers-reduced-motion: reduce)');
const gallery = document.querySelector('.gallery');
const screens = [...gallery.querySelectorAll('a')];
const preview = document.querySelector('dialog');

function showScreen(container, link) {
  const image = container.querySelector('img');
  image.src = link.href;
  image.alt = link.querySelector('img').alt;
  container.querySelector('span').textContent = link.dataset.screen;
  if (!reduced.matches) {
    image.animate([{ opacity: .4, scale: .98 }, { opacity: 1, scale: 1 }], { duration: 260 });
  }
}

// Keep vertical scrolling and pinch zoom native while handling horizontal swipes.
function swipe(target, move, tap) {
  let start;
  let handled = false;
  target.addEventListener('pointerdown', event => {
    handled = false;
    if (event.isPrimary) start = event;
  });
  target.addEventListener('pointercancel', () => { start = null; });
  target.addEventListener('pointerup', event => {
    if (start?.pointerId !== event.pointerId) return;
    const dx = event.clientX - start.clientX;
    const dy = event.clientY - start.clientY;
    start = null;
    if (Math.abs(dx) > Math.max(32, Math.abs(dy))) {
      handled = true;
      move(dx < 0 ? 1 : -1);
    } else if (tap && event.pointerType === 'touch' && Math.hypot(dx, dy) < 12) {
      // Some browsers suppress the synthesized click just after a swipe.
      handled = true;
      tap();
    }
  });
  target.addEventListener('click', event => {
    if (!handled || event.detail === 0) tap?.();
    handled = false;
  });
}

const art = document.querySelector('.art');
const showcase = document.querySelector('.showcase');
const phone = art.querySelector('button');
const tour = document.querySelector('.tour');
const examples = ['07-home', '08-expenses', '11-allowance', '15-reports']
  .map(name => screens.find(a => a.href.endsWith('/' + name + '.png')));
let current = 0;
function explore(step) {
  current = (current + step + examples.length) % examples.length;
  showScreen(showcase, examples[current]);
}
phone.hidden = tour.hidden = false;
showcase.addEventListener('pointerdown', event => {
  if (event.pointerType === 'touch') art.querySelector('.rig').classList.add('exploring');
});
swipe(phone, explore, () => explore(1));
// The four main screens share the same bottom bar in the Android renders.
const tabs = document.createElement('div');
tabs.className = 'phone-tabs';
examples.forEach((link, index) => {
  const tab = document.createElement('button');
  tab.setAttribute('aria-label', 'Preview ' + link.dataset.screen);
  swipe(tab, explore, () => explore(index - current));
  tabs.append(tab);
});
phone.after(tabs);
tour.querySelectorAll('button').forEach((button, i) => {
  button.addEventListener('click', () => explore(i ? 1 : -1));
});
showcase.addEventListener('keydown', event => {
  if (event.key === 'ArrowLeft') explore(-1);
  if (event.key === 'ArrowRight') explore(1);
});
art.addEventListener('pointermove', event => {
  if (reduced.matches || event.pointerType !== 'mouse') return;
  const rect = art.getBoundingClientRect();
  art.style.setProperty('--pitch', (0.5 - (event.clientY - rect.top) / rect.height) * 13 + 'deg');
  art.style.setProperty('--yaw', ((event.clientX - rect.left) / rect.width - 0.5) * 24 + 'deg');
});
art.addEventListener('pointerleave', () => {
  art.style.removeProperty('--pitch');
  art.style.removeProperty('--yaw');
});

// Continue past the last screen without an empty edge or a change of direction.
// Only the original set is exposed to keyboard and screen reader navigation.
const controls = document.querySelector('.controls');
const [play, previous, next] = controls.querySelectorAll('button');
let playing = !reduced.matches;
let visible = false;
let interacting = false;
let resumeTimer;
let frame, lastTime, position;
let cycle;
function sizeStrip() {
  const step = screens[1].getBoundingClientRect().left - screens[0].getBoundingClientRect().left;
  cycle = step * screens.length;
  const needed = screens.length + Math.ceil(gallery.clientWidth / step) + 1;
  while (gallery.childElementCount < needed) {
    const copy = screens[gallery.childElementCount % screens.length].cloneNode(true);
    copy.tabIndex = -1;
    copy.setAttribute('aria-hidden', 'true');
    gallery.append(copy);
  }
  position = gallery.scrollLeft % cycle;
}
sizeStrip();
window.addEventListener('resize', sizeStrip);
function glide(time) {
  position = (position + Math.min(64, time - lastTime) * .042) % cycle;
  gallery.scrollLeft = position;
  lastTime = time;
  frame = requestAnimationFrame(glide);
}
function syncPlayback() {
  cancelAnimationFrame(frame);
  play.setAttribute('aria-label', playing ? 'Pause slideshow' : 'Play slideshow');
  if (playing && visible && !interacting && !document.hidden && !preview.open) {
    position = gallery.scrollLeft;
    lastTime = performance.now();
    frame = requestAnimationFrame(glide);
  }
}
function pause() {
  playing = false;
  syncPlayback();
}
play.addEventListener('click', () => {
  playing = !playing;
  syncPlayback();
});
// Swiping up the page should not permanently turn off the moving strip.
function holdStrip() {
  clearTimeout(resumeTimer);
  interacting = true;
  syncPlayback();
}
function releaseStrip() {
  if (!interacting) return;
  clearTimeout(resumeTimer);
  resumeTimer = setTimeout(() => {
    interacting = false;
    syncPlayback();
  }, 700);
}
gallery.addEventListener('pointerdown', holdStrip);
window.addEventListener('pointerup', releaseStrip);
window.addEventListener('pointercancel', releaseStrip);
gallery.addEventListener('scroll', releaseStrip, { passive: true });
gallery.addEventListener('focusin', event => {
  if (event.target.matches(':focus-visible')) pause();
});
gallery.addEventListener('keydown', pause);
gallery.addEventListener('wheel', event => {
  if (event.deltaX || event.shiftKey) pause();
}, { passive: true });
document.addEventListener('visibilitychange', syncPlayback);
reduced.addEventListener('change', pause);
for (const button of [previous, next]) {
  button.addEventListener('click', () => {
    pause();
    const step = cycle / screens.length;
    if (button === previous && gallery.scrollLeft < step) gallery.scrollLeft += cycle;
    if (button === next && gallery.scrollLeft >= cycle - .5) gallery.scrollLeft -= cycle;
    gallery.scrollBy({ left: button === next ? step : -step, behavior: reduced.matches ? 'auto' : 'smooth' });
  });
}
controls.hidden = false;
syncPlayback();

if ('IntersectionObserver' in window) {
  const observer = new IntersectionObserver(entries => {
    for (const entry of entries) {
      if (entry.target === gallery) {
        visible = entry.isIntersecting;
        syncPlayback();
      } else if (entry.isIntersecting) {
        entry.target.classList.add('revealed');
        entry.target.addEventListener('animationend', event => {
          if (event.target === entry.target) entry.target.classList.remove('revealed');
        });
        observer.unobserve(entry.target);
      }
    }
  }, { threshold: .12 });
  observer.observe(gallery);
  document.querySelectorAll('.feature, #faq h2, details').forEach(item => observer.observe(item));
} else {
  play.hidden = true;
}

if (preview.showModal) {
  let index;
  function browse(step) {
    index = (index + step + screens.length) % screens.length;
    showScreen(preview, screens[index]);
  }
  document.addEventListener('click', event => {
    const link = event.target.closest('.feature, .gallery a');
    if (!link || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    index = screens.findIndex(a => a.href === link.href);
    browse(0);
    preview.showModal();
    syncPlayback();
  });
  preview.addEventListener('close', syncPlayback);
  preview.querySelector('button').addEventListener('click', () => preview.close());
  preview.addEventListener('click', event => {
    if (event.target === preview) preview.close();
  });
  preview.querySelectorAll('.pager button').forEach((button, i) => {
    button.addEventListener('click', () => browse(i ? 1 : -1));
  });
  preview.addEventListener('keydown', event => {
    if (event.key === 'ArrowLeft') browse(-1);
    if (event.key === 'ArrowRight') browse(1);
  });
  swipe(preview.querySelector('img'), browse);
}

// Keep the verified link usable when GitHub is unavailable or rate limited.
// New builds can be attached to a release or committed in its tagged apk/ folder.
async function checkRelease() {
  const project = 'clarxxinn/Gastoskwela';
  const api = 'https://api.github.com/repos/' + project;
  const response = await fetch(api + '/releases/latest');
  if (!response.ok) return;
  const { tag_name: tag, assets } = await response.json();
  if (!/^v\d+\.\d+\.\d+$/.test(tag)) return;
  const filename = 'Gastoskwela-' + tag + '.apk';
  const asset = assets.find(item => item.name === filename && item.state === 'uploaded');
  let bytes = asset?.size;
  let path = 'releases/download/' + tag + '/' + filename;
  if (!asset) {
    if (tag === document.querySelector('#version').textContent) return;
    const file = await fetch(api + '/contents/apk/' + filename + '?ref=' + tag);
    if (!file.ok) return;
    bytes = (await file.json()).size;
    path = 'raw/refs/tags/' + tag + '/apk/' + filename;
  }
  if (!(bytes > 0)) return;
  for (const link of document.querySelectorAll('.download, .apk-link')) {
    link.href = 'https://github.com/' + project + '/' + path;
  }
  document.querySelector('#version').textContent = tag;
  document.querySelector('#size').textContent = (bytes / 1048576).toFixed(1) + ' MiB';
}
checkRelease().catch(() => { /* The static download remains available. */ });
