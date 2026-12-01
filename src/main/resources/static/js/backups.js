(function () {
  const timer = document.querySelector('[data-backup-timer]');
  if (!timer) return;
  const output = timer.querySelector('[data-backup-countdown]');
  const target = Date.parse(timer.dataset.nextRun);
  const offset = Date.parse(timer.dataset.serverNow) - Date.now();
  if (!output || !Number.isFinite(target) || !Number.isFinite(offset)) return;
  function render() {
    const seconds = Math.max(0, Math.ceil((target - Date.now() - offset) / 1000));
    if (seconds === 0) {
      output.textContent = 'Horario alcanzado. Actualiza la página para comprobar el resultado.';
      return;
    }
    const days = Math.floor(seconds / 86400);
    const time = [Math.floor(seconds % 86400 / 3600), Math.floor(seconds % 3600 / 60), seconds % 60]
      .map(value => String(value).padStart(2, '0')).join(':');
    output.textContent = 'Faltan ' + days + (days === 1 ? ' día y ' : ' días y ') + time;
  }
  render();
  setInterval(render, 1000);
})();
