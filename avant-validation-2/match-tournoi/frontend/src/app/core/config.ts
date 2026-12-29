export const config = {
  /** API Gateway (toutes les requêtes passent par elle) */
  apiUrl: 'http://localhost:8090/api',
  keycloak: { url: 'http://localhost:8180', realm: 'esport', clientId: 'esport-web' },
  /** Les autres sites de la plateforme (même compte Keycloak : on y arrive déjà connecté). */
  sites: { stream: 'http://localhost:4300', training: 'http://localhost:3000', coaching: 'http://localhost:4400', store: 'http://localhost:4500', recruitment: 'http://localhost:4600' },
};
