# Datos de prueba

Los datos que entrega el [servidor simulado](security.md#servidor-simulado). Son ficticios y viven en los assets de `:core:data`:

```
core/data/src/main/assets/bank
├── users.json                 los usuarios
└── transactions
    ├── user-1.json            500 transacciones de Ana
    └── user-2.json            500 transacciones de Luis
```

Hay un archivo por usuario para que el servidor lea solo el de quien tiene la sesión. Cada registro lleva además el id de su dueño, y así la app puede [comprobarlo](transactions.md#reglas).

## Usuarios

`users.json` describe a cada [`User`](domain.md#user) y agrega lo que solo conoce el servidor:

| Campo | Descripción |
| --- | --- |
| `id`, `name` | Los campos de `User` |
| `username` | Con el que se entra, en minúsculas |
| `passwordSalt` | Sal única de 16 bytes, en Base64 |
| `passwordHash` | PBKDF2-HMAC-SHA256 de 32 bytes, en Base64 |
| `passwordIterations` | Iteraciones con las que se calculó el hash |

La app no lleva las contraseñas. Están en el [README](../README.md#usuarios-de-prueba) y en `PasswordHasherTest`, que comprueba que correspondan a estos hashes.

## Transacciones

Cada registro corresponde a una [`Transaction`](domain.md#transaction). Cambia la forma de dos campos:

| Campo en el JSON | Forma |
| --- | --- |
| `amountCents` | Entero en centavos, siempre positivo |
| `date` | Texto ISO 8601 en UTC, por ejemplo `2026-01-15T10:00:00Z` |

## Volver a generarlos

```
python3 scripts/generate_transactions.py
```

Requiere Python 3, sin instalar nada más. La semilla y las fechas son fijas, así que el resultado siempre es el mismo. Para cambiar conceptos, montos o frecuencias, edita el script y no los JSON.

## Pruebas

`DemoDataTest` revisa los archivos que lleva la app: 500 registros por usuario, ids sin repetir, el dueño correcto en cada uno, y montos y fechas válidos.
