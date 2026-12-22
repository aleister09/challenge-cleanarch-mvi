## Qué cambia

<!-- Dos o tres frases: qué hace este pull request y por qué. -->

## Cambios principales

<!-- Una línea por cambio importante. Enlaza el documento de docs/ si aplica. -->

-

## Cómo probarlo

```
./gradlew ktlintCheck testDebugUnitTest :core:domain:test lintDebug assembleDebug
```

<!-- Pasos en la app y qué se debe ver. -->

1.

## Capturas

<!-- Claro y oscuro, si cambia la interfaz. Si no cambia, borra esta sección. No incluyas contraseñas. -->

## Lista de revisión

- [ ] El CI pasa.
- [ ] El código nuevo tiene pruebas.
- [ ] Los documentos de `docs/` describen el comportamiento actual.
- [ ] El dominio no depende de Android, y las pantallas no dependen de `:core:data`.
- [ ] Ninguna pantalla ni use case recibe un id de usuario para pedir transacciones.
- [ ] No hay contraseñas, tokens, montos ni transacciones en logs.
- [ ] No se mencionan empresas ni marcas reales.

## Riesgos y pendientes

<!-- Qué puede fallar o qué queda para después. Escribe "Ninguno" si no hay. -->
