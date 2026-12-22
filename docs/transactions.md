# Transacciones

`GetTransactionsUseCase`, en `:feature:transactions`, entrega las [transacciones](domain.md#transaction) de quien tiene la [sesión](domain.md#session) abierta. La pantalla se agrega en las siguientes fases.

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

| `TransactionsError` | Cuándo ocurre |
| --- | --- |
| `NoSession` | No hay sesión, caducó, cambió mientras cargaba o el servidor rechazó su token |
| `OwnerMismatch` | La respuesta trae una transacción de otra persona |
| `Unavailable` | No se pudieron leer, por ejemplo por un archivo dañado |

## Pruebas

`GetTransactionsUseCaseTest` cubre cada regla. El fake entrega a propósito datos incorrectos, para comprobar que el dominio los rechaza. `BankTransactionsRepositoryTest` revisa la conversión y los errores del servidor.

`UserIsolationTest` une todas las piezas reales para demostrar el [aislamiento entre usuarios](security.md#aislamiento-entre-usuarios).
