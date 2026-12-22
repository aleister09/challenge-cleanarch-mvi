# Login

`LoginUseCase`, en `:feature:auth`, valida los campos, revisa si el usuario está bloqueado y abre la [sesión](domain.md#session). La pantalla y la capa de datos se agregan en las siguientes fases.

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

| `LoginError` | Cuándo ocurre |
| --- | --- |
| `MissingCredentials` | El usuario o la contraseña están vacíos |
| `InvalidCredentials` | El usuario no existe o la contraseña es incorrecta |
| `LockedOut` | Hubo 5 fallos seguidos. Incluye la hora en que termina el bloqueo |
| `Unavailable` | No se pudo revisar la contraseña, por ejemplo por un archivo dañado |

## Pruebas

`LoginUseCaseTest` cubre cada regla con fakes. Los de auth están junto a la prueba, y los compartidos en `:core:testing`. `MutableClock` adelanta el tiempo, así que probar los 5 minutos no requiere esperar.
