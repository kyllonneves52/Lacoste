import { requireNativeModule } from 'expo-modules-core';

const Native: any = (() => { try { return requireNativeModule('MozUssd'); } catch { return null; } })();

/** Copia texto usando o ClipboardManager Android do módulo nativo. */
export async function copyText(value: unknown): Promise<void> {
  const text = String(value ?? '');
  if (!text) throw new Error('Não há conteúdo para copiar.');
  if (!Native?.copyToClipboard) throw new Error('Clipboard nativo indisponível. Atualiza/recompila o aplicativo.');
  await Native.copyToClipboard(text);
}
