/* Página general */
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
    window.Vac.toast("success", "Ajustes guardados", "El umbral de alerta quedó en " + value + " %.");
  });
});
