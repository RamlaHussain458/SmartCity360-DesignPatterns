'use strict';

routes.complaints = async view => {
  const severities = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
  let chain = [], roles = [], dirty = false, all = [];

  view.innerHTML = pageHead('Citizen complaints', 'Chain of responsibility',
    'Submit a complaint and watch it travel along the chain. The first handler whose authority covers its severity handles it; lower levels pass it up, and the trail records every step. Change the path and the next complaint follows it.') +
    `<div class="grid cols-main">
      <div>
        <section class="panel"><h2>Submit a complaint</h2>
          <form id="complaintForm" style="margin-top:12px">
            <label>Your name<input name="citizenName" required maxlength="80"></label>
            <label>Category<select name="category"><option>Street lighting</option><option>Waste</option><option>Energy</option><option>Noise</option><option>Roads</option><option>Water</option><option>Other</option></select></label>
            <label>Severity<select name="severity"><option value="LOW">Low – minor nuisance</option><option value="MEDIUM">Medium – needs a supervisor</option><option value="HIGH">High – urgent</option><option value="CRITICAL">Critical – danger to people</option></select></label>
            <label>What happened?<textarea name="description" required maxlength="500" rows="4"></textarea></label>
            <button type="submit">Submit complaint</button>
          </form></section>
        <section class="panel"><h2>Escalation path</h2>
          <p class="sub">Order from first to last handler. Turn a level off or remove it to skip it.</p>
          <div id="flow" class="alert info small"></div>${can('MANAGER') ? '' : '<p class="small muted">Only the City Manager can change this path.</p>'}<div id="chainEditor"></div>
          <div class="row" style="margin-top:12px"><select id="addRole" style="width:auto"></select>
            <button id="addRoleBtn" type="button" class="secondary small">Add level</button>
            <button id="saveChain" type="button" style="margin-left:auto">Save path</button></div></section>
      </div>
      <section class="panel"><div class="row spread"><h2>Complaints and their audit trail</h2><span id="count" class="muted small"></span></div>
        <div class="row" style="margin-top:12px"><select id="fSev" aria-label="Filter by severity" style="width:auto"><option value="">Any severity</option>${severities.map(s => `<option value="${s}">${label(s)}</option>`).join('')}</select>
          <select id="fStat" aria-label="Filter by status" style="width:auto"><option value="">Any status</option><option value="RESOLVED">Handled</option><option value="UNRESOLVED">Unresolved</option><option value="OPEN">Open</option></select></div>
        <div id="list" style="margin-top:8px"></div></section>
    </div>`;

  const drawChain = () => {
    const live = chain.filter(h => h.enabled);
    const top = live.length ? severities[Math.max(...live.map(h => severities.indexOf(h.authority)))] : null;
    $('#flow').innerHTML = 'Citizen → ' + (chain.map(h => `${esc(h.label)} (${h.enabled ? 'up to ' + label(h.authority) : 'off'})`).join(' → ') || 'nobody') +
      (dirty ? '<br><b>Unsaved changes.</b> Press “Save path” to apply them.' : '') +
      (top !== 'CRITICAL' ? `<br><b>Warning:</b> complaints above ${top ? label(top) : 'every level'} will be left unresolved.` : '');
    $('#chainEditor').innerHTML = chain.map((h, i) =>
      `<div class="chain-row"><div><b>${esc(h.label)}</b></div>
        <select data-auth="${i}" aria-label="Authority of ${esc(h.label)}">${severities.map(s => `<option value="${s}" ${s === h.authority ? 'selected' : ''}>Up to ${label(s)}</option>`).join('')}</select>
        <label class="inline"><input type="checkbox" data-on="${i}" ${h.enabled ? 'checked' : ''}> On</label>
        <span class="row"><button class="secondary small" data-up="${i}" ${i === 0 ? 'disabled' : ''} aria-label="Move up">↑</button>
        <button class="secondary small" data-down="${i}" ${i === chain.length - 1 ? 'disabled' : ''} aria-label="Move down">↓</button>
        <button class="danger small" data-remove="${i}" aria-label="Remove">×</button></span></div>`).join('');
    const free = roles.filter(r => !chain.some(h => h.role === r.code));
    $('#addRole').innerHTML = free.map(r => `<option value="${esc(r.code)}">${esc(r.label)}</option>`).join('');
    $('#addRole').disabled = $('#addRoleBtn').disabled = free.length === 0;
  };

  const loadChain = async () => {
    const c = await api('/complaints/chain');
    chain = c.handlers.map(h => ({ ...h })); roles = c.availableRoles; dirty = false; drawChain();
  };

  const drawList = () => {
    const sevF = $('#fSev').value, statF = $('#fStat').value;
    const list = all.filter(c => (!sevF || c.severity === sevF) && (!statF || c.status === statF));
    $('#count').textContent = list.length === all.length ? all.length + ' total' : list.length + ' of ' + all.length;
    $('#list').innerHTML = list.length ? list.map((c, i) =>
      `<article class="complaint"><div class="row spread"><b>${esc(c.id)} · ${esc(c.category)}</b>
        <span class="row"><span class="badge b-${c.severity}">${label(c.severity)}</span><span class="badge b-${c.status}">${c.status === 'RESOLVED' ? 'Handled' : label(c.status)}</span></span></div>
        <p style="margin-top:4px">${esc(c.description)}</p><p class="small muted">Reported by ${esc(c.citizenName)} on ${new Date(c.createdAt).toLocaleString()}${c.resolvedBy ? ' · handled by ' + esc(c.resolvedBy) : ''}</p>
        <details ${i === 0 ? 'open' : ''}><summary class="small" style="margin-top:10px;cursor:pointer">Escalation trail (${c.history.length} steps)</summary><ul class="timeline">${c.history.map(s => `<li class="${esc(s.action)}"><b>${esc(s.handler)}</b> ${s.action === 'RESOLVED' ? 'handled' : label(s.action).toLowerCase()} – ${esc(s.note)}</li>`).join('')}</ul></details></article>`).join('')
      : (all.length ? '<p class="muted">No complaints match these filters.</p>' : '<p class="muted">No complaints yet. Submit one to watch it travel along the chain.</p>');
  };
  const loadList = async () => { all = await api('/complaints'); drawList(); };

  await Promise.all([loadChain(), loadList()]);
  $('#fSev').addEventListener('change', drawList);
  $('#fStat').addEventListener('change', drawList);

  $('#complaintForm').addEventListener('submit', async e => {
    e.preventDefault();
    const form = e.target, btn = form.querySelector('button');
    await busy(btn, async () => {
      const f = Object.fromEntries(new FormData(form));
      const c = await api('/complaints', 'POST', f);
      toast(c.status === 'RESOLVED' ? `${c.id} was handled by ${c.resolvedBy}` : `${c.id} could not be resolved: no handler has enough authority`, c.status === 'RESOLVED' ? 'ok' : 'bad');
      form.reset(); await loadList();
    });
  });

  $('#chainEditor').addEventListener('change', e => {
    if (e.target.dataset.auth !== undefined) chain[+e.target.dataset.auth].authority = e.target.value;
    if (e.target.dataset.on !== undefined) chain[+e.target.dataset.on].enabled = e.target.checked;
    dirty = true;
    drawChain();
  });
  $('#chainEditor').addEventListener('click', e => {
    const b = e.target.closest('button');
    if (!b) return;
    const d = b.dataset;
    if (d.up !== undefined) { const i = +d.up; [chain[i - 1], chain[i]] = [chain[i], chain[i - 1]]; }
    else if (d.down !== undefined) { const i = +d.down; [chain[i + 1], chain[i]] = [chain[i], chain[i + 1]]; }
    else if (d.remove !== undefined) chain.splice(+d.remove, 1);
    dirty = true;
    drawChain();
  });
  $('#addRoleBtn').addEventListener('click', () => {
    const r = roles.find(x => x.code === $('#addRole').value);
    if (r) { chain.push({ role: r.code, label: r.label, authority: 'CRITICAL', enabled: true }); dirty = true; drawChain(); }
  });
  $('#saveChain').addEventListener('click', e => busy(e.currentTarget, async () => {
    const saved = await api('/complaints/chain', 'PUT', { handlers: chain.map(h => ({ role: h.role, authority: h.authority, enabled: h.enabled })) });
    chain = saved.handlers.map(h => ({ ...h })); roles = saved.availableRoles; dirty = false; drawChain();
    toast('Escalation path saved. New complaints will follow it.');
  }));
};
