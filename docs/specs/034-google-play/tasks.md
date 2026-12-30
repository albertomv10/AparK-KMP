# Tasks: AparK en Google Play

- **Spec**: [spec.md](spec.md) · **Design**: [design.md](design.md)

## Lo que solo puede hacer Alberto
- [x] El nombre de desarrollador, «Alberto Medina Apps», y la cuenta verificada
- [x] Comprar `aparkapp.es`, con un buzón `contacto@`
- [ ] Mirar «apark» en el buscador de marcas de la OEPM
- [ ] Los correos de los testers: los que salgan el 31 de diciembre, y hasta 15

## La app, 2.3.0 (11)
- [x] «Acerca de» en *Cuenta*, y la política en la entrada
- [x] Licencias: el JSON, la pantalla, el texto de Google Maps en iPhone y la comprobación en la CI
- [x] Copias de seguridad: Android y iPhone
- [x] El aviso de verificar el email dice que hay que pulsar «Completar verificación»

## Servidor y páginas
- [x] `deleteAccountData` y `cleanupDeletedAccount`, con `firebase-tools` al día
- [x] El inventario de datos
- [x] Las páginas en tres idiomas, vistas en el emulador de Hosting
- [x] Hosting en `apark-dev`. La página de acción de los correos no recibe nuestra CSP, y verificar el email y
      recuperar la contraseña funcionan de principio a fin (29 de diciembre)

## Google Play
- [x] `docs/GOOGLE-PLAY.md`
- [x] Textos, icono, cabecera y capturas
- [ ] El vídeo de la alarma, si Google lo pide

## Verificación y entrega
- [ ] Lo de «Verificación» del diseño
- [x] Alberto da el visto bueno a los textos, la ficha y las capturas
- [x] `AGENTS.md`, `FIREBASE.md`, `NAVIGATION.md`, `ROADMAP.md` y `CHANGELOG.md`
- [x] Borrar un usuario de prueba en la consola de `apark-dev`, y ver en los logs que se limpian sus datos
- [x] PR

## Producción y Play Console *(cuando Alberto lo pida)*
- [x] El sitio de Hosting con `aparkapp.es` y las páginas (29 de diciembre)
- [x] `cleanupDeletedAccount` (30 de diciembre)
- [x] Los correos de Firebase Auth, desde `no-reply@aparkapp.es`. Sus enlaces siguen en `firebaseapp.com`: Firebase
      no deja cambiarlos
- [x] Probar en producción verificar el email y recuperar la contraseña
- [x] La clave de firma, antes de subir nada
- [x] Prueba interna, solo Alberto: la app desde Google Play, verificada en App Check
- [x] La cuenta de demostración y los formularios (30 de diciembre)
- [x] Prueba cerrada enviada a revisión, con la exigencia de App Check apagada en Firestore (30 de diciembre)
- [ ] Aprobada: la exigencia, encendida otra vez en Firestore, y después el resto de las funciones
- [ ] El enlace a los testers
- [ ] La 2.3.0 en App Distribution, para los iPhone
- [ ] 12 testers durante 14 días, y pedir el acceso a producción
