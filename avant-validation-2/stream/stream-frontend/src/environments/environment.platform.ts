/** Inside the esport platform (docker-compose.platform.yml): same realm and same gateway as the other microservices. */
export const environment = {
  production: true,
  /** Same origin: nginx sends /api and /ws to the platform's API gateway. */
  apiUrl: '/api',
  wsUrl: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`,
  keycloak: { url: 'http://localhost:8180', realm: 'esport', clientId: 'stream-web' },
  registrationEnabled: true,
  sites: { tournaments: 'http://localhost:4200', training: 'http://localhost:3000', coaching: 'http://localhost:4400', store: 'http://localhost:4500', recruitment: 'http://localhost:4600' },
};
