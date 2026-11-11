'use strict';

/* Audit log (City Manager only; the server enforces this). */
routes.audit = async view => {
  const list = await api('/audit');
  const when = iso => new Date(iso).toLocaleString();

  view.innerHTML = pageHead('Audit log', 'Who did what',
    'Every change made in the system is recorded here with who did it, when, and whether it worked. Reading pages is not recorded. The latest 200 entries are shown.') +
    `<section class="panel">
       <div class="row spread"><h2>Activity</h2>
         <label class="inline">Filter <input id="filter" type="search" placeholder="Person, action or target" style="width:240px"></label></div>
       <div style="overflow-x:auto"><table>
         <thead><tr><th>When</th><th>Who</th><th>What</th><th>Target</th><th>Result</th></tr></thead>
         <tbody id="rows"></tbody></table></div>
       <p id="count" class="muted small" style="margin-top:12px"></p>
     </section>`;

  const draw = () => {
    const q = $('#filter').value.trim().toLowerCase();
    const shown = list.filter(e => !q || [e.actor, e.action, e.target].join(' ').toLowerCase().includes(q));
    $('#rows').innerHTML = shown.map(e => `<tr>
      <td class="small">${esc(when(e.occurredAt))}</td><td><code>${esc(e.actor)}</code></td>
      <td>${esc(e.action)}</td><td>${esc(e.target)}</td>
      <td><span class="badge ${e.httpStatus < 400 ? 'ok' : 'bad'}">${e.httpStatus < 400 ? 'Done' : 'Failed (' + e.httpStatus + ')'}</span></td></tr>`).join('') ||
      '<tr><td colspan="5" class="muted">Nothing recorded yet.</td></tr>';
    $('#count').textContent = shown.length + ' of ' + list.length + ' entries';
  };
  $('#filter').addEventListener('input', draw);
  draw();
};
