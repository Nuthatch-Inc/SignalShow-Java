// Every entry is already readable without JavaScript, including on a saved page.
const form = document.getElementById('filters');
const counter = document.getElementById('result');
const entries = Array.from(document.querySelectorAll('details.entry'), node => ({
  node,
  area: node.querySelector('.area').textContent,
  text: (node.querySelector('.item strong').textContent + ' ' + node.querySelector('.area').textContent +
    ' ' + node.querySelector('.note').textContent +
    ' ' + node.id.replaceAll('-', ' ')).toLowerCase(),
  checks: Array.from(node.querySelectorAll('[data-status]'), el => el.dataset.status),
}));

function filter() {
  const { query, area, check, status } = form.elements;
  const words = query.value.toLowerCase().trim().split(/\s+/);
  let count = 0;
  for (const row of entries) {
    const matches = (!area.value || area.value === row.area)
      && words.every(word => row.text.includes(word))
      && (!status.value || (check.value === ''
        ? row.checks.includes(status.value)
        : row.checks[check.value] === status.value));
    row.node.hidden = !matches;
    if (matches) count++;
  }
  counter.textContent = count ? count + ' of ' + entries.length + ' entries'
    : 'No entries match. Clear the filters to see all entries.';
}

function clearFilters() {
  form.reset();
  filter();
}

function openEntry() {
  const target = document.getElementById(location.hash.slice(1));
  if (!target?.matches('.entry')) return;
  if (target.hidden) clearFilters();
  target.open = true;
  requestAnimationFrame(() => {
    target.querySelector('summary').focus({preventScroll: true});
    target.scrollIntoView({block: 'start'});
  });
}

form.addEventListener('input', filter);
form.addEventListener('submit', event => event.preventDefault());
form.querySelector('button').addEventListener('click', clearFilters);
window.addEventListener('hashchange', openEntry);
window.addEventListener('pageshow', filter);
form.hidden = false;
filter();
openEntry();
