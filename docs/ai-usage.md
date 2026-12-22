# Uso de IA

Construí este proyecto con Claude Code. Este documento reúne un prompt por etapa y los tokens que se consumieron.

## Cómo trabajé

1. Pedí un plan de implementación y lo ajusté hasta aprobarlo.
2. Dividí el trabajo en seis fases. Cada fase tuvo su propia conversación, su rama y su pull request.
3. La IA proponía los commits de la fase y creaba uno a la vez.
4. Yo validaba cada commit en mi equipo con Gradle y, cuando hacía falta, en un dispositivo. El siguiente commit empezaba solo con mi aprobación.

Los commits indican a Claude como coautor. Las reglas que sigue la IA están en [CLAUDE.md](../CLAUDE.md), y los documentos de esta carpeta le sirven de referencia.

## Sobre los prompts

Trabajé con mensajes cortos en una conversación por fase. Los prompts de este documento son una versión consolidada: los escribí al final, con ayuda de la IA. Cada uno reúne en una sola instrucción lo que pedí en esos mensajes y las decisiones que la IA propuso y yo aprobé.

## Consumo de tokens

| Etapa | Entrada | Escritura de caché | Lectura de caché | Salida |
| --- | ---: | ---: | ---: | ---: |
| Plan y PR 1 | 163,732 | 420,302 | 21,748,873 | 144,993 |
| PR 2 | 173 | 333,641 | 16,207,720 | 109,436 |
| PR 3 | 107 | 264,499 | 10,670,686 | 94,210 |
| PR 4 | 123 | 295,020 | 13,647,268 | 77,331 |
| PR 5 | 83 | 228,584 | 8,351,275 | 53,961 |
| PR 6 | 64 | 283,574 | 7,624,439 | 38,025 |
| PR 7 | 42,166 | 484,210 | 10,302,675 | 60,750 |
| Coordinación | 742 | 270,610 | 42,360,836 | 46,735 |
| **Total** | **207,190** | **2,580,440** | **130,913,772** | **625,441** |

- **Fuente:** el contador de uso que Claude Code guarda en cada conversación. No son estimaciones.
- **Modelo:** Claude Opus 5.6.
- **El plan y el PR 1 comparten fila** porque se hicieron en la misma conversación.
- **El PR 6 agrega este documento, el plan y las decisiones.** Su cifra llega hasta el 22 de diciembre de 2026, antes de los últimos ajustes, porque un documento no puede contar los tokens de su propia edición final.
- **La coordinación** es la conversación que repartió el trabajo entre las fases y resumió sus avances.
- **La lectura de caché es la cifra más alta** porque en cada paso el modelo vuelve a leer la conversación anterior. Es el mismo texto contado muchas veces, no texto nuevo.

## Plan de implementación

El resultado está en [implementation-plan.md](implementation-plan.md).

```text
Crea el plan de implementación de una app nativa de Android para un challenge técnico. Todavía no escribas código.

Alcance
- Tres pantallas: Splash, Login y lista de transacciones.
- Varios usuarios pueden entrar y salir en el mismo teléfono.
- Cada usuario ve 500 transacciones simuladas, leídas de un JSON dentro de la app.
- No hay servidor ni conexión a Internet.

Requisito principal
- Una transacción del usuario A nunca debe llegarle al usuario B. Explica qué lo garantiza en cada capa y con qué prueba se demuestra.

Tecnología
- Kotlin, Jetpack Compose, Material 3, Navigation 3 y Hilt.
- Clean Architecture con use cases y MVI.
- Un módulo aparte para el design system.

Seguridad
- Simula el servidor detrás de una interfaz, con autorización por token.
- Guarda las contraseñas con hash y la sesión cifrada con Android Keystore.
- Explica los límites de no tener un servidor real y qué se agregaría en producción.

Trabajo con IA
- Un CLAUDE.md corto en la raíz, con comandos, módulos y reglas.
- Los skills oficiales de https://github.com/android/skills que apliquen.
- Una carpeta docs/ con un documento por flujo.

Entrega
- Divide el trabajo en fases, con una rama y un pull request por fase.
- Lista los commits de cada fase y cómo se valida cada uno.
- Crea un commit a la vez y espera mi aprobación antes del siguiente.
- Incluye pruebas unitarias e instrumentadas.
- Si una duda cambia el diseño, pregúntame antes de decidir.
```

## PR 1: base del proyecto

[Fase 1: base del proyecto Android](https://github.com/aleister09/challenge-cleanarch-mvi/pull/1)

```text
Implementa la fase 1 del plan, la base del proyecto, en la rama phase/1-foundation. Crea un commit a la vez y espera mi aprobación.

1. Proyecto Android con catálogo de versiones y ktlint.
2. Los módulos del plan, con la configuración compartida en convention plugins dentro de build-logic/.
3. Hilt. Si una versión de Kotlin no es compatible, usa la más reciente que sí lo sea y anota la razón.
4. Design system con Material 3: tema claro y oscuro, botones, campos de texto y estados de carga, vacío y error. Usa una paleta propia y prueba el contraste de los colores.
5. CLAUDE.md, docs/architecture.md y docs/security.md.
6. Los cinco skills de Android que aplican, copiados sin cambios y con su licencia.
7. CI con formato, pruebas, lint y build. Debe correr en cada pull request, no en cada push.
8. Plantilla de pull request con lista de revisión.

Reglas
- Código, commits y CLAUDE.md en inglés. Documentos, pull requests y textos de la app en español.
- No menciones empresas ni marcas reales en nada que se suba al repositorio.
- Con cada commit, pásame los comandos de Gradle para dar formato, validarlo, compilar y correr las pruebas.
- Dime qué debo ver en la app y qué no pudiste comprobar.
```

## PR 2: dominio

[Fase 2: dominio de la app](https://github.com/aleister09/challenge-cleanarch-mvi/pull/2)

```text
Implementa la fase 2, el dominio, en la rama phase/2-domain. Crea un commit a la vez y espera mi aprobación.

Estructura
- Cada feature es un solo módulo de Gradle, con domain, data y presentation como paquetes.
- En :core queda solo lo que usan varios features, como la sesión.
- El dominio es Kotlin puro, sin Android. Un feature no puede depender de otro.

Entidades, todas inmutables
- User, en :core:domain: id (UserId) y name (String), el nombre que se muestra. No incluye la contraseña ni su hash.
- Session, en :core:domain: user (User) y expiresAt (Instant), el momento en que caduca. Solo hay una abierta a la vez. No incluye el token, que se queda en la capa de datos.
- Transaction, en :feature:transactions: id (TransactionId), ownerId (UserId), description (String), amount (Money), type (TransactionType) y date (Instant).
  - ownerId es el dueño, y permite comprobar que la transacción no le llegue a otro usuario.
  - amount siempre es mayor que cero. Crear una transacción con cero o un monto negativo es un error de programación.
  - type es INCOME si entra dinero y EXPENSE si sale. La dirección nunca se expresa con el signo del monto.
  - date no lleva zona horaria. La pantalla la convierte a la hora local.
- LoginAttempts, en :feature:auth: failures (Int), los fallos seguidos, y lockedUntil (Instant?), que es null si el usuario puede entrar.
- UserId, TransactionId y Money son value class, para que el compilador no permita confundirlos y casi nunca se cree un objeto extra.
- Money guarda centavos en un Long, nunca Double ni Float. La moneda es siempre el peso mexicano, y el dominio no le da formato.
- El toString() de Money y de Transaction oculta su contenido, para que no llegue a un log.

Commits
1. CI también al integrar a main, para reutilizar las dependencias descargadas.
2. Estructura de los features.
3. Las entidades de usuario, sesión y transacción, con pruebas de los montos en centavos.
4. LoginAttempts, contratos de los repositorios y errores tipados, sin excepciones para los errores esperados.
5. Login: 5 fallos seguidos bloquean al usuario 5 minutos. No reveles qué usuarios existen, y cuenta el intento antes de revisar la contraseña.
6. Sesión y logout: la sesión caduca tras 5 minutos sin actividad.
7. Consulta de transacciones: toma el usuario de la sesión, nunca de un parámetro. Descarta toda la respuesta si un registro es de otro usuario o si la sesión cambia durante la carga. Ordena de la más reciente a la más antigua.

Documentos
- docs/domain.md describe las entidades y sus campos. Los demás documentos enlazan ahí en vez de repetirlos.
- docs/architecture.md explica cómo se manejan y se muestran los montos.
- Agrega docs/login.md, docs/session.md y docs/transactions.md junto con su código.

Pruebas
- Prueba cada regla con fakes, no con mocks. Usa un reloj inyectado para adelantar el tiempo.
```

## PR 3: capa de datos

[Fase 3: capa de datos](https://github.com/aleister09/challenge-cleanarch-mvi/pull/3)

```text
Implementa la fase 3, la capa de datos, en la rama phase/3-data. Crea un commit a la vez y espera mi aprobación.

1. Dos usuarios de prueba con 500 transacciones cada uno, en archivos separados. Genéralas con un script de semilla fija. Prueba la cantidad, los ids y los dueños.
2. Hash de contraseñas con PBKDF2-HMAC-SHA256, sal única, 600,000 iteraciones y comparación en tiempo constante. Documenta por qué PBKDF2 y no Argon2id, bcrypt o scrypt.
3. BankApi y un servidor simulado. El login entrega un token aleatorio que dura 30 minutos, y el token decide qué datos se leen. Rechaza los tokens inválidos, caducados o cerrados.
4. Sesión y token cifrados con AES-256-GCM y una llave de Android Keystore. Salir borra el archivo y la llave. No uses EncryptedSharedPreferences. Agrega una prueba instrumentada, que yo correré en mi dispositivo.
5. Repositorios de login y de intentos fallidos. El bloqueo debe conservarse al reiniciar la app. Agrega una prueba que revise los imports entre las capas de cada feature.
6. Repositorio de transacciones, sin copias en memoria. Si el servidor rechaza el token, cierra la sesión.
7. Pruebas de aislamiento con las piezas reales, desde el use case hasta los JSON: dos usuarios seguidos, salir a media carga y una respuesta con datos ajenos.

Para comprobar que las pruebas de aislamiento sirven, quita cada protección y confirma que alguna falla.
No registres contraseñas, tokens, montos ni transacciones en logs.
```

## PR 4: Splash y Login

[Fase 4: Splash y Login](https://github.com/aleister09/challenge-cleanarch-mvi/pull/4)

```text
Implementa la fase 4, Splash, Login y navegación, en la rama phase/4-auth. Crea un commit a la vez y espera mi aprobación.

1. Clase base de los ViewModels para MVI. El estado cambia solo con funciones puras, y cada efecto se entrega una vez.
2. Contrato, reducer y ViewModel del login. La contraseña nunca forma parte del estado, y un doble toque no cuenta como dos intentos.
3. Pantalla de Login con el design system, textos en español y previews de cada estado en claro y oscuro. Durante un bloqueo, muestra a qué hora se puede volver a entrar.
4. Splash en :app, no en :feature:auth, porque lee la sesión y elige entre Login y la lista. Únelo con el splash de Android y no agregues una espera artificial.
5. Navegación con Navigation 3. El historial tiene siempre una sola pantalla: al salir o caducar la sesión queda solo Login, y Atrás nunca regresa a los datos de otra persona.
6. docs/splash.md, y los cambios que correspondan en docs/login.md y docs/session.md.

Actualiza el plan, CLAUDE.md y docs/architecture.md para que coincidan con la ubicación del Splash.
Dime qué pasos debo probar en mi dispositivo, porque tú no tienes emulador.
```

## PR 5: transacciones

[Fase 5: transacciones](https://github.com/aleister09/challenge-cleanarch-mvi/pull/5)

```text
Implementa la fase 5, la lista de transacciones, en la rama phase/5-transactions. Crea un commit a la vez y espera mi aprobación.

1. Contrato, reducer y ViewModel de la lista, con estados de carga, contenido, vacío y error, y opción de reintentar. Si llega una sola transacción de otro usuario, muestra un error y nada de la lista.
2. Pantalla con las 500 transacciones, agrupadas por mes. Montos en pesos mexicanos con formato es-MX, y signo además de color para distinguir ingresos de gastos. Al girar el teléfono se conserva la posición.
3. Botón para salir. Borra el nombre y la lista al instante, y cancela una carga pendiente.
4. Cierre tras 5 minutos sin actividad. Cualquier toque o tecla reinicia el tiempo, y al volver a la app se revisa la hora. Bloquea las capturas de pantalla con FLAG_SECURE en toda la app.
5. Documentos de transacciones y sesión, con los límites que hayas encontrado.

Borra la pantalla temporal de la fase anterior.
Separa lo que cubre una prueba automática de lo que solo puedo confirmar en mi dispositivo.
```

## PR 7: cierre

[Fase 6: pruebas instrumentadas, R8 y README](https://github.com/aleister09/challenge-cleanarch-mvi/pull/7)

```text
Implementa la fase 6, el cierre, en la rama phase/6-release. Crea un commit a la vez y espera mi aprobación.

1. Pruebas instrumentadas de Splash, Login y transacciones, con cada estado. Comprueba que la contraseña empieza oculta y que no se restaura.
2. Prueba completa con dos usuarios en la app real: entra Ana, sale y entra Luis. Revisa por id que las 500 filas sean de Luis y ninguna de Ana. Comprueba también que el bloqueo de una persona no afecta a la otra.
3. R8 activado en la versión release, firmada con la llave de debug solo para poder instalarla. Respaldos desactivados en la nube y al cambiar de teléfono, también desde Android 12.
4. README con imágenes de las pantallas, cómo ejecutar la app, qué probar y un resumen de arquitectura, seguridad y pruebas.

Las pruebas instrumentadas las corro yo en mi dispositivo. No agregues un emulador al CI.
```
