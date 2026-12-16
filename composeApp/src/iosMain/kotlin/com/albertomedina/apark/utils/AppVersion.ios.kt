package com.albertomedina.apark.utils

import platform.Foundation.NSBundle

actual val appVersionName: String =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
