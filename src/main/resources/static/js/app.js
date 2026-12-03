(function () {
  "use strict";

  const Vac = {};

  Vac.escapeHtml = function (value) {
    return String(value === undefined || value === null ? "" : value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  };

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

    // Pausar autocierre mientras el cursor está sobre la alerta
    el.addEventListener("mouseenter", () => {
      if (dismissTimer) clearTimeout(dismissTimer);
    });

    el.addEventListener("mouseleave", () => {
      scheduleDismiss(2500);
    });

    scheduleDismiss(duration);
  };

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

  Vac.csrfToken = function () {
    const meta = document.querySelector('meta[name="_csrf"]');
    if (meta && meta.content) return meta.content;

    const input = document.querySelector('input[name="_csrf"]');
    if (input && input.value) return input.value;

    const cookie = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return cookie ? decodeURIComponent(cookie[1]) : "";
  };

  Vac.csrfHeader = function () {
    const meta = document.querySelector('meta[name="_csrf_header"]');
    return meta && meta.content ? meta.content : "X-XSRF-TOKEN";
  };

  Vac.postForm = function (url, data) {
    const body = new URLSearchParams();
    Object.keys(data || {}).forEach(function (key) {
      const value = data[key];
      if (value !== undefined && value !== null) body.append(key, value);
    });
    if (!body.has("_csrf")) body.append("_csrf", Vac.csrfToken());
    return fetch(url, {
      method: "POST",
      credentials: "same-origin",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: body.toString()
    });
  };

  Vac.postJson = function (url, data) {
    const headers = { "Content-Type": "application/json" };
    const token = Vac.csrfToken();
    if (token) {
      headers[Vac.csrfHeader()] = token;
      headers["X-CSRF-TOKEN"] = token;
      headers["X-XSRF-TOKEN"] = token;
    }
    return fetch(url, {
      method: "POST",
      credentials: "same-origin",
      headers: headers,
      body: JSON.stringify(data)
    });
  };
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

  Vac.days = function (value) {
    const n = Number(value) || 0;
    return Number.isInteger(n) ? String(n) : String(Math.round(n * 100) / 100);
  };

  Vac.normalizarTexto = function (str) {
    return (str || "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().trim();
  };

  Vac.fonetica = function (str) {
    const s = Vac.normalizarTexto(str);
    if (!s) return "";
    return s
      .replace(/qu/g, "k")
      .replace(/ph/g, "f")
      .replace(/ch/g, "\u0001")
      .replace(/ll/g, "y")
      .replace(/c([ei])/g, "s$1")
      .replace(/c/g, "k")
      .replace(/z/g, "s")
      .replace(/v/g, "b")
      .replace(/g([ei])/g, "j$1")
      .replace(/h/g, "")
      .replace(/\u0001/g, "ch")
      .replace(/([a-z])\1+/g, "$1");
  };

  function levenshtein(a, b) {
    const m = a.length, n = b.length;
    const dp = Array.from({ length: m + 1 }, () => new Array(n + 1).fill(0));
    for (let i = 0; i <= m; i++) dp[i][0] = i;
    for (let j = 0; j <= n; j++) dp[0][j] = j;
    for (let i = 1; i <= m; i++) {
      for (let j = 1; j <= n; j++) {
        const cost = a[i - 1] === b[j - 1] ? 0 : 1;
        let dist = Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost);
        if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) {
          dist = Math.min(dist, dp[i - 2][j - 2] + cost);
        }
        dp[i][j] = dist;
      }
    }
    return dp[m][n];
  }

  Vac.coincideBusqueda = function (objetivo, consulta) {
    const q = Vac.normalizarTexto(consulta);
    if (!q) return true;
    const normObj = Vac.normalizarTexto(objetivo);
    const fonObj = Vac.fonetica(objetivo);
    const palabrasFon = fonObj.split(/\s+/);

    return q.split(/\s+/).filter(Boolean).every((token) => {
      if (normObj.indexOf(token) !== -1) return true;
      const tokenFon = Vac.fonetica(token);
      if (tokenFon && fonObj.indexOf(tokenFon) !== -1) return true;
      return tokenFon.length >= 4 && palabrasFon.some((p) =>
        Math.abs(p.length - tokenFon.length) <= 1 && levenshtein(p, tokenFon) <= 1
      );
    });
  };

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
      if (typeof XLSX !== "undefined" && table) {
        var wb = XLSX.utils.table_to_book(table, { sheet: "Datos" });
        XLSX.writeFile(wb, filename + ".xlsx");
        Vac.toast("success", "Excel exportado", "Se descargó el archivo " + filename + ".xlsx");
      } else {
        downloadBlob(
          filename + ".xls",
          "<html><head><meta charset='utf-8'></head><body>" + html + "</body></html>",
          "application/vnd.ms-excel"
        );
        Vac.toast("success", "Hoja exportada", "Se descargó el archivo " + filename + ".xls");
      }
    } else {
      window.print();
    }
  };

  Vac.exportPdf = function (filename) {
    // Sin toast para que no salga flotando en la impresión
    window.print();
  };

  document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("[data-sidebar-toggle]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const sidebar = document.getElementById("sidebar");
        if (sidebar) sidebar.classList.toggle("open");
      });
    });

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

    document.addEventListener("click", function (event) {
      const el = event.target.closest("[data-confirm]");
      if (!el) return;
      if (!window.confirm(el.getAttribute("data-confirm"))) {
        event.preventDefault();
        event.stopPropagation();
      }
    });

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

    document.querySelectorAll("[data-print]").forEach((btn) => {
      btn.addEventListener("click", function (event) {
        event.preventDefault();
        window.print();
      });
    });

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

    function initCustomSelects() {
      document.querySelectorAll("select.select:not([data-csel-init])").forEach(function (native) {
        if (native.multiple || native.size > 1) return;
        native.setAttribute("data-csel-init", "true");
        native.style.display = "none";

        var wrapper = document.createElement("div");
        wrapper.className = "lg-select-wrapper";

        var trigger = document.createElement("div");
        trigger.className = "lg-select-trigger";
        trigger.tabIndex = 0;
        trigger.setAttribute("role", "combobox");
        trigger.setAttribute("aria-haspopup", "listbox");

        var text = document.createElement("span");
        text.className = "lg-select-text";
        var selOpt = native.options[native.selectedIndex] || native.options[0];
        text.textContent = selOpt ? selOpt.textContent : "";

        var arrow = document.createElement("span");
        arrow.className = "lg-select-arrow";
        arrow.innerHTML = '<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><polyline points="6 9 12 15 18 9"/></svg>';

        trigger.appendChild(text);
        trigger.appendChild(arrow);
        wrapper.appendChild(trigger);

        var dropdown = document.createElement("div");
        dropdown.className = "lg-select-dropdown";
        wrapper.appendChild(dropdown);

        function buildOpts() {
          dropdown.innerHTML = "";
          Array.from(native.options).forEach(function (opt, i) {
            var item = document.createElement("div");
            item.className = "lg-select-option" + (i === native.selectedIndex ? " selected" : "");
            item.textContent = opt.textContent;
            item.dataset.index = i;
            item.addEventListener("click", function (e) {
              e.stopPropagation();
              native.selectedIndex = i;
              text.textContent = opt.textContent;
              dropdown.querySelectorAll(".lg-select-option").forEach(function (el, j) {
                el.classList.toggle("selected", j === i);
              });
              wrapper.classList.remove("open");
              native.dispatchEvent(new Event("change", { bubbles: true }));
            });
            dropdown.appendChild(item);
          });
        }

        buildOpts();

        trigger.addEventListener("click", function (e) {
          e.stopPropagation();
          var isOpen = wrapper.classList.contains("open");
          document.querySelectorAll(".lg-select-wrapper.open").forEach(function (w) {
            if (w !== wrapper) w.classList.remove("open");
          });
          wrapper.classList.toggle("open", !isOpen);
        });

        trigger.addEventListener("keydown", function (e) {
          var isOpen = wrapper.classList.contains("open");
          if (e.key === "Enter" || e.key === " ") { e.preventDefault(); trigger.click(); }
          else if (e.key === "Escape") { wrapper.classList.remove("open"); }
          else if (e.key === "ArrowDown" || e.key === "ArrowUp") {
            e.preventDefault();
            if (!isOpen) { wrapper.classList.add("open"); buildOpts(); }
            var opts = Array.from(dropdown.querySelectorAll(".lg-select-option"));
            var cur = opts.findIndex(function (o) { return o.classList.contains("selected"); });
            var next = e.key === "ArrowDown"
              ? Math.min(cur + 1, opts.length - 1)
              : Math.max(cur - 1, 0);
            opts[next] && opts[next].click();
          }
        });

        native.addEventListener("change", function () {
          var sel = native.options[native.selectedIndex];
          if (sel) text.textContent = sel.textContent;
        });

        native.parentNode.insertBefore(wrapper, native.nextSibling);
      });

      document.addEventListener("click", function () {
        document.querySelectorAll(".lg-select-wrapper.open").forEach(function (w) {
          w.classList.remove("open");
        });
      });
    }

    initCustomSelects();
    Vac.initCustomSelects = initCustomSelects;
  });

  window.Vac = Vac;
})();
