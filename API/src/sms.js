// Parsing of payment messages for the active API (src/server.js imports parseReceipt).
// Incoming bank SMS confirms money RECEIVED. Customer receipts saying
// "Transferiste" are outgoing payments and must never confirm an order.

export const normProvider = (value) => {
  const x = String(value || '').toLowerCase().replace(/[\s_-]+/g, '');
  if (['voda', 'vodacom', 'mpesa'].includes(x)) return 'voda';
  if (['emola', 'movitel'].includes(x)) return 'emola';
  if (['todos', 'all', 'sms'].includes(x)) return 'todos';
  return 'off';
};

export function incomingSms(text) {
  const t = String(text || '');
  if (/\btransferiste\b/i.test(t) && !/\b(?:recebeste|recebeu|recebido)\b/i.test(t)) return false;
  return /\b(?:recebeste|recebeu|recebido|recebesteu|you have received|received)\b/i.test(t);
}

export function detectOutgoingPaymentProvider(text) {
  const t = String(text || '');
  if (/\bConfirmado\s+[A-Z0-9.]+\b/i.test(t) && /\bTransferiste\s+[\d.,]+\s*MT/i.test(t)) return 'voda';
  // M-Pesa / E-Mola variants: transacao, transação, transaccao, transacção.
  if (/\bID\s+da\s+transa(?:cc?|cç|ç)[aã]?o\s+[A-Z0-9.]+/i.test(t) && /\bTransferiste\s+[\d.,]+\s*MT/i.test(t)) return 'emola';
  return null;
}

export function detectIncomingPaymentProvider(text) {
  const t = String(text || '');
  if (!incomingSms(t)) return null;
  if (/\bConfirmado\s+[A-Z0-9.]+\b/i.test(t) && /(?:[\d.,]+\s*MT|MT\s*[\d.,]+)/i.test(t)) return 'voda';
  if (/\bID\s+da\s+transa(?:cc?|cç|ç)[aã]?o\s+[A-Z0-9.]+/i.test(t) && /(?:[\d.,]+\s*MT|MT\s*[\d.,]+)/i.test(t)) return 'emola';
  if (/\bmpesa|m-pesa|vodacom/i.test(t) && /(?:[\d.,]+\s*MT)/i.test(t)) return 'voda';
  if (/\bemola|e-mola|movitel/i.test(t) && /(?:[\d.,]+\s*MT)/i.test(t)) return 'emola';
  return null;
}

export function extractIncomingPaymentId(text) {
  const t = String(text || '');
  const patterns = [
    // E-Mola / Movitel: transacao, transação, transaccao, transacção.
    /\bID\s+da\s+transa(?:cc?|cç|ç)[aã]?o\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /\bConfirmado\s+([A-Z0-9.]+)/i,
    /\bID\s+trans(?:ac[aã]o)?\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /refer(?:e|ê)ncia\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /\b(?:TxId|TxnId|TransId|Transaction\s*ID)\s*[:#.-]?\s*([A-Z0-9.]+)/i,
    /\b(PP\d{6}\.\d{4}\.[A-Za-z0-9]+)\b/,
    /\b(CI\d{6}\.\d{4}\.[A-Za-z0-9]+)\b/,
    /\b(EM\d{6,}\.?[A-Za-z0-9.]*)\b/i,
    /\b([A-Z]{2}\d{6}\.\d{4}\.[A-Za-z0-9]+)\b/
  ];
  for (const re of patterns) {
    const match = t.match(re);
    if (match) return String(match[1]).trim().replace(/[.\s]+$/, '');
  }
  return '';
}

export function extractIncomingPaymentAmount(text) {
  const t = String(text || '');
  let match = t.match(/\b(?:recebeste|recebeu|recebido|you have received)\b[^\d]{0,80}([\d.,]+)\s*MT/i);
  if (!match) match = t.match(/([\d.,]+)\s*MT[^\n]{0,80}\b(?:recebeste|recebeu|recebido)\b/i);
  if (!match) match = t.match(/(?:montante|valor)\s*[:=-]?\s*([\d.,]+)\s*MT/i);
  if (!match) return null;
  const amount = Number(String(match[1]).replace(/\.(?=\d{3}(?:\D|$))/g, '').replace(',', '.'));
  return Number.isFinite(amount) && amount > 0 ? amount : null;
}

// Parses an outgoing customer receipt for the bot's rental/payment workflow.
// This result is deliberately separate from parseReceipt() below, which only
// accepts incoming SMS as proof that the account received money.
export function parseOutgoingReceipt(text) {
  const t = String(text || '');
  const provider = detectOutgoingPaymentProvider(t);
  if (!provider) return null;
  const reference = extractIncomingPaymentId(t);
  const match = t.match(/\bTransferiste\s*([\d.,]+)\s*MT/i)
    || t.match(/(?:montante|valor)\s*[:=-]?\s*([\d.,]+)\s*MT/i);
  if (!reference || !match) return null;
  const amount = Number(String(match[1]).replace(/\.(?=\d{3}(?:\D|$))/g, '').replace(',', '.'));
  return Number.isFinite(amount) && amount > 0 ? { reference, amount, provider } : null;
}


export function extractPayerNumber(text) {
  const t = String(text || '');
  const match = t.match(/\b(?:de|from|remetente|enviado\s+por)\s*[:#-]?\s*(?:258|0)?(8[4-7]\d{7})\b/i);
  return match ? match[1] : '';
}


function normalizeReference(value) {
  return String(value || '').trim().toUpperCase().replace(/[.\s-]/g, '');
}
function normalizeMozPhone(value) {
  let n = String(value || '').replace(/\D/g, '');
  if (n.startsWith('258') && n.length >= 11) n = n.slice(3);
  if (n.startsWith('0') && n.length >= 10) n = n.slice(1);
  return n;
}
export function matchesPayment(expected, actual) {
  const expectedAmount = Number(expected?.amount);
  const actualAmount = Number(actual?.amount);
  if (!normalizeReference(expected?.reference) || normalizeReference(expected?.reference) !== normalizeReference(actual?.reference)) return false;
  if (!Number.isFinite(expectedAmount) || !Number.isFinite(actualAmount) || Math.abs(expectedAmount - actualAmount) >= 0.05) return false;
  const expectedProvider = normProvider(expected?.provider);
  const actualProvider = normProvider(actual?.provider);
  if (expectedProvider !== 'off' && expectedProvider !== 'todos' && expectedProvider !== actualProvider) return false;
  const expectedPhone = normalizeMozPhone(expected?.payerNumber);
  const actualPhone = normalizeMozPhone(actual?.payerNumber);
  if (expectedPhone && actualPhone && expectedPhone !== actualPhone) return false;
  return true;
}

export function parseReceipt(text) {
  const t = String(text || '');
  if (!incomingSms(t)) return null;
  const provider = detectIncomingPaymentProvider(t);
  const reference = extractIncomingPaymentId(t);
  const amount = extractIncomingPaymentAmount(t);
  if (!provider || !reference || !amount) return null;
  return { reference, amount, provider };
}
