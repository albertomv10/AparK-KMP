# Tasks: Un avatar para cada vehículo, y abrir en el último que aparcaste

- **Spec**: [spec.md](spec.md) · **Design**: [design.md](design.md)

## Datos y reglas
- [x] `VehicleAvatar` y `avatarFor`, con sus tests
- [x] `avatar` en `Vehicle`, `VehicleDetails` y el repositorio
- [x] `avatarOk` en `firestore.rules`, con sus tests
- [x] El formulario: `AvatarSelected`, y cambiar de tipo lo vacía; con sus tests
- [x] La semilla de los emuladores, con avatares
- [x] Reglas en `apark-dev`

## Avatares
- [x] Frontales distintos, berlina y familiar que se distingan, sombra entera
- [x] El negro, visible en modo oscuro
- [x] `tools/avatars` explica cómo se ejecuta
- [x] Alberto da el visto bueno a los siete

## Pantallas
- [x] Tarjeta del mapa, y «Aparcado aquí»
- [x] El avatar de la tarjeta, un 20 % más pequeño
- [x] «Tus vehículos»
- [x] Detalle
- [x] Formulario: «Avatar» y «Color» a la vista
- [x] Textos en es, en y fr; la bienvenida ya no dice «Aparcar aquí»
- [x] El nombre y los botones encogen antes de cortarse, también en iOS (`FitOneLine`)

## Abrir en el último que aparcaste
- [x] El último, en DataStore, por cuenta
- [x] `vehicleToOpen` y `MapSelection`, con sus tests
- [x] `HomeViewModel` y el carrusel, sin parpadeo
- [x] Volver tras 30 minutos

## Verificación
- [x] Android, iOS (Kotlin) y Xcode compilan; tests en verde
- [x] Emulador de Android: las cuatro pantallas, claro y oscuro, letra a 1.0 y 2.0
- [x] Simulador de iOS: tarjeta y detalle en claro, oscuro y con letra grande; lista y formulario, en oscuro
- [x] Abrir en el último: los casos del diseño
- [x] El carrusel, en Android: reordenar, borrar el que se ve, quedarse sin ninguno, tocar un pin y volver del detalle
- [x] Fuera el prototipo: `CardGalleryActivity` y `src/debug/AndroidManifest.xml`
- [x] Alberto lo prueba, con el avatar aún grande
- [x] Alberto ve el tamaño nuevo

## Documentación y entrega
- [x] `AGENTS.md`, `DATA-MODEL.md`, `ROADMAP.md`, `NAVIGATION.md` y `CHANGELOG.md`
- [x] PR: [#72](https://github.com/albertomv10/AparK-KMP/pull/72)
- [x] Producción: las reglas y después las apps 2.2.0, el 2026-12-29
