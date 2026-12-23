import pg from 'pg';
const {Pool}=pg;
const sslRequired=String(process.env.PGSSLMODE||'').toLowerCase()==='require'||String(process.env.DATABASE_URL||'').includes('sslmode=require');
const config=process.env.DATABASE_URL?{connectionString:process.env.DATABASE_URL}:{host:process.env.PGHOST,port:Number(process.env.PGPORT||5432),user:process.env.PGUSER,password:process.env.PGPASSWORD,database:process.env.PGDATABASE};
export const pool=new Pool({...config,ssl:sslRequired?{rejectUnauthorized:false}:undefined,max:Number(process.env.PGPOOL_MAX||5)});
export async function migrate(){const fs=await import('node:fs/promises');const dir=new URL('../migrations/',import.meta.url);const files=(await fs.readdir(dir)).filter(x=>x.endsWith('.sql')).sort();for(const file of files){const sql=await fs.readFile(new URL(file,dir),'utf8');await pool.query(sql);}}
