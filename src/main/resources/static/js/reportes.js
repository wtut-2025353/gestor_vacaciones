/* Reportes / estadísticas — selección de alcance, autocompletado y validaciones */
(function () {
  "use strict";

  document.addEventListener("DOMContentLoaded", function () {
    var form = document.getElementById("reportForm");
    if (!form) return;
    var esc = window.Vac.escapeHtml;

    var tipoRadios = form.querySelectorAll('input[name="tipo"]');
    var periodoRadios = form.querySelectorAll('input[name="periodo"]');
    var personaInput = form.querySelector("#persona");
    var clearPersonaBtn = form.querySelector("#clearPersonaBtn");
    var resultsBox = document.getElementById("personaSearchResults");
    var empresa = form.querySelector("#empresa");
    var mes = form.querySelector("#mes");
    var personaField = personaInput ? personaInput.closest(".field") : null;
    var empresaField = empresa ? empresa.closest(".field") : null;
    var mesField = mes ? mes.closest(".field") : null;
    var list = window.SERVER_COLABORADORES || [];

    function paintRadios(radios) {
      radios.forEach(function (radio) {
        var card = radio.closest(".radio-card");
        if (card) card.classList.toggle("selected", radio.checked);
      });
    }

    function setTipo(nuevoTipo) {
      tipoRadios.forEach(function (r) {
        r.checked = r.value === nuevoTipo;
      });
      syncTipo();
    }

    function syncTipo() {
      var tipo = form.querySelector('input[name="tipo"]:checked')?.value || "GENERAL";
      var esPersona = tipo === "PERSONA";
      var esEmpresa = tipo === "EMPRESA";

      if (personaInput) {
        personaInput.disabled = !esPersona;
        personaInput.setAttribute("aria-disabled", String(!esPersona));
        personaInput.classList.remove("is-error");
        if (!esPersona) {
          if (resultsBox) resultsBox.style.display = "none";
          if (clearPersonaBtn) clearPersonaBtn.style.display = "none";
        } else if (clearPersonaBtn) {
          clearPersonaBtn.style.display = personaInput.value ? "flex" : "none";
        }
      }
      if (personaField) personaField.classList.toggle("is-disabled", !esPersona);

      if (empresa) {
        empresa.disabled = !esEmpresa;
        empresa.setAttribute("aria-disabled", String(!esEmpresa));
        empresa.classList.remove("is-error");
      }
      if (empresaField) empresaField.classList.toggle("is-disabled", !esEmpresa);

      paintRadios(tipoRadios);
    }

    function syncPeriodo() {
      var periodo = form.querySelector('input[name="periodo"]:checked')?.value || "MES";
      var usaMes = periodo === "MES";
      if (mes) {
        mes.disabled = !usaMes;
        mes.setAttribute("aria-disabled", String(!usaMes));
        mes.title = usaMes ? "" : "El año completo incluye todos los meses";
      }
      if (mesField) mesField.classList.toggle("is-disabled", !usaMes);
      paintRadios(periodoRadios);
    }

    tipoRadios.forEach(function (radio) { radio.addEventListener("change", syncTipo); });
    periodoRadios.forEach(function (radio) { radio.addEventListener("change", syncPeriodo); });

    // Al hacer clic en el campo deshabilitado, se activa el alcance correspondiente.
    if (personaField && personaInput) {
      personaField.addEventListener("click", function (e) {
        if (e.target.closest("#clearPersonaBtn")) return;
        var curTipo = form.querySelector('input[name="tipo"]:checked')?.value;
        if (curTipo !== "PERSONA") {
          setTipo("PERSONA");
          personaInput.disabled = false;
          personaInput.focus();
        }
      });
    }

    if (empresaField) {
      empresaField.addEventListener("click", function () {
        var curTipo = form.querySelector('input[name="tipo"]:checked')?.value;
        if (curTipo !== "EMPRESA") {
          setTipo("EMPRESA");
        }
      });
    }

    // Si el usuario escribe o hace foco en persona, activar automáticamente "Por persona"
    if (personaInput) {
      personaInput.addEventListener("focus", function () {
        var curTipo = form.querySelector('input[name="tipo"]:checked')?.value;
        if (curTipo !== "PERSONA") {
          setTipo("PERSONA");
          personaInput.disabled = false;
          personaInput.focus();
        }
        if (personaInput.value) renderMatches(personaInput.value);
      });
    }

    // Si el usuario selecciona una empresa, activar automáticamente "Por empresa"
    if (empresa) {
      empresa.addEventListener("change", function () {
        if (empresa.value) {
          setTipo("EMPRESA");
        }
      });
    }

    // ============================================================
    // BÚSQUEDA Y AUTOCOMPLETADO DE COLABORADORES
    // ============================================================
    function normalizar(str) {
      return (str || "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
    }

    function resaltarCoincidencias(textoOriginal, busqueda) {
      if (!textoOriginal || !busqueda) return esc(textoOriginal || "");
      var str = textoOriginal + "";
      var qTokens = normalizar(busqueda).trim().split(/\s+/).filter(Boolean);
      if (qTokens.length === 0) return esc(str);

      var normOriginal = normalizar(str);
      var intervals = [];

      qTokens.forEach(function (tok) {
        var start = 0;
        while (start < normOriginal.length) {
          var idx = normOriginal.indexOf(tok, start);
          if (idx === -1) break;
          intervals.push([idx, idx + tok.length]);
          start = idx + 1;
        }
      });

      if (intervals.length === 0) return esc(str);

      intervals.sort(function (a, b) { return a[0] - b[0]; });
      var merged = [];
      var cur = intervals[0];
      for (var i = 1; i < intervals.length; i++) {
        var next = intervals[i];
        if (next[0] <= cur[1]) {
          cur[1] = Math.max(cur[1], next[1]);
        } else {
          merged.push(cur);
          cur = next;
        }
      }
      merged.push(cur);

      var result = "";
      var lastIdx = 0;
      merged.forEach(function (interval) {
        result += esc(str.substring(lastIdx, interval[0]));
        result += '<mark class="search-highlight">' + esc(str.substring(interval[0], interval[1])) + '</mark>';
        lastIdx = interval[1];
      });
      result += esc(str.substring(lastIdx));
      return result;
    }

    function renderMatches(val) {
      if (!resultsBox) return;
      var rawQ = (val || "").trim();
      var qNorm = normalizar(rawQ);
      if (!qNorm) {
        resultsBox.style.display = "none";
        return;
      }
      var tokens = qNorm.split(/\s+/).filter(Boolean);

      var matches = list.filter(function (e) {
        var haystack = normalizar(
          (e.nombre || "") + " " +
          (e.departamento || "") + " " +
          (e.empresa || "") + " " +
          (e.puesto || "")
        );
        return tokens.every(function (t) { return haystack.indexOf(t) !== -1; });
      }).slice(0, 10);

      if (matches.length === 0) {
        resultsBox.innerHTML = '<div class="emp-search-empty">No se encontraron colaboradores coincidentes</div>';
      } else {
        resultsBox.innerHTML = matches.map(function (emp) {
          var initials = (emp.nombre || "E").split(" ").filter(Boolean).slice(0, 2).map(function (w) { return w[0].toUpperCase(); }).join("");
          var nombreResaltado = resaltarCoincidencias(emp.nombre, rawQ);
          var deptoResaltado = resaltarCoincidencias(emp.departamento || '—', rawQ);
          var empresaResaltada = resaltarCoincidencias(emp.empresa || '—', rawQ);

          var puestoHtml = "";
          if (emp.puesto) {
            var puestoNorm = normalizar(emp.puesto);
            var matchaPuesto = tokens.some(function (t) { return puestoNorm.indexOf(t) !== -1; });
            if (matchaPuesto) {
              var puestoResaltado = resaltarCoincidencias(emp.puesto, rawQ);
              puestoHtml = '<div class="emp-search-puesto">' + puestoResaltado + '</div>';
            }
          }

          return '<div class="emp-search-item" data-nombre="' + esc(emp.nombre) + '">' +
            '<div class="emp-search-avatar">' + esc(initials) + '</div>' +
            '<div class="emp-search-info">' +
            '<div class="emp-search-name">' + nombreResaltado + '</div>' +
            '<div class="emp-search-meta">' + deptoResaltado + ' · ' + empresaResaltada + '</div>' +
            puestoHtml +
            '</div>' +
            '</div>';
        }).join("");

        resultsBox.querySelectorAll(".emp-search-item").forEach(function (item) {
          item.addEventListener("mousedown", function (e) {
            e.preventDefault();
            personaInput.value = item.getAttribute("data-nombre");
            resultsBox.style.display = "none";
            if (clearPersonaBtn) clearPersonaBtn.style.display = "flex";
            setTipo("PERSONA");
            form.submit();
          });
        });
      }
      resultsBox.style.display = "block";
    }

    if (personaInput) {
      if (clearPersonaBtn) {
        if (personaInput.value) clearPersonaBtn.style.display = "flex";
        clearPersonaBtn.addEventListener("click", function (e) {
          e.preventDefault();
          personaInput.value = "";
          clearPersonaBtn.style.display = "none";
          if (resultsBox) resultsBox.style.display = "none";
          personaInput.focus();
        });
      }

      personaInput.addEventListener("input", function () {
        if (clearPersonaBtn) clearPersonaBtn.style.display = personaInput.value ? "flex" : "none";
        renderMatches(personaInput.value);
      });

      // Navegación con teclado
      personaInput.addEventListener("keydown", function (e) {
        if (!resultsBox || resultsBox.style.display === "none") return;
        var items = resultsBox.querySelectorAll(".emp-search-item");

        if (e.key === "ArrowDown") {
          e.preventDefault();
          if (items.length === 0) return;
          var cur = resultsBox.querySelector(".emp-search-item.kb-focus");
          var idx = Array.from(items).indexOf(cur);
          if (cur) cur.classList.remove("kb-focus");
          var next = items[idx + 1] !== undefined ? items[idx + 1] : items[0];
          if (next) { next.classList.add("kb-focus"); next.scrollIntoView({ block: "nearest" }); }

        } else if (e.key === "ArrowUp") {
          e.preventDefault();
          if (items.length === 0) return;
          var cur = resultsBox.querySelector(".emp-search-item.kb-focus");
          var idx = Array.from(items).indexOf(cur);
          if (cur) cur.classList.remove("kb-focus");
          var prev = idx > 0 ? items[idx - 1] : items[items.length - 1];
          if (prev) { prev.classList.add("kb-focus"); prev.scrollIntoView({ block: "nearest" }); }

        } else if (e.key === "Enter") {
          var cur = resultsBox.querySelector(".emp-search-item.kb-focus");
          if (cur) {
            e.preventDefault();
            cur.dispatchEvent(new MouseEvent("mousedown"));
          }

        } else if (e.key === "Escape") {
          resultsBox.style.display = "none";
          resultsBox.querySelectorAll(".emp-search-item.kb-focus").forEach(function (el) { el.classList.remove("kb-focus"); });
        }
      });
    }

    document.addEventListener("click", function (e) {
      if (resultsBox && personaInput && !personaInput.contains(e.target) && !resultsBox.contains(e.target)) {
        resultsBox.style.display = "none";
      }
    });

    // Validaciones de formulario
    form.addEventListener("submit", function (event) {
      var tipo = form.querySelector('input[name="tipo"]:checked')?.value || "GENERAL";
      if (tipo === "PERSONA" && !personaInput.value.trim()) {
        event.preventDefault();
        personaInput.classList.add("is-error");
        personaInput.focus();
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

    [personaInput, empresa].forEach(function (field) {
      if (!field) return;
      field.addEventListener("input", function () { field.classList.remove("is-error"); });
      field.addEventListener("change", function () { field.classList.remove("is-error"); });
    });

    syncTipo();
    syncPeriodo();
  });
})();
