// Payload y cliente HTTP del importador; las fechas se envían en ISO.
(function (Imp) {
  "use strict";

  const { $, $$, state } = Imp;

  /** Construye el payload del endpoint POST /api/v1/importacion. */
  function construirPayload() {
    const isManual = (state.mainMode === "new" && state.newMode === "manual");
    const periods = isManual ? state.manualPeriods : state.periods;
    const formNewEl = $("#formNew");
    const isNew = state.mainMode === "new" || state.employeeMode === "new" || (formNewEl && !formNewEl.hidden);
    const crearColaborador = isNew;

    const iso = (v) => Imp.normalizarFechaISO(v) || null;
    let emp = state.employee || {};

    if (isNew) {
      const nom = ($("#newName")?.value || "").trim() || (emp.nombre || "").trim();
      const ing = $("#newIngreso")?.value || emp.ingreso || "";
      const empresa = ($("#newCompany")?.value || "").trim() || (emp.empresa || "").trim();
      const departamento = ($("#newDept")?.value || "").trim() || (emp.departamento || "").trim();
      const puesto = ($("#newPuesto")?.value || "").trim() || (emp.puesto || "").trim();

      if (!nom) {
        throw new Error("Ingresa el nombre completo del colaborador.");
      }
      if (!empresa) {
        throw new Error("Selecciona la empresa del colaborador.");
      }
      if (!departamento) {
        throw new Error("Ingresa o selecciona el departamento del colaborador.");
      }
      if (!puesto) {
        throw new Error("Ingresa o selecciona el puesto del colaborador.");
      }
      if (!ing || !iso(ing)) {
        throw new Error("Ingresa una fecha de ingreso válida para el colaborador.");
      }

      emp = {
        id: null,
        nombre: nom,
        correo: $("#newEmail")?.value?.trim() || (emp.correo || "").trim(),
        telefono: $("#newPhone")?.value?.trim() || (emp.telefono || "").trim(),
        empresa: empresa,
        departamento: departamento,
        puesto: puesto,
        ingreso: ing,
        reglaBase: Number($("#newBase")?.value) || Number(emp.reglaBase) || 15,
        reglaIncremento: Number($("#newIncremento")?.value) || Number(emp.reglaIncremento) || 0,
        reglaTope: Number($("#newTope")?.value) || Number(emp.reglaTope) || 0,
        reglaDesdeAniversario: Number($("#newDesdeN")?.value) || Number(emp.reglaDesdeAniversario) || 0,
        mesesDerechoVacaciones: Number($("#newMesesDerecho")?.value) || Number(emp.mesesDerechoVacaciones) || 12
      };
      state.employee = emp;
    } else {
      if (!emp.id || !emp.nombre) {
        throw new Error("Selecciona un colaborador del directorio antes de continuar.");
      }
      const empresaEdit = ($("#existingEmpresa")?.value || "").trim() || (emp.empresa || "").trim();
      const deptoEdit = ($("#existingDepartamento")?.value || "").trim() || (emp.departamento || "").trim();
      const ingresoEdit = ($("#existingIngresoVal")?.value || "").trim() || emp.ingreso || "";
      if (!empresaEdit || !deptoEdit || !emp.puesto) {
        throw new Error("El colaborador seleccionado debe tener empresa, departamento y puesto completos.");
      }
      emp = {
        ...emp,
        correo: ($("#existingEmail")?.value ?? emp.correo ?? "").trim(),
        telefono: ($("#existingPhone")?.value ?? emp.telefono ?? "").trim(),
        empresa: empresaEdit,
        departamento: deptoEdit,
        ingreso: ingresoEdit,
        reglaBase: $("#existingRuleBase")?.value !== "" ? Number($("#existingRuleBase").value) : (Number(emp.reglaBase) || 15),
        reglaIncremento: $("#existingRuleIncremento")?.value !== "" ? Number($("#existingRuleIncremento").value) : (Number(emp.reglaIncremento) || 0),
        reglaTope: $("#existingRuleTope")?.value !== "" ? Number($("#existingRuleTope").value) : (Number(emp.reglaTope) || 0),
        reglaDesdeAniversario: $("#existingRuleDesde")?.value !== "" ? Number($("#existingRuleDesde").value) : (Number(emp.reglaDesdeAniversario) || 0)
      };
      state.employee = emp;
    }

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
      periodosAEliminar: crearColaborador ? [] : (state.deletedPeriodIds || []),
      registrosAEliminar: crearColaborador ? [] : (state.deletedRegistroIds || []),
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
        const contentType = response.headers.get("content-type") || "";

        // Si el servidor devolvió HTML (ej. redirección a login por sesión expirada)
        if (!contentType.includes("application/json")) {
          if (response.url && response.url.includes("/login")) {
            throw new Error("Tu sesión ha expirado. Recarga la página e inicia sesión de nuevo.");
          }
          throw new Error("Respuesta inesperada del servidor (HTTP " + response.status + "). Verifica que tu sesión esté activa.");
        }

        let data = {};
        try {
          data = await response.json();
        } catch (e) {
          throw new Error("No se pudo leer la respuesta del servidor. Inténtalo de nuevo.");
        }

        if (!response.ok || data.ok === false) {
          throw new Error(data.error || "El servidor rechazó la importación (HTTP " + response.status + ").");
        }
        return data;
      })
      .catch((err) => {
        // Red caída o fetch bloqueado
        if (err.name === "TypeError" && err.message.includes("fetch")) {
          throw new Error("No se pudo conectar con el servidor. Verifica que la aplicación esté corriendo.");
        }
        throw err;
      });
  }

  Object.assign(Imp, {
    ImportacionApi: { construirPayload, guardar }
  });
})(window.Imp = window.Imp || {});
