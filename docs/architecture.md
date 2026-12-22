# Arquitectura

La app se divide por feature. Cada feature es un módulo de Gradle con sus propias capas de Clean Architecture, y lo que comparten vive en `:core`.

## Módulos

| Módulo | Qué contiene |
| --- | --- |
| `:app` | `MainActivity`, Splash, navegación, aviso de actividad y grafo de Hilt |
| `:feature:auth` | Login y bloqueo por intentos fallidos |
| `:feature:transactions` | Lista de transacciones y montos |
| `:core:domain` | Usuario, sesión con sus use cases y `Outcome` |
| `:core:data` | Sesión cifrada y servidor simulado |
| `:core:designsystem` | Tema y componentes de Material 3 |
| `:core:mvi` | Clase base de los ViewModels |
| `:core:testing` | Fakes y reglas compartidas, solo para pruebas |

La sesión está en `:core` porque no es solo de `auth`: la lista de transacciones la necesita para saber quién entró y para salir, y la navegación la observa para volver a Login.

## Capas de un feature

Las capas son paquetes dentro del módulo:

```
:feature:auth
└── com.aleister09.challenge.feature.auth
    ├── domain         modelos, contratos, errores y use cases
    ├── data           repositorios que implementan los contratos
    └── presentation   pantallas y ViewModels
```

| Capa | Responsabilidad | Puede usar |
| --- | --- | --- |
| `presentation` | Dibujar el estado y enviar intenciones | `domain`, `:core:domain`, `:core:mvi`, `:core:designsystem` |
| `domain` | Reglas de negocio, modelos y contratos | `:core:domain` |
| `data` | Implementar los contratos | `domain`, `:core:domain`, `:core:data` |

## Dependencias

```mermaid
flowchart TD
    app[":app"] --> feature
    subgraph feature [":feature:x"]
        presentation --> domain
        data --> domain
    end
    presentation --> ui[":core:designsystem y :core:mvi"]
    data --> coredata[":core:data"]
    domain --> coredomain[":core:domain"]
    coredata --> coredomain
```

`:app` también usa `:core:designsystem`, `:core:domain`, `:core:mvi` y, solo para DI, `:core:data`.

Gradle hace cumplir dos reglas, y romperlas impide compilar:

- **Un feature no ve a otro.** `challenge.android.feature` solo incluye módulos de `:core`.
- **`:core:domain` es Kotlin puro.** Una clase de Android ahí no compila.

Dentro de un feature, Gradle no separa los paquetes. `LayersTest`, en `:app`, lee los imports de todos los features y falla si alguno rompe estas reglas:

- `domain` solo importa Kotlin puro y `:core:domain`: ni Android, ni `data`, ni `presentation`.
- `presentation` no importa `data` ni `:core:data`.
- `data` no importa `presentation`.

El dominio define las interfaces de los repositorios y la capa de datos las implementa. Hilt une ambas partes desde `:app`.

## Contratos y errores

Las entidades y sus campos están en [domain.md](domain.md).

| Contrato | Módulo | Qué ofrece |
| --- | --- | --- |
| `SessionRepository` | `:core:domain` | Observar la sesión abierta, extenderla y cerrarla |
| `AuthRepository` | `:feature:auth` | Entrar con usuario y contraseña |
| `LoginAttemptsRepository` | `:feature:auth` | Recordar los intentos fallidos, aunque la app se reinicie |
| `TransactionsRepository` | `:feature:transactions` | Las transacciones de la sesión abierta |

Una operación que puede fallar devuelve `Outcome<T, E>`: `Success` con el dato o `Failure` con un error tipado. `LoginError` y `TransactionsError` son interfaces selladas, así que el compilador obliga a la pantalla a tratar cada caso. Las excepciones quedan para errores de programación.

## Montos y moneda

El monto viaja como entero en centavos y se convierte en texto solo al dibujarlo:

| Capa | Forma | Ejemplo |
| --- | --- | --- |
| Datos | Entero en centavos en el JSON | `123456` |
| Dominio | [`Money`](domain.md#tipos-de-un-solo-valor) | `Money(123456)` |
| Presentación | Texto en pesos mexicanos | `$1,234.56` |

- **Sin decimales binarios.** `Double` no puede representar todos los centavos. Para dar formato se usa `Money.toBigDecimal()`, que es exacto.
- **El dominio no da formato.** El símbolo y los separadores son de presentación, así que van en la presentación de `:feature:transactions`.
- **Una sola moneda.** Toda la app usa pesos mexicanos (MXN), por eso `Money` no guarda la moneda. Para manejar varias habría que agregarle ese campo.
- **Región fija.** Se usa `es-MX`, para que el monto se lea igual sin importar el idioma del teléfono.
- **El signo sale del tipo.** Un ingreso se muestra como `+$1,234.56` y un gasto como `-$1,234.56`. Así la diferencia no depende solo del color.

El formato está en `TransactionFormatter`, y la pantalla en [transactions.md](transactions.md#pantalla).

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

Todos los ViewModels heredan de `MviViewModel`, en `:core:mvi`:

- **El estado cambia solo con `updateState`,** que aplica el reducer. Dos cambios al mismo tiempo no se pisan.
- **Un efecto se entrega una sola vez.** Si la pantalla no está escuchando, por ejemplo mientras gira el teléfono, el efecto la espera.

El texto de los campos es la excepción. Compose lo guarda en `TextFieldState` y viaja al ViewModel solo al enviar. Así la contraseña nunca forma parte del `State`.

## Dónde va cada cosa

| Quiero agregar | Va en |
| --- | --- |
| Una regla de negocio | Un use case en el `domain` de su feature |
| Algo que usan varios features | `:core:domain` o `:core:data` |
| Una fuente de datos | El `data` de su feature, detrás de una interfaz de su dominio |
| Un componente que usan varias pantallas | `:core:designsystem` |
| Un componente de una sola pantalla | El `presentation` de su feature |
| Un fake para pruebas | Las pruebas de su feature, o `:core:testing` si es compartido |
| Una prueba con la capa de datos real | Las pruebas de su feature, con `PhoneDataLayer` de `:core:data` |
| Configuración de Gradle compartida | Un plugin en `build-logic/` |

Un feature nuevo es un módulo que aplica `challenge.android.feature`, define su `namespace` y contiene los tres paquetes.

## Decisiones

- **Capas por feature.** Todo lo de un feature está junto, y se puede cambiar o quitar sin tocar a los demás. Las capas son paquetes y no módulos, porque con tres pantallas tres módulos por feature agregan más configuración que valor. A cambio, el compilador no vigila los límites entre capas, y por eso existe `LayersTest`.
- **Splash en `:app`.** No es parte del login: lee la sesión y decide si abrir Login o la lista. En `:feature:auth`, ese feature tendría que saber que existe la lista de transacciones.
- **Sin Room ni Paging.** Son 500 registros locales de solo lectura por usuario y caben en memoria. El repositorio es una interfaz, así que se pueden agregar sin tocar el dominio ni las pantallas.
- **Fakes en lugar de mocks.** Prueban comportamiento y no llamadas, y se comparten entre módulos.
- **Navigation 3.** El historial es una lista que controla la app, lo que permite vaciarlo al cerrar sesión. Siempre tiene una sola pantalla y vive en memoria: girar el teléfono lo conserva, pero si Android cierra la app en segundo plano, se empieza otra vez por el splash.
- **Kotlin 2.4.** Hilt 2.61 no lee metadata de Kotlin 2.5.
