#!/bin/sh
# Exécuté DANS le conteneur Keycloak. esport-realm.json n'est importé qu'à la création du realm : sur une installation
# existante, ce script ajoute le client du site Arena Live (stream-web) sans toucher aux comptes. Sans effet s'il existe.
set -e
K="/opt/keycloak/bin/kcadm.sh"; C="--config /tmp/kcadm.config"
$K config credentials $C --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" 2>/dev/null
if $K get clients $C -r esport -q clientId=stream-web --fields clientId | grep -q stream-web; then
  echo "stream-web : deja present"
else
  $K create clients $C -r esport -f - <<'JSON'
{ "clientId": "stream-web", "name": "Arena Live (Stream)", "publicClient": true, "standardFlowEnabled": true,
  "directAccessGrantsEnabled": false, "redirectUris": ["http://localhost:4300/*"], "webOrigins": ["http://localhost:4300"],
  "attributes": { "pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "http://localhost:4300/*" } }
JSON
  echo "stream-web : ajoute"
fi
rm -f /tmp/kcadm.config
