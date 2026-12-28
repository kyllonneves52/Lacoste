/** Converte respostas de API/nativo em texto de utilizador, sem expor JSON cru. */
export function humanValue(value: any): string {
  if (value == null) return 'Sem dados disponíveis.';
  if (typeof value === 'string' || typeof value === 'number' || typeof value === 'boolean') return String(value);
  if (Array.isArray(value)) return value.length ? value.map((v, i) => `${i + 1}. ${humanValue(v)}`).join('\n') : 'Nenhum registo encontrado.';
  const preferred = ['balanceMb','balance','mb','amount','valor','message','status','state','result','numero','number','quantityMb','quantidadeMB','reference','referencia','id','pedidoId'];
  const parts: string[] = [];
  for (const key of preferred) { const v = value[key]; if (v !== undefined && v !== null && (typeof v !== 'object')) parts.push(`${key}: ${String(v)}`); }
  if (parts.length) return parts.join(' · ');
  if (value.ok === true && value.message) return value.message;
  if (value.ok === false) return value.message || value.error || 'Não foi possível concluir a operação.';
  const scalar = Object.entries(value).filter(([k, v]) => !['raw','response','payload'].includes(k) && v !== undefined && v !== null && (typeof v === 'string' || typeof v === 'number' || typeof v === 'boolean')).map(([k, v]) => `${k}: ${String(v)}`);
  return scalar.length ? scalar.join(' · ') : 'Dados atualizados.';
}
