-- Garante que a mesma mensagem de pagamento não é guardada duas vezes,
-- mesmo se o cliente reenviar com um eventId diferente.
DELETE FROM verification_inbox a
USING verification_inbox b
WHERE a.ctid < b.ctid
  AND a.matched_at IS NULL
  AND b.matched_at IS NULL
  AND COALESCE(a.sms_device_id, '') = COALESCE(b.sms_device_id, '')
  AND a.payment_id = b.payment_id
  AND a.amount_mt = b.amount_mt
  AND a.provider = b.provider
  AND md5(a.sms_text) = md5(b.sms_text)
  AND COALESCE(a.sms_sender, '') = COALESCE(b.sms_sender, '');

CREATE UNIQUE INDEX IF NOT EXISTS idx_verification_inbox_sms_once
ON verification_inbox (
  COALESCE(sms_device_id, ''), payment_id, amount_mt, provider,
  md5(sms_text), COALESCE(sms_sender, '')
)
WHERE matched_at IS NULL;
