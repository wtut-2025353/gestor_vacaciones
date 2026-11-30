/* Acumulado histórico: alcance de la consulta y exportaciones */
document.addEventListener("DOMContentLoaded", function () {
  var form = document.getElementById("alcanceForm");
  var desde = document.getElementById("desdeAnio");
  var hasta = document.getElementById("hastaAnio");
  var aplicar = document.getElementById("aplicarRango");
  if (!form) return;

  function modoRango() {
    var selected = form.querySelector('input[name="alcance"]:checked');
    return selected && selected.value === "rango";
  }

  // Extrae años de inicio y fin de una etiqueta como "2023–2024" o "2023-2024"
  function aniosDePeriodo(etiqueta) {
    if (!etiqueta) return null;
    var anios = (etiqueta + "").match(/\d{4}/g) || [];
    if (anios.length === 0) return null;
    return { ini: Number(anios[0]), fin: anios.length > 1 ? Number(anios[1]) : Number(anios[0]) };
  }

  // El periodo entra si su año inicio >= inicio del rango Y su año fin <= fin del rango (match exacto)
  function periodoEnRango(etiqueta, desdeEtiqueta, hastaEtiqueta) {
    if (!etiqueta) return true;
    var p = aniosDePeriodo(etiqueta);
    var d = aniosDePeriodo(desdeEtiqueta);
    var h = aniosDePeriodo(hastaEtiqueta);
    if (!p || !d || !h) return true;
    return p.ini >= d.ini && p.fin <= h.fin;
  }

  function aplicarFiltroPeriodos(mostrarToast) {
    var esRango = modoRango();
    var desdeVal = desde ? desde.value : "";
    var hastaVal = hasta ? hasta.value : "";

    if (esRango) {
      var dP = aniosDePeriodo(desdeVal);
      var hP = aniosDePeriodo(hastaVal);
      if (dP && hP && dP.ini > hP.fin) {
        if (mostrarToast) window.Vac.toast("warning", "Rango inválido", "El periodo inicial no puede ser posterior al periodo final.");
        return;
      }
    }

    var tabla = document.getElementById("periodTable");
    var visiblesPeriodos = 0;
    if (tabla && tabla.tBodies[0]) {
      Array.prototype.slice.call(tabla.tBodies[0].rows).forEach(function (row) {
        var etiqueta = row.cells[0] ? row.cells[0].textContent.trim() : "";
        var dentro = !esRango || periodoEnRango(etiqueta, desdeVal, hastaVal);
        row.classList.toggle("hidden", !dentro);
        if (dentro) visiblesPeriodos++;
      });
    }

    var detailBlocks = document.querySelectorAll(".vacation-period-block, .vacation-detail");
    var visiblesDetalles = 0;
    detailBlocks.forEach(function (el) {
      var etiqueta = el.getAttribute("data-periodo");
      if (!etiqueta) {
        var h3 = el.querySelector("h3");
        etiqueta = h3 ? h3.textContent.trim() : "";
      }
      var dentro = !esRango || periodoEnRango(etiqueta, desdeVal, hastaVal);
      el.classList.toggle("hidden", !dentro);
      if (dentro && el.classList.contains("vacation-detail")) visiblesDetalles++;
    });

    var avisoVacio = document.getElementById("avisoRangoVacio");
    if (avisoVacio) {
      avisoVacio.classList.toggle("hidden", !esRango || visiblesDetalles > 0);
    }

    if (esRango && mostrarToast) {
      window.Vac.toast("success", "Rango aplicado",
        "Se muestran periodos de " + desdeVal + " a " + hastaVal +
        " (" + visiblesPeriodos + " periodos, " + visiblesDetalles + " bloques con registros).");
    }
  }

  function actualizarControles() {
    var rango = modoRango();
    if (desde) desde.disabled = !rango;
    if (hasta) hasta.disabled = !rango;
    if (aplicar) aplicar.disabled = !rango;
    aplicarFiltroPeriodos(false);
  }

  form.querySelectorAll('input[name="alcance"]').forEach(function (radio) {
    radio.addEventListener("change", actualizarControles);
  });

  form.addEventListener("submit", function (event) {
    event.preventDefault();
    aplicarFiltroPeriodos(true);
  });

  actualizarControles();
});

  // ============================================================
  // EXPORTACIÓN A EXCEL REAL (.XLSX) CON DETALLE DE VACACIONES
  // ============================================================
  var exportBtn = document.getElementById("btnExportAcumuladoExcel");
  if (exportBtn) {
    exportBtn.addEventListener("click", function (e) {
      e.preventDefault();
      if (typeof XLSX === "undefined") {
        window.Vac.toast("error", "Error", "No se encontró la librería XLSX para exportar.");
        return;
      }

      // Nombre y código del colaborador
      var colabNombre = document.querySelector(".page-head h1") ? document.querySelector(".page-head .sub span:first-child")?.textContent || "Colaborador" : "Colaborador";
      var colabCodigo = document.querySelector(".page-head .sub span:nth-child(2)")?.textContent || "EMP";

      var wsData = [];

      // Encabezado general
      wsData.push(["ACUMULADO HISTÓRICO DE VACACIONES"]);
      wsData.push(["Colaborador:", colabNombre, "Código:", colabCodigo]);
      wsData.push(["Fecha de descarga:", new Date().toLocaleDateString("es-GT")]);
      wsData.push([]); // fila vacía

      // SECCIÓN 1: RESUMEN DE PERIODOS ACREDITADOS
      wsData.push(["RESUMEN DE PERIODOS LABORALES"]);
      wsData.push(["Periodo laboral", "Fecha de acreditación", "Otorgados", "Utilizados", "Pendientes", "Condición"]);

      var periodTable = document.getElementById("periodTable");
      if (periodTable && periodTable.tBodies[0]) {
        Array.from(periodTable.tBodies[0].rows).forEach(function (row) {
          if (row.classList.contains("hidden")) return;
          var cells = Array.from(row.cells).map(function (c) { return c.textContent.trim(); });
          wsData.push(cells);
        });
      }

      wsData.push([]); // fila vacía
      wsData.push([]); // fila vacía

      // SECCIÓN 2: DETALLE DE DÍAS TOMADOS (TAL CUAL LA IMAGEN)
      // Formato doble bloque:
      // "Detalle de días tomados" | "Correspondientes al periodo (D/M/A):"
      // "Del:" | "Al:" | "Total días" | "Del" | "Al" | "Notas"
      wsData.push(["DETALLE DE DÍAS TOMADOS Y CORRESPONDIENTES AL PERIODO"]);
      wsData.push([]);

      var detailBlocks = Array.from(document.querySelectorAll(".vacation-detail")).filter(function (block) {
        return !block.classList.contains("hidden") &&
               (!block.parentElement || !block.parentElement.classList.contains("hidden"));
      });
      if (detailBlocks.length > 0) {
        detailBlocks.forEach(function (block) {
          var periodoTitulo = block.querySelector("h3") ? block.querySelector("h3").textContent.trim() : "Periodo";
          var tables = block.querySelectorAll("table");
          var tGozados = tables[0];
          var tPeriodo = tables[1];

          wsData.push(["PERIODO:", periodoTitulo]);
          wsData.push([
            "Detalle de días tomados", "", "", 
            "Correspondientes al periodo (D/M/A):", "", ""
          ]);
          wsData.push([
            "Del:", "Al:", "Total días",
            "Del", "Al", "Notas"
          ]);

          var rowsGozados = tGozados ? Array.from(tGozados.tBodies[0].rows) : [];
          var rowsPeriodo = tPeriodo ? Array.from(tPeriodo.tBodies[0].rows) : [];
          var maxRows = Math.max(rowsGozados.length, rowsPeriodo.length);

          for (var i = 0; i < maxRows; i++) {
            var rG = rowsGozados[i];
            var rP = rowsPeriodo[i];

            // Si es la fila de total
            var isTotalG = rG && rG.classList.contains("total");
            var isTotalP = rP && rP.classList.contains("total");

            var delG = "", alG = "", diasG = "";
            if (rG) {
              if (isTotalG) {
                delG = "Total por período";
                alG = "";
                diasG = rG.cells[1] ? rG.cells[1].textContent.trim() : "";
              } else {
                delG = rG.cells[0] ? rG.cells[0].textContent.trim() : "";
                alG = rG.cells[1] ? rG.cells[1].textContent.trim() : "";
                diasG = rG.cells[2] ? rG.cells[2].textContent.trim() : "";
              }
            }

            var delP = "", alP = "", notasP = "";
            if (rP) {
              delP = rP.cells[0] ? rP.cells[0].textContent.trim() : "";
              alP = rP.cells[1] ? rP.cells[1].textContent.trim() : "";
              notasP = rP.cells[2] ? rP.cells[2].textContent.trim() : "";
            }

            wsData.push([delG, alG, diasG, delP, alP, notasP]);
          }

          wsData.push([]); // Espacio entre periodos
        });
      } else {
        wsData.push(["Sin registros de vacaciones gozadas en el historial."]);
      }

      // Crear Workbook y Worksheet
      var wb = XLSX.utils.book_new();
      var ws = XLSX.utils.aoa_to_sheet(wsData);

      // Anchos de columna automáticos
      ws["!cols"] = [
        { wch: 18 }, // Del:
        { wch: 18 }, // Al:
        { wch: 14 }, // Total días
        { wch: 18 }, // Del
        { wch: 18 }, // Al
        { wch: 30 }  // Notas
      ];

      XLSX.utils.book_append_sheet(wb, ws, "Acumulado Vacaciones");

      // Descargar archivo XLSX genuino (sin errores de formato)
      var cleanCode = colabCodigo.replace(/[^a-zA-Z0-9_-]/g, "");
      var filename = "Acumulado_Vacaciones_" + cleanCode + ".xlsx";
      XLSX.writeFile(wb, filename);

      window.Vac.toast("success", "Excel exportado exitosamente", "Se descargó " + filename + " en formato .xlsx nativo.");
    });
  }

  // ============================================================
  // EXPORTACIÓN A WORD (.DOC) COMPLETO (PERIODOS + GOCES + RESUMEN)
  // ============================================================
  var exportWordBtn = document.getElementById("btnExportAcumuladoWord");
  if (exportWordBtn) {
    exportWordBtn.addEventListener("click", function (e) {
      e.preventDefault();

      var colabNombre = document.querySelector(".page-head h1") ? document.querySelector(".page-head .sub span:first-child")?.textContent || "Colaborador" : "Colaborador";
      var subPeriodo = document.querySelector(".page-head .sub") ? document.querySelector(".page-head .sub").textContent.trim() : "";
      var fechaHoy = new Date().toLocaleDateString("es-GT");

      var style =
        "<style>" +
        "body { font-family: Calibri, Arial, sans-serif; font-size: 11pt; color: #1a1a1a; margin: 20mm; }" +
        "h1 { font-size: 18pt; color: #7e0305; margin-bottom: 4px; }" +
        ".sub { font-size: 11pt; color: #555; margin-top: 0; margin-bottom: 16px; }" +
        "h2 { font-size: 13pt; color: #1e293b; border-bottom: 1px solid #cbd5e1; padding-bottom: 4px; margin-top: 20px; }" +
        "h3 { font-size: 11pt; color: #334155; margin-top: 14px; margin-bottom: 6px; font-weight: bold; }" +
        "table { border-collapse: collapse; width: 100%; margin-bottom: 14px; font-size: 10pt; }" +
        "th, td { border: 1px solid #cbd5e1; padding: 6px 10px; text-align: left; }" +
        "th { background-color: #f1f5f9; color: #0f172a; font-weight: bold; }" +
        ".num { text-align: right; }" +
        ".total td { font-weight: bold; background-color: #f8fafc; }" +
        ".summary-box { border: 1px solid #cbd5e1; background: #f8fafc; padding: 12px; margin-top: 14px; }" +
        ".summary-item { display: inline-block; margin-right: 25px; }" +
        ".summary-item strong { font-size: 13pt; color: #7e0305; }" +
        "</style>";

      var bodyHtml = "<h1>Acumulado histórico de vacaciones</h1>" +
                     "<p class='sub'>" + subPeriodo + " · Fecha de descarga: " + fechaHoy + "</p>";

      // 1. Periodos laborales acreditados
      bodyHtml += "<h2>1. Detalle por periodo laboral</h2>";
      var periodTable = document.getElementById("periodTable");
      if (periodTable) {
        var cloneP = periodTable.cloneNode(true);
        cloneP.querySelectorAll(".no-print-row, button, tr.hidden").forEach(function(n) { n.remove(); });
        bodyHtml += cloneP.outerHTML;
      }

      // 2. Detalle de vacaciones gozadas
      bodyHtml += "<h2>2. Detalle de las vacaciones gozadas</h2>";
      var detailBlocks = Array.from(document.querySelectorAll(".vacation-detail")).filter(function (block) {
        return !block.classList.contains("hidden") &&
               (!block.parentElement || !block.parentElement.classList.contains("hidden"));
      });
      if (detailBlocks.length > 0) {
        detailBlocks.forEach(function (block) {
          var periodoTitulo = block.querySelector("h3") ? block.querySelector("h3").textContent.trim() : "Periodo";
          bodyHtml += "<h3>Periodo: " + periodoTitulo + "</h3>";

          var tables = block.querySelectorAll("table");
          if (tables.length >= 2) {
            bodyHtml += "<table style='margin-bottom:6px;'><tr><td style='vertical-align:top;width:50%;padding:0;border:none;'>" +
                        tables[0].outerHTML +
                        "</td><td style='vertical-align:top;width:50%;padding:0 0 0 10px;border:none;'>" +
                        tables[1].outerHTML +
                        "</td></tr></table>";
          } else if (tables.length === 1) {
            bodyHtml += tables[0].outerHTML;
          }
        });
      } else {
        bodyHtml += "<p>Sin registros de vacaciones gozadas en el historial.</p>";
      }

      // 3. Resumen final
      var summarySec = document.querySelector(".summary-final");
      if (summarySec) {
        var figures = summarySec.querySelectorAll(".figures > div");
        if (figures.length >= 3) {
          bodyHtml += "<h2>3. Resumen final</h2><div class='summary-box'>";
          figures.forEach(function(fig) {
            var val = fig.querySelector("strong")?.textContent || "";
            var lbl = fig.querySelector("span")?.textContent || "";
            bodyHtml += "<div class='summary-item'><strong>" + val + "</strong> " + lbl + "</div>";
          });
          bodyHtml += "</div>";
        }
      }

      var fullDoc = "<html xmlns:o='urn:schemas-microsoft-com:office:office' xmlns:w='urn:schemas-microsoft-com:office:word' xmlns='http://www.w3.org/TR/REC-html40'>" +
                    "<head><meta charset='utf-8'>" + style + "</head>" +
                    "<body>" + bodyHtml + "</body></html>";

      var blob = new Blob(["\ufeff", fullDoc], { type: "application/msword" });
      var url = URL.createObjectURL(blob);
      var a = document.createElement("a");
      var cleanName = colabNombre.replace(/[^a-zA-Z0-9_-]/g, "_");
      var filename = "Acumulado_Vacaciones_" + cleanName + ".doc";
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      a.remove();
      window.setTimeout(function () { URL.revokeObjectURL(url); }, 1500);

      window.Vac.toast("success", "Word exportado exitosamente", "Se descargó " + filename + " con periodos y goces.");
    });
  }
