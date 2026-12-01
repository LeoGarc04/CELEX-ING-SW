const test = require('node:test');
const assert = require('node:assert/strict');
const vm = require('node:vm');
const fs = require('node:fs');
const source = fs.readFileSync('src/main/resources/static/js/queue.js', 'utf8');

function browser() {
  let now = Date.parse('2030-01-01T10:00:00-06:00'), next, calls = 0, redirected;
  const nodes = new Map();
  const node = selector => {
    if (!nodes.has(selector)) nodes.set(selector, { hidden: false, textContent: '', content: 'csrf-test', dataset: {} });
    return nodes.get(selector);
  };
  const turn = overrides => ({
    fase: 'SALA_ESPERA', folio: 'SALA1234', estado_turno: 'En espera', posicion_visible: null,
    puede_continuar: false, tiene_prioridad: false, espera_estimada_segundos: 0,
    servidor_en: '2030-01-01T10:00:00-06:00', apertura_en: '2030-01-01T10:05:00-06:00',
    liberacion_en: '2030-01-01T10:05:05-06:00', cierre_en: '2030-01-01T11:00:00-06:00', ...overrides
  });
  next = turn();
  node('#queue').dataset = { folio: 'SALA1234', batch: 'true', phase: 'SALA_ESPERA', serverTime: next.servidor_en, opening: next.apertura_en, closing: next.cierre_en, release: next.liberacion_en };
  const timers = [];
  class Clock extends Date { static now() { return now; } }
  vm.runInNewContext(source, {
    Date: Clock, Intl, console,
    document: { querySelector: node, querySelectorAll: () => [] },
    window: { location: { replace: target => { redirected = target; } } },
    fetch: async () => { calls++; return { ok: true, json: async () => next }; },
    setInterval: (fn, ms) => timers.push({ fn, ms })
  });
  const settle = () => new Promise(resolve => setImmediate(resolve));
  return { node, turn, settle, setNext: value => { next = value; }, setNow: value => { now = Date.parse(value); },
    ping: () => timers[0].fn(), countdown: () => timers[1].fn(), get redirected() { return redirected; }, get calls() { return calls; } };
}

test('waiting room transitions automatically without exposing provisional positions or admitting from the local clock', async () => {
  const b = browser(); await b.settle();
  assert.equal(b.node('[data-queue-title]').textContent, 'Sala de espera');
  assert.equal(b.node('[data-release-countdown]').textContent, '00:05:00');
  assert.equal(b.node('[data-active-queue]').hidden, true);
  assert.equal(b.node('[data-offers]').hidden, true);
  assert.equal(b.node('[data-priority]').hidden, true);
  b.setNow('2030-01-01T10:05:01-06:00'); b.countdown();
  assert.equal(b.node('[data-offers]').hidden, true);
  b.setNext(b.turn({ fase: 'ORGANIZANDO', servidor_en: '2030-01-01T10:05:01-06:00' })); await b.ping();
  assert.equal(b.node('[data-release-countdown]').textContent, '00:00:04');
  assert.equal(b.node('[data-active-queue]').hidden, true);
  b.setNow('2030-01-01T10:05:05-06:00');
  b.setNext(b.turn({ fase: 'FILA', servidor_en: '2030-01-01T10:05:05-06:00', posicion_visible: 3 })); await b.ping();
  assert.equal(b.node('[data-wait-room]').hidden, true);
  assert.equal(b.node('[data-active-queue]').hidden, false);
  assert.equal(b.node('[data-position]').textContent, 3);
  assert.equal(b.node('[data-offers]').hidden, true);
  b.setNext(b.turn({ fase: 'FILA', posicion_visible: 1, puede_continuar: true, estado_turno: 'Atendiendo', tiene_prioridad: true, prioridad_aplicada: 'Becario' })); await b.ping();
  assert.equal(b.node('[data-offers]').hidden, false);
  assert.equal(b.node('[data-priority]').hidden, false);
  assert.equal(b.node('[data-priority-label]').textContent, 'Becario');
});

test('expired reservation offers reentry and closing removes admission', async () => {
  const b = browser(); await b.settle();
  b.setNext(b.turn({ fase: 'INACTIVO', estado_turno: 'Expirado' })); await b.ping();
  assert.equal(b.node('[data-expired]').hidden, false);
  assert.equal(b.node('[data-offers]').hidden, true);
  b.setNow('2030-01-01T11:00:00-06:00'); b.countdown();
  assert.equal(b.node('[data-state]').textContent, 'Cerrada');
  assert.equal(b.node('[data-expired]').hidden, true);
  assert.equal(b.node('[data-closed-panel]').hidden, false);
  const calls = b.calls; await b.ping(); assert.equal(b.calls, calls);
});

test('an existing application redirects to its details instead of creating another queue entry', async () => {
  const b = browser(); await b.settle();
  b.setNext({ solicitud_url: '/solicitud/7' }); await b.ping();
  assert.equal(b.redirected, '/solicitud/7');
});

test('manual closure reported by the server stops admission before the scheduled closing time', async () => {
  const b = browser(); await b.settle();
  b.setNext({ fase: 'CERRADA', estado_turno: 'Cerrada', puede_continuar: false }); await b.ping();
  assert.equal(b.node('[data-state]').textContent, 'Cerrada');
  assert.equal(b.node('[data-offers]').hidden, true);
  assert.equal(b.node('[data-closed-panel]').hidden, false);
});
