/* ==========================================================================
 * importacion/combobox.js — ComboboxComponent: selectores interactivos con
 * filtrado en vivo y escritura directa (meses de derecho a vacaciones y
 * departamento nuevo).
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $ } = Imp;

  function initMesesDerechoHandlers() {
    const MESES_OPCIONES = [
      { val: 1, label: "1 mes" },
      { val: 2, label: "2 meses" },
      { val: 3, label: "3 meses" },
      { val: 4, label: "4 meses" },
      { val: 5, label: "5 meses" },
      { val: 6, label: "6 meses (medio año)" },
      { val: 7, label: "7 meses" },
      { val: 8, label: "8 meses" },
      { val: 9, label: "9 meses" },
      { val: 10, label: "10 meses" },
      { val: 11, label: "11 meses" },
      { val: 12, label: "12 meses (1 año laboral)" },
      { val: 18, label: "18 meses (1.5 años)" },
      { val: 24, label: "24 meses (2 años)" },
      { val: 36, label: "36 meses (3 años)" }
    ];

    function normalizarStr(s) {
      return (s || "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
    }

    function resaltarStr(texto, q) {
      if (!q) return texto;
      const tokens = normalizarStr(q).split(/\s+/).filter(Boolean);
      let result = texto;
      tokens.forEach(tok => {
        const re = new RegExp("(" + tok.replace(/[.*+?^${}()|[\]\\]/g, "\\$&") + ")", "gi");
        let out = "";
        let i = 0;
        while (i < result.length) {
          const slice = normalizarStr(result.slice(i));
          const m = slice.match(re);
          if (m) {
            const idx = slice.search(re);
            out += result.slice(i, i + idx);
            out += "<mark class='search-highlight'>" + result.slice(i + idx, i + idx + m[0].length) + "</mark>";
            i += idx + m[0].length;
          } else {
            out += result.slice(i);
            break;
          }
        }
        result = out;
      });
      return result;
    }

    function setupMesesCombo(inputSel, hiddenSel, dropdownSel, clearSel) {
      const input = $(inputSel);
      const hidden = $(hiddenSel);
      const dropdown = $(dropdownSel);
      const clearBtn = $(clearSel);
      if (!input || !hidden || !dropdown) return;

      function render(q) {
        dropdown.innerHTML = "";
        const qNorm = normalizarStr(q);
        const numMatch = q ? parseInt(q.replace(/\D/g, ""), 10) : NaN;

        const filtered = qNorm
          ? MESES_OPCIONES.filter(opt => normalizarStr(opt.label).includes(qNorm) || String(opt.val) === String(numMatch))
          : MESES_OPCIONES;

        if (!isNaN(numMatch) && numMatch > 0 && !MESES_OPCIONES.some(o => o.val === numMatch)) {
          const customOpt = document.createElement("div");
          customOpt.className = "depto-combo-option";
          customOpt.style.fontWeight = "600";
          customOpt.innerHTML = `Usar <strong>${numMatch} meses</strong> (personalizado)`;
          customOpt.addEventListener("mousedown", (e) => {
            e.preventDefault();
            selectVal(numMatch, `${numMatch} meses`);
          });
          dropdown.appendChild(customOpt);
        }

        if (filtered.length === 0 && (isNaN(numMatch) || numMatch <= 0)) {
          const empty = document.createElement("div");
          empty.className = "depto-combo-empty";
          empty.textContent = "Sin resultados. Escribe un número para usar meses personalizados.";
          dropdown.appendChild(empty);
        }

        filtered.forEach(opt => {
          const div = document.createElement("div");
          div.className = "depto-combo-option";
          if (String(hidden.value) === String(opt.val)) div.classList.add("selected");
          div.innerHTML = resaltarStr(opt.label, q);
          div.addEventListener("mousedown", (e) => {
            e.preventDefault();
            selectVal(opt.val, opt.label);
          });
          dropdown.appendChild(div);
        });
      }

      function selectVal(val, label) {
        hidden.value = val;
        input.value = label;
        dropdown.style.display = "none";
        if (clearBtn) clearBtn.style.display = val ? "flex" : "none";
        if (inputSel.includes("manual")) {
          Imp.actualizarPeriodosManualesDesdeForm();
        }
      }

      input.addEventListener("focus", () => {
        render(input.value);
        dropdown.style.display = "block";
      });

      input.addEventListener("input", () => {
        const numOnly = parseInt(input.value.replace(/\D/g, ""), 10);
        if (!isNaN(numOnly) && numOnly > 0) {
          hidden.value = numOnly;
        }
        if (clearBtn) clearBtn.style.display = input.value ? "flex" : "none";
        render(input.value);
        dropdown.style.display = "block";
        if (inputSel.includes("manual")) {
          Imp.actualizarPeriodosManualesDesdeForm();
        }
      });

      input.addEventListener("keydown", (e) => {
        if (e.key === "Escape") {
          dropdown.style.display = "none";
        } else if (e.key === "Enter") {
          const cur = dropdown.querySelector(".depto-combo-option.kb-focus") || dropdown.querySelector(".depto-combo-option");
          if (cur) {
            e.preventDefault();
            cur.dispatchEvent(new MouseEvent("mousedown"));
          }
        }
      });

      if (clearBtn) {
        clearBtn.addEventListener("click", (e) => {
          e.preventDefault();
          selectVal(12, "12 meses (1 año)");
          input.focus();
        });
      }

      document.addEventListener("click", (e) => {
        if (!input.contains(e.target) && !dropdown.contains(e.target) && (!clearBtn || !clearBtn.contains(e.target))) {
          dropdown.style.display = "none";
        }
      });
    }

    function setupNewDeptCombo() {
      const input = $("#newDept");
      const dropdown = $("#newDeptDropdown");
      const clearBtn = $("#newDeptClearBtn");
      if (!input || !dropdown) return;

      const deptos = window.SERVER_DEPARTAMENTOS || window.DEPTOS_LIST || [];

      function render(q) {
        dropdown.innerHTML = "";
        const qNorm = normalizarStr(q);
        const filtered = qNorm
          ? deptos.filter(d => normalizarStr(d).includes(qNorm))
          : deptos;

        if (q && !deptos.some(d => normalizarStr(d) === qNorm)) {
          const customOpt = document.createElement("div");
          customOpt.className = "depto-combo-option";
          customOpt.style.fontWeight = "600";
          customOpt.innerHTML = `Usar nuevo departamento: <strong>${q}</strong>`;
          customOpt.addEventListener("mousedown", (e) => {
            e.preventDefault();
            input.value = q;
            dropdown.style.display = "none";
            if (clearBtn) clearBtn.style.display = "flex";
          });
          dropdown.appendChild(customOpt);
        }

        if (filtered.length === 0 && !q) {
          const empty = document.createElement("div");
          empty.className = "depto-combo-empty";
          empty.textContent = "Sin departamentos registrados.";
          dropdown.appendChild(empty);
        }

        filtered.forEach(d => {
          const div = document.createElement("div");
          div.className = "depto-combo-option";
          if (input.value === d) div.classList.add("selected");
          div.innerHTML = resaltarStr(d, q);
          div.addEventListener("mousedown", (e) => {
            e.preventDefault();
            input.value = d;
            dropdown.style.display = "none";
            if (clearBtn) clearBtn.style.display = "flex";
          });
          dropdown.appendChild(div);
        });
      }

      input.addEventListener("focus", () => {
        render(input.value);
        dropdown.style.display = "block";
      });

      input.addEventListener("input", () => {
        if (clearBtn) clearBtn.style.display = input.value ? "flex" : "none";
        render(input.value);
        dropdown.style.display = "block";
      });

      if (clearBtn) {
        clearBtn.addEventListener("click", (e) => {
          e.preventDefault();
          input.value = "";
          clearBtn.style.display = "none";
          input.focus();
        });
      }

      document.addEventListener("click", (e) => {
        if (!input.contains(e.target) && !dropdown.contains(e.target) && (!clearBtn || !clearBtn.contains(e.target))) {
          dropdown.style.display = "none";
        }
      });
    }

    setupMesesCombo("#manualMesesInput", "#manualMesesDerecho", "#manualMesesDropdown", "#manualMesesClearBtn");
    setupMesesCombo("#newMesesInput", "#newMesesDerecho", "#newMesesDropdown", "#newMesesClearBtn");
    setupNewDeptCombo();
  }

  Object.assign(Imp, { initMesesDerechoHandlers });
})(window.Imp = window.Imp || {});
