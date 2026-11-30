/* ==========================================================================
 * importacion/grid.js — GridSelector: visor de celdas de Excel y selección
 * visual de rangos. El render usa DocumentFragment y delegación de eventos.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $, $$, state } = Imp;

  function renderSpreadsheet() {
    const headTr = $("#sheetHead");
    const tbody = $("#sheetBody");
    const table = $("#spreadsheetTable");
    const empty = $("#sheetEmpty");
    if (!headTr || !tbody) return;

    const hasFile = !!state.file && state.totalRows > 0;
    if (empty) empty.hidden = hasFile;
    if (table) table.hidden = !hasFile;

    headTr.textContent = "";
    const corner = document.createElement("th");
    corner.className = "corner";
    headTr.appendChild(corner);
    state.colsList.forEach(col => {
      const th = document.createElement("th");
      th.textContent = col;
      headTr.appendChild(th);
    });

    // Un solo fragmento para todas las filas: una sola reflow del DOM.
    const fragment = document.createDocumentFragment();
    for (let r = 1; r <= state.totalRows; r++) {
      const tr = document.createElement("tr");
      const thRow = document.createElement("th");
      thRow.textContent = r;
      tr.appendChild(thRow);

      for (let colIdx = 0; colIdx < state.colsList.length; colIdx++) {
        const col = state.colsList[colIdx];
        const td = document.createElement("td");
        const cellKey = col + r;
        td.dataset.col = colIdx;
        td.dataset.row = r - 1;
        td.dataset.ref = cellKey;

        const contenido = state.gridCells[cellKey];
        if (contenido !== undefined && contenido !== "") {
          td.textContent = contenido;
          td.classList.add("has-content");
        }
        tr.appendChild(td);
      }
      fragment.appendChild(tr);
    }
    tbody.replaceChildren(fragment);
    ensureGridListeners(tbody);
  }

  /* ------------------------------------------------------------------
   * Delegación de eventos: un solo par de listeners sobre <tbody>
   * (los <td> se recrean en cada renderizado).
   * ------------------------------------------------------------------ */
  function ensureGridListeners(tbody) {
    if (tbody.dataset.gridBound === "1") return;
    tbody.dataset.gridBound = "1";
    tbody.addEventListener("mousedown", onCellMouseDown);
    // mouseover burbujea (a diferencia de mouseenter): equivalente para el arrastre
    tbody.addEventListener("mouseover", onCellMouseOver);
  }

  function colIndexToName(idx) {
    return state.colsList[idx] || "A";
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

  function getSelectedTextFromGrid() {
    if (!state.selection) return "";
    const minC = Math.min(state.selection.startCol, state.selection.endCol);
    const minR = Math.min(state.selection.startRow, state.selection.endRow) + 1;
    const cellKey = colIndexToName(minC) + minR;
    return state.gridCells[cellKey] || "";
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
        formulaVal.textContent = state.gridCells[firstKey] || rangeStr;
      } else {
        formulaVal.textContent = "Selecciona una celda o arrastra para elegir un rango";
      }
    }

    const mappingRange = $("#mappingRange");
    if (mappingRange) mappingRange.textContent = rangeStr;
    const periodRange = $("#periodRange");
    if (periodRange) periodRange.textContent = rangeStr;

    // Actualizar texto en los botones de carga de rango de vacaciones
    $$(".btn-extract-sel").forEach(btn => {
      btn.innerHTML = `⚡ Cargar rango seleccionado (${rangeStr})`;
    });
  }

  function onCellMouseDown(e) {
    const td = e.target.closest("td");
    if (!td || !td.dataset.col) return;
    const c = parseInt(td.dataset.col, 10);
    const r = parseInt(td.dataset.row, 10);
    state.isDragging = true;
    state.dragAnchor = { col: c, row: r };
    state.selection = { startCol: c, startRow: r, endCol: c, endRow: r };
    updateSelectionVisuals();
  }

  function onCellMouseOver(e) {
    if (!state.isDragging) return;
    const td = e.target.closest("td");
    if (!td || !td.dataset.col) return;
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
    if (state.isDragging) state.isDragging = false;
  });

  Object.assign(Imp, {
    renderSpreadsheet,
    colIndexToName,
    getRangeString,
    getSelectedTextFromGrid,
    updateSelectionVisuals
  });
})(window.Imp = window.Imp || {});
