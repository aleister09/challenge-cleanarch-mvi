# Login

`LoginUseCase`, en `:feature:auth`, valida los campos, revisa si el usuario está bloqueado y abre la [sesión](domain.md#session). `LoginScreen` muestra el resultado.

## Flujo

```mermaid
flowchart TD
    start["Usuario y contraseña"] --> blank{"¿Falta alguno?"}
    blank -- Sí --> missing["MissingCredentials"]
    blank -- No --> locked{"¿Está bloqueado?"}
    locked -- Sí --> lockedOut["LockedOut"]
    locked -- No --> count["Contar el intento"]
    count --> check{"¿Son correctos?"}
    check -- Sí --> clear["Borrar los intentos"] --> session["Sesión abierta"]
    check -- No --> fifth{"¿Es el quinto fallo?"}
    fifth -- Sí --> lockedOut
    fifth -- No --> invalid["InvalidCredentials"]
    check -- No se pudo revisar --> restore["Descontar el intento"] --> unavailable["Unavailable"]
```

## Reglas

- **Bloqueo:** 5 fallos seguidos bloquean al usuario durante 5 minutos. Mientras dura, ni la contraseña correcta permite entrar.
- **Reinicio de la cuenta:** los [intentos](domain.md#loginattempts) vuelven a cero al entrar o cuando termina el bloqueo.
- **El intento se cuenta antes de revisar la contraseña.** Cerrar la app a la mitad no regala intentos.
- **Un fallo de la app no cuenta.** Si la contraseña no se pudo revisar, el intento se descuenta.
- **Cada usuario tiene su propia cuenta.** Bloquear a uno no afecta a los demás.
- **Los usuarios que no existen se tratan igual.** Reciben el mismo error y también se bloquean, para no revelar cuáles existen.
- **El usuario no distingue mayúsculas ni espacios alrededor.** Así, cambiar la escritura no da intentos extra. La contraseña se usa tal como se escribió.

## Errores

| `LoginError` | Cuándo ocurre | Qué ve la persona |
| --- | --- | --- |
| `MissingCredentials` | El usuario o la contraseña están vacíos | Un aviso en cada campo vacío |
| `InvalidCredentials` | El usuario no existe o la contraseña es incorrecta | El mismo mensaje en los dos casos |
| `LockedOut` | Hubo 5 fallos seguidos. Incluye la hora en que termina el bloqueo | A qué hora puede volver a intentarlo |
| `Unavailable` | No se pudo revisar la contraseña, por ejemplo por un archivo dañado | Que lo intente de nuevo |

## Pantalla

| Tipo | Valor | Significado |
| --- | --- | --- |
| `LoginIntent` | `Submit` | La persona envió el usuario y la contraseña |
| `LoginState` | `isLoading` | Se está revisando la contraseña |
| `LoginState` | `error` | El último `LoginError`, o `null` |
| `LoginEffect` | `NavigateToTransactions` | La sesión está abierta |

- **La contraseña vive solo en el campo.** No está en `LoginState` ni en el estado que guarda Android, así que girar el teléfono la borra. El usuario sí se conserva.
- **`Submit` no es `data class`.** Así, imprimirlo no muestra la contraseña.
- **Mientras se revisa, se ignora otro envío.** Un doble toque no gasta dos intentos.
- **Al entrar, sigue cargando hasta que cambia la pantalla.** Nadie puede enviar otra vez en ese momento.
- **El botón sigue activo durante un bloqueo.** El bloqueo es de un usuario, y otro sí puede entrar.
- **La hora del bloqueo se redondea al minuto siguiente.** Nadie lo intenta antes de tiempo por culpa del mensaje.

## Datos

| Repositorio | Qué hace |
| --- | --- |
| `BankAuthRepository` | Entra con el [servidor simulado](security.md#servidor-simulado) y [guarda la sesión](session.md#cómo-se-guarda) que recibe |
| `FileLoginAttemptsRepository` | Guarda los [intentos](domain.md#loginattempts) en un archivo privado, para que reiniciar la app no quite el bloqueo |

- **El archivo de intentos no guarda nombres de usuario, solo su hash.** A veces alguien escribe la contraseña en el campo equivocado, y así no queda escrita.
- **Si el archivo se daña, la cuenta empieza de cero.** Si no se puede escribir, el bloqueo sigue en memoria hasta cerrar la app.

## Pruebas

`BankAuthRepositoryTest` y `FileLoginAttemptsRepositoryTest` revisan los repositorios. `LoginUseCaseTest` cubre cada regla con fakes. `LoginReducerTest` y `LoginViewModelTest` cubren los estados, el efecto y el doble envío, y `LockoutTimeTest` el redondeo de la hora. Los de auth están junto a la prueba, y los compartidos en `:core:testing`. `MutableClock` adelanta el tiempo, así que probar los 5 minutos no requiere esperar.

`LoginScreenTest` dibuja la pantalla en un emulador o teléfono. Comprueba qué se ve en cada estado, que la contraseña empieza oculta y que se borra cuando Android restaura la pantalla. `MultiUserTest`, en `:app`, falla 5 veces con Ana y comprueba que Luis sí puede entrar.
