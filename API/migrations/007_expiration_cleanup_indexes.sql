-- Keep the 30-second expiration sweeper fast even when SMS inbox grows.
CREATE INDEX IF NOT EXISTS payment_verifications_expiry_idx
  ON payment_verifications(status, expires_at);

CREATE INDEX IF NOT EXISTS verification_inbox_expiry_idx
  ON verification_inbox(expires_at)
  WHERE matched_at IS NULL;
