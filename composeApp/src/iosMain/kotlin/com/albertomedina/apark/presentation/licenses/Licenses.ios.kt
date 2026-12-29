package com.albertomedina.apark.presentation.licenses

/** La rellena Swift: `GMSServices.openSourceLicenseInfo()`. */
var iosGoogleMapsNotices: (() -> String)? = null

actual fun googleMapsNotices(): String? = iosGoogleMapsNotices?.invoke()
