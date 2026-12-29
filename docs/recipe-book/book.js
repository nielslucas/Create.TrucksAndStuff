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
