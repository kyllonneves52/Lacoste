const fs = require('fs');

const pathAlarmes = './data/alarmes.json';

function carregarAlarmes() {
  if (!fs.existsSync(pathAlarmes)) {
    fs.writeFileSync(pathAlarmes, JSON.stringify({}, null, 2));
  }
  return JSON.parse(fs.readFileSync(pathAlarmes, 'utf-8') || '{}');
}

function salvarAlarmes(alarmes) {
  fs.writeFileSync(pathAlarmes, JSON.stringify(alarmes, null, 2));
}

/**
 * Mensagem com botão "Copiar" (nativeFlow cta_copy).
 * Se o cliente não suportar, o texto continua copiável na mensagem.
 */
function mensagemComBotaoCopiar(texto, textoParaCopiar, labelBotao = 'Copiar') {
  const copy = String(textoParaCopiar || '').trim();
  const body = String(texto || '');
  if (!copy) return { text: body };
  // Baileys moderno (v7): interactive.nativeFlow.
  return {
    interactive: {
      body,
      nativeFlow: {
        buttons: [{ type: 'cta_copy', text: labelBotao, code: copy }]
      }
    }
  };
}

async function enviarComBotaoCopiar(sock, jid, texto, textoParaCopiar, labelBotao = 'Copiar', extras = {}) {
  const modern = mensagemComBotaoCopiar(texto, textoParaCopiar, labelBotao);
  try {
    await sock.sendMessage(jid, { ...modern, ...extras });
    return true;
  } catch (e1) {
    // Compatibilidade com versões antigas/forks do Baileys.
    try {
      await sock.sendMessage(jid, {
        text: texto,
        interactiveButtons: [{
          name: 'cta_copy',
          buttonParamsJson: JSON.stringify({ display_text: labelBotao, copy_code: String(textoParaCopiar || '').trim() })
        }],
        ...extras
      });
      return true;
    } catch (e2) {
      await sock.sendMessage(jid, { text: texto, ...extras });
      return false;
    }
  }
}

/**
 * Envia uma lista usando o formato ListOptions do Baileys.
 * Usa rowId (formato protobuf compatível com versões antigas e atuais).
 * Inclui sempre as opções no corpo textual para que o menu continue utilizável
 * mesmo quando o cliente WhatsApp não renderiza listas interativas em grupos.
 */
function prepararOpcoesMenu(sections) {
  const output = [];
  let totalRows = 0;
  for (const section of (Array.isArray(sections) ? sections : [])) {
    const rows = [];
    for (const row of (Array.isArray(section?.rows) ? section.rows : [])) {
      if (totalRows >= 10) break; // limite conservador para ListMessage
      const rowId = String(row?.id ?? row?.rowId ?? '').trim();
      const title = String(row?.title || '').trim().slice(0, 24);
      if (!rowId || !title) continue;
      rows.push({
        title,
        rowId,
        ...(row?.description ? { description: String(row.description).slice(0, 72) } : {})
      });
      totalRows++;
    }
    if (rows.length) output.push({ title: String(section?.title || 'Opções').slice(0, 24), rows });
    if (totalRows >= 10) break;
  }
  return output;
}

function textoFallbackMenu(body, sections, fallbackText) {
  if (fallbackText) return String(fallbackText);
  const linhas = [String(body || 'Menu LACOSTE AUTO'), ''];
  let n = 1;
  for (const section of sections) {
    if (section.title) linhas.push(`*${section.title}*`);
    for (const row of section.rows) {
      linhas.push(`${n}. ${row.title} → envia ${row.rowId} ou *${n}*`);
      n++;
    }
  }
  return linhas.join('\n');
}

async function enviarListaInterativa(sock, jid, body, sections, fallbackText, extras = {}) {
  const prepared = prepararOpcoesMenu(sections);
  const fallback = textoFallbackMenu(body, prepared, fallbackText);
  if (!prepared.length) {
    await sock.sendMessage(jid, { text: fallback, ...extras });
    return false;
  }

  // O texto do corpo também contém uma saída utilizável caso o WhatsApp
  // aceite a mensagem mas não apresente o botão de abrir lista.
  const instrucoes = prepared.flatMap(section => section.rows.map(row => `${row.title}: ${row.rowId}`));
  const bodySeguro = `${String(body || '')}\n\nSe o botão não aparecer, envia uma destas opções:\n${instrucoes.join('\n')}`;
  const payload = {
    title: 'LACOSTE AUTO',
    body: bodySeguro,
    footer: 'Escolhe uma opção abaixo',
    buttonText: 'ABRIR MENU',
    sections: prepared,
    ...extras
  };

  // Baileys 7 / WhatsApp: listMessage clássico muitas vezes não aparece em grupos.
  // Tentamos: 1) listMessage  2) nativeFlow / interactiveButtons  3) texto.
  try {
    const sent = await sock.sendMessage(jid, payload);
    const message = sent?.message || {};
    const listWasBuilt = Boolean(message.listMessage || message.interactiveMessage || message.buttonsMessage || message.templateMessage);
    if (listWasBuilt) return true;
    console.warn('[MENU INTERATIVO] listMessage sem estrutura; a tentar nativeFlow…');
  } catch (error) {
    console.warn('[MENU INTERATIVO] listMessage falhou:', error?.message || error);
  }

  // Tentativa 2: botões interactivos (Baileys moderno)
  try {
    const rows = prepared.flatMap(s => s.rows || []);
    const buttons = rows.slice(0, 3).map((row, idx) => ({
      name: 'quick_reply',
      buttonParamsJson: JSON.stringify({ display_text: row.title, id: row.rowId })
    }));
    if (buttons.length) {
      const interactiveMsg = {
        text: bodySeguro,
        footer: 'LACOSTE AUTO',
        interactiveButtons: buttons.map(b => ({
          name: b.name,
          buttonParamsJson: b.buttonParamsJson
        })),
        ...extras
      };
      const sent2 = await sock.sendMessage(jid, interactiveMsg);
      const m2 = sent2?.message || {};
      if (m2.interactiveMessage || m2.buttonsMessage || m2.templateMessage) return true;
    }
  } catch (error) {
    console.warn('[MENU INTERATIVO] interactiveButtons falhou:', error?.message || error);
  }

  // Tentativa 3: texto legível (sempre funciona)
  try {
    await sock.sendMessage(jid, { text: fallback, ...extras });
  } catch (error) {
    console.error('[MENU INTERATIVO] fallback texto falhou:', error?.stack || error);
  }
  return false;
}

module.exports = {
  carregarAlarmes,
  salvarAlarmes,
  mensagemComBotaoCopiar,
  enviarComBotaoCopiar,
  enviarListaInterativa
};
