/* Acumulado histórico: alcance de la consulta y exportaciones */
document.addEventListener("DOMContentLoaded", function () {
  var form = document.getElementById("alcanceForm");
  var desde = document.getElementById("desdeAnio");
  var hasta = document.getElementById("hastaAnio");
  var aplicar = document.getElementById("aplicarRango");
  if (!form) return;

  function modoRango() {
    var selected = form.querySelector('input[name="alcance"]:checked');
    return selected && selected.value === "rango";
  }

  function actualizarControles() {
    var rango = modoRango();
    if (desde) desde.disabled = !rango;
    if (hasta) hasta.disabled = !rango;
    if (aplicar) aplicar.disabled = !rango;
  }

  form.querySelectorAll('input[name="alcance"]').forEach(function (radio) {
    radio.addEventListener("change", actualizarControles);
  });

  form.addEventListener("submit", function (event) {
    event.preventDefault();
    if (!modoRango()) return;
    var d = Number(desde.value);
    var h = Number(hasta.value);
    if (d > h) {
      window.Vac.toast("warning", "Rango inválido", "El año inicial no puede ser mayor que el final.");
      return;
    }
    var tabla = document.getElementById("periodTable");
    var visibles = 0;
    if (tabla) {
      Array.prototype.slice.call(tabla.tBodies[0].rows).forEach(function (row) {
        var etiqueta = row.cells[0].textContent;
        var anios = etiqueta.match(/\d{4}/g) || [];
        var anio = anios.length ? Number(anios[anios.length - 1]) : 0;
        var dentro = anio === 0 || (anio >= d && anio <= h);
        row.classList.toggle("hidden", !dentro);
        if (dentro) visibles++;
      });
    }
    window.Vac.toast("success", "Rango aplicado",
      "Se muestran los periodos de " + d + " a " + h + " (" + visibles + " filas).");
  });

  actualizarControles();
});
