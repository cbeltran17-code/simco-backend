# Conectar el frontend a la API

Los componentes no cambian. Pasos en `simco-frontend`:

1. Levanta la API (ver README) y sirve el front en `http://localhost:5000` (`npx ng serve --port 5000`).
2. Copia `docs/frontend/http-apis.ts` a `src/app/core/http/http-apis.ts`.
3. En `src/app/core/api/api-error.ts`, añade al tipo `CodigoError`:
   `| 'NO_AUTENTICADO' | 'ACCESO_DENEGADO' | 'DEMASIADAS_SOLICITUDES' | 'ERROR_INTERNO'`
4. En `src/app/core/mock/mock.providers.ts`, cambia cada `useClass: MockXApi` por `useClass: HttpXApi`
   (Auth, Catalogo, Participantes, Inscripciones, Correos, Dashboard, Gps).
5. En `src/environments/environment.ts`: `useMockData: false`, `simulatedLatencyMs: 0`.
6. Recomendado: ante un 401 en una ruta protegida, cerrar sesión. En `auth.interceptor.ts`:

   ```ts
   export const authInterceptor: HttpInterceptorFn = (req, next) => {
     const auth = inject(AuthService);
     const token = auth.token();
     const peticion = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
     return next(peticion).pipe(
       tap({ error: e => { if (e.status === 401 && !req.url.endsWith('/auth/login')) auth.logout(); } }),
     );
   };
   ```
   (`tap` se importa de `rxjs`.)

Cierra la sesión simulada que quedara en el navegador antes de probar.
