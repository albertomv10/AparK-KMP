package com.albertomedina.apark.data.util

object FirestoreConstants {
    const val USERS_COLLECTION = "users"
    const val CARS_COLLECTION = "vehicles"
    const val INCIDENTS_COLLECTION = "incidents"
    const val REMINDERS_COLLECTION = "reminders"
    const val MAINTENANCE_COLLECTION = "maintenance"
    const val MEMBER_IDS_FIELD = "memberIds"
    const val LAST_LOCATION_FIELD = "lastLocation"
    /** Dentro de la ubicación, con la ruta con punto: solo ese campo, nada más (spec 030). */
    const val REGULATED_UNTIL_PATH = "lastLocation.regulatedUntil"
    /** Quién la puso, también dentro de la ubicación (spec 035). */
    const val REGULATED_BY_PATH = "lastLocation.regulatedBy"
    const val CARS_FIELD = "userVehicles"
    const val UPDATED_AT_FIELD = "updatedAt"
    const val DEFAULT_PLACE_FIELD = "defaultPlace"
    const val NAME_FIELD = "name"
    const val EMAIL_FIELD = "email"
}
