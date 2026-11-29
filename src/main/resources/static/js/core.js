/* ATELIER · núcleo: utilidades, sesión, cliente de la API y componentes de interfaz. */
(function () {
  'use strict';
  const A = (window.Atelier = { vistas: {}, estado: { perfil: null, taller: null } });

  // ------------------------------------------------------------------ utilidades
  const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre'];
  const MESES_CORTOS = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
  const DIAS = ['domingo', 'lunes', 'martes', 'miércoles', 'jueves', 'viernes', 'sábado'];
  A.DIAS_CORTOS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];

  A.TIPOS = [
    { valor: 'AUTOMOVIL', texto: 'Automóvil' }, { valor: 'CAMIONETA', texto: 'Camioneta' },
    { valor: 'CAMPERO', texto: 'Campero' }, { valor: 'MOTOCICLETA', texto: 'Motocicleta' },
    { valor: 'CAMION', texto: 'Camión' }, { valor: 'BUS', texto: 'Bus' }, { valor: 'OTRO', texto: 'Otro' }
  ];
  A.tipoTexto = (v) => (A.TIPOS.find((t) => t.valor === v) || { texto: v || '—' }).texto;

  /** Escapa texto antes de meterlo en HTML. Todo dato del usuario o de la API pasa por aquí. */
  A.esc = (s) => String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  A.$ = (sel, raiz) => (raiz || document).querySelector(sel);
  A.$$ = (sel, raiz) => Array.from((raiz || document).querySelectorAll(sel));

  A.miles = (n) => {
    const neg = n < 0;
    const s = String(Math.abs(Math.round(n || 0))).replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    return (neg ? '-' : '') + s;
  };
  A.dinero = (n) => '$ ' + A.miles(n);
  /** Etiquetas de gráficos. En modo 'mil' (barras diarias) un millón se escribe "$ 1.020 mil", como en el diseño. */
  A.dineroCorto = (n, modo) => {
    if (modo === 'mil' && n >= 1000) return '$ ' + A.miles(Math.round(n / 1000)) + ' mil';
    if (n >= 1e6) return '$ ' + (n / 1e6).toFixed(2).replace('.', ',') + ' M';
    if (n >= 1000) return '$ ' + Math.round(n / 1000) + ' mil';
    return n > 0 ? '$ ' + n : '–';
  };
  A.placaNormal = (p) => String(p || '').toUpperCase().replace(/[^A-Z0-9]/g, '');
  A.placa = (p) => {
    const s = A.placaNormal(p);
    if (!s) return '—';
    return /^[A-Z]{3}[A-Z0-9]{2,3}$/.test(s) ? s.slice(0, 3) + ' ' + s.slice(3) : s;
  };
  A.numeroFactura = (n) => (n == null ? 'Borrador' : 'CS-' + String(n).padStart(4, '0'));
  A.numeroOVacio = (v) => {
    const t = String(v == null ? '' : v).replace(/[^\d]/g, '');
    return t === '' ? null : Number(t);
  };

  // fechas (siempre como texto AAAA-MM-DD para no depender de la zona horaria del navegador)
  A.parseIso = (iso) => { const [y, m, d] = iso.split('-').map(Number); return { y, m, d }; };
  A.sumarDias = (iso, n) => {
    const { y, m, d } = A.parseIso(iso);
    return new Date(Date.UTC(y, m - 1, d + n)).toISOString().slice(0, 10);
  };
  A.diaSemana = (iso) => { const { y, m, d } = A.parseIso(iso); return new Date(Date.UTC(y, m - 1, d)).getUTCDay(); };
  A.nombreDia = (iso) => DIAS[A.diaSemana(iso)];
  A.nombreMes = (iso) => MESES[A.parseIso(iso).m - 1];
  A.mesCorto = (iso) => MESES_CORTOS[A.parseIso(iso).m - 1];
  A.hoyIso = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Bogota' }).format(new Date());
  A.fechaBogota = (instante) => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Bogota' }).format(new Date(instante));
  A.lunesDe = (iso) => A.sumarDias(iso, -((A.diaSemana(iso) + 6) % 7));
  A.semanaDe = (iso) => { const desde = A.lunesDe(iso); return { desde, hasta: A.sumarDias(desde, 6) }; };
  A.primeroDeMes = (iso) => { const { y, m } = A.parseIso(iso); return new Date(Date.UTC(y, m - 1, 1)).toISOString().slice(0, 10); };
  A.sumarMeses = (iso, n) => { const { y, m } = A.parseIso(iso); return new Date(Date.UTC(y, m - 1 + n, 1)).toISOString().slice(0, 10); };
  /** "2 – 8 de noviembre de 2026" (sep ' – ') o "2 al 8 de noviembre de 2026" (sep ' al '); entre meses usa "al". */
  A.rango = (desde, hasta, sep) => {
    const a = A.parseIso(desde); const b = A.parseIso(hasta);
    if (a.y !== b.y) return `${a.d} de ${MESES[a.m - 1]} de ${a.y} al ${b.d} de ${MESES[b.m - 1]} de ${b.y}`;
    if (a.m === b.m) return `${a.d}${sep}${b.d} de ${MESES[b.m - 1]} de ${b.y}`;
    return `${a.d} de ${MESES[a.m - 1]} al ${b.d} de ${MESES[b.m - 1]} de ${b.y}`;
  };
  A.rangoCorto = (desde, hasta) => {
    const a = A.parseIso(desde); const b = A.parseIso(hasta);
    return `${a.d} ${MESES_CORTOS[a.m - 1]} al ${b.d} ${MESES_CORTOS[b.m - 1]}`;
  };
  A.capitalizar = (t) => (t ? t.charAt(0).toUpperCase() + t.slice(1) : t);

  // ------------------------------------------------------------------ sesión y API
  const CLAVE = 'atelier.token';
  A.session = {
    token() { return localStorage.getItem(CLAVE) || sessionStorage.getItem(CLAVE); },
    guardar(token, recordar) { this.limpiar(); (recordar ? localStorage : sessionStorage).setItem(CLAVE, token); },
    limpiar() {
      localStorage.removeItem(CLAVE); sessionStorage.removeItem(CLAVE);
      A.estado.perfil = null; A.estado.taller = null;
    }
  };
  A.esDueno = () => !!(A.estado.perfil && A.estado.perfil.rol === 'DUENO');

  class ApiError extends Error {
    constructor(status, mensaje, detalles) { super(mensaje); this.status = status; this.detalles = detalles || []; }
  }
  A.ApiError = ApiError;
  A.mensajeDe = (e) => {
    if (e && e.detalles && e.detalles.length) return e.message + ' ' + e.detalles.join(' · ');
    return (e && e.message) || 'Ocurrió un error inesperado.';
  };

  A.api = async function (metodo, ruta, cuerpo, opciones) {
    const op = opciones || {};
    const headers = { Accept: 'application/json' };
    const token = A.session.token();
    if (token && !op.sinToken) headers.Authorization = 'Bearer ' + token;
    if (cuerpo !== undefined) headers['Content-Type'] = 'application/json';
    let resp;
    try {
      resp = await fetch(ruta, { method: metodo, headers, body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined });
    } catch (e) {
      throw new ApiError(0, 'No se pudo conectar con el servidor. Revisa tu conexión.');
    }
    if (resp.status === 204) return null;
    const texto = await resp.text();
    let datos = null;
    if (texto) { try { datos = JSON.parse(texto); } catch (e) { datos = null; } }
    if (!resp.ok) {
      if (resp.status === 401 && !op.sinRedireccion) { A.session.limpiar(); location.hash = '#/login'; }
      throw new ApiError(resp.status, (datos && datos.message) || 'Ocurrió un error (' + resp.status + ').', datos && datos.details);
    }
    return datos;
  };

  /** Pide el PDF con el token y lo abre en otra pestaña (o lo descarga si el navegador bloquea la ventana). */
  A.abrirPdf = async function (id) {
    const ventana = window.open('', '_blank');
    try {
      const resp = await fetch('/api/facturas/' + encodeURIComponent(id) + '/pdf', { headers: { Authorization: 'Bearer ' + A.session.token() } });
      if (!resp.ok) {
        let msg = 'No se pudo generar el PDF.';
        try { msg = (await resp.json()).message || msg; } catch (e) { /* respuesta sin JSON */ }
        throw new ApiError(resp.status, msg);
      }
      const url = URL.createObjectURL(await resp.blob());
      if (ventana) { ventana.location.href = url; } else {
        const a = document.createElement('a'); a.href = url; a.download = 'comprobante.pdf'; a.click();
      }
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (e) {
      if (ventana) ventana.close();
      A.toast(A.mensajeDe(e), 'error');
    }
  };

  // ------------------------------------------------------------------ iconos y piezas visuales
  const P = {
    llave: '<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/>',
    panel: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/>',
    factura: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5M9 13h6M9 17h6"/>',
    auto: '<path d="M5 17h14M3 13l2-6a2 2 0 0 1 1.9-1.4h10.2A2 2 0 0 1 19 7l2 6v4a1 1 0 0 1-1 1h-1.5a1 1 0 0 1-1-1v-1h-11v1a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z"/><circle cx="7.5" cy="14" r="1"/><circle cx="16.5" cy="14" r="1"/>',
    barras: '<path d="M6 20V10M12 20V4M18 20v-7"/>',
    ajustes: '<path d="M4 7h10M18 7h2M4 17h2M10 17h10M14 4v6M8 14v6"/>',
    salir: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>',
    buscar: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
    mas: '<path d="M12 5v14M5 12h14"/>',
    papelera: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3"/>',
    descargar: '<path d="M12 4v11M7 11l5 5 5-5M5 20h14"/>',
    check: '<circle cx="12" cy="12" r="9"/><path d="m8 12 3 3 5-6"/>',
    flecha: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    izq: '<path d="m15 6-6 6 6 6"/>',
    der: '<path d="m9 6 6 6-6 6"/>'
  };
  A.icono = (nombre, tam) => {
    const t = tam || 18;
    return '<svg width="' + t + '" height="' + t + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + P[nombre] + '</svg>';
  };
  A.logo = (tam) => '<span class="logo">' + A.icono('llave', tam || 28) + '<span class="logo-txt">ATELIER</span></span>';

  A.badgeEstado = (f) => {
    if (f.estado === 'ANULADA') return '<span class="badge bad">Anulada</span>';
    if (f.estado === 'ABIERTA') return '<span class="badge muted">Borrador</span>';
    if (f.pagada) return '<span class="badge ok">Pagada</span>';
    return '<button type="button" class="badge warn clicable" data-pagar="' + A.esc(f.id) + '" title="Marcar como pagada">Pendiente</button>';
  };

  A.errorHtml = (e) => '<div class="aviso error" role="alert">' + A.esc(A.mensajeDe(e)) + '</div>';

  /** Tabla de facturas usada en el panel y en el listado completo. */
  A.tablaFacturas = (lista, vacio) => {
    if (!lista.length) return '<p class="vacio">' + A.esc(vacio || 'Aún no hay facturas.') + '</p>';
    const filas = lista.map((f) => '<tr data-id="' + A.esc(f.id) + '" class="clicable">' +
      '<td class="num">' + A.esc(A.numeroFactura(f.numero)) + '</td>' +
      '<td><strong>' + A.esc(A.placa(f.placa)) + '</strong><small>' + A.esc([f.marca, f.modelo].filter(Boolean).join(' ')) + '</small></td>' +
      '<td>' + A.esc(f.clienteNombre || '—') + '</td>' +
      '<td class="serv">' + A.esc(f.servicios || '—') + '</td>' +
      '<td class="der"><strong>' + A.dinero(f.total) + '</strong></td>' +
      '<td>' + A.badgeEstado(f) + '</td></tr>').join('');
    return '<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Factura</th><th>Vehículo</th><th>Cliente</th><th>Servicios</th><th class="der">Total</th><th>Estado</th></tr></thead><tbody>' + filas + '</tbody></table></div>';
  };

  A.abrirFactura = (f) => { if (f.estado === 'ABIERTA') location.hash = '#/nueva/' + f.id; else A.abrirPdf(f.id); };

  /** Conecta clics de la tabla: abrir la factura o marcar como pagada. "lista" devuelve el arreglo actual. */
  A.enlazarTabla = (contenedor, lista, recargar) => {
    contenedor.addEventListener('click', async (e) => {
      const btn = e.target.closest('[data-pagar]');
      if (btn) {
        e.stopPropagation();
        const f = lista().find((x) => x.id === btn.dataset.pagar);
        if (!f) return;
        const ok = await A.confirmar('¿Marcar ' + A.numeroFactura(f.numero) + ' como pagada?', { aceptar: 'Marcar pagada' });
        if (!ok) return;
        try {
          await A.api('PUT', '/api/facturas/' + encodeURIComponent(f.id) + '/pago', { pagada: true });
          A.toast('Factura marcada como pagada.', 'ok');
          recargar();
        } catch (err) { A.toast(A.mensajeDe(err), 'error'); }
        return;
      }
      const fila = e.target.closest('tr[data-id]');
      if (!fila) return;
      const f = lista().find((x) => x.id === fila.dataset.id);
      if (f) A.abrirFactura(f);
    });
  };

  /** Barras verticales. items: [{etiqueta, valor, resaltar}] */
  A.graficoBarras = (items, modo) => {
    const max = Math.max.apply(null, items.map((i) => i.valor).concat([1]));
    return '<div class="bars">' + items.map((i) => {
      const h = i.valor > 0 ? Math.max(14, Math.round((i.valor / max) * 150)) : 6;
      return '<div class="bar-col"><span class="bar-val' + (i.valor > 0 ? '' : ' cero') + '">' + A.esc(A.dineroCorto(i.valor, modo)) + '</span>' +
        '<div class="bar' + (i.valor > 0 ? '' : ' zero') + '" style="height:' + h + 'px"></div>' +
        '<span class="bar-lbl' + (i.resaltar ? ' on' : '') + '">' + A.esc(i.etiqueta) + '</span></div>';
    }).join('') + '</div>';
  };

  // ------------------------------------------------------------------ avisos y ventanas
  A.toast = (mensaje, tipo) => {
    let c = A.$('#toasts');
    if (!c) { c = document.createElement('div'); c.id = 'toasts'; document.body.appendChild(c); }
    const t = document.createElement('div');
    t.className = 'toast ' + (tipo || 'info');
    t.textContent = mensaje;
    c.appendChild(t);
    setTimeout(() => t.remove(), 4500);
  };

  /** Ventana modal genérica. "cuerpo" puede ser un elemento o texto HTML. */
  A.modal = (cfg) => {
    const overlay = document.createElement('div');
    overlay.className = 'overlay';
    overlay.innerHTML = '<div class="modal ' + (cfg.clase || '') + '" role="dialog" aria-modal="true"><h2></h2><p class="modal-desc" hidden></p><div class="modal-cuerpo"></div><div class="modal-acciones" hidden></div></div>';
    A.$('h2', overlay).textContent = cfg.titulo || '';
    if (cfg.descripcion) { const p = A.$('.modal-desc', overlay); p.textContent = cfg.descripcion; p.hidden = false; }
    const cuerpo = A.$('.modal-cuerpo', overlay);
    if (cfg.cuerpo instanceof Node) cuerpo.appendChild(cfg.cuerpo); else if (cfg.cuerpo) cuerpo.innerHTML = cfg.cuerpo;
    let cerrado = false;
    const api = {
      el: overlay,
      cerrar() {
        if (cerrado) return;
        cerrado = true;
        document.removeEventListener('keydown', alTeclear);
        overlay.remove();
        if (cfg.alCerrar) cfg.alCerrar();
      }
    };
    function alTeclear(e) { if (e.key === 'Escape') api.cerrar(); }
    document.addEventListener('keydown', alTeclear);
    overlay.addEventListener('mousedown', (e) => { if (e.target === overlay) api.cerrar(); });
    if (cfg.acciones && cfg.acciones.length) {
      const pie = A.$('.modal-acciones', overlay);
      pie.hidden = false;
      cfg.acciones.forEach((a) => {
        const b = document.createElement('button');
        b.type = 'button'; b.className = 'btn ' + (a.clase || ''); b.textContent = a.texto;
        b.addEventListener('click', () => a.onClick(api));
        pie.appendChild(b);
      });
    }
    document.body.appendChild(overlay);
    const primero = A.$('input,select,textarea,button', overlay);
    if (primero) primero.focus();
    return api;
  };

  A.confirmar = (texto, op) => new Promise((resolve) => {
    const o = op || {};
    let decidido = false;
    A.modal({
      titulo: o.titulo || 'Confirmar', descripcion: texto,
      acciones: [
        { texto: 'Cancelar', onClick: (m) => m.cerrar() },
        { texto: o.aceptar || 'Confirmar', clase: 'primary', onClick: (m) => { decidido = true; resolve(true); m.cerrar(); } }
      ],
      alCerrar: () => { if (!decidido) resolve(false); }
    });
  });

  A.aviso = (titulo, texto) => A.modal({ titulo, descripcion: texto, acciones: [{ texto: 'Entendido', clase: 'primary', onClick: (m) => m.cerrar() }] });

  function campoHtml(c) {
    const id = 'f-' + c.nombre;
    const req = c.requerido ? ' <span class="req">*</span>' : '';
    const attrs = 'id="' + id + '" name="' + c.nombre + '"' +
      (c.max ? ' maxlength="' + c.max + '"' : '') +
      (c.placeholder ? ' placeholder="' + A.esc(c.placeholder) + '"' : '') +
      (c.autocomplete ? ' autocomplete="' + c.autocomplete + '"' : '');
    let control;
    if (c.tipo === 'checkbox') {
      return '<label class="check full"><input type="checkbox" ' + attrs + (c.valor ? ' checked' : '') + '> <span>' + A.esc(c.etiqueta) + '</span></label>';
    } else if (c.tipo === 'select') {
      control = '<select ' + attrs + '>' + c.opciones.map((o) => '<option value="' + A.esc(o.valor) + '"' + (String(o.valor) === String(c.valor == null ? '' : c.valor) ? ' selected' : '') + '>' + A.esc(o.texto) + '</option>').join('') + '</select>';
    } else if (c.tipo === 'textarea') {
      control = '<textarea ' + attrs + ' rows="3">' + A.esc(c.valor == null ? '' : c.valor) + '</textarea>';
    } else {
      control = '<input type="' + (c.tipo || 'text') + '" ' + attrs + ' value="' + A.esc(c.valor == null ? '' : c.valor) + '">';
    }
    return '<div class="field' + (c.ancho === 'completo' ? ' full' : '') + '"><label for="' + id + '">' + A.esc(c.etiqueta) + req + '</label>' + control + (c.ayuda ? '<small>' + A.esc(c.ayuda) + '</small>' : '') + '</div>';
  }

  function leerCampos(form, campos) {
    const v = {};
    campos.forEach((c) => {
      const el = form.elements[c.nombre];
      if (c.tipo === 'checkbox') v[c.nombre] = el.checked;
      else if (c.tipo === 'number') v[c.nombre] = el.value.trim() === '' ? null : Number(el.value);
      else v[c.nombre] = el.value.trim();
    });
    return v;
  }

  const vacio = (x) => x === '' || x === null || x === false || (typeof x === 'number' && Number.isNaN(x));

  /** Formulario en ventana. onSubmit(valores) puede lanzar un error de la API: se muestra dentro de la ventana. */
  A.formModal = (cfg) => new Promise((resolve) => {
    const form = document.createElement('form');
    form.noValidate = true;
    form.innerHTML = '<div class="grid-form">' + cfg.campos.map(campoHtml).join('') + '</div>' +
      '<p class="form-error" role="alert" hidden></p>' +
      '<div class="modal-acciones"><button type="button" class="btn" data-cancel>Cancelar</button>' +
      '<button type="submit" class="btn primary">' + A.esc(cfg.enviar || 'Guardar') + '</button></div>';
    const m = A.modal({ titulo: cfg.titulo, descripcion: cfg.descripcion, cuerpo: form, alCerrar: () => resolve(false) });
    const errorEl = A.$('.form-error', form);
    const mostrar = (t) => { errorEl.textContent = t; errorEl.hidden = false; };
    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      errorEl.hidden = true;
      const valores = leerCampos(form, cfg.campos);
      const faltante = cfg.campos.find((c) => c.requerido && vacio(valores[c.nombre]));
      if (faltante) { mostrar(faltante.etiqueta + ' es obligatorio.'); return; }
      const btn = A.$('button[type=submit]', form);
      btn.disabled = true;
      try {
        await cfg.onSubmit(valores);
        resolve(true);
        m.cerrar();
      } catch (err) {
        mostrar(A.mensajeDe(err));
        btn.disabled = false;
      }
    });
    A.$('[data-cancel]', form).addEventListener('click', () => m.cerrar());
  });
})();
