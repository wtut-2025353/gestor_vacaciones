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

  function actualizarControles() {
    var rango = modoRango();
    if (desde) desde.disabled = !rango;
    if (hasta) hasta.disabled = !rango;
    if (aplicar) aplicar.disabled = !rango;
  }

  form.querySelectorAll('input[name="alcance"]').forEach(function (radio) {
    radio.addEventListener("change", actualizarControles);
  });

  form.addEventListener("submit", function (event) {
    event.preventDefault();
    if (!modoRango()) return;
    var d = Number(desde.value);
    var h = Number(hasta.value);
    if (d > h) {
      window.Vac.toast("warning", "Rango inválido", "El año inicial no puede ser mayor que el final.");
      return;
    }
    var tabla = document.getElementById("periodTable");
    var visibles = 0;
    if (tabla) {
      Array.prototype.slice.call(tabla.tBodies[0].rows).forEach(function (row) {
        var etiqueta = row.cells[0].textContent;
        var anios = etiqueta.match(/\d{4}/g) || [];
        var anio = anios.length ? Number(anios[anios.length - 1]) : 0;
        var dentro = anio === 0 || (anio >= d && anio <= h);
        row.classList.toggle("hidden", !dentro);
        if (dentro) visibles++;
      });
    }
    window.Vac.toast("success", "Rango aplicado",
      "Se muestran los periodos de " + d + " a " + h + " (" + visibles + " filas).");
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

      var detailBlocks = document.querySelectorAll(".vacation-detail");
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
              if (isTotalP) {
                delP = "";
                alP = "";
                notasP = rP.cells[1] ? rP.cells[1].textContent.trim() : "";
              } else {
                delP = rP.cells[0] ? rP.cells[0].textContent.trim() : "";
                alP = rP.cells[1] ? rP.cells[1].textContent.trim() : "";
                notasP = rP.cells[2] ? rP.cells[2].textContent.trim() : "";
              }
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
