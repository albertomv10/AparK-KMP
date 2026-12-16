package com.albertomedina.apark.utils

/**
 * La versión que ve la gente, «2.0.0»: la de `gradle/libs.versions.toml` en Android y la de
 * `Config.xcconfig` en iOS, leída de lo que lleva dentro la app. Sale al pie de *Cuenta* (spec 031),
 * que es lo primero que se pregunta cuando alguien cuenta un fallo.
 */
expect val appVersionName: String
