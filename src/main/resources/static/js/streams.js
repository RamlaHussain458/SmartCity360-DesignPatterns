'use strict';

routes.streams = async view => {
  const info = await api('/streams/layers');
  const desc = Object.fromEntries(info.map(l => [l.name, l.description]));
  let layers = info.map(l => ({ name: l.name, on: true }));
  let meters = [];
  let selected = null; // id of the meter whose history is shown and who "sends" the reading
  const when = iso => new Date(iso).toLocaleString();
  const statusBadge = s => `<span class="badge ${s === 'ONLINE' ? 'ok' : 'bad'}">${label(s)}</span>`;
  const sampleFor = m => {
    const readings = Array.from({ length: 24 }, (_, h) => ({ hour: h, kwh: +(1.2 + Math.sin(h / 4) * 0.4).toFixed(2) }));
    return JSON.stringify({ meterId: m ? m.code : 'M-0000', district: m ? m.location.split(',')[0] : 'Central', unit: 'kWh', readings });
  };

  view.innerHTML = pageHead('Energy meters and streams', 'Decorator pattern',
    'Meters send readings to the city platform. Choose which security layers wrap a reading and in what order. Layers can be added, removed or reordered without changing the meter code, and every reading you send is saved with its outcome.') +
    `<section class="panel">
       <div class="row spread"><h2>Registered meters</h2><button id="addMeter" type="button">Register meter</button></div>
       <p class="sub">Select a meter to send a reading as that meter and see its history. Offline meters cannot send.</p>
       <div style="overflow-x:auto"><table>
         <thead><tr><th>Meter</th><th>Location</th><th>Status</th><th>Latest reading</th><th>Readings</th><th></th></tr></thead>
         <tbody id="meterRows"></tbody></table></div>
     </section>
     <div class="grid cols-2">
      <section class="panel"><h2>Security layers</h2>
        <p class="sub">Layers are applied from top to bottom when a reading is sent, and undone in reverse order on arrival.</p>
        <div class="pipe" id="pipe"></div><div id="layerList"></div></section>
      <section class="panel"><h2>Reading to send</h2>
        <p class="sub">Any text works; this sample is a day of hourly readings in JSON.</p>
        <label>Send as meter<select id="meterSel"></select></label>
        <label>Meter reading<textarea id="payload" class="code" rows="7"></textarea></label>
        <label class="inline"><input type="checkbox" id="tamper"> Simulate an attacker changing the data in transit</label>
        <p style="margin-top:14px"><button id="send" type="button">Send through pipeline</button></p></section>
    </div><div id="result"></div>
    <section class="panel" id="historyPanel"></section>`;

  /* ---------- meters ---------- */
  const drawMeters = () => {
    $('#meterRows').innerHTML = meters.map(m => `<tr class="${m.id === selected ? 'sel' : ''}">
      <td><b>${esc(m.code)}</b></td><td>${esc(m.location)}</td><td>${statusBadge(m.status)}</td>
      <td>${m.lastReadingAt ? `${m.lastTotalKwh != null ? num(m.lastTotalKwh, 1) + ' kWh · ' : ''}${esc(when(m.lastReadingAt))} · ${m.lastVerified ? 'Intact' : 'Rejected'}` : '<span class="muted">No readings yet</span>'}</td>
      <td>${m.readingCount}</td>
      <td class="row"><button class="secondary small" type="button" data-hist="${m.id}">History</button>
        <button class="secondary small" type="button" data-meter-edit="${m.id}">Edit</button></td></tr>`).join('') ||
      '<tr><td colspan="6" class="muted">No meters registered yet.</td></tr>';
    const online = meters.filter(m => m.status === 'ONLINE');
    $('#meterSel').innerHTML = '<option value="">No meter (just try the pipeline)</option>' +
      online.map(m => `<option value="${m.id}" ${m.id === selected ? 'selected' : ''}>${esc(m.code)} · ${esc(m.location)}</option>`).join('');
  };

  const drawHistory = async () => {
    const panel = $('#historyPanel');
    const m = meters.find(x => x.id === selected);
    if (!m) { panel.innerHTML = '<h2>Reading history</h2><p class="sub">Select a meter above to see what it has sent.</p>'; return; }
    const list = await api('/meters/' + m.id + '/readings');
    const chartRows = [...list].reverse().filter(r => r.totalKwh != null)
      .map(r => ({ label: new Date(r.recordedAt).toLocaleTimeString(), value: r.totalKwh, text: num(r.totalKwh, 1) + ' kWh', cls: r.verified ? '' : 'sev-CRITICAL' }));
    panel.innerHTML = `<h2>Reading history: ${esc(m.code)}</h2>
      <p class="sub">${list.length ? `The latest ${list.length} reading${list.length === 1 ? '' : 's'} this meter sent through the pipeline. Red bars were rejected.` : 'This meter has not sent any readings yet.'}</p>
      ${list.length ? `<div class="chart-block">${barChart(chartRows)}</div>
      <div style="overflow-x:auto"><table><thead><tr><th>When</th><th>Day total</th><th>Layers</th><th>Size</th><th>Result</th><th>Sent by</th></tr></thead><tbody>
      ${list.map(r => `<tr><td>${esc(when(r.recordedAt))}</td><td>${r.totalKwh != null ? num(r.totalKwh, 1) + ' kWh' : '–'}</td>
        <td class="small">${esc(r.layers.split(',').map(label).join(' + '))}</td>
        <td class="small">${bytes(r.originalBytes)} → ${bytes(r.transmittedBytes)}</td>
        <td><span class="badge ${r.verified ? 'ok' : 'bad'}" title="${esc(r.note || '')}">${r.verified ? 'Intact' : 'Rejected'}</span></td>
        <td>${esc(r.processedBy)}</td></tr>`).join('')}</tbody></table></div>` :
        '<p class="muted">Nothing to show yet. Choose this meter under “Send as meter” above and press “Send through pipeline”.</p>'}`;
  };

  const loadMeters = async () => { meters = await api('/meters'); drawMeters(); await drawHistory(); };

  const select = id => {
    selected = id;
    const m = meters.find(x => x.id === id);
    $('#payload').value = sampleFor(m);
    drawMeters(); drawHistory();
  };

  const meterForm = m => `<form id="meterForm">
    ${m ? '' : '<label>Meter code<input name="code" required pattern="[A-Za-z0-9-]{3,30}" title="3 to 30 letters, digits or dashes" placeholder="M-5001" autocomplete="off"></label>'}
    <label>Location<input name="location" required maxlength="80" value="${esc(m ? m.location : '')}" placeholder="District, street"></label>
    <label>Status<select name="status"><option value="ONLINE" ${!m || m.status === 'ONLINE' ? 'selected' : ''}>Online</option>
      <option value="OFFLINE" ${m && m.status === 'OFFLINE' ? 'selected' : ''}>Offline</option></select></label>
    <div class="row" style="margin-top:14px"><button type="submit">${m ? 'Save changes' : 'Register meter'}</button>
      <button type="button" class="secondary" data-close>Cancel</button></div></form>`;

  const openMeterForm = m => {
    const body = modal.open(m ? 'Edit ' + m.code : 'Register a meter', meterForm(m));
    $('#meterForm', body).addEventListener('submit', e => {
      e.preventDefault();
      const f = new FormData(e.target);
      busy($('button[type=submit]', body), async () => {
        if (m) await api('/meters/' + m.id, 'PUT', { location: f.get('location'), status: f.get('status') });
        else await api('/meters', 'POST', { code: f.get('code'), location: f.get('location'), status: f.get('status') });
        modal.close(); toast(m ? 'Meter updated.' : 'Meter registered.');
        await loadMeters();
      });
    });
  };

  $('#addMeter').addEventListener('click', () => openMeterForm(null));
  $('#meterRows').addEventListener('click', e => {
    const h = e.target.closest('[data-hist]'), ed = e.target.closest('[data-meter-edit]');
    if (h) select(+h.dataset.hist);
    if (ed) openMeterForm(meters.find(m => m.id === +ed.dataset.meterEdit));
  });
  $('#meterSel').addEventListener('change', e => select(e.target.value ? +e.target.value : null));

  /* ---------- layers (the Decorator demonstration) ---------- */
  const drawLayers = () => {
    const active = layers.filter(l => l.on);
    $('#pipe').innerHTML = ['<div class="pipe-node">Energy meter</div>',
      ...active.map(l => `<div class="pipe-link"></div><div class="pipe-node">${esc(label(l.name))}</div>`),
      '<div class="pipe-link"></div><div class="pipe-node end">Platform</div>'].join('');
    $('#layerList').innerHTML = layers.map((l, i) =>
      `<div class="layer"><input type="checkbox" data-toggle="${i}" ${l.on ? 'checked' : ''} aria-label="Use ${esc(label(l.name))}">
        <div><b>${esc(label(l.name))}</b><small>${esc(desc[l.name])}</small></div>
        <div class="row"><button class="secondary small" data-move="${i}" data-dir="-1" ${i === 0 ? 'disabled' : ''} aria-label="Move up">↑</button>
        <button class="secondary small" data-move="${i}" data-dir="1" ${i === layers.length - 1 ? 'disabled' : ''} aria-label="Move down">↓</button></div></div>`).join('');
  };
  drawLayers();

  $('#layerList').addEventListener('change', e => {
    if (e.target.dataset.toggle !== undefined) { layers[+e.target.dataset.toggle].on = e.target.checked; drawLayers(); }
  });
  $('#layerList').addEventListener('click', e => {
    const b = e.target.closest('[data-move]');
    if (!b) return;
    const i = +b.dataset.move, j = i + +b.dataset.dir;
    [layers[i], layers[j]] = [layers[j], layers[i]];
    drawLayers();
  });

  $('#send').addEventListener('click', e => busy(e.currentTarget, async () => {
    const payload = $('#payload').value;
    if (!payload.trim()) { toast('Enter a reading to send', 'bad'); return; }
    const r = await api('/streams/process', 'POST', {
      payload, layers: layers.filter(l => l.on).map(l => l.name), tamper: $('#tamper').checked,
      meterId: selected
    });
    const ratio = r.originalBytes ? Math.round(100 * r.transmittedBytes / r.originalBytes) : 100;
    $('#result').innerHTML =
      `<section class="panel"><h2>Result</h2><p class="sub">${esc(r.pipeline)}</p>
        <div class="tiles">
          ${tile(bytes(r.originalBytes), 'Original size')}
          ${tile(bytes(r.transmittedBytes), 'Sent over the network (' + ratio + '% of original)')}
          ${r.verified ? tile('Intact', 'Platform received the original reading', 'ok') : tile('Rejected', 'Reading did not arrive intact', 'bad')}
        </div>
        ${r.error ? `<div class="alert ${r.verified ? 'info' : 'bad'}">${esc(r.error)}</div>` : '<div class="alert ok">The platform recovered exactly the reading the meter sent.</div>'}
        ${selected ? '<p class="small muted">This reading was saved to the meter\'s history below.</p>' : ''}
        <div class="grid cols-2">
          <div><h3>Sending</h3><ol class="trace">${r.sendTrace.map(t => `<li>${esc(t)}</li>`).join('')}</ol></div>
          <div><h3>Receiving</h3><ol class="trace">${r.receiveTrace.length ? r.receiveTrace.map(t => `<li>${esc(t)}</li>`).join('') : '<li>Stopped before any layer completed</li>'}</ol></div>
        </div>
        <h3 style="margin-top:16px">What travelled over the network</h3>
        <div class="box">${esc(r.transmitted.length > 700 ? r.transmitted.slice(0, 700) + '…' : r.transmitted)}</div></section>`;
    $('#result').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    await loadMeters();
  }));

  meters = await api('/meters');
  const first = meters.find(m => m.status === 'ONLINE');
  selected = first ? first.id : null;
  $('#payload').value = sampleFor(first);
  drawMeters();
  await drawHistory();
};
