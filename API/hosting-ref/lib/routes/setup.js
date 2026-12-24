const { json, adminOk } = require('../common');
const { runMigrations } = require('../migrate');
module.exports = async (req,res) => {
  if (!adminOk(req)) return json(res,403,{ok:false,message:'Não autorizado.'});
  if (req.method !== 'POST') return json(res,405,{ok:false,message:'Método não permitido.'});
  try { return json(res,200,await runMigrations()); }
  catch(e) { console.error('[SETUP]',e); return json(res,500,{ok:false,message:e.message}); }
};
