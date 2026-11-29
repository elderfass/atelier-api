/* ATELIER · nueva factura por vehículo (diseño 4). Un borrador se guarda en el servidor y se emite con "Emitir factura". */
(function () {
  'use strict';
  const A = window.Atelier;

  A.vistas.nueva = async function (main, ctx) {
    const S = {
      facturaId: null,
      servicios: [],                 // {itemId|null, descripcion, cantidad, precio}
      repuestos: [],                 // {itemId|null, nombre, cantidad, precio, costo}
      extra: { itemId: null, descripcion: '', valor: null },
      representable: true
    };
    const contexto = ctx || {};
    main.innerHTML = '<p class="cargando">Cargando…</p>';

    let borrador = null;
    try {
      if (contexto.param) borrador = await A.api('GET', '/api/facturas/' + encodeURIComponent(contexto.param));
    } catch (e) { main.innerHTML = A.errorHtml(e); return; }
    if (borrador && borrador.estado !== 'ABIERTA') {
      A.toast('Esa factura ya fue emitida. Búscala en Facturas para ver su PDF.', 'info');
      location.hash = '#/facturas';
      return;
    }

    main.innerHTML =
      '<p class="eyebrow">Facturas / Nueva factura</p>' +
      '<header class="vista-head"><h1>Nueva factura por vehículo</h1><span class="badge-borrador"><i></i><span id="estado-borrador">Borrador</span></span></header>' +
      '<div id="aviso-lectura"></div>' +
      '<div class="nueva">' +
        '<fieldset class="sin-marco" id="campos"><div class="col-main">' +
          '<section class="card"><div class="paso"><b>1</b><h2>Vehículo y cliente</h2></div><div class="grid-form">' +
            '<div class="field"><label for="placa">Placa</label><input id="placa" maxlength="10" autocomplete="off" placeholder="ABC 123" style="text-transform:uppercase"></div>' +
            '<div class="field"><label for="marcamodelo">Marca y modelo</label><input id="marcamodelo" maxlength="100" placeholder="Renault Duster"></div>' +
            '<div class="field"><label for="anio">Año</label><input id="anio" inputmode="numeric" maxlength="4" placeholder="2019"></div>' +
            '<div class="field"><label for="km">Kilometraje</label><input id="km" inputmode="numeric" placeholder="84.300 km"></div>' +
            '<div class="field"><label for="cliente">Nombre del cliente</label><input id="cliente" maxlength="120" placeholder="Nombre del cliente"></div>' +
            '<div class="field"><label for="documento">Documento (CC o NIT)</label><input id="documento" maxlength="20" placeholder="Número de documento"></div>' +
            '<div class="field"><label for="telefono">Teléfono</label><input id="telefono" maxlength="30" placeholder="Teléfono de contacto"></div>' +
            '<div class="field"><label for="tipo">Tipo de vehículo</label><select id="tipo">' + A.TIPOS.map((t) => '<option value="' + t.valor + '">' + A.esc(t.texto) + '</option>').join('') + '</select></div>' +
            '<label class="check full" id="fila-autoriza" hidden><input type="checkbox" id="autoriza"> <span>El cliente autoriza el tratamiento de sus datos personales (Ley 1581 de 2012).</span></label>' +
          '</div></section>' +
          '<section class="card"><div class="paso"><b>2</b><h2>Servicios aplicados</h2><button type="button" class="btn sm" id="btn-add-svc" style="margin-left:auto">' + A.icono('mas', 14) + ' Agregar servicio</button></div><div id="lista-servicios"></div></section>' +
          '<section class="card"><div class="paso"><b>3</b><h2>Repuestos</h2><button type="button" class="btn sm" id="btn-add-rep" style="margin-left:auto">' + A.icono('mas', 14) + ' Agregar repuesto</button></div><div id="lista-rep"></div></section>' +
          '<section class="card"><div class="paso"><b>4</b><h2>Procedimientos extra y comentarios</h2></div><div class="extra-grid">' +
            '<div class="field"><label for="extra-desc">Detalle del procedimiento adicional</label><textarea id="extra-desc" maxlength="200" placeholder="Describe el procedimiento adicional"></textarea></div>' +
            '<div class="field"><label for="extra-valor">Valor adicional</label><input id="extra-valor" inputmode="numeric" placeholder="$ 0"><small>Este valor se suma al total de la factura.</small></div>' +
          '</div></section>' +
        '</div></fieldset>' +
        '<aside class="resumen"><h2>Resumen</h2><p class="sub" id="res-vehiculo">Sin vehículo</p>' +
          '<div class="fila"><span>Servicios</span><strong id="res-svc"></strong></div>' +
          '<div class="fila"><span>Repuestos</span><strong id="res-rep"></strong></div>' +
          '<div class="fila"><span>Procedimientos extra</span><strong id="res-ex"></strong></div>' +
          '<div class="total"><span>Total a facturar</span><strong id="res-total"></strong></div>' +
          '<p class="form-error" id="error-factura" role="alert" hidden></p>' +
          '<button type="button" class="btn silver" id="btn-emitir">Emitir factura</button>' +
          '<button type="button" class="btn ghost-dark" id="btn-borrador">Guardar borrador</button>' +
          '<p class="nota">Se genera una sola factura para este vehículo. Valores sin IVA; el servidor recalcula el total al guardar.</p>' +
          '<button type="button" class="enlace" id="btn-descartar" hidden>Descartar este borrador</button>' +
        '</aside>' +
      '</div>';

    const el = (id) => A.$('#' + id, main);

    // ------------------------------------------------------------------ pintado
    function pintarServicios() {
      const cont = el('lista-servicios');
      if (!S.servicios.length) { cont.innerHTML = '<p class="vacio">Aún no agregas servicios.</p>'; return; }
      cont.innerHTML = '<div class="fila-rep cab"><span>Servicio</span><span class="der">Cant.</span><span class="der oculta-m">Valor unit.</span><span class="der">Subtotal</span><span></span></div>' +
        S.servicios.map((x, i) => '<div class="fila-rep"><span>' + A.esc(x.descripcion) + '</span><span class="der">' + x.cantidad + '</span><span class="der oculta-m">' + A.dinero(x.precio) + '</span><strong class="der">' + A.dinero(x.cantidad * x.precio) + '</strong><button type="button" class="icon-btn" data-del="' + i + '" aria-label="Quitar servicio">' + A.icono('papelera', 16) + '</button></div>').join('');
    }

    function pintarRepuestos() {
      const cont = el('lista-rep');
      if (!S.repuestos.length) { cont.innerHTML = '<p class="vacio">Aún no agregas repuestos.</p>'; return; }
      cont.innerHTML = '<div class="fila-rep cab"><span>Repuesto</span><span class="der">Cant.</span><span class="der oculta-m">Valor unit.</span><span class="der">Subtotal</span><span></span></div>' +
        S.repuestos.map((r, i) => '<div class="fila-rep"><span>' + A.esc(r.nombre) + '</span><span class="der">' + r.cantidad + '</span><span class="der oculta-m">' + A.dinero(r.precio) + '</span><strong class="der">' + A.dinero(r.cantidad * r.precio) + '</strong><button type="button" class="icon-btn" data-del="' + i + '" aria-label="Quitar repuesto">' + A.icono('papelera', 16) + '</button></div>').join('');
    }

    function totales() {
      let svc = 0;
      S.servicios.forEach((x) => { svc += x.cantidad * x.precio; });
      const rep = S.repuestos.reduce((s, r) => s + r.cantidad * r.precio, 0);
      const ex = A.numeroOVacio(el('extra-valor').value) || 0;
      return { svc, rep, ex, total: svc + rep + ex };
    }

    function pintarResumen() {
      const t = totales();
      el('res-svc').textContent = A.dinero(t.svc);
      el('res-rep').textContent = A.dinero(t.rep);
      el('res-ex').textContent = A.dinero(t.ex);
      el('res-total').textContent = A.dinero(t.total);
      const placa = A.placaNormal(el('placa').value);
      const mm = el('marcamodelo').value.trim();
      el('res-vehiculo').textContent = placa || mm ? [placa ? A.placa(placa) : '', mm].filter(Boolean).join(' · ') : 'Sin vehículo';
    }

    function actualizarAutoriza() {
      const hay = el('cliente').value.trim() || el('documento').value.trim() || el('telefono').value.trim();
      el('fila-autoriza').hidden = !hay;
    }

    /** Muestra un número con puntos de miles: "84300" pasa a "84.300 km"; "40000" pasa a "$ 40.000". */
    function formatear(id, antes, despues) {
      const n = A.numeroOVacio(el(id).value);
      el(id).value = n === null ? '' : antes + A.miles(n) + despues;
    }

    function mostrarError(t) { const e = el('error-factura'); e.textContent = t; e.hidden = false; }
    function limpiarError() { el('error-factura').hidden = true; }
    function ocupado(b) { el('btn-emitir').disabled = b; el('btn-borrador').disabled = b; }

    // ------------------------------------------------------------------ carga de datos
    function rellenarVehiculo(fac) {
      const v = fac.vehiculo;
      if (v) {
        el('placa').value = A.placa(v.placa);
        el('marcamodelo').value = [v.marca, v.modelo].filter(Boolean).join(' ');
        el('anio').value = v.anio == null ? '' : v.anio;
        el('tipo').value = v.tipo || 'AUTOMOVIL';
      }
      el('km').value = fac.kilometraje == null ? '' : fac.kilometraje;
      formatear('km', '', ' km');
    }

    function cargarDeFactura(fac) {
      S.facturaId = fac.id;
      S.servicios = [];
      S.repuestos = [];
      S.extra = { itemId: null, descripcion: '', valor: null };
      let representable = true;
      fac.items.forEach((it) => {
        if (it.tipo === 'SERVICIO') {
          S.servicios.push({ itemId: it.id, descripcion: it.descripcion, cantidad: it.cantidad, precio: it.precioUnitario });
        } else if (it.tipo === 'REPUESTO') {
          S.repuestos.push({ itemId: it.id, nombre: it.descripcion + (it.referencia ? ' (' + it.referencia + ')' : ''), cantidad: it.cantidad, precio: it.precioUnitario, costo: it.costoTaller == null ? null : it.costoTaller });
        } else if (it.tipo === 'ADICIONAL') {
          if (!S.extra.itemId && it.cantidad === 1) S.extra = { itemId: it.id, descripcion: it.descripcion, valor: it.precioUnitario };
          else representable = false;
        }
      });
      S.representable = representable;
      rellenarVehiculo(fac);
      el('extra-desc').value = S.extra.descripcion;
      el('extra-valor').value = S.extra.valor == null ? '' : S.extra.valor;
      formatear('extra-valor', '$ ', '');
      if (fac.cliente) {
        el('cliente').value = fac.cliente.nombre || '';
        el('documento').value = fac.cliente.cedula || '';
        el('telefono').value = fac.cliente.telefono || '';
        el('autoriza').checked = !!fac.cliente.autorizoTratamientoDatos;
      }
      el('estado-borrador').textContent = 'Borrador guardado';
      el('btn-descartar').hidden = false;
      if (!representable) {
        el('campos').disabled = true;
        el('btn-borrador').hidden = true;
        el('aviso-lectura').innerHTML = '<div class="aviso info">Este borrador tiene ítems que esta pantalla no puede editar (por ejemplo varios procedimientos extra). Puedes emitirlo tal como está o descartarlo.</div>';
      }
      pintarServicios(); pintarRepuestos(); actualizarAutoriza(); pintarResumen();
    }

    function formatearPlaca() {
      const p = A.placaNormal(el('placa').value);
      if (/^[A-Z0-9]{5,7}$/.test(p)) el('placa').value = A.placa(p);
      pintarResumen();
    }

    // ------------------------------------------------------------------ guardar y emitir
    function leer() {
      const mm = el('marcamodelo').value.trim().split(/\s+/).filter(Boolean);
      return {
        placa: A.placaNormal(el('placa').value), marca: mm[0] || '', modelo: mm.slice(1).join(' ') || null,
        anio: A.numeroOVacio(el('anio').value), km: A.numeroOVacio(el('km').value), tipo: el('tipo').value,
        cliente: el('cliente').value.trim() || null, documento: el('documento').value.trim() || null,
        telefono: el('telefono').value.trim() || null, autoriza: el('autoriza').checked,
        extraDesc: el('extra-desc').value.trim(), extraValor: A.numeroOVacio(el('extra-valor').value)
      };
    }

    function validar(f, emitir) {
      if (!/^[A-Z0-9]{5,7}$/.test(f.placa)) return 'La placa debe tener entre 5 y 7 letras o números.';
      if (!f.marca) return 'Escribe la marca y el modelo del vehículo.';
      if (f.anio !== null && (f.anio < 1900 || f.anio > new Date().getFullYear() + 1)) return 'El año del vehículo no es válido.';
      if ((f.cliente || f.documento || f.telefono) && !f.autoriza) return 'Marca la autorización del cliente para guardar sus datos personales.';
      if (f.extraDesc && !f.extraValor) return 'Indica el valor del procedimiento extra.';
      if (!f.extraDesc && f.extraValor) return 'Describe el procedimiento extra.';
      if (emitir && S.servicios.length + S.repuestos.length + (f.extraDesc ? 1 : 0) === 0) return 'Agrega al menos un servicio, repuesto o procedimiento extra para emitir la factura.';
      return null;
    }

    const base = (id) => '/api/facturas/' + encodeURIComponent(id);

    const vacioANull = (x) => (x === undefined || x === '' ? null : x);

    /** ¿El borrador del servidor ya tiene este mismo vehículo y kilometraje? Si no, hay que abrir uno nuevo. */
    function mismoVehiculo(fac, f) {
      const v = fac.vehiculo || {};
      return v.placa === f.placa && (v.marca || null) === f.marca && vacioANull(v.modelo || null) === vacioANull(f.modelo)
        && vacioANull(v.anio === undefined ? null : v.anio) === vacioANull(f.anio) && v.tipo === f.tipo
        && vacioANull(fac.kilometraje === undefined ? null : fac.kilometraje) === vacioANull(f.km);
    }

    /** Deja el servidor igual que el formulario: borrador (con su vehículo), cliente y solo los ítems que cambiaron. */
    async function sincronizar(f) {
      let fac = null;
      if (S.facturaId) {
        fac = await A.api('GET', base(S.facturaId));
        if (fac.estado !== 'ABIERTA') throw new Error('Esta factura ya no es un borrador.');
        if (!mismoVehiculo(fac, f)) {
          // El vehículo o el kilometraje de un borrador no se editan: se abre uno nuevo con los mismos datos.
          await A.api('DELETE', base(S.facturaId));
          fac = null; S.facturaId = null;
          S.servicios.forEach((x) => { x.itemId = null; });
          S.repuestos.forEach((r) => { r.itemId = null; });
          S.extra.itemId = null;
        }
      }
      if (!fac) fac = await A.api('POST', '/api/facturas', { placa: f.placa, marca: f.marca, modelo: f.modelo, anio: f.anio, tipo: f.tipo, kilometraje: f.km });
      S.facturaId = fac.id;

      fac = await A.api('PUT', base(fac.id) + '/cliente', { nombre: f.cliente, cedula: f.documento, telefono: f.telefono, autorizaTratamientoDatos: f.autoriza });

      const extraNuevo = f.extraDesc ? { descripcion: f.extraDesc, valor: f.extraValor } : null;
      const retenidos = new Set();
      S.servicios.forEach((x) => { if (x.itemId) retenidos.add(x.itemId); });
      S.repuestos.forEach((r) => { if (r.itemId) retenidos.add(r.itemId); });
      if (S.extra.itemId && extraNuevo && extraNuevo.descripcion === S.extra.descripcion && extraNuevo.valor === S.extra.valor) retenidos.add(S.extra.itemId);

      for (const it of fac.items) {
        if (!retenidos.has(it.id)) fac = await A.api('DELETE', base(fac.id) + '/items/' + encodeURIComponent(it.id));
      }
      for (const x of S.servicios) {
        if (!x.itemId) fac = await A.api('POST', base(fac.id) + '/items/servicios', { descripcion: x.descripcion, cantidad: x.cantidad, precioUnitario: x.precio });
      }
      for (const r of S.repuestos) {
        if (!r.itemId) fac = await A.api('POST', base(fac.id) + '/items/repuestos', { nombre: r.nombre, cantidad: r.cantidad, precioUnitario: r.precio, costoTaller: r.costo });
      }
      if (extraNuevo && !(S.extra.itemId && retenidos.has(S.extra.itemId))) {
        fac = await A.api('POST', base(fac.id) + '/items/adicionales', { descripcion: extraNuevo.descripcion, cantidad: 1, precioUnitario: extraNuevo.valor });
      }
      return fac;
    }

    function exito(fac) {
      let destino = '#/panel';
      A.modal({
        titulo: 'Factura emitida',
        descripcion: A.numeroFactura(fac.numero) + ' · ' + A.dinero(fac.total) + '. Ya puedes descargar el PDF para entregárselo al cliente.',
        acciones: [
          { texto: 'Descargar PDF', clase: 'primary', onClick: () => A.abrirPdf(fac.id) },
          { texto: 'Nueva factura', onClick: (m) => { destino = '#/nueva'; m.cerrar(); } },
          { texto: 'Ir al panel', onClick: (m) => m.cerrar() }
        ],
        alCerrar: () => {
          if (destino === '#/nueva' && location.hash === '#/nueva') A.vistas.nueva(main, {});
          else location.hash = destino;
        }
      });
    }

    async function guardar(emitir) {
      limpiarError();
      ocupado(true);
      try {
        if (!S.representable) {          // borrador de solo lectura: se emite tal como está
          exito(await A.api('POST', base(S.facturaId) + '/generar'));
          return;
        }
        const f = leer();
        const problema = validar(f, emitir);
        if (problema) { mostrarError(problema); return; }
        let fac = await sincronizar(f);
        if (emitir) { fac = await A.api('POST', base(fac.id) + '/generar'); exito(fac); return; }
        cargarDeFactura(fac);
        A.toast('Borrador guardado.', 'ok');
      } catch (e) {
        mostrarError(A.mensajeDe(e));
      } finally {
        ocupado(false);
      }
    }

    // ------------------------------------------------------------------ eventos
    el('lista-servicios').addEventListener('click', (e) => {
      const b = e.target.closest('[data-del]');
      if (!b) return;
      S.servicios.splice(Number(b.dataset.del), 1);
      pintarServicios(); pintarResumen();
    });
    el('btn-add-svc').addEventListener('click', () => A.formModal({
      titulo: 'Agregar servicio', enviar: 'Agregar',
      campos: [
        { nombre: 'descripcion', etiqueta: 'Servicio', requerido: true, max: 100, ancho: 'completo' },
        { nombre: 'cantidad', etiqueta: 'Cantidad', tipo: 'number', valor: 1, requerido: true },
        { nombre: 'precio', etiqueta: 'Valor unitario', tipo: 'number', requerido: true }
      ],
      onSubmit: async (v) => {
        if (!Number.isInteger(v.cantidad) || v.cantidad < 1 || v.cantidad > 9999) throw new Error('La cantidad debe ser un número entero entre 1 y 9999.');
        if (!Number.isInteger(v.precio) || v.precio < 1 || v.precio > 100000000) throw new Error('El valor unitario debe ser un entero mayor que cero.');
        S.servicios.push({ itemId: null, descripcion: v.descripcion, cantidad: v.cantidad, precio: v.precio });
        pintarServicios(); pintarResumen();
      }
    }));
    el('lista-rep').addEventListener('click', (e) => {
      const b = e.target.closest('[data-del]');
      if (!b) return;
      S.repuestos.splice(Number(b.dataset.del), 1);
      pintarRepuestos(); pintarResumen();
    });
    el('btn-add-rep').addEventListener('click', () => A.formModal({
      titulo: 'Agregar repuesto', enviar: 'Agregar',
      campos: [
        { nombre: 'nombre', etiqueta: 'Repuesto', requerido: true, max: 100, ancho: 'completo' },
        { nombre: 'cantidad', etiqueta: 'Cantidad', tipo: 'number', valor: 1, requerido: true },
        { nombre: 'precio', etiqueta: 'Valor unitario (al cliente)', tipo: 'number', requerido: true },
        { nombre: 'costo', etiqueta: 'Costo para el taller (opcional)', tipo: 'number', ancho: 'completo', ayuda: 'Solo lo ve el dueño. Sirve para calcular la utilidad en los resúmenes.' }
      ],
      onSubmit: async (v) => {
        if (!Number.isInteger(v.cantidad) || v.cantidad < 1 || v.cantidad > 9999) throw new Error('La cantidad debe ser un número entero entre 1 y 9999.');
        if (!Number.isInteger(v.precio) || v.precio < 1 || v.precio > 100000000) throw new Error('El valor unitario debe ser un entero mayor que cero.');
        if (v.costo !== null && (!Number.isInteger(v.costo) || v.costo < 0 || v.costo > 100000000)) throw new Error('El costo debe ser un entero de cero en adelante.');
        S.repuestos.push({ itemId: null, nombre: v.nombre, cantidad: v.cantidad, precio: v.precio, costo: v.costo });
        pintarRepuestos(); pintarResumen();
      }
    }));
    ['extra-valor', 'marcamodelo'].forEach((id) => el(id).addEventListener('input', pintarResumen));
    el('km').addEventListener('change', () => formatear('km', '', ' km'));
    el('extra-valor').addEventListener('change', () => { formatear('extra-valor', '$ ', ''); pintarResumen(); });
    el('placa').addEventListener('input', pintarResumen);
    el('placa').addEventListener('change', formatearPlaca);
    ['cliente', 'documento', 'telefono'].forEach((id) => el(id).addEventListener('input', actualizarAutoriza));
    el('btn-emitir').addEventListener('click', () => guardar(true));
    el('btn-borrador').addEventListener('click', () => guardar(false));
    el('btn-descartar').addEventListener('click', async () => {
      if (!S.facturaId) return;
      if (!await A.confirmar('¿Descartar este borrador? Se borra y no se puede recuperar.', { aceptar: 'Descartar' })) return;
      try { await A.api('DELETE', base(S.facturaId)); A.toast('Borrador descartado.', 'ok'); location.hash = '#/panel'; }
      catch (e) { mostrarError(A.mensajeDe(e)); }
    });

    // ------------------------------------------------------------------ arranque
    pintarServicios(); pintarRepuestos(); pintarResumen();
    if (borrador) cargarDeFactura(borrador);
    else if (contexto.query && contexto.query.get('placa')) el('placa').value = A.placa(A.placaNormal(contexto.query.get('placa')));
  };
})();
