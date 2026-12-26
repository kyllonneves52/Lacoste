const { sql } = require('../../../db');
const { json, body } = require('../../../common');

module.exports = async (req, res) => {
  try {
    const aid = String(req.headers['x-android-id'] || '');
    const b = await body(req);
    console.log('[command-result]', aid, b && b.commandId, b && b.ok, b && b.result);
    return json(res, 200, { ok: true });
  } catch (e) {
    return json(res, 500, { ok: false, message: e.message });
  }
};