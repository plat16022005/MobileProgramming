package com.group02.mobile.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class StudySyncEvent {
    LEARNED_WORDS,
    LEARNED_KANJI,
    CURRICULUM,
    PROGRESS,
    PROFILE
}

object StudySyncBus {
    private val _events = MutableSharedFlow<StudySyncEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<StudySyncEvent> = _events.asSharedFlow()

    fun emit(event: StudySyncEvent) {
        _events.tryEmit(event)
    }
}
