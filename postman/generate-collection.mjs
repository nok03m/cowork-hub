// Genera postman/coworkhub.postman_collection.json y el entorno local (v2.1).
// Uso (desde la raiz del repo): node postman/generate-collection.mjs
import { writeFileSync, mkdirSync } from 'node:fs';
import { randomUUID } from 'node:crypto';

const HELPERS = `function pad(n){return String(n).padStart(2,'0');}
function fmt(d){return d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate())+'T'+pad(d.getHours())+':'+pad(d.getMinutes())+':00';}
function fmtDate(d){return d.getFullYear()+'-'+pad(d.getMonth()+1)+'-'+pad(d.getDate());}
function at(days,h,m){var d=new Date();d.setDate(d.getDate()+days);d.setHours(h,m||0,0,0);return d;}
function roundUp30(d){var x=new Date(d);x.setSeconds(0,0);var r=x.getMinutes()%30;if(r)x.setMinutes(x.getMinutes()+(30-r));return x;}`;

const ev = (listen, src) => [{ listen, script: { type: 'text/javascript', exec: src.split('\n') } }];
const TOK = { admin: 'tokenAdmin', recepcion: 'tokenRecepcion', ana: 'tokenAna', luis: 'tokenLuis' };

function req(name, method, url, o = {}) {
  const r = {
    name,
    request: {
      method,
      header: o.body ? [{ key: 'Content-Type', value: 'application/json' }] : [],
      url: `{{baseUrl}}${url}`,
    },
    response: [],
  };
  if (o.body) r.request.body = { mode: 'raw', raw: typeof o.body === 'string' ? o.body : JSON.stringify(o.body, null, 2) };
  if (o.auth === 'none') r.request.auth = { type: 'noauth' };
  else if (o.auth) r.request.auth = { type: 'bearer', bearer: [{ key: 'token', value: `{{${TOK[o.auth]}}}` }] };
  if (o.authRaw) r.request.auth = { type: 'bearer', bearer: [{ key: 'token', value: o.authRaw }] };
  const events = [];
  if (o.pre) events.push(...ev('prerequest', o.pre));
  if (o.test) events.push(...ev('test', o.test));
  if (events.length) r.event = events;
  return r;
}
const folder = (name, item) => ({ name, item });
const st = (code) => `pm.test('status ${code}', () => { pm.response.to.have.status(${code}); });`;
const cod = (c) => `pm.test('codigo ${c}', () => { pm.expect(pm.response.json().codigo).to.eql('${c}'); });`;
const loginTest = (tok) => `${st(200)}
pm.test('respuesta con token guardado en {{${tok}}}', () => {
  const j = pm.response.json();
  pm.expect(j.token).to.be.a('string').and.not.empty;
  pm.expect(j.tokenType).to.eql('Bearer');
  pm.environment.set('${tok}', j.token);
});`;
const loginBody = (u, p) => ({ username: u, password: p });

const auth = [
  req('Login admin', 'POST', '/auth/login', { auth: 'none', body: loginBody('admin', 'admin123'), test: loginTest('tokenAdmin') }),
  req('Login recepcion', 'POST', '/auth/login', { auth: 'none', body: loginBody('recepcion', 'recepcion123'), test: loginTest('tokenRecepcion') }),
  req('Login ana (MEMBER)', 'POST', '/auth/login', { auth: 'none', body: loginBody('ana', 'member123'), test: loginTest('tokenAna') }),
  req('Login luis (MEMBER)', 'POST', '/auth/login', { auth: 'none', body: loginBody('luis', 'member123'), test: loginTest('tokenLuis') }),
  req('GET /auth/perfil (ana)', 'GET', '/auth/perfil', {
    auth: 'ana',
    test: `${st(200)}
pm.test('perfil de ana con memberId 1', () => {
  const j = pm.response.json();
  pm.expect(j.username).to.eql('ana');
  pm.expect(j.role).to.eql('MEMBER');
  pm.expect(j.memberId).to.eql(1);
});`,
  }),
  req('POST /auth/login credenciales invalidas', 'POST', '/auth/login', {
    auth: 'none', body: loginBody('admin', 'incorrecta'),
    test: `${st(401)}\n${cod('UNAUTHORIZED')}`,
  }),
  req('E10a GET /api/sedes sin token', 'GET', '/api/sedes', { auth: 'none', test: `${st(401)}\n${cod('UNAUTHORIZED')}` }),
  req('E10b GET /api/sedes token alterado', 'GET', '/api/sedes', { authRaw: '{{tokenAna}}alterado', test: `${st(401)}\n${cod('UNAUTHORIZED')}` }),
];

const catalogos = [
  req('GET /api/sedes', 'GET', '/api/sedes', { auth: 'admin', test: `${st(200)}\npm.test('al menos 2 sedes del seed', () => { pm.expect(pm.response.json().length).to.be.at.least(2); });` }),
  req('GET /api/salas', 'GET', '/api/salas', { auth: 'admin', test: `${st(200)}\npm.test('al menos 6 salas del seed', () => { pm.expect(pm.response.json().length).to.be.at.least(6); });` }),
  req('GET /api/equipamientos', 'GET', '/api/equipamientos', { auth: 'admin', test: `${st(200)}\npm.test('al menos 4 equipamientos', () => { pm.expect(pm.response.json().length).to.be.at.least(4); });` }),
  req('GET /api/servicios-adicionales', 'GET', '/api/servicios-adicionales', { auth: 'admin', test: `${st(200)}\npm.test('al menos 3 servicios', () => { pm.expect(pm.response.json().length).to.be.at.least(3); });` }),
  req('GET /api/planes', 'GET', '/api/planes', { auth: 'admin', test: `${st(200)}\npm.test('al menos 3 planes', () => { pm.expect(pm.response.json().length).to.be.at.least(3); });` }),
  req('E12 POST /api/sedes sin nombre', 'POST', '/api/sedes', {
    auth: 'admin',
    body: { name: '', city: 'Bogota', address: 'Calle 1', openingTime: '07:00:00', closingTime: '21:00:00' },
    test: `${st(400)}\n${cod('VALIDATION_ERROR')}`,
  }),
  req('E11 DELETE /api/salas/1 con reservas', 'DELETE', '/api/salas/1', { auth: 'admin', test: `${st(409)}\n${cod('RN-12')}` }),
];

const miembros = [
  req('E14 GET /api/miembros?estado=SUSPENDED', 'GET', '/api/miembros?estado=SUSPENDED', {
    auth: 'recepcion',
    test: `${st(200)}
pm.test('solo suspendidos e incluye Carlos (id 4)', () => {
  const j = pm.response.json();
  pm.expect(j.length).to.be.at.least(1);
  pm.expect(j.every(m => m.status === 'SUSPENDED')).to.be.true;
  pm.expect(j.map(m => m.id)).to.include(4);
});`,
  }),
  req('GET /api/miembros/1/consumo (ana, mes actual)', 'GET', '/api/miembros/1/consumo?mes={{currentMonth}}', {
    auth: 'ana',
    pre: `${HELPERS}\nvar d = new Date(); pm.environment.set('currentMonth', d.getFullYear() + '-' + pad(d.getMonth() + 1));`,
    test: `${st(200)}
pm.test('consumo del mes con horas incluidas del plan Pro (30)', () => {
  const j = pm.response.json();
  pm.expect(j.memberId).to.eql(1);
  pm.expect(j.month).to.eql(pm.environment.get('currentMonth'));
  pm.expect(Number(j.includedHours)).to.eql(30);
});`,
  }),
  req('GET /api/miembros/1 propio (ana)', 'GET', '/api/miembros/1', { auth: 'ana', test: `${st(200)}\npm.test('es Ana Gomez', () => { pm.expect(pm.response.json().fullName).to.eql('Ana Gomez'); });` }),
  req('GET /api/miembros/2 ajeno (ana)', 'GET', '/api/miembros/2', { auth: 'ana', test: `${st(403)}\n${cod('FORBIDDEN')}` }),
];

const disponibilidad = [
  req('GET /api/disponibilidad sede 1 dia+3 08:00-09:00', 'GET', '/api/disponibilidad?sedeId=1&fecha={{fechaDia3}}&horaInicio=08:00:00&horaFin=09:00:00', {
    auth: 'ana',
    pre: `${HELPERS}\npm.environment.set('fechaDia3', fmtDate(at(3, 0, 0)));`,
    test: `${st(200)}
pm.test('solo salas de la sede 1', () => {
  const j = pm.response.json();
  pm.expect(j).to.be.an('array');
  pm.expect(j.every(r => r.locationId === 1)).to.be.true;
});`,
  }),
];

const dia3pre = (sh, sm, eh, em, a, b) => `${HELPERS}
pm.environment.set('${a}', fmt(at(3, ${sh}, ${sm})));
pm.environment.set('${b}', fmt(at(3, ${eh}, ${em})));`;

const reservas = [
  req('E01 POST /api/reservas sala libre con 2 servicios distintos', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: dia3pre(8, 0, 9, 0, 'esc1Start', 'esc1End'),
    body: '{"memberId":3,"roomId":1,"startTime":"{{esc1Start}}","endTime":"{{esc1End}}","attendees":2,"items":[{"serviceId":1,"quantity":2},{"serviceId":3,"quantity":1}]}',
    test: `${st(201)}
pm.test('PENDING con 2 items distintos y servicesCost 13.00 (2x5 + 1x3)', () => {
  const j = pm.response.json();
  pm.expect(j.status).to.eql('PENDING');
  pm.expect(j.items).to.have.lengthOf(2);
  pm.expect(new Set(j.items.map(i => i.serviceId)).size).to.eql(2);
  pm.expect(Number(j.servicesCost)).to.eql(13);
  pm.environment.set('bookingIdEsc1', j.id);
});`,
  }),
  req('E02 POST /api/reservas horario cruzado', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: dia3pre(8, 0, 9, 0, 'esc1Start', 'esc1End'),
    body: '{"memberId":3,"roomId":1,"startTime":"{{esc1Start}}","endTime":"{{esc1End}}","attendees":2,"items":[{"serviceId":1,"quantity":2},{"serviceId":3,"quantity":1}]}',
    test: `${st(409)}\n${cod('RN-01')}`,
  }),
  req('E03 POST /api/reservas pegada 09:00-10:00', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: dia3pre(9, 0, 10, 0, 'esc3Start', 'esc3End'),
    body: '{"memberId":5,"roomId":1,"startTime":"{{esc3Start}}","endTime":"{{esc3End}}","attendees":2,"items":[]}',
    test: `${st(201)}
pm.test('creada y guarda bookingIdEsc3', () => {
  pm.environment.set('bookingIdEsc3', pm.response.json().id);
});`,
  }),
  req('E04a POST /api/reservas 45 minutos', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: dia3pre(16, 0, 16, 45, 'esc4Start', 'esc4End'),
    body: '{"memberId":5,"roomId":5,"startTime":"{{esc4Start}}","endTime":"{{esc4End}}","attendees":1,"items":[]}',
    test: `${st(409)}\n${cod('RN-02')}`,
  }),
  req('E04b POST /api/reservas fuera de horario (06:00)', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: dia3pre(6, 0, 7, 0, 'esc4bStart', 'esc4bEnd'),
    body: '{"memberId":5,"roomId":1,"startTime":"{{esc4bStart}}","endTime":"{{esc4bEnd}}","attendees":1,"items":[]}',
    test: `${st(409)}\n${cod('RN-03')}`,
  }),
  req('Setup E06 POST /api/planes sin horas incluidas', 'POST', '/api/planes', {
    auth: 'admin',
    body: { name: 'Postman Sin Horas Incluidas', includedHoursPerMonth: 0, overageDiscount: 0, maxActiveBookings: 5 },
    test: `${st(201)}
pm.test('guarda planIdEsc6', () => { pm.environment.set('planIdEsc6', pm.response.json().id); });`,
  }),
  req('Setup E06 POST /api/miembros para E06', 'POST', '/api/miembros', {
    auth: 'recepcion',
    body: '{"documentNumber":"9006006006","fullName":"Postman Esc6","email":"esc6@postman.test","planId":{{planIdEsc6}},"username":"esc6postman","password":"postman123"}',
    test: `${st(201)}
pm.test('guarda memberIdEsc6', () => { pm.environment.set('memberIdEsc6', pm.response.json().id); });`,
  }),
  req('E06-crear POST /api/reservas a ~5 h (para cancelar al 50%)', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: `${HELPERS}
var now = new Date(); var start = null;
for (var d = 0; d < 2 && !start; d++) {
  var open = at(d, 8, 0); var close = at(d, 20, 0);
  var cand = roundUp30(new Date(now.getTime() + 5 * 3600 * 1000));
  if (cand < open) cand = open;
  var end = new Date(cand.getTime() + 2 * 3600 * 1000);
  if (end <= close && (cand - now) < 24 * 3600 * 1000) start = cand;
}
var fin = new Date(start.getTime() + 2 * 3600 * 1000);
pm.environment.set('esc6Start', fmt(start));
pm.environment.set('esc6End', fmt(fin));`,
    body: '{"memberId":{{memberIdEsc6}},"roomId":4,"startTime":"{{esc6Start}}","endTime":"{{esc6End}}","attendees":2,"items":[]}',
    test: `${st(201)}
pm.test('roomCost 50.00 (2 h x $25, plan sin horas incluidas)', () => {
  const j = pm.response.json();
  pm.expect(Number(j.roomCost)).to.eql(50);
  pm.environment.set('bookingIdEsc6', j.id);
});`,
  }),
  req('E06-cancelar a <24 h cobra 50%', 'POST', '/api/reservas/{{bookingIdEsc6}}/cancelar', {
    auth: 'recepcion',
    test: `${st(200)}
pm.test('CANCELLED con cargo 25.00', () => {
  const j = pm.response.json();
  pm.expect(j.status).to.eql('CANCELLED');
  pm.expect(Number(j.cancellationFee)).to.eql(25);
});`,
  }),
  req('E05-crear POST /api/reservas a +30 h', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: `${HELPERS}
var s = at(1, 10, 0);
if ((s - new Date()) < 30 * 3600 * 1000) s = at(2, 10, 0);
var e = new Date(s.getTime() + 3600 * 1000);
pm.environment.set('esc5Start', fmt(s));
pm.environment.set('esc5End', fmt(e));`,
    body: '{"memberId":2,"roomId":3,"startTime":"{{esc5Start}}","endTime":"{{esc5End}}","attendees":1,"items":[]}',
    test: `${st(201)}
pm.test('guarda bookingIdEsc5', () => { pm.environment.set('bookingIdEsc5', pm.response.json().id); });`,
  }),
  req('E05-cancelar con >=24 h cobra 0', 'POST', '/api/reservas/{{bookingIdEsc5}}/cancelar', {
    auth: 'recepcion',
    test: `${st(200)}
pm.test('CANCELLED, cargo 0 e inicio a >=24 h', () => {
  const j = pm.response.json();
  pm.expect(j.status).to.eql('CANCELLED');
  pm.expect(Number(j.cancellationFee)).to.eql(0);
  pm.expect(new Date(j.startTime) - new Date()).to.be.at.least(24 * 3600 * 1000);
});`,
  }),
  req('E07-crear POST /api/reservas a +90 min', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: `${HELPERS}
var s = roundUp30(new Date(Date.now() + 90 * 60000));
var e = new Date(s.getTime() + 30 * 60000);
pm.environment.set('esc7Start', fmt(s));
pm.environment.set('esc7End', fmt(e));`,
    body: '{"memberId":5,"roomId":2,"startTime":"{{esc7Start}}","endTime":"{{esc7End}}","attendees":1,"items":[]}',
    test: `${st(201)}
pm.test('inicio entre 1 h y 2 h y guarda bookingIdEsc7', () => {
  const j = pm.response.json();
  const mins = (new Date(j.startTime) - new Date()) / 60000;
  pm.expect(mins).to.be.within(60, 120);
  pm.environment.set('bookingIdEsc7', j.id);
});`,
  }),
  req('E07-cancelar con <2 h de anticipacion', 'POST', '/api/reservas/{{bookingIdEsc7}}/cancelar', {
    auth: 'recepcion',
    test: `${st(409)}\n${cod('RN-08')}`,
  }),
  req('E08 POST /api/reservas/9/confirmar (cancelada)', 'POST', '/api/reservas/9/confirmar', {
    auth: 'recepcion',
    test: `${st(409)}\n${cod('RN-09')}`,
  }),
  req('E09 GET /api/reservas/3 ajena (ana)', 'GET', '/api/reservas/3', { auth: 'ana', test: `${st(403)}\n${cod('FORBIDDEN')}` }),
  req('GET /api/reservas/1 propia (ana)', 'GET', '/api/reservas/1', {
    auth: 'ana',
    test: `${st(200)}\npm.test('reserva de Ana', () => { pm.expect(pm.response.json().memberId).to.eql(1); });`,
  }),
  req('E13a POST /api/reservas (primera de dos identicas)', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: `${HELPERS}
pm.environment.set('esc13Start', fmt(at(4, 10, 0)));
pm.environment.set('esc13End', fmt(at(4, 11, 0)));`,
    body: '{"memberId":3,"roomId":2,"startTime":"{{esc13Start}}","endTime":"{{esc13End}}","attendees":1,"items":[]}',
    test: `${st(201)}
pm.test('guarda bookingIdEsc13', () => { pm.environment.set('bookingIdEsc13', pm.response.json().id); });`,
  }),
  req('E13b POST /api/reservas (segunda identica, efecto de concurrencia)', 'POST', '/api/reservas', {
    auth: 'recepcion',
    pre: `${HELPERS}
pm.environment.set('esc13Start', fmt(at(4, 10, 0)));
pm.environment.set('esc13End', fmt(at(4, 11, 0)));`,
    body: '{"memberId":3,"roomId":2,"startTime":"{{esc13Start}}","endTime":"{{esc13End}}","attendees":1,"items":[]}',
    test: `${st(409)}\n${cod('RN-01')}`,
  }),
  req('Confirmar feliz: POST /api/reservas/{{bookingIdEsc3}}/confirmar', 'POST', '/api/reservas/{{bookingIdEsc3}}/confirmar', {
    auth: 'recepcion',
    test: `${st(200)}\npm.test('queda CONFIRMED', () => { pm.expect(pm.response.json().status).to.eql('CONFIRMED'); });`,
  }),
];

const collection = {
  info: {
    _postman_id: randomUUID(),
    name: 'CoWorkHub API — Escenarios de aceptacion (MD s.7)',
    description: [
      'Coleccion de los 14 escenarios de aceptacion de la spec (carpetas 00-04), con assertions de status y codigo.',
      '',
      'ANTES DE CORRERLA: reiniciar la app (DB_DDL_AUTO=create + import.sql siembran datos relativos a CURDATE()).',
      'Correr en orden: la carpeta 00 deja los tokens bearer en las variables del entorno; varios escenarios encadenan crear -> capturar id -> actuar.',
      '',
      'E07 (cancelar con <2 h): su precondicion es que now+90 min (redondeado) caiga dentro del horario de la sede 1 (07:00-21:00); correr temprano en el dia.',
      'E13: Postman/Newman corren secuencial; E13a/E13b prueban el efecto HTTP (201 + 409). La concurrencia real con bloqueo pesimista esta en BookingApiTest (JUnit).',
      'E06 usa un plan/miembo creados por la propia carpeta 04 (Setup) para que roomCost sea > 0 y el cargo del 50% sea verificable.',
      '',
      'Correlacion CLI: npx -y newman run postman/coworkhub.postman_collection.json -e postman/coworkhub-local.postman_environment.json --bail',
    ].join('\n'),
    schema: 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
  },
  item: [
    folder('00 Auth', auth),
    folder('01 Catalogos', catalogos),
    folder('02 Miembros', miembros),
    folder('03 Disponibilidad', disponibilidad),
    folder('04 Reservas y escenarios E01-E14', reservas),
  ],
};

const env = {
  id: randomUUID(),
  name: 'coworkhub-local',
  values: [
    { key: 'baseUrl', value: 'http://localhost:8080', enabled: true, type: 'default' },
    { key: 'tokenAdmin', value: '', enabled: true, type: 'secret' },
    { key: 'tokenRecepcion', value: '', enabled: true, type: 'secret' },
    { key: 'tokenAna', value: '', enabled: true, type: 'secret' },
    { key: 'tokenLuis', value: '', enabled: true, type: 'secret' },
  ],
  _postman_variable_scope: 'environment',
  _postman_exported_at: new Date().toISOString(),
  _postman_exported_using: 'Postman/11.0.0',
};

mkdirSync('postman', { recursive: true });
writeFileSync('postman/coworkhub.postman_collection.json', JSON.stringify(collection, null, 2));
writeFileSync('postman/coworkhub-local.postman_environment.json', JSON.stringify(env, null, 2));
const count = (items) => items.reduce((a, i) => a + (i.item ? count(i.item) : 1), 0);
console.log('requests:', count(collection.item));
