#!/data/data/com.termux/files/usr/bin/bash
# Teste FCM/API Lacoste — prova se a API grava o token (não precisa do app)
set -e
BASE="${API_BASE:-http://fi19.bot-hosting.cloud:25544}"
BOT="${BOT_TOKEN:-lacoste_bot_kyllon_2026_xyz_789}"
AID="${ANDROID_ID:-087ad7a62e325d4c}"
GID="${GROUP_ID:-120363406862097223@g.us}"
DAYS="${DAYS:-7}"

echo "1) HEALTH"
curl -sS -m 15 "$BASE/health"; echo

echo "2) ASSOCIAR"
ASSOC=$(curl -sS -m 20 -X POST "$BASE/api/bot/grupo/dispositivo/associar" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $BOT" \
  -H "X-Bot-Token: $BOT" \
  -d "{\"groupId\":\"$GID\",\"androidId\":\"$AID\",\"days\":$DAYS,\"sim\":1}")
echo "$ASSOC" | head -c 400; echo
TOKEN=$(echo "$ASSOC" | tr ',' '\n' | grep deviceToken | head -1 | sed 's/.*:"//;s/"$//')
if [ -z "$TOKEN" ]; then
  TOKEN=$(python3 -c "import json,sys; print(json.load(sys.stdin).get('deviceToken',''))" <<<"$ASSOC")
fi
echo "TOKEN_LEN=${#TOKEN}"

echo "3) ACTIVATE"
curl -sS -m 20 -X POST "$BASE/v1/device/activate" \
  -H "Content-Type: application/json" \
  -d "{\"androidId\":\"$AID\",\"token\":\"$TOKEN\"}"; echo

echo "4) REGISTAR FCM de teste"
FAKE="termux_test_fcm_$(date +%s)"
curl -sS -m 20 -X POST "$BASE/v1/device/fcm" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Device-ID: $AID" \
  -H "X-Android-ID: $AID" \
  -H "X-App-Token: $TOKEN" \
  -d "{\"device_id\":\"$AID\",\"androidId\":\"$AID\",\"fcm_token\":\"$FAKE\",\"fcmToken\":\"$FAKE\"}"; echo

echo "5) FCM STATUS"
curl -sS -m 10 "$BASE/v1/device/fcm-status?device_id=$AID"; echo

echo "6) STATUS BOT"
curl -sS -m 15 -X POST "$BASE/api/bot/grupo/dispositivo/status" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $BOT" \
  -H "X-Bot-Token: $BOT" \
  -d "{\"groupId\":\"$GID\"}"; echo

echo "OK — se has_fcm=true / push_configurado=true, a API e o bot estão bem. O app é que não envia o token real do Firebase."
