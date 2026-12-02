document.addEventListener("DOMContentLoaded", function () {
  var form = document.getElementById("umbralForm");
  if (!form) return;
  form.addEventListener("submit", function (event) {
    event.preventDefault();
    var input = document.getElementById("umbral");
    var value = Number(input.value);
    if (!value || value < 1 || value > 100) {
      input.classList.add("is-error");
      window.Vac.toast("warning", "Umbral inválido", "Ingresa un porcentaje entre 1 y 100.");
      return;
    }
    input.classList.remove("is-error");
    var boton = form.querySelector('button[type="submit"]');
    if (boton) boton.disabled = true;
    window.Vac.postForm("/dashboard/umbral", { umbral: value })
      .then(function (response) {
        if (!response.ok) throw new Error("No se pudo guardar el umbral");
        var actual = document.getElementById("umbralActual");
        if (actual) actual.textContent = value + " %";
        window.Vac.toast("success", "Ajustes guardados", "El umbral de alerta quedó en " + value + " %.");
      })
      .catch(function () {
        window.Vac.toast("error", "No se pudo guardar", "Revisa el umbral e inténtalo de nuevo.");
      })
      .finally(function () {
        if (boton) boton.disabled = false;
      });
  });
});
