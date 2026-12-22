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

const reduced = matchMedia('(prefers-reduced-motion: reduce)');

// Keep native details behavior without JS. While closing, keep the answer
// rendered until the animation ends. Reverse it if the user taps again.
for (const item of document.querySelectorAll('#faq details')) {
  const answer = item.querySelector('.answer');
  let motion;
  item.querySelector('summary').addEventListener('click', event => {
    if (reduced.matches || !answer.animate) return;
    event.preventDefault();
    if (motion) {
      item.classList.toggle('closing');
      motion.reverse();
      return;
    }
    const closing = item.open;
    item.open = true;
    item.classList.toggle('closing', closing);
    motion = answer.animate([
      { height: '0px', opacity: 0 },
      { height: answer.scrollHeight + 'px', opacity: 1 }
    ], {
      duration: 300,
      easing: 'ease-in-out',
      direction: closing ? 'reverse' : 'normal'
    });
    motion.onfinish = () => {
      item.open = !item.classList.contains('closing');
      item.classList.remove('closing');
      motion = null;
    };
  });
}
document.querySelector('.install').addEventListener('click', () => {
  const item = document.querySelector('#install');
  if (!item.open || item.classList.contains('closing')) item.querySelector('summary').click();
});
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
function swipe(target, move) {
  let start;
  target.addEventListener('pointerdown', event => {
    if (event.isPrimary) start = event;
  });
  target.addEventListener('pointercancel', () => { start = null; });
  target.addEventListener('pointerup', event => {
    if (start?.pointerId !== event.pointerId) return;
    const dx = event.clientX - start.clientX;
    const dy = event.clientY - start.clientY;
    start = null;
    if (Math.abs(dx) > Math.max(32, Math.abs(dy))) {
      move(dx < 0 ? 1 : -1);
    }
  });
}

const art = document.querySelector('.art');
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
let visible = true;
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
  if (visible && !reduced.matches && !document.hidden) {
    position = gallery.scrollLeft;
    lastTime = performance.now();
    frame = requestAnimationFrame(glide);
  }
}
document.addEventListener('visibilitychange', syncPlayback);
reduced.addEventListener('change', syncPlayback);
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
  document.querySelectorAll('.feature, #faq-title').forEach(item => observer.observe(item));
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
  });
  preview.querySelector('button').addEventListener('click', () => preview.close());
  preview.addEventListener('click', event => {
    if (event.target === preview) preview.close();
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
