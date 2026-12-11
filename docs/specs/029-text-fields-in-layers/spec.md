# Spec: Los campos de texto de hojas y diálogos, en iOS

- **ID**: 029-text-fields-in-layers
- **Estado**: Implementada — diseño en [design.md](design.md)
- **Fecha**: 2026-12-11

## Problema / Por qué

En iOS, **escribiendo rápido** en algunos campos de texto, las letras se descolocan: una se queda a la
derecha del cursor, otra se pierde, aparece un espacio que nadie ha escrito.

Alberto lo ha acotado en su iPhone:

- **Falla** en los campos que están dentro de una **hoja inferior** (`ModalBottomSheet`): reportar
  una incidencia, el formulario de un vencimiento y el de una intervención de mantenimiento. Y en el
  **diálogo** de cambiar el nombre, en *Cuenta*.
- **No falla** en los de una **pantalla completa**: entrar, registrarse, añadir o editar un vehículo,
  cambiar el email.

Lo que separa los dos grupos: en iOS, Compose monta cada hoja y cada diálogo en una **capa aparte**,
encima de la pantalla. En todos estos campos el texto no vive en el campo: va al ViewModel y vuelve
por la pantalla, que se lo pasa a la capa. En una pantalla completa esa vuelta es corta y no se nota;
hasta una capa aparte es más larga, y el teclado de iOS —que manda varias llamadas por tecla: la
letra, el corrector, la predicción— alcanza a mandar la siguiente mientras el campo aún tiene el texto
de antes.

Esto corrige lo que se creyó el 2026-12-10: **no pasa en todos los campos**, y no hace falta subir
Compose Multiplatform para arreglarlo (la [spec 028](../028-compose-upgrade/spec.md), aplazada).
Recoger el estado con `Dispatchers.Main.immediate` no lo arregló porque aceleraba el tramo del
ViewModel a la pantalla, no el de la pantalla a la capa.

## Objetivos

- Que en las hojas y los diálogos se pueda escribir rápido en iOS sin que se descoloque nada.
- Que el texto viva **en el campo**, dentro de su capa, y el ViewModel se entere de cada cambio, en
  lugar de que el campo espere a que el ViewModel se lo devuelva.
- Una sola pieza común para todos esos campos, de modo que un campo nuevo en una hoja no repita el
  fallo.
- Corregir lo que la documentación dice del fallo: que pasa en todos los campos y que lo arregla subir
  Compose.

## No-objetivos

- Cambiar los campos de las pantallas completas: funcionan.
- Subir Compose Multiplatform o activar la entrada de texto nativa de iOS.
- Cambiar cómo se ven o cómo se validan los formularios: los mismos topes, los mismos contadores, los
  mismos errores.

## Historias de usuario

- Como persona que usa la app en el iPhone, quiero escribir rápido la nota de una incidencia, el
  taller de una revisión o mi nombre sin tener que corregir letras que no he tecleado.

## Criterios de aceptación

1. **Dado** el iPhone de Alberto, **cuando** escribe rápido en cada uno de estos campos, **entonces**
   el texto sale tal como lo ha tecleado:
   - incidencias: el nombre de una «Otra» y la nota;
   - vencimientos: el nombre de uno «Otro», los kilómetros de la revisión y la nota;
   - mantenimiento: el nombre de uno «Otro», los kilómetros, el coste, el taller y la nota;
   - *Cuenta*: el nombre.
2. **Dado** cualquiera de esos campos, **cuando** se escribe más de su tope, **entonces** se corta en
   el tope y el contador lo dice, como hoy. **Y** en los kilómetros solo entran cifras.
3. **Dado** un formulario abierto para editar, o el de mantenimiento abierto desde «Hecho» con el tipo
   y la fecha puestos, **cuando** se abre, **entonces** cada campo trae su valor, como hoy.
4. **Dado** un formulario con texto, **cuando** se guarda, **entonces** se guarda exactamente lo que se
   ve en el campo, incluido lo último que se tecleó justo antes de pulsar «Guardar».
5. **Dado** un campo con el cursor en medio del texto, **cuando** se escribe o se borra ahí,
   **entonces** el cursor se queda donde estaba, sin saltar al final.
6. **Dada** la app en Android, **cuando** se usan esos mismos formularios, **entonces** funcionan
   igual que antes.

## Preguntas abiertas

- **¿Estado local (`remember` de un `TextFieldValue`) o la API nueva de campos con estado
  (`TextFieldState`)?** La segunda es la que recomienda Google, pero en la versión de Compose que
  enlaza iOS es más nueva y tiene sus propios arreglos pendientes. A decidir en el diseño.
- **¿Qué pasa si el ViewModel cambia el texto por su cuenta** con el formulario abierto, por ejemplo
  al cambiar de tipo? Hay que ver si hoy ocurre en algún caso.
- **Los topes y el filtro de cifras** viven hoy en los ViewModels: ¿se aplican también en el campo, o
  se mueven ahí?

## Fuera de alcance

- La subida de Compose Multiplatform, que sigue aplazada ([spec 028](../028-compose-upgrade/spec.md)).
- Campos que hoy no existen en hojas o diálogos.
