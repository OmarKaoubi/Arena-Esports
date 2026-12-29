#!/bin/sh
# Exécuté DANS le conteneur Keycloak. esport-realm.json n'est importé qu'à la création du realm : sur une installation
# existante, ce script ajoute ce que les autres sites demandent (clients stream-web, coaching-web, store-web et recruitment-web, rôles COACH et
# RECRUITER avec leur compte de démonstration, compte de service esport-admin-service) sans toucher aux comptes existants. Sans effet si tout est déjà là.
set -e
K="/opt/keycloak/bin/kcadm.sh"; C="--config /tmp/kcadm.config"
$K config credentials $C --server http://localhost:8080 --realm master --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" 2>/dev/null

ensure_client() { # clientId nom adresse
  if $K get clients $C -r esport -q clientId="$1" --fields clientId | grep -q "\"$1\""; then
    echo "$1 : deja present"
  else
    $K create clients $C -r esport -f - <<JSON
{ "clientId": "$1", "name": "$2", "publicClient": true, "standardFlowEnabled": true,
  "directAccessGrantsEnabled": false, "redirectUris": ["$3/*"], "webOrigins": ["$3"],
  "attributes": { "pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "$3/*" } }
JSON
    echo "$1 : ajoute"
  fi
}
ensure_client stream-web "Arena Live (Stream)" http://localhost:4300
ensure_client coaching-web "Coaching" http://localhost:4400
ensure_client store-web "Boutique" http://localhost:4500
ensure_client recruitment-web "Recrutement" http://localhost:4600

ensure_role() { # role description compte prenom nom
  if $K get roles $C -r esport --fields name | grep -q "\"$1\""; then
    echo "role $1 : deja present"
    return
  fi
  $K create roles $C -r esport -s name="$1" -s "description=$2"
  # compte de démonstration, comme admin, organizer et player : créé une seule fois, avec le rôle
  if ! $K get users $C -r esport -q username="$3" -q exact=true --fields username | grep -q "\"$3\""; then
    $K create users $C -r esport -s username="$3" -s email="$3@esport.local" -s emailVerified=true -s enabled=true -s firstName="$4" -s lastName="$5"
    $K set-password $C -r esport --username "$3" --new-password "$3"
    $K add-roles $C -r esport --uusername "$3" --rolename "$1"
  fi
  echo "role $1 : ajoute"
}
ensure_role COACH "Propose des séances de coaching" coach Anis Khelifi
ensure_role RECRUITER "Publie des offres de recrutement" recruiter Salma Trabelsi

# Compte de service de match-tournament-service : sans lui, l'admin ne peut ni bloquer ni supprimer un compte.
# Mêmes droits et même secret de développement que dans esport-realm.json (KEYCLOAK_ADMIN_SECRET pour en changer).
SVC=esport-admin-service
if $K get clients $C -r esport -q clientId="$SVC" --fields clientId | grep -q "\"$SVC\""; then
  echo "$SVC : deja present"
else
  $K create clients $C -r esport -f - <<JSON
{ "clientId": "$SVC", "name": "NexusPlay admin service (gestion des comptes)", "publicClient": false,
  "clientAuthenticatorType": "client-secret", "secret": "${KEYCLOAK_ADMIN_SECRET:-esport-admin-secret-dev}",
  "serviceAccountsEnabled": true, "standardFlowEnabled": false, "directAccessGrantsEnabled": false }
JSON
  echo "$SVC : ajoute"
fi
# sans effet si les droits sont déjà là
$K add-roles $C -r esport --uusername "service-account-$SVC" --cclientid realm-management --rolename manage-users --rolename view-users
rm -f /tmp/kcadm.config
