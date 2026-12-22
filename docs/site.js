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

const gallery = document.querySelector('.gallery');
const controls = document.querySelector('.controls');
const [previous, next] = controls.querySelectorAll('button');
function updateControls() {
  previous.disabled = gallery.scrollLeft < 2;
  next.disabled = gallery.scrollLeft + gallery.clientWidth >= gallery.scrollWidth - 2;
}
controls.hidden = false;
for (const button of [previous, next]) {
  button.addEventListener('click', () => {
    const step = gallery.children[1].offsetLeft - gallery.children[0].offsetLeft;
    gallery.scrollBy({ left: button === next ? step : -step });
  });
}
gallery.addEventListener('scroll', updateControls, { passive: true });
window.addEventListener('resize', updateControls);
updateControls();

const preview = document.querySelector('dialog');
if (preview.showModal) {
  gallery.addEventListener('click', event => {
    const link = event.target.closest('a');
    if (!link || event.ctrlKey || event.metaKey || event.shiftKey) return;
    event.preventDefault();
    const image = preview.querySelector('img');
    image.src = link.href;
    image.alt = link.querySelector('img').alt;
    preview.showModal();
  });
  preview.addEventListener('click', event => {
    if (event.target === preview || event.target.closest('button')) preview.close();
  });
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
