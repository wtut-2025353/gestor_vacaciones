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

      var periodo = "2024–2025";
      var filas = filasFifo();
      for (var i = 0; i < filas.length; i++) {
        if (Number(filas[i].row.getAttribute("data-pendiente")) > 0) {
          periodo = filas[i].etiqueta;
          break;
        }
      }
      var tbody = document.querySelector(".record-table tbody");
      if (tbody) {
        var tr = document.createElement("tr");
        tr.innerHTML =
          "<td>" + Vac.formatDate(inicio.value) + " – " + Vac.formatDate(fin.value) + "</td>" +
          '<td class="num">' + formatear(estado.solicitados) + "</td>" +
          "<td>" + periodo + "</td>" +
          '<td><span class="doc-link">Reimprimir</span></td>';
        tbody.insertBefore(tr, tbody.firstElementChild);
      }
      Vac.toast("success", "Vacaciones registradas",
        "Se descontaron " + formatear(estado.solicitados) + " días y se generó el comprobante.");
      registrarForm.reset();
      if (inicio.value === "") inicio.value = "";
    });

    registrarForm.addEventListener("reset", function () {
      window.setTimeout(recalcular, 0);
    });
  }

  var confirmarSaldo = document.getElementById("confirmarSaldoNegativo");
  if (confirmarSaldo) {
    confirmarSaldo.addEventListener("click", function () {
      Vac.closeModal(confirmarSaldo);
      Vac.toast("success", "Saldo negativo confirmado",
        "El registro se guardó y el comprobante quedó disponible en el historial.");
      var tbody = document.querySelector(".record-table tbody");
      if (tbody && inicio && fin) {
        var tr = document.createElement("tr");
        tr.className = "record-row";
        tr.innerHTML =
          "<td>" + Vac.formatDate(inicio.value) + " – " + Vac.formatDate(fin.value) + "</td>" +
          '<td class="num">' + formatear(Number(dias.value) || 0) + "</td>" +
          "<td>2026–2027 (anticipado)</td>" +
          '<td><span class="doc-link">Reimprimir</span></td>';
        tbody.insertBefore(tr, tbody.firstElementChild);
      }
    });
  }

  var reglaForm = document.getElementById("reglaForm");
  if (reglaForm) {
    reglaForm.addEventListener("submit", function (event) {
      event.preventDefault();
      Vac.toast("success", "Regla individual guardada",
        "Los cambios aplican desde el próximo aniversario. Los periodos acreditados no se recalculan.");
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
      Vac.closeModal(confirmarBajaModal);
      Vac.toast("success", "Colaborador dado de baja",
        "El banco de días quedó congelado y el historial permanece para consulta.");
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
      Vac.toast("success", "Colaborador reactivado",
        "La acumulación inicia desde cero con la nueva fecha de ingreso.");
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
      Vac.closeModal(formAnular);
      Vac.toast("success", "Registro anulado",
        "Los días volvieron al periodo de origen y el comprobante quedó marcado como anulado.");
    });
  }

  recalcular();
});
