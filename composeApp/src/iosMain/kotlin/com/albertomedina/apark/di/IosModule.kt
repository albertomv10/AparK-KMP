package com.albertomedina.apark.di

import com.albertomedina.apark.domain.reminders.ParkingReminders
import com.albertomedina.apark.reminders.IosParkingReminders

import com.albertomedina.apark.data.location.IosLocationSource
import com.albertomedina.apark.data.location.LocationSource
import com.albertomedina.apark.data.auth.IosAppleAuth
import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.notifications.PushMessaging
import com.albertomedina.apark.notifications.IosPushMessaging
import org.koin.dsl.module

val iosModule = module {

    single<LocationSource> { IosLocationSource() }
    single<AppleAuth> { IosAppleAuth() }
    single<ParkingReminders> { IosParkingReminders() }
    single<PushMessaging> { IosPushMessaging() }
}