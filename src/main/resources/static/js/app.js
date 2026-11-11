'use strict';

/* ---------- shared helpers ---------- */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const num = (n, d = 1) => Number(n).toLocaleString(undefined, { maximumFractionDigits: d });
const bytes = n => n >= 1048576 ? num(n / 1048576, 2) + ' MB' : n >= 1024 ? num(n / 1024, 1) + ' KB' : num(n, 0) + ' B';
const label = s => s ? s.charAt(0) + s.slice(1).toLowerCase().replace(/_/g, ' ') : '';
const routes = {};

const cookie = name => (document.cookie.split('; ').find(c => c.startsWith(name + '=')) || '').slice(name.length + 1);

async function api(path, method = 'GET', body) {
  const headers = body !== undefined ? { 'Content-Type': 'application/json' } : {};
  if (method !== 'GET') { const t = cookie('XSRF-TOKEN'); if (t) headers['X-XSRF-TOKEN'] = decodeURIComponent(t); }
  const res = await fetch('/api' + path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  });
  if (res.status === 401) { location.href = '/login.html'; throw new Error('Please sign in again'); }
  if (res.status === 403) {
    const err = new Error('You are not allowed to do this. If you think you should be, reload the page or sign in again.');
    err.status = 403; throw err;
  }
  const text = await res.text();
  let data = null;
  if (text) { try { data = JSON.parse(text); } catch { data = text; } }
  if (!res.ok) {
    const detail = data && data.details && data.details.length ? data.details.join('; ') : (data && data.message) || res.statusText;
    throw new Error(detail);
  }
  return data;
}

function toast(message, kind = 'ok') {
  const el = document.createElement('div');
  el.className = 'toast ' + (kind === 'bad' ? 'bad' : '');
  el.textContent = message;
  $('#toasts').appendChild(el);
  setTimeout(() => el.remove(), 4500);
}

const modal = {
  open(title, html) {
    $('#modalTitle').textContent = title;
    $('#modalBody').innerHTML = html;
    $('#modal').showModal();
    return $('#modalBody');
  },
  close() { $('#modal').close(); }
};
document.addEventListener('click', e => { if (e.target.closest('[data-close]')) modal.close(); });
$('#modal').addEventListener('click', e => { if (e.target.id === 'modal') modal.close(); });

/** Disables a button while an async action runs and reports failures as a toast. */
async function busy(button, action) {
  button.disabled = true;
  try { return await action(); }
  catch (e) { toast(e.message, 'bad'); }
  finally { button.disabled = false; }
}

const pageHead = (title, tag, text) =>
  `<header class="page-head"><div><h1>${esc(title)}</h1><p>${esc(text)}</p></div><span class="pattern-tag">${esc(tag)}</span></header>`;
const tile = (value, text, cls = '') => `<div class="tile ${cls}"><div class="v">${value}</div><div class="l">${esc(text)}</div></div>`;

/* ---------- router ---------- */
async function navigate() {
  const name = (location.hash.replace('#/', '') || 'dashboard');
  const route = routes[name] || routes.dashboard;
  $$('.rail nav a').forEach(a => a.classList.toggle('active', a.dataset.route === (routes[name] ? name : 'dashboard')));
  const view = $('#view');
  view.innerHTML = '<p class="muted">Loading…</p>';
  try {
    await route(view);
  } catch (e) {
    view.innerHTML = e.status === 403
      ? '<div class="alert info"><b>You do not have access to this page.</b><br>Ask a City Manager if you need it.</div>'
      : `<div class="alert bad"><b>Could not load this page.</b><br>${esc(e.message)}<br>Check that the server is running, then reload.</div>`;
  }
  window.scrollTo(0, 0);
}
window.addEventListener('hashchange', navigate);

/* ---------- signed-in user and role-based buttons ---------- */
const RANK = { STAFF: 1, SUPERVISOR: 2, MANAGER: 3 };
const ROLE_NAME = { STAFF: 'Local Staff', SUPERVISOR: 'Supervisor', MANAGER: 'City Manager' };
let user = { username: '', role: 'STAFF' };
const can = min => RANK[user.role] >= RANK[min];

/* The server enforces these rules; this only hides controls the role cannot use. */
const GATES = {
  streams: [['#addMeter, [data-meter-edit]', 'SUPERVISOR']],
  zones: [['[data-act="shutdown"], [data-act="restore"]', 'SUPERVISOR'], ['[data-act="add"], [data-act="delete"]', 'MANAGER']],
  lights: [['#allOn, #allOff', 'SUPERVISOR'], ['#gen, #genCount, #genModel', 'MANAGER']],
  policies: [['#save, [data-edit], [data-toggle], [data-delete]', 'MANAGER']],
  complaints: [['#saveChain, #addRoleBtn, #addRole, [data-up], [data-down], [data-remove], [data-auth], [data-on]', 'MANAGER']]
};
function applyRoles() {
  const route = location.hash.replace('#/', '') || 'dashboard';
  (GATES[route] || []).forEach(([selector, min]) => {
    if (can(min)) return;
    $$(selector, $('#view')).forEach(el => {
      if (el.matches('button')) el.hidden = true; else el.disabled = true;
      const host = el.closest('label.inline');
      if (host && /^gen/.test(el.id)) host.hidden = true;
    });
  });
}
new MutationObserver(applyRoles).observe($('#view'), { childList: true, subtree: true });

async function init() {
  try {
    user = await api('/auth/me');
  } catch { return; }
  $('#who').innerHTML = `<b>${esc(user.fullName || user.username)}</b><small>${esc(ROLE_NAME[user.role] || user.role)}</small>
    <div class="who-actions"><button type="button" id="changePw">Change password</button>
    <button type="button" id="logout">Sign out</button></div>`;
  if (can('MANAGER')) { $('#navUsers').hidden = false; $('#navAudit').hidden = false; }
  $('#changePw').addEventListener('click', () => {
    const body = modal.open('Change your password', `<form id="pwForm">
      <label>Current password<input name="current" type="password" autocomplete="current-password" required></label>
      <label>New password<input name="next" type="password" minlength="8" maxlength="72" autocomplete="new-password" required></label>
      <label>Repeat new password<input name="again" type="password" minlength="8" maxlength="72" autocomplete="new-password" required></label>
      <div class="row" style="margin-top:14px"><button type="submit">Change password</button>
      <button type="button" class="secondary" data-close>Cancel</button></div></form>`);
    $('#pwForm', body).addEventListener('submit', e => {
      e.preventDefault();
      const f = new FormData(e.target);
      if (f.get('next') !== f.get('again')) { toast('The two new passwords do not match.', 'bad'); return; }
      busy($('button[type=submit]', body), async () => {
        await api('/auth/password', 'POST', { currentPassword: f.get('current'), newPassword: f.get('next') });
        modal.close(); toast('Password changed.');
      });
    });
  });
  $('#logout').addEventListener('click', async () => {
    const t = cookie('XSRF-TOKEN');
    await fetch('/logout', { method: 'POST', headers: t ? { 'X-XSRF-TOKEN': decodeURIComponent(t) } : {} });
    location.href = '/login.html';
  });
  navigate();
}
window.addEventListener('DOMContentLoaded', init);

/* ---------- overview ---------- */
routes.dashboard = async view => {
  const d = await api('/dashboard');
  const z = d.zones, c = d.complaints, l = d.streetLights;
  const saved = l.estimatedBytesWithout > 0 ? 100 * (1 - l.estimatedBytesWithFlyweight / l.estimatedBytesWithout) : 0;
  const modules = [
    ['streams', 'Energy meters', 'Decorator', 'Meter data needs encryption, signing and compression, in any combination, without touching the meter code.', 'Each security layer wraps the stream and shares its interface, so layers stack in any order.'],
    ['zones', 'City zones', 'Composite', 'Shut down or report usage for a whole city, a district, a street or a single building with the same command.', 'Zones and buildings share one interface; a zone forwards each command to its children.'],
    ['complaints', 'Complaints', 'Chain of responsibility', 'Complaints escalate from local staff to supervisors to the city manager based on severity.', 'Handlers are linked in a chain that can be reordered at runtime; each one resolves or passes on.'],
    ['lights', 'Street lights', 'Flyweight', 'Thousands of identical lamps must not each carry their own copy of the same settings.', 'Shared specifications live in a few cached objects; each lamp stores only its own location and state.'],
    ['policies', 'City policies', 'Interpreter', 'Noise and parking rules are written in a small language and must be editable without redeploying.', 'Rule text is parsed into an expression tree that is evaluated against the facts of each case.']
  ];
  view.innerHTML = pageHead('City overview', 'SmartCity360', 'Live figures from every module. Open a module to work with it and see its design pattern in action.') +
    `<div class="tiles">
      ${tile(num(z.usageKwh, 0) + ' kWh', 'Current electricity draw')}
      ${tile(z.buildings, 'Buildings on ' + z.districts + ' districts, ' + z.streets + ' streets')}
      ${tile(d.meters.total, 'Energy meters, ' + d.meters.online + ' online')}
      ${tile(c.resolved + ' / ' + c.total, 'Complaints handled', c.unresolved ? 'warn' : 'ok')}
      ${tile(num(l.totalLights, 0), 'Street lights, sharing ' + l.sharedTypes + ' specifications')}
      ${tile(num(saved, 0) + '%', 'Lamp memory saved by sharing')}
      ${tile(d.policies.total, 'Active city policies')}
    </div>
    <div class="grid cols-2" id="charts"></div>
    <div class="grid cols-2">` + modules.map(m =>
      `<section class="panel"><div class="row spread"><h2>${esc(m[1])}</h2><span class="pattern-tag">${esc(m[2])}</span></div>
        <p class="sub" style="margin-top:10px">${esc(m[3])}</p>
        <p style="margin-top:4px"><a href="#/${m[0]}"><button class="secondary small" type="button">Open ${esc(m[1].toLowerCase())}</button></a></p></section>`).join('') + '</div>';
  drawOverviewCharts();
};


/* ---------- overview charts (plain CSS bars, drawn from live data) ---------- */
function barChart(rows) {
  const max = Math.max(1, ...rows.map(r => r.value));
  return rows.map(r => `<div class="bar-row"><span>${esc(r.label)}</span>
    <div class="bar" role="img" aria-label="${esc(r.label)}: ${esc(r.text)}"><i class="${r.cls || ''}" style="width:${Math.max(2, 100 * r.value / max)}%"></i></div>
    <span class="muted small">${esc(r.text)}</span></div>`).join('') || '<p class="muted small">No data yet.</p>';
}
const chartPanel = (title, sub, body) => `<section class="panel"><h2 class="chart-title" style="margin-bottom:4px">${esc(title)}</h2><p class="sub">${esc(sub)}</p>${body}</section>`;

async function drawOverviewCharts() {
  const box = $('#charts');
  if (!box) return;
  try {
    const [list, tree, types, stats] = await Promise.all([api('/complaints'), api('/zones/tree'), api('/streetlights/types'), api('/streetlights/stats')]);
    const sev = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
    box.innerHTML =
      chartPanel('Energy use by district', 'Current draw in kWh, summed from the buildings in each district.',
        barChart((tree.children || []).map(d => ({ label: d.name, value: d.usageKwh, text: num(d.usageKwh, 0) + ' kWh' })))) +
      chartPanel('Complaints by severity', 'The latest ' + list.length + ' complaints.',
        barChart(sev.map(x => { const n = list.filter(c => c.severity === x).length; return { label: label(x), value: n, text: String(n), cls: 'sev-' + x }; }))) +
      chartPanel('Lamps per shared specification', 'Each specification exists once, however many lamps use it.',
        barChart(types.map(t => ({ label: t.model, value: t.lightsUsingIt, text: num(t.lightsUsingIt, 0) + ' lamps', cls: 'alt' })))) +
      chartPanel('Lamp memory with and without sharing', 'Estimated heap for the lamps currently stored.',
        barChart([{ label: 'With Flyweight', value: stats.estimatedBytesWithFlyweight, text: bytes(stats.estimatedBytesWithFlyweight) },
                  { label: 'Without sharing', value: stats.estimatedBytesWithout, text: bytes(stats.estimatedBytesWithout), cls: 'heavy' }]));
  } catch (e) {
    box.innerHTML = `<div class="alert bad">Charts could not load: ${esc(e.message)}</div>`;
  }
}
