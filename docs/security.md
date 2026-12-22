# Seguridad

La app no se conecta a un servidor, pero se diseña como si existiera. Este documento define las reglas que debe cumplir el código.

## Aislamiento entre usuarios

**Una transacción del usuario A nunca debe llegar al usuario B.** Cinco reglas lo protegen:

1. **La identidad sale de la sesión.** Ninguna pantalla ni use case recibe un id de usuario para pedir transacciones.
2. **El servidor simulado autoriza.** Recibe el token, resuelve a quién pertenece y entrega solo sus registros.
3. **El dominio verifica.** Si un registro trae otro dueño, `GetTransactionsUseCase` [descarta toda la respuesta](transactions.md#reglas) y devuelve un error.
4. **Salir limpia todo.** Se borran la sesión, los datos en memoria y el historial de navegación.
5. **Las cargas tardías se descartan.** Si A sale mientras carga su lista, el resultado no aparece en la sesión de B.

Cada regla necesita al menos una prueba automática.

## Servidor simulado

`:core:data` define `BankApi`, con login, cierre de sesión y consulta de transacciones. `FakeBankApi` la implementa con los JSON locales: valida credenciales, emite un token con caducidad y rechaza los tokens inválidos.

Los usuarios y sus archivos están en [demo-data.md](demo-data.md).

Para usar un servidor real se reemplaza `FakeBankApi`. El dominio y las pantallas no cambian.

## Riesgos y medidas

| Riesgo | Medida |
| --- | --- |
| Contraseñas expuestas | PBKDF2-HMAC-SHA256 con sal única y 600,000 iteraciones, y comparación en tiempo constante |
| Adivinar contraseñas | [Bloqueo de 5 minutos](login.md#reglas) tras 5 intentos fallidos, que se conserva al reiniciar la app |
| Descubrir qué usuarios existen | Mismo mensaje y mismo trabajo de cómputo, exista o no el usuario |
| Robo de la sesión guardada | Sesión cifrada con AES-GCM y llave en Android Keystore |
| Teléfono desatendido | La sesión [caduca tras 5 minutos de inactividad](session.md#reglas) |
| Capturas de pantalla | `FLAG_SECURE` en Login y Transacciones |
| Copias de seguridad | Respaldo desactivado para los datos de la app |
| Fuga por logs o red | Sin datos sensibles en logs y sin permiso de Internet |
| Ingeniería inversa | R8 en la versión release |

`PasswordHasher` calcula el hash. Es lento a propósito, así que debe correr fuera del hilo principal. Sus pruebas lo comparan con resultados publicados de PBKDF2.

El número de iteraciones sigue la [guía de OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).

[`Money`](domain.md#tipos-de-un-solo-valor) y [`Transaction`](domain.md#transaction) ocultan su contenido al convertirse en texto, para que no llegue a un log por accidente. [`Session`](domain.md#session) no incluye el token: ese dato se queda en `:core:data`.

La contraseña vive solo en el campo de texto. `ChallengePasswordField` recibe un `TextFieldState` creado con `remember`, porque `rememberTextFieldState` la escribiría en el estado que guarda Android.

## Límites

Los hashes y los JSON viajan en el APK, así que alguien con herramientas puede extraerlos. El servidor simulado demuestra el diseño, pero no sustituye la protección de un servidor real.

El bloqueo y la caducidad usan la hora del teléfono. Adelantar el reloj termina antes el bloqueo, y atrasarlo alarga la sesión. En producción, el servidor controla ambos con su propia hora.

En producción se agregaría:

- Autenticación y autorización en el servidor, con tokens de corta vida, renovación y revocación.
- TLS con certificate pinning.
- Biometría para desbloquear la llave de la sesión.
- Play Integrity para detectar apps o dispositivos alterados.
