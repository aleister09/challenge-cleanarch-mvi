# Entidades del dominio

Son inmutables y no dependen de Android ni del formato de los JSON. Cada una vive en el paquete `domain.model` de su módulo:

| Módulo | Entidades |
| --- | --- |
| `:core:domain` | `User`, `UserId`, `Session` |
| `:feature:auth` | `LoginAttempts` |
| `:feature:transactions` | `Transaction`, `TransactionId`, `Money` |

```mermaid
classDiagram
    class User {
        UserId id
        String name
    }
    class Session {
        User user
        Instant expiresAt
    }
    class Transaction {
        TransactionId id
        UserId ownerId
        String description
        Money amount
        TransactionType type
        Instant date
    }
    class LoginAttempts {
        Int failures
        Instant? lockedUntil
    }
    Session --> User : pertenece a
    Transaction ..> User : ownerId
```

## User

La persona que usa la app.

| Campo | Tipo | Descripción |
| --- | --- | --- |
| `id` | `UserId` | Identificador único |
| `name` | `String` | Nombre que se muestra en pantalla |

No incluye la contraseña ni su hash.

## Session

La sesión abierta. Solo puede haber una a la vez.

| Campo | Tipo | Descripción |
| --- | --- | --- |
| `user` | `User` | Quién entró |
| `expiresAt` | `Instant` | Momento en que caduca |

Dura 5 minutos sin actividad (`Session.INACTIVITY_TIMEOUT`). El flujo completo está en [session.md](session.md).

No incluye el token, que se queda en `:core:data`.

## Transaction

Un movimiento en la cuenta de un usuario.

| Campo | Tipo | Descripción |
| --- | --- | --- |
| `id` | `TransactionId` | Identificador único |
| `ownerId` | `UserId` | Dueño de la transacción. Permite comprobar que nunca llegue a otro usuario |
| `description` | `String` | Concepto |
| `amount` | `Money` | Monto, siempre mayor que cero |
| `type` | `TransactionType` | `INCOME` si entra dinero, `EXPENSE` si sale |
| `date` | `Instant` | Fecha y hora, sin zona horaria. La pantalla la convierte a la hora local |

Crear una transacción con monto cero o negativo lanza una excepción. Su `toString()` oculta el contenido.

## LoginAttempts

Los intentos fallidos seguidos de un nombre de usuario, exista o no.

| Campo | Tipo | Descripción |
| --- | --- | --- |
| `failures` | `Int` | Cuántos intentos seguidos han fallado |
| `lockedUntil` | `Instant?` | Hasta cuándo está bloqueado. Es `null` si puede entrar |

## Tipos de un solo valor

| Tipo | Contiene | Por qué existe |
| --- | --- | --- |
| `UserId` | `String` | Evita confundirlo con otro id |
| `TransactionId` | `String` | Evita confundirlo con otro id |
| `Money` | `Long`, en centavos | Conserva cada centavo. Su `toString()` oculta el monto |

Son `value class`: el compilador los trata como tipos distintos y casi nunca crean un objeto extra.

El formato de los montos está en [architecture.md](architecture.md#montos-y-moneda), y las reglas de aislamiento en [security.md](security.md).
