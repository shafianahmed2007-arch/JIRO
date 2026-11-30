package com.jiro.app.data.repository

import com.jiro.app.data.models.Habit
import com.jiro.app.data.models.Schedule

class JiroRepository {
    val habits = listOf(
        Habit(1, "Drink 3 glasses of water", "💧"),
        Habit(2, "Read 20 pages", "▤"),
        Habit(3, "Exercise for 20 min", "◆")
    )
    val schedules = listOf(
        Schedule(1, "Study Session", "3:00 PM – 5:00 PM"),
        Schedule(2, "Deep Work", "Today · 3:00 PM"),
        Schedule(3, "Evening Review", "Tomorrow · 8:30 PM")
    )
}
