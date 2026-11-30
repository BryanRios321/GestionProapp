# GestiónPro2 - Android

Proyecto Android Kotlin + Jetpack Compose reconstruido a partir de los endpoints PHP proporcionados.

## Incluye
- Inicio de sesión de demostración local.
- Panel principal con resumen.
- CRUD de clientes, servicios y órdenes conectado al API PHP/MySQL.
- Actualización manual de datos.

## Acceso local de demostración
Correo: admin@gestionpro.com
Contraseña: Admin123

Este inicio de sesión es local y educativo; no consulta la tabla `usuarios` del servidor.

## API
La URL está en `app/src/main/java/com/gestionpro/app/network/ApiClient.kt`.
Actualmente usa el túnel Quick Tunnel proporcionado en la conversación:
`https://exclusive-primary-candles-tops.trycloudflare.com/gestionpro/api/`

Si Cloudflare genera otra dirección, reemplaza el valor de `BASE_URL` y recompila.

## Abrir
1. Extrae el ZIP.
2. En Android Studio, elige Open y selecciona la carpeta `GestionPro2`.
3. Espera a que Gradle termine de sincronizar.
4. Conecta un Android o inicia un emulador.
5. Pulsa Run.

Mantén XAMPP (Apache y MySQL) y la ventana de Cloudflared abiertas durante las pruebas.
