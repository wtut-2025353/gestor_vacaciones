/* Registro con saldo negativo: recálculo y confirmación */
document.addEventListener("DOMContentLoaded", function () {
  var form = document.getElementById("saldoNegativoForm");
  if (!form) return;
  var inicio = document.getElementById("inicio");
  var fin = document.getElementById("fin");
  var dias = document.getElementById("dias");

  function recalcular() {
    var d = Vac.daysInclusive(inicio.value, fin.value);
    if (d > 0) dias.value = Vac.days(d);
  }

  inicio.addEventListener("change", recalcular);
  fin.addEventListener("change", recalcular);

  form.addEventListener("submit", function (event) {
    event.preventDefault();
    if (!inicio.value || !fin.value) {
      Vac.toast("warning", "Faltan fechas", "Indica la fecha de inicio y la fecha de fin.");
      return;
    }
    if (Vac.daysInclusive(inicio.value, fin.value) <= 0) {
      Vac.toast("error", "Rango inválido", "La fecha final debe ser posterior o igual al inicio.");
      return;
    }
    document.getElementById("modalSaldoValor").textContent = Vac.days(Number(dias.value) * -1);
    document.getElementById("modalSaldoDisponible").textContent = Vac.days(Number(dias.value) * -1);
    document.getElementById("modalSaldoRango").textContent =
      Vac.formatDate(inicio.value) + " – " + Vac.formatDate(fin.value);
    document.getElementById("modalSaldoDias").textContent = Vac.days(dias.value) + " días";
    Vac.openModal("modalSaldo");
  });

  var confirmar = document.getElementById("modalSaldo");
  if (confirmar) {
    confirmar.addEventListener("click", function (event) {
      var btn = event.target.closest(".btn-primary");
      if (!btn) return;
      event.preventDefault();
      Vac.closeModal(confirmar);
      Vac.toast("success", "Saldo negativo confirmado",
        "El registro se guardó y el comprobante quedó disponible en el historial.", 4000);
      window.setTimeout(function () {
        window.location.href = "/empleados/" + form.getAttribute("data-id");
      }, 900);
    });
  }
});
