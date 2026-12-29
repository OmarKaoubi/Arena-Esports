/** Local development. Every address the app uses is defined here. */
export const environment = {
  production: false,
  /** Relative: the dev server proxies /api to port 8085 (proxy.conf.json). Later: the Gateway URL. */
  apiUrl: '/api',
  /** Direct to STREAM-SERVICE because Gateway MVC 5.0.x cannot proxy WebSockets. Change after the upgrade. */
  wsUrl: 'ws://localhost:8085/ws',
  keycloak: { url: 'http://localhost:8180', realm: 'gaming', clientId: 'gaming-angular' },
  /** Set to true after enabling "User registration" in the Keycloak realm. */
  registrationEnabled: false,
  /** The other sites of the platform. Empty: this site runs alone and shows no link to them. */
  sites: { tournaments: '', training: '', coaching: '', store: '', recruitment: '' },
};
