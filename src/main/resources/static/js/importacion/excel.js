/* ==========================================================================
 * importacion/excel.js — ExcelParser (I/O): lectura de archivos .xlsx/.xls/
 * .csv/.json, extracción de celdas y pestañas de hojas.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $, $$, state, SAMPLE_GRID_CELLS } = Imp;
  const esc = Imp.escapeHtml;

  function processSelectedFile(file) {
    if (!file) return;

    state.file = file.name;
    // Al cargar un archivo real del usuario, empezamos con lista de periodos limpia (y precargamos los de BD si es colaborador existente)
    state.periods = [];
    if (state.mainMode === "existing" && state.existingDbPeriods && state.existingDbPeriods.length > 0 && typeof Imp.cargarPeriodosExistentesEnEditor === "function") {
      Imp.cargarPeriodosExistentesEnEditor();
    }

    // Actualizar nombre en la interfaz
    const chipName = $("#fileChipName");
    if (chipName) chipName.textContent = file.name;
    const sheetFile = $("#sheetFile");
    if (sheetFile) sheetFile.textContent = file.name;

    // Mostrar estado de carga en las dropzones
    $$(".dz-idle").forEach(el => el.hidden = true);
    $$(".dz-loading").forEach(el => el.hidden = false);

    const isJson = file.name.toLowerCase().endsWith(".json");

    if (isJson) {
      const textReader = new FileReader();
      textReader.onload = function (e) {
        try {
          const json = JSON.parse(e.target.result);
          state.gridCells = json.cells || json;
          state.sheetNames = ["Datos JSON"];
          state.activeSheetName = "Datos JSON";
          state.colsList = ["A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N"];
          state.totalRows = 50;

          finishLoadingFile(`Se cargó el archivo JSON "${file.name}".`);
        } catch (err) {
          handleFileError("El archivo JSON no tiene un formato válido.");
        }
      };
      textReader.onerror = () => handleFileError("Error al leer el archivo.");
      textReader.readAsText(file);
      return;
    }

    // Archivo Excel real (.xlsx, .xls, .csv)
    const reader = new FileReader();
    reader.onload = function (e) {
      try {
        if (typeof XLSX === "undefined") {
          throw new Error("Librería de lectura de Excel no encontrada.");
        }

        const data = new Uint8Array(e.target.result);
        const workbook = XLSX.read(data, {
          type: "array",
          cellDates: true,
          cellNF: true,
          cellText: true
        });

        if (!workbook || !workbook.SheetNames || workbook.SheetNames.length === 0) {
          throw new Error("El archivo no contiene hojas legibles.");
        }

        state.workbook = workbook;
        state.sheetNames = workbook.SheetNames;
        state.activeSheetName = workbook.SheetNames[0];

        // Cargar celdas de la hoja activa
        loadSheetData(state.activeSheetName);

        finishLoadingFile(`Se cargó correctamente "${file.name}" con ${workbook.SheetNames.length} hoja(s).`);
      } catch (err) {
        console.error("Error al procesar archivo Excel:", err);
        handleFileError("No se pudo leer el archivo Excel: " + (err.message || "formato no soportado"));
      }
    };
    reader.onerror = () => handleFileError("Error al leer el archivo desde el equipo.");
    reader.readAsArrayBuffer(file);
  }

  function finishLoadingFile(message) {
    $$(".dz-loading").forEach(el => el.hidden = true);
    $$(".dz-idle").forEach(el => el.hidden = false);

    // Limpiar input file para permitir seleccionar cualquier otro archivo a continuación
    const fileInput = $("#fileInput");
    if (fileInput) fileInput.value = "";

    // Avanzar a Paso 2: Explorar Excel
    Imp.setStep(1);

    if (window.Vac && typeof window.Vac.toast === "function") {
      window.Vac.toast("success", "Archivo cargado", message);
    }
  }

  function handleFileError(errorMsg) {
    $$(".dz-loading").forEach(el => el.hidden = true);
    $$(".dz-idle").forEach(el => el.hidden = false);

    const fileInput = $("#fileInput");
    if (fileInput) fileInput.value = "";

    if (window.Vac && typeof window.Vac.toast === "function") {
      window.Vac.toast("error", "Error de lectura", errorMsg);
    } else {
      alert(errorMsg);
    }
  }

  function loadSheetData(sheetName) {
    if (!state.workbook) return;
    state.activeSheetName = sheetName;
    const worksheet = state.workbook.Sheets[sheetName];
    state.gridCells = {};
    state.gridCellDates = {};
    state.colDateOrder = {};

    if (!worksheet) {
      Imp.renderSpreadsheet();
      renderSheetTabs();
      return;
    }

    let maxColIdx = 13; // al menos hasta N (columna 13)
    let maxRowIdx = 35;

    if (worksheet["!ref"]) {
      try {
        const range = XLSX.utils.decode_range(worksheet["!ref"]);
        maxColIdx = Math.max(range.e.c, 13);
        maxRowIdx = Math.max(range.e.r + 1, 35);
      } catch (e) { }
    }

    const colVotes = {};

    // Extraer todas las celdas de la hoja del usuario
    for (let key in worksheet) {
      if (key.startsWith("!")) continue;
      const cell = worksheet[key];
      if (!cell) continue;

      let exactDate = null;
      if (cell.t === "d" && cell.v instanceof Date && !isNaN(cell.v.getTime())) {
        // SheetJS crea cell.v en UTC (a veces con 23:59:59Z por precisión flotante).
        // Leer componentes UTC evita que en UTC-6 (Guatemala) retroceda 1 día.
        const safeDate = new Date(cell.v.getTime() + 60000);
        const y = safeDate.getUTCFullYear();
        const m = safeDate.getUTCMonth();
        const d = safeDate.getUTCDate();
        state.gridCellDates[key] = `${y}-${String(m + 1).padStart(2, "0")}-${String(d).padStart(2, "0")}`;
        exactDate = new Date(y, m, d);
      }

      let formatted = "";
      if (cell.w !== undefined) {
        formatted = cell.w;
      } else if (cell.v !== undefined) {
        if (exactDate) {
          formatted = exactDate.toLocaleDateString();
        } else {
          formatted = String(cell.v);
        }
      }
      state.gridCells[key] = formatted;

      // Votación por columna para autodetectar formato MM/DD vs DD/MM en texto
      const colMatch = key.match(/^([A-Z]+)/);
      if (colMatch && formatted) {
        const col = colMatch[1];
        if (!colVotes[col]) colVotes[col] = { dmy: 0, mdy: 0 };
        const m = String(formatted).trim().match(/^(\d{1,2})[/.-](\d{1,2})[/.-](\d{2,4})$/);
        if (m) {
          const n1 = parseInt(m[1], 10);
          const n2 = parseInt(m[2], 10);
          if (exactDate && n1 !== n2) {
            const realM = exactDate.getMonth() + 1;
            const realD = exactDate.getDate();
            if (n1 === realM && n2 === realD) colVotes[col].mdy += 2;
            else if (n1 === realD && n2 === realM) colVotes[col].dmy += 2;
          } else if (n1 <= 12 && n2 > 12 && n2 <= 31) {
            colVotes[col].mdy++;
          } else if (n1 > 12 && n1 <= 31 && n2 <= 12) {
            colVotes[col].dmy++;
          }
        }
      }

      try {
        const coord = XLSX.utils.decode_cell(key);
        if (coord.c > maxColIdx) maxColIdx = coord.c;
        if (coord.r + 1 > maxRowIdx) maxRowIdx = coord.r + 1;
      } catch (e) { }
    }

    for (const col in colVotes) {
      if (colVotes[col].mdy > colVotes[col].dmy) {
        state.colDateOrder[col] = "MDY";
      } else if (colVotes[col].dmy > colVotes[col].mdy) {
        state.colDateOrder[col] = "DMY";
      }
    }

    // Generar nombres de columnas (A, B, C... Z, AA, AB...)
    state.colsList = [];
    const limitCol = Math.min(maxColIdx, 51);
    for (let c = 0; c <= limitCol; c++) {
      state.colsList.push(XLSX.utils.encode_col(c));
    }
    state.totalRows = Math.min(maxRowIdx + 5, 250);

    const sheetBadge = $("#sheetBadge");
    if (sheetBadge) sheetBadge.textContent = sheetName;

    renderSheetTabs();
    Imp.renderSpreadsheet();

    state.selection = { startCol: 0, startRow: 0, endCol: 0, endRow: 0 };
    Imp.updateSelectionVisuals();
  }

  function renderSheetTabs() {
    const tabsContainer = $("#sheetTabs");
    if (!tabsContainer) return;

    tabsContainer.hidden = !state.file;
    tabsContainer.innerHTML = (state.sheetNames || ["Hoja 1"]).map(name => `
      <button type="button" class="${name === state.activeSheetName ? 'active' : ''}" data-sheet="${esc(name)}">
        ${esc(name)}
      </button>
    `).join("");

    tabsContainer.querySelectorAll("button").forEach(btn => {
      btn.addEventListener("click", () => {
        const sName = btn.dataset.sheet;
        if (sName && sName !== state.activeSheetName) {
          loadSheetData(sName);
        }
      });
    });
  }

  function loadSampleFile() {
    state.file = "Libro1.xlsx";
    state.workbook = null;
    state.gridCells = Object.assign({}, SAMPLE_GRID_CELLS);
    state.periods = JSON.parse(JSON.stringify(Imp.SAMPLE_PERIODS || []));
    state.colsList = ["A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N"];
    state.totalRows = 58;
    state.sheetNames = ["Hoja 1", "Resumen"];
    state.activeSheetName = "Hoja 1";

    const chipName = $("#fileChipName");
    if (chipName) chipName.textContent = state.file;
    const sheetFile = $("#sheetFile");
    if (sheetFile) sheetFile.textContent = state.file;
    const sheetBadge = $("#sheetBadge");
    if (sheetBadge) sheetBadge.textContent = state.activeSheetName;

    renderSheetTabs();
    Imp.renderSpreadsheet();
    finishLoadingFile("Se cargó el archivo de ejemplo Libro1.xlsx.");
  }

  Object.assign(Imp, {
    processSelectedFile,
    loadSheetData,
    renderSheetTabs,
    loadSampleFile
  });
})(window.Imp = window.Imp || {});
