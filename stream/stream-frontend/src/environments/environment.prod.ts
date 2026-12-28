/** Production: replace the addresses before building. */
export const environment = {
  production: true,
  apiUrl: '/api',
  wsUrl: 'wss://CHANGE-ME/ws',
  keycloak: { url: 'https://CHANGE-ME', realm: 'gaming', clientId: 'gaming-angular' },
  registrationEnabled: false,
};
