/* Reportes / estadísticas — selección de alcance y validaciones */
(function () {
  "use strict";

  document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("reportForm");
    if (!form) return;

    const tipoRadios = form.querySelectorAll('input[name="tipo"]');
    const periodoRadios = form.querySelectorAll('input[name="periodo"]');
    const persona = form.querySelector("#persona");
    const empresa = form.querySelector("#empresa");
    const mes = form.querySelector("#mes");

    function paintRadios(radios) {
      radios.forEach((radio) => {
        const card = radio.closest(".radio-card");
        if (card) card.classList.toggle("selected", radio.checked);
      });
    }

    function syncTipo() {
      const tipo = form.querySelector('input[name="tipo"]:checked')?.value || "GENERAL";
      if (persona) {
        persona.disabled = tipo !== "PERSONA";
        if (tipo !== "PERSONA") persona.value = "";
      }
      if (empresa) {
        empresa.disabled = tipo !== "EMPRESA";
        if (tipo !== "EMPRESA") empresa.value = "";
      }
      if (persona) persona.required = tipo === "PERSONA";
      if (empresa) empresa.required = tipo === "EMPRESA";
      paintRadios(tipoRadios);
    }

    function syncPeriodo() {
      const periodo = form.querySelector('input[name="periodo"]:checked')?.value || "MES";
      if (mes) mes.disabled = periodo !== "MES";
      paintRadios(periodoRadios);
    }

    tipoRadios.forEach((radio) => radio.addEventListener("change", syncTipo));
    periodoRadios.forEach((radio) => radio.addEventListener("change", syncPeriodo));

    form.addEventListener("submit", function (event) {
      const tipo = form.querySelector('input[name="tipo"]:checked')?.value || "GENERAL";
      if (tipo === "PERSONA" && !persona.value.trim()) {
        event.preventDefault();
        persona.classList.add("is-error");
        persona.focus();
        window.Vac?.toast("warning", "Falta la persona", "Escribe un nombre o elige el alcance General.");
        return;
      }
      if (tipo === "EMPRESA" && !empresa.value) {
        event.preventDefault();
        empresa.classList.add("is-error");
        empresa.focus();
        window.Vac?.toast("warning", "Falta la empresa", "Selecciona una empresa o elige el alcance General.");
      }
    });

    [persona, empresa].forEach((field) => {
      if (!field) return;
      field.addEventListener("input", () => field.classList.remove("is-error"));
      field.addEventListener("change", () => field.classList.remove("is-error"));
    });

    syncTipo();
    syncPeriodo();
  });
})();
