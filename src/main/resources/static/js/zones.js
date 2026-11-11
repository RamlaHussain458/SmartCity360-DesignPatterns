'use strict';

routes.zones = async view => {
  const open = new Set();
  let firstLoad = true;
  const typeName = { CITY: 'City', DISTRICT: 'District', STREET: 'Street', BUILDING: 'Building' };
  const childName = { CITY: 'district', DISTRICT: 'street', STREET: 'building' };
  const stateText = { ON: 'On', OFF: 'Off', PARTIAL: 'Partly on' };
  const offCount = n => n.type === 'BUILDING' ? (n.powerState === 'OFF' ? 1 : 0) : n.children.reduce((sum, c) => sum + offCount(c), 0);

  view.innerHTML = pageHead('City zones', 'Composite pattern',
    'The city, districts, streets and buildings form one tree. Every command works at any level and is passed down to everything beneath it.') +
    `<div id="summary" class="tiles"></div><div id="opResult"></div>
     <section class="panel"><h2>Zone hierarchy</h2>
       <p class="sub">Try “Shut down” on a district, then restore a single building to see a partly powered zone.</p>
       <ul class="tree" id="tree"></ul></section>`;

  const nodeHtml = n => {
    const off = offCount(n), on = n.buildingCount - off;
    const power = `<span class="acts-main">
      <button class="danger small" data-act="shutdown" data-id="${esc(n.id)}" data-name="${esc(n.name)}" data-type="${n.type}" data-on="${on}" ${n.powerState === 'OFF' ? 'disabled title="Already shut down"' : ''}>Shut down</button>
      <button class="secondary small" data-act="restore" data-id="${esc(n.id)}" ${n.powerState === 'ON' ? 'disabled title="Already powered"' : ''}>Restore</button></span>`;
    const acts = `<span class="acts">
      <button class="secondary small" data-act="report" data-id="${esc(n.id)}">Report usage</button>
      ${n.type !== 'BUILDING' ? `<button class="secondary small" data-act="add" data-id="${esc(n.id)}" data-type="${n.type}" data-name="${esc(n.name)}">Add ${childName[n.type]}</button>` : ''}
      ${n.type !== 'CITY' ? `<button class="danger small" data-act="delete" data-id="${esc(n.id)}" data-name="${esc(n.name)}">Delete</button>` : ''}</span>`;
    const rowClass = n.powerState === 'OFF' ? 'off' : n.powerState === 'PARTIAL' ? 'partial' : '';
    const row = caret => `<div class="znode ${rowClass}">${caret}<span class="name">${esc(n.name)}</span><span class="badge">${typeName[n.type]}</span>
      <span class="badge state-${n.powerState}">${stateText[n.powerState]}</span>${power}${acts}
      <span class="usage">${num(n.usageKwh)} kWh${n.type !== 'BUILDING' ? ' · ' + n.buildingCount + ' buildings' + (off && n.powerState === 'PARTIAL' ? ' · ' + off + ' off' : '') : ''}</span></div>`;
    if (n.type === 'BUILDING') return `<li class="leaf">${row('')}</li>`;
    return `<li><details data-id="${esc(n.id)}" ${open.has(n.id) ? 'open' : ''}><summary>${row('<span class="caret">▸</span>')}</summary>
      <ul>${n.children.map(nodeHtml).join('') || '<li class="muted small" style="padding:6px 0 6px 12px">Empty. Add something below this zone.</li>'}</ul></details></li>`;
  };

  const load = async () => {
    const tree = await api('/zones/tree');
    if (firstLoad) { open.add(tree.id); firstLoad = false; }
    const off = offCount(tree);
    $('#summary').innerHTML = tile(num(tree.usageKwh, 0) + ' kWh', 'Current draw across the city') +
      tile(tree.buildingCount, 'Buildings connected') +
      tile(off + ' of ' + tree.buildingCount, 'Buildings shut down', off === 0 ? 'ok' : off === tree.buildingCount ? 'bad' : 'warn') +
      tile(stateText[tree.powerState], 'City power state', tree.powerState === 'ON' ? 'ok' : tree.powerState === 'OFF' ? 'bad' : 'warn');
    $('#tree').innerHTML = nodeHtml(tree);
  };
  await load();

  $('#tree').addEventListener('toggle', e => {
    const id = e.target.dataset && e.target.dataset.id;
    if (id) { e.target.open ? open.add(id) : open.delete(id); }
  }, true);

  const show = (text, kind = 'info') => { $('#opResult').innerHTML = `<div class="alert ${kind}">${esc(text)}</div>`; };

  $('#tree').addEventListener('click', async e => {
    const b = e.target.closest('button[data-act]');
    if (!b) return;
    e.preventDefault(); e.stopPropagation();
    const { act, id } = b.dataset;
    try {
      if (act === 'report') { const r = await api(`/zones/${id}/usage`); show(r.message); }
      else if (act === 'shutdown') {
        const n = Number(b.dataset.on);
        const scope = b.dataset.type === 'CITY' ? ' (the whole city)' : '';
        if (!confirm(`Shut down ${b.dataset.name}${scope}?\n\nThis cuts power to ${n} building${n === 1 ? '' : 's'} that ${n === 1 ? 'is' : 'are'} currently on.`)) return;
        const r = await api(`/zones/${id}/shutdown`, 'POST'); show(r.message, r.buildingsAffected ? 'bad' : 'info'); toast(r.message); await load();
      }
      else if (act === 'restore') { const r = await api(`/zones/${id}/restore`, 'POST'); show(r.message, r.buildingsAffected ? 'ok' : 'info'); toast(r.message); await load(); }
      else if (act === 'delete') {
        if (confirm(`Delete ${b.dataset.name} and everything inside it?`)) { await api(`/zones/${id}`, 'DELETE'); show(`${b.dataset.name} was deleted`); await load(); }
      } else if (act === 'add') addDialog(id, b.dataset.type, b.dataset.name);
    } catch (err) { toast(err.message, 'bad'); }
  });

  function addDialog(parentId, parentType, parentName) {
    const kind = childName[parentType];
    const body = modal.open(`Add ${kind} to ${parentName}`,
      `<form id="addForm"><label>Name<input name="name" required maxlength="60" autofocus></label>
       ${kind === 'building' ? '<label>Electricity load (kWh)<input name="load" type="number" min="1" step="0.1" required></label>' : ''}
       <div class="row"><button type="submit">Add ${kind}</button><button type="button" class="secondary" data-close>Cancel</button></div></form>`);
    $('#addForm', body).addEventListener('submit', async ev => {
      ev.preventDefault();
      const f = new FormData(ev.target);
      try {
        const created = await api(`/zones/${parentId}/children`, 'POST',
          { name: f.get('name'), loadKwh: f.get('load') ? Number(f.get('load')) : null });
        open.add(parentId);
        modal.close(); show(`Added ${kind} “${created.name}”`, 'ok'); await load();
      } catch (err) { toast(err.message, 'bad'); }
    });
  }
};
