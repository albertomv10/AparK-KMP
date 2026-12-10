# Spec: Pedir el tipo al crear un vehículo

- **ID**: 026-vehicle-type-on-create
- **Estado**: Implementada — diseño en [design.md](design.md)
- **Fecha**: 2026-12-10

## Problema / Por qué

La spec 025 propone la fecha de la ITV según las reglas de la DGT, pero solo si sabe dos cosas del
vehículo: **qué tipo es** (coche o moto) y **cuándo se matriculó**. Hoy ninguna de las dos se pide:

- **El tipo** es lo primero del formulario de crear, pero se puede guardar sin elegirlo. Lo único
  obligatorio es el nombre.
- **La fecha de matriculación** está plegada en «Más datos», que al crear empieza cerrado.

Quien da de alta un coche deprisa escribe el nombre y guarda. Después, al añadir la ITV, no hay
propuesta, y además el formulario no dice por qué: el aviso de hoy solo aparece si el tipo ya está
puesto y falta la fecha. Alberto lo vio al probar la spec 025.

## Objetivos

- **Que todo vehículo nuevo tenga tipo**, elegido por quien lo crea, no supuesto por la app.
- **Que la fecha de matriculación esté a la vista al crear**, sin dejar de ser opcional.
- **Que el formulario de la ITV diga qué falta** cuando no puede proponer la fecha, también si lo que
  falta es el tipo.

## No-objetivos

- **Obligar a los vehículos que ya existen** a tener tipo. Siguen funcionando igual.
- **Hacer obligatoria la fecha de matriculación.** No todo el mundo tiene el permiso de circulación a
  mano al crear el vehículo.
- **Que un miembro pueda completar el tipo o la fecha.** Los datos del vehículo siguen siendo cosa del
  dueño (spec 015).
- **Un botón en el formulario de la ITV que lleve a editar el vehículo.** Se descartó: basta con
  decir qué falta.

## Historias de usuario

- Como quien da de alta un vehículo, quiero que la app me pida lo que necesita para ayudarme después,
  sin que el alta deje de ser rápida.
- Como quien añade la ITV de un vehículo antiguo, quiero saber por qué no me propone la fecha y qué
  hay que completar para que lo haga.

## Criterios de aceptación

**Crear un vehículo**

1. **Dado** el formulario de crear un vehículo, **cuando** se abre, **entonces** ningún tipo está
   marcado, y el campo dice que es obligatorio.
2. **Dado** ese formulario sin tipo elegido, **cuando** pulso «Guardar», **entonces** no se guarda, y
   el tipo se marca como error con un texto que dice que hay que elegirlo. Si además falta el nombre,
   se marcan los dos a la vez.
3. **Dado** el tipo marcado como error, **cuando** elijo uno, **entonces** el error desaparece.
4. **Dado** un tipo elegido al crear, **cuando** vuelvo a tocarlo, **entonces** sigue elegido: no se
   puede dejar el tipo vacío tocando el que ya está.
5. **Dado** el formulario de crear, **cuando** lo miro sin desplegar «Más datos», **entonces** veo la
   fecha de matriculación debajo de la matrícula. Sigue siendo opcional, y ya no aparece dentro de
   «Más datos».
6. **Dado** un vehículo creado con tipo y fecha de matriculación, **cuando** añado su ITV,
   **entonces** la fecha propuesta ya viene escrita, como en la spec 025.

**Editar un vehículo**

7. **Dado** un vehículo que ya tiene tipo, **cuando** lo edito, **entonces** puedo cambiar de tipo,
   pero no dejarlo sin ninguno.
8. **Dado** un vehículo antiguo sin tipo, **cuando** lo edito, **entonces** puedo elegirle uno, y
   también guardarlo sin elegir ninguno: el tipo solo es obligatorio si el vehículo ya lo tenía.

**La ITV sin datos**

9. **Dado** un vehículo sin tipo, **cuando** añado su ITV, **entonces** el formulario dice que, con
   el tipo y la fecha de matriculación en los datos del vehículo, la app propondría la fecha.
10. **Dado** un coche o una moto sin fecha de matriculación, **cuando** añado su ITV, **entonces**
    sale el aviso que ya existe, el que pide la fecha de matriculación.
11. **Dado** una furgoneta, una autocaravana u «Otro», **cuando** añado su ITV, **entonces** no sale
    ningún aviso, porque la app no propone la fecha para esos tipos (spec 025).

**Compatibilidad**

12. **Dado** alguien con la versión 1.2.0, **cuando** crea un vehículo sin tipo, **entonces** se
    guarda igual que hoy: las reglas de Firestore no exigen el tipo.
13. **Dado** el formulario en inglés y en francés, **cuando** lo miro, **entonces** los textos nuevos
    están traducidos.

## Preguntas abiertas

Cerradas en el [diseño](design.md):

- **Editar un vehículo antiguo sin tipo**: se deja guardar sin tipo (criterio 8). Así, cambiar la
  matrícula no exige nada más, y un vehículo con tipo nunca lo pierde.
- **Cómo se ve que el tipo es obligatorio**: con un texto bajo los chips que dice para qué sirve, y que
  pasa a error si se intenta guardar sin tipo.
- **La fecha de matriculación al editar**: va debajo de la matrícula, igual que al crear.

## Fuera de alcance

- **Exigir el tipo en las reglas de Firestore.** Rompería a quien todavía tenga la 1.2.0. Podría
  hacerse cuando ninguna versión vieja siga en uso.
- **Pedir el tipo al unirse a un vehículo con un código.** Quien se une no crea nada, y no puede
  editar los datos.
- **Deducir el tipo de la marca y el modelo.** El catálogo tiene marcas que hacen coches y motos.
