package com.jiro.app.data.models

data class Habit(val id: Int, val title: String, val icon: String, var completed: Boolean = false)
data class Schedule(val id: Int, val title: String, val time: String, var enabled: Boolean = true)
