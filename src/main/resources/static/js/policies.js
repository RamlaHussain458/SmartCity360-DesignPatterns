'use strict';

routes.policies = async view => {
  let editing = null, timer = null;
  const presets = {
    'Loud party at night': { zone: 'residential', hour: 23, day: 'Sat', noise_db: 72, parked_minutes: 0, vehicle_type: 'car' },
    'School drop-off': { zone: 'school', hour: 8, day: 'Tue', noise_db: 50, parked_minutes: 12, vehicle_type: 'car' },
    'Delivery van': { zone: 'commercial', hour: 8, day: 'Mon', noise_db: 60, parked_minutes: 30, vehicle_type: 'delivery' },
    'Long shopping stay': { zone: 'commercial', hour: 14, day: 'Sun', noise_db: 55, parked_minutes: 180, vehicle_type: 'car' }
  };
  const presetNotes = {
    'Loud party at night': 'A residential street at 23:00 on a Saturday with 72 dB of noise. This should break the night noise limit.',
    'School drop-off': 'A car parked for 12 minutes at a school at 08:00 on a school day. This should break the school parking rule.',
    'Delivery van': 'A delivery vehicle in a commercial area at 08:00. This should be allowed by the loading-window rule.',
    'Long shopping stay': 'A car parked for 3 hours in a commercial area. This should trigger the 2-hour parking warning.'
  };
  const starter = 'RULE loud_market: IF zone = "market" AND hour >= 22 AND noise_db > 65 THEN VIOLATION "Markets must be quiet after 22:00"';

  view.innerHTML = pageHead('City policies', 'Interpreter pattern',
    'Policies are written in a small rule language. Each rule is parsed into an expression tree and evaluated against the facts of a case. Edit a rule and the change applies immediately.') +
    `<div class="grid cols-main">
      <div>
        <section class="panel"><h2 id="editorTitle">${can('MANAGER') ? 'Write a policy' : 'Try a rule'}</h2>
          <label style="margin-top:12px">Rule text<textarea id="dsl" class="code" rows="5" spellcheck="false">${esc(starter)}</textarea></label>
          <div id="valid"></div>
          ${can('MANAGER') ? '' : '<p class="small muted" style="margin-top:10px">You can try rules here. Only the City Manager can save or change policies.</p>'}
          <div class="row" style="margin-top:10px"><button id="save" type="button">Save as new policy</button>
            <button id="cancel" type="button" class="secondary" hidden>Cancel editing</button></div>
          <details style="margin-top:14px"><summary><b>Rule language</b></summary>
<pre class="box" style="margin-top:8px;white-space:pre-wrap">RULE name: IF condition THEN outcome "message"

Outcome: VIOLATION, WARN or ALLOW
Compare: = != &gt; &gt;= &lt; &lt;=   Combine: AND OR NOT ( )
List:    day IN ("Sat", "Sun")
Values:  numbers, "text", TRUE, FALSE, variable names
Text comparison ignores upper/lower case.</pre></details></section>
        <section class="panel"><h2>Check a case</h2><p class="sub">Enter the facts of a situation and see which policies apply.</p>
          <div class="chips" id="presets">${Object.keys(presets).map(k => `<button type="button" class="secondary small" data-preset="${esc(k)}" aria-pressed="false">${esc(k)}</button>`).join('')}</div>
          <p id="presetNote" class="small muted" style="margin:0 0 12px"></p>
          <label>Facts (JSON)<textarea id="facts" class="code" rows="9" spellcheck="false">${esc(JSON.stringify(presets['Loud party at night'], null, 2))}</textarea></label>
          <button id="evaluate" type="button">Check policies</button><div id="evalResult"></div></section>
      </div>
      <section class="panel"><div class="row spread"><h2>Active policies</h2><span id="pcount" class="muted small"></span></div><div id="list" style="margin-top:6px"></div></section>
    </div>`;

  let policies = [];
  const loadList = async () => {
    policies = await api('/policies');
    $('#pcount').textContent = policies.filter(p => p.enabled).length + ' of ' + policies.length + ' enabled';
    $('#list').innerHTML = policies.map(p => `<article class="policy ${p.enabled ? '' : 'off'}">
      <div class="row spread"><b>${esc(p.name)}</b><span class="badge b-${p.outcome}">${label(p.outcome)}</span></div>
      <p class="small muted">${esc(p.message)}</p>
      <details><summary class="small">Show rule and how it was understood</summary><pre>${esc(p.dsl)}</pre><pre class="box">${esc(p.tree)}</pre></details>
      <div class="row" style="margin-top:8px"><button class="secondary small" data-edit="${esc(p.id)}">Edit</button>
        <button class="secondary small" data-toggle="${esc(p.id)}">${p.enabled ? 'Disable' : 'Enable'}</button>
        <button class="danger small" data-delete="${esc(p.id)}" data-name="${esc(p.name)}">Delete</button></div></article>`).join('') ||
      '<p class="muted">No policies yet. Write one on the left.</p>';
  };
  await loadList();

  const validate = async () => {
    const dsl = $('#dsl').value;
    if (!dsl.trim()) { $('#valid').innerHTML = ''; return; }
    try {
      const r = await api('/policies/validate', 'POST', { dsl });
      if (r.valid) {
        $('#valid').innerHTML = `<div class="alert ok small"><b>Valid.</b> ${esc(r.name)} reports ${label(r.outcome).toLowerCase()} when the condition holds.</div>
          <details><summary class="small">Show syntax tree</summary><pre class="box">${esc(r.tree)}</pre></details>`;
      } else {
        const before = dsl.slice(0, r.position), line = before.split('\n').length - 1;
        const col = before.length - (before.lastIndexOf('\n') + 1);
        $('#valid').innerHTML = `<div class="alert bad small"><b>Not valid.</b> ${esc(r.error)}
          <pre class="box" style="margin-top:6px">${esc(dsl.split('\n')[line])}\n<span class="caret-line">${' '.repeat(col)}^</span></pre></div>`;
      }
    } catch (e) { $('#valid').innerHTML = `<div class="alert bad small">${esc(e.message)}</div>`; }
  };
  $('#dsl').addEventListener('input', () => { clearTimeout(timer); timer = setTimeout(validate, 350); });
  validate();

  const resetEditor = () => {
    editing = null; $('#editorTitle').textContent = can('MANAGER') ? 'Write a policy' : 'Try a rule'; $('#save').textContent = 'Save as new policy';
    $('#cancel').hidden = true; $('#dsl').value = starter; validate();
  };
  $('#cancel').addEventListener('click', resetEditor);

  $('#save').addEventListener('click', e => busy(e.currentTarget, async () => {
    const dsl = $('#dsl').value;
    const p = editing ? await api('/policies/' + editing, 'PUT', { dsl }) : await api('/policies', 'POST', { dsl });
    toast(editing ? `${p.name} updated and live` : `${p.name} created`);
    resetEditor(); await loadList();
  }));

  $('#list').addEventListener('click', async e => {
    const b = e.target.closest('button');
    if (!b) return;
    try {
      if (b.dataset.edit) {
        const p = policies.find(x => x.id === b.dataset.edit);
        editing = p.id; $('#dsl').value = p.dsl; $('#editorTitle').textContent = 'Edit ' + p.name;
        $('#save').textContent = 'Update policy'; $('#cancel').hidden = false; validate();
        $('#dsl').scrollIntoView({ behavior: 'smooth', block: 'center' }); $('#dsl').focus();
      } else if (b.dataset.toggle) { await api(`/policies/${b.dataset.toggle}/toggle`, 'POST'); await loadList(); }
      else if (b.dataset.delete && confirm(`Delete policy ${b.dataset.name}?`)) {
        await api('/policies/' + b.dataset.delete, 'DELETE');
        if (editing === b.dataset.delete) resetEditor();
        await loadList();
      }
    } catch (err) { toast(err.message, 'bad'); }
  });

  const markPreset = name => {
    $$('#presets [data-preset]').forEach(b => {
      const on = b.dataset.preset === name;
      b.classList.toggle('active', on);
      b.setAttribute('aria-pressed', String(on));
    });
    $('#presetNote').textContent = name ? presetNotes[name] : 'Custom facts. Change the values to try other situations.';
  };

  const runCheck = async () => {
    let context;
    try { context = JSON.parse($('#facts').value); } catch { toast('The facts are not valid JSON', 'bad'); return; }
    if (context === null || typeof context !== 'object' || Array.isArray(context)) { toast('Facts must be a JSON object', 'bad'); return; }
    const r = await api('/policies/evaluate', 'POST', { context });
    const statusClass = { MATCHED: 'warn', NOT_MATCHED: '', SKIPPED: '' };
    $('#evalResult').innerHTML = `<div style="margin-top:14px"><div class="chips">
        <span class="badge ${r.violations ? 'bad' : 'ok'}">${r.violations} violation${r.violations === 1 ? '' : 's'}</span>
        <span class="badge ${r.warnings ? 'warn' : 'ok'}">${r.warnings} warning${r.warnings === 1 ? '' : 's'}</span></div>` +
      (r.results.slice().sort((a, b) => (b.status === 'MATCHED') - (a.status === 'MATCHED')).map(x => `<div class="result"><span class="badge ${x.outcome ? 'b-' + x.outcome : statusClass[x.status]}">${x.outcome ? label(x.outcome) : label(x.status)}</span>
        <div><b>${esc(x.name)}</b><div class="small muted">${esc(x.message || x.detail || 'Does not apply to this case')}</div></div></div>`).join('') || '<p class="muted">No enabled policies.</p>') + '</div>';
    $('#evalResult').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  };

  $('#evaluate').addEventListener('click', e => busy(e.currentTarget, runCheck));

  $('#presets').addEventListener('click', e => {
    const b = e.target.closest('[data-preset]');
    if (!b) return;
    $('#facts').value = JSON.stringify(presets[b.dataset.preset], null, 2);
    markPreset(b.dataset.preset);
    runCheck().catch(err => toast(err.message, 'bad'));
  });

  $('#facts').addEventListener('input', () => {
    let match = null;
    try {
      const now = JSON.stringify(JSON.parse($('#facts').value));
      match = Object.keys(presets).find(k => JSON.stringify(presets[k]) === now) || null;
    } catch { /* still typing */ }
    markPreset(match);
  });

  markPreset('Loud party at night');
};
