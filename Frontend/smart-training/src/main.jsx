import { createRoot } from 'react-dom/client';
import App from './App';
import { ensureProfile, keycloak } from './api';
import '@fontsource-variable/inter/wght.css';
import '@fontsource/rajdhani/latin-600.css';
import '@fontsource/rajdhani/latin-700.css';
import './style.css';

const root = createRoot(document.getElementById('root'));
keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
  .catch(() => false)
  .then(connected => connected && ensureProfile())
  .then(() => root.render(<App />));
