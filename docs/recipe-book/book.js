const search = document.getElementById('search');
const groups = [...document.querySelectorAll('#menu details')];
const openAtStart = groups.map(group => group.open);

search.addEventListener('input', () => {
  const wanted = search.value.trim().toLowerCase();
  let total = 0;

  groups.forEach((group, index) => {
    let found = 0;

    for (const entry of group.querySelectorAll('li')) {
      entry.hidden = !entry.textContent.toLowerCase().includes(wanted);
      found += entry.hidden ? 0 : 1;
    }

    group.hidden = found === 0;
    group.open = wanted ? found > 0 : openAtStart[index];
    total += found;
  });

  document.getElementById('nothing').hidden = total > 0;
});

search.addEventListener('keydown', event => {
  if (event.key !== 'Enter') return;

  const first = document.querySelector('#menu details:not([hidden]) li:not([hidden]) a');

  if (first) first.click();
});

// Ticks for recipes the maker of the mod is happy with, kept in this browser. Visitors of the public site do not see them.
const APPROVED = 'approved-recipes';
const boxes = [...document.querySelectorAll('[data-approves]')];
const entries = [...document.querySelectorAll('#menu [data-recipes]')];

const approvedKeys = () => new Set(JSON.parse(localStorage.getItem(APPROVED) || '[]'));

function mark(element, keys, approved) {
  const done = keys.filter(key => approved.has(key)).length;

  element.dataset.status = done === 0 ? 'none' : done < keys.length ? 'some' : 'all';
  element.title = `${done} of ${keys.length} recipes approved`;
}

function showApproved() {
  const approved = approvedKeys();

  for (const box of boxes) box.checked = box.dataset.approves.split(' ').every(key => approved.has(key));

  for (const entry of entries) mark(entry, entry.dataset.recipes.split(' '), approved);

  for (const group of groups) {
    const keys = [...group.querySelectorAll('[data-recipes]')].flatMap(entry => entry.dataset.recipes.split(' '));

    if (keys.length) mark(group.querySelector('summary'), [...new Set(keys)], approved);
  }
}

if (!location.hostname.endsWith('.github.io')) {
  for (const box of boxes) {
    box.parentElement.hidden = false;
    box.addEventListener('change', () => {
      const approved = approvedKeys();

      for (const key of box.dataset.approves.split(' ')) box.checked ? approved.add(key) : approved.delete(key);

      localStorage.setItem(APPROVED, JSON.stringify([...approved]));
      showApproved();
    });
  }

  // a tick in another tab
  window.addEventListener('storage', showApproved);
  showApproved();
}
