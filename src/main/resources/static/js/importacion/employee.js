/* ==========================================================================
 * importacion/employee.js — Ficha resumen del colaborador existente y
 * buscador inteligente (optimizado para 1,200+ registros).
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $, state } = Imp;

  // -------------------------------------------------------------
  // FICHA RESUMEN DE COLABORADOR EXISTENTE
  // -------------------------------------------------------------
  function limpiarFichaExistente() {
    state.employee = {
      id: null,
      nombre: "",
      empresa: "",
      departamento: "",
      puesto: "",
      ingreso: "",
      correo: "",
      telefono: "",
      reglaBase: 15,
      reglaIncremento: 0,
      reglaTope: 0,
      reglaDesdeAniversario: 0,
      mesesDerechoVacaciones: 12
    };

    const box = $("#existingEmpPreview");
    if (box) {
      box.innerHTML = `
        <div class="prev-item">
          <strong>Sin selección</strong>
          <span>Busca y selecciona un colaborador del directorio para continuar.</span>
        </div>
      `;
    }

    const formExisting = $("#formExisting");
    if (formExisting) {
      formExisting.querySelectorAll("input").forEach(input => { input.value = ""; });
    }

    const hint = $("#existingLinkedHint");
    if (hint) hint.textContent = "Selecciona un colaborador del directorio.";
  }

  function actualizarFichaExistente(empId) {
    const list = window.SERVER_COLABORADORES || [];
    const emp = list.find(e => String(e.id) === String(empId));

    if (!emp) {
      limpiarFichaExistente();
      return;
    }

    state.employee = { ...emp };
    const box = $("#existingEmpPreview");
    if (!box) return;

    box.innerHTML = `
      <div class="prev-item">
        <strong>Puesto</strong>
        <span>${emp.puesto || '—'}</span>
      </div>
      <div class="prev-item">
        <strong>Departamento</strong>
        <span>${emp.departamento || '—'}</span>
      </div>
      <div class="prev-item">
        <strong>Empresa</strong>
        <span>${emp.empresa || '—'}</span>
      </div>
      <div class="prev-item">
        <strong>Fecha de ingreso</strong>
        <span>${emp.ingreso || '—'}</span>
      </div>
      <div class="prev-item">
        <strong>Regla individual</strong>
        <span>${emp.reglaBase} días base · +${emp.reglaIncremento}/año (aniv. ${emp.reglaDesdeAniversario}) · tope ${emp.reglaTope}</span>
      </div>
    `;

    const existingSearch = $("#existingSearch");
    if (existingSearch) existingSearch.value = emp.nombre;
    const detectedName = $("#detectedName");
    if (detectedName) detectedName.value = emp.nombre;

    const setValue = (selector, value) => {
      const input = $(selector);
      if (input) input.value = value ?? "";
    };
    setValue("#existingEmail", emp.correo);
    setValue("#existingPhone", emp.telefono);
    setValue("#existingEmpresa", emp.empresa);
    setValue("#existingDepartamento", emp.departamento);
    setValue("#existingIngresoVal", emp.ingreso);
    setValue("#existingRuleBase", emp.reglaBase);
    setValue("#existingRuleIncremento", emp.reglaIncremento);
    setValue("#existingRuleTope", emp.reglaTope);
    setValue("#existingRuleDesde", emp.reglaDesdeAniversario);

    const hint = $("#existingLinkedHint");
    if (hint) hint.textContent = "✓ Vinculado a " + emp.nombre;
  }

  // -------------------------------------------------------------
  // BUSCADOR INTELIGENTE DE COLABORADORES (optimizado para 1,200+ registros)
  // -------------------------------------------------------------
  function initSearchableEmployee() {
    const searchInput = $("#existingEmpSearchInput");
    const resultsBox = $("#empSearchResults");
    const hiddenSelect = $("#existingEmpSelect");
    const clearBtn = $("#clearEmpSearchBtn");
    if (!searchInput || !resultsBox || !hiddenSelect) return;

    const list = window.SERVER_COLABORADORES || [];
    let highlightedIndex = -1;

    // No preseleccionar ningún colaborador: el usuario debe elegir explícitamente
    // para evitar guardar con el nombre incorrecto por defecto

    function normalizar(str) {
      return (str || "")
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase();
    }

    function resaltarCoincidencias(textoOriginal, busqueda) {
      if (!textoOriginal || !busqueda) return textoOriginal || "";
      const str = textoOriginal + "";
      const qTokens = normalizar(busqueda).trim().split(/\s+/).filter(Boolean);
      if (qTokens.length === 0) return str;

      const normStr = normalizar(str);
      const intervals = [];

      qTokens.forEach(token => {
        let pos = 0;
        while (pos < normStr.length) {
          const idx = normStr.indexOf(token, pos);
          if (idx === -1) break;
          intervals.push([idx, idx + token.length]);
          pos = idx + token.length;
        }
      });

      if (intervals.length === 0) return str;

      intervals.sort((a, b) => a[0] - b[0]);
      const merged = [intervals[0]];
      for (let i = 1; i < intervals.length; i++) {
        const last = merged[merged.length - 1];
        const curr = intervals[i];
        if (curr[0] <= last[1]) {
          last[1] = Math.max(last[1], curr[1]);
        } else {
          merged.push(curr);
        }
      }

      let result = "";
      let lastIdx = 0;
      merged.forEach(interval => {
        result += str.substring(lastIdx, interval[0]);
        result += '<mark class="search-highlight">' + str.substring(interval[0], interval[1]) + '</mark>';
        lastIdx = interval[1];
      });
      result += str.substring(lastIdx);
      return result;
    }

    function renderResults(query) {
      const rawQ = (query || "").trim();
      const qNorm = normalizar(rawQ);
      let matches = [];
      if (!qNorm) {
        matches = list.slice(0, 8);
      } else {
        const tokens = qNorm.split(/\s+/).filter(Boolean);
        matches = list.filter(e => {
          const haystack = normalizar(
            (e.nombre || "") + " " +
            (e.departamento || "") + " " +
            (e.puesto || "") + " " +
            (e.empresa || "")
          );
          return tokens.every(t => haystack.indexOf(t) !== -1);
        }).slice(0, 15);
      }

      highlightedIndex = -1;
      if (matches.length === 0) {
        resultsBox.innerHTML = `
          <div class="emp-search-empty">
            No se encontraron colaboradores que coincidan con "<strong>${query}</strong>".
          </div>
        `;
      } else {
        resultsBox.innerHTML = matches.map((emp, idx) => {
          const initials = (emp.nombre || "E")
            .split(" ")
            .filter(Boolean)
            .slice(0, 2)
            .map(w => w[0].toUpperCase())
            .join("");
          const nombreResaltado = resaltarCoincidencias(emp.nombre, rawQ);
          const deptoResaltado = resaltarCoincidencias(emp.departamento || '—', rawQ);
          const puestoResaltado = resaltarCoincidencias(emp.puesto || '—', rawQ);
          return `
            <div class="emp-search-item" data-id="${emp.id}" data-idx="${idx}">
              <div class="emp-search-avatar">${initials}</div>
              <div class="emp-search-info">
                <div class="emp-search-name">
                  ${nombreResaltado}
                </div>
                <div class="emp-search-meta">
                  ${deptoResaltado} · ${puestoResaltado} · ${emp.empresa || '—'}
                </div>
              </div>
            </div>
          `;
        }).join("");

        resultsBox.querySelectorAll(".emp-search-item").forEach(item => {
          item.addEventListener("mousedown", (e) => {
            e.preventDefault();
            const id = item.dataset.id;
            selectEmployee(id);
          });
        });
      }

      resultsBox.style.display = "block";
    }

    function selectEmployee(id) {
      const emp = list.find(e => String(e.id) === String(id));
      if (!emp) return;
      hiddenSelect.value = emp.id;
      searchInput.value = emp.nombre;
      resultsBox.style.display = "none";
      if (clearBtn) clearBtn.style.display = "flex";
      actualizarFichaExistente(emp.id);
    }

    searchInput.addEventListener("focus", () => {
      renderResults(searchInput.value.includes("(") ? "" : searchInput.value);
    });

    searchInput.addEventListener("input", () => {
      const val = searchInput.value;
      if (clearBtn) clearBtn.style.display = val ? "flex" : "none";
      renderResults(val);
    });

    searchInput.addEventListener("keydown", (e) => {
      const items = resultsBox.querySelectorAll(".emp-search-item");
      if (items.length === 0 || resultsBox.style.display === "none") return;

      if (e.key === "ArrowDown") {
        e.preventDefault();
        highlightedIndex = (highlightedIndex + 1) % items.length;
        updateHighlight(items);
      } else if (e.key === "ArrowUp") {
        e.preventDefault();
        highlightedIndex = (highlightedIndex - 1 + items.length) % items.length;
        updateHighlight(items);
      } else if (e.key === "Enter") {
        e.preventDefault();
        if (highlightedIndex >= 0 && items[highlightedIndex]) {
          const id = items[highlightedIndex].dataset.id;
          selectEmployee(id);
        }
      } else if (e.key === "Escape") {
        resultsBox.style.display = "none";
      }
    });

    function updateHighlight(items) {
      items.forEach((item, idx) => {
        if (idx === highlightedIndex) {
          item.classList.add("highlighted");
          item.scrollIntoView({ block: "nearest" });
        } else {
          item.classList.remove("highlighted");
        }
      });
    }

    if (clearBtn) {
      clearBtn.addEventListener("click", () => {
        searchInput.value = "";
        hiddenSelect.value = "";
        clearBtn.style.display = "none";
        limpiarFichaExistente();
        searchInput.focus();
        renderResults("");
      });
    }

    document.addEventListener("click", (e) => {
      if (!searchInput.contains(e.target) && !resultsBox.contains(e.target)) {
        resultsBox.style.display = "none";
      }
    });
  }

  Object.assign(Imp, {
    actualizarFichaExistente,
    initSearchableEmployee
  });
})(window.Imp = window.Imp || {});
