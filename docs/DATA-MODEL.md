# Modelo de datos — diseño objetivo

Este documento describe **a dónde va** el modelo de datos de AparK, no dónde está hoy. Está
escrito como se diseñaría de cero sabiendo todo lo que la app va a necesitar
(ver [ROADMAP.md](ROADMAP.md)), para que cada spec que llegue pueda comprobar contra qué encaja.

---

## 1. El método

Diseñar para Firestore **no** es diseñar para SQL y luego traducir. El orden correcto es:

```
1. Modelo conceptual        entidades y relaciones (esto sí es igual que en SQL)
2. Patrones de acceso       qué lee y escribe cada pantalla, con qué frecuencia
3. Disposición              colecciones y subcolecciones, derivadas del paso 2
4. Desnormalización         solo la que exija un patrón concreto del paso 2
5. Reglas                   a la vez que el modelo, porque lo restringen
6. Índices                  comprobar que cada consulta del paso 2 tiene uno
```

En SQL modelas el dominio y luego consultas como quieras. **En Firestore diseñas alrededor de las
consultas**, porque el motor solo sabe hacer lo que el índice le permite y la regla le autoriza.

### Las dos leyes que lo gobiernan todo

1. **Las reglas no hacen joins.** Todo campo por el que necesites autorizar tiene que estar en el
   propio documento. Comprobar el padre es posible con `get()`, pero **cuesta una lectura
   facturada** por evaluación.
2. **Una consulta se acepta solo si sus filtros demuestran por sí solos que es segura.** No basta
   con que el resultado fuese legal: Firestore lo verifica *antes* de ejecutarla.

De la ley 1 sale `memberIds`. De la ley 2 sale que la lista de vehículos se obtenga con
`array-contains` y no con una lista de ids guardada aparte.

---

## 2. Modelo conceptual

```mermaid
erDiagram
    USER  ||--o{ DEVICE      : "registra"
    USER  }o--o{ VEHICLE     : "es miembro de"
    VEHICLE ||--o{ INCIDENT    : "acumula"
    VEHICLE ||--o{ MAINTENANCE : "registra"
    VEHICLE ||--o{ REMINDER    : "vence"
    VEHICLE ||--o{ PLACE       : "aparca en"
    VEHICLE ||--o| LOCATION    : "está en"
    VEHICLE ||--o{ INVITE      : "se comparte con"
```

La relación que manda es **usuario ↔ vehículo, de muchos a muchos**. Todo lo demás cuelga del
vehículo. No existe (todavía) el concepto de *hogar* o *grupo*: ver la sección 7.

---

## 3. Patrones de acceso

Este es el paso que decide el diseño. **Cliente:**

| # | Patrón | Frecuencia | Tiempo real |
|---|--------|-----------|-------------|
| R1 | Mis vehículos, en mi orden, con su ubicación actual | cada arranque | **sí** |
| R2 | Detalle de un vehículo | media | sí |
| R3 | Incidencias abiertas de un vehículo | media | sí |
| R4 | Incidencias abiertas de **todos** mis vehículos | baja | no |
| R5 | Historial de mantenimiento de un vehículo | baja | no |
| R6 | Próximos vencimientos (ITV) de mis vehículos | baja | **sí** desde la spec 025: «Pendiente» y la chapita |
| R7 | Miembros de un vehículo | baja | no |
| R8 | Ubicaciones predeterminadas de un vehículo | baja | no |
| W1 | **Aparcar** (escribir ubicación actual) | **la más frecuente** | — |
| W2 | Reportar / resolver una incidencia | media | — |
| W3 | Crear, unirse, salirse, reordenar | baja | — |

**Servidor (Cloud Functions, con Admin SDK):**

| # | Patrón | Disparo |
|---|--------|---------|
| S1 | Cascada al borrar un vehículo | trigger |
| S2 | Notificar al resto cuando alguien aparca | trigger |
| S3 | Notificar cambios de incidencia | trigger |
| S4 | **Buscar vencimientos próximos en todos los vehículos** | programado |
| S5 | Cascada al borrar una cuenta | callable — hecho en la [spec 012](specs/012-delete-account/spec.md) |

> **S4 es el que rompe los diseños ingenuos.** Obliga a una *consulta de grupo de colección* sobre
> `reminders`. Lo que lo hace fácil es que corre con el Admin SDK, que **se salta las reglas**: no
> necesita ninguna desnormalización de seguridad, solo un índice de grupo sobre `dueDate`.
>
> Lección general: **los patrones de servidor tienen restricciones distintas a los de cliente.** No
> desnormalices por seguridad algo que solo va a leer una función.

---

## 4. Disposición

```
users/{uid}
  email, displayName, photoUrl
  settings: { locale, theme, notifications: { parked, incidents, reminders } }
  vehicleOrder: [vehicleId]           # SOLO pista de ordenación, jamás la fuente de la lista
  createdAt, updatedAt, schemaVersion

users/{uid}/devices/{deviceId}        # CONSTRUIDO en la spec 033, así:
  token, platform, language           # deviceId = la instalación (UUID en DataStore): idempotente
  updatedAt, expiresAt                # TTL a 60 días; la app lo renueva cada 7
                                      # y en users/{uid}: notifications {parking, regulated (spec 035), incidentOpened,
                                      # incidentResolved, dueDates} y mutedVehicles, sin el mapa settings;
                                      # y terms {version, acceptedAt}, las normas aceptadas (spec 037)

vehicles/{vehicleId}
  name, licensePlate
  type, powertrain, fuel, make, model, color, emissionsLabel   # ver §9: qué entra, cuándo y cómo
  avatar                              # CONSTRUIDO en la spec 036: un código, o "" para el del tipo (§9)
  ownerId                             # quién puede borrar y compartir
  memberIds: [uid]                    # para CONSULTAR y para las REGLAS
  members: { uid: { role, displayName, joinedAt } }   # para PINTAR sin leer N usuarios
  currentLocation: {
    lat, lng, at, by: { uid, displayName },
    placeId?, placeName?, source: "gps" | "manual" | "place"
  }
  createdAt, updatedAt, createdBy, schemaVersion

vehicles/{vehicleId}/incidents/{incidentId}        # CONSTRUIDO en la spec 019, así:
  type                                # uno de los 16 tipos, o "custom"; la categoría no se guarda
  title                               # "" salvo en "custom": su nombre, de 1 a 40
  note                                # "" o hasta 280
  status: "open" | "resolved"
  reportedBy                          # solo el uid: el nombre sale de los miembros
  createdAt                           # hora del servidor
  resolvedBy?, resolvedAt?, expiresAt?   # solo resueltas; expiresAt = +30 días, campo de la TTL

vehicles/{vehicleId}/maintenance/{recordId}     # CONSTRUIDO en la spec 027, así:
  type                                # service · oil · tyres · brakes · battery · itv · repair · custom
  title                               # "" salvo en "custom": su nombre, de 1 a 40
  date                                # "AAAA-MM-DD", el día que se hizo, como las fechas de la 025
  km?                                 # entero, 0 a 2.000.000; no está si no se pone
  costCents?                          # céntimos de euro, entero, hasta 9.999.999; no está si no se pone
  workshop                            # "" o hasta 60
  note                                # "" o hasta 280
  createdBy                           # uid de quien lo apuntó, o "" (ver «Deshacer» en la spec 027)
  createdAt, updatedAt                # hora del servidor

vehicles/{vehicleId}/reminders/{reminderId}      # CONSTRUIDO en la spec 025, así:
  kind: "itv" | "service" | "insurance" | "tax" | "custom"
                                      # en los fijos, el id del documento ES el tipo: uno de cada
  title                               # "" salvo en "custom": su nombre, de 1 a 40
  dueDate                             # "AAAA-MM-DD", un día sin hora — índice de grupo, lo usará S4
  dueKm?                              # solo en "service", entero; no está si no se pone
  note                                # "" o hasta 280
  lastDoneDate                        # "" o "AAAA-MM-DD"
  createdAt, updatedAt                # hora del servidor; sin autor: «Deshacer» un borrado lo recrea

vehicles/{vehicleId}/places/{placeId}   # APLAZADA: la spec 024 guarda una sola, dentro del vehículo
  label, icon: "garage" | "home" | "work" | "other"
  lat, lng
  createdBy, createdAt, updatedAt, schemaVersion

invites/{code}                        # el cliente no lo toca: solo Cloud Functions
  vehicleId, createdBy, createdAt, expiresAt, usedBy?, usedAt?
                                      # los no usados se borran cuando alguien deja el vehículo (spec 037)

reports/{reportId}                    # CONSTRUIDO en la spec 037: solo lo escribe la función reportMember
  reason, comment                     # uno de 7 códigos; "" o hasta 280
  reporterId, reporterEmail           # quién denuncia, y dónde contestarle
  reportedId, reportedName            # a quién
  vehicleId, vehicleName, placeName   # los nombres, los de ese momento
  createdAt, expiresAt                # TTL a 90 días
```

---

> **Estado, 2026-11-27 — la ubicación predeterminada (R8, spec 024)**: no es la subcolección `places`
> de arriba, sino **una sola por vehículo, dentro del propio documento**: `defaultPlace: {name,
> latitude, longitude}`, que puede poner cualquier miembro. Aparcar en ella deja
> `lastLocation.atDefaultPlace: true`, una marca y no una copia del nombre: con la ubicación en el
> mismo documento, el nombre ya está a mano, y renombrarla se ve al momento. Una versión anterior que
> aparca reescribe `lastLocation` entero y la marca se va con él. Si algún día hacen falta varias, se
> pasa a `places`.

> **Estado, 2026-12-15 — el aparcamiento regulado (spec 030)**: `lastLocation.regulatedUntil`, el
> instante en que termina, en milisegundos desde la época; ausente o `null` si no hay. Es un instante
> y no un día, al revés que los vencimientos. Vive dentro de `lastLocation` para que volver a aparcar,
> que lo reescribe entero, lo borre solo; una 1.4 que aparca también lo borra. Cualquier miembro puede
> ponerlo, por una rama de reglas que solo deja cambiar ese campo. Los avisos de ese móvil no están en Firestore:
> cada uno guarda los suyos. Desde la **spec 035** va con `lastLocation.regulatedBy`, el uid de quien puso
> la hora, que puede no ser quien aparcó: el servidor avisa 5 minutos antes a los demás, y a esa persona no.
> Se escribe y se borra junto con la hora, y las reglas solo dejan poner el uid propio.

> **Estado, 2026-12-31 — las denuncias (spec 037)**: `reports` es una colección raíz y no cuelga del vehículo ni de la
> persona, porque tiene que sobrevivir a los dos: borrar un vehículo borra sus subcolecciones, y eliminar una cuenta,
> sus datos. Nadie la lee desde la app, ni quien denuncia. Lleva **copias** de los nombres, al revés que las
> incidencias, porque aquí importa cómo se llamaban entonces; y no copia las notas, la ubicación ni la matrícula.
> `users.terms` se valida solo cuando cambia, y las reglas no exigen tenerlo: la 2.3.0 no lo escribe.

## 5. Las decisiones, y por qué

### 1. La pertenencia se guarda **dos veces**, con dos papeles distintos

`memberIds: [uid]` es un array **para consultar y autorizar**. `members: {uid: {...}}` es un mapa
**para pintar**. Parece duplicación y no lo es: son dos patrones de acceso distintos.

- Sin el array no hay `array-contains`, y sin `array-contains` no hay consulta segura (ley 2).
- Sin el mapa, pintar "aparcado por Marta" exige **una lectura por miembro**. Con él, la tarjeta se
  dibuja con el documento que ya tienes.

El precio es mantener los dos sincronizados, y por eso (decisión 3) los escribe solo el servidor.

> **Estado, 2026-11-24**: el mapa `members` **sigue sin existir**. La primera pantalla que enseña
> miembros, la [spec 014](specs/014-vehicle-detail-members/design.md), los pide a una callable,
> `getVehicleMembers`, que lee los `users` con el Admin SDK. R7 es de frecuencia baja y no necesita
> tiempo real, y el mapa habría pedido una migración y mantenerlo desde seis sitios. Lo que sí resolvió
> el mapa en su día, «aparcado por Marta» sin leer N usuarios, ya lo hace `lastLocation.user`.

### 2. El orden vive en el usuario, y **no** es la fuente de la lista

`vehicleOrder` es una **pista**. La lista sale de la consulta; los ids que sobran se ignoran y los
vehículos que faltan van al final. Así un id colgante deja de ser un bug y pasa a ser ruido.

Es la lección de [spec 008](specs/008-vehicle-membership-model/spec.md), y merece enunciarse como
regla general: **un dato derivable no debe ser también la fuente de la verdad.**

### 3. Los datos de autorización los escribe el servidor, nunca el cliente

`ownerId`, `memberIds` y `members` son **datos de seguridad**. Un cliente que pueda escribirlos
puede meter o sacar a gente. Las reglas los deniegan y las mutaciones van por callables
(`joinVehicleWithCode`, `leaveVehicle`, `transferOwnership`).

Regla general: **si un campo decide quién puede leer algo, no puede escribirlo quien es leído.**

### 4. Las subcolecciones llevan `vehicleId` aunque sea redundante

Cuesta nada y es la puerta a las consultas de grupo de colección (R4, S4). Sin él, el día que
quieras "todas las incidencias abiertas" tienes que reescribir documentos existentes.

**Pero no se desnormaliza `memberIds` en los hijos todavía.** Haría falta solo para que R4 fuese
*una* consulta desde el cliente, y obliga a una función que reescriba todos los hijos cada vez que
alguien entra o sale. Con ≤10 vehículos, R4 se resuelve con N consultas pequeñas.

> Principio: **paga la desnormalización cuando exista la consulta, no cuando la imagines.**

### 5. Contadores: primero `count()`, y solo después desnormalizar

Para la chapita de "3 incidencias abiertas", la respuesta por defecto es la **consulta de
agregación** `count()`: siempre correcta, sin nada que mantener. Un contador desnormalizado en el
vehículo se lee gratis, pero **es un pasivo de consistencia** — se desincroniza y hay que
repararlo. Solo se justifica si acaba en la ruta caliente y medida.

### 6. La ubicación actual va **incrustada**, y minimizada

R1 tiene que pintar la tarjeta con lo que ya ha leído: si la ubicación fuese otro documento, cada
arranque costaría el doble de lecturas. Va dentro del vehículo.

Ahora bien, **incrustada no quiere decir entera**: `by` guarda `{uid, displayName}` y nada más. Hoy
se guarda el objeto `User` completo, `userVehicles` incluido, lo que filtra a los demás miembros la
lista de ids de tus otros vehículos.

> Principio: **una copia desnormalizada guarda lo que la pantalla pinta, no el objeto de origen.**

El historial (`parkingEvents`) es otra cosa y llega cuando haya una pantalla que lo pida.

### 7. IDs deterministas donde exista clave natural

`users/{uid}` ya lo hace. `devices/{deviceId}` también debe: si el id sale del token o del
installation id, registrar el dispositivo es **idempotente** y no genera duplicados al reintentar.
Auto-id solo cuando no hay clave natural (vehículos, incidencias).

### 8. Campos comunes en todo documento

`createdAt`, `updatedAt`, `createdBy` y **`schemaVersion`**. El último es el que la gente omite y el
que permite migrar por partes: un cliente viejo puede detectar un documento que no entiende, y una
migración puede avanzar por lotes sabiendo qué le falta por tocar.

---

## 6. Reglas e índices

### Reglas

Sobre el propio vehículo no hace falta leer nada — el campo está en el documento:

```
allow read: if request.auth.uid in resource.data.memberIds;
```

Sobre las subcolecciones hay que mirar al padre, y **cada `get()` es una lectura facturada**
(cacheada dentro de una misma petición):

```
function isMember(vid) {
  return request.auth != null
      && request.auth.uid in get(/databases/$(database)/documents/vehicles/$(vid)).data.memberIds;
}
```

Se acepta ese coste a esta escala. La alternativa —copiar `memberIds` en cada hijo— se compra
cuando duela, no antes (decisión 4).

### Índices

| Patrón | Índice |
|--------|--------|
| R1 `vehicles where memberIds array-contains uid` | automático de campo único |
| R3 ~~`incidents where status == open order by createdAt`~~ | **ninguno**: la spec 019 escucha la subcolección entera y separa abiertas y resueltas en el móvil. La TTL de las resueltas la mantiene pequeña |
| R5 `maintenance` de un vehículo | **ninguno**: la spec 027 escucha la subcolección entera y la ordena en el móvil, por `date` y luego `createdAt`. Un coche tiene pocas intervenciones al año |
| S4 `collectionGroup(reminders) where dueDate <= X` | **grupo de colección** sobre `dueDate`: creado en la spec 025 (`fieldOverrides`), y usado por la spec 033 como `dueDate in [hoy+7, hoy+1, ayer]`. Funciona igual con fechas en texto `AAAA-MM-DD`, que se ordenan como las fechas |
| `collectionGroup(devices) where token == X` | **grupo de colección** sobre `token`, spec 033: `claimDeviceToken` quita un token a la cuenta que lo tenía antes |
| R6 `reminders` de cada vehículo | **ninguno**: la spec 025 escucha la subcolección entera por vehículo, como las incidencias |
| R4 ~~`collectionGroup(incidents) …`~~ | **ninguno**: la spec 020 abre una escucha de la subcolección entera por vehículo, la misma que el detalle, y no usa `count()`. El SDK comparte las escuchas de una misma consulta |

Todos van versionados en `firestore.indexes.json`. Desde la spec 025 están ahí el de `reminders` y
las políticas TTL (`invites` e `incidents`, con `"ttl": true`; y desde la spec 033 `devices` y `notificationLog`, y desde la 037 `reports`): antes vivían solo en la consola, y un
`deploy --force` con el fichero vacío las habría borrado.

---

## 7. Lo que deliberadamente NO se hace

- **No hay entidad `household` / `group`.** Sería el modelado "correcto" para que un garaje se
  comparta entre vehículos, pero implica **un segundo sistema de permisos** en paralelo al de
  vehículos. Las ubicaciones cuelgan del vehículo, y el nombre del sitio se copia dentro de
  `currentLocation` para que la tarjeta lo pinte sin otra lectura. Si algún día aparece el grupo,
  las ubicaciones se mudan y las copias históricas siguen leyéndose bien.
- **No hay `parkingEvents`** hasta que haya pantalla que lo use.
- **No hay contadores desnormalizados** hasta que `count()` se quede corto y esté medido.
- **No hay borrado lógico.** El borrado de un vehículo es real, con cascada en el servidor.

---

## 8. Distancia con lo que hay hoy

| Hoy | Objetivo | Dónde |
|-----|----------|-------|
| `userVehicles` es la fuente de la lista | `memberIds` + `vehicleOrder` como pista | spec 008 |
| `sharedUsers` + `ownerId` | `memberIds` + `members` + `ownerId` | spec 008 |
| Sin marcas de tiempo | `createdAt` / `updatedAt` / `schemaVersion` | spec 008 |
| `lastLocation.user` guarda un `User` entero | `by: {uid, displayName}` | spec 008 |
| `inviteCode` muerto en el vehículo | eliminado | spec 008 |
| Sin metadatos de vehículo (`model` y `color` existen, pero nadie los escribe) | los de §9, cada uno con la función que lo usa | fase 2 y siguientes |
| Sin subcolecciones | `incidents` (hecha, spec 019), `reminders` (hecha, spec 025), `maintenance` (hecha, spec 027), `places` | fase 3 |
| Sin `devices` ni `settings` | `users/{uid}/devices` (id = la instalación, con TTL), y `notifications` y `mutedVehicles` en `users/{uid}`, sin el mapa `settings`; y `notificationLog` para no avisar dos veces | hecho, spec 033 |
| `firestore.indexes.json` vacío | compuestos y de grupo versionados | el primero, y las TTL, en la spec 025 |

---

## 9. Catálogo de atributos del vehículo

> Redactado y decidido el 2026-11-24, antes de la [spec 015](specs/015-vehicle-data/spec.md), que
> lo implementa. Las decisiones están al final, y **lo construido**, después de ellas.

### El criterio

**Un atributo entra con la función que lo usa**, no antes. `Vehicle.model` y `Vehicle.color` existen
desde el principio «por si acaso», y nada los escribe: son el ejemplo de lo que pasa al revés.

Añadir un campo **después** es barato. Firestore no tiene esquema, y un campo opcional entra con su
valor por defecto en el modelo de Kotlin, sin migrar los vehículos que ya existen. Lo caro es
**cambiar la forma** de un dato que ya han rellenado los usuarios: pasar de texto libre a lista
cerrada, por ejemplo. Por eso las listas cerradas se deciden bien la primera vez, y con tres reglas:

1. **Se guarda un código, no un texto**: `diesel`, no «Diésel». La traducción vive en la app, en los
   tres idiomas, y cambiar cómo se muestra no toca los datos.
2. **Un código desconocido se lee como «otro»** —o como sin dato, en las listas que no tienen
   «otro»—, nunca como un error. Si una versión futura añade
   `hydrogen` a una lista, la app de un miembro que no ha actualizado no puede romperse al leerlo. En
   Kotlin eso significa **no deserializar directamente a un `enum`**, que lanza con un valor que no
   conoce: se guarda como `String` y se traduce con un `fromCode()` que tiene su caso por defecto.
3. **Las reglas validan la lista** (`in [...]`) y las longitudes del texto libre, como ya hacen con el
   nombre y la matrícula.

### Los atributos

| Atributo | Dato | Para qué | Quién lo usa | Cuándo |
|---|---|---|---|---|
| `name` | texto, 1–60 | Distinguir los vehículos | Todo | ✅ existe |
| `licensePlate` | texto, ≤ 15 | Identificarlo; lo pide cualquier aparcamiento | Tarjeta, detalle | ✅ existe |
| `type` | lista | Saber de un vistazo qué es: un icono en el mapa y en la tarjeta | Mapa, tarjeta, detalle; más adelante la ITV, que va distinta para motos | **Spec 015** |
| `powertrain` · `fuel` | dos listas | El sistema (combustión, híbrido, eléctrico…) y qué le echas: no dudar al repostar cuando tienes más de un vehículo | Detalle | **Spec 015** |
| `color` | lista | Encontrarlo en un aparcamiento grande, que es para lo que existe la app | Tarjeta, detalle | **Spec 015** (el campo existe, sin uso) |
| `make` · `model` | texto, ≤ 40 | Identificarlo | Detalle | **Spec 015** (`model` existe, sin uso). Se eligen de una lista mientras escribes, o se escriben a mano si no están: ver abajo |
| `avatar` | lista | Reconocer el vehículo sin leer, para no aparcar el que no es | Tarjeta del mapa, lista, detalle | ✅ **Spec 036** |
| `emissionsLabel` | lista, opcional | Saber dónde puedes aparcar: en Madrid y Barcelona decide si entras en la zona de bajas emisiones y cuánto pagas en la zona azul | Detalle; quizá un aviso al aparcar | **Spec 015** |
| `registrationDate` | día, `AAAA-MM-DD` | Calcular cuándo toca la ITV, que cuenta desde la primera matriculación, no desde el año del modelo | ITV (3.2) | ✅ **Spec 025**: completa y no solo mes y año, porque la norma cuenta desde ese día. Sustituye al `year` que proponía §4 |
| `insurance` | `{company, assistancePhone, policyNumber, renewalDate}` | Llamar a la asistencia ante un golpe o una avería, y el aviso de renovación | Incidencias (3.1), recordatorios (3.2, `kind: "insurance"`) | Con las incidencias |
| `notes` | texto libre, ≤ 500 | Lo que no tenga sitio en otro campo | Detalle | Sin función que lo pida todavía |

**No son atributos del vehículo**, aunque lo parezcan:

- **Los kilómetros.** Cambian cada día, y un valor suelto en el vehículo estaría casi siempre
  desactualizado. Van en cada intervención de mantenimiento (`maintenance.km`, §4), y el
  último conocido es el de la intervención más reciente: ✅ la spec 027 lo enseña así en «Datos».
- **El vehículo por defecto** para el widget y CarPlay, o un alias personal: son de la persona, no del
  vehículo. Van en `users/{uid}`.
- **El garaje y otros sitios habituales**: son `places` (3.4).

**Descartados por ahora**: la foto (necesita Firebase Storage, aplazado con la foto de perfil), la
altura para aparcamientos con gálibo, el número de bastidor (dato sensible sin uso) y los distintivos
de residente.

### Las listas

**`type`** — qué es.

| Código | Español |
|---|---|
| `car` | Coche |
| `motorcycle` | Moto (incluye ciclomotores) |
| `van` | Furgoneta |
| `motorhome` | Autocaravana |
| `other` | Otro |

**`powertrain`** — **el sistema**: qué mueve el vehículo.

| Código | Español | Notas |
|---|---|---|
| `combustion` | Combustión | Solo motor térmico |
| `mild_hybrid` | Microhíbrido | MHEV: ayuda eléctrica, no anda solo con ella |
| `hybrid` | Híbrido | HEV: anda a ratos en eléctrico, no se enchufa |
| `plug_in_hybrid` | Híbrido enchufable | PHEV; incluye los de autonomía extendida |
| `electric` | Eléctrico | BEV: solo enchufe |
| `fuel_cell` | Pila de combustible | FCEV: hidrógeno |
| `other` | Otro | |

**`fuel`** — **qué le echas**. Es la pregunta de quien tiene más de un vehículo y no se acuerda.

| Código | Español | Notas |
|---|---|---|
| `petrol` | Gasolina | |
| `diesel` | Diésel | |
| `lpg` | GLP (autogás) | Incluye los bifuel gasolina-GLP |
| `natural_gas` | Gas natural | GNC y GNL |
| `hydrogen` | Hidrógeno | |
| `other` | Otro | |

**Las dos se combinan**, y la app solo ofrece lo que tiene sentido:

| Sistema | Qué le echas |
|---|---|
| Combustión | gasolina, diésel, GLP o gas natural |
| Microhíbrido, híbrido, híbrido enchufable | gasolina o diésel |
| Eléctrico | nada: `fuel` se queda vacío, y el detalle dice «se carga» |
| Pila de combustible | hidrógeno, sin preguntar |

Las reglas validan cada lista por separado, no las combinaciones: la combinación la cuida la app, y
una mal formada solo se vería rara, no rompería nada.

**`color`** — una paleta cerrada para poder pintar una muestra en la tarjeta, que es lo que ayuda a
reconocerlo de lejos: `white` blanco, `black` negro, `grey` gris, `silver` plata, `blue` azul, `red`
rojo, `green` verde, `yellow` amarillo, `orange` naranja, `brown` marrón o beige, `pink` rosa,
`purple` morado. **Sin «otro»**: no hay muestra que pintar para él, y un color desconocido se lee como
sin color, como la etiqueta.

**`avatar`** ([spec 036](specs/036-vehicle-avatar/spec.md)) — la forma del dibujo, que se tiñe con `color`:
`hatchback` utilitario, `sedan` berlina, `wagon` familiar, `suv` SUV, `van` furgoneta, `motorhome`
autocaravana, `motorcycle` moto. **`""` no es «sin avatar»: es «el del tipo»**, así que los vehículos que ya
existían no necesitan migración, y uno desconocido se lee igual. No es lo mismo que `type`: el tipo decide la
ITV y el icono del mapa; el avatar solo es cómo se ve. Una foto propia, si llega, será otro campo.

**`emissionsLabel`** — la etiqueta ambiental de la DGT: `zero` 0 emisiones, `eco` ECO, `c` C, `b` B,
`none` sin etiqueta. La asigna la DGT según el combustible y la antigüedad, y aquí **no se calcula**: la
elige quien edita, porque la regla tiene excepciones y la etiqueta es la que figura en su registro.

### Marca y modelo: de dónde sale la lista

La experiencia que se busca es la de apps como BlaBlaCar: se escribe la marca y una lista debajo va
filtrando las que coinciden; después, el modelo, filtrado por esa marca. La pantalla es sencilla. Lo
difícil son **los datos**: tenerlos completos, al día y con nombres coherentes.

| Opción | A favor | En contra |
|---|---|---|
| **A. Un JSON dentro de la app**, a partir de una lista abierta como [json-car-list](https://github.com/getfrontend/json-car-list) | Gratis, sin conexión, búsqueda instantánea | Es mundial, no europea, y tiene huecos (abajo). Se actualiza al publicar una versión |
| **B. Generarla de los [microdatos de matriculaciones de la DGT](https://datos.gob.es/es/catalogo/e00130502-microdatos-de-matriculaciones-de-vehiculos-mensual)** | Lo que de verdad se matricula en España, oficial y gratis: trae `MARCA_ITV` y `MODELO_ITV` | Nombres sucios (el modelo mezcla versión y motor), así que pide un script de limpieza en `tools/` y repetirlo de vez en cuando. Solo España |
| **C. Una API de pago** (Auto-Data.net, cars-data.com…) | Lo más completo: generaciones y versiones | Coste, una clave que habría que esconder tras una callable, y depender de la red al crear un vehículo |

**Sea cual sea la fuente, hay dos cosas fijas:**

- **Siempre se puede escribir a mano.** Ninguna lista está completa, y un modelo que no aparece no
  puede impedir guardar el vehículo.
- **Se guarda el texto**, sea de la lista o escrito a mano. Así, cambiar de fuente (enriquecer la lista
  con la DGT, o llevarla a una colección `catalog` de Firestore para actualizarla sin publicar la app)
  no obliga a migrar nada.

**Elegida la A** (ver las decisiones). Lo que se comprobó de [json-car-list](https://github.com/getfrontend/json-car-list)
el 2026-11-24:

- **Licencia**: el README la declara MIT, pero el repositorio no tiene fichero `LICENSE` ni línea de
  copyright, y GitHub no la detecta. El permiso vale igual —lo da el autor—, y lo que pide la MIT es
  acompañar los datos con su aviso: el JSON va junto a un `NOTICE` con la atribución y el texto de la
  licencia.
- **Tamaño**: 135 marcas y 1.420 modelos, solo los nombres (sin versiones ni generaciones), en 21 KB.
- **Huecos**: faltan marcas que se venden en España —**Cupra**, Omoda, Jaecoo, KGM/SsangYong— y **no
  hay ninguna moto**. Van en una lista nuestra que complementa a la suya, en un fichero aparte para
  poder actualizar la de ellos sin pisarla.
- **Nombres con tilde**: «Škoda», «Citroën». La búsqueda tiene que ignorar mayúsculas y tildes, o
  quien escriba «skoda» no lo encuentra.

Si la lista se queda corta, la B sigue siendo la mejora natural para el mercado español: los datos de
la DGT traen también las motos.

### Decisiones (2026-11-24)

1. **`fuel` va en dos dimensiones**: `powertrain` (el sistema) y `fuel` (qué le echas), con las
   combinaciones de arriba. Es más exacto que una lista única, y al editar son dos preguntas cortas.
2. **`color`, en paleta cerrada**, con «otro».
3. **`type`, con los cinco tipos** de arriba.
4. **`emissionsLabel` entra**: la de la DGT, opcional. La Crit'Air francesa u otras, solo si alguien
   las pide.
5. **Solo el dueño edita** los datos del vehículo, como ya dicen las reglas.
6. **Marca y modelo, de una lista dentro de la app (opción A)**, con buscador mientras se escribe y
   la salida a mano siempre disponible. El buscador entra en la spec 015, no en una aparte.

### Lo construido ([spec 015](specs/015-vehicle-data/spec.md))

- **Los códigos** viven en `domain/model/VehicleAttributes.kt`, uno por `enum`, y en las reglas, una
  función por lista. **Añadir un código es tocar los dos sitios**, y los dos en la misma versión: la
  app vieja lo leerá como «otro», pero si las reglas no lo conocen, nadie podrá guardarlo.
- **Las reglas validan cada campo solo cuando cambia** (`diff().affectedKeys()`), en el `create` y
  en la rama del dueño. Así, un valor antiguo que ya no valga no impide aparcar ni editar lo demás.
- **La lista de marcas** está en `composeResources/files/catalog/`: `car-list.json` (json-car-list,
  sin tocar), `extra.json` (lo nuestro: las marcas que faltan, modelos de más y las motos) y
  `NOTICE.txt`. Una marca en los dos ficheros suma sus modelos. **Para actualizar la de ellos se
  sustituye el fichero entero** y se apunta el commit nuevo en `NOTICE.txt`; lo nuestro no se toca.
