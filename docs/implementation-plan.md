# Plan de implementación

21 de diciembre de 2026 · Alejandro

> Este es el plan con el que se construyó la app, y se conserva como evidencia. Incluye los ajustes hechos durante el trabajo, como pasar las capas a paquetes dentro de cada feature y el Splash a `:app`. Para publicarlo se quitaron el nombre de la empresa y algunas notas personales, y el diagrama se pasó a Mermaid.
>
> El código cambió algunos detalles después. Si algo no coincide, valen los demás documentos de esta carpeta:
>
> - La sesión se guarda en un archivo cifrado propio, no en DataStore.
> - `FLAG_SECURE` cubre toda la app, no solo Login y Transacciones.
> - El repositorio de transacciones no guarda copias en memoria.
> - El CI no usa emulador. Las pruebas instrumentadas se corren en un dispositivo.

La app se construye en Kotlin y Jetpack Compose, con Material 3, Clean Architecture dentro de cada feature y MVI, y funciona sin red. El dominio no usa Android, así que las reglas se prueban sin emulador.

## Alcance

**Incluye**

- Splash que revisa si hay sesión activa y decide a dónde ir.
- Login con varios usuarios de demostración, cierre de sesión y cambio de usuario.
- Lista de 500 transacciones leídas de un JSON dentro de la app.
- Pruebas unitarias, pruebas instrumentadas y un README que explique las decisiones.

**No incluye:** registro de usuarios, backend, detalle de transacción ni biometría. Son extensiones naturales.

## Arquitectura y módulos

Cada feature es un solo módulo con tres paquetes: `domain`, `data` y `presentation`. La presentación nunca importa datos: depende de interfaces del dominio y Hilt conecta la implementación. Gradle impide que un feature use otro; los límites entre paquetes los comprueba una prueba que revisa los imports.

```mermaid
flowchart TD
    app[":app<br/>MainActivity, Splash, navegación y grafo de Hilt"] --> auth
    app --> transactions
    subgraph auth [":feature:auth"]
        authUi["presentation<br/>Login"] --> authDomain["domain<br/>Login, bloqueo y contratos"]
        authData["data<br/>Repositorios"] --> authDomain
    end
    subgraph transactions [":feature:transactions"]
        txUi["presentation<br/>Lista de 500"] --> txDomain["domain<br/>Transacciones, montos y contratos"]
        txData["data<br/>Repositorio"] --> txDomain
    end
    subgraph core [":core"]
        ui[":designsystem y :mvi<br/>Material 3 y base de MVI"]
        coreDomain[":domain<br/>Usuario, sesión y Outcome"]
        coreData[":data<br/>Servidor simulado, sesión"] --> coreDomain
    end
    authDomain --> coreDomain
    txDomain --> coreDomain
```

Cinco detalles que el diagrama no muestra:

- **`:core:designsystem`** define colores, tipografía, espaciados y componentes propios sobre Material 3, con previews en claro y oscuro. No conoce usuarios ni transacciones. `:app` también usa su tema.
- **`:core:mvi`** contiene la clase base de los ViewModels. La usan los dos features y el splash.
- **`:core:testing`** contiene fakes y reglas compartidas, y solo se usa en pruebas.
- La sesión vive en :core porque la usan los dos features y la navegación: transacciones la necesita para saber quién entró y para salir.
- El splash vive en `:app` porque no es parte del login: lee la sesión y decide si abrir Login o la lista.

### Use cases

| Use case | Qué hace |
| --- | --- |
| `LoginUseCase` | Valida los campos, aplica el bloqueo por intentos, verifica credenciales y crea la sesión |
| `LogoutUseCase` | Borra la sesión y los datos en memoria del usuario |
| `ObserveSessionUseCase` | Emite la sesión activa, o ninguna si caducó |
| ExtendSessionUseCase | Reinicia los 5 minutos de inactividad cuando la persona usa la app |
| `GetTransactionsUseCase` | Entrega las transacciones del usuario activo, de la más reciente a la más antigua. No recibe un id de usuario: lo toma de la sesión |

Los errores esperados viajan como tipos sellados del dominio, por ejemplo `LoginError.InvalidCredentials`, no como excepciones.

### MVI

Cada pantalla define un contrato con tres tipos y un flujo en una sola dirección:

1. La vista envía un `Intent`, por ejemplo `LoginIntent.Submit`.
2. El ViewModel ejecuta el use case y un reducer puro calcula el nuevo `State`.
3. La vista dibuja el `State`, expuesto como `StateFlow`.
4. Lo que ocurre una sola vez, como navegar, sale como `Effect` por un `Channel`.

```kotlin
sealed interface LoginIntent {
    // El texto vive en el campo; solo viaja al enviar
    class Submit(val username: String, val password: String) : LoginIntent
}

data class LoginState(
    val isLoading: Boolean = false,
    val error: LoginError? = null,
)

sealed interface LoginEffect {
    data object NavigateToTransactions : LoginEffect
}
```

Los campos de texto actuales de Compose guardan su propio estado (`TextFieldState`). Gracias a eso, la contraseña nunca forma parte de `LoginState`.

## Pantallas

| Pantalla | Comportamiento | Estados |
| --- | --- | --- |
| Splash | Muestra el logo mientras lee la sesión, sin espera artificial. Va a la lista si la sesión es válida; si no, a Login. | Cargando |
| Login | Usuario y contraseña, mostrar u ocultar contraseña, botón deshabilitado mientras valida. | Inicial, cargando, error, bloqueado |
| Transacciones | Lista con fecha, concepto, monto y tipo. Encabezado con el usuario activo y botón para salir. | Cargando, contenido, vacío, error |

Android 12 y posteriores siempre muestran su propio splash. Usaremos la librería SplashScreen con el mismo fondo y logo para que ambos se vean como uno solo.

Con Navigation 3, el historial es una lista que controla la app. Al salir o caducar la sesión se vacía y queda solo Login. El botón Atrás no regresa a las transacciones.

## Datos

- **Usuarios:** un JSON con dos usuarios de demostración, cada uno con su sal y su hash. Las contraseñas de prueba solo aparecen en el README.
- **Transacciones:** un JSON de 500 por usuario, creado con un script de semilla fija para que siempre sea igual. Cada registro lleva el id de su dueño.
- **Montos:** enteros en centavos, nunca `Double`, para no perder precisión.
- **Lectura:** en segundo plano y una sola vez por sesión; después se sirve desde memoria.
- **Lista:** `LazyColumn` con llave estable por transacción.

No usaremos Room ni Paging: 500 registros locales de solo lectura caben en memoria. El repositorio es una interfaz, así que se pueden agregar después sin tocar dominio ni pantallas.

## Seguridad

### Aislamiento entre usuarios

Una transacción del usuario A nunca debe llegar al usuario B. Es un requisito explícito y se protege en cinco puntos:

1. **La identidad sale de la sesión.** Ninguna pantalla ni use case puede pedir las transacciones de otro usuario, porque no existe ese parámetro.
2. **El servidor simulado autoriza.** Recibe el token, resuelve a quién pertenece y entrega solo sus registros.
3. **El dominio verifica.** Si un registro trae otro dueño, se descarta toda la respuesta y se muestra un error.
4. **Salir limpia todo.** Se borran la sesión, los datos en memoria y el historial de navegación.
5. **Las cargas tardías se descartan.** Si A sale mientras carga su lista, el resultado no puede aparecer en la sesión de B.

### Seguridad sin servidor

La app se diseña como si el servidor existiera. `:core:data` define una interfaz `BankApi` con login, cierre de sesión y consulta de transacciones, y `FakeBankApi` la implementa con los JSON locales.

`FakeBankApi` valida credenciales, emite un token con caducidad y rechaza los tokens inválidos. Para conectar un servidor real se reemplaza esa clase; el dominio y las pantallas no cambian.

| Se implementa en el challenge | Se documenta para producción |
| --- | --- |
| Token opaco con caducidad | Tokens de corta vida, renovación y revocación en el servidor |
| Autorización por token en `FakeBankApi` | La misma regla en el servidor real |
| Sesión cifrada con Android Keystore | Biometría para desbloquear la llave |
| Sin permiso de Internet | TLS y certificate pinning |
| R8 y `FLAG_SECURE` | Play Integrity para detectar apps o dispositivos alterados |

### Riesgos y medidas

| Riesgo | Medida |
| --- | --- |
| Contraseñas expuestas en la app | PBKDF2-HMAC-SHA256 con sal única y 600,000 iteraciones, el mínimo que [recomienda OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html), y comparación en tiempo constante |
| Adivinar contraseñas | Bloqueo de 5 minutos tras 5 intentos fallidos, guardado para que reiniciar la app no lo evite |
| Descubrir qué usuarios existen | Mismo mensaje de error y mismo trabajo de cómputo exista o no el usuario |
| Robo de la sesión guardada | Sesión cifrada con AES-GCM en DataStore, con la llave en Android Keystore |
| Teléfono desatendido | La sesión caduca tras 5 minutos de inactividad |
| Capturas de pantalla | `FLAG_SECURE` en Login y Transacciones |
| Copias de seguridad | Respaldo desactivado para los datos de la app |
| Fuga por logs o red | Sin datos sensibles en logs y sin permiso de Internet |
| Ingeniería inversa | R8 activado en la versión release |

No usaremos `EncryptedSharedPreferences`: Google [marcó como obsoletas](https://developer.android.com/jetpack/androidx/releases/security) todas las APIs de esa librería y recomienda usar Android Keystore directamente.

**Límite:** los hashes y el JSON viajan en el APK, así que alguien con herramientas puede extraerlos. El servidor simulado demuestra el diseño, pero no sustituye la protección de un servidor real.

## Pruebas

Las reglas y los ViewModels se prueban en la JVM; el emulador se reserva para lo que necesita Android real.

### Unitarias

| Qué | Casos principales |
| --- | --- |
| Use cases | Login correcto, contraseña incorrecta, campos vacíos, bloqueo al quinto intento, sesión caducada, orden de la lista, carga de A que termina cuando B ya entró |
| Reducers y ViewModels | Secuencia de estados por cada intent, y efectos emitidos una sola vez |
| Hash de contraseñas | Verificación correcta e incorrecta, y sal distinta por usuario |
| JSON | 500 registros por usuario, ids únicos, dueño correcto en todos, montos y fechas válidos, archivo dañado, registro de otro usuario rechazado |
| Capas | El dominio no importa Android, datos ni presentación, y la presentación no importa datos |

Usaremos JUnit 4, Truth, Turbine y `coroutines-test`, con fakes en lugar de mocks. El reloj se inyecta para probar bloqueo y caducidad sin esperas.

### Instrumentadas

| Qué | Casos principales |
| --- | --- |
| Splash | Lleva a Login sin sesión y a la lista con sesión válida |
| Login | Muestra error, bloquea y navega al entrar |
| Transacciones | Llega hasta el registro 500 y sale de la sesión |
| Multiusuario | Entra A, sale, entra B y no aparece ningún dato de A |
| Keystore | Cifra y descifra la sesión en un dispositivo real o emulador |

Corren con Compose UI Test y Hilt.

## Stack

Versiones estables consultadas en Google Maven, Maven Central y Gradle el 21 de diciembre de 2026.

| Pieza | Versión |
| --- | --- |
| Android Gradle Plugin | 9.5.3 |
| Gradle | 9.9.4 |
| Compose BOM | 2026.12.00 |
| Navigation 3 | 1.2.2 |
| Hilt | 2.61 |
| KSP | 2.3.16 |
| Coroutines | 1.11.0 |
| Kotlinx Serialization | 1.13.0 |
| DataStore | 1.3.0 |
| Core SplashScreen | 1.2.0 |
| Turbine | 1.2.1 |

- **SDK:** `minSdk` 26, desde donde Android incluye PBKDF2 con SHA-256; `targetSdk` 37; y `compileSdk` 37.1, porque la versión actual de Compose lo exige.
- **Kotlin:** 2.4.21. Hilt 2.61 todavía no lee código compilado con Kotlin 2.5. La versión se fija con el plugin de Compose, como describe la [guía de Kotlin integrado](https://developer.android.com/build/migrate-to-built-in-kotlin).
- **Formato:** ktlint 1.8.0 con el plugin de Gradle 15.0.1. Las reglas viven en `.editorconfig`.

## Trabajo con IA

El repositorio incluye el contexto que necesita una IA para trabajar con las mismas reglas que una persona. Cada tipo de información vive en un solo lugar.

| Ubicación | Contenido | Cuándo lo lee la IA |
| --- | --- | --- |
| `CLAUDE.md` | Comandos, mapa de módulos, reglas de arquitectura y seguridad, índice de `docs/` | En cada sesión |
| `docs/` | Un archivo por flujo, más arquitectura, dominio y seguridad | Cuando trabaja en ese flujo |
| `.claude/skills/` | Skills oficiales de Android que aplican al proyecto | Cuando la tarea lo requiere |

### CLAUDE.md

Será corto: la [documentación de Claude Code](https://code.claude.com/docs/en/memory) recomienda menos de 200 líneas, porque un archivo largo se sigue peor. Los documentos se citan por su ruta y no se importan con `@`, ya que los importados se cargan completos en cada sesión.

Reglas que siempre estarán ahí:

- Ningún paquete `domain` importa nada de Android, y un feature no depende de otro.
- Ninguna función de presentación o dominio recibe un id de usuario para pedir transacciones.
- Nunca se registran contraseñas, tokens ni montos en logs.
- Un cambio en un flujo actualiza su documento y sus pruebas en el mismo pull request.
- Si un skill contradice el plan, gana el plan.

### Documentos por flujo

| Archivo | Qué describe |
| --- | --- |
| `docs/splash.md` | Revisión de sesión y destino inicial |
| `docs/login.md` | Validación, errores y bloqueo por intentos |
| `docs/transactions.md` | Carga, estados de la lista y verificación del dueño |
| `docs/session.md` | Cierre de sesión, caducidad y cambio de usuario |
| `docs/architecture.md` | Módulos, dependencias y convenciones MVI |
| `docs/security.md` | Aislamiento, servidor simulado y límites |
| docs/domain.md | Entidades, campos y reglas. Los demás documentos enlazan aquí |

Cada flujo usa la misma plantilla: objetivo, entradas y salidas, pasos, contrato MVI, errores, reglas de seguridad y pruebas que lo cubren. Los documentos explican el comportamiento y sus razones, y remiten al código en lugar de copiarlo.

### Skills de Android

De [android/skills](https://github.com/android/skills) se copian solo los que aplican, con su licencia Apache 2.0. El resto cubre temas ajenos al challenge, como cámara, TV o Wear.

| Skill | Uso en el proyecto |
| --- | --- |
| `testing-setup` | Preparar las pruebas unitarias y de interfaz |
| `navigation-3` | Rutas, historial y flujo con o sin sesión |
| `jetpack-compose-performance` | Desplazamiento fluido en la lista de 500 |
| `edge-to-edge` | Contenido correcto detrás de las barras del sistema |
| `r8-analyzer` | Revisar las reglas de R8 antes del release |

Copiarlos fija su versión y evita que cada persona instale el plugin por su cuenta.

### Responsabilidad

Todo cambio hecho con IA pasa por pull request, CI y revisión de Alejandro. El README explica cómo se usó la IA en el proyecto.

## Forma de trabajo

Cada fase es una rama y cada commit espera la aprobación de Alejandro antes de seguir con el siguiente.

1. Alejandro confirma la lista de commits de la fase.
2. Claude crea la rama desde `main` actualizado, hace un solo commit, comprueba que compile y pase las pruebas unitarias, y lo sube.
3. Claude avisa con el enlace al commit, qué revisar en la app y los comandos de Gradle para dar formato, validarlo, compilar y correr las pruebas que apliquen.
4. Alejandro lo baja, lo prueba en su equipo y responde “aprobado” o indica qué corregir.
5. Las correcciones van en un commit nuevo. El historial de una rama que Alejandro ya bajó solo se reescribe si él lo pide.
6. Con el último commit aprobado se abre el pull request. Alejandro lo integra sin squash, para conservar los commits.

## Fases

Son seis fases y 37 commits. Cada commit compila por sí solo e incluye las pruebas de lo que agrega. Antes de la fase 1, `main` necesita un commit inicial con README y `.gitignore`, porque el repositorio está vacío.

### Fase 1: base · `phase/1-foundation`

| # | Commit | Cómo se valida |
| --- | --- | --- |
| 1 | `build: create Android project with version catalog` | La app abre con una pantalla vacía en Compose |
| 2 | `build: add modules and convention plugins` | Gradle sincroniza y compilan los ocho módulos |
| 3 | `build: set up Hilt` | La app abre con Hilt activo |
| 4 | `feat(designsystem): add Material 3 theme and components` | Previews en claro y oscuro |
| 5 | `docs: add CLAUDE.md, architecture and security docs` | Lectura |
| 6 | `chore: add Android skills` | Los cinco skills aparecen en Claude Code |
| 7 | `ci: build, lint and run unit tests` | El workflow pasa en GitHub |

### Fase 2: dominio · `phase/2-domain`

| # | Commit | Cómo se valida |
| --- | --- | --- |
| 1 | `ci: run checks when main changes` | El workflow pasa en GitHub |
| 2 | `build: give each feature its own layers` | El proyecto compila y Gradle sincroniza |
| 3 | `feat(domain): add user, session and transaction models` | Pruebas de montos en centavos |
| 4 | `feat(domain): add repository contracts and typed errors` | Compila, y los contratos no importan Android |
| 5 | `feat(auth): add login use case with lockout` | Pruebas de login y bloqueo |
| 6 | `feat(domain): add session and logout use cases` | Pruebas de caducidad |
| 7 | `feat(transactions): add get transactions use case` | Pruebas de orden, sesión ausente y dueño de cada transacción |

### Fase 3: datos · `phase/3-data`

Los commits `data` van en `:core:data`, que comparten los dos features. Los de `auth` y `transactions` van en el paquete `data` de su feature.

| # | Commit | Cómo se valida |
| --- | --- | --- |
| 1 | `feat(data): add demo users and transactions JSON` | Pruebas de 500 por usuario, ids y dueños |
| 2 | `feat(data): add PBKDF2 password hasher` | Pruebas del hash |
| 3 | `feat(data): add BankApi and fake server` | Pruebas de token inválido y caducado |
| 4 | `feat(data): store encrypted session with Keystore` | Prueba instrumentada de cifrado |
| 5 | `feat(auth): add login and attempts repositories` | Pruebas de los repositorios de auth y de los imports entre capas |
| 6 | `feat(transactions): add transactions repository` | Pruebas del repositorio de transacciones |
| 7 | `test(transactions): prove isolation between users` | Pruebas de A y B, incluida la carga tardía |

### Fase 4: Splash y Login · `phase/4-auth`

| # | Commit | Cómo se valida |
| --- | --- | --- |
| 1 | `feat(mvi): add base MviViewModel` | Pruebas de estados y efectos |
| 2 | `feat(auth): add login contract and ViewModel` | Pruebas del reducer y el ViewModel |
| 3 | `feat(auth): add login screen` | Previews de cada estado |
| 4 | `feat(app): add splash screen` | Pruebas del destino inicial |
| 5 | `feat(app): add Navigation 3 flow` | Entrar con un usuario de prueba |
| 6 | `docs: describe splash and login flows` | Lectura |

### Fase 5: transacciones · `phase/5-transactions`

| # | Commit | Cómo se valida |
| --- | --- | --- |
| 1 | `feat(transactions): add contract and ViewModel` | Pruebas de cada estado |
| 2 | `feat(transactions): add list screen` | Desplazarse por los 500 registros |
| 3 | `feat(transactions): add logout` | Salir y comprobar que Atrás no regresa |
| 4 | `feat(app): expire idle sessions and block screenshots` | Esperar 5 minutos e intentar una captura |
| 5 | `docs: describe transactions and session flows` | Lectura |

### Fase 6: cierre · `phase/6-release`

| # | Commit | Cómo se valida |
| --- | --- | --- |
| 1 | `test: add instrumented tests for each screen` | Correrlas en un emulador |
| 2 | `test: add multi-user end-to-end test` | Entra A, sale, entra B |
| 3 | `ci: run instrumented tests on an emulator` | El workflow pasa en GitHub |
| 4 | `build: enable R8 and disable backups` | Instalar el release y repetir el flujo |
| 5 | `docs: complete README` | Lectura |

## Supuestos y pendientes

- **Supuesto:** cada usuario tiene sus propias 500 transacciones.
- **Supuesto:** las transacciones solo se consultan. La app no crea nuevas.
- **Supuesto:** no se exige una versión mínima de Android ni una librería específica.
- **Pendiente:** fecha de entrega, y si se entrega el repositorio, el APK o ambos.
