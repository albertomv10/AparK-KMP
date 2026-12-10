# Spec: El historial de mantenimiento de un vehículo

- **ID**: 027-maintenance-history
- **Estado**: Implementada — diseño en [design.md](design.md)
- **Fecha**: 2026-12-10

## Problema / Por qué

La spec 025 recuerda **cuándo toca** la ITV o la revisión, pero no guarda **qué se hizo**. Cuando el
taller pregunta cuándo se cambió el aceite, o cuántos kilómetros tenía el coche en la última
revisión, nadie lo sabe. En un coche compartido es peor: lo llevó al taller otro, y la factura la
tiene él.

Es la 3.3 del [`ROADMAP.md`](../../ROADMAP.md), la última pieza de la fase 3.
[`DATA-MODEL.md`](../../DATA-MODEL.md) ya prevé dónde vive: una subcolección `maintenance` por
vehículo. También dice que **los kilómetros del coche no son un atributo del vehículo**: cambian cada
día, y el último conocido es el de la intervención más reciente.

## Objetivos

- **Cada vehículo guarda sus intervenciones:** qué se hizo, cuándo, con cuántos kilómetros, en qué
  taller, cuánto costó y una nota.
- **Las apunta cualquier miembro,** y todos las ven.
- **No hay que escribir dos veces lo mismo:** al marcar como hecha la ITV o la revisión en
  «Vencimientos», la app ofrece apuntarla en el historial con lo que ya sabe.

## No-objetivos

- **Facturas ni fotos.** Necesitan Firebase Storage, aplazado como la foto de perfil.
- **Estadísticas de gasto:** el total del año o el coste por kilómetro. El coste se guarda para
  poder hacerlas después, pero esta spec no las enseña.
- **Avisos según los kilómetros.** La app no sabe cuántos lleva el coche hoy.
- **Otras monedas.** Todo se guarda en euros.

## Historias de usuario

- Como quien lleva el coche al taller, quiero apuntar qué se hizo, los kilómetros y lo que costó,
  para que los demás lo sepan.
- Como miembro, quiero ver cuándo se cambiaron los neumáticos por última vez sin preguntar a nadie.
- Como quien acaba de pasar la ITV, quiero marcarla como hecha y apuntarla en el historial sin
  volver a escribir la fecha.

## Criterios de aceptación

**El historial de un vehículo**

1. **Dado** el detalle de un vehículo, **cuando** lo miro, **entonces** hay una sección
   «Mantenimiento» con las intervenciones más recientes primero. Cada una dice qué es, cuándo fue, y
   sus kilómetros y su coste si los tiene. Sin ninguna, la sección invita a añadir la primera.
2. **Dado** un vehículo con muchas intervenciones, **cuando** miro el detalle, **entonces** la
   sección enseña solo las más recientes, y un enlace abre el historial completo.
3. **Dado** una intervención, **cuando** la abro, **entonces** veo todos sus datos y quién la apuntó.
   Si esa persona ya no es miembro, no sale su nombre.

**Apuntar una intervención**

4. **Dado** la sección, **cuando** añado una intervención, **entonces** elijo el tipo de una lista
   —revisión, cambio de aceite, neumáticos, frenos, batería, ITV, reparación— u «Otro», con un nombre
   de 1 a 40 caracteres. La fecha viene puesta a hoy, y no puede ser futura.
5. **Dado** el formulario, **cuando** relleno los datos, **entonces** los kilómetros, el coste en
   euros (con céntimos), el taller y la nota son opcionales. Los kilómetros son un entero de 0 a
   2.000.000, el coste va de 0 a 99.999,99 €, el taller tiene hasta 60 caracteres y la nota hasta 280.
6. **Dado** una intervención apuntada, **cuando** la edito o la borro, **entonces** se guarda el
   cambio, y al borrar sale «Deshacer». Lo puede hacer cualquier miembro, no solo quien la apuntó.
7. **Dado** que no tengo conexión, **cuando** apunto, edito o borro una intervención, **entonces** se
   ve al momento, y se sube cuando vuelva la conexión.

**Desde «Vencimientos»**

8. **Dado** la ITV o la revisión de un vehículo, **cuando** la marco como hecha, **entonces** el
   diálogo de «Hecho» trae la casilla «Apuntarlo en el historial», marcada. Al confirmar con ella
   marcada, se abre el formulario del historial con el tipo y la fecha ya puestos, y puedo completar
   los kilómetros, el coste y el taller. «Deshacer» sigue en el aviso, como antes. *(Cambiado en el
   diseño: el aviso solo admite un botón.)*
9. **Dado** el seguro, el impuesto o un vencimiento «Otro», **cuando** lo marco como hecho,
   **entonces** el diálogo no trae la casilla: no son mantenimiento.

**Quién y qué**

10. **Dado** alguien que no es miembro del vehículo, **cuando** intenta leer o escribir su
    historial, **entonces** las reglas de Firestore lo rechazan.
11. **Dado** un vehículo con historial, **cuando** se borra el vehículo, **entonces** su historial se
    borra con él.
12. **Dado** una versión más nueva que añade un tipo de intervención, **cuando** la veo con esta
    versión, **entonces** sale como «Otro», sin cerrarse la app.
13. **Dado** la app en inglés o en francés, **cuando** miro el historial, **entonces** todo está
    traducido, y el coste se escribe en euros con el formato de cada idioma.

## Preguntas abiertas

Cerradas en el [diseño](design.md):

- **En el detalle,** las tres más recientes y «Ver todo (N)».
- **El historial completo** es una pantalla nueva en la pila de *Vehículos*.
- **Los tipos:** revisión, cambio de aceite, neumáticos, frenos, batería, ITV y reparación, más «Otro».
  Los filtros y el aire acondicionado caben en «Otro» o en la revisión.
- **El último kilometraje conocido** sale en «Datos», sacado del historial.
- **Se lee la subcolección entera** y se ordena en el móvil: son pocas al año.

## Fuera de alcance

- **Ver el historial en «Pendiente» o en la chapita.** No avisa de nada.
- **Importar el historial** de un taller o de otra app.
- **Exportar el historial** a PDF o a una hoja de cálculo. Puede ser útil al vender el coche, pero
  más adelante.
