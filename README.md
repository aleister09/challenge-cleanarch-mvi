# Challenge: Clean Architecture + MVI

App nativa de Android con tres pantallas: Splash, Login multiusuario y una lista de 500 transacciones simuladas por usuario. Funciona sin conexión: los datos viven en archivos JSON dentro de la app.

Usa Kotlin, Jetpack Compose, Material 3, Navigation 3, Hilt, Clean Architecture y MVI.

| Splash | Login | Transacciones | Tema oscuro |
| --- | --- | --- | --- |
| <img src="docs/images/splash.png" width="200" alt="Splash con el logo de la app"> | <img src="docs/images/login.png" width="200" alt="Login con usuario y contraseña"> | <img src="docs/images/transactions.png" width="200" alt="Lista de transacciones de Ana, agrupada por mes"> | <img src="docs/images/transactions-dark.png" width="200" alt="La misma lista con el tema oscuro"> |

La app [bloquea las capturas](docs/security.md#riesgos-y-medidas), así que estas imágenes se generaron desde el código, sin un teléfono.

## Requisitos

- Android Studio con soporte para AGP 9.5
- JDK 17 o posterior
- Un dispositivo o emulador con Android 8.0 (API 26) o posterior

## Cómo ejecutarla

Abre el proyecto en Android Studio y ejecuta `app`, o instálala desde la terminal:

```
./gradlew installDebug
```

`./gradlew installRelease` instala la [versión release](docs/security.md#versión-release), con R8.

## Usuarios de prueba

| Usuario | Contraseña |
| --- | --- |
| `ana` | `Ana-Demo-2026` |
| `luis` | `Luis-Demo-2026` |

Cada uno tiene sus propias 500 transacciones. La app guarda solo el hash de las contraseñas. El detalle está en [docs/demo-data.md](docs/demo-data.md).

## Qué probar

1. Entra con `ana`, desplázate por la lista y toca "Salir".
2. Entra con `luis`: ve su nombre y sus propias transacciones, y nada de Ana.
3. Cierra la app y ábrela antes de 5 minutos: la sesión sigue abierta.
4. Déjala 5 minutos sin tocarla: la sesión se cierra y vuelve a Login.
5. Falla la contraseña 5 veces: ese usuario se bloquea 5 minutos, y el otro sí puede entrar.

## Arquitectura

Cada feature es un módulo de Gradle con sus capas de Clean Architecture como paquetes. Lo compartido vive en `:core`.

| Módulo | Qué contiene |
| --- | --- |
| `:app` | Splash, navegación y grafo de Hilt |
| `:feature:auth` | Login y bloqueo por intentos fallidos |
| `:feature:transactions` | Lista de transacciones y montos |
| `:core:domain` | Usuario y sesión, en Kotlin puro |
| `:core:data` | Sesión cifrada y servidor simulado |
| `:core:designsystem` | Tema y componentes de Material 3 |
| `:core:mvi` | Clase base de los ViewModels |
| `:core:testing` | Fakes y reglas para las pruebas |

- **Dependencias hacia el dominio.** `presentation` y `data` dependen de `domain`, y `domain` no depende de ninguna. Una prueba revisa los imports.
- **MVI en cada pantalla.** Entra un `Intent`, un reducer puro calcula el `State`, y un `Effect` navega una sola vez.

Los diagramas están en [docs/architecture.md](docs/architecture.md), y las razones de cada elección en [docs/decisions.md](docs/decisions.md).

## Seguridad

La regla principal es que **una transacción de un usuario nunca llega a otro**:

- La identidad sale de la sesión. Ninguna pantalla ni use case recibe un id de usuario para pedir transacciones.
- El servidor simulado entrega solo los registros del dueño del token.
- El dominio revisa el dueño de cada registro y descarta toda la respuesta si uno es ajeno.
- Al salir se borran la sesión, los datos en memoria y el historial de navegación.

Además, la sesión se guarda cifrada con Android Keystore y caduca tras 5 minutos sin actividad. La app no tiene permiso de Internet, no se respalda y no permite capturas de pantalla.

Los riesgos, las medidas y los límites de no tener un servidor real están en [docs/security.md](docs/security.md).

## Pruebas

```
./gradlew testDebugUnitTest :core:domain:test   # pruebas unitarias
./gradlew connectedDebugAndroidTest             # pruebas instrumentadas, con un dispositivo o emulador
```

| Tipo | Qué cubre |
| --- | --- |
| Unitarias | Use cases, repositorios, reducers, ViewModels y los límites entre capas. Usan fakes, no mocks |
| Aislamiento | `UserIsolationTest` une las piezas reales, desde el use case hasta los JSON, con dos usuarios |
| Pantallas | Splash, Login y la lista en cada estado, hasta la última de 500 transacciones |
| Cifrado | `KeystoreSessionTest` usa el Android Keystore del dispositivo |
| Recorrido completo | `MultiUserTest` entra con Ana, sale, entra con Luis y revisa las 500 filas de la lista |

Cada pull request pasa por GitHub Actions: formato con ktlint, pruebas unitarias, lint y build. Las instrumentadas se corren aparte, en un dispositivo.

## Documentos

| Documento | Contenido |
| --- | --- |
| [architecture.md](docs/architecture.md) | Módulos, capas y MVI |
| [decisions.md](docs/decisions.md) | Decisiones técnicas, sus razones y lo que se descartó |
| [domain.md](docs/domain.md) | Entidades, sus campos y sus reglas |
| [splash.md](docs/splash.md) | Primera pantalla y destino inicial |
| [login.md](docs/login.md) | Login, bloqueo y errores |
| [transactions.md](docs/transactions.md) | Carga de la lista, montos y errores |
| [session.md](docs/session.md) | Caducidad, actividad y cierre de sesión |
| [security.md](docs/security.md) | Aislamiento, servidor simulado, riesgos y límites |
| [demo-data.md](docs/demo-data.md) | Usuarios y transacciones de prueba |
| [implementation-plan.md](docs/implementation-plan.md) | El plan con el que se construyó la app |
| [ai-usage.md](docs/ai-usage.md) | Uso de IA: prompts y consumo de tokens |

[CLAUDE.md](CLAUDE.md) resume las reglas del proyecto para trabajar con asistentes de IA.
