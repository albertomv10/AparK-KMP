# Cómo trabajamos — Spec-Driven Development (SDD)

Esta guía describe el método de trabajo del proyecto AparK y cómo colaborar con el
asistente (Claude Code) siguiéndolo. La idea central de SDD es simple:

> **Primero acordamos _qué_ y _por qué_ (la spec). Luego _cómo_ (el diseño). Luego
> _los pasos_ (las tareas). Y solo entonces se escribe código.**

Escribir el código es la parte fácil y rápida; las decisiones caras son las de antes.
SDD las pone por escrito y las hace revisables **antes** de invertir esfuerzo.

---

## El bucle

Cada funcionalidad (o cambio no trivial) pasa por estas fases:

```
1. Spec   →  2. Design  →  3. Tasks  →  4. Implementación  →  5. Verificación  →  6. Documentación  →  7. PR
   (qué/       (cómo)       (pasos)      (código)              (contra criterios   (CHANGELOG)          (merge)
    por qué)                                                    de aceptación)
```

Cada fase produce un artefacto revisable y **no se avanza a la siguiente sin acuerdo
sobre la anterior**. Es normal volver atrás: si al diseñar aparece algo que cambia el
qué, se actualiza la spec.

---

## Artefactos y dónde viven

Por cada feature se crea una carpeta numerada:

```
docs/specs/NNN-nombre-corto/
├── spec.md     # QUÉ y POR QUÉ  (fase 1)
├── design.md   # CÓMO           (fase 2)
└── tasks.md    # PASOS          (fase 3, se va marcando durante la 4)
```

- `NNN` es un número correlativo de tres dígitos (`001`, `002`, …).
- Las plantillas están en [`docs/specs/_template/`](specs/_template/).
- El histórico de lo entregado se registra en [`CHANGELOG.md`](../CHANGELOG.md).

---

## Cómo mapea cada fase al trabajo con Claude Code

| Fase | Qué haces tú | Qué hace el asistente |
|------|--------------|------------------------|
| **1. Spec** | Describes la idea en una o dos frases. Revisas y corriges el borrador. | Redacta `spec.md`: problema, objetivos, historias de usuario, **criterios de aceptación**, preguntas abiertas y fuera de alcance. |
| **2. Design** | Entras en **modo plan** de Claude y respondes las preguntas abiertas. Apruebas con `ExitPlanMode`. | Investiga el código, propone el enfoque técnico y lo guarda en `design.md` (archivos afectados, cambios de datos/reglas, alternativas, riesgos). |
| **3. Tasks** | Revisas la lista. | Desglosa el diseño en `tasks.md` como checklist por capas. |
| **4. Implementación** | Supervisas. | Codifica siguiendo `tasks.md` y va marcando `[x]`. |
| **5. Verificación** | Pruebas en emulador/simulador. | Compila (Android + iOS-Kotlin), verifica datos con el MCP de Firebase y comprueba **cada criterio de aceptación** de la spec. |
| **6. Documentación** | — | Añade la entrada al `CHANGELOG.md`. |
| **7. PR** | Revisas y mergeas en GitHub. | Abre el PR con `gh`. |

> **Regla práctica**: el **modo plan** de Claude Code *es* la fase de Design. La
> aprobación del plan (`ExitPlanMode`) equivale a aprobar el `design.md`.

---

## Cómo arrancar una feature (tú)

Basta con una frase del tipo:

> "Quiero empezar la feature de _eliminar vehículo_. Redacta la spec."

El asistente creará `docs/specs/NNN-.../spec.md` y lo revisaréis juntos antes de diseñar.

---

## Definition of Done

Una feature está terminada cuando:

- [ ] `spec.md`, `design.md` y `tasks.md` existen y están acordados.
- [ ] Todas las tareas de `tasks.md` están marcadas.
- [ ] Se cumplen **todos** los criterios de aceptación de la spec.
- [ ] Compila en Android e iOS-Kotlin.
- [ ] Reglas de Firestore actualizadas y desplegadas (si aplica).
- [ ] Entrada añadida al `CHANGELOG.md`.
- [ ] PR abierto, revisado y mergeado.

---

## Flujo de trabajo con Git

El ciclo completo, tal y como se aplicó en la feature `001-delete-vehicle`.

### 0. Sin worktree: el asistente trabaja en el checkout de siempre

Claude Code ofrece crear un **worktree** por sesión —una segunda carpeta de trabajo sobre el mismo
repositorio— y aquí **no se usa**. Al arrancar la sesión hay que decirle que no.

El worktree existe para que varias sesiones no se pisen, y en este proyecto trabaja una persona con
una sesión a la vez, así que aísla de un problema que no hay. A cambio cobra caro: Android Studio
está abierto sobre el checkout normal, así que probar lo recién escrito obliga a `fetch` y a mover
ramas; y como `local.properties`, los `google-services.json` y `Secrets.xcconfig` están
gitignorados, un worktree recién creado **no compila** hasta que alguien los copia a mano.

Trabajando sobre el checkout de siempre, el IDE ve los cambios en cuanto se guardan. La única regla
es no editar a la vez los mismos ficheros que el asistente está tocando; compilar y ejecutar
mientras tanto no estorba.

### 1. Partir de `main` actualizado

Siempre se ramifica desde la última versión integrada, nunca desde una rama vieja:

```sh
git checkout main
git pull origin main
```

### 2. Crear la rama de trabajo

```sh
git checkout -b feature/delete-vehicle
```

### 3. Commitear en unidades lógicas

No un commit gigante al final: **uno por idea**. La feature de borrado acabó con cuatro,
y cada uno se entiende y se revierte por separado:

```
feat: delete vehicle from an edit mode on the home carousel
fix: let a shared member leave a vehicle
fix: lock and dim the map while editing, and tap it to exit
feat: exit edit mode with the back gesture
```

El primero es la funcionalidad; los otros tres son correcciones que aparecieron **al
verificar**. Que la verificación genere commits es normal y sano.

Lo que no es sano es commitear algo *antes* de que su verificación haya ocurrido. **El criterio es
quién puede verificarlo:**

| Quién verifica | Qué hace el asistente |
|----------------|------------------------|
| **Él** — compila, tests, lógica que se lee | Commitea y sigue. |
| **Tú** — aspecto visual, comportamiento en el dispositivo, cualquier cosa detrás del login | Lo escribe, lo deja **sin commitear** y te avisa. Commitea una vez cuando confirmes. |

Sin esta regla, la spec 009 acumuló seis commits de `fix:` que no corregían trabajo verificado,
sino trabajo que nadie había mirado todavía: el logo del mapa tapado, el tema del mapa, las
transiciones. Compilar no es verificar.

### 4. Subir la rama

La primera vez, con `-u` para enlazarla con su rama remota:

```sh
git push -u origin feature/delete-vehicle
```

### 5. Abrir el Pull Request

```sh
gh pr create --base main --head feature/delete-vehicle --title "..." --body "..."
```

### 6. Seguir puliendo sobre la misma rama

Cada `git push` posterior **actualiza el PR automáticamente**. No se cierra ni se abre otro.

Se mergea con **Squash and merge**, no con merge commit: cada spec deja **un commit en `main`**.
Los commits intermedios siguen visibles dentro del PR, que es donde sirven de registro de cómo se
llegó ahí; y la narrativa duradera no vive en `git log`, sino en `docs/specs/` y en
[`CHANGELOG.md`](../CHANGELOG.md).

### 7. Tras mergear, sincronizar y limpiar

GitHub borra la rama remota al mergear el PR: el repositorio tiene activado *Automatically delete
head branches*. En local queda la tuya:

```sh
git checkout main
git pull origin main
git fetch --prune
gh pr view feature/delete-vehicle --json state,headRefOid   # MERGED, y la punta que se mergeó
git rev-parse feature/delete-vehicle                         # tiene que ser esa misma punta
git branch -D feature/delete-vehicle
```

**Con squash, `git branch -d` se niega siempre**, y no es una señal de alarma. El squash mete en
`main` un commit nuevo con el contenido de la rama, no los commits de la rama, así que para git
la rama nunca parece mergeada. La comprobación que sí vale es la de arriba: el PR está mergeado, y
la rama no tiene nada después de lo que se mergeó. Si la rama va por delante, **hay trabajo que
no llegó a `main`** — y no se borra hasta rescatarlo.

Pasó de verdad: un commit que añadía `.mcp.json` se subió a la rama de un PR **después** de
mergearlo, y estuvo tres meses fuera de `main` mientras `AGENTS.md` lo daba por existente.

---

### Comandos de diagnóstico

En el día a día se consulta el estado mucho más de lo que se escribe:

```sh
git status --short                      # qué he tocado
git log main..mi-rama --oneline         # qué llevo que main no tenga
git diff main -- ruta/al/archivo.kt     # cambios de un archivo frente a main
git log --oneline --graph               # forma del historial
```

La notación `A..B` significa "lo que tiene B y no tiene A". Es la forma fiable de saber
**qué vas a mergear realmente**.

---

### Lecciones aprendidas (casos reales de este proyecto)

**Diagnostica antes de forzar.** Al abrir el primer PR, `main` local y `origin/main` no
coincidían y parecía una divergencia. El diagnóstico lo aclaró:

```sh
git merge-base main origin/main    # devolvió exactamente origin/main
git log main..origin/main          # vacío
```

No había divergencia: `main` local simplemente llevaba 10 commits sin subir. Un
`push --force` o un rebase "para arreglarlo" habría destruido historia sana. **Cuando algo
no cuadra, `merge-base` y los rangos `A..B` dicen la verdad.**

**Un archivo puede repartirse entre varios commits.** El commit de la feature de añadir
vehículo y el de resiliencia tocaban ambos `FirestoreVehicleRepository.kt`. Se separaron
dejando el archivo en el estado del primer commit, commiteando, y restaurando después la
otra parte. Con `git add -p` (o el selector de cambios de Android Studio) puedes
**commitear solo unas líneas concretas** de un archivo.

**Las ramas abandonadas se dejan en paz.** Existía una `feature/add-vehicle` previa que no
convenía continuar. En vez de borrarla o mezclarla, se revisó qué merecía rescatarse y se
rehízo el trabajo limpio en una rama nueva:

```sh
git diff main..feature/add-vehicle --stat
```

**La forma del historial importa.** Los merges de PR crean un commit de merge que conserva
la rama como una burbuja visible en el grafo. Así se ve de un vistazo qué commits entraron
juntos, y se puede revertir un PR entero si hace falta.

**Mantén los PR pequeños.** Si una rama empieza a acumular cambios de temas distintos, la
señal es partirla, no seguir añadiendo.

---

## Convenciones

- **Ramas**: `feature/nombre`, `fix/nombre`, `docs/nombre`, `chore/nombre`.
- **Commits**: prefijo tipo Conventional Commits (`feat:`, `fix:`, `docs:`, `chore:`).
- **Integración**: siempre vía **Pull Request** a `main` (no push directo a `main`), y con
  **Squash and merge**: un commit en `main` por spec.
- **Worktrees**: no se usan. El asistente trabaja en el checkout de siempre (ver paso 0).
- **Numeración de specs**: correlativa; no se reutilizan números.
- **Versión de la app**: se sube dentro del PR de una spec u otro cambio, nunca en un PR propio, para
  no esperar al CI solo por un número. Vive en `gradle/libs.versions.toml` y en
  `iosApp/Configuration/Config.xcconfig`, y se cambian los dos a la vez: `tools/check-versions.sh`,
  en la CI y al repartir la IPA, falla si no coinciden.
