# Spec: Subir Compose Multiplatform a la 1.13.0

- **ID**: 028-compose-upgrade
- **Estado**: Aplazada (2026-12-11), después de aprobada
- **Fecha**: 2026-12-10

> **Nota, 2026-12-11**: el primer motivo de abajo, el fallo de iOS al escribir rápido, no era de
> Compose: solo pasaba en hojas y diálogos, y se arregló sin subir nada en la
> [spec 029](../029-text-fields-in-layers/spec.md).

## Por qué se aplaza

El diseño descubrió lo que esta spec no sabía: **la subida no es solo de versiones, obliga a partir
el módulo `composeApp` en dos.**

- **Desde la 1.12, Compose y el ciclo de vida 2.11 piden `compileSdk` 37**, y eso exige **AGP 9.2 o
  posterior** (lo dicen las notas de [Compose UI](https://developer.android.com/jetpack/androidx/releases/compose-ui)
  y del [ciclo de vida](https://developer.android.com/jetpack/androidx/releases/lifecycle)). La 1.13
  pide además el 37.1 y Kotlin 2.4.20, que necesita Xcode 26.4.
- **La 1.11 tampoco sirve sin AGP 9**: su ciclo de vida, 2.11.0-beta01, ya pide el SDK 37.
- **AGP 9 no admite el plugin de KMP junto a `com.android.application` en el mismo módulo**
  ([guía de migración de Kotlin](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html)),
  que es justo lo que es `composeApp`. Hay que partirlo:
  - **`androidApp`**, la app: las variantes debug y release, la firma, el `google-services.json` de
    cada variante, `BuildConfig`, R8, el plugin de secrets y `MainActivity`;
  - **`composeApp`**, una librería KMP con `com.android.kotlin.multiplatform.library`, **que no tiene
    variantes**. Lo que hoy vive en `androidDebug` y `androidRelease` (`AppCheckProvider`,
    `EmulatorHost`) pasa a la app y llega al código común por inyección.
  - Arrastra el CI (`:composeApp:assembleDebug` y compañía), AGENTS.md y la forma de compilar y
    distribuir la release.

Alberto decidió aplazarla y seguir en Compose 1.9.3 con AGP 8. **Cuando se retome, serán dos specs**:
primero partir el módulo y pasar a AGP 9 con Compose 1.9.3, y después subir Compose. Así, si algo se
rompe, se sabe cuál de los dos cambios lo rompió.

**El aplazamiento caduca**: AGP 10 retira las APIs antiguas que hoy dejan seguir con AGP 8, y Kotlin
2.5 depreca `androidTarget`. Partir el módulo hará falta de todos modos.

Lo que sigue es la spec tal como se aprobó.

## Problema / Por qué

La app declara Compose Multiplatform **1.9.3**, y la estable es ya la **1.13.0**, cuatro versiones después.
Quedarse atrás tiene tres costes, uno ya visible:

1. **En iOS, escribiendo rápido, los campos de texto descolocan letras**: una se queda a la derecha
   del cursor, otra se pierde, aparece un espacio. Pasa en todos los campos. Recoger el estado sin el
   retraso de un despacho no lo arregló (lo cuenta el [ROADMAP](../../ROADMAP.md), *Transversal*), y
   la sospecha está en la entrada de texto de Compose en iOS. Las versiones nuevas traen arreglos ahí:
   la 1.12 alinea con Android cómo informa de los cambios el campo, y la 1.13 corrige el cursor y el
   corrector.
2. **La versión que corre no es la que declaramos.** En iOS se enlazan `ui`, `runtime` y
   `foundation-layout` 1.10.1, arrastradas por alguna dependencia, junto a `material3` 1.9.0. Dos
   versiones de Compose mezcladas en el mismo binario, y nadie lo eligió.
3. **Cada versión que pasa, el salto crece.** La 1.13.0 ya arrastra Kotlin 2.4.20 y el SDK 37 de
   Android; esperar a la 1.14 sumará lo que traiga.

## Objetivos

- Compose Multiplatform **1.13.0**, con todas sus piezas a la versión que le corresponde: Material 3
  1.13.0, el ciclo de vida 2.11.0 y Navigation 3 **1.2.0, la primera estable** (hoy, 1.0.0-alpha06).
- Lo que haga falta para eso: Kotlin 2.4.20, `compileSdk` 37.1 y, si lo pide, el Android Gradle
  Plugin que lo soporte.
- Una sola versión de Compose en el binario de iOS y en el de Android, comprobada en
  `:composeApp:dependencies`.
- Las dependencias por coordenadas del catálogo de versiones, no por los alias `compose.*` del plugin,
  que están obsoletos desde la 1.10.
- **La app se comporta igual que antes** en Android y en iOS, en debug y en release.
- Saber si la subida, por sí sola, arregla el fallo de iOS al escribir rápido.

## No-objetivos

- **Activar la entrada de texto nativa de iOS** (`PlatformImeOptions.usingNativeTextInput`). Primero
  se ve si la subida basta; si no, será otra spec, con la entrada nativa como siguiente paso.
- **Retirar el apaño de los insets de la [spec 023](../023-tab-insets-after-theme-change/spec.md)**
  (`TabShellDefaults.contentWindowInsets`). La 1.12 arregla el fallo de raíz, pero el apaño funciona y
  quitarlo no se ve: se queda.
- Cambios visibles para quien usa la app. Si Material 3 1.13 cambia algún componente, se acepta
  mientras no rompa nada; no se rediseña.
- Pasar `androidTarget` al plugin de librería Android para KMP, que Kotlin 2.5 pedirá. Esta spec se
  queda en Kotlin 2.4.

## Historias de usuario

- Como persona que usa la app en el iPhone, quiero escribir rápido en cualquier campo sin que se me
  descoloquen las letras.
- Como Alberto, quiero estar en versiones mantenidas de Compose, para que los arreglos de iOS me
  lleguen y el próximo salto sea pequeño.

## Criterios de aceptación

1. **Dado** el proyecto en la rama, **cuando** se compila, **entonces** pasan `assembleDebug`,
   `assembleRelease`, `compileKotlinIosSimulatorArm64`, `testDebugUnitTest`,
   `compileTestKotlinIosSimulatorArm64` y `xcodebuild` en Debug y en Release.
2. **Dado** `:composeApp:dependencies` para Android y para iOS, **cuando** se buscan los artefactos de
   Compose, **entonces** `runtime`, `ui`, `foundation` y `material3` resuelven a 1.13.0, el ciclo de
   vida a 2.11.0 y Navigation 3 a 1.2.0, sin otra versión mezclada.
3. **Dado** `build.gradle.kts`, **cuando** se lee, **entonces** no usa ningún alias `compose.*` del
   plugin: todo sale del catálogo.
4. **Dado** el APK de release, **cuando** se mira `mapping.txt`, **entonces** los modelos del dominio
   se mapean a sí mismos, como hasta ahora.
5. **Dado** el CI, **cuando** corre en el PR, **entonces** pasan todos sus jobs, el de iOS incluido.
6. **Dada** la app en el simulador de iOS y en el emulador de Android, con los emuladores de Firebase,
   **cuando** se recorre, **entonces** todo funciona como antes:
   - la sesión: entrar, salir, y que una sesión revocada lleve al login;
   - el mapa: la cámara, las tarjetas, aparcar con GPS y en la ubicación predeterminada, mover el pin;
   - las pestañas, sus pilas y la chapita, y volver atrás;
   - *Vehículos*: «Pendiente», ordenar arrastrando;
   - el detalle: incidencias, vencimientos, mantenimiento, datos, miembros;
   - los formularios, con el teclado y las hojas inferiores;
   - *Cuenta*: el tema claro, oscuro y automático, sin que se descoloque nada al cambiarlo;
   - inglés y francés.
7. **Dado** el iPhone de Alberto con la build de release, **cuando** escribe rápido en varios campos,
   **entonces** se anota si el fallo sigue o no. Que siga **no bloquea** la spec: sus objetivos son la
   subida y que nada se rompa. Si sigue, queda pendiente la entrada nativa.
8. **Dado** el enlace de iOS en release, **cuando** se compila con el montón actual (6 GB), **entonces**
   no se queda sin memoria; si lo hace, se mide antes de subirlo, como dice AGENTS.md.

## Requisitos previos

- **Xcode 26.4 o posterior.** Kotlin 2.4.20 lo pide, y en este Mac está el 26.1.1. Actualizarlo es
  cosa de Alberto. El CI usa `macos-latest`: hay que comprobar qué Xcode trae.
- **El SDK 37.1 de Android**, instalado desde Android Studio.

## Preguntas abiertas

- **¿Aguantan Kotlin 2.4.20 las demás dependencias?** gitlive 2.4.0 (Firebase), Koin 4.1.1,
  Compottie 2.1.0, reorderable 3.1.0 y maps-compose. Si alguna no, ¿hay una versión que sí, o hay que
  esperar?
- **¿Hace falta el AGP 9 para el SDK 37.1?** Y si hace falta, ¿qué cambia con él en un proyecto KMP
  con `androidTarget`?
- **`material-icons-extended`** dejó de publicarse con Compose: ¿se queda en la 1.7.3 que ya enlaza,
  o hay sustituto?
- **`ui-backhandler`** se declara a mano con la versión de Compose: ¿sigue existiendo en la 1.13, o el
  `BackHandler` se ha movido (a `navigationevent`)?
- **Navigation 3 de alpha06 a 1.2.0**: ¿qué APIs de `NavDisplay`, `entryDecorators` y las
  transiciones han cambiado? AGENTS.md describe varias cosas que dependen de su comportamiento
  exacto.
- **Los gotchas de AGENTS.md atados a la versión**: el ciclo de vida fijado por Compose, el
  `LocalSystemTheme`, el `update()` de los insets en iOS y la carga de recursos tras sincronizar
  Android Studio. ¿Cuáles siguen siendo ciertos?

## Fuera de alcance

- La entrada de texto nativa de iOS, si la subida no arregla el fallo.
- Retirar el apaño de la spec 023.
- Kotlin 2.5 y el plugin de librería Android para KMP.
- Subir otras dependencias que no lo exija la subida (Firebase, Maps, Koin…), salvo que haga falta.
