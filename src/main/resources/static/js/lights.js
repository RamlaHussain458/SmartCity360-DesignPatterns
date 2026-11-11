'use strict';

routes.lights = async view => {
  let page = 0, model = '', on = '';
  const size = 12;
  const models = ['LED_60W_WARM', 'LED_100W_COOL', 'SOLAR_40W'];

  view.innerHTML = pageHead('Street lights', 'Flyweight pattern',
    'Every lamp of the same model points at one shared specification. A lamp only stores its own position and on/off state, so memory barely grows as the city adds lights.') +
    `<div id="stats" class="tiles"></div>
     <div class="grid cols-2">
       <section class="panel"><h2>Shared specifications</h2><p class="sub">Each model exists once, however many lamps use it.</p><div id="types"></div></section>
       <section class="panel"><h2>Memory test</h2>
         <p class="sub">Builds the same number of lamps twice: once sharing specifications, once with every lamp holding its own copy. Heap figures are approximate.</p>
         <div class="row"><label class="inline">Lamps <input id="benchCount" type="number" min="1000" max="200000" step="1000" value="50000" style="width:120px"></label>
           <button id="bench" type="button">Run test</button></div><div id="benchResult"></div></section>
     </div>
     <section class="panel"><div class="row spread"><h2>Lamps</h2>
       <div class="row"><select id="fModel" aria-label="Filter by model" style="width:auto"><option value="">All models</option>${models.map(m => `<option>${m}</option>`).join('')}</select>
         <select id="fOn" aria-label="Filter by state" style="width:auto"><option value="">Any state</option><option value="true">On</option><option value="false">Off</option></select></div></div>
       <div class="row" style="margin:12px 0"><label class="inline">Add <input id="genCount" type="number" min="1" max="100000" value="1000" style="width:100px"> lamps of
         <select id="genModel" style="width:auto"><option value="">mixed models</option>${models.map(m => `<option>${m}</option>`).join('')}</select></label>
         <button id="gen" type="button" class="secondary">Add lamps</button>
         <span style="margin-left:auto" class="row"><button id="allOn" type="button" class="secondary small">Switch all on</button><button id="allOff" type="button" class="danger small">Switch all off</button></span></div>
       <div style="overflow-x:auto"><table><thead><tr><th>Lamp</th><th>Position (m)</th><th>Model</th><th>Power</th><th>Brightness now</th><th>State</th><th></th></tr></thead><tbody id="rows"></tbody></table></div>
       <div class="pager"><span id="pageInfo" class="muted small"></span><button id="prev" class="secondary small" type="button">Previous</button><button id="next" class="secondary small" type="button">Next</button></div></section>`;

  const loadStats = async () => {
    const s = await api('/streetlights/stats');
    const saved = s.estimatedBytesWithout > 0 ? 100 * (1 - s.estimatedBytesWithFlyweight / s.estimatedBytesWithout) : 0;
    $('#stats').innerHTML = tile(num(s.totalLights, 0), 'Lamps in the city') + tile(num(s.lightsOn, 0), 'Currently on') +
      tile(s.sharedTypes, 'Shared specification objects', 'ok') +
      tile(bytes(s.estimatedBytesWithFlyweight), 'Estimated memory (without sharing: ' + bytes(s.estimatedBytesWithout) + ', ' + num(saved, 0) + '% saved)');
  };
  const loadTypes = async () => {
    const t = await api('/streetlights/types');
    $('#types').innerHTML = t.map(x => `<div class="layer" style="grid-template-columns:1fr 140px">
      <div><b>${esc(x.model)}</b><small>${esc(x.description)}</small><small>${x.wattage} W · ${num(x.lumens, 0)} lm · ${x.colorTempK} K · shared by ${num(x.lightsUsingIt, 0)} lamps</small></div>
      <div title="Brightness by hour of day"><div class="spark">${x.schedule.map(v => `<i style="height:${Math.max(v, 3)}%"></i>`).join('')}</div><small class="muted small">Brightness, 00:00 to 23:00</small></div></div>`).join('');
  };
  const loadRows = async () => {
    const q = new URLSearchParams({ page, size });
    if (model) q.set('model', model);
    if (on) q.set('on', on);
    const p = await api('/streetlights?' + q);
    const pages = Math.max(1, Math.ceil(p.total / size));
    $('#rows').innerHTML = p.items.map(l => `<tr><td>#${l.id}</td><td>${l.x}, ${l.y} (street ${l.streetNo})</td><td>${esc(l.model)}</td><td>${l.wattage} W</td>
      <td>${l.brightness}%</td><td><span class="badge state-${l.on ? 'ON' : 'OFF'}">${l.on ? 'On' : 'Off'}</span></td>
      <td><button class="secondary small" data-toggle="${l.id}">${l.on ? 'Switch off' : 'Switch on'}</button></td></tr>`).join('') ||
      '<tr><td colspan="7" class="muted">No lamps match these filters.</td></tr>';
    $('#pageInfo').textContent = `Page ${p.page + 1} of ${pages} · ${num(p.total, 0)} lamps`;
    $('#prev').disabled = p.page <= 0; $('#next').disabled = p.page + 1 >= pages;
  };
  const refresh = () => Promise.all([loadStats(), loadTypes(), loadRows()]);
  await refresh();

  $('#fModel').addEventListener('change', e => { model = e.target.value; page = 0; loadRows(); });
  $('#fOn').addEventListener('change', e => { on = e.target.value; page = 0; loadRows(); });
  $('#prev').addEventListener('click', () => { page--; loadRows(); });
  $('#next').addEventListener('click', () => { page++; loadRows(); });
  $('#rows').addEventListener('click', e => {
    const b = e.target.closest('[data-toggle]');
    if (b) busy(b, async () => { await api(`/streetlights/${b.dataset.toggle}/toggle`, 'POST'); await Promise.all([loadStats(), loadRows()]); });
  });
  $('#gen').addEventListener('click', e => busy(e.currentTarget, async () => {
    const r = await api('/streetlights/generate', 'POST', { count: Number($('#genCount').value), model: $('#genModel').value || null });
    toast(`Added ${num(r.added, 0)} lamps. The city now has ${num(r.total, 0)}.`); await refresh();
  }));
  const power = value => e => (!value && !confirm('Switch off every street light in the city?')) ? null : busy(e.currentTarget, async () => {
    const r = await api('/streetlights/power', 'POST', { on: value });
    toast(`${num(r.updated, 0)} lamps switched ${value ? 'on' : 'off'}`); await Promise.all([loadStats(), loadRows()]);
  });
  $('#allOn').addEventListener('click', power(true));
  $('#allOff').addEventListener('click', power(false));

  $('#bench').addEventListener('click', e => busy(e.currentTarget, async () => {
    $('#benchResult').innerHTML = '<p class="muted" style="margin-top:12px">Running…</p>';
    const r = await api('/streetlights/benchmark', 'POST', { count: Number($('#benchCount').value) });
    const max = Math.max(r.naiveBytes, r.flyweightBytes, 1);
    $('#benchResult').innerHTML = `<div style="margin-top:14px">
      <div class="bar-row"><span>With sharing</span><div class="bar"><i style="width:${100 * r.flyweightBytes / max}%"></i></div><b>${bytes(r.flyweightBytes)}</b></div>
      <div class="bar-row"><span>Own copy per lamp</span><div class="bar"><i class="heavy" style="width:${100 * r.naiveBytes / max}%"></i></div><b>${bytes(r.naiveBytes)}</b></div>
      <div class="alert ok">${num(r.count, 0)} lamps use ${num(r.savedPercent, 0)}% less memory when ${r.sharedTypes} specifications are shared. Build time: ${num(r.flyweightMillis, 1)} ms shared, ${num(r.naiveMillis, 1)} ms copied.</div></div>`;
  }));
};
