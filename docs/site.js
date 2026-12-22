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
  container.querySelector('span').textContent = link.textContent;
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
  tab.setAttribute('aria-label', 'Preview ' + link.textContent);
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

// Use one set of links for touch, keyboard and autoplay. Reverse at the ends
// so the strip never jumps or introduces duplicate focus targets.
const controls = document.querySelector('.controls');
const [play, previous, next] = controls.querySelectorAll('button');
let playing = !reduced.matches;
let visible = false;
let hovering = false;
let frame, lastTime, position;
let direction = 1;
function glide(time) {
  const end = gallery.scrollWidth - gallery.clientWidth;
  position += direction * Math.min(64, time - lastTime) * .034;
  if (position >= end || position <= 0) direction = position <= 0 ? 1 : -1;
  position = Math.max(0, Math.min(end, position));
  gallery.scrollLeft = position;
  lastTime = time;
  frame = requestAnimationFrame(glide);
}
function syncPlayback() {
  cancelAnimationFrame(frame);
  play.setAttribute('aria-label', playing ? 'Pause slideshow' : 'Play slideshow');
  gallery.classList.toggle('running', playing);
  if (playing && visible && !hovering && !document.hidden && !preview.open) {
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
for (const event of ['pointerdown', 'focusin', 'keydown']) gallery.addEventListener(event, pause);
gallery.addEventListener('wheel', event => {
  if (event.deltaX || event.shiftKey) pause();
}, { passive: true });
gallery.addEventListener('pointerenter', event => {
  hovering = event.pointerType === 'mouse';
  syncPlayback();
});
gallery.addEventListener('pointerleave', () => {
  hovering = false;
  syncPlayback();
});
document.addEventListener('visibilitychange', syncPlayback);
reduced.addEventListener('change', pause);
function updateArrows() {
  previous.disabled = gallery.scrollLeft < 2;
  next.disabled = gallery.scrollLeft + gallery.clientWidth >= gallery.scrollWidth - 2;
}
for (const button of [previous, next]) {
  button.addEventListener('click', () => {
    pause();
    const step = screens[1].offsetLeft - screens[0].offsetLeft;
    gallery.scrollBy({ left: button === next ? step : -step, behavior: reduced.matches ? 'auto' : 'smooth' });
  });
}
controls.hidden = false;
gallery.addEventListener('scroll', updateArrows, { passive: true });
window.addEventListener('resize', updateArrows);
updateArrows();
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
  document.querySelectorAll('.feature, .gallery-header, #faq h2, details').forEach(item => observer.observe(item));
} else {
  play.hidden = true;
}

if (preview.showModal) {
  let index;
  function browse(step) {
    index = (index + step + screens.length) % screens.length;
    showScreen(preview, screens[index]);
  }
  for (const link of document.querySelectorAll('.feature, .gallery a')) {
    link.addEventListener('click', event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
      event.preventDefault();
      index = screens.findIndex(a => a.href === link.href);
      browse(0);
      preview.showModal();
      syncPlayback();
    });
  }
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
