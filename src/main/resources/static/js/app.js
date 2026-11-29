/* ATELIER · enrutador por hash y estructura general (menú lateral). */
(function () {
  'use strict';
  const A = window.Atelier;

  function leerHash() {
    const h = location.hash.replace(/^#/, '') || '/panel';
    const [camino, qs] = h.split('?');
    const partes = camino.split('/').filter(Boolean);
    return { ruta: partes[0] || 'panel', param: partes[1], query: new URLSearchParams(qs || '') };
  }

  function armarEstructura(raiz, rutaActiva) {
    const dueno = A.esDueno();
    const items = [['panel', 'Panel', 'panel'], ['nueva', 'Nueva factura', 'factura']];
    if (dueno) items.push(['resumenes', 'Resúmenes', 'barras']);
    items.push(['configuracion', 'Configuración', 'ajustes']);
    const t = A.estado.taller;
    const p = A.estado.perfil;
    raiz.innerHTML =
      '<div class="app"><aside class="sidebar">' + A.logo(24) +
        items.map((i) => '<a class="nav' + (rutaActiva === i[0] || (i[0] === 'panel' && rutaActiva === 'facturas') ? ' on' : '') + '" href="#/' + i[0] + '">' + A.icono(i[2], 18) + '<span>' + i[1] + '</span></a>').join('') +
        '<div class="espacio"></div>' +
        '<div class="usuario"><span class="avatar">' + A.esc((t.nombre || 'T').charAt(0).toUpperCase()) + '</span><div><strong>' + A.esc(t.nombre) + '</strong><small>' + A.esc(dueno ? 'Cuenta del taller' : p.nombreCompleto) + '</small></div></div>' +
        '<button type="button" class="nav" id="salir">' + A.icono('salir', 18) + '<span>Cerrar sesión</span></button>' +
      '</aside><main class="main" id="vista"></main></div>';
    A.$('#salir', raiz).addEventListener('click', () => { A.session.limpiar(); location.hash = '#/login'; });
    return A.$('#vista', raiz);
  }

  async function cargarPerfil() {
    const [perfil, taller] = await Promise.all([A.api('GET', '/api/auth/me'), A.api('GET', '/api/taller')]);
    A.estado.perfil = perfil;
    A.estado.taller = taller;
  }

  async function render() {
    const { ruta, param, query } = leerHash();
    const raiz = document.getElementById('app');
    const token = A.session.token();
    if (!token && ruta !== 'login') { location.hash = '#/login'; return; }
    if (token && ruta === 'login') { location.hash = '#/panel'; return; }
    if (ruta === 'login') { document.title = 'Iniciar sesión · ATELIER'; A.vistas.login(raiz); return; }

    if (!A.estado.perfil) {
      try { await cargarPerfil(); }
      catch (e) { if (e.status !== 401) A.toast(A.mensajeDe(e), 'error'); A.session.limpiar(); location.hash = '#/login'; return; }
    }
    const vista = A.vistas[ruta];
    if (!vista) { location.hash = '#/panel'; return; }
    document.title = 'ATELIER · ' + A.capitalizar(ruta === 'configuracion' ? 'configuración' : ruta === 'nueva' ? 'nueva factura' : ruta);
    const main = armarEstructura(raiz, ruta);
    window.scrollTo(0, 0);
    vista(main, { param, query });
  }

  window.addEventListener('hashchange', render);
  render();
})();
