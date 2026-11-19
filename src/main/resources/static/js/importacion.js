/* ============================================================
   Importación y Registro de Vacaciones
   Lógica de negocio: Desarrollos Hoteleros International Company Limited
   - Soporte para archivos Excel reales (.xlsx, .xls, .csv) con SheetJS
   - Aniversario laboral (no año calendario; 364/365 días; 29 feb = 1 marzo)
   - Regla individual: min(base + incremento × max(0, aniv − N + 1), tope)
   - Acumulación FIFO ilimitada en banco de días
   ============================================================ */
(function () {
  "use strict";

  // Cuadrícula de ejemplo por defecto (cuando se usa "Usar archivo de ejemplo")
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

  const state = {
    step: 0,
    maxStep: 0,
    mainMode: "existing", // "existing" | "new"
    newMode: "excel",     // "excel" | "manual"
    file: "Libro1.xlsx",
    employeeMode: "existing",

    // Datos del libro Excel real
    workbook: null,
    sheetNames: ["Hoja 1"],
    activeSheetName: "Hoja 1",
    gridCells: Object.assign({}, SAMPLE_GRID_CELLS),
    colsList: ["A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N"],
    totalRows: 58,

    // Selección sobre la cuadrícula
    selection: { startCol: 0, startRow: 2, endCol: 0, endRow: 7 },
    isDragging: false,
    dragAnchor: null,

    // Empleado activo en el flujo
    employee: {
      id: 1,
      nombre: "Ana Sofía Ramírez",
      codigo: "EMP-024",
      empresa: "Hotel Marqués Reforma",
      departamento: "Recepción",
      puesto: "Recepcionista",
      ingreso: "2024-03-15",
      correo: "ana.ramirez@dhic.com",
      telefono: "+502 5897-8258",
      reglaBase: 15,
      reglaIncremento: 1,
      reglaTope: 24,
      reglaDesdeAniversario: 2,
      mesesDerechoVacaciones: 12
    },

    // Periodos del flujo Excel
    periods: [
      {
        id: 1,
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
    ],

    // Periodos del flujo Manual
    manualPeriods: []
  };

  // -------------------------------------------------------------
  // LÓGICA DE PERIODOS Y ANIVERSARIOS (REGLAS DE NEGOCIO)
  // -------------------------------------------------------------
  function formatearFechaCorta(d) {
    if (!d) return "";
    const meses = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];
    return `${d.getDate()} ${meses[d.getMonth()]} ${d.getFullYear()}`;
  }

  function calcularDiasRegla(base, incremento, desdeN, tope, aniv) {
    const extra = Math.max(0, aniv - desdeN + 1);
    return Math.min(base + incremento * extra, tope);
  }

  function generarPeriodosLaborales(fechaIngresoStr, regla, cantidadPeriodosMin = 2) {
    if (!fechaIngresoStr) return [];
    const partes = fechaIngresoStr.split("-").map(Number);
    if (partes.length < 3 || isNaN(partes[0])) return [];

    const y = partes[0];
    const m = partes[1] - 1;
    const d = partes[2];
    const esBisiesto29Feb = (m === 1 && d === 29);

    const base = Number(regla.base) || 15;
    const incremento = Number(regla.incremento) || 0;
    const desdeN = Number(regla.desdeN) || 2;
    const tope = Number(regla.tope) || 30;

    const hoy = new Date();
    const periodos = [];
    let cursorInicio = new Date(y, m, d);
    let aniv = 1;

    while (true) {
      const anioAcred = cursorInicio.getFullYear() + 1;
      let fechaAcreditacion;
      if (esBisiesto29Feb) {
        // Regla: si ingresó un 29 de febrero, su aniversario siempre cae el 1 de marzo
        fechaAcreditacion = new Date(anioAcred, 2, 1);
      } else {
        fechaAcreditacion = new Date(anioAcred, cursorInicio.getMonth(), cursorInicio.getDate());
      }

      const fechaFin = new Date(fechaAcreditacion);
      fechaFin.setDate(fechaFin.getDate() - 1);

      const diffMs = Math.abs(fechaAcreditacion - cursorInicio);
      const diasDuracion = Math.round(diffMs / (1000 * 60 * 60 * 24));
      const otorgados = calcularDiasRegla(base, incremento, desdeN, tope, aniv);

      const etiqueta = `${cursorInicio.getFullYear()}–${fechaAcreditacion.getFullYear()}`;
      const rangeLabel = `${formatearFechaCorta(cursorInicio)} · ${formatearFechaCorta(fechaFin)}`;

      periodos.push({
        id: aniv,
        title: `Periodo ${aniv} (${etiqueta})`,
        etiqueta: etiqueta,
        rangeLabel: rangeLabel,
        inicio: cursorInicio.toISOString().split("T")[0],
        fin: fechaFin.toISOString().split("T")[0],
        acreditacion: fechaAcreditacion.toISOString().split("T")[0],
        diasDuracion: diasDuracion,
        aniversario: aniv,
        granted: otorgados,
        accumulated: 0,
        gozados: 0,
        balance: otorgados,
        vacations: []
      });

      if (aniv >= cantidadPeriodosMin && (cursorInicio >= hoy || aniv >= 8)) {
        break;
      }

      cursorInicio = new Date(fechaAcreditacion);
      aniv++;
    }

    recalcularFifoManual(periodos);
    return periodos;
  }

  function recalcularFifoManual(periodos) {
    let acumuladoPrevio = 0;
    for (let i = 0; i < periodos.length; i++) {
      const p = periodos[i];
      p.accumulated = acumuladoPrevio;
      const totalGozados = (p.vacations || []).reduce((sum, v) => sum + (Number(v.days) || 0), 0);
      p.gozados = totalGozados;
      p.balance = Math.round(((Number(p.granted) || 0) + p.accumulated - p.gozados) * 100) / 100;
      acumuladoPrevio = Math.max(0, p.balance);
    }
  }

  function recalcularFifoExcel(periodos) {
    // acumuladoPrevio puede ser negativo (deuda se arrastra al siguiente periodo)
    let acumuladoPrevio = 0;
    for (let i = 0; i < periodos.length; i++) {
      const p = periodos[i];
      p.accumulated = acumuladoPrevio;
      const totalGozados = (p.vacations || []).reduce((sum, v) => sum + (Number(v.days) || 0), 0);
      p.gozados = Math.round(totalGozados * 100) / 100;
      p.balance = Math.round(((Number(p.granted) || 0) + p.accumulated - p.gozados) * 100) / 100;
      // Si el balance es negativo, se arrastra como deuda (no se corta en 0)
      acumuladoPrevio = p.balance;

      if (p.startDate && p.endDate) {
        const d1 = parseExcelDate(p.startDate);
        const d2 = parseExcelDate(p.endDate);
        if (d1 && d2) {
          p.rangeLabel = `${formatearFechaCorta(d1)} · ${formatearFechaCorta(d2)}`;
        }
      }
    }
  }

  function toISODate(d) {
    if (!d || isNaN(d.getTime())) return "";
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  }

  const MIN_YEAR = 1978;
  const MIN_DATE_ISO = "1978-01-01";

  function getTodayISO() {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, "0");
    const d = String(now.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
  }

  function getMaxPeriodEndISO() {
    const now = new Date();
    return `${now.getFullYear() + 1}-12-31`;
  }

  function sanitizarAnio(y, maxYear) {
    if (isNaN(y)) return null;
    const currentYear = new Date().getFullYear();
    const limitYear = maxYear || currentYear;

    if (y < 100) {
      y += (y < 50 ? 2000 : 1900);
    }

    // Corrección de error de teclado común en Excel (ej. 2302 -> 2023, 2202 -> 2022)
    if (y > 2099 && y < 3000) {
      const yy = Math.floor(y / 100);
      const suffix = y % 100;
      if (suffix === 2 && yy >= 10 && yy <= 50) {
        y = 2000 + yy;
      }
    }

    // Corrección de transposición 2032 -> 2023 si el año excede el límite
    if (y > limitYear && y >= 2030 && y <= 2099) {
      const tens = Math.floor((y % 100) / 10);
      const units = y % 10;
      const swapped = 2000 + units * 10 + tens;
      if (swapped >= MIN_YEAR && swapped <= limitYear) {
        y = swapped;
      }
    }

    if (y < MIN_YEAR || y > limitYear) {
      return null;
    }
    return y;
  }

  function sanitizarMes(mVal) {
    if (mVal == null) return null;
    const s = String(mVal).trim();
    if (!s) return null;

    let m = parseInt(s, 10);
    if (!isNaN(m) && m >= 1 && m <= 12) return m;

    // 1. Quitar dígitos consecutivos repetidos (ej. '112' -> '12', '122' -> '12', '110' -> '10')
    const dedup = s.replace(/(\d)\1+/g, "$1");
    m = parseInt(dedup, 10);
    if (!isNaN(m) && m >= 1 && m <= 12) return m;

    // 2. Si tiene 3 dígitos y empieza por 1 (ej. '112' -> extraer '12')
    if (s.length === 3 && s.startsWith("1")) {
      const sub = parseInt(s.substring(1), 10);
      if (!isNaN(sub) && sub >= 1 && sub <= 12) return sub;
      const subFirst = parseInt(s.substring(0, 2), 10);
      if (!isNaN(subFirst) && subFirst >= 1 && subFirst <= 12) return subFirst;
    }

    // 3. Doble dígito repetido (ej. '22' -> 2, '33' -> 3, ..., '99' -> 9)
    if (s.length === 2 && s[0] === s[1]) {
      const single = parseInt(s[0], 10);
      if (!isNaN(single) && single >= 1 && single <= 12) return single;
    }

    return null;
  }

  function sanitizarDia(dVal) {
    if (dVal == null) return null;
    const s = String(dVal).trim();
    if (!s) return null;

    let d = parseInt(s, 10);
    if (!isNaN(d) && d >= 1 && d <= 31) return d;

    // 1. Quitar dígitos consecutivos repetidos (ej. '115' -> '15', '225' -> '25')
    const dedup = s.replace(/(\d)\1+/g, "$1");
    d = parseInt(dedup, 10);
    if (!isNaN(d) && d >= 1 && d <= 31) return d;

    // 2. Si tiene 3 dígitos, probar extrayendo combinaciones de 2 dígitos
    if (s.length === 3) {
      for (let i = 0; i < 3; i++) {
        const cand = parseInt(s.slice(0, i) + s.slice(i + 1), 10);
        if (!isNaN(cand) && cand >= 1 && cand <= 31) return cand;
      }
    }

    // 3. Doble dígito repetido mayor a 31 (ej. '33' -> 3, '44' -> 4, '55' -> 5)
    if (s.length === 2 && s[0] === s[1]) {
      const single = parseInt(s[0], 10);
      if (!isNaN(single) && single >= 1 && single <= 31) return single;
    }

    return null;
  }

  function esFechaValidaVacacion(d) {
    if (!d || isNaN(d.getTime())) return false;
    const hoy = new Date();
    hoy.setHours(23, 59, 59, 999);
    const minDate = new Date(MIN_YEAR, 0, 1, 0, 0, 0, 0);
    return d >= minDate && d <= hoy;
  }

  function esFechaValidaPeriodo(d, isEnd = false) {
    if (!d || isNaN(d.getTime())) return false;
    const minDate = new Date(MIN_YEAR, 0, 1, 0, 0, 0, 0);
    const maxDate = new Date();
    if (isEnd) {
      maxDate.setFullYear(maxDate.getFullYear() + 1, 11, 31);
    } else {
      maxDate.setHours(23, 59, 59, 999);
    }
    return d >= minDate && d <= maxDate;
  }

  function parseExcelDate(val, maxYear) {
    if (!val && val !== 0) return null;
    if (val instanceof Date && !isNaN(val.getTime())) {
      const y = sanitizarAnio(val.getFullYear(), maxYear);
      if (!y) return null;
      return new Date(y, val.getMonth(), val.getDate());
    }
    if (typeof val === "number") {
      const utcDays = Math.floor(val - 25569);
      const utcMs = utcDays * 86400000;
      const dateInfo = new Date(utcMs);
      const y = sanitizarAnio(dateInfo.getUTCFullYear(), maxYear);
      if (!y) return null;
      return new Date(y, dateInfo.getUTCMonth(), dateInfo.getUTCDate());
    }

    const str = String(val).trim();
    if (!str) return null;

    if (/^\d{4}-\d{1,2}-\d{1,2}$/.test(str)) {
      const [rawY, mRaw, dRaw] = str.split("-");
      const y = sanitizarAnio(parseInt(rawY, 10), maxYear);
      const m = sanitizarMes(mRaw);
      const d = sanitizarDia(dRaw);
      if (!y || !m || !d) return null;
      const maxDays = new Date(y, m, 0).getDate();
      return new Date(y, m - 1, Math.min(d, maxDays));
    }

    const monthMap = {
      jan: 0, ene: 0, enero: 0,
      feb: 1, febrero: 1,
      mar: 2, marzo: 2,
      apr: 3, abr: 3, abril: 3,
      may: 4, mayo: 4,
      jun: 5, junio: 5,
      jul: 6, julio: 6,
      aug: 7, ago: 7, agosto: 7,
      sep: 8, sept: 8, septiembre: 8,
      oct: 9, octubre: 9,
      nov: 10, noviembre: 10,
      dec: 11, dic: 11, diciembre: 11
    };

    // Formato con guiones (ej. 22-Dec-23, 22-112-2023)
    const dashParts = str.split(/[- /.]+/);
    if (dashParts.length === 3) {
      const dRaw = dashParts[0].trim();
      const mRaw = dashParts[1].trim();
      const yRaw = dashParts[2].trim();
      const y = sanitizarAnio(parseInt(yRaw, 10), maxYear);
      if (y) {
        let m = null;
        const mKey = mRaw.toLowerCase().substring(0, 3);
        if (monthMap[mKey] !== undefined) {
          m = monthMap[mKey] + 1;
        } else {
          m = sanitizarMes(mRaw);
        }
        let d = sanitizarDia(dRaw);
        if (d && m) {
          const maxDays = new Date(y, m, 0).getDate();
          return new Date(y, m - 1, Math.min(d, maxDays));
        }
      }
    }

    // Formato con barras (ej. 22/112/2023, 22/12/2023, 05/25/2023)
    const slashParts = str.split(/[/.-]/);
    if (slashParts.length === 3) {
      const p1Raw = slashParts[0].trim();
      const p2Raw = slashParts[1].trim();
      const p3Raw = slashParts[2].trim();

      const y = sanitizarAnio(parseInt(p3Raw, 10), maxYear);
      if (y) {
        const num1 = parseInt(p1Raw, 10) || 0;
        const num2 = parseInt(p2Raw, 10) || 0;
        let d = null;
        let m = null;

        if (num1 > 12 && num2 > 12) {
          if (num1 <= 31 && num2 > 31) {
            d = num1;
            m = sanitizarMes(p2Raw);
          } else if (num2 <= 31 && num1 > 31) {
            d = num2;
            m = sanitizarMes(p1Raw);
          } else {
            const m2 = sanitizarMes(p2Raw);
            const d1 = sanitizarDia(p1Raw);
            if (m2 && d1) { m = m2; d = d1; }
            else { m = sanitizarMes(p1Raw); d = sanitizarDia(p2Raw); }
          }
        } else if (num1 > 12) {
          d = sanitizarDia(p1Raw);
          m = sanitizarMes(p2Raw);
        } else if (num2 > 12) {
          const mFromP2 = sanitizarMes(p2Raw);
          if (num2 > 31 && mFromP2) {
            d = sanitizarDia(p1Raw);
            m = mFromP2;
          } else {
            d = sanitizarDia(p2Raw);
            m = sanitizarMes(p1Raw);
          }
        } else {
          d = sanitizarDia(p1Raw);
          m = sanitizarMes(p2Raw);
        }

        if (d && m) {
          const maxDays = new Date(y, m, 0).getDate();
          return new Date(y, m - 1, Math.min(d, maxDays));
        }
      }
    }

    const parsed = new Date(str);
    if (!isNaN(parsed.getTime())) {
      const y = sanitizarAnio(parsed.getFullYear(), maxYear);
      if (!y) return null;
      return new Date(y, parsed.getMonth(), parsed.getDate());
    }

    return null;
  }

  // -------------------------------------------------------------
  // PROCESAMIENTO REAL DE ARCHIVOS EXCEL (.xlsx, .xls, .csv, .json)
  // -------------------------------------------------------------
  function processSelectedFile(file) {
    if (!file) return;

    state.file = file.name;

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
    setStep(1);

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

    if (!worksheet) {
      renderSpreadsheet();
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

    // Extraer todas las celdas de la hoja del usuario
    for (let key in worksheet) {
      if (key.startsWith("!")) continue;
      const cell = worksheet[key];
      if (!cell) continue;

      let formatted = "";
      if (cell.w !== undefined) {
        formatted = cell.w;
      } else if (cell.v !== undefined) {
        if (cell.t === "d" && cell.v instanceof Date) {
          formatted = cell.v.toLocaleDateString();
        } else {
          formatted = String(cell.v);
        }
      }
      state.gridCells[key] = formatted;

      try {
        const coord = XLSX.utils.decode_cell(key);
        if (coord.c > maxColIdx) maxColIdx = coord.c;
        if (coord.r + 1 > maxRowIdx) maxRowIdx = coord.r + 1;
      } catch (e) { }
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
    renderSpreadsheet();

    state.selection = { startCol: 0, startRow: 0, endCol: 0, endRow: 0 };
    updateSelectionVisuals();
  }

  function renderSheetTabs() {
    const tabsContainer = $("#sheetTabs");
    if (!tabsContainer) return;

    tabsContainer.innerHTML = (state.sheetNames || ["Hoja 1"]).map(name => `
      <button type="button" class="${name === state.activeSheetName ? 'active' : ''}" data-sheet="${name}">
        ${name}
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
    renderSpreadsheet();
    finishLoadingFile("Se cargó el archivo de ejemplo Libro1.xlsx.");
  }

  // -------------------------------------------------------------
  // RENDERIZADO: FORMULARIO MANUAL Y PERIODOS
  // -------------------------------------------------------------
  function renderManualPeriods() {
    const container = $("#manualPeriodsContainer");
    if (!container) return;

    container.innerHTML = "";
    if (!state.manualPeriods || state.manualPeriods.length === 0) {
      container.innerHTML = `
        <div class="empty-state" style="padding: 20px; border: 1px dashed var(--line); border-radius: 6px; text-align: center; color: var(--muted); font-size: 11px;">
          Ingresa una fecha de ingreso válida para calcular los periodos.
        </div>`;
      return;
    }

    state.manualPeriods.forEach((p) => {
      const card = document.createElement("div");
      card.className = "manual-period-card" + (p.id === state.manualPeriods.length ? " current" : "");

      const hasNeg = p.balance < 0;
      const balanceClass = hasNeg ? "color: var(--error-text); font-weight: 700;" : "color: var(--wine); font-weight: 700;";

      card.innerHTML = `
        <div class="manual-period-top">
          <div class="period-tag">
            <span class="badge badge-mini">Aniversario ${p.aniversario}</span>
            <strong>${p.etiqueta}</strong>
            <span class="date-range">(${p.rangeLabel} · ${p.diasDuracion} días de año laboral)</span>
          </div>
          <span class="status ${hasNeg ? 'status-error' : 'status-green'}">
            ${hasNeg ? 'Saldo negativo' : 'Disponible'}
          </span>
        </div>

        <div class="manual-period-stats">
          <div class="stat-pill">Acreditación: <strong>${p.acreditacion}</strong></div>
          <div class="stat-pill">Otorgados: <strong>${p.granted} días</strong></div>
          <div class="stat-pill">Acumulado anterior (FIFO): <strong>${p.accumulated} días</strong></div>
          <div class="stat-pill">Gozados: <strong>${p.gozados} días</strong></div>
          <div class="stat-pill" style="${balanceClass}">Saldo resultante: <strong>${p.balance} días</strong></div>
        </div>

        <div class="vacations-sublist">
          <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px;">
            <span style="font-size: 10px; font-weight: 600; color: var(--ink);">Ausencias / vacaciones gozadas en este periodo:</span>
            <button type="button" class="btn-link-action btn-add-manual-vac" data-pid="${p.id}">+ Registrar ausencia</button>
          </div>

          <div class="vacations-rows-box" id="vacRows_${p.id}">
            ${p.vacations.length === 0 ? `
              <div style="font-size: 9.5px; color: var(--muted); font-style: italic; margin-bottom: 4px;">
                Sin ausencias registradas (se conservan ${p.granted + p.accumulated} días para acumulación FIFO).
              </div>` : ''}

            ${p.vacations.map((v, vIdx) => `
              <div class="vacation-entry-row" data-vidx="${vIdx}">
                <span style="font-size: 9px; font-weight: 600; color: var(--muted); width: 14px;">#${vIdx + 1}</span>
                <input type="date" class="input vac-start" value="${v.start || ''}" min="${MIN_DATE_ISO}" max="${getTodayISO()}" title="Fecha de inicio" style="width: 125px;">
                <span style="font-size: 10px; color: var(--muted);">a</span>
                <input type="date" class="input vac-end" value="${v.end || ''}" min="${MIN_DATE_ISO}" max="${getTodayISO()}" title="Fecha de fin" style="width: 125px;">
                <input type="number" step="0.5" min="0.5" class="input vac-days" value="${v.days}" title="Días descontados (admite 0.5)" style="width: 75px;">
                <span style="font-size: 9.5px; color: var(--muted);">días</span>
                <button type="button" class="btn-link-action btn-del-manual-vac" data-pid="${p.id}" data-vidx="${vIdx}" style="color: var(--error-text); margin-left: auto;">
                  ✕ Quitar
                </button>
              </div>
            `).join('')}
          </div>
        </div>
      `;

      const addVacBtn = card.querySelector(".btn-add-manual-vac");
      if (addVacBtn) {
        addVacBtn.addEventListener("click", () => {
          p.vacations.push({
            start: p.inicio,
            end: p.inicio,
            days: 1
          });
          recalcularFifoManual(state.manualPeriods);
          renderManualPeriods();
        });
      }

      card.querySelectorAll(".btn-del-manual-vac").forEach(btn => {
        btn.addEventListener("click", () => {
          const vIdx = parseInt(btn.dataset.vidx, 10);
          p.vacations.splice(vIdx, 1);
          recalcularFifoManual(state.manualPeriods);
          renderManualPeriods();
        });
      });

      card.querySelectorAll(".vac-days").forEach((input, vIdx) => {
        input.addEventListener("input", () => {
          const val = parseFloat(input.value) || 0;
          if (p.vacations[vIdx]) {
            p.vacations[vIdx].days = val;
            recalcularFifoManual(state.manualPeriods);
            renderManualPeriods();
          }
        });
      });

      card.querySelectorAll(".vac-start, .vac-end").forEach(input => {
        input.addEventListener("change", (e) => {
          const row = e.target.closest(".vacation-entry-row");
          const vIdx = parseInt(row.dataset.vidx, 10);
          const startVal = row.querySelector(".vac-start").value;
          const endVal = row.querySelector(".vac-end").value;
          const daysInput = row.querySelector(".vac-days");

          if (startVal) {
            const y = parseInt(startVal.split("-")[0], 10);
            if (y < 1000) return;
          }
          if (endVal) {
            const y = parseInt(endVal.split("-")[0], 10);
            if (y < 1000) return;
          }
          if (startVal && endVal && p.vacations[vIdx]) {
            p.vacations[vIdx].start = startVal;
            p.vacations[vIdx].end = endVal;
            const d1 = new Date(startVal);
            const d2 = new Date(endVal);
            if (d2 >= d1) {
              const diffDays = Math.round(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)) + 1;
              p.vacations[vIdx].days = diffDays;
              daysInput.value = diffDays;
            }
            recalcularFifoManual(state.manualPeriods);
            renderManualPeriods();
          }
        });
      });

      container.appendChild(card);
    });
  }

  function actualizarPeriodosManualesDesdeForm() {
    const fechaIngreso = $("#manualIngreso")?.value || "2024-03-15";
    const regla = {
      base: $("#manualBase")?.value || 15,
      incremento: $("#manualIncremento")?.value || 1,
      desdeN: $("#manualDesdeN")?.value || 2,
      tope: $("#manualTope")?.value || 30
    };

    const prevMap = new Map();
    state.manualPeriods.forEach(p => prevMap.set(p.id, p.vacations));

    state.manualPeriods = generarPeriodosLaborales(fechaIngreso, regla);
    state.manualPeriods.forEach(p => {
      if (prevMap.has(p.id)) {
        p.vacations = prevMap.get(p.id);
      }
    });

    recalcularFifoManual(state.manualPeriods);
    renderManualPeriods();
  }

  // -------------------------------------------------------------
  // FICHA RESUMEN DE COLABORADOR EXISTENTE
  // -------------------------------------------------------------
  function actualizarFichaExistente(empId) {
    const list = window.SERVER_COLABORADORES || [];
    let emp = list.find(e => String(e.id) === String(empId));

    if (!emp) {
      emp = {
        id: 1,
        codigo: "EMP-024",
        nombre: "Ana Sofía Ramírez",
        empresa: "Empresa Central",
        departamento: "Recepción",
        puesto: "Recepcionista",
        ingreso: "2024-03-15",
        correo: "ana.ramirez@dhic.com",
        telefono: "+502 5897-8258",
        reglaBase: 15,
        reglaIncremento: 1,
        reglaTope: 24,
        reglaDesdeAniversario: 2
      };
    }

    state.employee = { ...emp };
    const box = $("#existingEmpPreview");
    if (!box) return;

    box.innerHTML = `
      <div class="prev-item">
        <strong>Código</strong>
        <span>${emp.codigo || '—'}</span>
      </div>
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

    // Seleccionar por defecto el primer colaborador si existe
    if (list.length > 0) {
      const defaultEmp = list[0];
      hiddenSelect.value = defaultEmp.id;
      searchInput.value = `${defaultEmp.nombre} (${defaultEmp.codigo})`;
      if (clearBtn) clearBtn.style.display = "flex";
      actualizarFichaExistente(defaultEmp.id);
    }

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
            (e.codigo || "") + " " +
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
          const codigoResaltado = resaltarCoincidencias(emp.codigo, rawQ);
          const deptoResaltado = resaltarCoincidencias(emp.departamento || '—', rawQ);
          const puestoResaltado = resaltarCoincidencias(emp.puesto || '—', rawQ);
          return `
            <div class="emp-search-item" data-id="${emp.id}" data-idx="${idx}">
              <div class="emp-search-avatar">${initials}</div>
              <div class="emp-search-info">
                <div class="emp-search-name">
                  ${nombreResaltado} <span class="emp-search-code">(${codigoResaltado})</span>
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
      searchInput.value = `${emp.nombre} (${emp.codigo})`;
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
        clearBtn.style.display = "none";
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

  // -------------------------------------------------------------
  // SPREADSHEET (PASOS 2-4: FLUJO EXCEL)
  // -------------------------------------------------------------
  function renderSpreadsheet() {
    const headTr = $("#sheetHead");
    const tbody = $("#sheetBody");
    if (!headTr || !tbody) return;

    headTr.innerHTML = '<th class="corner"></th>';
    state.colsList.forEach(col => {
      const th = document.createElement("th");
      th.textContent = col;
      headTr.appendChild(th);
    });

    tbody.innerHTML = "";
    for (let r = 1; r <= state.totalRows; r++) {
      const tr = document.createElement("tr");
      const thRow = document.createElement("th");
      thRow.textContent = r;
      tr.appendChild(thRow);

      state.colsList.forEach((col, colIdx) => {
        const td = document.createElement("td");
        const cellKey = col + r;
        td.dataset.col = colIdx;
        td.dataset.row = r - 1;
        td.dataset.ref = cellKey;

        if (state.gridCells[cellKey] !== undefined && state.gridCells[cellKey] !== "") {
          td.textContent = state.gridCells[cellKey];
          td.classList.add("has-content");
        }

        td.addEventListener("mousedown", onCellMouseDown);
        td.addEventListener("mouseenter", onCellMouseEnter);
        tr.appendChild(td);
      });
      tbody.appendChild(tr);
    }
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
    if (state.isDragging) state.isDragging = false;
  });

  // Render Period Accordion (Paso 4: Flujo Excel)
  function renderPeriods() {
    const list = $("#periodList");
    if (!list) return;

    recalcularFifoExcel(state.periods);
    list.innerHTML = "";

    const currentRangeStr = getRangeString(state.selection);

    state.periods.forEach((p) => {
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
              <span class="range-date">${p.rangeLabel || "Sin definir"}</span>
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
            <small>Selecciona la fecha de inicio y fin desde la cuadrícula de Excel</small>
          </div>
          <div class="field-row" style="margin-top:6px;">
            <div class="field">
              <div class="field-label-with-action">
                <label>Inicio del periodo *</label>
                <button type="button" class="btn-use-sel btn-sel-start" data-pid="${p.id}" title="Asignar la celda actualmente seleccionada en Excel">Usar selección</button>
              </div>
              <input type="date" class="input input-period-start" data-pid="${p.id}" value="${p.startDate || ''}" min="${MIN_DATE_ISO}" max="${getTodayISO()}">
              ${p.startCellRef ? `<span class="cell-ref-tag">Celda: ${p.startCellRef}</span>` : ''}
            </div>
            <div class="field">
              <div class="field-label-with-action">
                <label>Fin del periodo *</label>
                <button type="button" class="btn-use-sel btn-sel-end" data-pid="${p.id}" title="Asignar la celda actualmente seleccionada en Excel">Usar selección</button>
              </div>
              <input type="date" class="input input-period-end" data-pid="${p.id}" value="${p.endDate || ''}" min="${MIN_DATE_ISO}" max="${getMaxPeriodEndISO()}">
              ${p.endCellRef ? `<span class="cell-ref-tag">Celda: ${p.endCellRef}</span>` : ''}
            </div>
          </div>

          <div class="field" style="margin-top:10px;">
            <label>Días otorgados de este periodo</label>
            <input type="number" step="0.5" min="0" class="input input-period-granted" data-pid="${p.id}" value="${p.granted}" style="width:85px;">
          </div>

          <div class="vacation-subtable-box">
            <div class="vac-header-row">
              <div>
                <strong>Vacaciones gozadas</strong>
                <p>Fechas de cada ausencia (Del - Al) y días descontados; admite fracciones de 0.5.</p>
              </div>
              <div class="vac-actions-group">
                <button type="button" class="btn-extract-sel" data-pid="${p.id}" title="Cargar ausencias desde el rango seleccionado en la cuadrícula">⚡ Cargar rango seleccionado (${currentRangeStr})</button>
                <button type="button" class="btn-link-action btn-add-vac" data-pid="${p.id}">+ Agregar ausencia</button>
              </div>
            </div>

            ${(p.vacations && p.vacations.some(v => v.warn)) ? `
              <div style="font-size:9.5px;color:var(--muted);display:flex;align-items:center;gap:6px;margin-bottom:6px;padding:2px 0;">
                <span style="display:inline-block;width:6px;height:6px;border-radius:50%;background:#e11d48;flex-shrink:0;"></span>
                <span>Fechas ajustadas por formato atípico en Excel (revisa las celdas marcadas).</span>
              </div>
            ` : ''}
            <table class="vac-table-dates">
              <thead>
                <tr>
                  <th style="width:24px;">#</th>
                  <th style="min-width:148px;">Fecha inicio (Del)</th>
                  <th style="min-width:148px;">Fecha fin (Al)</th>
                  <th style="width:90px;">Total días</th>
                  <th style="width:36px;text-align:center;">Acción</th>
                </tr>
              </thead>
              <tbody>
                ${(p.vacations && p.vacations.length > 0) ? p.vacations.map((v, vIdx) => `
                  <tr data-vidx="${vIdx}">
                    <td style="${v.warn ? 'color:#b91c1c;font-weight:600;' : ''}">${v.num || (vIdx + 1)}</td>
                    <td>
                      <div class="vac-date-cell">
                        <input type="date" class="input vac-row-start" data-pid="${p.id}" data-vidx="${vIdx}" value="${v.start || ''}" min="${MIN_DATE_ISO}" max="${getTodayISO()}" style="${v.warn ? 'border-color:#fca5a5 !important;' : ''}">
                        <button type="button" class="btn-mini-sel btn-sel-vac-start" data-pid="${p.id}" data-vidx="${vIdx}" title="Asignar celda seleccionada en Excel">Sel</button>
                      </div>
                      ${v.startRef ? `<span class="cell-ref-tag">Celda: ${v.startRef}</span>` : ''}
                    </td>
                    <td>
                      <div class="vac-date-cell">
                        <input type="date" class="input vac-row-end" data-pid="${p.id}" data-vidx="${vIdx}" value="${v.end || ''}" min="${MIN_DATE_ISO}" max="${getTodayISO()}" style="${v.warn ? 'border-color:#fca5a5 !important;' : ''}">
                        <button type="button" class="btn-mini-sel btn-sel-vac-end" data-pid="${p.id}" data-vidx="${vIdx}" title="Asignar celda seleccionada en Excel">Sel</button>
                      </div>
                      ${v.endRef ? `<span class="cell-ref-tag">Celda: ${v.endRef}</span>` : ''}
                      ${v.warn ? `<div style="font-size:8.5px;color:#b91c1c;margin-top:2px;display:flex;align-items:center;gap:3px;" title="${v.warn}"><span style="display:inline-block;width:4px;height:4px;border-radius:50%;background:#ef4444;flex-shrink:0;"></span>${v.warn}</div>` : ''}
                    </td>
                    <td>
                      <div class="vac-date-cell">
                        <input type="number" step="0.5" min="0" class="input vac-row-days" data-pid="${p.id}" data-vidx="${vIdx}" value="${v.days}" style="width:58px;text-align:center;font-weight:600;">
                        <button type="button" class="btn-mini-sel btn-sel-vac-days" data-pid="${p.id}" data-vidx="${vIdx}" title="Asignar celda seleccionada en Excel para días">Sel</button>
                      </div>
                      ${v.daysRef ? `<span class="cell-ref-tag">Celda: ${v.daysRef}</span>` : ''}
                    </td>
                    <td style="text-align:center;">
                      <button type="button" class="btn-row-del" data-pid="${p.id}" data-vidx="${vIdx}" title="Eliminar ausencia" style="border:1px solid #fecaca;background:#fef2f2;color:#b91c1c;border-radius:4px;cursor:pointer;padding:4px 6px;display:inline-flex;align-items:center;justify-content:center;">
                        <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                          <polyline points="3 6 5 6 21 6"></polyline>
                          <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path>
                        </svg>
                      </button>
                    </td>
                  </tr>
                `).join("") : `
                  <tr>
                    <td colspan="5" style="text-align:center;padding:12px;color:var(--muted);font-style:italic;">
                      Sin ausencias registradas en este periodo. Puedes agregar filas manualmente o seleccionar un rango en la cuadrícula de Excel y hacer clic en "⚡ Cargar rango seleccionado".
                    </td>
                  </tr>
                `}
              </tbody>
            </table>
            ${p.linkedRanges ? `<div class="linked-ranges-note">Rangos vinculados: <strong>${p.linkedRanges}</strong></div>` : ''}
          </div>

          <div class="period-warn-notice${p.balance < 0 ? ' negative' : ''}">
            <strong>${p.balance < 0 ? `${Math.abs(p.balance)} días en deuda` : `${p.balance} días de saldo`}</strong>
            <p>${p.balance < 0
            ? `Este periodo tiene ${Math.abs(p.balance)} día(s) en negativo. Se descontarán automáticamente al inicio del siguiente periodo (FIFO).`
            : `El saldo disponible se acumula al siguiente periodo (FIFO). Este aviso no bloquea la importación.`}
            </p>
          </div>

          <button type="button" class="btn-del-period" data-pid="${p.id}">
            <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="margin-right:4px;">
              <polyline points="3 6 5 6 21 6"></polyline>
              <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path>
            </svg> Eliminar periodo
          </button>
        `;

        // 1. Selector de inicio de periodo desde Excel
        const btnStart = body.querySelector(".btn-sel-start");
        if (btnStart) {
          btnStart.addEventListener("click", (e) => {
            e.stopPropagation();
            const minC = Math.min(state.selection.startCol, state.selection.endCol);
            const minR = Math.min(state.selection.startRow, state.selection.endRow);
            const cKey = colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = parseExcelDate(rawVal);
            if (d) {
              p.startDate = toISODate(d);
              p.startCellRef = cKey;
              recalcularFifoExcel(state.periods);
              renderPeriods();
            } else {
              if (window.Vac && typeof window.Vac.toast === "function") {
                window.Vac.toast("warn", "Fecha no reconocida", `La celda ${cKey} contiene "${rawVal || 'vacío'}", no se pudo interpretar como fecha.`);
              } else {
                alert(`La celda ${cKey} no contiene una fecha válida.`);
              }
            }
          });
        }

        const inputStart = body.querySelector(".input-period-start");
        if (inputStart) {
          inputStart.addEventListener("change", (e) => {
            const val = e.target.value;
            if (val) {
              const y = parseInt(val.split("-")[0], 10);
              if (y < 1000) return; // Usuario aún escribiendo el año
              if (val < MIN_DATE_ISO || val > getTodayISO()) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Fecha no permitida", "El inicio del periodo no puede ser anterior a 1978 ni futuro.");
                }
                e.target.value = p.startDate || "";
                return;
              }
            }
            p.startDate = val;
            recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        }

        // 2. Selector de fin de periodo desde Excel
        const btnEnd = body.querySelector(".btn-sel-end");
        if (btnEnd) {
          btnEnd.addEventListener("click", (e) => {
            e.stopPropagation();
            const minC = Math.min(state.selection.startCol, state.selection.endCol);
            const minR = Math.min(state.selection.startRow, state.selection.endRow);
            const cKey = colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = parseExcelDate(rawVal);
            if (d) {
              p.endDate = toISODate(d);
              p.endCellRef = cKey;
              recalcularFifoExcel(state.periods);
              renderPeriods();
            } else {
              if (window.Vac && typeof window.Vac.toast === "function") {
                window.Vac.toast("warn", "Fecha no reconocida", `La celda ${cKey} contiene "${rawVal || 'vacío'}", no se pudo interpretar como fecha.`);
              } else {
                alert(`La celda ${cKey} no contiene una fecha válida.`);
              }
            }
          });
        }

        const inputEnd = body.querySelector(".input-period-end");
        if (inputEnd) {
          inputEnd.addEventListener("change", (e) => {
            const val = e.target.value;
            if (val) {
              const y = parseInt(val.split("-")[0], 10);
              if (y < 1000) return; // Usuario aún escribiendo el año
              if (val < MIN_DATE_ISO || val > getMaxPeriodEndISO()) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Fecha no permitida", "El fin del periodo no puede ser anterior a 1978 ni posterior al próximo año laboral.");
                }
                e.target.value = p.endDate || "";
                return;
              }
            }
            p.endDate = val;
            recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        }

        // 3. Días otorgados (se mantiene como está, input numérico editable sin selector excel)
        const inputGranted = body.querySelector(".input-period-granted");
        if (inputGranted) {
          inputGranted.addEventListener("input", (e) => {
            p.granted = parseFloat(e.target.value) || 0;
            recalcularFifoExcel(state.periods);
            const headerStats = card.querySelector(".period-stats-row");
            if (headerStats) {
              headerStats.innerHTML = `
                <span class="stat-bubble">Otorgados <strong>${p.granted}</strong></span>
                <span class="stat-bubble">Acumulado <strong>${p.accumulated}</strong></span>
                <span class="stat-bubble">Saldo <strong>${p.balance}</strong></span>
              `;
            }
            const headerMath = card.querySelector(".period-sub-math");
            if (headerMath) {
              headerMath.textContent = `Disponibles: ${p.granted} otorgados + ${p.accumulated} acumulados = ${p.granted + p.accumulated} días · Gozados: ${p.gozados}`;
            }
            const warnNotice = body.querySelector(".period-warn-notice strong");
            if (warnNotice) warnNotice.textContent = `${p.balance} días pendientes`;
          });
        }

        // 4. Cargar ausencias del rango seleccionado en Excel
        const btnExtract = body.querySelector(".btn-extract-sel");
        if (btnExtract) {
          btnExtract.addEventListener("click", (e) => {
            e.stopPropagation();
            const sel = state.selection;
            if (!sel) return;
            const minC = Math.min(sel.startCol, sel.endCol);
            const maxC = Math.max(sel.startCol, sel.endCol);
            const minR = Math.min(sel.startRow, sel.endRow);
            const maxR = Math.max(sel.startRow, sel.endRow);

            const newVacations = [];
            const rowsWithWarnings = [];

            for (let r = minR; r <= maxR; r++) {
              const startKey = colIndexToName(minC) + (r + 1);
              const valStart = state.gridCells[startKey];
              // Saltar filas vacías o de encabezados/totales
              if (!valStart || String(valStart).trim() === "" || String(valStart).toLowerCase().includes("total") || String(valStart).toLowerCase().includes("del:")) continue;

              let valEnd = valStart;
              let endKey = startKey;
              if (maxC > minC) {
                endKey = colIndexToName(minC + 1) + (r + 1);
                valEnd = state.gridCells[endKey] || valStart;
              }

              let valDays = null;
              if (maxC >= minC + 2) {
                const daysKey = colIndexToName(minC + 2) + (r + 1);
                const rawDays = parseFloat(state.gridCells[daysKey]);
                if (!isNaN(rawDays) && rawDays > 0) valDays = rawDays;
              }

              const dStart = parseExcelDate(valStart);
              const dEnd = parseExcelDate(valEnd);

              let finalStart = "";
              let finalEnd = "";
              let rowWarning = null;

              if (dStart && esFechaValidaVacacion(dStart)) {
                finalStart = toISODate(dStart);
              }
              if (dEnd && esFechaValidaVacacion(dEnd)) {
                finalEnd = toISODate(dEnd);
              }

              // Diagnóstico y recuperación de filas dudosas:
              if (finalStart && !finalEnd && valEnd && String(valEnd).trim() !== "") {
                finalEnd = finalStart;
                rowWarning = `La fecha fin en ${endKey} ("${valEnd}") era dudosa; se usó la fecha de inicio.`;
                rowsWithWarnings.push(`Fila ${newVacations.length + 1} (${endKey})`);
              } else if (!finalStart && finalEnd && valStart && String(valStart).trim() !== "") {
                finalStart = finalEnd;
                rowWarning = `La fecha inicio en ${startKey} ("${valStart}") era dudosa; se usó la fecha de fin.`;
                rowsWithWarnings.push(`Fila ${newVacations.length + 1} (${startKey})`);
              } else if (!finalStart && !finalEnd) {
                if (valDays !== null) {
                  // Conservar la fila con aviso para que el usuario no pierda el registro
                  rowWarning = `Revisa las fechas de esta fila (en Excel: "${valStart}" - "${valEnd}").`;
                  rowsWithWarnings.push(`Fila ${newVacations.length + 1}`);
                } else {
                  continue;
                }
              }

              // Detectar si hubo auto-corrección de mes (ej. '112')
              if (!rowWarning) {
                if (valEnd && String(valEnd).includes("112")) {
                  rowWarning = `Mes corregido en ${endKey} ("${valEnd}" → ${finalEnd}).`;
                  rowsWithWarnings.push(`Fila ${newVacations.length + 1}`);
                } else if (valStart && String(valStart).includes("112")) {
                  rowWarning = `Mes corregido en ${startKey} ("${valStart}" → ${finalStart}).`;
                  rowsWithWarnings.push(`Fila ${newVacations.length + 1}`);
                }
              }

              let computedDays = valDays;
              if (computedDays === null) {
                if (finalStart && finalEnd) {
                  const ds = new Date(finalStart);
                  const de = new Date(finalEnd);
                  if (de >= ds) {
                    computedDays = Math.round(Math.abs(de - ds) / (1000 * 60 * 60 * 24)) + 1;
                  } else {
                    computedDays = 1;
                  }
                } else {
                  computedDays = 1;
                }
              }

              newVacations.push({
                num: newVacations.length + 1,
                start: finalStart,
                startRef: startKey,
                end: finalEnd,
                endRef: endKey,
                days: computedDays,
                warn: rowWarning
              });
            }

            if (newVacations.length > 0) {
              p.vacations = newVacations;
              p.linkedRanges = getRangeString(sel);
              recalcularFifoExcel(state.periods);
              renderPeriods();
              if (window.Vac && typeof window.Vac.toast === "function") {
                if (rowsWithWarnings.length > 0) {
                  window.Vac.toast("warning", "Revisión de fechas requerida", `Se extrajeron ${newVacations.length} ausencias, pero se detectaron ${rowsWithWarnings.length} fecha(s) ajustadas (ej. mes '112'). Revisa las celdas señaladas.`);
                } else {
                  window.Vac.toast("success", "Ausencias cargadas", `Se extrajeron ${newVacations.length} ausencia(s) del rango ${getRangeString(sel)}.`);
                }
              }
            } else {
              if (window.Vac && typeof window.Vac.toast === "function") {
                window.Vac.toast("info", "Sin datos de ausencia", `No se detectaron fechas válidas en el rango ${getRangeString(sel)}.`);
              }
            }
          });
        }

        // 5. Agregar fila de ausencia manual
        const addVacBtn = body.querySelector(".btn-add-vac");
        if (addVacBtn) {
          addVacBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            if (!p.vacations) p.vacations = [];
            p.vacations.push({
              num: p.vacations.length + 1,
              start: "",
              startRef: "",
              end: "",
              endRef: "",
              days: 1
            });
            recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        }

        // 6. Eliminar fila de ausencia
        body.querySelectorAll(".btn-row-del").forEach(btn => {
          btn.addEventListener("click", (e) => {
            e.stopPropagation();
            const vIdx = parseInt(btn.dataset.vidx, 10);
            if (!isNaN(vIdx) && p.vacations) {
              p.vacations.splice(vIdx, 1);
              p.vacations.forEach((v, i) => v.num = i + 1);
              recalcularFifoExcel(state.periods);
              renderPeriods();
            }
          });
        });

        // 7. Usar selección para inicio de ausencia individual
        body.querySelectorAll(".btn-sel-vac-start").forEach(btn => {
          btn.addEventListener("click", (e) => {
            e.stopPropagation();
            const vIdx = parseInt(btn.dataset.vidx, 10);
            const v = p.vacations[vIdx];
            if (!v) return;

            const minC = Math.min(state.selection.startCol, state.selection.endCol);
            const minR = Math.min(state.selection.startRow, state.selection.endRow);
            const cKey = colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = parseExcelDate(rawVal);
            if (d) {
              v.start = toISODate(d);
              v.startRef = cKey;
              if (!v.end) {
                v.end = v.start;
                v.endRef = cKey;
              }
              const d1 = parseExcelDate(v.start);
              const d2 = parseExcelDate(v.end);
              if (d1 && d2 && d2 >= d1) {
                v.days = Math.round(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)) + 1;
              }
              recalcularFifoExcel(state.periods);
              renderPeriods();
            } else {
              alert(`La celda ${cKey} no contiene una fecha válida.`);
            }
          });
        });

        // 8. Usar selección para fin de ausencia individual
        body.querySelectorAll(".btn-sel-vac-end").forEach(btn => {
          btn.addEventListener("click", (e) => {
            e.stopPropagation();
            const vIdx = parseInt(btn.dataset.vidx, 10);
            const v = p.vacations[vIdx];
            if (!v) return;

            const minC = Math.min(state.selection.startCol, state.selection.endCol);
            const minR = Math.min(state.selection.startRow, state.selection.endRow);
            const cKey = colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = parseExcelDate(rawVal);
            if (d) {
              v.end = toISODate(d);
              v.endRef = cKey;
              if (!v.start) {
                v.start = v.end;
                v.startRef = cKey;
              }
              const d1 = parseExcelDate(v.start);
              const d2 = parseExcelDate(v.end);
              if (d1 && d2 && d2 >= d1) {
                v.days = Math.round(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)) + 1;
              }
              recalcularFifoExcel(state.periods);
              renderPeriods();
            } else {
              alert(`La celda ${cKey} no contiene una fecha válida.`);
            }
          });
        });

        // 8b. Usar selección para Total días de ausencia individual
        body.querySelectorAll(".btn-sel-vac-days").forEach(btn => {
          btn.addEventListener("click", (e) => {
            e.stopPropagation();
            const vIdx = parseInt(btn.dataset.vidx, 10);
            const v = p.vacations[vIdx];
            if (!v) return;

            const minC = Math.min(state.selection.startCol, state.selection.endCol);
            const minR = Math.min(state.selection.startRow, state.selection.endRow);
            const cKey = colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const num = parseFloat(rawVal);
            if (!isNaN(num) && num >= 0) {
              v.days = num;
              v.daysRef = cKey;
              recalcularFifoExcel(state.periods);
              renderPeriods();
            } else {
              alert(`La celda ${cKey} ("${rawVal || 'vacío'}") no es un número válido.`);
            }
          });
        });

        // 9. Input de fechas de ausencia (con protección para no interrumpir tecleo de año)
        body.querySelectorAll(".vac-row-start, .vac-row-end").forEach(input => {
          input.addEventListener("change", (e) => {
            const vIdx = parseInt(e.target.dataset.vidx, 10);
            const v = p.vacations[vIdx];
            if (!v) return;

            const row = e.target.closest("tr");
            const startInput = row.querySelector(".vac-row-start");
            const endInput = row.querySelector(".vac-row-end");
            let startVal = startInput.value;
            let endVal = endInput.value;
            const hoyISO = getTodayISO();

            if (startVal) {
              const y = parseInt(startVal.split("-")[0], 10);
              // Si el usuario aún está tecleando los 4 dígitos (ej. escribió solo 2, 20 o 202):
              // NO lanzar error ni re-renderizar, permitir terminar de teclear
              if (y < 1000) return;
              if (startVal < MIN_DATE_ISO || startVal > hoyISO) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Fecha no permitida", "No se permiten fechas anteriores a 1978 ni fechas futuras para días gozados.");
                }
                startInput.value = v.start || "";
                return;
              }
            }

            if (endVal) {
              const y = parseInt(endVal.split("-")[0], 10);
              if (y < 1000) return;
              if (endVal < MIN_DATE_ISO || endVal > hoyISO) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Fecha no permitida", "No se permiten fechas anteriores a 1978 ni fechas futuras para días gozados.");
                }
                endInput.value = v.end || "";
                return;
              }
            }

            v.start = startVal;
            v.end = endVal;
            if (v.warn && v.start && v.end) {
              delete v.warn;
            }

            if (startVal && endVal) {
              const d1 = new Date(startVal);
              const d2 = new Date(endVal);
              if (d2 >= d1) {
                const diffDays = Math.round(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)) + 1;
                v.days = diffDays;
                const daysInput = row.querySelector(".vac-row-days");
                if (daysInput) daysInput.value = diffDays;
              }
            }
            recalcularFifoExcel(state.periods);
            renderPeriods();
          });

          // En blur, si dejó un año incompleto (< 1000):
          input.addEventListener("blur", (e) => {
            const vIdx = parseInt(e.target.dataset.vidx, 10);
            const v = p.vacations[vIdx];
            if (!v) return;
            const val = e.target.value;
            if (val) {
              const y = parseInt(val.split("-")[0], 10);
              if (y < 1000) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Año incompleto", "Por favor ingresa un año completo de 4 dígitos (ej. 2023).");
                }
                e.target.value = (e.target.classList.contains("vac-row-start") ? v.start : v.end) || "";
              }
            }
          });
        });

        // 10. Input de días de ausencia (editable libremente: admite 0.5, feriados, etc.)
        body.querySelectorAll(".vac-row-days").forEach(input => {
          input.addEventListener("input", (e) => {
            const vIdx = parseInt(e.target.dataset.vidx, 10);
            const v = p.vacations[vIdx];
            if (!v) return;
            v.days = parseFloat(e.target.value) || 0;
            recalcularFifoExcel(state.periods);
            const headerMath = card.querySelector(".period-sub-math");
            if (headerMath) {
              headerMath.textContent = `Disponibles: ${p.granted} otorgados + ${p.accumulated} acumulados = ${p.granted + p.accumulated} días · Gozados: ${p.gozados}`;
            }
            const headerStats = card.querySelector(".period-stats-row");
            if (headerStats) {
              headerStats.innerHTML = `
                <span class="stat-bubble">Otorgados <strong>${p.granted}</strong></span>
                <span class="stat-bubble">Acumulado <strong>${p.accumulated}</strong></span>
                <span class="stat-bubble">Saldo <strong>${p.balance}</strong></span>
              `;
            }
            const warnNotice = body.querySelector(".period-warn-notice strong");
            if (warnNotice) {
              warnNotice.textContent = p.balance < 0 ? `${Math.abs(p.balance)} días en deuda` : `${p.balance} días de saldo`;
            }
            const warnBox = body.querySelector(".period-warn-notice");
            if (warnBox) {
              warnBox.classList.toggle("negative", p.balance < 0);
            }
          });

          input.addEventListener("change", () => {
            recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        });

        // 11. Eliminar periodo
        const delBtn = body.querySelector(".btn-del-period");
        if (delBtn) {
          delBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            if (state.periods.length > 1) {
              state.periods = state.periods.filter(item => item.id !== p.id);
              recalcularFifoExcel(state.periods);
              renderPeriods();
            }
          });
        }

        card.appendChild(body);
      }

      list.appendChild(card);
    });
  }

  // -------------------------------------------------------------
  // PASOS 5 Y 6: VISTA PREVIA Y CONFIRMACIÓN
  // -------------------------------------------------------------
  function actualizarVistaPreviaYConfirmacion() {
    const isManual = (state.mainMode === "new" && state.newMode === "manual");
    const emp = state.employee;
    const periods = isManual ? state.manualPeriods : state.periods;

    const totalPeriods = periods.length;
    let totalGozados = 0;
    let warnCount = 0;

    periods.forEach(p => {
      totalGozados += Number(p.gozados) || 0;
      if (p.balance !== 0) warnCount++;
    });

    const prevEmpCount = $("#prevEmpCount");
    if (prevEmpCount) prevEmpCount.textContent = "1";
    const prevPeriodCount = $("#prevPeriodCount");
    if (prevPeriodCount) prevPeriodCount.textContent = totalPeriods;
    const prevDaysCount = $("#prevDaysCount");
    if (prevDaysCount) prevDaysCount.textContent = `${totalGozados} días gozados en total`;
    const prevWarnCount = $("#prevWarnCount");
    if (prevWarnCount) prevWarnCount.textContent = warnCount;

    const previewCard = $("#previewCardFull");
    if (previewCard) {
      const avatar = previewCard.querySelector(".avatar-circle");
      if (avatar) {
        const parts = (emp.nombre || "Emp").trim().split(/\s+/);
        avatar.textContent = parts.length > 1 ? (parts[0][0] + parts[parts.length - 1][0]).toUpperCase() : parts[0].substring(0, 2).toUpperCase();
      }

      const title = previewCard.querySelector("h3");
      if (title) title.textContent = emp.nombre;

      const sub = previewCard.querySelector(".preview-card-header p");
      if (sub) sub.textContent = `${emp.codigo || 'EMP'} · ${emp.empresa || 'Empresa'} · ${emp.correo || 'sin correo'}`;

      const tbody = previewCard.querySelector("tbody");
      if (tbody) {
        tbody.innerHTML = periods.map(p => {
          const numVac = (p.vacations || []).length;
          const reglaText = `${emp.reglaBase || 15} base · +${emp.reglaIncremento || 0}/año · tope ${emp.reglaTope || 30} · derecho a los ${emp.mesesDerechoVacaciones || 12} meses`;
          return `
            <tr>
              <td>
                <strong>${p.rangeLabel || p.title}</strong>
                <small class="row-sub">${numVac} registro(s) de vacaciones</small>
              </td>
              <td>${p.granted} días</td>
              <td>${p.accumulated} días</td>
              <td>${p.gozados} días</td>
              <td><strong class="${p.balance < 0 ? 'text-danger' : 'text-warn'}">${p.balance} días</strong></td>
              <td>${reglaText}</td>
            </tr>
          `;
        }).join("");
      }
    }

    const confirmFileName = $("#confirmFileName");
    if (confirmFileName) confirmFileName.textContent = isManual ? "Registro manual (sin Excel)" : (state.file || "Libro1.xlsx");
    const confirmColabName = $("#confirmColabName");
    if (confirmColabName) confirmColabName.textContent = `${emp.nombre} · ${emp.codigo || 'EMP'}`;
    const confirmPeriodsCount = $("#confirmPeriodsCount");
    if (confirmPeriodsCount) confirmPeriodsCount.textContent = totalPeriods;
    const confirmAbsencesCount = $("#confirmAbsencesCount");
    if (confirmAbsencesCount) {
      let absCount = 0;
      periods.forEach(p => { absCount += (p.vacations || []).length; });
      confirmAbsencesCount.textContent = absCount;
    }

    const idExcelName = $("#idExcelName");
    if (idExcelName) idExcelName.textContent = emp.nombre;
    const idTargetName = $("#idTargetName");
    if (idTargetName) idTargetName.textContent = emp.nombre;
    const idLabelTarget = $("#idLabelTarget");
    if (idLabelTarget) idLabelTarget.textContent = emp.nombre;

    const succName = $("#succName");
    if (succName) succName.textContent = emp.nombre;
    const succCountPeriods = $("#succCountPeriods");
    if (succCountPeriods) succCountPeriods.textContent = totalPeriods;
  }

  // -------------------------------------------------------------
  // GESTIÓN DEL STEPPER Y PANELES
  // -------------------------------------------------------------
  function setStep(newStep) {
    if (newStep < 0 || newStep > 5) return;
    const isManual = (state.mainMode === "new" && state.newMode === "manual");

    state.step = newStep;
    if (newStep > state.maxStep) state.maxStep = newStep;

    $$(".stepper button").forEach((btn, idx) => {
      btn.classList.toggle("current", idx === newStep);
      btn.classList.toggle("completed", idx < newStep);
      btn.disabled = idx > state.maxStep;
    });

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

    if (stepActions) {
      stepActions.hidden = (newStep === 0 || newStep === 5);
    }
    if (fileChip) {
      fileChip.hidden = (newStep === 0 || isManual);
      const chipName = $("#fileChipName");
      if (chipName) chipName.textContent = state.file || "Libro1.xlsx";
    }

    const mappingPanel = $("#mappingPanel");
    const periodPanel = $("#periodPanel");
    const workspace = $("#workspace");
    const workTitle = $("#workTitle");
    const workSub = $("#workSub");

    if (newStep >= 1 && newStep <= 3) {
      if (newStep === 1) {
        if (mappingPanel) mappingPanel.hidden = true;
        if (periodPanel) periodPanel.hidden = true;
        if (workspace) workspace.classList.remove("with-panel");
        if (workTitle) workTitle.textContent = "Explora la estructura del archivo";
        if (workSub) workSub.textContent = "Revisa las hojas y localiza la información de " + (state.file || "tu archivo") + ".";
      } else if (newStep === 2) {
        if (mappingPanel) mappingPanel.hidden = false;
        if (periodPanel) periodPanel.hidden = true;
        if (workspace) workspace.classList.add("with-panel");
        if (workTitle) workTitle.textContent = "Selecciona y asigna los datos";
        if (workSub) workSub.textContent = "Arrastra sobre la cuadrícula para seleccionar celdas o rangos.";

        const formExisting = $("#formExisting");
        const formNew = $("#formNew");
        const titleEl = $("#step3PanelTitle");
        const subEl = $("#step3PanelSub");

        if (state.mainMode === "existing") {
          if (titleEl) titleEl.textContent = "Colaborador existente";
          if (subEl) subEl.textContent = "Verifica los datos vinculados del colaborador seleccionado en el directorio.";
          if (formExisting) formExisting.hidden = false;
          if (formNew) formNew.hidden = true;
          state.employeeMode = "existing";
        } else {
          if (titleEl) titleEl.textContent = "Registrar nuevo colaborador";
          if (subEl) subEl.textContent = "Completa los datos y la regla del nuevo colaborador.";
          if (formExisting) formExisting.hidden = true;
          if (formNew) formNew.hidden = false;
          state.employeeMode = "new";
        }
      } else if (newStep === 3) {
        if (mappingPanel) mappingPanel.hidden = true;
        if (periodPanel) periodPanel.hidden = false;
        if (workspace) workspace.classList.add("with-panel");
        if (workTitle) workTitle.textContent = "Selecciona los rangos de cada periodo";
        if (workSub) workSub.textContent = "Arrastra sobre la cuadrícula para seleccionar celdas o rangos.";
        renderPeriods();
      }
      updateSelectionVisuals();
    }

    if (newStep === 4 || newStep === 5) {
      actualizarVistaPreviaYConfirmacion();
    }

    if (newStep === 5) {
      $("#confirmScreen").hidden = false;
      $("#successScreen").hidden = true;
    }
  }

  // -------------------------------------------------------------
  // INICIALIZACIÓN DE EVENTOS DEL DOM
  // -------------------------------------------------------------
  function initMesesDerechoHandlers() {
    function setupMeses(selectSel, wrapSel, customSel, hiddenSel) {
      const sel = $(selectSel);
      const wrap = $(wrapSel);
      const custom = $(customSel);
      const hidden = $(hiddenSel);
      if (!sel || !wrap || !custom || !hidden) return;

      sel.addEventListener("change", () => {
        if (sel.value === "custom") {
          wrap.style.display = "flex";
          custom.focus();
          const val = parseInt(custom.value, 10);
          hidden.value = (!isNaN(val) && val > 0) ? String(val) : "12";
        } else {
          wrap.style.display = "none";
          hidden.value = sel.value;
        }
      });

      custom.addEventListener("input", () => {
        const val = parseInt(custom.value, 10);
        hidden.value = (!isNaN(val) && val > 0) ? String(val) : "12";
      });
    }

    setupMeses("#manualMesesDerechoSelect", "#manualMesesCustomWrap", "#manualMesesDerechoCustom", "#manualMesesDerecho");
    setupMeses("#newMesesDerechoSelect", "#newMesesCustomWrap", "#newMesesDerechoCustom", "#newMesesDerecho");
  }

  function initEvents() {
    // 1. SELECTOR INICIAL DE MODALIDAD (Existente vs Nuevo)
    const optExisting = $("#optExisting");
    const optNew = $("#optNew");
    const flowExistingContainer = $("#flowExistingContainer");
    const flowNewContainer = $("#flowNewContainer");

    if (optExisting && optNew) {
      optExisting.addEventListener("click", () => {
        optExisting.classList.add("selected");
        optNew.classList.remove("selected");
        if (flowExistingContainer) flowExistingContainer.hidden = false;
        if (flowNewContainer) flowNewContainer.hidden = true;
        state.mainMode = "existing";
        const sel = $("#existingEmpSelect");
        if (sel) actualizarFichaExistente(sel.value);
      });

      optNew.addEventListener("click", () => {
        optNew.classList.add("selected");
        optExisting.classList.remove("selected");
        if (flowExistingContainer) flowExistingContainer.hidden = true;
        if (flowNewContainer) flowNewContainer.hidden = false;
        state.mainMode = "new";
      });
    }

    // 2. SELECTOR SUB-MODALIDAD NUEVO (Excel vs Manual)
    const optNewWithExcel = $("#optNewWithExcel");
    const optNewManual = $("#optNewManual");
    const newWithExcelSubflow = $("#newWithExcelSubflow");
    const newManualSubflow = $("#newManualSubflow");

    if (optNewWithExcel && optNewManual) {
      optNewWithExcel.addEventListener("click", () => {
        optNewWithExcel.classList.add("selected");
        optNewManual.classList.remove("selected");
        if (newWithExcelSubflow) newWithExcelSubflow.hidden = false;
        if (newManualSubflow) newManualSubflow.hidden = true;
        state.newMode = "excel";
      });

      optNewManual.addEventListener("click", () => {
        optNewManual.classList.add("selected");
        optNewWithExcel.classList.remove("selected");
        if (newWithExcelSubflow) newWithExcelSubflow.hidden = true;
        if (newManualSubflow) newManualSubflow.hidden = false;
        state.newMode = "manual";
        actualizarPeriodosManualesDesdeForm();
      });
    }

    // 3. BUSCADOR INTELIGENTE DE COLABORADORES (optimizado para 1,200+ registros)
    initSearchableEmployee();

    // 4. RECALCULO AUTOMÁTICO EN FORMULARIO MANUAL
    initMesesDerechoHandlers();

    ["#manualIngreso", "#manualBase", "#manualIncremento", "#manualDesdeN", "#manualTope", "#manualMesesDerechoSelect", "#manualMesesDerechoCustom"].forEach(sel => {
      const el = $(sel);
      if (el) {
        el.addEventListener("input", actualizarPeriodosManualesDesdeForm);
        el.addEventListener("change", actualizarPeriodosManualesDesdeForm);
      }
    });

    const btnManualAddPeriod = $("#btnManualAddPeriod");
    if (btnManualAddPeriod) {
      btnManualAddPeriod.addEventListener("click", () => {
        const last = state.manualPeriods[state.manualPeriods.length - 1];
        const nextId = (last ? last.id : 0) + 1;
        const base = Number($("#manualBase")?.value) || 15;
        const inc = Number($("#manualIncremento")?.value) || 1;
        const desdeN = Number($("#manualDesdeN")?.value) || 2;
        const tope = Number($("#manualTope")?.value) || 30;
        const otorgados = calcularDiasRegla(base, inc, desdeN, tope, nextId);

        let inicioDate = new Date();
        if (last && last.acreditacion) {
          inicioDate = new Date(last.acreditacion);
        }
        const finDate = new Date(inicioDate);
        finDate.setFullYear(finDate.getFullYear() + 1);
        finDate.setDate(finDate.getDate() - 1);
        const acredDate = new Date(inicioDate);
        acredDate.setFullYear(acredDate.getFullYear() + 1);

        state.manualPeriods.push({
          id: nextId,
          title: `Periodo ${nextId} (${inicioDate.getFullYear()}–${acredDate.getFullYear()})`,
          etiqueta: `${inicioDate.getFullYear()}–${acredDate.getFullYear()}`,
          rangeLabel: `${formatearFechaCorta(inicioDate)} · ${formatearFechaCorta(finDate)}`,
          inicio: inicioDate.toISOString().split("T")[0],
          fin: finDate.toISOString().split("T")[0],
          acreditacion: acredDate.toISOString().split("T")[0],
          diasDuracion: 365,
          aniversario: nextId,
          granted: otorgados,
          accumulated: 0,
          gozados: 0,
          balance: otorgados,
          vacations: []
        });

        recalcularFifoManual(state.manualPeriods);
        renderManualPeriods();
      });
    }

    // 5. CONTINUAR A VISTA PREVIA DESDE MANUAL
    const btnManualToPreview = $("#btnManualToPreview");
    if (btnManualToPreview) {
      btnManualToPreview.addEventListener("click", () => {
        state.employee = {
          nombre: $("#manualNombre")?.value || "Nuevo Colaborador",
          codigo: $("#manualCodigo")?.value || "EMP-129",
          empresa: $("#manualEmpresa")?.value || "Empresa Central",
          departamento: $("#manualDepto")?.value || "Recepción",
          puesto: $("#manualPuesto")?.value || "Colaborador",
          ingreso: $("#manualIngreso")?.value || "2024-03-15",
          correo: $("#manualCorreo")?.value || "",
          telefono: $("#manualTelefono")?.value || "",
          reglaBase: Number($("#manualBase")?.value) || 15,
          reglaIncremento: Number($("#manualIncremento")?.value) || 1,
          reglaTope: Number($("#manualTope")?.value) || 30,
          reglaDesdeAniversario: Number($("#manualDesdeN")?.value) || 2,
          mesesDerechoVacaciones: Number($("#manualMesesDerecho")?.value) || 12
        };

        state.maxStep = 4;
        setStep(4);
      });
    }

    // 6. EVENTOS DE ARCHIVO REAL (BOTÓN Y DRAG & DROP)
    const fileInput = $("#fileInput");

    $$(".pick-file-btn").forEach(btn => {
      btn.addEventListener("click", () => {
        if (fileInput) {
          fileInput.value = ""; // Limpiar siempre para permitir subir el mismo archivo u otro nuevo
          fileInput.click();
        }
      });
    });

    if (fileInput) {
      fileInput.addEventListener("change", () => {
        if (fileInput.files && fileInput.files.length > 0) {
          processSelectedFile(fileInput.files[0]);
        }
      });
    }

    // Drag & Drop real en las dropzones
    $$(".dropzone").forEach(dz => {
      dz.addEventListener("dragover", (e) => {
        e.preventDefault();
        dz.classList.add("dragover");
      });
      dz.addEventListener("dragleave", () => {
        dz.classList.remove("dragover");
      });
      dz.addEventListener("drop", (e) => {
        e.preventDefault();
        dz.classList.remove("dragover");
        if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length > 0) {
          processSelectedFile(e.dataTransfer.files[0]);
        }
      });
    });

    // Botón de archivo de ejemplo
    $$(".btn-use-sample").forEach(btn => {
      btn.addEventListener("click", () => {
        loadSampleFile();
      });
    });

    // Botón de quitar archivo
    const clearFile = $("#clearFile");
    if (clearFile) {
      clearFile.addEventListener("click", () => {
        state.maxStep = 0;
        state.workbook = null;
        state.file = "";
        if (fileInput) fileInput.value = "";
        setStep(0);
      });
    }

    // 7. STEPPER CLICKS
    $$(".stepper button").forEach(btn => {
      btn.addEventListener("click", () => {
        const s = parseInt(btn.dataset.step, 10);
        if (s <= state.maxStep) setStep(s);
      });
    });

    // 8. PREV / NEXT BUTTONS
    const prevBtn = $("#prevBtn");
    const nextBtn = $("#nextBtn");

    if (prevBtn) {
      prevBtn.addEventListener("click", () => {
        if (state.step === 4 && state.mainMode === "new" && state.newMode === "manual") {
          setStep(0);
        } else if (state.step > 0) {
          setStep(state.step - 1);
        }
      });
    }

    if (nextBtn) {
      nextBtn.addEventListener("click", () => {
        if (state.step === 2 && state.mainMode === "new") {
          state.employee = {
            id: 999,
            nombre: $("#newName")?.value || "Nuevo Colaborador",
            codigo: "EMP-NEW",
            correo: $("#newEmail")?.value || "",
            telefono: $("#newPhone")?.value || "",
            empresa: $("#newCompany")?.value || "Hotel Marqués Reforma",
            departamento: $("#newDept")?.value || "Ventas",
            puesto: "Colaborador",
            ingreso: $("#newIngreso")?.value || "2024-03-15",
            reglaBase: Number($("#newBase")?.value) || 15,
            reglaIncremento: Number($("#newIncremento")?.value) || 1,
            reglaTope: Number($("#newTope")?.value) || 24,
            reglaDesdeAniversario: Number($("#newDesdeN")?.value) || 2,
            mesesDerechoVacaciones: Number($("#newMesesDerecho")?.value) || 12
          };
        }
        if (state.step < 5) setStep(state.step + 1);
      });
    }

    // 9. PASO 3: TABS ASIGNAR (EXISTENTE VS NUEVO)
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

    // Botones "Usar selección" en Paso 3
    const btnUseRangeName = $("#btnUseRangeName");
    if (btnUseRangeName) {
      btnUseRangeName.addEventListener("click", () => {
        const selText = getSelectedTextFromGrid();
        const detectedName = $("#detectedName");
        if (detectedName && selText) detectedName.value = selText;
        const selStr = getRangeString(state.selection);
        const originLabel = btnUseRangeName.closest(".field-detect")?.querySelector(".hint-muted");
        if (originLabel) originLabel.textContent = "Origen: " + selStr;
      });
    }

        const btnUseRangeNewDept = $("#btnUseRangeNewDept");
    if (btnUseRangeNewDept) {
      btnUseRangeNewDept.addEventListener("click", () => {
        const selText = getSelectedTextFromGrid();
        const newDept = $("#newDept");
        if (newDept && selText) newDept.value = selText;
      });
    }

    const btnUseRangeNewName = $("#btnUseRangeNewName");
    if (btnUseRangeNewName) {
      btnUseRangeNewName.addEventListener("click", () => {
        const selText = getSelectedTextFromGrid();
        const newName = $("#newName");
        if (newName && selText) newName.value = selText;
        const selStr = getRangeString(state.selection);
        const originLabel = btnUseRangeNewName.closest(".field")?.querySelector(".hint-muted");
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

    // 10. PASO 4: AGREGAR PERIODO EXCEL
    const addPeriodBtn = $("#addPeriod");
    if (addPeriodBtn) {
      addPeriodBtn.addEventListener("click", () => {
        const nextId = state.periods.length + 1;
        state.periods.push({
          id: nextId,
          title: "Periodo " + nextId,
          startDate: "",
          startCellRef: "",
          endDate: "",
          endCellRef: "",
          rangeLabel: "Sin definir",
          granted: 15,
          accumulated: 0,
          balance: 15,
          gozados: 0,
          linkedRanges: "",
          expanded: true,
          vacations: []
        });
        renderPeriods();
      });
    }

    // 11. PASO 6: CONFIRMACIÓN Y GUARDADO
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

  // -------------------------------------------------------------
  // ARRANQUE
  // -------------------------------------------------------------
  document.addEventListener("DOMContentLoaded", () => {
    renderSpreadsheet();
    renderSheetTabs();
    initEvents();
    updateSelectionVisuals();
    actualizarPeriodosManualesDesdeForm();
  });
})();