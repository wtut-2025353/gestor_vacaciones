/* ============================================================
   Utilidades globales de la interfaz (JavaScript puro)
   ============================================================ */
(function () {
  "use strict";

  const Vac = {};

  /* ------------------------------ toasts ------------------------------ */
  const ICONS = {
    success: "#i-check-circle",
    warning: "#i-alert-circle",
    warn: "#i-alert-circle",
    error: "#i-alert-triangle",
    info: "#i-info",
  };

  Vac.toast = function (type, title, message, timeout) {
    const stack = document.getElementById("toastStack");
    if (!stack) return;
    const el = document.createElement("div");
    el.className = "toast " + (type || "info");
    el.setAttribute("role", "status");
    el.innerHTML =
      '<svg fill="none"><use href="' + (ICONS[type] || ICONS.info) + '"/></svg>' +
      '<div class="grow"><strong></strong><p></p></div>' +
      '<button type="button" class="toast-close" aria-label="Cerrar">✕</button>';
    el.querySelector("strong").textContent = title || "";
    const p = el.querySelector("p");
    if (message) p.textContent = message;
    else p.remove();
    el.querySelector(".toast-close").addEventListener("click", () => el.remove());
    stack.appendChild(el);

    let dismissTimer = null;
    const duration = timeout || 5000;

    function scheduleDismiss(ms) {
      if (dismissTimer) clearTimeout(dismissTimer);
      dismissTimer = window.setTimeout(() => {
        el.style.opacity = "0";
        el.style.transform = "translateY(4px)";
        el.style.transition = "opacity .2s ease, transform .2s ease";
        window.setTimeout(() => el.remove(), 220);
      }, ms);
    }

    // Si el usuario mantiene el puntero del mouse sobre la alerta, no se quita
    el.addEventListener("mouseenter", () => {
      if (dismissTimer) clearTimeout(dismissTimer);
    });

    // Al quitar el puntero, se reanuda el tiempo para cerrarla
    el.addEventListener("mouseleave", () => {
      scheduleDismiss(2500);
    });

    scheduleDismiss(duration);
  };

  /* ------------------------------ overlays ------------------------------ */
  Vac.openModal = function (id) {
    const el = typeof id === "string" ? document.getElementById(id) : id;
    if (!el) return;
    el.classList.add("open");
    el.setAttribute("aria-hidden", "false");
    document.body.classList.add("no-scroll");
    const focusable = el.querySelector("input, textarea, select, button");
    if (focusable) window.setTimeout(() => focusable.focus(), 80);
  };

  Vac.closeModal = function (el) {
    const overlay = el.closest ? el.closest(".overlay") : el;
    if (!overlay) return;
    overlay.classList.remove("open");
    overlay.setAttribute("aria-hidden", "true");
    if (!document.querySelector(".overlay.open")) document.body.classList.remove("no-scroll");
  };

  /* ------------------------------ fechas ------------------------------ */
  Vac.parseDate = function (value) {
    if (!value) return null;
    const parts = String(value).split("-");
    if (parts.length !== 3) return null;
    const d = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    return isNaN(d.getTime()) ? null : d;
  };

  Vac.daysInclusive = function (start, end) {
    const a = Vac.parseDate(start);
    const b = Vac.parseDate(end);
    if (!a || !b || b < a) return 0;
    return Math.round((b - a) / 86400000) + 1;
  };

  Vac.addDays = function (value, days) {
    const d = Vac.parseDate(value);
    if (!d) return "";
    d.setDate(d.getDate() + days);
    const mm = String(d.getMonth() + 1).padStart(2, "0");
    const dd = String(d.getDate()).padStart(2, "0");
    return d.getFullYear() + "-" + mm + "-" + dd;
  };

  Vac.formatDate = function (value) {
    const d = Vac.parseDate(value);
    if (!d) return "—";
    const mm = String(d.getMonth() + 1).padStart(2, "0");
    const dd = String(d.getDate()).padStart(2, "0");
    return dd + "/" + mm + "/" + d.getFullYear();
  };

  /** Formatea días: 7 → "7", 0.5 → "0.5". */
  Vac.days = function (value) {
    const n = Number(value) || 0;
    return Number.isInteger(n) ? String(n) : String(Math.round(n * 100) / 100);
  };

  /* ------------------------------ exportación ------------------------------ */
  function downloadBlob(filename, content, mime) {
    const blob = new Blob(["\ufeff", content], { type: mime });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1500);
  }

  function tableToHtmlTable(table) {
    if (!table) return "";
    const clone = table.cloneNode(true);
    clone.querySelectorAll(".no-print-row, .actions-cell, button").forEach((n) => n.remove());
    return clone.outerHTML;
  }

  Vac.exportTable = function (kind, table, filename) {
    const html = tableToHtmlTable(table);
    if (!html) {
      Vac.toast("error", "No hay datos para exportar");
      return;
    }
    const style =
      "<style>body{font-family:Arial,sans-serif;font-size:11px}h1{color:#7e0305}table{border-collapse:collapse;width:100%}th,td{border:1px solid #ddd;padding:6px;text-align:left}th{background:#f2f6f6}</style>";
    if (kind === "word") {
      downloadBlob(
        filename + ".doc",
        "<html><head><meta charset='utf-8'>" + style + "</head><body>" + html + "</body></html>",
        "application/msword"
      );
      Vac.toast("success", "Documento exportado", "Se descargó el archivo " + filename + ".doc");
    } else if (kind === "excel") {
      downloadBlob(
        filename + ".xls",
        "<html><head><meta charset='utf-8'></head><body>" + html + "</body></html>",
        "application/vnd.ms-excel"
      );
      Vac.toast("success", "Hoja exportada", "Se descargó el archivo " + filename + ".xls");
    } else {
      window.print();
    }
  };

  Vac.exportPdf = function (filename) {
    Vac.toast("info", "Preparando impresión", "Elige «Guardar como PDF» en el diálogo de impresión.");
    window.setTimeout(() => window.print(), 250);
  };

  /* ------------------------------ tablas ordenables ------------------------------ */
  Vac.initSortableTables = function () {
    document.querySelectorAll("table[data-sortable]").forEach((table) => {
      const tbody = table.tBodies[0];
      if (!tbody) return;
      table.querySelectorAll("th[data-sort]").forEach((th) => {
        th.style.cursor = "pointer";
        th.title = "Ordenar";
        th.addEventListener("click", () => {
          const index = Array.from(th.parentElement.children).indexOf(th);
          const type = th.getAttribute("data-sort");
          const asc = th.dataset.dir !== "asc";
          table.querySelectorAll("th").forEach((h) => h.removeAttribute("data-dir"));
          th.dataset.dir = asc ? "asc" : "desc";
          const rows = Array.from(tbody.querySelectorAll("tr"));
          rows.sort((a, b) => {
            const av = (a.children[index] ? a.children[index].textContent : "").trim();
            const bv = (b.children[index] ? b.children[index].textContent : "").trim();
            let result;
            if (type === "number") {
              result = (parseFloat(av.replace(/[^\d.-]/g, "")) || 0) - (parseFloat(bv.replace(/[^\d.-]/g, "")) || 0);
            } else if (type === "date") {
              const [ad, am, ay] = av.split("/");
              const [bd, bm, by] = bv.split("/");
              result = new Date(ay, am - 1, ad) - new Date(by, bm - 1, bd);
            } else {
              result = av.localeCompare(bv, "es", { sensitivity: "base" });
            }
            return asc ? result : -result;
          });
          rows.forEach((r) => tbody.appendChild(r));
        });
      });
    });
  };

  /* ------------------------------ inicialización ------------------------------ */
  document.addEventListener("DOMContentLoaded", function () {
    /* menú lateral en móvil */
    document.querySelectorAll("[data-sidebar-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const sidebar = document.getElementById("sidebar");
        if (sidebar) sidebar.classList.toggle("open");
      });
    });

    /* abrir overlays */
    document.addEventListener("click", function (event) {
      const opener = event.target.closest("[data-open-modal]");
      if (opener) {
        event.preventDefault();
        Vac.openModal(opener.getAttribute("data-open-modal"));
        return;
      }
      const closer = event.target.closest("[data-close-modal]");
      if (closer) {
        event.preventDefault();
        Vac.closeModal(closer);
        return;
      }
      if (event.target.classList.contains("overlay")) {
        Vac.closeModal(event.target);
      }
    });

    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape") {
        const open = document.querySelector(".overlay.open");
        if (open) Vac.closeModal(open);
        const sidebar = document.getElementById("sidebar");
        if (sidebar) sidebar.classList.remove("open");
      }
    });

    /* confirmaciones genéricas */
    document.addEventListener("click", function (event) {
      const el = event.target.closest("[data-confirm]");
      if (!el) return;
      if (!window.confirm(el.getAttribute("data-confirm"))) {
        event.preventDefault();
        event.stopPropagation();
      }
    });

    /* exportaciones declarativas */
    document.querySelectorAll("[data-export]").forEach((btn) => {
      btn.addEventListener("click", function (event) {
        event.preventDefault();
        const kind = btn.getAttribute("data-export");
        const selector = btn.getAttribute("data-export-target");
        const table = selector ? document.querySelector(selector) : document.querySelector("table");
        const filename = btn.getAttribute("data-export-name") || "exportacion";
        if (kind === "pdf") Vac.exportPdf(filename);
        else Vac.exportTable(kind, table, filename);
      });
    });

    /* impresión */
    document.querySelectorAll("[data-print]").forEach((btn) => {
      btn.addEventListener("click", function (event) {
        event.preventDefault();
        window.print();
      });
    });

    /* validación mínima de formularios */
    document.querySelectorAll("form[data-validate]").forEach((form) => {
      form.addEventListener("submit", function (event) {
        let firstInvalid = null;
        form.querySelectorAll("[required]").forEach((field) => {
          const empty = field.type === "checkbox" ? !field.checked : !String(field.value || "").trim();
          field.classList.toggle("is-error", empty);
          if (empty && !firstInvalid) firstInvalid = field;
        });
        if (firstInvalid) {
          event.preventDefault();
          firstInvalid.focus();
          Vac.toast("warning", "Revisa el formulario", "Completa los campos obligatorios marcados.");
        }
      });
      form.querySelectorAll("[required]").forEach((field) => {
        field.addEventListener("input", () => field.classList.remove("is-error"));
      });
    });

    
    /* Liquid Glass Select Replacement */
    function initLiquidGlassSelects() {
      document.querySelectorAll("select.select:not([data-glass-init])").forEach(function(nativeSelect) {
        // Ignorar selects ocultos o que no deben transformarse
        if (nativeSelect.multiple || nativeSelect.size > 1) return;
        nativeSelect.setAttribute("data-glass-init", "true");
        nativeSelect.style.display = "none";

        const wrapper = document.createElement("div");
        wrapper.className = "glass-select-wrapper";

        const trigger = document.createElement("div");
        trigger.className = "glass-select-trigger";
        trigger.tabIndex = 0;

        const currentText = document.createElement("span");
        currentText.className = "glass-select-text";
        const selectedOpt = nativeSelect.options[nativeSelect.selectedIndex] || nativeSelect.options[0];
        currentText.textContent = selectedOpt ? selectedOpt.textContent : "";

        const arrowSvg = document.createElement("span");
        arrowSvg.className = "glass-select-arrow";
        arrowSvg.innerHTML = `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 12 15 18 9"/></svg>`;

        trigger.appendChild(currentText);
        trigger.appendChild(arrowSvg);
        wrapper.appendChild(trigger);

        const dropdown = document.createElement("div");
        dropdown.className = "glass-select-dropdown";

        function buildOptions() {
          dropdown.innerHTML = "";
          Array.from(nativeSelect.options).forEach(function(opt, index) {
            const item = document.createElement("div");
            item.className = "glass-select-option" + (index === nativeSelect.selectedIndex ? " selected" : "");
            item.textContent = opt.textContent;
            item.dataset.value = opt.value;
            item.dataset.index = index;

            item.addEventListener("click", function(e) {
              e.stopPropagation();
              nativeSelect.selectedIndex = index;
              currentText.textContent = opt.textContent;
              dropdown.querySelectorAll(".glass-select-option").forEach(el => el.classList.remove("selected"));
              item.classList.add("selected");
              wrapper.classList.remove("open");

              // Disparar evento change nativo
              const evt = new Event("change", { bubbles: true });
              nativeSelect.dispatchEvent(evt);
            });

            dropdown.appendChild(item);
          });
        }

        buildOptions();
        wrapper.appendChild(dropdown);

        // Abrir / Cerrar dropdown
        trigger.addEventListener("click", function(e) {
          e.stopPropagation();
          const isOpen = wrapper.classList.contains("open");
          document.querySelectorAll(".glass-select-wrapper.open").forEach(w => {
            if (w !== wrapper) w.classList.remove("open");
          });
          wrapper.classList.toggle("open", !isOpen);
        });

        // Manejo de teclado (Enter, Space, Escape)
        trigger.addEventListener("keydown", function(e) {
          if (e.key === "Enter" || e.key === " ") {
            e.preventDefault();
            trigger.click();
          } else if (e.key === "Escape") {
            wrapper.classList.remove("open");
          }
        });

        // Insertar en DOM justo al lado del select nativo
        nativeSelect.parentNode.insertBefore(wrapper, nativeSelect.nextSibling);

        // Si el select cambia externamente (ej. reset o script)
        nativeSelect.addEventListener("change", function() {
          const sel = nativeSelect.options[nativeSelect.selectedIndex];
          if (sel) {
            currentText.textContent = sel.textContent;
            dropdown.querySelectorAll(".glass-select-option").forEach((el, i) => {
              el.classList.toggle("selected", i === nativeSelect.selectedIndex);
            });
          }
        });
      });

      // Cerrar al hacer clic fuera
      document.addEventListener("click", function() {
        document.querySelectorAll(".glass-select-wrapper.open").forEach(w => w.classList.remove("open"));
      });
    }

    initLiquidGlassSelects();
    Vac.initLiquidGlassSelects = initLiquidGlassSelects;

    Vac.initSortableTables();
  });

  window.Vac = Vac;
})();
