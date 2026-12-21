package com.clarxxinn.gastoskwela.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import java.time.LocalDate
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Each STARTED collection gets today's date immediately, even after a long pause. */
fun Context.calendarDay(now: () -> LocalDate = { LocalDate.now() }): Flow<LocalDate> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(now())
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_DATE_CHANGED)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
        addAction(Intent.ACTION_TIME_TICK)
    }
    ContextCompat.registerReceiver(this@calendarDay, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    trySend(now())
    awaitClose { unregisterReceiver(receiver) }
}.distinctUntilChanged()
