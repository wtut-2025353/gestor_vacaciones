/* ==========================================================================
 * importacion/core.js — Estado compartido y helpers DOM del importador.
 * Expone todo en window.Imp para los módulos siguientes.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  // Cuadrícula de ejemplo (solo cuando se pulsa "Usar archivo de ejemplo")
  const SAMPLE_GRID_CELLS = {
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

    "D15": "26-Jul-21", "E15": "7/26/21", "F15": "1", "G15": "5/16/20", "I15": "5/15/21",
    "D16": "24-Sep-21", "E16": "9/24/21", "F16": "1", "G16": "5/16/20", "I16": "5/15/21",
    "D17": "10-Nov-21", "E17": "11/10/21", "F17": "1", "G17": "5/16/20", "I17": "5/15/21",
    "D18": "24-Dec-21", "E18": "12/24/21", "F18": "0.5", "G18": "5/16/20", "I18": "5/15/21",
    "D19": "27-Dec-21", "E19": "12/31/21", "F19": "4.5", "G19": "5/16/20", "I19": "5/15/21",
    "D20": "3-Jan-22", "E20": "1/3/22", "F20": "1", "G20": "5/16/20", "I20": "5/15/21",
    "D21": "2-Feb-22", "E21": "2/4/22", "F21": "3", "G21": "5/16/20", "I21": "5/15/21",
    "D22": "7-Feb-22", "E22": "2/9/22", "F22": "3", "G22": "5/16/20", "I22": "5/15/21",
    "E23": "Total por período", "F23": "15", "G23": "5/16/20", "I23": "5/15/21",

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
    "E37": "Total por período", "F37": "15", "G37": "5/16/21", "I37": "5/15/22"
  };

  // Helper DOM
  const $ = (s, root) => (root || document).querySelector(s);
  const $$ = (s, root) => Array.from((root || document).querySelectorAll(s));

  // -------------------------------------------------------------
  // NORMALIZACIÓN DE TEXTO DETECTADO EN EXCEL
  // -------------------------------------------------------------
  const CONECTORES_CARGO = new Set([
    "a", "al", "de", "del", "e", "el", "en", "la", "las", "los",
    "para", "por", "y"
  ]);

  function normalizarEspacios(texto) {
    return String(texto || "").trim().replace(/\s+/g, " ");
  }

  function capitalizarPalabra(palabra, segmentos) {
    const minuscula = palabra.toLocaleLowerCase("es");
    if (!segmentos) {
      return minuscula.replace(/(^|[^a-záéíóúüñ0-9])([a-záéíóúüñ])/g,
        (match, separador, letra) => separador + letra.toLocaleUpperCase("es"));
    }
    return minuscula.replace(/(^|[-'’])([a-záéíóúüñ])/g,
      (match, separador, letra) => separador + letra.toLocaleUpperCase("es"));
  }

  function capitalizarNombre(texto) {
    const limpio = normalizarEspacios(texto);
    if (!limpio) return "";
    return limpio.split(" ").map(p => capitalizarPalabra(p, true)).join(" ");
  }

  function capitalizarCargo(texto) {
    const limpio = normalizarEspacios(texto);
    if (!limpio) return "";
    return limpio.split(" ").map((p, i) => {
      const minuscula = p.toLocaleLowerCase("es");
      if (i > 0 && CONECTORES_CARGO.has(minuscula)) return minuscula;
      return capitalizarPalabra(p, false);
    }).join(" ");
  }

  const state = {
    step: 0,
    maxStep: 0,
    mainMode: "existing", // "existing" | "new"
    newMode: "excel",     // "excel" | "manual"
    file: "",
    employeeMode: "existing",

    // Datos del libro Excel real (vacío hasta que el usuario carga un archivo)
    workbook: null,
    sheetNames: ["Hoja 1"],
    activeSheetName: "Hoja 1",
    gridCells: {},
    gridCellDates: {},
    colDateOrder: {},
    deletedPeriodIds: [],
    deletedRegistroIds: [],
    colsList: ["A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N"],
    totalRows: 0,

    // Selección sobre la cuadrícula
    selection: { startCol: 0, startRow: 0, endCol: 0, endRow: 0 },
    isDragging: false,
    dragAnchor: null,

    // Empleado activo en el flujo (vacío hasta que el usuario seleccione o capture los datos)
    employee: {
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
    },

    // Periodos del flujo Excel (inicia vacío; sólo se llena al cargar archivo o con "Usar archivo de ejemplo")
    periods: [],

    // Periodos del flujo Manual
    manualPeriods: []
  };

  // Periodos de ejemplo (sólo para la opción "Usar archivo de ejemplo")
  const SAMPLE_PERIODS = [
    {
      id: 1,
      aniversario: 1,
      title: "Periodo 1",
      startDate: "2020-05-16",
      startCellRef: "G15",
      endDate: "2021-05-15",
      endCellRef: "I15",
      rangeLabel: "16 may 2020 · 15 may 2021",
      granted: 15,
      accumulated: 0,
      balance: 0,
      gozados: 15,
      linkedRanges: "D15:F22",
      expanded: true,
      vacations: [
        { num: 1, start: "2021-07-26", startRef: "D15", end: "2021-07-26", endRef: "E15", days: 1 },
        { num: 2, start: "2021-09-24", startRef: "D16", end: "2021-09-24", endRef: "E16", days: 1 },
        { num: 3, start: "2021-11-10", startRef: "D17", end: "2021-11-10", endRef: "E17", days: 1 },
        { num: 4, start: "2021-12-24", startRef: "D18", end: "2021-12-24", endRef: "E18", days: 0.5 },
        { num: 5, start: "2021-12-27", startRef: "D19", end: "2021-12-31", endRef: "E19", days: 4.5 },
        { num: 6, start: "2022-01-03", startRef: "D20", end: "2022-01-03", endRef: "E20", days: 1 },
        { num: 7, start: "2022-02-02", startRef: "D21", end: "2022-02-04", endRef: "E21", days: 3 },
        { num: 8, start: "2022-02-07", startRef: "D22", end: "2022-02-09", endRef: "E22", days: 3 }
      ]
    },
    {
      id: 2,
      aniversario: 2,
      title: "Periodo 2",
      startDate: "2021-05-16",
      startCellRef: "G27",
      endDate: "2022-05-15",
      endCellRef: "I27",
      rangeLabel: "16 may 2021 · 15 may 2022",
      granted: 15,
      accumulated: 0,
      balance: 0,
      gozados: 15,
      linkedRanges: "D27:F36",
      expanded: false,
      vacations: [
        { num: 1, start: "2022-02-10", startRef: "D27", end: "2022-02-11", endRef: "E27", days: 2 },
        { num: 2, start: "2022-05-23", startRef: "D28", end: "2022-05-23", endRef: "E28", days: 1 },
        { num: 3, start: "2022-07-15", startRef: "D29", end: "2022-07-15", endRef: "E29", days: 1 },
        { num: 4, start: "2022-09-02", startRef: "D30", end: "2022-09-02", endRef: "E30", days: 1 },
        { num: 5, start: "2022-11-10", startRef: "D31", end: "2022-11-11", endRef: "E31", days: 2 },
        { num: 6, start: "2022-12-29", startRef: "D32", end: "2023-01-03", endRef: "E32", days: 3 },
        { num: 7, start: "2023-01-16", startRef: "D33", end: "2023-01-16", endRef: "E33", days: 1 },
        { num: 8, start: "2023-02-14", startRef: "D34", end: "2023-02-14", endRef: "E34", days: 1 },
        { num: 9, start: "2023-03-09", startRef: "D35", end: "2023-03-09", endRef: "E35", days: 1 },
        { num: 10, start: "2023-04-03", startRef: "D36", end: "2023-04-04", endRef: "E36", days: 2 }
      ]
    }
  ];

  /** Escapa texto no confiable antes de interpolarlo en innerHTML. */
  Imp.escapeHtml = function (value) {
    return String(value === undefined || value === null ? "" : value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  };

  Imp.$ = $;
  Imp.$$ = $$;
  Imp.state = state;
  Imp.SAMPLE_GRID_CELLS = SAMPLE_GRID_CELLS;
  Imp.SAMPLE_PERIODS = SAMPLE_PERIODS;
})(window.Imp = window.Imp || {});
