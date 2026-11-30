/* Genera los códigos QR de verificación de las constancias. */
(function () {
  "use strict";

  function esc(value) {
    return String(value === undefined || value === null ? "" : value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  function renderQrCodes() {
    document.querySelectorAll("[data-qr]").forEach(function (box) {
      var text = (box.getAttribute("data-qr") || "").trim();
      if (!text) return;
      if (typeof QRCode === "undefined") {
        box.textContent = text;
        return;
      }
      box.innerHTML = "";
      try {
        new QRCode(box, {
          text: text,
          width: 160,
          height: 160,
          colorDark: "#000000",
          colorLight: "#ffffff",
          correctLevel: (QRCode.CorrectLevel && QRCode.CorrectLevel.M !== undefined) ? QRCode.CorrectLevel.M : 0
        });
      } catch (err) {
        console.warn("QR render fallback triggered:", err);
        try {
          var folio = box.getAttribute("title") || text.split("\n")[0] || text;
          new QRCode(box, {
            text: folio,
            width: 92,
            height: 92,
            colorDark: "#111111",
            colorLight: "#ffffff",
            correctLevel: 1
          });
        } catch (err2) {
          box.innerHTML = '<span style="font-size:10px;color:#666;display:inline-block;padding:4px;">' + esc(box.getAttribute("title") || "QR") + '</span>';
        }
      }
    });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", renderQrCodes);
  } else {
    renderQrCodes();
  }
})();
