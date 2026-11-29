/* ATELIER · configuración (taller, equipo y cuenta). Estas pantallas no están en el diseño de Figma. */
(function () {
  'use strict';
  const A = window.Atelier;

  // ------------------------------------------------------------------ configuración
  function tabTaller(cont) {
    const t = A.estado.taller;
    cont.innerHTML = '<div class="card" style="max-width:640px"><h2>Datos del taller</h2><p class="card-sub">Aparecen en el encabezado de los comprobantes en PDF.</p>' +
      '<form id="form-taller" novalidate class="grid-form" style="margin-top:16px">' +
        '<div class="field full"><label for="t-nombre">Nombre del taller <span class="req">*</span></label><input id="t-nombre" maxlength="120" value="' + A.esc(t.nombre) + '"></div>' +
        '<div class="field"><label for="t-nit">NIT</label><input id="t-nit" maxlength="30" value="' + A.esc(t.nit || '') + '"></div>' +
        '<div class="field"><label for="t-tel">Teléfono</label><input id="t-tel" maxlength="30" value="' + A.esc(t.telefono || '') + '"></div>' +
        '<div class="field full"><label for="t-dir">Dirección</label><input id="t-dir" maxlength="160" value="' + A.esc(t.direccion || '') + '"></div>' +
        '<p class="form-error full" id="t-error" hidden></p>' +
        '<div class="full"><button class="btn primary" type="submit">Guardar cambios</button></div></form></div>';
    A.$('#form-taller', cont).addEventListener('submit', async (e) => {
      e.preventDefault();
      const err = A.$('#t-error', cont); err.hidden = true;
      const nombre = A.$('#t-nombre', cont).value.trim();
      if (!nombre) { err.textContent = 'El nombre del taller es obligatorio.'; err.hidden = false; return; }
      try {
        A.estado.taller = await A.api('PUT', '/api/taller', { nombre, nit: A.$('#t-nit', cont).value.trim() || null, telefono: A.$('#t-tel', cont).value.trim() || null, direccion: A.$('#t-dir', cont).value.trim() || null });
        A.toast('Datos del taller guardados.', 'ok');
        const nombreLat = A.$('.usuario strong'); if (nombreLat) nombreLat.textContent = A.estado.taller.nombre;
      } catch (ex) { err.textContent = A.mensajeDe(ex); err.hidden = false; }
    });
  }

  async function tabEquipo(cont) {
    cont.innerHTML = '<div class="card"><div class="card-head"><div><h2>Equipo del taller</h2><p class="card-sub">Los mecánicos pueden facturar; no ven costos ni resúmenes.</p></div><button class="btn primary" id="nuevo-mec">' + A.icono('mas', 16) + ' Nuevo mecánico</button></div><div id="tabla-eq"></div></div>';
    const tabla = A.$('#tabla-eq', cont);
    let lista = [];
    async function cargar() {
      try { lista = await A.api('GET', '/api/usuarios'); } catch (e) { tabla.innerHTML = A.errorHtml(e); return; }
      tabla.innerHTML = '<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Nombre</th><th>Correo o usuario</th><th>Rol</th><th>Estado</th><th></th></tr></thead><tbody>' +
        lista.map((u) => {
          const yo = u.id === A.estado.perfil.id;
          return '<tr><td>' + A.esc(u.nombreCompleto) + '</td><td>' + A.esc(u.usuario) + '</td><td>' + (u.rol === 'DUENO' ? 'Dueño' : 'Mecánico') + '</td><td>' + (u.activo ? '<span class="badge ok">Activo</span>' : '<span class="badge muted">Desactivado</span>') + '</td><td class="acciones">' +
            (u.rol === 'MECANICO' ? '<button class="btn sm" data-reset="' + A.esc(u.id) + '">Restablecer contraseña</button>' : '') +
            (!yo ? '<button class="btn sm" data-toggle="' + A.esc(u.id) + '">' + (u.activo ? 'Desactivar' : 'Activar') + '</button>' : '') + '</td></tr>';
        }).join('') + '</tbody></table></div>';
    }
    A.$('#nuevo-mec', cont).addEventListener('click', async () => {
      if (await A.formModal({
        titulo: 'Nuevo mecánico', descripcion: 'Compártele su usuario y su contraseña; podrá cambiarla desde Configuración → Mi cuenta.',
        campos: [
          { nombre: 'nombreCompleto', etiqueta: 'Nombre completo', requerido: true, max: 120, ancho: 'completo' },
          { nombre: 'usuario', etiqueta: 'Correo o usuario', requerido: true, max: 100, ancho: 'completo', autocomplete: 'off' },
          { nombre: 'contrasena', etiqueta: 'Contraseña inicial', tipo: 'password', requerido: true, max: 72, ancho: 'completo', ayuda: 'Mínimo 8 caracteres.', autocomplete: 'new-password' }
        ],
        onSubmit: (v) => A.api('POST', '/api/usuarios', { nombreCompleto: v.nombreCompleto, usuario: v.usuario, contrasena: v.contrasena })
      })) { A.toast('Mecánico creado.', 'ok'); cargar(); }
    });
    tabla.addEventListener('click', async (e) => {
      const rs = e.target.closest('[data-reset]'); const tg = e.target.closest('[data-toggle]');
      if (rs) {
        const u = lista.find((x) => x.id === rs.dataset.reset);
        if (u && await A.formModal({
          titulo: 'Restablecer contraseña', descripcion: 'Define una contraseña nueva para ' + u.nombreCompleto + '. Esto también desbloquea su cuenta.',
          campos: [{ nombre: 'contrasenaNueva', etiqueta: 'Contraseña nueva', tipo: 'password', requerido: true, max: 72, ancho: 'completo', ayuda: 'Mínimo 8 caracteres.', autocomplete: 'new-password' }],
          onSubmit: (v) => A.api('PUT', '/api/usuarios/' + encodeURIComponent(u.id) + '/contrasena', { contrasenaNueva: v.contrasenaNueva })
        })) A.toast('Contraseña restablecida.', 'ok');
      } else if (tg) {
        const u = lista.find((x) => x.id === tg.dataset.toggle);
        if (!u) return;
        try { await A.api('PATCH', '/api/usuarios/' + encodeURIComponent(u.id) + '/activo', { activo: !u.activo }); cargar(); } catch (ex) { A.toast(A.mensajeDe(ex), 'error'); }
      }
    });
    cargar();
  }

  function tabCuenta(cont) {
    const p = A.estado.perfil;
    cont.innerHTML = '<div class="card" style="max-width:520px"><h2>Mi cuenta</h2><p class="card-sub">' + A.esc(p.nombreCompleto) + ' · ' + A.esc(p.usuario) + ' · ' + (p.rol === 'DUENO' ? 'Dueño' : 'Mecánico') + '</p><div style="margin-top:16px"><button class="btn" id="cambiar">Cambiar mi contraseña</button></div></div>';
    A.$('#cambiar', cont).addEventListener('click', async () => {
      if (await A.formModal({
        titulo: 'Cambiar contraseña',
        campos: [
          { nombre: 'contrasenaActual', etiqueta: 'Contraseña actual', tipo: 'password', requerido: true, ancho: 'completo', autocomplete: 'current-password' },
          { nombre: 'contrasenaNueva', etiqueta: 'Contraseña nueva', tipo: 'password', requerido: true, max: 72, ancho: 'completo', ayuda: 'Mínimo 8 caracteres.', autocomplete: 'new-password' }
        ],
        onSubmit: (v) => A.api('PUT', '/api/auth/cambiar-contrasena', { contrasenaActual: v.contrasenaActual, contrasenaNueva: v.contrasenaNueva })
      })) A.toast('Contraseña actualizada.', 'ok');
    });
  }

  A.vistas.configuracion = function (main, ctx) {
    const dueno = A.esDueno();
    const tabs = dueno
      ? [['taller', 'Taller'], ['equipo', 'Equipo'], ['cuenta', 'Mi cuenta']]
      : [['cuenta', 'Mi cuenta']];
    const pedida = ctx && ctx.query && ctx.query.get('tab');
    let activa = tabs.some((t) => t[0] === pedida) ? pedida : tabs[0][0];
    main.innerHTML = '<header class="vista-head"><div><p class="eyebrow">Administración</p><h1>Configuración</h1></div></header><div class="tabs" id="tabs"></div><div id="contenido"></div>';
    const barra = A.$('#tabs', main); const cont = A.$('#contenido', main);
    function pintar() {
      barra.innerHTML = tabs.map((t) => '<button data-tab="' + t[0] + '" class="' + (t[0] === activa ? 'on' : '') + '">' + t[1] + '</button>').join('');
      ({ taller: tabTaller, equipo: tabEquipo, cuenta: tabCuenta })[activa](cont);
    }
    barra.addEventListener('click', (e) => { const b = e.target.closest('[data-tab]'); if (b) { activa = b.dataset.tab; pintar(); } });
    pintar();
  };
})();
