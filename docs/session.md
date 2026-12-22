# Sesión

La [sesión](domain.md#session) dice quién entró y hasta cuándo. Los use cases están en `:core:domain`, porque los usan los dos features y la navegación. Las pantallas se agregan en las siguientes fases.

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
- **Dura 30 minutos como máximo.** Es lo que vive el token del [servidor simulado](security.md#servidor-simulado). La actividad no lo alarga: al terminar, el servidor rechaza la siguiente petición, la sesión se cierra y hay que entrar otra vez.
- **Cada sesión tiene su propia espera.** Si A sale y entra B, la caducidad de A ya no cuenta.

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

`ObserveSessionUseCaseTest`, `ExtendSessionUseCaseTest` y `LogoutUseCaseTest` cubren estas reglas, y `TokenStoreTest` la caducidad del token. El reloj y las esperas se adelantan juntos, así que no hay que esperar 5 minutos.

`EncryptedSessionRepositoryTest` revisa el guardado con un cifrado falso. `KeystoreSessionTest` prueba el cifrado real y necesita un emulador o teléfono, porque Android Keystore no existe en la computadora:

```
./gradlew :core:data:connectedDebugAndroidTest
```
