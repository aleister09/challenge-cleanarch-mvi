# Seguridad

La app no se conecta a un servidor, pero se diseña como si existiera. Este documento define las reglas que debe cumplir el código.

## Aislamiento entre usuarios

**Una transacción del usuario A nunca debe llegar al usuario B.** Cinco reglas lo protegen:

1. **La identidad sale de la sesión.** Ninguna pantalla ni use case recibe un id de usuario para pedir transacciones.
2. **El servidor simulado autoriza.** Recibe el token, resuelve a quién pertenece y entrega solo sus registros.
3. **El dominio verifica.** Si un registro trae otro dueño, `GetTransactionsUseCase` [descarta toda la respuesta](transactions.md#reglas) y devuelve un error.
4. **Salir limpia todo.** Se borran la sesión, los datos en memoria y el historial de navegación.
5. **Las cargas tardías se descartan.** Si A sale mientras carga su lista, el resultado no aparece en la sesión de B.

`UserIsolationTest`, en `:feature:transactions`, demuestra estas reglas con las piezas reales, desde el use case hasta los JSON. Lo único falso es el cifrado, porque Android Keystore no existe en la computadora:

| Regla | Qué comprueba |
| --- | --- |
| 1 y 2 | Ana y Luis entran uno después del otro y cada quien recibe solo sus 500 transacciones |
| 3 | Si el servidor manda por error lo de Ana a Luis, no se muestra nada |
| 4 | Después de salir, el token de Ana ya no sirve y al reiniciar la app no hay sesión |
| 5 | Si Ana sale mientras carga su lista, el resultado se descarta, entre o no Luis |

La parte de la regla 4 sobre el historial la prueba `NavigationViewModelTest`, en `:app`: al salir o caducar la sesión, Login es la única pantalla que queda. Los datos en memoria se borran porque cada ViewModel termina con su pantalla.

`MultiUserTest`, también en `:app`, repite el recorrido en un emulador o teléfono, desde la pantalla y con el cifrado real. Ana entra, sale y entra Luis en la misma app. Después se revisan las 500 filas de la lista: todas son de Luis y ninguna es de Ana.

## Servidor simulado

`:core:data` define `BankApi`, con login, cierre de sesión y consulta de transacciones. `FakeBankApi` la implementa con los [JSON locales](demo-data.md).

```mermaid
sequenceDiagram
    participant App
    participant Server as FakeBankApi
    App->>Server: login(usuario, contraseña)
    Server-->>App: token
    App->>Server: getTransactions(token)
    Note over Server: ¿De quién es el token?
    Server-->>App: solo las transacciones de su dueño
    App->>Server: logout(token)
    Note over Server: El token deja de servir
```

- **El token decide qué datos se leen.** La app no puede pedir los de un usuario. El servidor abre solo el archivo del dueño del token, y los demás ni siquiera se cargan.
- **El token es aleatorio.** Son 32 bytes de `SecureRandom`, así que no se puede adivinar ni contiene datos del usuario.
- **Caduca a los 30 minutos**, aunque haya actividad. La [inactividad](session.md#reglas) cierra la sesión antes.
- **El servidor recuerda los tokens al reiniciar la app**, como lo haría uno real. Guarda solo su hash SHA-256, en una carpeta privada que no se respalda.

| `BankError` | Cuándo ocurre |
| --- | --- |
| `InvalidCredentials` | El usuario no existe o la contraseña es incorrecta |
| `Unauthorized` | El token no existe, caducó o se cerró |
| `Unavailable` | Los datos faltan o están dañados |

Para usar un servidor real se reemplaza `FakeBankApi`. El dominio y las pantallas no cambian.

## Riesgos y medidas

| Riesgo | Medida |
| --- | --- |
| Contraseñas expuestas | PBKDF2-HMAC-SHA256 con sal única y 600,000 iteraciones, y comparación en tiempo constante |
| Adivinar contraseñas | [Bloqueo de 5 minutos](login.md#reglas) tras 5 intentos fallidos, que se conserva al reiniciar la app |
| Descubrir qué usuarios existen | Mismo mensaje y mismo trabajo de cómputo, exista o no el usuario |
| Robo de la sesión guardada | [Sesión cifrada](session.md#cómo-se-guarda) con AES-256-GCM y llave en Android Keystore |
| Teléfono desatendido | La sesión [caduca tras 5 minutos de inactividad](session.md#reglas) |
| Capturas de pantalla | `FLAG_SECURE` en toda la app. También bloquea grabaciones y oculta el contenido en las apps recientes |
| Copias de seguridad | [Respaldo desactivado](#respaldos), en la nube y al cambiar de teléfono |
| Fuga por logs o red | Sin datos sensibles en logs y sin permiso de Internet |
| Ingeniería inversa | [R8 en la versión release](#versión-release) |

[`Money`](domain.md#tipos-de-un-solo-valor) y [`Transaction`](domain.md#transaction) ocultan su contenido al convertirse en texto, para que no llegue a un log por accidente. [`Session`](domain.md#session) no incluye el token: ese dato se queda en `:core:data`.

La contraseña vive solo en el campo de texto. `ChallengePasswordField` recibe un `TextFieldState` creado con `remember`, porque `rememberTextFieldState` la escribiría en el estado que guarda Android.

## Por qué PBKDF2

Un hash rápido, como SHA-256, permite probar muchísimas contraseñas por segundo si alguien obtiene los hashes. PBKDF2 repite el cálculo para que cada intento sea costoso, y la sal hace que dos contraseñas iguales tengan hashes distintos.

| Opción | Por qué sí o por qué no |
| --- | --- |
| PBKDF2 | Android lo incluye desde la versión 8.0, la mínima de la app. No agrega librerías |
| Argon2id | También gasta memoria, así que resiste mejor los ataques con GPU. Android no lo incluye y requiere una librería externa |
| bcrypt y scrypt | Son válidos, pero Android no ofrece una API pública para usarlos |

El número de iteraciones sigue la [guía de OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html), que recomienda Argon2id como primera opción y también acepta PBKDF2. En producción el hash se calcula en el servidor, donde Argon2id sería la mejor elección.

`PasswordHasher` es lento a propósito, así que corre fuera del hilo principal. Sus pruebas lo comparan con resultados publicados de PBKDF2.

## Respaldos

Ningún dato de la app sale del teléfono. Lo protegen dos medidas independientes:

- **La app no participa en los respaldos.** `allowBackup="false"` los desactiva. Desde Android 12, en algunos teléfonos eso no impide copiar los datos a uno nuevo, así que `data_extraction_rules.xml` excluye todas las carpetas en los dos casos.
- **Los archivos viven en `noBackupFilesDir`,** la carpeta que Android nunca respalda. Ahí están la sesión, los tokens del servidor simulado y los intentos de login.

## Versión release

`./gradlew assembleRelease` genera el APK con R8, que quita el código sin usar y cambia los nombres de clases y métodos. No hacen falta reglas propias, porque cada librería trae las suyas.

R8 dificulta leer el código, pero no lo impide ni cifra los JSON.

El APK se firma con la llave de debug, solo para poder instalarlo en esta demostración. Esa llave no identifica a nadie: una app publicada necesita su propia llave privada, fuera del repositorio.

## Límites

Los hashes y los JSON viajan en el APK, así que alguien con herramientas puede extraerlos. El servidor simulado demuestra el diseño, pero no sustituye la protección de un servidor real.

El bloqueo se guarda en el teléfono, así que borrar los datos de la app lo quita. En producción lo guarda el servidor.

El bloqueo y la caducidad usan la hora del teléfono. Adelantar el reloj termina antes el bloqueo, y atrasarlo alarga la sesión. En producción, el servidor controla ambos con su propia hora.

`FLAG_SECURE` no evita que alguien fotografíe la pantalla con otro teléfono.

Si la sesión caduca mientras el teléfono duerme, la lista puede verse un instante al volver, hasta que la app revisa la hora y abre Login.

En producción se agregaría:

- Autenticación y autorización en el servidor, con tokens de corta vida, renovación y revocación.
- TLS con certificate pinning.
- Biometría para desbloquear la llave de la sesión.
- Play Integrity para detectar apps o dispositivos alterados.
