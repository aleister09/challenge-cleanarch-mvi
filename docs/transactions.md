# Transacciones

`GetTransactionsUseCase`, en `:feature:transactions`, entrega las [transacciones](domain.md#transaction) de quien tiene la [sesión](domain.md#session) abierta. `TransactionsScreen` las muestra en una lista.

## Flujo

```mermaid
flowchart TD
    start["Pedir transacciones"] --> active{"¿Hay sesión activa?"}
    active -- No --> noSession["NoSession"]
    active -- Sí --> load["Cargar del repositorio"]
    load --> same{"¿Sigue la misma persona?"}
    same -- No --> noSession
    same -- Sí --> ok{"¿Se pudo cargar?"}
    ok -- No --> error["Error del repositorio"]
    ok -- Sí --> owner{"¿Todas son suyas?"}
    owner -- No --> mismatch["OwnerMismatch"]
    owner -- Sí --> sort["Ordenar y entregar"]
```

## Reglas

- **Nadie elige de quién son.** El use case no recibe un id de usuario; lo toma de la sesión.
- **La sesión se revisa dos veces.** Antes de cargar y al terminar. Si A salió o entró B mientras cargaba, el resultado se descarta.
- **Una sola transacción ajena descarta toda la respuesta.** Mostrar el resto escondería una falla grave.
- **Orden:** de la más reciente a la más antigua. Si dos tienen la misma fecha, decide el id, para que el orden sea siempre igual.

## Datos

`BankTransactionsRepository` toma el token de la [sesión guardada](session.md#cómo-se-guarda), pide las transacciones al [servidor simulado](security.md#servidor-simulado) y las convierte en entidades del dominio.

- **No guarda copias.** Cada consulta va al servidor, así que nada de A queda en memoria del repositorio para B.
- **Si el servidor rechaza el token, la sesión se cierra.** La app no sigue mostrando una sesión que ya no sirve. Si mientras tanto entró otra persona, su sesión no se toca.
- **Un registro ilegible descarta la lista.** Una fecha inválida o un monto que no es positivo da `Unavailable`, porque una lista con huecos engaña.

## Errores

| `TransactionsError` | Cuándo ocurre | Qué ve la persona |
| --- | --- | --- |
| `NoSession` | No hay sesión, caducó, cambió mientras cargaba o el servidor rechazó su token | Login |
| `OwnerMismatch` | La respuesta trae una transacción de otra persona | Que se descartaron datos que no son de su cuenta, y "Reintentar" |
| `Unavailable` | No se pudieron leer, por ejemplo por un archivo dañado | Que lo intente más tarde, y "Reintentar" |

## Pantalla

| Tipo | Valor | Significado |
| --- | --- | --- |
| `TransactionsIntent` | `Retry` | La persona pidió cargar otra vez después de un error |
| `TransactionsIntent` | `Logout` | La persona tocó "Salir" |
| `TransactionsState` | `userName` | A quién se saluda. Está vacío hasta leer la sesión |
| `TransactionsState` | `content` | `Loading`, `Empty`, `Loaded` o `Failed`. Solo uno a la vez |
| `TransactionsEffect` | `NavigateToLogin` | La lista no se pudo cargar porque ya no hay sesión |

- **Carga al abrirse.** Girar el teléfono conserva la lista y la posición, sin pedirla otra vez.
- **Mientras carga, se ignora otro intento.** Un doble toque en "Reintentar" no pide la lista dos veces.
- **Sin sesión no hay mensaje de error.** Reintentar no serviría, así que se abre Login.
- **Salir borra todo al instante.** El nombre y la lista desaparecen antes de cambiar de pantalla, y una carga pendiente se cancela. El resto está en [session.md](session.md#navegación).
- **Agrupada por mes.** El mes se queda fijo arriba mientras sus transacciones se desplazan.
- **Solo se dibuja lo visible.** `LazyColumn` crea las filas conforme aparecen, así que 500 no pesan más que 20.

### Montos y fechas

`TransactionFormatter` los convierte en texto:

- **Los montos siguen las reglas de [architecture.md](architecture.md#montos-y-moneda).** El signo acompaña al color, y los lectores de pantalla dicen "Ingreso de" o "Gasto de".
- **Las fechas usan la zona horaria y el formato de 12 o 24 horas del teléfono.** El mes también: una transacción del día 1 en UTC puede ser del mes anterior en México.
- **Los nombres de los meses van siempre en español,** como el resto de la app.

## Pruebas

`GetTransactionsUseCaseTest` cubre cada regla. El fake entrega a propósito datos incorrectos, para comprobar que el dominio los rechaza. `BankTransactionsRepositoryTest` revisa la conversión y los errores del servidor.

`TransactionsReducerTest` y `TransactionsViewModelTest` cubren los estados, el reintento, la salida y las cargas que llegan tarde. `TransactionFormatterTest` cubre montos, signos, zona horaria y formato de hora.

`TransactionsScreenTest` dibuja la pantalla en un emulador o teléfono. Comprueba qué se ve en cada estado, se desplaza hasta la última de 500 transacciones y revisa lo que dicen los lectores de pantalla.

`UserIsolationTest` une todas las piezas reales para demostrar el [aislamiento entre usuarios](security.md#aislamiento-entre-usuarios).
