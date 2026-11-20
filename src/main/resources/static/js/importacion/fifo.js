/* ==========================================================================
 * importacion/fifo.js — FifoEngine: reglas de negocio de periodos,
 * aniversarios laborales y cálculo de saldos FIFO en el cliente.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  function calcularDiasRegla(base, incremento, desdeN, tope, aniv) {
    const extra = Math.max(0, aniv - desdeN + 1);
    return Math.min(base + incremento * extra, tope);
  }

  function generarPeriodosLaborales(fechaIngresoStr, regla, cantidadPeriodosMin = 2) {
    if (!fechaIngresoStr) return [];
    const partes = fechaIngresoStr.split("-").map(Number);
    if (partes.length < 3 || isNaN(partes[0])) return [];

    const y = partes[0];
    const m = partes[1] - 1;
    const d = partes[2];
    const esBisiesto29Feb = (m === 1 && d === 29);

    const base = Number(regla.base) || 15;
    const incremento = Number(regla.incremento) || 0;
    const desdeN = Number(regla.desdeN) || 2;
    const tope = Number(regla.tope) || 30;

    const hoy = new Date();
    const periodos = [];
    let cursorInicio = new Date(y, m, d);
    let aniv = 1;

    while (true) {
      const anioAcred = cursorInicio.getFullYear() + 1;
      let fechaAcreditacion;
      if (esBisiesto29Feb) {
        // Regla: si ingresó un 29 de febrero, su aniversario siempre cae el 1 de marzo
        fechaAcreditacion = new Date(anioAcred, 2, 1);
      } else {
        fechaAcreditacion = new Date(anioAcred, cursorInicio.getMonth(), cursorInicio.getDate());
      }

      const fechaFin = new Date(fechaAcreditacion);
      fechaFin.setDate(fechaFin.getDate() - 1);

      const diffMs = Math.abs(fechaAcreditacion - cursorInicio);
      const diasDuracion = Math.round(diffMs / (1000 * 60 * 60 * 24));
      const otorgados = calcularDiasRegla(base, incremento, desdeN, tope, aniv);

      const etiqueta = `${cursorInicio.getFullYear()}–${fechaAcreditacion.getFullYear()}`;
      const rangeLabel = `${Imp.formatearFechaCorta(cursorInicio)} · ${Imp.formatearFechaCorta(fechaFin)}`;

      periodos.push({
        id: aniv,
        title: `Periodo ${aniv} (${etiqueta})`,
        etiqueta: etiqueta,
        rangeLabel: rangeLabel,
        inicio: cursorInicio.toISOString().split("T")[0],
        fin: fechaFin.toISOString().split("T")[0],
        acreditacion: fechaAcreditacion.toISOString().split("T")[0],
        diasDuracion: diasDuracion,
        aniversario: aniv,
        granted: otorgados,
        accumulated: 0,
        gozados: 0,
        balance: otorgados,
        vacations: []
      });

      if (aniv >= cantidadPeriodosMin && (cursorInicio >= hoy || aniv >= 8)) {
        break;
      }

      cursorInicio = new Date(fechaAcreditacion);
      aniv++;
    }

    recalcularFifoManual(periodos);
    return periodos;
  }

  function recalcularFifoManual(periodos) {
    let acumuladoPrevio = 0;
    for (let i = 0; i < periodos.length; i++) {
      const p = periodos[i];
      p.accumulated = acumuladoPrevio;
      const totalGozados = (p.vacations || []).reduce((sum, v) => sum + (Number(v.days) || 0), 0);
      p.gozados = totalGozados;
      p.balance = Math.round(((Number(p.granted) || 0) + p.accumulated - p.gozados) * 100) / 100;
      acumuladoPrevio = Math.max(0, p.balance);
    }
  }

  function recalcularFifoExcel(periodos) {
    // acumuladoPrevio puede ser negativo (deuda se arrastra al siguiente periodo)
    let acumuladoPrevio = 0;
    for (let i = 0; i < periodos.length; i++) {
      const p = periodos[i];
      p.accumulated = acumuladoPrevio;
      const totalGozados = (p.vacations || []).reduce((sum, v) => sum + (Number(v.days) || 0), 0);
      p.gozados = Math.round(totalGozados * 100) / 100;
      p.balance = Math.round(((Number(p.granted) || 0) + p.accumulated - p.gozados) * 100) / 100;
      // Si el balance es negativo, se arrastra como deuda (no se corta en 0)
      acumuladoPrevio = p.balance;

      if (p.startDate && p.endDate) {
        const d1 = Imp.parseExcelDate(p.startDate);
        const d2 = Imp.parseExcelDate(p.endDate);
        if (d1 && d2) {
          p.rangeLabel = `${Imp.formatearFechaCorta(d1)} · ${Imp.formatearFechaCorta(d2)}`;
        }
      }
    }
  }

  Object.assign(Imp, {
    calcularDiasRegla,
    generarPeriodosLaborales,
    recalcularFifoManual,
    recalcularFifoExcel
  });
})(window.Imp = window.Imp || {});
