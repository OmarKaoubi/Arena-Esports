/** Adresses utilisées par tout le front (une seule place à modifier). */
export const API_URL = 'http://localhost:8090';          // API Gateway : TOUS les appels passent par elle

export const KEYCLOAK_CONFIG = {
  url: 'http://localhost:8180',                           // serveur Keycloak
  realm: 'esport',
  clientId: 'esport-front',                               // client PUBLIC (pas de secret dans un front)
};
