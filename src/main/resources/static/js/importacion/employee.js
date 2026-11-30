/* ==========================================================================
 * importacion/employee.js — Ficha resumen del colaborador existente y
 * buscador inteligente (optimizado para 1,200+ registros).
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $, state } = Imp;
  const esc = Imp.escapeHtml;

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
    state.existingDbPeriods = [];
    state.existingDbRegistros = [];
    state.deletedPeriodIds = [];
    state.deletedRegistroIds = [];
    if (state.mainMode === "existing") state.periods = [];

    const box = $("#existingEmpPreview");
    if (box) {
      box.style.display = "none";
      box.innerHTML = "";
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
    state.existingDbPeriods = [];
    state.existingDbRegistros = [];
    state.deletedPeriodIds = [];
    state.deletedRegistroIds = [];
    state.existingDbRegistros = [];
    if (state.mainMode === "existing") state.periods = [];
    const box = $("#existingEmpPreview");
    if (!box) return;
    box.style.display = "grid";

    box.innerHTML = `
      <div class="prev-item">
        <strong>Puesto</strong>
        <span>${esc(emp.puesto || '—')}</span>
      </div>
      <div class="prev-item">
        <strong>Departamento</strong>
        <span>${esc(emp.departamento || '—')}</span>
      </div>
      <div class="prev-item">
        <strong>Empresa</strong>
        <span>${esc(emp.empresa || '—')}</span>
      </div>
      <div class="prev-item">
        <strong>Fecha de ingreso</strong>
        <span>${esc(emp.ingreso || '—')}</span>
      </div>
      <div class="prev-item">
        <strong>Regla individual</strong>
        <span>${emp.reglaBase} días base · +${emp.reglaIncremento}/año (aniv. ${emp.reglaDesdeAniversario}) · tope ${emp.reglaTope}</span>
      </div>
      <div id="existingEmpPeriodsBox" style="grid-column: 1 / -1; margin-top: 10px; padding: 12px; background: #fff; border: 1px solid var(--line); border-radius: 6px;">
        <div style="font-size: 11px; color: var(--muted); display: flex; align-items: center; gap: 6px;">
          <span style="display:inline-block; width: 12px; height: 12px; border: 2px solid var(--line); border-top-color: var(--wine); border-radius: 50%; animation: spin 0.8s linear infinite;"></span>
          Consultando periodos registrados en el sistema...
        </div>
      </div>
    `;

    // Cargar periodos existentes del colaborador vía API
    fetch('/api/v1/empleados/' + empId + '/periodos')
      .then(res => res.json())
      .then(data => {
        const periodsBox = $("#existingEmpPeriodsBox");
        if (!periodsBox) return;
        const periodos = ((data && data.periodos) ? data.periodos : []).filter(p => !p.futuro);
        const registros = (data && data.registros) ? data.registros : [];
        state.existingDbPeriods = periodos;
        state.existingDbRegistros = registros;
        if (typeof Imp.cargarPeriodosExistentesEnEditor === "function") {
          Imp.cargarPeriodosExistentesEnEditor();
        }

        if (periodos.length === 0) {
          periodsBox.innerHTML = `
            <div style="display: flex; align-items: center; gap: 8px; color: var(--muted); font-size: 11px;">
              <span style="display: inline-flex; align-items: center; justify-content: center; width: 18px; height: 18px; border-radius: 50%; background: var(--soft); color: var(--muted); font-weight: bold; font-size: 10px;">i</span>
              <span>Este colaborador aún <strong>no tiene periodos registrados</strong> en el sistema.</span>
            </div>
          `;
        } else {
          const totalOtorgados = periodos.filter(p => !p.futuro).reduce((acc, p) => acc + (p.otorgados || 0), 0);
          const totalUtilizados = periodos.reduce((acc, p) => acc + (p.utilizados || 0), 0);
          const totalPendientes = periodos.reduce((acc, p) => acc + (p.pendientes || 0), 0);

          periodsBox.innerHTML = `
            <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; flex-wrap: wrap; gap: 6px;">
              <div style="display: flex; align-items: center; gap: 8px;">
                <strong style="font-size: 11.5px; color: var(--ink);">Periodos registrados en el sistema</strong>
                <span class="badge badge-mini" style="background: var(--soft); color: var(--ink); border: 1px solid var(--line); font-weight: 600;">
                  ${periodos.length} ${periodos.length === 1 ? 'periodo' : 'periodos'}
                </span>
              </div>
              <span style="font-size: 10px; background: #fef3c7; color: #92400e; padding: 2px 8px; border-radius: 4px; font-weight: 500;">
                ⚠️ Revisa los periodos existentes para no duplicarlos
              </span>
            </div>

            <div style="display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 8px; margin-top: 6px;">
              ${periodos.map(p => `
                <div style="border: 1px solid var(--line); border-radius: 6px; padding: 8px 10px; background: #fafafa; font-size: 10.5px;">
                  <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 4px;">
                    <strong style="color: var(--ink); font-size: 11px;">${esc(p.etiqueta)}</strong>
                    <span class="badge badge-mini ${p.futuro ? 'badge-gray' : (p.pendientes > 0 ? 'badge-green' : 'badge-gray')}" style="font-size: 9.5px;">
                      ${p.futuro ? ('Acredita ' + esc(p.acreditacion || 'pronto')) : (p.pendientes + 'd disp.')}
                    </span>
                  </div>
                  <div style="color: var(--muted); font-size: 10px; margin-bottom: 3px;">
                    ${esc(p.inicio || '—')} al ${esc(p.fin || '—')}
                  </div>
                  <div style="font-size: 10px; color: var(--muted);">
                    <span style="color: var(--ink); font-weight: 500;">${p.futuro ? '0d acreditados (' + p.otorgados + 'd al vencer)' : (p.otorgados + 'd otorgados')}</span> · 
                    <span>${p.utilizados}d gozados</span>
                  </div>
                </div>
              `).join('')}
            </div>

            <div style="margin-top: 10px; padding-top: 8px; border-top: 1px dashed var(--line); display: flex; gap: 16px; font-size: 10.5px; color: var(--muted);">
              <span>Total acreditado: <strong style="color: var(--ink);">${totalOtorgados} días</strong></span>
              <span>Gozados: <strong style="color: var(--ink);">${totalUtilizados} días</strong></span>
              <span>Disponibles: <strong style="color: var(--wine);">${totalPendientes} días</strong></span>
            </div>
          `;
        }
      })
      .catch(err => {
        console.error("Error al obtener periodos del colaborador:", err);
        const periodsBox = $("#existingEmpPeriodsBox");
        if (periodsBox) {
          periodsBox.innerHTML = `
            <div style="font-size: 10.5px; color: var(--muted); font-style: italic;">
              No se pudieron consultar los periodos previos del colaborador.
            </div>
          `;
        }
      });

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
      if (!textoOriginal || !busqueda) return esc(textoOriginal || "");
      const str = textoOriginal + "";
      const qTokens = normalizar(busqueda).trim().split(/\s+/).filter(Boolean);
      if (qTokens.length === 0) return esc(str);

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

      if (intervals.length === 0) return esc(str);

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
        result += esc(str.substring(lastIdx, interval[0]));
        result += '<mark class="search-highlight">' + esc(str.substring(interval[0], interval[1])) + '</mark>';
        lastIdx = interval[1];
      });
      result += esc(str.substring(lastIdx));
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
            No se encontraron colaboradores que coincidan con "<strong>${esc(query)}</strong>".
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
            <div class="emp-search-item" data-id="${esc(emp.id)}" data-idx="${idx}">
              <div class="emp-search-avatar">${esc(initials)}</div>
              <div class="emp-search-info">
                <div class="emp-search-name">
                  ${nombreResaltado}
                </div>
                <div class="emp-search-meta">
                  ${deptoResaltado} · ${puestoResaltado} · ${esc(emp.empresa || '—')}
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
