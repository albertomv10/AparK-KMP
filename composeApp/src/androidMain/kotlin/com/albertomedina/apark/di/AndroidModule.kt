package com.albertomedina.apark.di

import com.albertomedina.apark.domain.reminders.ParkingReminders
import com.albertomedina.apark.reminders.AndroidParkingReminders

import com.albertomedina.apark.data.location.AndroidLocationSource
import com.albertomedina.apark.data.location.LocationSource
import org.koin.dsl.module


val androidModule = module {

    single<LocationSource> { AndroidLocationSource (get()) }
    single<ParkingReminders> { AndroidParkingReminders(get()) }
}
