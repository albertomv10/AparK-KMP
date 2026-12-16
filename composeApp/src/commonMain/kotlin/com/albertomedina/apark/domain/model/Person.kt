package com.albertomedina.apark.domain.model

/**
 * La posición de una persona en el grupo de un vehículo, que decide su color (spec 031): la primera
 * de `memberIds` lleva el primer color, la segunda el segundo… No se guarda en ningún sitio: sale del
 * array, que es el mismo en todos los móviles, así que cada persona tiene el mismo color en el de todos.
 *
 * `null` si no es miembro —aparcó y luego salió, o borró su cuenta—, y entonces va en gris. Si alguien
 * sale del grupo, los de detrás cambian de color: pasa poco y no confunde, y a cambio no coinciden
 * dos colores hasta el quinto miembro.
 */
fun personSlot(uid: String?, memberIds: List<String>): Int? {
    if (uid.isNullOrEmpty()) return null
    return memberIds.indexOf(uid).takeIf { it >= 0 }
}

/**
 * La inicial que lleva el avatar: la primera letra o cifra del nombre, o del email si no hay nombre,
 * en mayúscula. «?» si no hay ninguna de las dos.
 */
fun initialOf(name: String, email: String): String {
    val source = name.trim().ifEmpty { email.trim() }
    val first = source.firstOrNull { it.isLetterOrDigit() } ?: return "?"
    return first.uppercase()
}

/** Quién aparcó el vehículo, en su posición del grupo; `null` si no está aparcado o ya no es miembro. */
val Vehicle.parkerSlot: Int?
    get() = personSlot(lastLocation?.user?.uid, memberIds)

/** La inicial de quien aparcó, o `null` si nadie lo ha aparcado. */
val Vehicle.parkerInitial: String?
    get() = lastLocation?.user?.let { initialOf(it.name, it.email) }
