export const config = {
  /** API Gateway (toutes les requêtes passent par elle) */
  apiUrl: 'http://localhost:8090/api',
  keycloak: { url: 'http://localhost:8180', realm: 'esport', clientId: 'esport-web' },
};
