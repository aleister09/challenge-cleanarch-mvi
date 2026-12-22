# Splash

El splash es la primera pantalla. Lee la [sesión](session.md) y decide si abrir Login o las transacciones. Está en `:app` y no en `:feature:auth`, porque conoce los dos destinos.

## Flujo

```mermaid
flowchart TD
    open["Abrir la app"] --> system["Splash de Android"]
    system --> splash["SplashScreen"]
    splash --> active{"¿Hay una sesión activa?"}
    active -- Sí --> transactions["Transacciones"]
    active -- "No, o ya caducó" --> login["Login"]
```

## Reglas

- **Sin espera artificial.** El logo se ve solo mientras se lee la sesión.
- **Una sesión caducada no abre las transacciones.** `ObserveSessionUseCase` la [cierra](session.md#reglas) y el destino es Login.
- **Navega una sola vez.** Girar el teléfono no repite la revisión.
- **No queda en el historial.** Atrás nunca regresa al splash.
- **Es el único punto de entrada.** Si Android cierra la app en segundo plano, al volver se pasa otra vez por aquí.

## Contrato

| Tipo | Valor | Significado |
| --- | --- | --- |
| `SplashIntent` | `CheckSession` | La pantalla se mostró |
| `SplashState` | Uno solo | Siempre se ve igual, por eso no tiene reducer |
| `SplashEffect` | `NavigateToLogin` | No hay sesión activa |
| `SplashEffect` | `NavigateToTransactions` | Hay una sesión activa |

## Un solo splash a la vista

Desde Android 12, el sistema muestra su propio splash antes de que la app pueda dibujar. No se puede quitar, así que `Theme.Challenge.Starting` le da el mismo logo y los mismos colores que a `SplashScreen`. En versiones anteriores, la librería SplashScreen hace lo mismo.

Ese tema necesita los colores en XML. Son copias de los de `:core:designsystem`, y `ColorResourcesTest` falla si dejan de coincidir.

## Pruebas

`SplashViewModelTest` cubre el destino sin sesión, con sesión activa y con sesión caducada, y que solo se navega una vez. `SplashScreenTest` dibuja la pantalla en un emulador o teléfono y comprueba que avisa el destino correcto.
