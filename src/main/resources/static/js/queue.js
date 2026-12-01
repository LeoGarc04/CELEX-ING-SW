(function () {
  const remaining = (target, now) => Math.max(0, Math.ceil((Date.parse(target) - now) / 1000));
  function formatCountdown(seconds) {
    const hours = Math.floor(seconds / 3600), minutes = Math.floor(seconds % 3600 / 60);
    return [hours, minutes, seconds % 60].map(value => String(value).padStart(2, '0')).join(':');
  }
  // The server decides admission; the clock only updates the displayed countdown.
  if (typeof module !== 'undefined' && module.exports) module.exports = { remaining, formatCountdown };
  if (typeof document === 'undefined') return;
  const queue = document.querySelector('#queue');
  if (!queue) return;
  const find = selector => document.querySelector(selector);
  const text = (selector, value) => { const element = find(selector); if (element) element.textContent = value; };
  const hide = (selector, value) => { const element = find(selector); if (element) element.hidden = value; };
  let phase = queue.dataset.phase || 'FILA', opening = queue.dataset.opening,
    closing = queue.dataset.closing, release = queue.dataset.release,
    offset = queue.dataset.serverTime ? Date.parse(queue.dataset.serverTime) - Date.now() : 0,
    pending = false, closed = false;
  function closeScreen() {
    closed = true;
    text('[data-queue-title]', 'Convocatoria cerrada');
    text('[data-state]', 'Cerrada');
    text('[data-network]', 'Terminó el periodo de inscripción de esta convocatoria.');
    for (const selector of ['[data-wait-room]', '[data-active-queue]', '[data-next-step]', '[data-offers]', '[data-expired]', '[data-leave-queue]']) hide(selector, true);
    hide('[data-closed-panel]', false);
    for (const form of document.querySelectorAll('[data-intake]')) form.hidden = true;
  }
  function countdown() {
    const now = Date.now() + offset;
    if (closing && remaining(closing, now) === 0) { closeScreen(); return; }
    if (phase === 'SALA_ESPERA' && opening) {
      const seconds = remaining(opening, now);
      text('[data-release-countdown]', seconds > 0 ? formatCountdown(seconds) : 'Preparando la fila…');
    } else if (phase === 'ORGANIZANDO' && release) {
      const seconds = remaining(release, now);
      text('[data-release-countdown]', seconds > 0 ? formatCountdown(seconds) : 'Asignando tu posición…');
    }
  }
  function render(turn) {
    if (turn.fase === 'CERRADA') { closeScreen(); return; }
    if (turn.servidor_en) offset = Date.parse(turn.servidor_en) - Date.now();
    opening = turn.apertura_en || opening;
    closing = turn.cierre_en || closing;
    release = turn.liberacion_en || release;
    phase = turn.fase || 'FILA';
    queue.dataset.phase = phase;
    if (phase === 'INACTIVO' && !find('[data-expired]')) { window.location.replace('/fila/' + encodeURIComponent(queue.dataset.folio)); return; }
    hide('[data-wait-room]', !['SALA_ESPERA', 'ORGANIZANDO'].includes(phase));
    hide('[data-active-queue]', phase !== 'FILA');
    hide('[data-next-step]', phase !== 'FILA');
    hide('[data-expired]', phase !== 'INACTIVO');
    hide('[data-leave-queue]', phase === 'INACTIVO');
    text('[data-queue-title]', phase === 'SALA_ESPERA' ? 'Sala de espera' : phase === 'ORGANIZANDO' ? 'Preparando tu lugar en la fila' : phase === 'INACTIVO' ? 'Tu reserva de espera venció' : 'Fila virtual de inscripción');
    text('[data-state]', phase === 'SALA_ESPERA' ? 'Aún no abre' : phase === 'ORGANIZANDO' ? 'Organizando la fila' : turn.estado_turno);
    text('[data-wait-title]', phase === 'SALA_ESPERA' ? 'Ya estás en la sala de espera' : 'Estamos organizando la fila');
    text('[data-wait-description]', phase === 'SALA_ESPERA' ? 'La inscripción todavía no abre. Al llegar la hora pasarás automáticamente a la fila, sin volver a entrar.' : 'Estamos asignando las posiciones según las prioridades de inscripción.');
    if (opening) text('[data-opening-label]', new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'medium', timeZone: 'America/Mexico_City' }).format(new Date(opening)) + ' · hora de Ciudad de México');
    text('[data-position]', phase === 'FILA' ? turn.posicion_visible : '');
    text('[data-ahead]', phase === 'FILA' ? Math.max(0, turn.posicion_visible - 1) : '');
    text('[data-estimate]', 'Espera estimada: ' + Math.ceil(turn.espera_estimada_segundos / 60) + ' min. ' + (turn.estimacion_inicial ? 'Estimación orientativa; puede variar.' : 'Según las últimas selecciones.'));
    hide('[data-priority]', !turn.tiene_prioridad);
    text('[data-priority-label]', turn.prioridad_aplicada || '');
    hide('[data-offers]', !turn.puede_continuar);
    text('[data-next-description]', turn.puede_continuar ? 'Ya puedes elegir tu idioma, modalidad y horario.' : 'Cuando llegue tu turno podrás consultar las opciones disponibles y continuar con tu inscripción.');
    text('[data-network]', phase === 'INACTIVO' ? 'Vuelve a entrar para retomar el proceso.' : 'Conexión activa.');
    countdown();
  }
  async function ping() {
    if (pending || closed) return;
    pending = true;
    try {
      const response = await fetch('/fila/' + encodeURIComponent(queue.dataset.folio) + '/latido', {
        method: 'POST', headers: { 'X-CSRF-TOKEN': find('meta[name=csrf-token]').content }, redirect: 'error'
      });
      if (!response.ok) throw Error();
      const turn = await response.json();
      if (turn.solicitud_url) { window.location.replace(turn.solicitud_url); return; }
      render(turn);
    } catch {
      countdown();
      if (!closed) text('[data-network]', 'No se pudo actualizar tu acceso. Revisa la conexión antes de que pasen tres minutos.');
    } finally { pending = false; }
  }
  if (opening) text('[data-opening-label]', new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium', timeStyle: 'medium', timeZone: 'America/Mexico_City' }).format(new Date(opening)) + ' · hora de Ciudad de México');
  countdown();
  ping();
  setInterval(ping, queue.dataset.batch === 'true' ? 1000 : 20000);
  setInterval(countdown, 1000);
})();
