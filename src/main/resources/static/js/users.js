'use strict';

/* Account administration (City Manager only; the server enforces this). */
routes.users = async view => {
  let list = [];
  const roleOptions = selected => Object.entries(ROLE_NAME)
    .map(([key, name]) => `<option value="${key}" ${key === selected ? 'selected' : ''}>${name}</option>`).join('');

  view.innerHTML = pageHead('Users', 'Accounts and roles',
    'People who can sign in. Add staff, change a role, reset a password, or deactivate an account when someone leaves. Accounts are never deleted, so the history stays intact.') +
    `<section class="panel">
       <div class="row spread"><h2>Accounts</h2><button id="addUser" type="button">Add user</button></div>
       <div style="overflow-x:auto"><table>
         <thead><tr><th>Name</th><th>Username</th><th>Role</th><th>Status</th><th></th></tr></thead>
         <tbody id="rows"></tbody></table></div>
     </section>`;

  const draw = () => {
    $('#rows').innerHTML = list.map(u => `<tr>
      <td>${esc(u.fullName)}</td><td><code>${esc(u.username)}</code></td>
      <td><span class="badge">${esc(ROLE_NAME[u.role] || u.role)}</span></td>
      <td><span class="badge ${u.enabled ? 'ok' : 'bad'}">${u.enabled ? 'Active' : 'Deactivated'}</span></td>
      <td><button class="secondary small" type="button" data-user="${u.id}">Edit</button></td></tr>`).join('');
  };
  const load = async () => { list = await api('/users'); draw(); };

  const formHtml = u => `<form id="userForm">
    ${u ? '' : '<label>Username<input name="username" required pattern="[a-z0-9._-]{3,30}" title="3 to 30 lower-case letters, digits, dots, dashes or underscores" autocomplete="off"></label>'}
    <label>Full name<input name="fullName" required maxlength="80" value="${esc(u ? u.fullName : '')}"></label>
    <label>Role<select name="role">${roleOptions(u ? u.role : 'STAFF')}</select></label>
    ${u ? `<label class="inline"><input type="checkbox" name="enabled" ${u.enabled ? 'checked' : ''}> Account active</label>` : ''}
    <label>${u ? 'New password (leave blank to keep the current one)' : 'Password'}
      <input name="password" type="password" minlength="8" maxlength="72" autocomplete="new-password" ${u ? '' : 'required'}></label>
    <p class="muted small">Passwords need at least 8 characters.</p>
    <div class="row" style="margin-top:14px"><button type="submit">${u ? 'Save changes' : 'Create account'}</button>
      <button type="button" class="secondary" data-close>Cancel</button></div></form>`;

  const openForm = u => {
    const body = modal.open(u ? 'Edit ' + u.username : 'Add a user', formHtml(u));
    $('#userForm', body).addEventListener('submit', e => {
      e.preventDefault();
      const f = new FormData(e.target);
      busy($('button[type=submit]', body), async () => {
        if (u) {
          await api('/users/' + u.id, 'PUT', {
            fullName: f.get('fullName'), role: f.get('role'), enabled: f.get('enabled') === 'on',
            newPassword: f.get('password') || null
          });
        } else {
          await api('/users', 'POST', {
            username: f.get('username'), fullName: f.get('fullName'), role: f.get('role'), password: f.get('password')
          });
        }
        modal.close();
        toast(u ? 'Account updated.' : 'Account created.');
        await load();
      });
    });
  };

  $('#addUser').addEventListener('click', () => openForm(null));
  $('#rows').addEventListener('click', e => {
    const b = e.target.closest('[data-user]');
    if (b) openForm(list.find(u => String(u.id) === b.dataset.user));
  });
  await load();
};
