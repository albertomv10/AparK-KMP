package com.albertomedina.apark.di

import com.albertomedina.apark.domain.reminders.ParkingReminders
import com.albertomedina.apark.reminders.AndroidParkingReminders

import com.albertomedina.apark.data.location.AndroidLocationSource
import com.albertomedina.apark.data.location.LocationSource
import com.albertomedina.apark.data.auth.AndroidAppleAuth
import com.albertomedina.apark.domain.auth.AppleAuth
import com.albertomedina.apark.domain.notifications.PushMessaging
import com.albertomedina.apark.notifications.AndroidPushMessaging
import org.koin.dsl.module


val androidModule = module {

    single<LocationSource> { AndroidLocationSource (get()) }
    single<AppleAuth> { AndroidAppleAuth() }
    single<ParkingReminders> { AndroidParkingReminders(get()) }
    single<PushMessaging> { AndroidPushMessaging(get()) }
}
