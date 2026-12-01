import { createApp } from 'vue';
import App from './App.vue';
import StartupError from './StartupError.vue';
import { useAuth } from '@/core/auth/use-auth';
import { loadConfig } from '@/core/config/app-config';
import './styles.css';

async function start(): Promise<void> {
  const config = await loadConfig();
  await useAuth().init(config);
  const { router } = await import('./router');
  createApp(App).use(router).mount('#app');
}

start().catch((error: unknown) => {
  console.error(error);
  const message = error instanceof Error ? error.message : 'Configurarea nu a putut fi citită.';
  createApp(StartupError, { message }).mount('#app');
});
