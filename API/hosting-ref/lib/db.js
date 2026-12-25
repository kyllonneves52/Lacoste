'use strict';

// PostgreSQL connection for Aiven (and other managed PostgreSQL providers).
// Prefer explicit PG* variables; fall back to DATABASE_URL.
// Keeps the existing Lacoste `sql` template-tag and query interface.
const { Pool } = require('pg');
const fs = require('fs');
let pool;

function env(name, fallback = '') {
  return String(process.env[name] ?? fallback).trim();
}

function getPoolConfig() {
  const host = env('PGHOST');
  const user = env('PGUSER');
  const password = env('PGPASSWORD');
  const database = env('PGDATABASE');
  const rawPort = Number(env('PGPORT', '5432'));
  const port = Number.isInteger(rawPort) && rawPort > 0 ? rawPort : 5432;

  let config;
  if (host) {
    if (!user || !password || !database) {
      throw new Error('PostgreSQL incompleto: define PGUSER, PGPASSWORD e PGDATABASE.');
    }
    config = { host, port, user, password, database };
  } else if (env('DATABASE_URL')) {
    config = { connectionString: env('DATABASE_URL') };
  } else {
    throw new Error('PostgreSQL não configurado: define PGHOST/PGUSER/PGPASSWORD/PGDATABASE ou DATABASE_URL.');
  }

  // Managed PostgreSQL providers such as Aiven require TLS.
  const sslMode = env('PGSSLMODE', 'require').toLowerCase();
  if (['disable', 'false', '0', 'off'].includes(sslMode)) {
    config.ssl = false;
  } else {
    const caPath = env('PGSSLROOTCERT');
    config.ssl = caPath
      ? { ca: fs.readFileSync(caPath, 'utf8'), rejectUnauthorized: true }
      : { rejectUnauthorized: false };
  }

  config.max = Math.max(1, Math.min(15, Number(env('PGPOOL_MAX', '5')) || 5));
  config.idleTimeoutMillis = 30000;
  config.connectionTimeoutMillis = 20000;
  config.keepAlive = true;
  config.application_name = 'lacoste-auto-api';
  return config;
}

function getPool() {
  if (!pool) {
    pool = new Pool(getPoolConfig());
    pool.on('error', (err) => console.error('[POSTGRES IDLE CLIENT]', err.message));
  }
  return pool;
}

function normalizeSql(input) {
  let s = String(input || '');
  s = s.replace(/datetime\(\s*'now'\s*,\s*'([+-])\s*(\d+)\s*(seconds?|minutes?|hours?|days?)'\s*\)/gi,
    (_, sign, n, unit) => `NOW() ${sign === '+' ? '+' : '-'} INTERVAL '${n} ${unit.toLowerCase()}'`);
  s = s.replace(/datetime\(\s*'now'\s*\)/gi, 'NOW()');
  s = s.replace(/date\(\s*'now'\s*,\s*'-\s*(\d+)\s*days?'\s*\)/gi,
    (_, n) => `(CURRENT_DATE - INTERVAL '${n} days')::date`);
  s = s.replace(/date\(\s*'now'\s*\)/gi, 'CURRENT_DATE');
  s = s.replace(/date\(\s*([a-zA-Z_][a-zA-Z0-9_.]*)\s*\)/g, '($1::date)');
  s = s.replace(/\bexcluded\./gi, 'EXCLUDED.');
  return s;
}

async function query(text, params = []) {
  const result = await getPool().query(normalizeSql(text), params || []);
  return { rows: result.rows || [], rowCount: result.rowCount || 0, command: result.command, fields: result.fields };
}

function sql(strings, ...values) {
  let statement = '';
  for (let i = 0; i < strings.length; i++) {
    statement += strings[i];
    if (i < values.length) statement += `$${i + 1}`;
  }
  return query(statement, values);
}

sql.query = query;
async function close() {
  if (pool) {
    const current = pool;
    pool = null;
    await current.end();
  }
}

module.exports = { sql, query, db: { query }, close, getPool, getPoolConfig, normalizeSql };
