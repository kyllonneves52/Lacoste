-- Reorganiza a integração para identificar o sistema SMS nativo do Venda Auto.
-- Não altera nem substitui o receiver, a fila ou o encaminhador Android original.
DO $$ BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name='verification_devices')
     AND NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name='sms_devices') THEN
    ALTER TABLE verification_devices RENAME TO sms_devices;
  END IF;
END $$;
DO $$ BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='payment_verification_configs' AND column_name='verification_device_id') THEN
    ALTER TABLE payment_verification_configs RENAME COLUMN verification_device_id TO sms_device_id;
  END IF;
  IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='payment_verifications' AND column_name='verification_device_id') THEN
    ALTER TABLE payment_verifications RENAME COLUMN verification_device_id TO sms_device_id;
  END IF;
  IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='verification_inbox' AND column_name='verification_device_id') THEN
    ALTER TABLE verification_inbox RENAME COLUMN verification_device_id TO sms_device_id;
  END IF;
END $$;
