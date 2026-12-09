# iPhone como GPS (temporal)

1. PC e iPhone en el mismo Wi-Fi. Backend levantado.
2. En la PC: `ipconfig` y copia la "Dirección IPv4" del Wi-Fi.
3. En el iPhone abre en Safari `http://IP:8080/api/public/cupos`. Si no carga, permite Java en el Firewall de Windows (red privada).
4. Traccar Client:
   - Identificador del dispositivo: `GPS-003`
   - URL del servidor: `http://IP:8080/api/public/rastreo/iphone-dev`
   - Activa el servicio. Ubicación "Siempre" y precisa.
5. Ver la ubicación: Swagger (http://localhost:8080/api/swagger-ui.html) con token de admin, `GET /gps/posiciones`.

## Fuera de la red de la casa (datos móviles)

1. La clave del rastreo ya no es `iphone-dev`: está en `.env` (`RASTREO_CLAVE`), que no se sube a Git.
   `.env` también cambia `JWT_SECRET` y `RECIBOS_SECRETO`, porque el túnel deja el backend expuesto a internet.
2. Con el backend encendido, abre el túnel:
   `"C:\Program Files (x86)\cloudflared\cloudflared.exe" tunnel --url http://localhost:8080`
3. Copia la dirección `https://….trycloudflare.com` que muestra y pon en Traccar Client:
   `https://….trycloudflare.com/api/public/rastreo/<RASTREO_CLAVE>`
4. La dirección cambia cada vez que se abre el túnel. Ciérralo (Ctrl+C) cuando no lo uses.
