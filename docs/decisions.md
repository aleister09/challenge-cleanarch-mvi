# Decisiones técnicas

Cada tabla dice qué se eligió, por qué y qué se descartó o se aceptó a cambio. El detalle de cada tema está en el documento enlazado.

## Alcance

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| 500 transacciones propias por usuario | Permite demostrar que los datos de una persona nunca le llegan a otra | Se descartó una sola lista compartida: lo multiusuario se limitaría a entrar y salir |
| Servidor simulado detrás de `BankApi` | Muestra cómo se autoriza cada petición aunque no haya red. Para usar uno real se cambia una clase | Los datos viajan en el APK y se pueden extraer |
| Datos generados con un script de semilla fija | El resultado siempre es el mismo y se puede revisar | Los cambios se hacen en el script, no en los JSON |
| Android 8.0 (API 26) como mínimo | Incluye PBKDF2 con SHA-256 y `java.time` sin librerías extra | No funciona en versiones anteriores |

El detalle está en [demo-data.md](demo-data.md) y [security.md](security.md#servidor-simulado).

## Arquitectura

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| Clean Architecture por feature | Todo lo de un feature está junto y se puede cambiar sin tocar a los demás | Se descartó un dominio único para toda la app |
| Las capas son paquetes, no módulos | Con tres pantallas, tres módulos por feature agregan más configuración que valor | El compilador no vigila las capas. Lo hace `LayersTest` |
| Un feature no depende de otro | Evita que login y transacciones queden amarrados | Lo compartido, como la sesión, va en `:core` |
| Splash en `:app` | Conoce los dos destinos: Login y la lista | Se descartó `:feature:auth`, que tendría que saber que existe la lista |
| Dominio en Kotlin puro | Las reglas se prueban sin emulador | La capa de datos convierte los JSON en entidades |
| MVI con un reducer puro | El estado cambia en un solo lugar y cada transición se prueba como una función | Más tipos por pantalla que con MVVM simple |
| Errores como tipos sellados | El compilador obliga a la pantalla a tratar cada caso | Las excepciones quedan solo para errores de programación |

El detalle está en [architecture.md](architecture.md).

## Librerías

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| Compose con Material 3 | La interfaz es una función del estado, que encaja con MVI | Se descartaron las vistas en XML |
| Módulo propio para el design system | Colores, espaciados y componentes se definen una vez | Las pantallas no usan valores fijos |
| Navigation 3 | La app controla el historial como una lista y puede dejar solo Login al salir | El historial vive en memoria: girar el teléfono lo conserva, pero si Android cierra la app en segundo plano, se empieza por el splash |
| Hilt | Revisa las dependencias al compilar y se integra con los ViewModels | Se descartó armarlas a mano. Obliga a esperar su soporte para versiones nuevas de Kotlin |
| Kotlin 2.4 | Hilt 2.61 no lee los metadatos de Kotlin 2.5 | Se actualiza cuando Hilt lo soporte |
| Sin Room ni Paging | Son 500 registros locales de solo lectura y caben en memoria | El repositorio es una interfaz, así que se pueden agregar después |

## Datos y montos

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| Montos como enteros en centavos | `Double` no puede representar todos los centavos | El formato se aplica solo al dibujar |
| Monto siempre positivo, con un tipo de movimiento | La dirección no depende de un signo que se pueda perder | La pantalla agrega el signo |
| Una sola moneda, con formato `es-MX` | El monto se lee igual en cualquier teléfono | Manejar varias requiere un campo más en `Money` |
| `value class` para ids y montos | El compilador no permite confundirlos y casi nunca crean un objeto extra | Solo sirven para un valor |
| El repositorio no guarda copias | Nada de una persona queda en memoria para la siguiente | Cada consulta vuelve a leer el archivo |

El detalle está en [domain.md](domain.md) y [architecture.md](architecture.md#montos-y-moneda).

## Seguridad

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| La identidad sale de la sesión | Ninguna pantalla puede pedir los datos de otra persona | Ninguno: no existe ese parámetro |
| Una transacción ajena descarta toda la respuesta | Mostrar el resto escondería una falla grave | La persona ve un error en lugar de una lista parcial |
| PBKDF2 con 600,000 iteraciones | Android lo incluye y OWASP lo acepta | Argon2id resiste mejor, pero requiere una librería externa |
| Bloqueo de 5 minutos tras 5 fallos | Frena a quien intenta adivinar contraseñas | Se guarda en el teléfono: borrar los datos de la app lo quita |
| El mismo error, exista o no el usuario | No revela qué usuarios existen | El mensaje es menos específico |
| Sesión cifrada con Android Keystore | La llave no se puede leer ni copiar | Se descartó `EncryptedSharedPreferences`, que está obsoleta |
| La sesión caduca tras 5 minutos sin actividad | Protege un teléfono desatendido | Hay que volver a entrar |
| El token dura 30 minutos como máximo | Limita el uso de un token robado | Una lista ya cargada sigue a la vista si hay actividad |
| La contraseña no está en el estado de la pantalla | Nunca se escribe en lo que guarda Android | Girar el teléfono la borra |
| `FLAG_SECURE` en toda la app | Bloquea capturas, grabaciones y la vista de apps recientes | Tampoco se puede grabar una demostración |
| Sin respaldos, en la nube ni al cambiar de teléfono | Los datos de la app no salen del teléfono. Desde Android 12, `allowBackup="false"` no siempre basta, así que también se excluyen todas las carpetas | Al cambiar de teléfono hay que volver a entrar |
| R8 en la versión release | Dificulta leer el código y quita lo que no se usa | No impide la ingeniería inversa ni cifra los JSON |
| APK release firmado con la llave de debug | Se puede instalar sin guardar una llave privada en el repositorio | Una app publicada necesita su propia llave |
| Sin permiso de Internet | La app no puede enviar datos | Un servidor real lo necesitaría |

El detalle, los límites y lo que se agregaría en producción están en [security.md](security.md), [login.md](login.md) y [session.md](session.md).

## Pruebas y calidad

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| Fakes en lugar de mocks | Prueban comportamiento y no llamadas, y se comparten entre módulos | Hay que escribirlos |
| Reloj inyectado | El bloqueo y la caducidad se prueban sin esperar 5 minutos | Todo el código que usa la hora lo recibe |
| `UserIsolationTest` con las piezas reales | Demuestra el aislamiento desde el use case hasta los JSON | El cifrado es falso, porque Keystore solo existe en un dispositivo |
| Las pruebas de cada pantalla reciben un estado | Cubren casos difíciles de provocar, como un error, sin preparar datos | No prueban la app completa. Eso lo hace `MultiUserTest`, con el grafo real de Hilt |
| Pruebas instrumentadas en un dispositivo, no en el CI | El CI se mantiene rápido y simple | Hay que correrlas a mano antes de integrar |
| CI en cada pull request, no en cada push | Cada commit ya se valida en local | Un error puede verse hasta abrir el pull request |
| ktlint | Un solo formato, revisado por el CI | Ninguno relevante |

## Trabajo con IA

| Decisión | Por qué | A cambio |
| --- | --- | --- |
| `CLAUDE.md` corto y un documento por flujo | La IA lee solo lo que necesita para cada cambio | Hay que actualizar los documentos junto con el código |
| Skills oficiales de Android copiados en el repositorio | Todos trabajan con la misma versión | Se actualizan a mano |
| Un commit a la vez, validado antes del siguiente | Cada cambio se revisa cuando todavía es pequeño | El avance es más lento |
