# Challenge: Clean Architecture + MVI

App nativa de Android con tres pantallas: Splash, Login multiusuario y una lista de 500 transacciones simuladas.

Usa Kotlin, Jetpack Compose, Material 3, Clean Architecture y MVI. Funciona sin conexión: los datos viven en archivos JSON dentro de la app.

## Requisitos

- Android Studio con soporte para AGP 9.5
- JDK 17 o posterior
- Un dispositivo o emulador con Android 8.0 (API 26) o posterior

## Usuarios de prueba

| Usuario | Contraseña |
| --- | --- |
| `ana` | `Ana-Demo-2026` |
| `luis` | `Luis-Demo-2026` |

Cada uno tiene sus propias 500 transacciones. La app guarda solo el hash de las contraseñas. El detalle está en [docs/demo-data.md](docs/demo-data.md).
