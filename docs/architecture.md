# Arquitectura

La app usa Clean Architecture con módulos de Gradle. El dominio no conoce a nadie, y las pantallas no conocen la capa de datos.

## Dependencias

```mermaid
flowchart TD
    app[":app"] --> auth[":feature:auth"]
    app --> transactions[":feature:transactions"]
    app -. "solo para DI" .-> data[":core:data"]
    auth --> domain[":core:domain"]
    transactions --> domain
    data --> domain
    auth --> designsystem[":core:designsystem"]
    transactions --> designsystem
    auth --> mvi[":core:mvi"]
    transactions --> mvi
```

`:app` también usa `:core:designsystem` y `:core:domain`. `:core:testing` depende de `:core:domain` y solo se usa en pruebas.

Gradle hace cumplir estas reglas:

- `:core:domain` es un módulo de Kotlin puro. Una clase de Android ahí no compila.
- El plugin `challenge.android.feature` no incluye `:core:data`. Una pantalla que intente usar la capa de datos no compila.

## Capas

| Capa | Módulos | Responsabilidad |
| --- | --- | --- |
| Presentación | `:feature:*`, `:core:mvi`, `:core:designsystem` | Dibujar el estado y enviar intenciones |
| Dominio | `:core:domain` | Reglas de negocio, modelos y contratos de los repositorios |
| Datos | `:core:data` | Implementar los contratos con JSON, DataStore y Keystore |

El dominio define las interfaces de los repositorios y `:core:data` las implementa. Hilt une ambas partes desde `:app`.

## MVI

```mermaid
flowchart LR
    ui["Pantalla"] -- Intent --> vm["ViewModel"]
    vm -- llama --> usecase["Use case"]
    usecase -- resultado --> reducer["Reducer"]
    reducer -- State --> ui
    vm -- Effect --> ui
```

- **Intent:** lo que hace la persona, por ejemplo enviar el login.
- **State:** todo lo que la pantalla necesita para dibujarse. Es inmutable y se expone como `StateFlow`.
- **Reducer:** función pura que recibe el estado actual y un resultado, y devuelve el estado nuevo.
- **Effect:** algo que ocurre una sola vez, como navegar.

El texto de los campos es la excepción. Compose lo guarda en `TextFieldState` y viaja al ViewModel solo al enviar. Así la contraseña nunca forma parte del `State`.

## Dónde va cada cosa

| Quiero agregar | Va en |
| --- | --- |
| Una regla de negocio | Un use case en `:core:domain` |
| Una fuente de datos | `:core:data`, detrás de una interfaz del dominio |
| Un componente que usan varias pantallas | `:core:designsystem` |
| Un componente de una sola pantalla | Su módulo `:feature` |
| Un fake para pruebas | `:core:testing` |
| Configuración de Gradle compartida | Un plugin en `build-logic/` |

Un módulo de pantallas nuevo solo necesita aplicar `challenge.android.feature` y definir su `namespace`.

## Decisiones

- **Sin Room ni Paging.** Son 500 registros locales de solo lectura por usuario y caben en memoria. El repositorio es una interfaz, así que se pueden agregar sin tocar el dominio ni las pantallas.
- **Fakes en lugar de mocks.** Prueban comportamiento y no llamadas, y se comparten entre módulos.
- **Navigation 3.** El historial es una lista que controla la app, lo que permite vaciarlo al cerrar sesión.
- **Kotlin 2.4.** Hilt 2.61 no lee metadata de Kotlin 2.5.
