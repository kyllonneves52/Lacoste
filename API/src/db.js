import pg from 'pg';
const { Pool } = pg;

/**
 * Bot-Hosting / managed Postgres usa certificado self-signed na cadeia.
 * O pg recente trata sslmode=require como verify-full → falha com
 * "self-signed certificate in certificate chain".
 * Solução: tirar sslmode da URL e forçar ssl.rejectUnauthorized = false.
 */
function normalizeDatabaseUrl(raw) {
  if (!raw) return '';
  try {
    const u = new URL(raw);
    // remove modos que forçam verificação estrita
    u.searchParams.delete('sslmode');
    u.searchParams.delete('ssl');
    u.searchParams.delete('uselibpqcompat');
    // evita reintroduzir verify-full via query
    return u.toString();
  } catch {
    return String(raw)
      .replace(/([?&])sslmode=[^&]*/gi, '$1')
      .replace(/([?&])ssl=[^&]*/gi, '$1')
      .replace(/[?&]$/, '')
      .replace(/\?&/, '?');
  }
}

function buildConfig() {
  const rawUrl = process.env.DATABASE_URL || '';
  const sslFlag = String(process.env.PGSSLMODE || process.env.PGSSL || '').toLowerCase();
  const wantsSsl =
    sslFlag === 'require' ||
    sslFlag === 'true' ||
    sslFlag === '1' ||
    sslFlag === 'verify-full' ||
    sslFlag === 'verify-ca' ||
    /sslmode=(require|verify-full|verify-ca|prefer)/i.test(rawUrl) ||
    // managed hosts almost always need TLS
    /neon\.tech|supabase|amazonaws|render\.com|hostless|elephantsql|timescale/i.test(rawUrl) ||
    !!process.env.PGHOST;

  // Sempre aceitar cadeia self-signed no ambiente de hosting
  const ssl = wantsSsl || !!rawUrl
    ? { rejectUnauthorized: false }
    : undefined;

  const max = Number(process.env.PGPOOL_MAX || process.env.PGPOOLMAX || 5);

  if (rawUrl) {
    const connectionString = normalizeDatabaseUrl(rawUrl);
    console.log('[LACOSTE AUTO API] Postgres: URL configurada, ssl.rejectUnauthorized=false');
    return {
      connectionString,
      ssl,
      max,
      connectionTimeoutMillis: 12000,
      idleTimeoutMillis: 30000,
      query_timeout: 30000,
      statement_timeout: 25000,
      lock_timeout: 5000,
      keepAlive: true,
    };
  }

  console.log('[LACOSTE AUTO API] Postgres: PGHOST/PG* , ssl=', !!ssl);
  return {
    host: process.env.PGHOST || 'localhost',
    port: Number(process.env.PGPORT || 5432),
    user: process.env.PGUSER || process.env.PGUSERNAME || 'postgres',
    password: process.env.PGPASSWORD || '',
    database: process.env.PGDATABASE || 'postgres',
    ssl,
    max,
    connectionTimeoutMillis: 12000,
    idleTimeoutMillis: 30000,
    query_timeout: 30000,
    statement_timeout: 25000,
    lock_timeout: 5000,
    keepAlive: true,
  };
}

export const pool = new Pool(buildConfig());

pool.on('error', (err) => {
  console.error('[LACOSTE AUTO API] Erro inesperado no pool Postgres:', err?.message || err);
});

export async function migrate() {
  const fs = await import('node:fs/promises');
  const dir = new URL('../migrations/', import.meta.url);
  let files = [];
  try {
    files = (await fs.readdir(dir)).filter((x) => x.endsWith('.sql')).sort();
  } catch (e) {
    console.warn('[LACOSTE AUTO API] Pasta migrations indisponível:', e.message);
    return { ok: false, reason: 'no_migrations_dir' };
  }
  for (const file of files) {
    const sql = await fs.readFile(new URL(file, dir), 'utf8');
    await pool.query(sql);
    console.log('[LACOSTE AUTO API] Migration aplicada:', file);
  }
  return { ok: true, count: files.length };
}
