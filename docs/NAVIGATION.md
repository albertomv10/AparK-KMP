# Navegación y arquitectura de información

Dónde vive cada pantalla, y por qué. Es la pregunta que se repite en cada spec, igual que
[`DATA-MODEL.md`](DATA-MODEL.md) responde a dónde van los datos nuevos.

---

## El principio

AparK tiene **dos modos de uso muy distintos**, y mezclarlos es lo que hace que una app se sienta
torpe:

| | Cuándo | Qué exige |
|---|---|---|
| **Diario, diez segundos** | *¿dónde está el coche?* · *acabo de aparcar* | Instantáneo, sin navegar |
| **Ocasional, de gestión** | reportar que hay que lavarlo, mirar la ITV, añadir a alguien, cambiar el tema | Puede costar dos toques |

**Todo lo que traen las fases 2 y 3 es del segundo tipo.** Si acaba en la Home, estropea el primero,
que es lo que la gente hace a diario. De ahí sale la estructura entera.

---

## El mapa de la app

```
Mapa ─────────── dónde están · aparcar
  mapa + carrusel + «Aparcar <vehículo>»
  tarjeta: iconos de lo que tiene pendiente
  └── + Añadir vehículo  (crear · unirse con código)

Vehículos ────── cómo están · gestionar
  PENDIENTE de todos, arriba               chapita: pendientes totales
  lista con el ESTADO de cada uno · ordenar
  └── Detalle del vehículo
       ├── Datos · Miembros (⋯ → Denunciar, spec 037) · Compartir
       ├── Incidencias
       ├── Vencimientos  (spec 025)
       ├── Mantenimiento  (spec 027): las 3 últimas
       │    └── Historial de mantenimiento: todo, por año
       └── Ubicación predeterminada  (en «Dónde está», spec 024)

Cuenta ───────── quién eres · cómo se comporta
  foto · nombre · email
  Notificaciones · Tema · Idioma
  Acerca de: normas de uso y política de privacidad (en el navegador) · Licencias  (specs 034 y 037)
  Cerrar sesión · Eliminar cuenta
```

---

## La regla que mantiene «Mapa» y «Vehículos» separados

> **El carrusel muestra *dónde está*. La lista muestra *cómo está*.**

Es la línea que impide que la segunda pestaña sea un duplicado de la primera, y hay que respetarla
a rajatabla. Una fila de la lista enseña lo que el mapa no puede:

```
Tiguan   5777GTJ      2 incidencias abiertas · ITV en 23 días
```

**Criterio para juzgarla cuando exista**: si acaba mostrando lo mismo que el carrusel, es redundante
y hay que quitarla.

El motivo de fondo es que la app es **compartida**. Su valor no es solo saber dónde está el coche,
sino que todos sepan **qué le pasa**. Una chapita con los pendientes es lo que convierte eso en algo
que se ve sin buscarlo — y eso el mapa no lo da.

**Hasta que llegaron las incidencias, la pestaña aportaba poco**, y se asumió: lo único que solo se
hacía ahí era ordenar ([spec 016](specs/016-vehicle-cards/spec.md)). No se le inventaron funciones
para justificarla. Desde la [spec 020](specs/020-pending-incidents/spec.md) se justifica con lo que se
describe a continuación.

### Cómo se verán los pendientes (decidido para la fase 3)

> **Estado, 2026-11-26**: las incidencias ya se ven así, desde la
> [spec 020](specs/020-pending-incidents/spec.md), con tres diferencias con lo que sigue:
> - **las filas de los vehículos no llevan iconos**: lo pendiente ya está encima, y repetirlo en cada
>   fila no aportaba;
> - **«Pendiente» no dice quién reportó cada cosa**, solo el vehículo y cuándo. El nombre exigiría
>   llamar a `getVehicleMembers` por cada vehículo al entrar en la pestaña; se ve en el detalle;
> - **la pestaña sigue llamándose *Vehículos***: es la lista de vehículos, con lo pendiente encima.
>
> Los vencimientos (la ITV) todavía no existen; cuando existan, entrarán en la misma sección y en la
> misma esquina de la tarjeta.

Lo que sigue se decidió antes de que existieran las incidencias, para que la spec que las
construyera partiera de aquí.

**En *Vehículos*, primero lo pendiente de todos y después cada vehículo:**

```
Vehículos                          [Ordenar]
─────────────────────────────────────────────
PENDIENTE
⛽  Furgoneta · Sin gasolina       Edu · ayer
🧽  Ibiza · Lavar por dentro      tú · hace 2 h
📋  Furgoneta · ITV en 12 días
─────────────────────────────────────────────
🚐  Furgoneta        ⛽ 📋            ›
🚗  Ibiza            🧽               ›
🚗  Coche de Alberto                   ›
```

- **Arriba, lo pendiente de todos los vehículos**, por urgencia: las incidencias abiertas y los
  vencimientos próximos.
- **Sin nada pendiente, la sección se queda en una línea**, «Todo en orden», y la lista sigue debajo:
  la pantalla nunca queda vacía.
- **En la barra de pestañas, la chapita con el total.**

**No va en una pestaña propia.** Una pestaña «Incidencias» junto a *Vehículos* deja cuatro pestañas y
una de ellas redundante, que acabaría quitándose. Convertir *Vehículos* en «Incidencias» lleva a la
misma pantalla con otro nombre, porque necesita la lista de vehículos dentro. El nombre de la pestaña
se decide con las incidencias.

**En la tarjeta del mapa, iconos por tipo en la esquina de arriba a la derecha**:

> **Estado, 2026-11-26**: la [spec 022](specs/022-vehicle-card-layout/spec.md) los bajó a la segunda
> fila, junto a cuándo y quién lo aparcó. En la primera cortaban el nombre. La tarjeta tiene ahora
> una fila para cada cosa: quién es, cómo está y qué haces; y sin flecha.

- **Un icono por tipo de pendiente, no por incidencia**: dos incidencias de limpieza son una sola 🧽.
- **Como mucho tres, y después «+N»**, para no comerse el nombre.
- **Iconos y no un número.** Un número obliga a abrir el detalle para saber si importa; «⛽» lo dice
  sin tocar nada, que es lo que se quiere saber antes de coger el coche.
- **La ITV no es una incidencia**, es un recordatorio (`reminders`, `kind: "itv"`), pero sale en la
  misma esquina cuando su fecha está cerca.
- **Los tipos de incidencia serán una lista cerrada** con códigos, como las de la spec 015, y cada
  código tendrá su icono.
- **Esa esquina queda libre desde la spec 016**, que quita de ahí la papelera, para que los iconos no
  obliguen a rehacer la tarjeta.

**El coste**: pintar los tipos exige saber de qué tipo es cada incidencia abierta, no solo contarlas,
así que el `count()` de [`DATA-MODEL.md`](DATA-MODEL.md) §5 no basta. La spec 020 abre una escucha
por vehículo —la misma consulta que el detalle, que el SDK de Firestore comparte— y de ahí salen la
sección, los iconos y la chapita.

---

## Cómo crece el detalle del vehículo

Hoy es un nombre y un botón de compartir. Va a acumular datos, miembros, incidencias, mantenimiento,
ITV y ubicaciones, que es demasiado para una pantalla.

**Cada área empieza como una fila de resumen y gana su propia subpantalla cuando tiene contenido.**

```
Tiguan · 5777GTJ
──────────────────────────────
Estado          2 incidencias  ›
Vencimientos    ITV en 23 días ›
Miembros        Edu, Mari, tú  ›
Mantenimiento   3 registros    ›
Ubicaciones     Garaje         ›
──────────────────────────────
Editar · Compartir · Eliminar
```

Así cada fase añade su sección sin rediseñar nada, y una sección vacía simplemente no se muestra.

> **Así lo hizo el mantenimiento** ([spec 027](specs/027-maintenance-history/spec.md)): la sección del
> detalle enseñaba las tres intervenciones más recientes, y «Ver todo (N)» abría
> `Destiny.MaintenanceHistory`.
>
> **El rediseño lo ordenó en secciones** ([spec 031](specs/031-redesign/spec.md)): el detalle es un
> resumen —mini mapa, matrícula, quién aparcó y tres mosaicos— y un selector con cuatro secciones:
> *Estado* (vencimientos e incidencias), *Historial* (todo el mantenimiento, por años), *Datos*
> (ubicación predeterminada y ficha) y *Miembros*. `MaintenanceHistory` desapareció: el historial
> completo está en su sección. La sección elegida se guarda con `rememberSaveable`; el ViewModel no
> sabe de ella.

---

## Qué pantallas no llevan pestañas

La barra acompaña a **las raíces de las pestañas** —el mapa, la lista de vehículos y la cuenta—. Se
oculta en lo que es **una tarea de pantalla completa**, con principio y fin, y en el detalle de un
vehículo:

- Splash, bienvenida, entrada, login, registro, verificación de email, recuperar contraseña
- Añadir y editar vehículo, su ubicación predeterminada; cambiar email o contraseña, eliminar la cuenta
- Las licencias y el texto de cada una
- **El detalle del vehículo**, del que se sale siempre con atrás

El detalle llevó la barra hasta la 2.0.0, con la idea de que quitarla daba sensación de haberse salido
de la app. En la práctica, abrir un vehículo desde el mapa y otro desde *Vehículos* dejaba dos
detalles abiertos, uno en cada pestaña, y la barra saltaba de uno a otro sin enseñar nunca el mapa ni
la lista. Sin barra no queda ningún detalle abierto detrás de otra pestaña.

Con barra o sin ella, **lo de abajo es del shell**: toda pantalla que vive dentro de `TabShell` pasa
`TabShellDefaults.contentWindowInsets` a su `Scaffold`, que pide solo los márgenes de arriba y de los
lados. Sin eso, en iPhone, cambiar de tema le hace reservar otra vez el indicador de inicio y el
contenido sube 34 pt ([spec 023](specs/023-tab-insets-after-theme-change/spec.md)).

---

## Decisiones tomadas, y lo que cuestan

**Tres pestañas y no dos.** Dos obligaría a meter la gestión detrás del mapa, y las incidencias no
tendrían dónde verse de un vistazo. El coste es una pestaña que, hasta que lleguen las fases 2 y 3,
será sobria.

**Cuenta es una sola pantalla**, no «Cuenta → Ajustes». Para cinco o seis ajustes, una pantalla
intermedia es ceremonia. *Notificaciones* sí abrirá su propia subpantalla cuando tenga varios
interruptores. Si los ajustes crecen mucho, se separa entonces.

**Fuera el menú de tres puntos de la Home.** Tenía el cierre de sesión, que es una acción de cuenta
y no de mapa. Se elimina entero en lugar de dejarlo vacío; si algún día aparece una opción que sí
sea del mapa —tipo satélite, por ejemplo— se reintroduce con sentido.

**Añadir vehículo se llega desde los dos sitios**: la tarjeta «+» del carrusel, que ya existe y es
donde se descubre, y la lista de *Vehículos*. Unirse con un código sigue siendo una pestaña dentro
de esa pantalla.

---

## Lo que esto deja fuera a propósito

- **Una pestaña de «Pendientes»** que agregue incidencias y vencimientos de todos los vehículos.
  Tentador, pero con dos o cuatro coches es trocear de más: la chapita en *Vehículos* y los
  pendientes arriba de esa lista cubren lo mismo con una pestaña menos. Ver
  [Cómo se verán los pendientes](#cómo-se-verán-los-pendientes-decidido-para-la-fase-3).
- **Un cajón lateral.** No hay suficientes secciones para justificarlo, y compite con las pestañas.
- **Buscar.** Con un puñado de vehículos no hay nada que buscar.

Estas tres se reconsideran si algún día un usuario tiene diez vehículos, no antes.

---

## El acceso, desde la spec 031

```
Splash ─┬─ con sesión y el email verificado ─────────────► Tabs
        ├─ sin sesión, primera vez en este móvil ─► Welcome ─┐
        └─ sin sesión, ya visto ─────────────────────────────┴─► Entry ─┬─► Register
                                                                        └─► Login
```

- **Welcome** es el carrusel de tres pasos. «Saltar» y «Empezar» guardan `welcome_seen` en el DataStore
  —del móvil, no de la cuenta— y llevan a la entrada.
- **Entry** queda sola en la pila de fuera: al salir del carrusel y al cerrar sesión (`goToEntry`).
  Desde ella se apila Login o Register, y pasar de uno a otro sustituye, no apila.
- **Las normas de uso** ([spec 037](specs/037-content-safety/spec.md)) no son un destino: son una puerta dentro de
  `Tabs`, que es el único sitio por el que pasan todas las formas de entrar y quien ya tenía la sesión abierta.
  Mientras la cuenta no las acepta, ocupan la pantalla en lugar de las pestañas, y las pilas ya existen debajo: el
  vehículo de un aviso tocado espera ahí y se abre al aceptar.
- **«Usar otro email»** en la verificación cierra la sesión y deja Entry → Login, para que atrás no
  vuelva a la verificación.

