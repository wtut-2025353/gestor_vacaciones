/* ==========================================================================
 * importacion/periods.js — Renderizado de periodos: flujo manual
 * (renderManualPeriods) y flujo Excel (renderPeriods), más la vista previa
 * y pantalla de confirmación.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $, $$, state, MIN_DATE_ISO } = Imp;
  const esc = Imp.escapeHtml;

  // -------------------------------------------------------------
  // RENDERIZADO: FORMULARIO MANUAL Y PERIODOS
  // -------------------------------------------------------------
  function renderManualPeriods() {
    const container = $("#manualPeriodsContainer");
    if (!container) return;

    container.innerHTML = "";

    if (state.existingDbPeriods && state.existingDbPeriods.length > 0) {
      const header = document.createElement("div");
      header.style.cssText = "margin-bottom: 10px; padding: 10px 12px; background: #fffbeb; border: 1px solid #fef3c7; border-left: 4px solid #f59e0b; border-radius: 6px;";
      header.innerHTML = `
        <div style="font-weight: 600; font-size: 11px; color: #92400e; margin-bottom: 8px; display:flex; align-items:center; justify-content:space-between;">
          <span>📋 Periodos ya registrados en el sistema (${state.existingDbPeriods.length}) — solo lectura</span>
          <span style="font-size: 10px; font-weight:normal; color:#b45309;">No serán sobreescritos</span>
        </div>
        <div style="display: flex; flex-direction: column; gap: 6px;">
          ${state.existingDbPeriods.map((ep, i) => `
            <div style="background:#fff; border:1px solid #fde68a; border-radius:6px; padding:8px 12px; font-size:10.5px; display:flex; align-items:center; gap:14px; flex-wrap:wrap;">
              <span class="badge badge-mini" style="background:#fffbeb; border:1px solid #fcd34d; color:#92400e; min-width:60px; text-align:center;">Aniversario ${i + 1}</span>
              <strong style="font-size:11px; color:var(--ink);">${esc(ep.etiqueta)}</strong>
              <span style="color:var(--muted);">${esc(ep.inicio || '—')} al ${esc(ep.fin || '—')}</span>
              <span style="margin-left:auto; display:flex; gap:10px; font-size:10px;">
                <span>Otorgados: <strong>${ep.otorgados}</strong></span>
                <span>Gozados: <strong>${ep.utilizados}</strong></span>
                <span style="color:${ep.pendientes > 0 ? 'var(--wine)' : 'var(--muted)'};">Disponibles: <strong>${ep.pendientes}</strong></span>
              </span>
            </div>
          `).join('')}
        </div>
      `;
      container.appendChild(header);
    }

    if (!state.manualPeriods || state.manualPeriods.length === 0) {
      container.insertAdjacentHTML("beforeend", `
        <div class="empty-state" style="padding: 20px; border: 1px dashed var(--line); border-radius: 6px; text-align: center; color: var(--muted); font-size: 11px;">
          Ingresa una fecha de ingreso válida para calcular los periodos.
        </div>`);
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
            <strong>${esc(p.etiqueta)}</strong>
            <span class="date-range">(${esc(p.rangeLabel)} · ${esc(p.diasDuracion)} días de año laboral)</span>
          </div>
          <span class="status ${hasNeg ? 'status-error' : 'status-green'}">
            ${hasNeg ? 'Saldo negativo' : 'Disponible'}
          </span>
        </div>

        <div class="manual-period-stats">
          <div class="stat-pill">Acreditación: <strong>${esc(p.acreditacion)}</strong></div>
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
                <input type="date" class="input vac-start" value="${esc(v.start || '')}" min="${MIN_DATE_ISO}" max="${Imp.getTodayISO()}" title="Fecha de inicio" style="width: 125px;">
                <span style="font-size: 10px; color: var(--muted);">a</span>
                <input type="date" class="input vac-end" value="${esc(v.end || '')}" min="${MIN_DATE_ISO}" max="${Imp.getTodayISO()}" title="Fecha de fin" style="width: 125px;">
                <input type="number" step="0.5" min="0.5" class="input vac-days" value="${esc(v.days)}" title="Días descontados (admite 0.5)" style="width: 75px;">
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
          Imp.recalcularFifoManual(state.manualPeriods);
          renderManualPeriods();
        });
      }

      card.querySelectorAll(".btn-del-manual-vac").forEach(btn => {
        btn.addEventListener("click", () => {
          const vIdx = parseInt(btn.dataset.vidx, 10);
          p.vacations.splice(vIdx, 1);
          Imp.recalcularFifoManual(state.manualPeriods);
          renderManualPeriods();
        });
      });

      card.querySelectorAll(".vac-days").forEach((input, vIdx) => {
        input.addEventListener("input", () => {
          const val = parseFloat(input.value) || 0;
          if (p.vacations[vIdx]) {
            p.vacations[vIdx].days = val;
            Imp.recalcularFifoManual(state.manualPeriods);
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
            Imp.recalcularFifoManual(state.manualPeriods);
            renderManualPeriods();
          }
        });
      });

      container.appendChild(card);
    });
  }

  function actualizarPeriodosManualesDesdeForm() {
    const fechaIngreso = $("#manualIngreso")?.value;
    if (!fechaIngreso) {
      state.manualPeriods = [];
      renderManualPeriods();
      return;
    }
    const regla = {
      base: Number($("#manualBase")?.value) || 15,
      incremento: Number($("#manualIncremento")?.value) || 0,
      desdeN: Number($("#manualDesdeN")?.value) || 0,
      tope: Number($("#manualTope")?.value) || 0
    };

    const prevMap = new Map();
    state.manualPeriods.forEach(p => prevMap.set(p.id, p.vacations));

    state.manualPeriods = Imp.generarPeriodosLaborales(fechaIngreso, regla);
    state.manualPeriods.forEach(p => {
      if (prevMap.has(p.id)) {
        p.vacations = prevMap.get(p.id);
      }
    });

    Imp.recalcularFifoManual(state.manualPeriods);
    renderManualPeriods();
  }

  // -------------------------------------------------------------
  // PASOS 5 Y 6: VISTA PREVIA Y CONFIRMACIÓN
  // -------------------------------------------------------------
  function actualizarVistaPreviaYConfirmacion() {
    const isManual = (state.mainMode === "new" && state.newMode === "manual");
    const isNew = state.mainMode === "new" || state.employeeMode === "new" || ($("#formNew") && !$("#formNew").hidden);
    let emp = state.employee || {};
    if (isNew) {
      emp = {
        ...emp,
        nombre: $("#newName")?.value?.trim() || emp.nombre || "",
        empresa: $("#newCompany")?.value || emp.empresa || "",
        departamento: $("#newDept")?.value?.trim() || emp.departamento || "",
        puesto: $("#newPuesto")?.value?.trim() || emp.puesto || "",
        ingreso: $("#newIngreso")?.value || emp.ingreso || ""
      };
      state.employee = emp;
    }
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
      if (sub) {
        const parts = [];
        if (emp.puesto) parts.push(emp.puesto);
        if (emp.departamento) parts.push(emp.departamento);
        if (emp.empresa) parts.push(emp.empresa);
        sub.textContent = parts.length > 0 ? parts.join(" · ") : (emp.correo || "Sin datos");
      }

      const tbody = previewCard.querySelector("tbody");
      if (tbody) {
        tbody.innerHTML = periods.map(p => {
          const numVac = (p.vacations || []).length;
          const reglaText = `${emp.reglaBase ?? 15} base · +${emp.reglaIncremento ?? 0}/año · tope ${emp.reglaTope ?? 0} · derecho a los ${emp.mesesDerechoVacaciones ?? 12} meses`;
          return `
            <tr>
              <td>
                <strong>${esc(p.rangeLabel || p.title)}</strong>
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
    if (confirmFileName) confirmFileName.textContent = isManual ? "Registro manual (sin Excel)" : (state.file || "Sin archivo");
    const confirmColabName = $("#confirmColabName");
    if (confirmColabName) confirmColabName.textContent = emp.nombre;
    const confirmPeriodsCount = $("#confirmPeriodsCount");
    if (confirmPeriodsCount) confirmPeriodsCount.textContent = totalPeriods;
    const confirmAbsencesCount = $("#confirmAbsencesCount");
    if (confirmAbsencesCount) {
      let absCount = 0;
      periods.forEach(p => { absCount += (p.vacations || []).length; });
      confirmAbsencesCount.textContent = absCount;
    }

    const idExcelName = $("#idExcelName");
    if (idExcelName) idExcelName.textContent = isNew ? "Nuevo colaborador" : (emp.nombre || "Colaborador");
    const idTargetName = $("#idTargetName");
    if (idTargetName) idTargetName.textContent = emp.nombre || "Nuevo colaborador";
    const idLabelTarget = $("#idLabelTarget");
    if (idLabelTarget) idLabelTarget.textContent = emp.nombre || "este colaborador";

    const succName = $("#succName");
    if (succName) succName.textContent = emp.nombre;
    const succCountPeriods = $("#succCountPeriods");
    if (succCountPeriods) succCountPeriods.textContent = totalPeriods;

    // Sincronizar estado del botón de guardar en la pantalla final
    const checkConfirmIdentity = $("#checkConfirmIdentity");
    const saveButton = $("#saveButton");
    if (saveButton) {
      const isChecked = checkConfirmIdentity ? checkConfirmIdentity.checked : true;
      saveButton.disabled = !isChecked;
      saveButton.textContent = isChecked ? "Confirmar y guardar en MySQL" : "Marca la casilla para confirmar identidad";
    }
  }

  function renumerarPeriodos(lista) {
    if (!lista) return;
    lista.forEach((item, idx) => {
      const num = idx + 1;
      item.id = num;
      item.aniversario = num;
      item.title = "Periodo " + num;
    });
  }

  // -------------------------------------------------------------
  // SPREADSHEET (PASOS 2-4: FLUJO EXCEL)
  // -------------------------------------------------------------
  // Render Period Accordion (Paso 4: Flujo Excel)
  function renderPeriods() {
    const list = $("#periodList");
    if (!list) return;

    renumerarPeriodos(state.periods);
    Imp.recalcularFifoExcel(state.periods);
    list.innerHTML = "";

    if (!state.periods || state.periods.length === 0) {
      list.insertAdjacentHTML("beforeend", `
        <div class="empty-state" style="padding: 24px 12px; border: 1px dashed var(--line); border-radius: 6px; text-align: center; color: var(--muted); font-size: 11px;">
          No hay periodos agregados aún.<br>Haz clic en <strong>Agregar otro periodo</strong> abajo para configurar el primer periodo.
        </div>`);
      return;
    }

    const currentRangeStr = Imp.getRangeString(state.selection);

    state.periods.forEach((p) => {
      const isDuplicateInDb = !p.fromDb && state.existingDbPeriods && state.existingDbPeriods.some(ep => ep.etiqueta === p.title || ep.etiqueta === p.etiqueta);
      const dbBadge = p.fromDb
        ? `<span class="badge" style="background:#eff6ff; color:#1d4ed8; border:1px solid #bfdbfe; font-size:9.5px; margin-left:6px;" title="Periodo cargado desde el historial del colaborador; puedes editarlo">Ya registrado · Editable</span>`
        : (isDuplicateInDb ? `<span class="badge" style="background:#fee2e2; color:#991b1b; border:1px solid #f87171; font-size:9.5px; margin-left:6px;" title="Este periodo ya se encuentra registrado en el sistema">⚠️ Ya existe en sistema</span>` : '');

      const card = document.createElement("div");
      card.className = "period-accordion-card" + (p.expanded ? " open" : "");

      const header = document.createElement("div");
      header.className = "period-acc-header";
      header.innerHTML = `
        <div class="header-main-info">
          <div class="period-badge-num">${p.id}</div>
          <div class="period-text-group">
            <div class="period-title-line">
              <strong>${esc(p.title)}</strong>${dbBadge}
              <span class="range-date">${esc(p.rangeLabel || "Sin definir")}</span>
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
              <input type="date" class="input input-period-start" data-pid="${p.id}" value="${esc(p.startDate || '')}" min="${MIN_DATE_ISO}" max="${Imp.getTodayISO()}">
              ${p.startCellRef ? `<span class="cell-ref-tag">Celda: ${esc(p.startCellRef)}</span>` : ''}
            </div>
            <div class="field">
              <div class="field-label-with-action">
                <label>Fin del periodo *</label>
                <button type="button" class="btn-use-sel btn-sel-end" data-pid="${p.id}" title="Asignar la celda actualmente seleccionada en Excel">Usar selección</button>
              </div>
              <input type="date" class="input input-period-end" data-pid="${p.id}" value="${esc(p.endDate || '')}" min="${MIN_DATE_ISO}" max="${Imp.getMaxPeriodEndISO()}">
              ${p.endCellRef ? `<span class="cell-ref-tag">Celda: ${esc(p.endCellRef)}</span>` : ''}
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
                <button type="button" class="btn-extract-sel" data-pid="${p.id}" title="Cargar ausencias desde el rango seleccionado en la cuadrícula">⚡ Cargar rango seleccionado (${esc(currentRangeStr)})</button>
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
                        <input type="date" class="input vac-row-start" data-pid="${p.id}" data-vidx="${vIdx}" value="${esc(v.start || '')}" min="${MIN_DATE_ISO}" max="${Imp.getTodayISO()}" style="${v.warn ? 'border-color:#fca5a5 !important;' : ''}">
                        <button type="button" class="btn-mini-sel btn-sel-vac-start" data-pid="${p.id}" data-vidx="${vIdx}" title="Asignar celda seleccionada en Excel">Sel</button>
                      </div>
                      ${v.startRef ? `<span class="cell-ref-tag">Celda: ${esc(v.startRef)}</span>` : ''}
                    </td>
                    <td>
                      <div class="vac-date-cell">
                        <input type="date" class="input vac-row-end" data-pid="${p.id}" data-vidx="${vIdx}" value="${esc(v.end || '')}" min="${MIN_DATE_ISO}" max="${Imp.getTodayISO()}" style="${v.warn ? 'border-color:#fca5a5 !important;' : ''}">
                        <button type="button" class="btn-mini-sel btn-sel-vac-end" data-pid="${p.id}" data-vidx="${vIdx}" title="Asignar celda seleccionada en Excel">Sel</button>
                      </div>
                      ${v.endRef ? `<span class="cell-ref-tag">Celda: ${esc(v.endRef)}</span>` : ''}
                      ${v.warn ? `<div style="font-size:8.5px;color:#b91c1c;margin-top:2px;display:flex;align-items:center;gap:3px;" title="${esc(v.warn)}"><span style="display:inline-block;width:4px;height:4px;border-radius:50%;background:#ef4444;flex-shrink:0;"></span>${esc(v.warn)}</div>` : ''}
                    </td>
                    <td>
                      <div class="vac-date-cell">
                        <input type="number" step="0.5" min="0" class="input vac-row-days" data-pid="${p.id}" data-vidx="${vIdx}" value="${esc(v.days)}" style="width:58px;text-align:center;font-weight:600;">
                        <button type="button" class="btn-mini-sel btn-sel-vac-days" data-pid="${p.id}" data-vidx="${vIdx}" title="Asignar celda seleccionada en Excel para días">Sel</button>
                      </div>
                      ${v.daysRef ? `<span class="cell-ref-tag">Celda: ${esc(v.daysRef)}</span>` : ''}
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
            ${p.linkedRanges ? `<div class="linked-ranges-note">Rangos vinculados: <strong>${esc(p.linkedRanges)}</strong></div>` : ''}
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
            const cKey = Imp.colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = Imp.parseCellDate(cKey);
            if (d) {
              p.startDate = Imp.toISODate(d);
              p.startCellRef = cKey;
              Imp.recalcularFifoExcel(state.periods);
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
              if (val < MIN_DATE_ISO || val > Imp.getTodayISO()) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Fecha no permitida", "El inicio del periodo no puede ser anterior a 1978 ni futuro.");
                }
                e.target.value = p.startDate || "";
                return;
              }
            }
            p.startDate = val;
            Imp.recalcularFifoExcel(state.periods);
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
            const cKey = Imp.colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = Imp.parseCellDate(cKey);
            if (d) {
              p.endDate = Imp.toISODate(d);
              p.endCellRef = cKey;
              Imp.recalcularFifoExcel(state.periods);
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
              if (val < MIN_DATE_ISO || val > Imp.getMaxPeriodEndISO()) {
                if (window.Vac && typeof window.Vac.toast === "function") {
                  window.Vac.toast("warn", "Fecha no permitida", "El fin del periodo no puede ser anterior a 1978 ni posterior al próximo año laboral.");
                }
                e.target.value = p.endDate || "";
                return;
              }
            }
            p.endDate = val;
            Imp.recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        }

        // 3. Días otorgados (se mantiene como está, input numérico editable sin selector excel)
        const inputGranted = body.querySelector(".input-period-granted");
        if (inputGranted) {
          inputGranted.addEventListener("input", (e) => {
            p.granted = parseFloat(e.target.value) || 0;
            Imp.recalcularFifoExcel(state.periods);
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
              const startKey = Imp.colIndexToName(minC) + (r + 1);
              const valStart = state.gridCells[startKey];
              // Saltar filas vacías o de encabezados/totales
              if (!valStart || String(valStart).trim() === "" || String(valStart).toLowerCase().includes("total") || String(valStart).toLowerCase().includes("del:")) continue;

              let valEnd = valStart;
              let endKey = startKey;
              if (maxC > minC) {
                endKey = Imp.colIndexToName(minC + 1) + (r + 1);
                valEnd = state.gridCells[endKey] || valStart;
              }

              let valDays = null;
              if (maxC >= minC + 2) {
                const daysKey = Imp.colIndexToName(minC + 2) + (r + 1);
                const rawDays = parseFloat(state.gridCells[daysKey]);
                if (!isNaN(rawDays) && rawDays > 0) valDays = rawDays;
              }

              const dStart = Imp.parseCellDate(startKey);
              const dEnd = Imp.parseCellDate(endKey);

              let finalStart = "";
              let finalEnd = "";
              let rowWarning = null;

              if (dStart && Imp.esFechaValidaVacacion(dStart)) {
                finalStart = Imp.toISODate(dStart);
              }
              if (dEnd && Imp.esFechaValidaVacacion(dEnd)) {
                finalEnd = Imp.toISODate(dEnd);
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

              if (finalStart && finalEnd && finalStart > finalEnd) {
                const tmp = finalStart;
                finalStart = finalEnd;
                finalEnd = tmp;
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
              p.linkedRanges = Imp.getRangeString(sel);
              Imp.recalcularFifoExcel(state.periods);
              renderPeriods();
              if (window.Vac && typeof window.Vac.toast === "function") {
                if (rowsWithWarnings.length > 0) {
                  window.Vac.toast("warning", "Revisión de fechas requerida", `Se extrajeron ${newVacations.length} ausencias, pero se detectaron ${rowsWithWarnings.length} fecha(s) ajustadas (ej. mes '112'). Revisa las celdas señaladas.`);
                } else {
                  window.Vac.toast("success", "Ausencias cargadas", `Se extrajeron ${newVacations.length} ausencia(s) del rango ${Imp.getRangeString(sel)}.`);
                }
              }
            } else {
              if (window.Vac && typeof window.Vac.toast === "function") {
                window.Vac.toast("info", "Sin datos de ausencia", `No se detectaron fechas válidas en el rango ${Imp.getRangeString(sel)}.`);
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
            Imp.recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        }

        // 6. Eliminar fila de ausencia
        body.querySelectorAll(".btn-row-del").forEach(btn => {
          btn.addEventListener("click", (e) => {
            e.stopPropagation();
            const vIdx = parseInt(btn.dataset.vidx, 10);
            if (!isNaN(vIdx) && p.vacations) {
              const removed = p.vacations[vIdx];
              if (removed && removed.dbId) {
                state.deletedRegistroIds = state.deletedRegistroIds || [];
                if (!state.deletedRegistroIds.includes(removed.dbId)) {
                  state.deletedRegistroIds.push(removed.dbId);
                }
              }
              p.vacations.splice(vIdx, 1);
              p.vacations.forEach((v, i) => v.num = i + 1);
              Imp.recalcularFifoExcel(state.periods);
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
            const cKey = Imp.colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = Imp.parseCellDate(cKey);
            if (d) {
              v.start = Imp.toISODate(d);
              v.startRef = cKey;
              if (!v.end) {
                v.end = v.start;
                v.endRef = cKey;
              }
              const d1 = Imp.parseExcelDate(v.start);
              const d2 = Imp.parseExcelDate(v.end);
              if (d1 && d2 && d2 >= d1) {
                v.days = Math.round(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)) + 1;
              }
              Imp.recalcularFifoExcel(state.periods);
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
            const cKey = Imp.colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const d = Imp.parseCellDate(cKey);
            if (d) {
              v.end = Imp.toISODate(d);
              v.endRef = cKey;
              if (!v.start) {
                v.start = v.end;
                v.startRef = cKey;
              }
              const d1 = Imp.parseExcelDate(v.start);
              const d2 = Imp.parseExcelDate(v.end);
              if (d1 && d2 && d2 >= d1) {
                v.days = Math.round(Math.abs(d2 - d1) / (1000 * 60 * 60 * 24)) + 1;
              }
              Imp.recalcularFifoExcel(state.periods);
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
            const cKey = Imp.colIndexToName(minC) + (minR + 1);
            const rawVal = state.gridCells[cKey];
            const num = parseFloat(rawVal);
            if (!isNaN(num) && num >= 0) {
              v.days = num;
              v.daysRef = cKey;
              Imp.recalcularFifoExcel(state.periods);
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
            const hoyISO = Imp.getTodayISO();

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
            Imp.recalcularFifoExcel(state.periods);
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
            Imp.recalcularFifoExcel(state.periods);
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
            Imp.recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        });

        // 11. Eliminar periodo
        const delBtn = body.querySelector(".btn-del-period");
        if (delBtn) {
          delBtn.addEventListener("click", (e) => {
            e.stopPropagation();
            if (p.dbPeriodoId) {
              state.deletedPeriodIds = state.deletedPeriodIds || [];
              if (!state.deletedPeriodIds.includes(p.dbPeriodoId)) {
                state.deletedPeriodIds.push(p.dbPeriodoId);
              }
            }
            if (p.vacations) {
              state.deletedRegistroIds = state.deletedRegistroIds || [];
              p.vacations.forEach(v => {
                if (v.dbId && !state.deletedRegistroIds.includes(v.dbId)) {
                  state.deletedRegistroIds.push(v.dbId);
                }
              });
            }
            state.periods = state.periods.filter(item => item !== p && item.id !== p.id);
            renumerarPeriodos(state.periods);
            Imp.recalcularFifoExcel(state.periods);
            renderPeriods();
          });
        }

        card.appendChild(body);
      }

      list.appendChild(card);
    });
  }

  function cargarPeriodosExistentesEnEditor() {
    const dbPeriods = (state.existingDbPeriods || []).filter(ep => ep.id != null);
    if (dbPeriods.length === 0) return;
    const dbRegs = state.existingDbRegistros || [];

    state.periods = dbPeriods.map((ep, idx) => {
      const vacs = dbRegs
        .filter(r => r.periodoOrigen === ep.etiqueta)
        .map(r => ({
          start: r.inicio || "",
          end: r.fin || r.inicio || "",
          days: Number(r.dias) || 0,
          notes: r.nota || "",
          fromDb: true,
          dbId: r.id
        }));
      return {
        id: idx + 1,
        aniversario: idx + 1,
        dbPeriodoId: ep.id,
        title: ep.etiqueta || `Periodo ${idx + 1}`,
        etiqueta: ep.etiqueta || `Periodo ${idx + 1}`,
        startDate: ep.inicio || "",
        endDate: ep.fin || "",
        startCellRef: "",
        endCellRef: "",
        granted: Number(ep.otorgados) || 0,
        accumulated: 0,
        gozados: Number(ep.utilizados) || 0,
        balance: Number(ep.pendientes) || 0,
        expanded: false,
        fromDb: true,
        vacations: vacs
      };
    });
    renumerarPeriodos(state.periods);
    Imp.recalcularFifoExcel(state.periods);
    renderPeriods();
  }

  Object.assign(Imp, {
    renumerarPeriodos,
    renderManualPeriods,
    actualizarPeriodosManualesDesdeForm,
    renderPeriods,
    cargarPeriodosExistentesEnEditor,
    actualizarVistaPreviaYConfirmacion
  });
})(window.Imp = window.Imp || {});
