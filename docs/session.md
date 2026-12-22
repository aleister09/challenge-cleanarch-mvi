# Sesión

La [sesión](domain.md#session) dice quién entró y hasta cuándo. Los use cases están en `:core:domain`, porque los usan los dos features y la navegación.

## Use cases

| Use case | Qué hace |
| --- | --- |
| `ObserveSessionUseCase` | Emite la sesión activa, o `null` si no hay o ya caducó |
| `ExtendSessionUseCase` | Reinicia el tiempo de inactividad cuando la persona usa la app |
| `LogoutUseCase` | Cierra la sesión y borra lo que se guardó de ella |

## Flujo

```mermaid
stateDiagram-v2
    state "Sin sesión" as none
    state "Sesión activa" as active
    [*] --> none
    none --> active: login
    active --> active: actividad, 5 minutos más
    active --> none: logout
    active --> none: 5 minutos sin actividad
```

## Reglas

- **Caduca sola.** `ObserveSessionUseCase` espera hasta la hora de caducidad y cierra la sesión, aunque nadie toque la pantalla.
- **Caducar es salir.** Al caducar se borra lo mismo que con `LogoutUseCase`.
- **Una sesión caducada nunca se emite.** Si la app se abre con una sesión vieja guardada, se cierra antes de mostrar algo.
- **La actividad no revive una sesión.** Si la persona toca la pantalla después de la hora de caducidad, se cierra en lugar de extenderse.
- **El token dura 30 minutos.** Lo decide el [servidor simulado](security.md#servidor-simulado) y la actividad no lo alarga. Después, el servidor rechaza la siguiente petición, la sesión se cierra y hay que entrar otra vez. Una lista que ya cargó sigue a la vista mientras haya actividad, porque no hace más peticiones.
- **Cada sesión tiene su propia espera.** Si A sale y entra B, la caducidad de A ya no cuenta.

## Actividad

`MainActivity` avisa de la actividad y `UserActivityViewModel`, en `:app`, llama a `ExtendSessionUseCase`. Así funciona igual en todas las pantallas, y ninguna tiene que acordarse de hacerlo.

- **Cuenta cualquier toque o tecla,** y también volver a la app.
- **Se extiende una vez cada 10 segundos como máximo.** Cada extensión cifra y escribe un archivo. Por eso la sesión puede caducar hasta 10 segundos antes de cumplir 5 minutos desde el último toque.
- **Volver a la app revisa la hora.** La espera de `ObserveSessionUseCase` se pausa cuando el teléfono duerme. Si la sesión caducó mientras tanto, se cierra en ese momento.

## Navegación

`NavigationViewModel`, en `:app`, une la sesión con las pantallas:

```mermaid
flowchart LR
    splash["Splash"] -- sin sesión --> login["Login"]
    splash -- sesión activa --> transactions["Transacciones"]
    login -- entrar --> transactions
    transactions -- salir o caducar --> login
```

- **Observa la sesión mientras las transacciones están abiertas.** Cuando se cierra, por la causa que sea, abre Login.
- **El historial siempre tiene una sola pantalla.** Atrás sale de la app y nunca regresa a los datos de una sesión cerrada.
- **Cada ViewModel termina con su pantalla.** No queda nada de una persona en memoria para la siguiente.
- **El historial vive en memoria.** Girar el teléfono lo conserva. Si Android cierra la app, se empieza por el [splash](splash.md).

El botón "Salir" solo cierra la sesión. La navegación lo nota y abre Login, igual que cuando caduca.

## Cómo se guarda

`EncryptedSessionRepository`, en `:core:data`, tiene la sesión en memoria y en un archivo cifrado, para restaurarla al abrir la app.

```mermaid
flowchart LR
    login["Login"] --> store["Sesión y token"]
    store -- "AES-256-GCM" --> file["Archivo privado"]
    keystore["Llave en Android Keystore"] -.-> file
    file -- "al abrir la app" --> store
```

- **El archivo guarda la sesión y su token.** El dominio y las pantallas solo reciben la [`Session`](domain.md#session). El token lo piden los repositorios por medio de `SessionStorage`.
- **La llave nunca sale de Android Keystore.** La app puede usarla, pero no leerla. Copiar el archivo a otro teléfono no sirve.
- **Salir borra el archivo y la llave.** Aunque quedara una copia del archivo, ya no se podría descifrar. Después se cierra el token en el [servidor simulado](security.md#servidor-simulado).
- **Un archivo alterado o dañado se borra.** Hay que entrar otra vez.
- **Si no se puede guardar, la sesión sigue solo en memoria.** Se pierde al cerrar la app, pero nunca se escribe sin cifrar.

## Pruebas

`NavigationViewModelTest` revisa que cerrar o perder la sesión deje solo Login. `UserActivityViewModelTest` cubre la actividad, su límite de 10 segundos y el regreso con la sesión caducada. `ObserveSessionUseCaseTest`, `ExtendSessionUseCaseTest` y `LogoutUseCaseTest` cubren las reglas de la sesión, y `TokenStoreTest` la caducidad del token. El reloj y las esperas se adelantan juntos, así que no hay que esperar 5 minutos.

`EncryptedSessionRepositoryTest` revisa el guardado con un cifrado falso. `KeystoreSessionTest` prueba el cifrado real y necesita un emulador o teléfono, porque Android Keystore no existe en la computadora:

```
./gradlew :core:data:connectedDebugAndroidTest
```
