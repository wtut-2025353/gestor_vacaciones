/* ==========================================================================
 * importacion/app.js — Orquestación: stepper/paneles, wiring de eventos del
 * DOM y arranque de la aplicación.
 * ========================================================================== */
(function (Imp) {
  "use strict";

  const { $, $$, state } = Imp;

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
      // En paso 0 ocultar barra; en paso 5 (confirmación) mostrarla con botón guardar
      stepActions.hidden = (newStep === 0);
      const nextBtn = $("#nextBtn");
      const checkBox = $("#checkConfirmIdentity");
      if (nextBtn) {
        if (newStep === 5) {
          // Paso 6 confirmación: convertir "Continuar" en "Confirmar y guardar"
          nextBtn.innerHTML = 'Confirmar y guardar en MySQL';
          nextBtn.disabled = checkBox ? !checkBox.checked : false;
        } else if (newStep === 4) {
          nextBtn.innerHTML = 'Continuar a confirmación <svg fill="none"><use href="#i-arrow-right" /></svg>';
          nextBtn.disabled = false;
        } else {
          nextBtn.innerHTML = 'Continuar <svg fill="none"><use href="#i-arrow-right" /></svg>';
          nextBtn.disabled = false;
        }
      }
    }
    if (fileChip) {
      fileChip.hidden = (newStep === 0 || isManual);
      const chipName = $("#fileChipName");
      if (chipName) chipName.textContent = state.file || "Sin archivo";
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
        Imp.renderPeriods();
      }
      Imp.updateSelectionVisuals();
    }

    if (newStep === 4 || newStep === 5) {
      Imp.actualizarVistaPreviaYConfirmacion();
    }

    if (newStep === 5) {
      $("#confirmScreen").hidden = false;
      $("#successScreen").hidden = true;
    }
  }

  // -------------------------------------------------------------
  // INICIALIZACIÓN DE EVENTOS DEL DOM
  // -------------------------------------------------------------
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
        if (sel) Imp.actualizarFichaExistente(sel.value);
      });

      optNew.addEventListener("click", () => {
        optNew.classList.add("selected");
        optExisting.classList.remove("selected");
        if (flowExistingContainer) flowExistingContainer.hidden = true;
        if (flowNewContainer) flowNewContainer.hidden = false;
        state.mainMode = "new";
        state.employee = {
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
        };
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
        Imp.actualizarPeriodosManualesDesdeForm();
      });
    }

    // 3. BUSCADOR INTELIGENTE DE COLABORADORES (optimizado para 1,200+ registros)
    Imp.initSearchableEmployee();

    // 4. RECALCULO AUTOMÁTICO EN FORMULARIO MANUAL
    Imp.initMesesDerechoHandlers();

    ["#manualIngreso", "#manualBase", "#manualIncremento", "#manualDesdeN", "#manualTope", "#manualMesesDerechoSelect", "#manualMesesDerechoCustom"].forEach(sel => {
      const el = $(sel);
      if (el) {
        el.addEventListener("input", Imp.actualizarPeriodosManualesDesdeForm);
        el.addEventListener("change", Imp.actualizarPeriodosManualesDesdeForm);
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
        const otorgados = Imp.calcularDiasRegla(base, inc, desdeN, tope, nextId);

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
          rangeLabel: `${Imp.formatearFechaCorta(inicioDate)} · ${Imp.formatearFechaCorta(finDate)}`,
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

        Imp.recalcularFifoManual(state.manualPeriods);
        Imp.renderManualPeriods();
      });
    }

    // 5. CONTINUAR A VISTA PREVIA DESDE MANUAL
    const btnManualToPreview = $("#btnManualToPreview");
    if (btnManualToPreview) {
      btnManualToPreview.addEventListener("click", () => {
        const nom = $("#manualNombre")?.value?.trim();
        const ing = $("#manualIngreso")?.value;
        const empresa = $("#manualEmpresa")?.value;
        const departamento = $("#manualDepto")?.value;
        const puesto = $("#manualPuesto")?.value?.trim();
        if (!nom) {
          alert("Por favor ingresa el nombre completo del colaborador.");
          $("#manualNombre")?.focus();
          return;
        }
        if (!empresa) {
          alert("Por favor selecciona la empresa del colaborador.");
          $("#manualEmpresa")?.focus();
          return;
        }
        if (!departamento) {
          alert("Por favor selecciona el departamento del colaborador.");
          $("#manualDepto")?.focus();
          return;
        }
        if (!puesto) {
          alert("Por favor ingresa el puesto del colaborador.");
          $("#manualPuesto")?.focus();
          return;
        }
        if (!ing) {
          alert("Por favor ingresa la fecha de ingreso laboral del colaborador.");
          $("#manualIngreso")?.focus();
          return;
        }
        state.employee = {
          id: null,
          nombre: nom,
          empresa: empresa,
          departamento: departamento,
          puesto: puesto,
          ingreso: ing,
          correo: $("#manualCorreo")?.value?.trim() || "",
          telefono: $("#manualTelefono")?.value?.trim() || "",
          reglaBase: Number($("#manualBase")?.value) || 15,
          reglaIncremento: Number($("#manualIncremento")?.value) || 0,
          reglaTope: Number($("#manualTope")?.value) || 0,
          reglaDesdeAniversario: Number($("#manualDesdeN")?.value) || 0,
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
          Imp.processSelectedFile(fileInput.files[0]);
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
          Imp.processSelectedFile(e.dataTransfer.files[0]);
        }
      });
    });

    // Botón de archivo de ejemplo
    $$(".btn-use-sample").forEach(btn => {
      btn.addEventListener("click", () => {
        Imp.loadSampleFile();
      });
    });

    // Botón de quitar archivo
    const clearFile = $("#clearFile");
    if (clearFile) {
      clearFile.addEventListener("click", () => {
        state.maxStep = 0;
        state.workbook = null;
        state.file = "";
        state.gridCells = {};
        state.periods = [];
        state.sheetNames = ["Hoja 1"];
        state.activeSheetName = "Hoja 1";
        state.totalRows = 0;
        state.selection = { startCol: 0, startRow: 0, endCol: 0, endRow: 0 };
        if (fileInput) fileInput.value = "";
        const sheetFile = $("#sheetFile");
        if (sheetFile) sheetFile.textContent = "Sin archivo";
        const sheetBadge = $("#sheetBadge");
        if (sheetBadge) sheetBadge.textContent = "Hoja 1";
        Imp.renderSheetTabs();
        Imp.renderSpreadsheet();
        Imp.updateSelectionVisuals();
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

    // Función de guardado compartida (declarada aquí para que esté disponible en el listener de nextBtn)
    function ejecutarGuardado() {
      const nBtn = $("#nextBtn");
      const sBut = $("#saveButton");

      let payload;
      try {
        payload = Imp.ImportacionApi.construirPayload();
        console.log("[IMPORTACION] Payload construido:", payload);
      } catch (err) {
        console.error("[IMPORTACION] Error construyendo payload:", err);
        if (window.Vac?.toast) {
          Vac.toast("error", "Error en datos", err.message || "Error al preparar los datos de importación.");
        } else {
          alert("Error al preparar los datos: " + err.message);
        }
        return;
      }

      if (nBtn) {
        nBtn.disabled = true;
        nBtn.innerHTML = `<span class="spinner" style="width:14px;height:14px;display:inline-block;vertical-align:middle;margin-right:6px;"></span> Guardando en MySQL...`;
      }
      if (sBut) sBut.disabled = true;

      Imp.ImportacionApi.guardar(payload)
        .then((data) => {
          console.log("[IMPORTACION] Guardado exitoso:", data);
          $("#confirmScreen").hidden = true;
          $("#successScreen").hidden = false;
          const stepActions = $("#stepActions");
          if (stepActions) stepActions.hidden = true;

          const succName = $("#succName");
          if (succName) succName.textContent = data.empleado || payload.empleadoNombre || "";
          const succPeriods = $("#succCountPeriods");
          if (succPeriods) succPeriods.textContent = data.periodosCreados || 0;
          const succRecords = $("#succCountRecords");
          if (succRecords) succRecords.textContent = data.registrosCreados || 0;
          const succComp = $("#succCountComprobantes");
          if (succComp) succComp.textContent = data.comprobantesCreados || 0;

          Vac.toast("success", "Importación guardada",
            `${data.registrosCreados || 0} registro(s) y ${data.comprobantesCreados || 0} comprobante(s) guardados en MySQL.`);
        })
        .catch((error) => {
          console.error("[IMPORTACION] Error en servidor:", error);
          if (nBtn) {
            nBtn.disabled = false;
            nBtn.textContent = "Confirmar y guardar en MySQL";
          }
          if (sBut) sBut.disabled = false;
          Vac.toast("error", "No se pudo guardar", error.message || "Revisa los datos e inténtalo de nuevo.");
        });
    }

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
        // En paso 5 (confirmación): el botón actúa como "Guardar"
        if (state.step === 5) {
          const checkBox = $("#checkConfirmIdentity");
          if (checkBox && !checkBox.checked) {
            Vac.toast("warn", "Confirmación requerida", "Marca la casilla de confirmación para poder guardar.");
            return;
          }
          ejecutarGuardado();
          return;
        }

        const isNew = state.mainMode === "new" || state.employeeMode === "new" || ($("#formNew") && !$("#formNew").hidden);
        if (state.step === 2 && isNew) {
          state.mainMode = "new";
          state.employeeMode = "new";
          const nom = $("#newName")?.value?.trim();
          const ing = $("#newIngreso")?.value;
          const empresa = $("#newCompany")?.value;
          const departamento = $("#newDept")?.value?.trim();
          const puestoVal = $("#newPuesto")?.value?.trim();
          if (!nom) {
            alert("Por favor ingresa o selecciona en el Excel el nombre del nuevo colaborador.");
            $("#newName")?.focus();
            return;
          }
          if (!empresa) {
            alert("Por favor selecciona la empresa del colaborador.");
            $("#newCompany")?.focus();
            return;
          }
          if (!departamento) {
            alert("Por favor ingresa o selecciona en el Excel el departamento del colaborador.");
            $("#newDept")?.focus();
            return;
          }
          if (!puestoVal) {
            alert("Por favor indica el puesto del colaborador (puedes escribirlo o usar el botón 'Usar selección del Excel').");
            $("#newPuesto")?.focus();
            return;
          }
          if (!ing) {
            alert("Por favor ingresa o selecciona en el Excel la fecha de ingreso laboral del colaborador.");
            $("#newIngreso")?.focus();
            return;
          }
          state.employee = {
            id: null,
            nombre: nom,
            correo: $("#newEmail")?.value?.trim() || "",
            telefono: $("#newPhone")?.value?.trim() || "",
            empresa: empresa,
            departamento: departamento,
            puesto: puestoVal,
            ingreso: ing,
            reglaBase: Number($("#newBase")?.value) || 15,
            reglaIncremento: Number($("#newIncremento")?.value) || 0,
            reglaTope: Number($("#newTope")?.value) || 0,
            reglaDesdeAniversario: Number($("#newDesdeN")?.value) || 0,
            mesesDerechoVacaciones: Number($("#newMesesDerecho")?.value) || 12
          };
        } else if (state.step === 2) {
          const selectedId = $("#existingEmpSelect")?.value;
          if (!selectedId || !state.employee?.id || !state.employee?.nombre) {
            alert("Por favor busca y selecciona un colaborador del directorio antes de continuar.");
            $("#existingEmpSearchInput")?.focus();
            return;
          }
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
        state.mainMode = "existing";
      });

      tabNew.addEventListener("click", () => {
        tabNew.classList.add("active");
        tabExisting.classList.remove("active");
        if (formExisting) formExisting.hidden = true;
        if (formNew) formNew.hidden = false;
        state.employeeMode = "new";
        state.mainMode = "new";
      });
    }

    // Botones "Usar selección" en Paso 3
    const btnUseRangeName = $("#btnUseRangeName");
    if (btnUseRangeName) {
      btnUseRangeName.addEventListener("click", () => {
        const selText = Imp.getSelectedTextFromGrid();
        const detectedName = $("#detectedName");
        if (detectedName && selText) detectedName.value = selText;
        const selStr = Imp.getRangeString(state.selection);
        const originLabel = btnUseRangeName.closest(".field-detect")?.querySelector(".hint-muted");
        if (originLabel) originLabel.textContent = "Origen: " + selStr;
      });
    }

    const btnUseRangeNewDept = $("#btnUseRangeNewDept");
    if (btnUseRangeNewDept) {
      btnUseRangeNewDept.addEventListener("click", () => {
        const selText = Imp.getSelectedTextFromGrid();
        const newDept = $("#newDept");
        if (newDept && selText) newDept.value = selText;
        const selStr = Imp.getRangeString(state.selection);
        const originLabel = $("#hintNewDept");
        if (originLabel) originLabel.textContent = "Origen: " + selStr + (selText ? " (" + selText + ")" : "");
        if (window.Vac?.toast && selText) {
          window.Vac.toast("success", "Departamento detectado", `Departamento: ${selText}`);
        }
      });
    }

    const btnUseRangeNewPuesto = $("#btnUseRangeNewPuesto");
    if (btnUseRangeNewPuesto) {
      btnUseRangeNewPuesto.addEventListener("click", () => {
        const selText = Imp.getSelectedTextFromGrid();
        const newPuesto = $("#newPuesto");
        if (newPuesto && selText) newPuesto.value = selText;
        const selStr = Imp.getRangeString(state.selection);
        const originLabel = $("#hintNewPuesto");
        if (originLabel) originLabel.textContent = "Origen: " + selStr + (selText ? " (" + selText + ")" : "");
        if (window.Vac?.toast && selText) {
          window.Vac.toast("success", "Puesto detectado", `Puesto: ${selText}`);
        }
      });
    }

    const btnUseRangeNewName = $("#btnUseRangeNewName");
    if (btnUseRangeNewName) {
      btnUseRangeNewName.addEventListener("click", () => {
        const selText = Imp.getSelectedTextFromGrid();
        const newName = $("#newName");
        if (newName && selText) newName.value = selText;
        const selStr = Imp.getRangeString(state.selection);
        const originLabel = $("#hintNewName") || btnUseRangeNewName.closest(".field")?.querySelector(".hint-muted");
        if (originLabel) originLabel.textContent = "Origen: " + selStr;
      });
    }

    const btnUseRangeNewIngreso = $("#btnUseRangeNewIngreso");
    if (btnUseRangeNewIngreso) {
      btnUseRangeNewIngreso.addEventListener("click", () => {
        const rawVal = Imp.getSelectedTextFromGrid();
        if (!rawVal && rawVal !== 0) {
          alert("Por favor selecciona primero en la cuadrícula de Excel la celda que contiene la fecha de ingreso.");
          return;
        }
        const minC = Math.min(state.selection.startCol, state.selection.endCol);
        const minR = Math.min(state.selection.startRow, state.selection.endRow);
        const firstKey = Imp.colIndexToName(minC) + (minR + 1);
        const d = Imp.parseCellDate(firstKey);
        const newIngreso = $("#newIngreso");
        const hint = $("#hintNewIngreso");
        const selStr = Imp.getRangeString(state.selection);
        if (d) {
          const iso = Imp.toISODate(d);
          if (newIngreso) newIngreso.value = iso;
          if (hint) hint.textContent = "Origen: " + selStr + " (" + rawVal + " → " + iso + ")";
          if (window.Vac?.toast) {
            window.Vac.toast("success", "Fecha detectada", `Fecha de ingreso: ${iso}`);
          }
        } else {
          alert(`La celda seleccionada (${selStr}) contiene "${rawVal}", que no se reconoce como una fecha válida. Verifica que tenga formato día/mes/año o año-mes-día.`);
        }
      });
    }

    $$(".btn-use-curr").forEach(btn => {
      btn.addEventListener("click", () => {
        const target = btn.dataset.target;
        const selStr = Imp.getRangeString(state.selection);
        if (target === "hired") $("#badgeHiredRange").textContent = selStr;
        if (target === "dept") $("#badgeDeptRange").textContent = selStr;
        if (target === "pos") $("#badgePosRange").textContent = selStr;
      });
    });

    // 10. PASO 4: AGREGAR PERIODO EXCEL
    const addPeriodBtn = $("#addPeriod");
    if (addPeriodBtn) {
      addPeriodBtn.addEventListener("click", () => {
        if (typeof Imp.renumerarPeriodos === "function") {
          Imp.renumerarPeriodos(state.periods);
        }
        const nextId = (state.periods || []).length + 1;
        state.periods.push({
          id: nextId,
          aniversario: nextId,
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
        if (typeof Imp.renumerarPeriodos === "function") {
          Imp.renumerarPeriodos(state.periods);
        }
        Imp.renderPeriods();
      });
    }

    // 11. PASO 6: CONFIRMACIÓN Y GUARDADO — checkbox sincroniza #nextBtn
    const checkConfirmIdentity = $("#checkConfirmIdentity");
    // Sincronizar estado del botón #nextBtn cuando cambia el checkbox
    if (checkConfirmIdentity) {
      checkConfirmIdentity.addEventListener("change", () => {
        if (state.step === 5) {
          const nBtn = $("#nextBtn");
          if (nBtn) nBtn.disabled = !checkConfirmIdentity.checked;
        }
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
    Imp.renderSpreadsheet();
    Imp.renderSheetTabs();
    initEvents();
    Imp.updateSelectionVisuals();
    Imp.actualizarPeriodosManualesDesdeForm();
  });

  Imp.setStep = setStep;
})(window.Imp = window.Imp || {});
