/* Ficha de empleado: cálculo de días, distribución FIFO y acciones */
document.addEventListener("DOMContentLoaded", function () {
  var inicio = document.getElementById("inicio");
  var fin = document.getElementById("fin");
  var dias = document.getElementById("dias");
  var regreso = document.getElementById("regreso");
  var notas = document.getElementById("notas");
  var fifoTable = document.getElementById("fifoTable");

  var validAlert = document.getElementById("validAlert");
  var excedeAlert = document.getElementById("excedeAlert");
  var excedeTitle = document.getElementById("excedeTitle");
  var excedeText = document.getElementById("excedeText");
  var diasHint = document.getElementById("diasHint");
  var fifoTotal = document.getElementById("fifoTotal");

  function filasFifo() {
    if (!fifoTable || !fifoTable.tBodies[0]) return [];
    return Array.prototype.slice.call(fifoTable.tBodies[0].rows).map(function (row) {
      return {
        row: row,
        pendiente: Number(row.getAttribute("data-pendiente")) || 0,
        etiqueta: row.getAttribute("data-etiqueta") || "",
        celda: row.querySelector("[data-pendiente-cell]"),
      };
    });
  }

  function disponibleTotal() {
    return filasFifo().reduce(function (total, f) {
      return total + f.pendiente;
    }, 0);
  }

  function formatear(n) {
    return Number.isInteger(n) ? String(n) : String(Math.round(n * 100) / 100);
  }

  function recalcular() {
    if (!inicio || !fin) return;

    if (!inicio.value || !fin.value) {
      if (diasHint) {
        diasHint.textContent = "Selecciona las fechas de inicio y fin para calcular los días automáticamente.";
      }
      if (validAlert) validAlert.classList.add("hidden");
      if (excedeAlert) excedeAlert.classList.add("hidden");
      if (fifoTotal) fifoTotal.textContent = "Sin días solicitados";
      return;
    }

    var d = Vac.daysInclusive(inicio.value, fin.value);
    if (d > 0) {
      if (dias) dias.value = formatear(d);
      if (regreso) regreso.value = Vac.addDays(fin.value, 1);
      if (diasHint) {
        diasHint.textContent = d + " días sugeridos automáticamente · rango inclusive · editable.";
      }
    } else if (diasHint && inicio.value && fin.value) {
      diasHint.textContent = "La fecha final debe ser posterior o igual a la fecha de inicio.";
    }

    var solicitados = Number(dias ? dias.value : 0) || 0;
    var disponibles = disponibleTotal();
    var restante = solicitados;
    var reparto = [];

    filasFifo().forEach(function (f) {
      var aplicado = Math.min(Math.max(0, f.pendiente), restante);
      restante = Math.round((restante - aplicado) * 100) / 100;
      var nuevoPendiente = f.pendiente - aplicado;
      
      if (f.celda) {
        if (solicitados > 0 && aplicado > 0) {
          f.celda.innerHTML = `<span class="fifo-badge-deduct">-${formatear(aplicado)}</span> <strong class="fifo-rem-val">${formatear(nuevoPendiente)}</strong>`;
          f.row.classList.add("fifo-row-active");
        } else {
          f.celda.textContent = formatear(f.pendiente);
          f.row.classList.remove("fifo-row-active");
        }
      }
      if (aplicado > 0) reparto.push(formatear(aplicado) + " de " + f.etiqueta);
    });

    if (fifoTotal) {
      fifoTotal.textContent = solicitados > 0
        ? "Solicitados: " + formatear(solicitados) + " días · " +
          (reparto.length ? reparto.join(" + ") : "sin consumo de periodos")
        : "Sin días solicitados";
    }

    var excede = restante > 0;
    if (validAlert) validAlert.classList.toggle("hidden", excede || solicitados <= 0);
    if (excedeAlert) excedeAlert.classList.toggle("hidden", !excede);
    if (excede && excedeTitle && excedeText) {
      excedeTitle.textContent = "La solicitud excede el saldo disponible por " + formatear(restante) + " días";
      excedeText.textContent =
        "El saldo disponible es " + formatear(disponibles) + " días. Puedes continuar: antes de registrar se " +
        "pedirá confirmación del saldo negativo de " + formatear(disponibles - solicitados) + " días.";
    }

    return {
      solicitados: solicitados,
      disponibles: disponibles,
      restante: restante,
      negativo: disponibles - solicitados,
    };
  }

  [inicio, fin].forEach(function (input) {
    if (input) input.addEventListener("change", recalcular);
  });
  if (dias) dias.addEventListener("input", recalcular);

  var registrarForm = document.getElementById("registrarForm");

  function registrarVacaciones(confirmarNegativo) {
    if (!registrarForm || !inicio || !fin) return;
    var url = registrarForm.getAttribute("data-url");
    if (!url) return;
    Vac.postForm(url, {
      inicio: inicio.value,
      fin: fin.value,
      dias: dias ? dias.value : "0",
      notas: notas ? notas.value : "",
      confirmarNegativo: confirmarNegativo ? "true" : "false"
    }).then(function (response) {
      if (response.ok || response.redirected) {
        window.location.reload();
      } else {
        Vac.toast("error", "No se pudo registrar", "Revisa los datos e inténtalo de nuevo.");
      }
    }).catch(function () {
      Vac.toast("error", "Error de conexión", "No se pudo guardar el registro de vacaciones.");
    });
  }

  if (registrarForm) {
    registrarForm.addEventListener("submit", function (event) {
      event.preventDefault();
      var estado = recalcular();
      if (!inicio.value || !fin.value) {
        Vac.toast("warning", "Faltan fechas", "Indica la fecha de inicio y la fecha de fin.");
        return;
      }
      if (Vac.daysInclusive(inicio.value, fin.value) <= 0) {
        Vac.toast("error", "Rango de fechas inválido", "La fecha final debe ser posterior o igual al inicio.");
        return;
      }
      if (estado.solicitados <= 0) {
        Vac.toast("warning", "Días inválidos", "Los días a descontar deben ser mayores que cero.");
        return;
      }
      if (estado.restante > 0) {
        document.getElementById("modalSaldoValor").textContent = formatear(estado.negativo);
        document.getElementById("modalSaldoDisponible").textContent = formatear(estado.negativo);
        document.getElementById("modalSaldoRango").textContent =
          Vac.formatDate(inicio.value) + " – " + Vac.formatDate(fin.value);
        document.getElementById("modalSaldoDias").textContent = formatear(estado.solicitados) + " días";
        Vac.openModal("modalSaldo");
        return;
      }

      registrarVacaciones(false);
    });

    registrarForm.addEventListener("reset", function () {
      window.setTimeout(recalcular, 0);
    });
  }

  var confirmarSaldo = document.getElementById("confirmarSaldoNegativo");
  if (confirmarSaldo) {
    confirmarSaldo.addEventListener("click", function () {
      Vac.closeModal(confirmarSaldo);
      registrarVacaciones(true);
    });
  }

  var reglaForm = document.getElementById("reglaForm");
  if (reglaForm) {
    reglaForm.addEventListener("submit", function (event) {
      event.preventDefault();
      var url = reglaForm.getAttribute("data-url");
      if (!url) return;
      var base = document.getElementById("base");
      var incremento = document.getElementById("incremento");
      var tope = document.getElementById("tope");
      var desde = document.getElementById("desde");
      Vac.postForm(url, {
        diasBase: base ? base.value : "",
        incrementoAnual: incremento ? incremento.value : "",
        topeMaximo: tope ? tope.value : "",
        desdeAniversario: desde ? desde.value : ""
      }).then(function (response) {
        if (response.ok || response.redirected) window.location.reload();
      }).catch(function () {
        Vac.toast("error", "Error de conexión", "No se pudo guardar la regla individual.");
      });
    });
  }

  var bajaForm = document.getElementById("bajaForm");
  if (bajaForm) {
    bajaForm.addEventListener("submit", function (event) {
      event.preventDefault();
      var fecha = document.getElementById("fechaBaja");
      if (!fecha.value) {
        fecha.classList.add("is-error");
        Vac.toast("warning", "Fecha requerida", "Indica la fecha de baja del colaborador.");
        return;
      }
      document.getElementById("bajaFechaModal").value = fecha.value;
      Vac.openModal("modalBaja");
    });
  }

  var confirmarBajaModal = document.getElementById("confirmarBajaModal");
  if (confirmarBajaModal) {
    confirmarBajaModal.addEventListener("click", function () {
      if (!bajaForm) return;
      var url = bajaForm.getAttribute("data-url");
      var motivo = document.getElementById("motivoBaja");
      var notas = document.getElementById("notasBaja");
      var fecha = document.getElementById("fechaBaja");
      Vac.closeModal(confirmarBajaModal);
      if (!url) return;
      Vac.postForm(url, {
        motivo: motivo ? motivo.value : "Renuncia / despido",
        fecha: fecha ? fecha.value : "",
        notas: notas ? notas.value : ""
      }).then(function (response) {
        if (response.ok || response.redirected) window.location.reload();
      }).catch(function () {
        Vac.toast("error", "Error de conexión", "No se pudo registrar la baja.");
      });
    });
  }

  var reactivarForm = document.getElementById("reactivarForm");
  if (reactivarForm) {
    reactivarForm.addEventListener("submit", function (event) {
      event.preventDefault();
      var fecha = document.getElementById("nuevoIngreso");
      if (!fecha.value) {
        fecha.classList.add("is-error");
        Vac.toast("warning", "Fecha requerida", "Indica la nueva fecha de ingreso.");
        return;
      }
      var url = reactivarForm.getAttribute("data-url");
      if (!url) return;
      Vac.postForm(url, { nuevoIngreso: fecha.value }).then(function (response) {
        if (response.ok || response.redirected) window.location.reload();
      }).catch(function () {
        Vac.toast("error", "Error de conexión", "No se pudo reactivar al colaborador.");
      });
    });
  }

  /* Anular: validación local del formulario del overlay */
  var formAnular = document.querySelector("#modalAnular form");
  if (formAnular) {
    formAnular.addEventListener("submit", function (event) {
      event.preventDefault();
      var motivo = formAnular.querySelector("#motivoAnulacion");
      if (!motivo.value.trim()) {
        motivo.classList.add("is-error");
        Vac.toast("error", "El motivo es obligatorio", "Escribe una explicación antes de anular el registro.");
        motivo.focus();
        return;
      }
      motivo.classList.remove("is-error");
      var registroId = formAnular.querySelector('input[name="registroId"]');
      Vac.postForm(formAnular.getAttribute("action"), {
        registroId: registroId ? registroId.value : "",
        motivo: motivo.value
      }).then(function (response) {
        if (response.ok || response.redirected) window.location.reload();
      }).catch(function () {
        Vac.toast("error", "Error de conexión", "No se pudo anular el registro.");
      });
    });
  }

  recalcular();
});
