import { createRoot } from 'react-dom/client';
import App from './App';
import { keycloak } from './api';
import './style.css';

const root = createRoot(document.getElementById('root'));
keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
  .catch(() => false)
  .then(() => root.render(<App />));
