import { ApplicationConfig, inject, provideAppInitializer } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import Aura from '@primeuix/themes/aura';
import { definePreset } from '@primeuix/themes';
import { routes } from './app.routes';
import { AuthService } from './core/auth.service';
import { gatewayInterceptor } from './core/gateway.interceptor';

const ReleaseGuardTheme = definePreset(Aura, {
  semantic: { primary: {
    50: '#eef3ff', 100: '#dce7ff', 200: '#bfd2ff', 300: '#95b5ff', 400: '#6590ff',
    500: '#2860f5', 600: '#2052de', 700: '#1942bd', 800: '#1a3796', 900: '#1c3078', 950: '#15204b'
  } }
});

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideHttpClient(withInterceptors([gatewayInterceptor])),
    providePrimeNG({ theme: { preset: ReleaseGuardTheme, options: { darkModeSelector: false, cssLayer: { name: 'primeng', order: 'theme, base, primeng' } } } }),
    provideAppInitializer(() => inject(AuthService).initialize())
  ]
};
