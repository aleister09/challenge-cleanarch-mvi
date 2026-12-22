# Transacciones

`GetTransactionsUseCase`, en `:feature:transactions`, entrega las [transacciones](domain.md#transaction) de quien tiene la [sesión](domain.md#session) abierta. El repositorio y la pantalla se agregan en las siguientes fases.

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

## Errores

| `TransactionsError` | Cuándo ocurre |
| --- | --- |
| `NoSession` | No hay sesión, caducó o cambió mientras cargaba |
| `OwnerMismatch` | La respuesta trae una transacción de otra persona |
| `Unavailable` | No se pudieron leer, por ejemplo por un archivo dañado |

## Pruebas

`GetTransactionsUseCaseTest` cubre cada regla. El fake entrega a propósito datos incorrectos, para comprobar que el dominio los rechaza.
