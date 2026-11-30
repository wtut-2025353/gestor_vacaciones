/* ==========================================================================
 * importacion/dates.js — ExcelParser: parsing resiliente de fechas heterogéneas
 * provenientes de Excel (Date, serial numérico, "22-Dec-23", "22/112/2023",
 * "YYYY-MM-DD", etc.) y normalización a ISO para el backend.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const MIN_YEAR = 1978;
  const MIN_DATE_ISO = "1978-01-01";

  function formatearFechaCorta(d) {
    if (!d) return "";
    const meses = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];
    return `${d.getDate()} ${meses[d.getMonth()]} ${d.getFullYear()}`;
  }

  function toISODate(d) {
    if (!d || isNaN(d.getTime())) return "";
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  }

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

  function parseExcelDate(val, maxYear, preferredOrder) {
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

    // Formato con mes textual (ej. 22-Dec-23, 1-Feb-24)
    const dashParts = str.split(/[- /.]+/);
    if (dashParts.length === 3) {
      const dRaw = dashParts[0].trim();
      const mRaw = dashParts[1].trim();
      const yRaw = dashParts[2].trim();
      const mKey = mRaw.toLowerCase().substring(0, 3);
      if (monthMap[mKey] !== undefined) {
        const y = sanitizarAnio(parseInt(yRaw, 10), maxYear);
        const m = monthMap[mKey] + 1;
        const d = sanitizarDia(dRaw);
        if (y && d && m) {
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
        } else if (preferredOrder === "MDY") {
          m = sanitizarMes(p1Raw);
          d = sanitizarDia(p2Raw);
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

  /**
   * Normaliza cualquier representación de fecha a ISO "YYYY-MM-DD".
   * Devuelve null si no puede interpretarse. Se usa antes de enviar al backend
   * para garantizar que nunca llegue una fecha final anterior a la inicial ni
   * un formato ambiguo (DD/MM vs MM/DD vs ISO).
   */
  function normalizarFechaISO(valor) {
    if (valor == null || valor === "") return null;
    if (valor instanceof Date) {
      return isNaN(valor.getTime()) ? null : toISODate(valor);
    }
    const s = String(valor).trim();
    if (!s) return null;
    // ISO estricto ya válido
    if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
      const d = new Date(s + "T00:00:00");
      return isNaN(d.getTime()) ? null : toISODate(d);
    }
    const d = parseExcelDate(s);
    return d ? toISODate(d) : null;
  }

  /**
   * Parsea la fecha de una celda específica de la cuadrícula de Excel.
   * 1) Si Excel guardó la celda como fecha real (gridCellDates), usa la fecha ISO exacta.
   * 2) Si es texto, aplica el orden autodetectado de la columna (MDY vs DMY).
   */
  function parseCellDate(cellKey, maxYear) {
    if (!cellKey) return null;
    if (Imp.state && Imp.state.gridCellDates && Imp.state.gridCellDates[cellKey]) {
      return parseExcelDate(Imp.state.gridCellDates[cellKey], maxYear);
    }
    const rawVal = Imp.state && Imp.state.gridCells ? Imp.state.gridCells[cellKey] : null;
    const colMatch = String(cellKey).match(/^([A-Z]+)/);
    const col = colMatch ? colMatch[1] : "";
    const preferredOrder = (Imp.state && Imp.state.colDateOrder && Imp.state.colDateOrder[col]) || "DMY";
    return parseExcelDate(rawVal, maxYear, preferredOrder);
  }

  Object.assign(Imp, {
    MIN_YEAR,
    MIN_DATE_ISO,
    formatearFechaCorta,
    toISODate,
    getTodayISO,
    getMaxPeriodEndISO,
    sanitizarAnio,
    sanitizarMes,
    sanitizarDia,
    esFechaValidaVacacion,
    esFechaValidaPeriodo,
    parseExcelDate,
    parseCellDate,
    normalizarFechaISO
  });
})(window.Imp = window.Imp || {});
