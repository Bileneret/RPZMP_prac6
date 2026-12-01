package ua.kpi.iot_lighting.prac6.domain.repository

import kotlinx.coroutines.flow.Flow
import ua.kpi.iot_lighting.prac6.domain.model.ResourceSnapshot

/** Потік знімків ресурсів пристрою (ПЗ26). */
interface ResourceRepository {
    fun observe(intervalMillis: Long = 1500L): Flow<ResourceSnapshot>
}
