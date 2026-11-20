/* ==========================================================================
 * importacion/api.js — ImportacionApi: construcción del payload y cliente
 * HTTP de guardado. Normaliza todas las fechas a ISO antes de enviar.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { state } = Imp;

  /** Construye el payload del endpoint POST /api/v1/importacion. */
  function construirPayload() {
    const isManual = (state.mainMode === "new" && state.newMode === "manual");
    const periods = isManual ? state.manualPeriods : state.periods;
    const emp = state.employee || {};
    const crearColaborador = state.mainMode === "new";

    const iso = (v) => Imp.normalizarFechaISO(v) || null;

    return {
      empleadoId: crearColaborador ? null : (emp.id || null),
      empleadoNombre: emp.nombre || "",
      empresa: emp.empresa || "",
      departamento: emp.departamento || "",
      puesto: emp.puesto || "",
      correo: emp.correo || "",
      telefono: emp.telefono || "",
      fechaIngreso: iso(emp.ingreso),
      diasBase: Number(emp.reglaBase) || 15,
      incrementoAnual: Number(emp.reglaIncremento) || 0,
      topeMaximo: Number(emp.reglaTope) || 0,
      aniversarioInicioIncremento: Number(emp.reglaDesdeAniversario) || 0,
      crearColaborador: crearColaborador,
      periodos: (periods || []).map((p, index) => {
        let inicio = iso(p.startDate || p.inicio);
        let fin = iso(p.endDate || p.fin);

        // Garantía: nunca emitir fechaFin anterior a fechaInicio
        if (inicio && fin && inicio > fin) {
          const tmp = inicio;
          inicio = fin;
          fin = tmp;
        }

        let acreditacion = iso(p.acreditacion);
        if (!acreditacion && fin && window.Vac && typeof window.Vac.addDays === "function") {
          acreditacion = Vac.addDays(fin, 1);
        }

        return {
          numeroAniversario: Number(p.aniversario || p.id || index + 1),
          fechaInicio: inicio,
          fechaFin: fin,
          fechaAcreditacion: acreditacion,
          diasOtorgados: Number(p.granted) || 0,
          vacaciones: (p.vacations || [])
            .filter(v => {
              const s = iso(v.start);
              const e = iso(v.end);
              return s && e && Number(v.days) > 0;
            })
            .map(v => {
              let vStart = iso(v.start);
              let vEnd = iso(v.end);
              if (vStart && vEnd && vStart > vEnd) {
                const tmp = vStart;
                vStart = vEnd;
                vEnd = tmp;
              }
              return {
                inicio: vStart,
                fin: vEnd,
                dias: Number(v.days) || 0,
                notas: v.notes || null
              };
            })
        };
      })
    };
  }

  /** Envia el payload al endpoint REST y devuelve la respuesta parseada. */
  function guardar(payload) {
    return window.Vac.postJson("/api/v1/importacion", payload)
      .then(async (response) => {
        let data = {};
        try {
          data = await response.json();
        } catch (e) {
          data = {};
        }
        if (!response.ok || data.ok === false) {
          throw new Error(data.error || "No se pudo guardar la importación.");
        }
        return data;
      });
  }

  Object.assign(Imp, {
    ImportacionApi: { construirPayload, guardar }
  });
})(window.Imp = window.Imp || {});
