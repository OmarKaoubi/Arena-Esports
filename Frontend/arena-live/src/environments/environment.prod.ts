/** Production: replace the addresses before building. */
export const environment = {
  production: true,
  apiUrl: '/api',
  wsUrl: 'wss://CHANGE-ME/ws',
  keycloak: { url: 'https://CHANGE-ME', realm: 'gaming', clientId: 'gaming-angular' },
  registrationEnabled: false,
  /** The other sites of the platform. Empty: this site runs alone and shows no link to them. */
  sites: { tournaments: '', training: '', coaching: '', store: '', recruitment: '' },
};
