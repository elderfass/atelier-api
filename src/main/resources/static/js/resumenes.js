/* ATELIER · resúmenes contables semanal y mensual (diseños 5 y 6). Solo el dueño. */
(function () {
  'use strict';
  const A = window.Atelier;
  const estado = { modo: 'SEMANA', ref: null };

  /** Agrupa los días del mes en tramos de lunes a domingo, recortados al mes: "1–4 oct", "5–11 oct"... */
  function tramosSemanales(porDia) {
    const tramos = [];
    let actual = null;
    porDia.forEach((d) => {
      if (!actual || A.diaSemana(d.fecha) === 1) { actual = { desde: d.fecha, hasta: d.fecha, total: 0 }; tramos.push(actual); }
      actual.hasta = d.fecha;
      actual.total += d.total;
    });
    return tramos.map((t) => {
      const a = A.parseIso(t.desde).d; const b = A.parseIso(t.hasta).d;
      return { etiqueta: (a === b ? String(a) : a + '–' + b) + ' ' + A.mesCorto(t.hasta), valor: t.total, resaltar: false };
    });
  }

  function pct(parte, total) { return total > 0 ? Math.round((parte / total) * 100) : 0; }

  A.vistas.resumenes = async function (main, ctx) {
    if (!A.esDueno()) { location.hash = '#/panel'; return; }
    const hoy = A.hoyIso();
    const modoUrl = ctx && ctx.query && ctx.query.get('modo');
    if (modoUrl === 'mensual') { estado.modo = 'MES'; estado.ref = hoy; }
    else if (modoUrl === 'semanal') { estado.modo = 'SEMANA'; estado.ref = hoy; }
    if (!estado.ref) estado.ref = hoy;

    async function cargar() {
      main.innerHTML = '<p class="cargando">Cargando…</p>';
      let r;
      try { r = await A.api('GET', '/api/resumenes?periodo=' + estado.modo + '&fecha=' + estado.ref); }
      catch (e) { main.innerHTML = A.errorHtml(e); return; }

      const semanal = estado.modo === 'SEMANA';
      const eyebrow = semanal ? 'Semana del ' + A.rango(r.desde, r.hasta, ' al ') : A.capitalizar(A.nombreMes(r.desde)) + ' de ' + A.parseIso(r.desde).y;
      const subtitulo = semanal ? 'Semana del ' + A.rangoCorto(r.desde, r.hasta) : 'Mes de ' + A.nombreMes(r.desde);
      const actual = r.desde <= hoy && hoy <= r.hasta;

      const items = semanal
        ? r.porDia.map((d, i) => ({ etiqueta: A.DIAS_CORTOS[i], valor: d.total, resaltar: false }))
        : tramosSemanales(r.porDia);

      const sumaCat = r.ingresosServicios + r.ingresosRepuestos + r.ingresosAdicionales;
      const p1 = pct(r.ingresosServicios, sumaCat); const p2 = pct(r.ingresosRepuestos, sumaCat);
      const p3 = sumaCat > 0 ? Math.max(0, 100 - p1 - p2) : 0;
      const anch = (v) => (sumaCat > 0 ? (v / sumaCat) * 100 : 0);

      // Servicios más facturados: los 3 primeros y el resto agrupado en "Otros servicios".
      const top = r.serviciosMasPedidos.slice(0, 3);
      const cantTop = top.reduce((s, x) => s + x.cantidad, 0);
      const ingTop = top.reduce((s, x) => s + x.ingresos, 0);
      const filas = top.map((s) => ({ nombre: s.descripcion, cant: s.cantidad, unit: Math.round(s.ingresos / s.cantidad), total: s.ingresos }));
      if (r.cantidadServicios - cantTop > 0 && r.ingresosServicios - ingTop > 0) {
        const cant = r.cantidadServicios - cantTop; const total = r.ingresosServicios - ingTop;
        filas.push({ nombre: 'Otros servicios', cant, unit: Math.round(total / cant), total });
      }
      const tabla = filas.length
        ? '<div class="tbl-wrap"><table class="tbl"><thead><tr><th>Servicio</th><th class="der">Cant.</th><th class="der" title="Promedio del período">Valor unit.</th><th class="der">Total</th><th class="der">Participación</th></tr></thead><tbody>' +
          filas.map((f) => '<tr><td>' + A.esc(f.nombre) + '</td><td class="der">' + f.cant + '</td><td class="der">' + A.dinero(f.unit) + '</td><td class="der"><strong>' + A.dinero(f.total) + '</strong></td><td class="der">' + pct(f.total, r.ingresosServicios) + ' %</td></tr>').join('') +
          '</tbody></table></div>'
        : '<p class="vacio">No hay servicios facturados en este período.</p>';

      const anuladas = r.facturasAnuladas > 0
        ? '<p class="card-sub" style="margin-top:12px">No incluye ' + r.facturasAnuladas + (r.facturasAnuladas === 1 ? ' factura anulada' : ' facturas anuladas') + ' por ' + A.dinero(r.totalAnulado) + '.</p>' : '';
      const utilidad = r.utilidadRepuestos > 0 || r.repuestosSinCosto > 0
        ? '<p class="card-sub" style="margin-top:6px">Utilidad en repuestos: ' + A.dinero(r.utilidadRepuestos) + (r.repuestosSinCosto > 0 ? ' (parcial: ' + r.repuestosSinCosto + ' repuesto(s) sin costo registrado)' : '') + '.</p>' : '';

      main.innerHTML =
        '<header class="vista-head"><div><p class="eyebrow">' + A.esc(eyebrow) + '</p><h1>Resúmenes contables</h1></div><div class="head-actions">' +
          '<span class="nav-periodo"><button class="btn" id="ant" aria-label="Período anterior">' + A.icono('izq', 16) + '</button><button class="btn" id="sig" aria-label="Período siguiente"' + (actual ? ' disabled' : '') + '>' + A.icono('der', 16) + '</button></span>' +
          '<span class="toggle"><button id="m-sem" class="' + (semanal ? 'on' : '') + '">Semanal</button><button id="m-mes" class="' + (semanal ? '' : 'on') + '">Mensual</button></span>' +
          '<button class="btn" id="btn-pdf">' + A.icono('descargar', 16) + ' Exportar PDF</button></div></header>' +
        '<div class="kpis">' +
          '<div class="kpi dark"><span>Ingresos totales</span><strong>' + A.dinero(r.totalFacturado) + '</strong><small>' + A.esc(subtitulo) + '</small></div>' +
          '<div class="kpi"><span>Vehículos atendidos</span><strong>' + r.facturasGeneradas + '</strong><small>Una factura por vehículo</small></div>' +
          '<div class="kpi"><span>Ticket promedio</span><strong>' + A.dinero(r.promedioPorFactura) + '</strong><small>Ingresos ÷ vehículos</small></div>' +
          '<div class="kpi"><span>Procedimientos extra</span><strong>' + A.dinero(r.ingresosAdicionales) + '</strong><small>Sumados desde comentarios</small></div>' +
        '</div>' +
        '<div class="grid-res">' +
          '<div class="card"><h2>' + (semanal ? 'Ingresos por día' : 'Ingresos por semana') + '</h2><p class="card-sub">Valores facturados en pesos colombianos</p>' + A.graficoBarras(items, semanal ? 'mil' : 'm') + '</div>' +
          '<div class="card"><h2>Ingresos por categoría</h2>' +
            '<div class="cat-barra"><span class="c1" style="width:' + anch(r.ingresosServicios) + '%"></span><span class="c2" style="width:' + anch(r.ingresosRepuestos) + '%"></span><span class="c3" style="width:' + anch(r.ingresosAdicionales) + '%"></span></div>' +
            '<div class="leyenda">' +
              '<div><i class="c1"></i>Servicios<strong>' + A.dinero(r.ingresosServicios) + '</strong><em>' + p1 + ' %</em></div>' +
              '<div><i class="c2"></i>Repuestos<strong>' + A.dinero(r.ingresosRepuestos) + '</strong><em>' + p2 + ' %</em></div>' +
              '<div><i class="c3"></i>Procedimientos extra<strong>' + A.dinero(r.ingresosAdicionales) + '</strong><em>' + p3 + ' %</em></div>' +
            '</div>' + anuladas + utilidad +
          '</div>' +
        '</div>' +
        '<div class="card"><h2>Servicios más facturados</h2><p class="card-sub">' + A.esc(semanal ? subtitulo : A.capitalizar(A.nombreMes(r.desde)) + ' de ' + A.parseIso(r.desde).y) + '</p>' + tabla + '</div>' +
        '<p class="card-sub" style="margin-top:14px">Las cifras no incluyen IVA. Las facturas se cuentan por su fecha de generación, en hora de Colombia.</p>';

      A.$('#m-sem', main).addEventListener('click', () => { estado.modo = 'SEMANA'; cargar(); });
      A.$('#m-mes', main).addEventListener('click', () => { estado.modo = 'MES'; cargar(); });
      A.$('#ant', main).addEventListener('click', () => { estado.ref = semanal ? A.sumarDias(r.desde, -7) : A.sumarMeses(r.desde, -1); cargar(); });
      A.$('#sig', main).addEventListener('click', () => { estado.ref = semanal ? A.sumarDias(r.desde, 7) : A.sumarMeses(r.desde, 1); cargar(); });
      A.$('#btn-pdf', main).addEventListener('click', () => window.print());
    }
    cargar();
  };
})();
