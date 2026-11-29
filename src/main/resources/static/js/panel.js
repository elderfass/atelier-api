/* ATELIER · panel del taller (diseño 3) y listado completo de facturas. */
(function () {
  'use strict';
  const A = window.Atelier;

  function leyendaDias(dias) {
    if (!dias.length) return 'Aún sin facturas esta semana';
    if (dias.length > 3) return dias.length + ' días con facturas';
    const ultimo = dias[dias.length - 1].fecha;
    if (A.parseIso(dias[0].fecha).m !== A.parseIso(ultimo).m) return dias.length + ' días con facturas';
    const nombres = dias.map((d) => A.nombreDia(d.fecha) + ' ' + A.parseIso(d.fecha).d);
    const lista = nombres.length === 1 ? nombres[0] : nombres.slice(0, -1).join(', ') + ' y ' + nombres[nombres.length - 1];
    return A.capitalizar(lista) + ' de ' + A.nombreMes(ultimo);
  }

  A.vistas.panel = async function (main) {
    main.innerHTML = '<p class="cargando">Cargando…</p>';
    const hoy = A.hoyIso();
    const semana = A.semanaDe(hoy);
    const dueno = A.esDueno();
    let resumen = null;
    let facturas = [];
    try {
      const [r, pagina] = await Promise.all([
        dueno ? A.api('GET', '/api/resumenes?periodo=SEMANA&fecha=' + hoy) : Promise.resolve(null),
        A.api('GET', '/api/facturas?pagina=0&tamano=100')
      ]);
      resumen = r;
      facturas = pagina.contenido;
    } catch (e) { main.innerHTML = A.errorHtml(e); return; }

    let kpis;
    if (dueno) {
      const dias = resumen.porDia.filter((d) => d.facturas > 0);
      const pend = resumen.facturasPendientesPago;
      kpis = '<div class="kpis">' +
        '<div class="kpi dark"><span>Facturado esta semana</span><strong>' + A.dinero(resumen.totalFacturado) + '</strong><small>' + A.esc(leyendaDias(dias)) + '</small></div>' +
        '<div class="kpi"><span>Vehículos atendidos</span><strong>' + resumen.facturasGeneradas + '</strong><small>Una factura por vehículo</small></div>' +
        '<div class="kpi"><span>Por cobrar</span><strong>' + A.dinero(resumen.totalPorCobrar) + '</strong><small>' + pend + (pend === 1 ? ' factura pendiente' : ' facturas pendientes') + ' de pago</small></div>' +
        '<div class="kpi"><span>Ticket promedio</span><strong>' + A.dinero(resumen.promedioPorFactura) + '</strong><small>Por vehículo, esta semana</small></div>' +
        '</div>';
    } else {
      const emitidasHoy = facturas.filter((f) => f.estado === 'GENERADA' && f.generadaEn && A.fechaBogota(f.generadaEn) === hoy).length;
      const borradores = facturas.filter((f) => f.estado === 'ABIERTA').length;
      kpis = '<div class="kpis dos">' +
        '<div class="kpi dark"><span>Facturas emitidas hoy</span><strong>' + emitidasHoy + '</strong><small>Una factura por vehículo</small></div>' +
        '<div class="kpi"><span>Borradores abiertos</span><strong>' + borradores + '</strong><small>Facturas sin emitir</small></div></div>';
    }

    const grafico = dueno
      ? '<div class="card"><h2>Facturado por día</h2><p class="card-sub">Semana del ' + A.esc(A.rango(semana.desde, semana.hasta, ' al ').replace(/ de \d{4}$/, '')) + '</p>' +
        '<div class="bars-panel">' + A.graficoBarras(resumen.porDia.map((d, i) => ({ etiqueta: A.DIAS_CORTOS[i], valor: d.total, resaltar: d.total > 0 })), 'mil') + '</div></div>'
      : '';

    main.innerHTML =
      '<header class="vista-head"><div><p class="eyebrow">Semana en curso · ' + A.esc(A.rango(semana.desde, semana.hasta, ' – ')) + '</p><h1>Panel del taller</h1></div>' +
        '<div class="head-actions"><label class="buscador">' + A.icono('buscar', 16) + '<input id="q" type="search" placeholder="Buscar placa o cliente" autocomplete="off"></label>' +
        '<a class="btn primary" href="#/nueva">' + A.icono('mas', 16) + ' Nueva factura</a></div></header>' +
      kpis +
      '<div class="grid-panel">' +
        '<div class="card"><div class="card-head"><h2>Facturas recientes</h2><a href="#/facturas">Ver todas</a></div><div id="tabla"></div></div>' +
        '<div class="col-lat">' + grafico +
          '<div class="card links-rapidos"><h2 style="margin-bottom:6px">Accesos rápidos</h2>' +
            '<a href="#/nueva">Facturar un vehículo ' + A.icono('flecha', 16) + '</a>' +
            (dueno ? '<a href="#/resumenes?modo=semanal">Resumen semanal ' + A.icono('flecha', 16) + '</a><a href="#/resumenes?modo=mensual">Resumen mensual ' + A.icono('flecha', 16) + '</a>' : '<a href="#/facturas">Ver todas las facturas ' + A.icono('flecha', 16) + '</a>') +
          '</div>' +
        '</div>' +
      '</div>';

    const tabla = A.$('#tabla', main);
    let visibles = [];
    const pintar = () => {
      const q = A.$('#q', main).value.trim();
      if (!q) { visibles = facturas.slice(0, 5); tabla.innerHTML = A.tablaFacturas(visibles); return; }
      const placa = A.placaNormal(q);
      const texto = q.toLowerCase();
      visibles = facturas.filter((f) => (placa && A.placaNormal(f.placa).includes(placa)) || (f.clienteNombre || '').toLowerCase().includes(texto)).slice(0, 20);
      tabla.innerHTML = A.tablaFacturas(visibles, 'Sin resultados para «' + q + '».');
    };
    A.enlazarTabla(tabla, () => visibles, () => A.vistas.panel(main));
    A.$('#q', main).addEventListener('input', pintar);
    pintar();
  };

  A.vistas.facturas = async function (main) {
    const filtros = { estado: '', placa: '', pagina: 0 };
    const TAM = 15;
    main.innerHTML =
      '<header class="vista-head"><div><p class="eyebrow">Historial</p><h1>Facturas</h1></div><div class="head-actions">' +
        '<select id="f-estado" aria-label="Estado"><option value="">Todas</option><option value="ABIERTA">Borradores</option><option value="GENERADA">Generadas</option><option value="ANULADA">Anuladas</option></select>' +
        '<label class="buscador">' + A.icono('buscar', 16) + '<input id="f-placa" type="search" placeholder="Placa" autocomplete="off"></label>' +
        '<a class="btn primary" href="#/nueva">' + A.icono('mas', 16) + ' Nueva factura</a></div></header>' +
      '<div class="card"><div id="tabla"></div><div class="paginacion" id="pag"></div></div>';
    const tabla = A.$('#tabla', main);
    const pag = A.$('#pag', main);
    let lista = [];

    async function cargar() {
      tabla.innerHTML = '<p class="cargando">Cargando…</p>';
      const params = new URLSearchParams({ pagina: filtros.pagina, tamano: TAM });
      if (filtros.estado) params.set('estado', filtros.estado);
      if (filtros.placa) params.set('placa', filtros.placa);
      try {
        const r = await A.api('GET', '/api/facturas?' + params.toString());
        lista = r.contenido;
        tabla.innerHTML = A.tablaFacturas(lista, 'No hay facturas con esos filtros.');
        pag.innerHTML = '<span>Página ' + (r.pagina + 1) + ' de ' + Math.max(r.totalPaginas, 1) + ' · ' + r.totalElementos + ' facturas</span>' +
          '<span><button class="btn sm" id="ant"' + (r.pagina === 0 ? ' disabled' : '') + '>Anterior</button> <button class="btn sm" id="sig"' + (r.pagina + 1 >= r.totalPaginas ? ' disabled' : '') + '>Siguiente</button></span>';
        const ant = A.$('#ant', pag); const sig = A.$('#sig', pag);
        if (ant) ant.addEventListener('click', () => { filtros.pagina--; cargar(); });
        if (sig) sig.addEventListener('click', () => { filtros.pagina++; cargar(); });
      } catch (e) { tabla.innerHTML = A.errorHtml(e); pag.innerHTML = ''; }
    }
    A.enlazarTabla(tabla, () => lista, cargar);
    A.$('#f-estado', main).addEventListener('change', (e) => { filtros.estado = e.target.value; filtros.pagina = 0; cargar(); });
    let espera;
    A.$('#f-placa', main).addEventListener('input', (e) => {
      clearTimeout(espera);
      espera = setTimeout(() => { filtros.placa = A.placaNormal(e.target.value); filtros.pagina = 0; cargar(); }, 350);
    });
    cargar();
  };
})();
