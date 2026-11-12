/* ============================================================
   Importación de vacaciones — Flujo 6 pasos alineado con diseño PDF
   Stack: Vanilla JS + DOM puro (sin frameworks ni dependencias externas)
   ============================================================ */
(function () {
  "use strict";

  const COLS_LIST = ["A","B","C","D","E","F","G","H","I","J","K","L","M","N"];
  const TOTAL_ROWS = 58;

  // Grid exacta extraída del diseño de Libro1.xlsx
  const GRID_CELLS = {
    "C1": "Vacaciones gozadas",
    "A2": "INFORMACION",
    "C5": "Colaborador:",
    "E5": "Juan Esteban Block Man",
    "J5": "Fecha ingreso:",
    "K5": "2/6/00",
    "C7": "Posición:",
    "E7": "Gerente ventas",
    "I7": "Departamento:",
    "J7": "Ventas",

    // Periodo 1
    "A11": "Detalle dos",
    "B11": "de días tom a",
    "D13": "Detalle de días tomados",
    "G13": "Correspondientes al",
    "H13": "periodo (D/M/A):",
    "D14": "Del:",
    "E14": "Al:",
    "F14": "Total días",
    "G14": "Del",
    "I14": "Al",
    "J14": "Notas",

    "D15": "26-Jul-21", "E15": "7/26/21",  "F15": "1",   "G15": "5/16/20", "I15": "5/15/21",
    "D16": "24-Sep-21", "E16": "9/24/21",  "F16": "1",   "G16": "5/16/20", "I16": "5/15/21",
    "D17": "10-Nov-21", "E17": "11/10/21", "F17": "1",   "G17": "5/16/20", "I17": "5/15/21",
    "D18": "24-Dec-21", "E18": "12/24/21", "F18": "0.5", "G18": "5/16/20", "I18": "5/15/21",
    "D19": "27-Dec-21", "E19": "12/31/21", "F19": "4.5", "G19": "5/16/20", "I19": "5/15/21",
    "D20": "3-Jan-22",  "E20": "1/3/22",   "F20": "1",   "G20": "5/16/20", "I20": "5/15/21",
    "D21": "2-Feb-22",  "E21": "2/4/22",   "F21": "3",   "G21": "5/16/20", "I21": "5/15/21",
    "D22": "7-Feb-22",  "E22": "2/9/22",   "F22": "3",   "G22": "5/16/20", "I22": "5/15/21",
    "E23": "Total por periódo", "F23": "15", "G23": "5/16/20", "I23": "5/15/21",

    // Periodo 2
    "D25": "Detalle de días tomados",
    "G25": "Correspondientes al",
    "H25": "periodo (D/M/A):",
    "D26": "Del:",
    "E26": "Al:",
    "F26": "Total días",
    "G26": "Del",
    "I26": "Al",
    "J26": "Notas",

    "D27": "10/02/2022", "E27": "11/02/2022", "F27": "2", "G27": "5/16/21", "I27": "5/15/22",
    "D28": "23/05/2022", "E28": "23/05/2022", "F28": "1", "G28": "5/16/21", "I28": "5/15/22",
    "D29": "15/07/2022", "E29": "15/07/2022", "F29": "1", "G29": "5/16/21", "I29": "5/15/22",
    "D30": "02/09/2022", "E30": "02/09/2022", "F30": "1", "G30": "5/16/21", "I30": "5/15/22",
    "D31": "10/11/2022", "E31": "11/11/2022", "F31": "2", "G31": "5/16/21", "I31": "5/15/22",
    "D32": "29/12/2022", "E32": "03/01/2023", "F32": "3", "G32": "5/16/21", "I32": "5/15/22",
    "D33": "16/01/2023", "E33": "16/01/2023", "F33": "1", "G33": "5/16/21", "I33": "5/15/22",
    "D34": "14/02/2023", "E34": "14/02/2023", "F34": "1", "G34": "5/16/21", "I34": "5/15/22",
    "D35": "09/03/2023", "E35": "09/03/2023", "F35": "1", "G35": "5/16/21", "I35": "5/15/22",
    "D36": "03/04/2023", "E36": "04/04/2023", "F36": "2", "G36": "5/16/21", "I36": "5/15/22",
    "E37": "Total por periódo", "F37": "15", "G37": "5/16/21", "I37": "5/15/22",

    // Periodo 3
    "D40": "Detalle de días tomados",
    "G40": "Correspondientes al",
    "H40": "periodo (D/M/A):",
    "D41": "Del:",
    "E41": "Al:",
    "F41": "Total días",
    "G41": "Del",
    "I41": "Al",
    "J41": "Notas",

    "D42": "05/04/2023", "E42": "05/04/2023", "F42": "1",   "G42": "5/16/22", "I42": "5/15/23",
    "D43": "30/05/2023", "E43": "30/05/2023", "F43": "1",   "G43": "5/16/22", "I43": "5/15/23",
    "D44": "26/07/2023", "E44": "26/07/2023", "F44": "1",   "G44": "5/16/22", "I44": "5/15/23",
    "D45": "04/08/2023", "E45": "04/08/2023", "F45": "1",   "G45": "5/16/22", "I45": "5/15/23",
    "D46": "09/10/2023", "E46": "09/10/2023", "F46": "1",   "G46": "5/16/22", "I46": "5/15/23",
    "D47": "10/31/23",   "E47": "10/31/23",   "F47": "0.5", "G47": "5/16/22", "I47": "5/15/23",
    "D48": "10/11/2023", "E48": "10/11/2023", "F48": "1",   "G48": "5/16/22", "I48": "5/15/23",
    "D49": "05/02/2024", "E49": "05/02/2024", "F49": "1",   "G49": "5/16/22", "I49": "5/15/23",
    "D50": "14/02/2024", "E50": "14/02/2024", "F50": "1",   "G50": "5/16/22", "I50": "5/15/23",
    "D51": "12/03/2024", "E51": "12/03/2024", "F51": "1",   "G51": "5/16/22", "I51": "5/15/23",
    "D52": "22/05/2024", "E52": "22/05/2024", "F52": "1",   "G52": "5/16/22", "I52": "5/15/23",
    "D53": "05/06/2024", "E53": "05/06/2024", "F53": "1",   "G53": "5/16/22", "I53": "5/15/23",
    "D54": "26/07/2024", "E54": "26/07/2024", "F54": "1",   "G54": "5/16/22", "I54": "5/15/23",
    "D55": "ya cerro",   "F55": "2.5",        "G55": "5/16/22", "I55": "5/15/23",
    "E56": "Total de periódo", "F56": "15",   "G56": "5/16/22", "I56": "5/15/23"
  };

  const state = {
    step: 0,
    maxStep: 0,
    file: "Libro1.xlsx",
    employeeMode: "existing", // "existing" | "new"
    selection: { startCol: 0, startRow: 2, endCol: 0, endRow: 7 }, // default A3:A8
    isDragging: false,
    dragAnchor: null,
    periods: [
      {
        id: 1,
        title: "Periodo 1",
        rangeLabel: "15 mar 2024 · 14 mar 2025",
        granted: 15,
        accumulated: 0,
        balance: 10,
        gozados: 5,
        startRange: "E3:E8",
        endRange: "F3:F8",
        linkedRanges: "E3:G8",
        expanded: true,
        vacations: [
          { num: 1, days: 5 }
        ]
      },
      {
        id: 2,
        title: "Periodo 2",
        rangeLabel: "15 mar 2025 · 14 mar 2026",
        granted: 16,
        accumulated: 10,
        balance: 22.5,
        gozados: 3.5,
        startRange: "E27:E36",
        endRange: "F27:F36",
        linkedRanges: "E27:G36",
        expanded: false,
        vacations: [
          { num: 1, days: 2 },
          { num: 2, days: 1.5 }
        ]
      }
    ]
  };

  // Helper DOM
  const $ = (s, root) => (root || document).querySelector(s);
  const $$ = (s, root) => Array.from((root || document).querySelectorAll(s));

  // Initialize spreadsheet DOM
  function renderSpreadsheet() {
    const headTr = $("#sheetHead");
    const tbody = $("#sheetBody");
    if (!headTr || !tbody) return;

    headTr.innerHTML = '<th class="corner"></th>';
    COLS_LIST.forEach(col => {
      const th = document.createElement("th");
      th.textContent = col;
      headTr.appendChild(th);
    });

    tbody.innerHTML = "";
    for (let r = 1; r <= TOTAL_ROWS; r++) {
      const tr = document.createElement("tr");
      const thRow = document.createElement("th");
      thRow.textContent = r;
      tr.appendChild(thRow);

      COLS_LIST.forEach((col, colIdx) => {
        const td = document.createElement("td");
        const cellKey = col + r;
        td.dataset.col = colIdx;
        td.dataset.row = r - 1;
        td.dataset.ref = cellKey;

        if (GRID_CELLS[cellKey]) {
          td.textContent = GRID_CELLS[cellKey];
          td.classList.add("has-content");
        }

        // Mouse events for range drag
        td.addEventListener("mousedown", onCellMouseDown);
        td.addEventListener("mouseenter", onCellMouseEnter);

        tr.appendChild(td);
      });
      tbody.appendChild(tr);
    }
  }

  function colIndexToName(idx) {
    return COLS_LIST[idx] || "A";
  }

  function getRangeString(sel) {
    if (!sel) return "Ninguno";
    const minC = Math.min(sel.startCol, sel.endCol);
    const maxC = Math.max(sel.startCol, sel.endCol);
    const minR = Math.min(sel.startRow, sel.endRow) + 1;
    const maxR = Math.max(sel.startRow, sel.endRow) + 1;

    if (minC === maxC && minR === maxR) {
      return colIndexToName(minC) + minR;
    }
    return colIndexToName(minC) + minR + ":" + colIndexToName(maxC) + maxR;
  }

  function updateSelectionVisuals() {
    const table = $("#spreadsheetTable");
    if (!table) return;

    const sel = state.selection;
    const minC = sel ? Math.min(sel.startCol, sel.endCol) : -1;
    const maxC = sel ? Math.max(sel.startCol, sel.endCol) : -1;
    const minR = sel ? Math.min(sel.startRow, sel.endRow) : -1;
    const maxR = sel ? Math.max(sel.startRow, sel.endRow) : -1;

    $$("td", table).forEach(td => {
      const c = parseInt(td.dataset.col, 10);
      const r = parseInt(td.dataset.row, 10);
      if (sel && c >= minC && c <= maxC && r >= minR && r <= maxR) {
        td.classList.add("selected");
      } else {
        td.classList.remove("selected");
      }
    });

    const rangeStr = getRangeString(sel);
    const selLabel = $("#selectionLabel");
    if (selLabel) selLabel.textContent = rangeStr !== "Ninguno" ? rangeStr : "—";

    const formulaVal = $("#formulaValue");
    if (formulaVal) {
      if (rangeStr !== "Ninguno") {
        const firstKey = colIndexToName(minC) + (minR + 1);
        const cellText = GRID_CELLS[firstKey] || "";
        formulaVal.textContent = cellText ? cellText : rangeStr;
      } else {
        formulaVal.textContent = "Selecciona una celda o arrastra para elegir un rango";
      }
    }

    const mappingRange = $("#mappingRange");
    if (mappingRange) mappingRange.textContent = rangeStr;

    const periodRange = $("#periodRange");
    if (periodRange) periodRange.textContent = rangeStr;
  }

  function onCellMouseDown(e) {
    const td = e.currentTarget;
    const c = parseInt(td.dataset.col, 10);
    const r = parseInt(td.dataset.row, 10);

    state.isDragging = true;
    state.dragAnchor = { col: c, row: r };
    state.selection = { startCol: c, startRow: r, endCol: c, endRow: r };
    updateSelectionVisuals();
  }

  function onCellMouseEnter(e) {
    if (!state.isDragging) return;
    const td = e.currentTarget;
    const c = parseInt(td.dataset.col, 10);
    const r = parseInt(td.dataset.row, 10);

    state.selection = {
      startCol: state.dragAnchor.col,
      startRow: state.dragAnchor.row,
      endCol: c,
      endRow: r
    };
    updateSelectionVisuals();
  }

  window.addEventListener("mouseup", () => {
    if (state.isDragging) {
      state.isDragging = false;
    }
  });

  // Render Period Accordion (Paso 4)
  function renderPeriods() {
    const list = $("#periodList");
    if (!list) return;

    list.innerHTML = "";
    state.periods.forEach((p, idx) => {
      const card = document.createElement("div");
      card.className = "period-accordion-card" + (p.expanded ? " open" : "");

      const header = document.createElement("div");
      header.className = "period-acc-header";
      header.innerHTML = `
        <div class="header-main-info">
          <div class="period-badge-num">${p.id}</div>
          <div class="period-text-group">
            <div class="period-title-line">
              <strong>${p.title}</strong>
              <span class="range-date">${p.rangeLabel}</span>
              <span class="acc-chevron">${p.expanded ? "▲" : "▼"}</span>
            </div>
            <div class="period-stats-row">
              <span class="stat-bubble">Otorgados <strong>${p.granted}</strong></span>
              <span class="stat-bubble">Acumulado <strong>${p.accumulated}</strong></span>
              <span class="stat-bubble">Saldo <strong>${p.balance}</strong></span>
            </div>
            <div class="period-sub-math">
              Disponibles: ${p.granted} otorgados + ${p.accumulated} acumulados = ${p.granted + p.accumulated} días · Gozados: ${p.gozados}
            </div>
          </div>
        </div>
      `;

      header.addEventListener("click", () => {
        p.expanded = !p.expanded;
        renderPeriods();
      });

      card.appendChild(header);

      if (p.expanded) {
        const body = document.createElement("div");
        body.className = "period-acc-body";
        body.innerHTML = `
          <div class="vigencia-label">
            <strong>Vigencia del periodo</strong>
            <small>No son las fechas de vacaciones gozadas</small>
          </div>
          <div class="field-row" style="margin-top:6px;">
            <div class="field">
              <label>Inicio del periodo *</label>
              <input type="text" class="input" value="${p.startRange}">
            </div>
            <div class="field">
              <label>Fin del periodo *</label>
              <input type="text" class="input" value="${p.endRange}">
            </div>
          </div>

          <div class="field" style="margin-top:8px;">
            <label>Días otorgados de este periodo</label>
            <input type="number" class="input" value="${p.granted}" style="width:80px;">
          </div>

          <div class="vacation-subtable-box">
            <div class="vac-header-row">
              <div>
                <strong>Vacaciones gozadas</strong>
                <p>Fechas reales de cada ausencia; admite fracciones de 0.5.</p>
              </div>
              <button type="button" class="btn-link-action btn-add-vac" data-pid="${p.id}">+ Agregar</button>
            </div>
            <table class="vac-table-mini">
              <thead>
                <tr>
                  <th style="width:30px;">#</th>
                  <th>Días</th>
                </tr>
              </thead>
              <tbody>
                ${p.vacations.map(v => `
                  <tr>
                    <td>${v.num}</td>
                    <td><input type="number" step="0.5" class="input input-days" value="${v.days}" style="width:70px;height:26px;"></td>
                  </tr>
                `).join("")}
              </tbody>
            </table>
            <div class="linked-ranges-note">
              Rangos vinculados: <strong>${p.linkedRanges}</strong>
            </div>
          </div>

          <div class="period-warn-notice">
            <strong>${p.balance} días pendientes</strong>
            <p>El saldo positivo se muestra como acumulado del siguiente periodo. Puedes continuar; este aviso no bloquea la importación.</p>
          </div>

          <button type="button" class="btn-del-period" data-pid="${p.id}">
            <svg fill="none" width="12" height="12" style="margin-right:4px;"><use href="#i-trash"/></svg> Eliminar periodo
          </button>
        `;

        // Event for remove period
        const delBtn = body.querySelector(".btn-del-period");
        if (delBtn) {
          delBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            if (state.periods.length > 1) {
              state.periods = state.periods.filter(item => item.id !== p.id);
              renderPeriods();
            }
          });
        }

        // Event for add vacation
        const addVacBtn = body.querySelector(".btn-add-vac");
        if (addVacBtn) {
          addVacBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            p.vacations.push({ num: p.vacations.length + 1, days: 1 });
            renderPeriods();
          });
        }

        card.appendChild(body);
      }

      list.appendChild(card);
    });
  }

  // Navigation and Stepper handling
  function setStep(newStep) {
    if (newStep < 0 || newStep > 5) return;
    state.step = newStep;
    if (newStep > state.maxStep) state.maxStep = newStep;

    // Update stepper buttons
    $$(".stepper button").forEach((btn, idx) => {
      btn.classList.toggle("current", idx === newStep);
      btn.classList.toggle("completed", idx < newStep);
      btn.disabled = idx > state.maxStep;
    });

    // Panels visibility
    const step0Panel = $('[data-panel="0"]');
    const wsPanel = $('[data-panel="workspace"]');
    const p5Panel = $('[data-panel="4"]');
    const p6Panel = $('[data-panel="5"]');
    const stepActions = $("#stepActions");
    const fileChip = $("#fileChip");

    if (step0Panel) step0Panel.hidden = (newStep !== 0);
    if (wsPanel) wsPanel.hidden = !(newStep >= 1 && newStep <= 3);
    if (p5Panel) p5Panel.hidden = (newStep !== 4);
    if (p6Panel) p6Panel.hidden = (newStep !== 5);
    if (stepActions) stepActions.hidden = (newStep === 0 || (newStep === 5 && $("#successScreen") && !$("#successScreen").hidden));
    if (fileChip) fileChip.hidden = (newStep === 0);

    // Workspace subpanels for steps 1, 2, 3 (Explorar, Asignar, Periodos)
    const mappingPanel = $("#mappingPanel");
    const periodPanel = $("#periodPanel");
    const workspace = $("#workspace");
    const workTitle = $("#workTitle");
    const workSub = $("#workSub");

    if (newStep >= 1 && newStep <= 3) {
      if (newStep === 1) {
        // Paso 2: Explorar Excel
        if (mappingPanel) mappingPanel.hidden = true;
        if (periodPanel) periodPanel.hidden = true;
        if (workspace) workspace.classList.remove("with-panel");
        if (workTitle) workTitle.textContent = "Explora la estructura del archivo";
        if (workSub) workSub.textContent = "Revisa las hojas y localiza la información. No asumimos una plantilla fija.";
      } else if (newStep === 2) {
        // Paso 3: Asignar información
        if (mappingPanel) mappingPanel.hidden = false;
        if (periodPanel) periodPanel.hidden = true;
        if (workspace) workspace.classList.add("with-panel");
        if (workTitle) workTitle.textContent = "Selecciona y asigna los datos";
        if (workSub) workSub.textContent = "Arrastra sobre la cuadrícula para seleccionar celdas o rangos.";
      } else if (newStep === 3) {
        // Paso 4: Configurar periodos
        if (mappingPanel) mappingPanel.hidden = true;
        if (periodPanel) periodPanel.hidden = false;
        if (workspace) workspace.classList.add("with-panel");
        if (workTitle) workTitle.textContent = "Selecciona los rangos de cada periodo";
        if (workSub) workSub.textContent = "Arrastra sobre la cuadrícula para seleccionar celdas o rangos.";
        renderPeriods();
      }
      updateSelectionVisuals();
    }

    // Step 5 & 6 updates
    if (newStep === 5) {
      $("#confirmScreen").hidden = false;
      $("#successScreen").hidden = true;
    }
  }

  // Setup DOM Event Listeners
  function initEvents() {
    // Stepper click
    $$(".stepper button").forEach(btn => {
      btn.addEventListener("click", () => {
        const s = parseInt(btn.dataset.step, 10);
        if (s <= state.maxStep) setStep(s);
      });
    });

    // File pick & sample
    const useSampleBtn = $("#useSample");
    if (useSampleBtn) {
      useSampleBtn.addEventListener("click", () => {
        const dzIdle = $("#dzIdle");
        const dzLoading = $("#dzLoading");
        if (dzIdle) dzIdle.hidden = true;
        if (dzLoading) dzLoading.hidden = false;

        setTimeout(() => {
          if (dzLoading) dzLoading.hidden = true;
          if (dzIdle) dzIdle.hidden = false;
          setStep(1);
        }, 600);
      });
    }

    const pickFile = $("#pickFile");
    const fileInput = $("#fileInput");
    if (pickFile && fileInput) {
      pickFile.addEventListener("click", () => fileInput.click());
      fileInput.addEventListener("change", () => {
        if (fileInput.files.length) {
          const dzIdle = $("#dzIdle");
          const dzLoading = $("#dzLoading");
          if (dzIdle) dzIdle.hidden = true;
          if (dzLoading) dzLoading.hidden = false;
          setTimeout(() => {
            if (dzLoading) dzLoading.hidden = true;
            if (dzIdle) dzIdle.hidden = false;
            setStep(1);
          }, 600);
        }
      });
    }

    const clearFile = $("#clearFile");
    if (clearFile) {
      clearFile.addEventListener("click", () => {
        state.maxStep = 0;
        setStep(0);
      });
    }

    // Prev / Next step buttons
    const prevBtn = $("#prevBtn");
    const nextBtn = $("#nextBtn");
    if (prevBtn) {
      prevBtn.addEventListener("click", () => {
        if (state.step > 0) setStep(state.step - 1);
      });
    }
    if (nextBtn) {
      nextBtn.addEventListener("click", () => {
        if (state.step < 5) setStep(state.step + 1);
      });
    }

    // Step 3: Tab Switching (Existente vs Nuevo)
    const tabExisting = $("#tabExisting");
    const tabNew = $("#tabNew");
    const formExisting = $("#formExisting");
    const formNew = $("#formNew");

    if (tabExisting && tabNew) {
      tabExisting.addEventListener("click", () => {
        tabExisting.classList.add("active");
        tabNew.classList.remove("active");
        if (formExisting) formExisting.hidden = false;
        if (formNew) formNew.hidden = true;
        state.employeeMode = "existing";
      });

      tabNew.addEventListener("click", () => {
        tabNew.classList.add("active");
        tabExisting.classList.remove("active");
        if (formExisting) formExisting.hidden = true;
        if (formNew) formNew.hidden = false;
        state.employeeMode = "new";
      });
    }

    // Use current selection buttons
    const btnUseRangeName = $("#btnUseRangeName");
    if (btnUseRangeName) {
      btnUseRangeName.addEventListener("click", () => {
        const selStr = getRangeString(state.selection);
        const originLabel = btnUseRangeName.closest(".field-detect")?.querySelector(".hint-muted");
        if (originLabel) originLabel.textContent = "Origen: " + selStr;
      });
    }

    $$(".btn-use-curr").forEach(btn => {
      btn.addEventListener("click", () => {
        const target = btn.dataset.target;
        const selStr = getRangeString(state.selection);
        if (target === "hired") $("#badgeHiredRange").textContent = selStr;
        if (target === "dept") $("#badgeDeptRange").textContent = selStr;
        if (target === "pos") $("#badgePosRange").textContent = selStr;
      });
    });

    // Step 4: Add another period
    const addPeriodBtn = $("#addPeriod");
    if (addPeriodBtn) {
      addPeriodBtn.addEventListener("click", () => {
        const nextId = state.periods.length + 1;
        state.periods.push({
          id: nextId,
          title: "Periodo " + nextId,
          rangeLabel: "15 mar 2026 · 14 mar 2027",
          granted: 15,
          accumulated: 0,
          balance: 15,
          gozados: 0,
          startRange: "E42:E54",
          endRange: "F42:F54",
          linkedRanges: "E42:G54",
          expanded: true,
          vacations: [{ num: 1, days: 1 }]
        });
        renderPeriods();
      });
    }

    // Step 6: Confirmation screen actions
    const checkConfirmIdentity = $("#checkConfirmIdentity");
    const saveButton = $("#saveButton");
    if (checkConfirmIdentity && saveButton) {
      checkConfirmIdentity.addEventListener("change", () => {
        saveButton.disabled = !checkConfirmIdentity.checked;
      });

      saveButton.addEventListener("click", () => {
        if (!checkConfirmIdentity.checked) return;
        saveButton.disabled = true;
        saveButton.innerHTML = `<span class="spinner" style="width:14px;height:14px;display:inline-block;vertical-align:middle;margin-right:6px;"></span> Guardando en MySQL...`;
        setTimeout(() => {
          $("#confirmScreen").hidden = true;
          $("#successScreen").hidden = false;
          const stepActions = $("#stepActions");
          if (stepActions) stepActions.hidden = true;
        }, 700);
      });
    }

    const backToPreview = $("#backToPreview");
    if (backToPreview) {
      backToPreview.addEventListener("click", () => setStep(4));
    }

    const restartButton = $("#restartButton");
    if (restartButton) {
      restartButton.addEventListener("click", () => {
        state.maxStep = 0;
        setStep(0);
      });
    }

    const btnRejectMatch = $("#btnRejectMatch");
    if (btnRejectMatch) {
      btnRejectMatch.addEventListener("click", () => setStep(2));
    }
  }

  // Initialize
  document.addEventListener("DOMContentLoaded", () => {
    renderSpreadsheet();
    initEvents();
    updateSelectionVisuals();
  });
})();
