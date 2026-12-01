package ua.kpi.iot_lighting.prac6

import android.app.Application
import ua.kpi.iot_lighting.prac6.di.AppContainer

class Prac6Application : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
