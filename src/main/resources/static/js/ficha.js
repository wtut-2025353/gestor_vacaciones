// Ficha de empleado: cálculo de días, distribución FIFO y acciones.
document.addEventListener("DOMContentLoaded", function () {
  var inicio = document.getElementById("inicio");
  var fin = document.getElementById("fin");
  var dias = document.getElementById("dias");
  var regreso = document.getElementById("regreso");
  var regresoEditado = false;
  var diasModificadoManualmente = false;
  var notas = document.getElementById("notas");
  var fifoTable = document.getElementById("fifoTable");

  var validAlert = document.getElementById("validAlert");
  var excedeAlert = document.getElementById("excedeAlert");
  var excedeTitle = document.getElementById("excedeTitle");
  var excedeText = document.getElementById("excedeText");
  var diasHint = document.getElementById("diasHint");
  var fifoTotal = document.getElementById("fifoTotal");
  var overlapAlert = document.getElementById("overlapAlert");
  var overlapPct = document.getElementById("overlapPct");
  var overlapCoinciden = document.getElementById("overlapCoinciden");
  var overlapActivos = document.getElementById("overlapActivos");
  var overlapRequest = 0;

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

  function sugerirDiasDesdeFechas() {
    if (!inicio || !fin) return;
    if (!inicio.value || !fin.value) {
      if (diasHint) {
        diasHint.textContent = "Selecciona las fechas de inicio y fin para calcular los días automáticamente.";
        diasHint.style.color = "";
      }
      return;
    }
    var d = Vac.daysInclusive(inicio.value, fin.value);
    if (d > 0) {
      if (dias) dias.value = formatear(d);
      diasModificadoManualmente = false;
      if (regreso && !regresoEditado) regreso.value = Vac.addDays(fin.value, 1);
      if (diasHint) {
        diasHint.textContent = d + " días sugeridos automáticamente · rango inclusive · editable (0.5, 1, 1.5, etc.).";
        diasHint.style.color = "";
      }
    } else if (diasHint) {
      diasHint.textContent = "La fecha final debe ser posterior o igual a la fecha de inicio.";
      diasHint.style.color = "var(--error-text, #dc2626)";
    }
  }

  function actualizarCoincidenciaDepartamental() {
    if (!overlapAlert || !inicio || !fin) return;
    if (!inicio.value || !fin.value) {
      overlapAlert.classList.add("hidden");
      return;
    }
    var url = overlapAlert.getAttribute("data-url");
    if (!url) return;
    var requestId = ++overlapRequest;
    var params = new URLSearchParams({ inicio: inicio.value, fin: fin.value });
    fetch(url + "?" + params.toString(), {
      credentials: "same-origin",
      headers: { "Accept": "application/json" }
    }).then(function (response) {
      if (!response.ok) throw new Error("No se pudo consultar la coincidencia");
      return response.json();
    }).then(function (data) {
      if (requestId !== overlapRequest) return;
      if (overlapPct) overlapPct.textContent = data.porcentaje;
      if (overlapCoinciden) overlapCoinciden.textContent = data.coinciden;
      if (overlapActivos) overlapActivos.textContent = data.activos;
      overlapAlert.classList.toggle("hidden", !data.alerta);
    }).catch(function () {
      if (requestId !== overlapRequest) return;
      overlapAlert.classList.add("hidden");
    });
  }

  function recalcular() {
    if (!inicio || !fin) return { solicitados: 0, disponibles: 0, restante: 0, negativo: 0, esMultiploMedio: true };

    if (!inicio.value || !fin.value) {
      if (diasHint) {
        diasHint.textContent = "Selecciona las fechas de inicio y fin para calcular los días automáticamente.";
        diasHint.style.color = "";
      }
      if (validAlert) validAlert.classList.add("hidden");
      if (excedeAlert) excedeAlert.classList.add("hidden");
      if (fifoTotal) fifoTotal.textContent = "Sin días solicitados";
      return { solicitados: 0, disponibles: 0, restante: 0, negativo: 0, esMultiploMedio: true };
    }

    var solicitados = Number(dias ? dias.value : 0) || 0;
    var esMultiploMedio = Math.abs((solicitados * 2) - Math.round(solicitados * 2)) < 1e-6;

    if (diasHint) {
      if (solicitados > 0 && !esMultiploMedio) {
        diasHint.textContent = "⚠️ Solo se permiten días enteros o medios días (0.5, 1, 1.5, 2, 2.5, etc.).";
        diasHint.style.color = "var(--error-text, #dc2626)";
      } else {
        diasHint.style.color = "";
        if (diasModificadoManualmente) {
          diasHint.textContent = solicitados + " días configurados manualmente (admite medios días: 0.5, 1, 1.5, etc.).";
        }
      }
    }

    var disponibles = disponibleTotal();
    var restante = solicitados;
    var reparto = [];

    filasFifo().forEach(function (f) {
      var aplicado = Math.min(Math.max(0, f.pendiente), restante);
      restante = Math.round((restante - aplicado) * 100) / 100;
      var nuevoPendiente = Math.round((f.pendiente - aplicado) * 100) / 100;
      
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
      esMultiploMedio: esMultiploMedio
    };
  }

  [inicio, fin].forEach(function (input) {
    if (input) input.addEventListener("change", function () {
      sugerirDiasDesdeFechas();
      recalcular();
      actualizarCoincidenciaDepartamental();
    });
  });
  if (dias) {
    dias.addEventListener("input", function () {
      diasModificadoManualmente = true;
      recalcular();
    });
    dias.addEventListener("change", function () {
      diasModificadoManualmente = true;
      recalcular();
    });
  }
  if (regreso) {
    regreso.addEventListener("input", function () {
      regresoEditado = true;
    });
    regreso.addEventListener("change", function () {
      regresoEditado = true;
    });
  }

  var registrarForm = document.getElementById("registrarForm");

  function registrarVacaciones(confirmarNegativo) {
    if (!registrarForm || !inicio || !fin) return;
    var url = registrarForm.getAttribute("data-url");
    if (!url) return;
    Vac.postForm(url, {
      inicio: inicio.value,
      fin: fin.value,
      fechaRegreso: regreso ? regreso.value : "",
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
      if (!estado.esMultiploMedio) {
        Vac.toast("error", "Días no permitidos", "Solo se permiten días enteros o medios días (ej: 0.5, 1, 1.5, 2, 2.5).");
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
      regresoEditado = false;
      window.setTimeout(function () {
        recalcular();
        actualizarCoincidenciaDepartamental();
      }, 0);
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
        diasBase: base ? base.value : "15",
        incrementoAnual: incremento ? incremento.value : "0",
        topeMaximo: tope ? tope.value : "0",
        desdeAniversario: desde ? desde.value : "0"
      }).then(function (response) {
        if (response.ok || response.redirected) {
          Vac.toast("success", "Regla guardada", "La regla individual ha sido actualizada.");
          setTimeout(function () {
            window.location.href = window.location.pathname;
          }, 400);
        } else {
          Vac.toast("error", "Error", "No se pudo guardar la regla individual.");
        }
      }).catch(function () {
        Vac.toast("error", "Error de conexión", "No se pudo guardar la regla individual.");
      });
    });
  }

  function validarFechaBaja(input) {
    if (!input || !input.value) {
      if (input) input.classList.add("is-error");
      Vac.toast("warning", "Fecha requerida", "Indica la fecha de baja del colaborador.");
      if (input) input.focus();
      return false;
    }
    var partes = input.value.split("-");
    var year = parseInt(partes[0], 10);
    if (isNaN(year) || year < 1970 || year > 2099) {
      input.classList.add("is-error");
      Vac.toast("error", "Año inválido", "El año debe estar entre 1970 y 2099.");
      input.focus();
      return false;
    }
    if (input.min && input.value < input.min) {
      input.classList.add("is-error");
      Vac.toast("error", "Fecha inválida", "La fecha de baja no puede ser anterior a la fecha de ingreso (" + input.min + ").");
      input.focus();
      return false;
    }
    input.classList.remove("is-error");
    return true;
  }

  var bajaForm = document.getElementById("bajaForm");
  if (bajaForm) {
    bajaForm.addEventListener("submit", function (event) {
      event.preventDefault();
      var motivo = document.getElementById("motivoBaja");
      var fecha = document.getElementById("fechaBaja");
      if (!motivo || !motivo.value.trim()) {
        if (motivo) motivo.classList.add("is-error");
        Vac.toast("warning", "Motivo requerido", "Escribe el motivo de la baja.");
        if (motivo) motivo.focus();
        return;
      }
      if (motivo) motivo.classList.remove("is-error");
      if (!validarFechaBaja(fecha)) return;

      var modalMotivo = document.getElementById("bajaMotivoModal");
      if (modalMotivo) {
        modalMotivo.value = motivo.value.trim();
        modalMotivo.readOnly = true;
      }
      var modalFecha = document.getElementById("bajaFechaModal");
      if (modalFecha) {
        modalFecha.value = fecha.value;
        modalFecha.readOnly = true;
        modalFecha.style.pointerEvents = "none";
        modalFecha.style.background = "#f1f5f9";
      }
      Vac.openModal("modalBaja");
    });
  }

  var confirmarBajaModal = document.getElementById("confirmarBajaModal");
  if (confirmarBajaModal) {
    confirmarBajaModal.addEventListener("click", function () {
      var modalMotivo = document.getElementById("bajaMotivoModal");
      var modalFecha = document.getElementById("bajaFechaModal");
      var formMotivo = document.getElementById("motivoBaja");
      var formFecha = document.getElementById("fechaBaja");
      var formNotas = document.getElementById("notasBaja");

      var motivoFinal = (modalMotivo && modalMotivo.value.trim()) ? modalMotivo.value.trim() : (formMotivo ? formMotivo.value.trim() : "Renuncia voluntaria");
      var fechaInput = (modalFecha && modalFecha.value) ? modalFecha : formFecha;

      if (!validarFechaBaja(fechaInput)) return;

      var url = bajaForm ? bajaForm.getAttribute("data-url") : (window.location.pathname + "/baja");
      Vac.closeModal(confirmarBajaModal);
      Vac.postForm(url, {
        motivo: motivoFinal,
        fecha: fechaInput.value,
        notas: formNotas ? formNotas.value : ""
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
      if (!fecha || !fecha.value) {
        if (fecha) fecha.classList.add("is-error");
        Vac.toast("warning", "Fecha requerida", "Indica la nueva fecha de ingreso.");
        if (fecha) fecha.focus();
        return;
      }
      var partes = fecha.value.split("-");
      var year = parseInt(partes[0], 10);
      if (isNaN(year) || year < 1970 || year > 2099) {
        fecha.classList.add("is-error");
        Vac.toast("error", "Año inválido", "El año debe estar entre 1970 y 2099.");
        fecha.focus();
        return;
      }
      if (fecha.min && fecha.value < fecha.min) {
        fecha.classList.add("is-error");
        Vac.toast("error", "Fecha inválida", "La fecha de reingreso no puede ser anterior a la baja (" + fecha.min + ").");
        fecha.focus();
        return;
      }
      fecha.classList.remove("is-error");

      var url = reactivarForm.getAttribute("data-url") || (window.location.pathname + "/reactivar");
      Vac.postForm(url, { nuevoIngreso: fecha.value })
        .then(function (response) {
          if (response.ok || response.redirected) {
            Vac.toast("success", "Colaborador reactivado", "El colaborador vuelve a estar activo.");
            setTimeout(function () {
              window.location.reload();
            }, 350);
          } else {
            Vac.toast("error", "Error", "No se pudo reactivar al colaborador.");
          }
        })
        .catch(function () {
          Vac.toast("error", "Error de conexión", "No se pudo reactivar al colaborador.");
        });
    });
  }

  document.querySelectorAll(".btn-anular-vacacion").forEach(function (btn) {
    btn.addEventListener("click", function () {
      var regId = this.getAttribute("data-registro-id");
      var rango = this.getAttribute("data-rango");
      var dias = this.getAttribute("data-dias");
      var periodo = this.getAttribute("data-periodo");

      var modal = document.getElementById("modalAnular");
      if (modal) {
        var inputId = modal.querySelector('input[name="registroId"]');
        if (inputId) inputId.value = regId;
        var rRange = document.getElementById("modalAnularRango");
        if (rRange) rRange.textContent = rango;
        var rDias = document.getElementById("modalAnularDias");
        if (rDias) rDias.textContent = dias + " días";
        var rPeriodo = document.getElementById("modalAnularPeriodo");
        if (rPeriodo) rPeriodo.textContent = periodo;
        var motivoInput = modal.querySelector("#motivoAnulacion");
        if (motivoInput) {
          motivoInput.value = "";
          motivoInput.classList.remove("is-error");
        }
        Vac.openModal("modalAnular");
      }
    });
  });

  var formAnular = document.querySelector("#modalAnular form");
  if (formAnular) {
    formAnular.addEventListener("submit", function (event) {
      event.preventDefault();
      var motivo = formAnular.querySelector("#motivoAnulacion");
      if (!motivo || !motivo.value.trim()) {
        if (motivo) motivo.classList.add("is-error");
        Vac.toast("error", "El motivo es obligatorio", "Escribe una explicación antes de anular el registro.");
        if (motivo) motivo.focus();
        return;
      }
      motivo.classList.remove("is-error");
      var registroId = formAnular.querySelector('input[name="registroId"]');
      if (!registroId || !registroId.value) {
        Vac.toast("error", "Error", "No se identificó el registro a anular.");
        return;
      }
      Vac.postForm(formAnular.getAttribute("action"), {
        registroId: registroId.value,
        motivo: motivo.value.trim()
      }).then(function (response) {
        if (response.ok || response.redirected) window.location.reload();
      }).catch(function () {
        Vac.toast("error", "Error de conexión", "No se pudo anular el registro.");
      });
    });
  }

  recalcular();
});
