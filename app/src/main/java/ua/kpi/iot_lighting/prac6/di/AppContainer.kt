package ua.kpi.iot_lighting.prac6.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map
import ua.kpi.iot_lighting.prac6.data.auth.TokenStorage
import ua.kpi.iot_lighting.prac6.data.auth.TokenStore
import ua.kpi.iot_lighting.prac6.data.error.AndroidErrorLogger
import ua.kpi.iot_lighting.prac6.data.error.AndroidNetworkChecker
import ua.kpi.iot_lighting.prac6.data.error.ErrorLogger
import ua.kpi.iot_lighting.prac6.data.files.MeasurementFileRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.error.NetworkChecker
import ua.kpi.iot_lighting.prac6.data.local.AppDatabase
import ua.kpi.iot_lighting.prac6.data.local.CacheMetadata
import ua.kpi.iot_lighting.prac6.data.local.SharedPreferencesCacheMetadata
import ua.kpi.iot_lighting.prac6.data.location.FusedLocationDataSource
import ua.kpi.iot_lighting.prac6.data.media.AttachmentRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.pdf.PdfReportBuilder
import ua.kpi.iot_lighting.prac6.data.location.LocationDataSource
import ua.kpi.iot_lighting.prac6.data.remote.RetrofitFactory
import ua.kpi.iot_lighting.prac6.data.repository.AuthRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.repository.LightingRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.repository.WeatherRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.source.OpenMeteoWeatherDataSource
import ua.kpi.iot_lighting.prac6.data.source.RetrofitLightingRemoteDataSource
import ua.kpi.iot_lighting.prac6.data.source.RoomLightingLocalDataSource
import ua.kpi.iot_lighting.prac6.domain.logic.LightingAdvisor
import ua.kpi.iot_lighting.prac6.domain.logic.ReportGenerator
import ua.kpi.iot_lighting.prac6.domain.logic.PowerSimulator
import ua.kpi.iot_lighting.prac6.data.local.AlertSettingsStore
import ua.kpi.iot_lighting.prac6.data.local.SensorThresholdStore
import ua.kpi.iot_lighting.prac6.data.notification.AndroidAlertNotifier
import ua.kpi.iot_lighting.prac6.data.prefs.ThemeStore
import ua.kpi.iot_lighting.prac6.data.repository.AlertRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.repository.EnergyRepositoryImpl
import ua.kpi.iot_lighting.prac6.data.sensor.AndroidSensorRepository
import ua.kpi.iot_lighting.prac6.data.system.AndroidResourceRepository
import ua.kpi.iot_lighting.prac6.domain.repository.AlertRepository
import ua.kpi.iot_lighting.prac6.domain.repository.AttachmentRepository
import ua.kpi.iot_lighting.prac6.domain.repository.AuthRepository
import ua.kpi.iot_lighting.prac6.domain.repository.EnergyRepository
import ua.kpi.iot_lighting.prac6.domain.repository.ResourceRepository
import ua.kpi.iot_lighting.prac6.domain.repository.SensorRepository
import ua.kpi.iot_lighting.prac6.domain.repository.LightingRepository
import ua.kpi.iot_lighting.prac6.domain.repository.MeasurementFileRepository
import ua.kpi.iot_lighting.prac6.domain.repository.WeatherRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val tokenStorage: TokenStorage by lazy { TokenStore(appContext) }
    val cacheMetadata: CacheMetadata by lazy { SharedPreferencesCacheMetadata(appContext) }
    val networkChecker: NetworkChecker by lazy { AndroidNetworkChecker(appContext) }
    val errorLogger: ErrorLogger by lazy { AndroidErrorLogger(appContext) }

    private val database: AppDatabase by lazy { AppDatabase.build(appContext) }

    private val lightingApi by lazy {
        RetrofitFactory.createLightingApi(
            bearerHeaderProvider = { authRepository.tokenHeader() },
        )
    }

    private val weatherApi by lazy {
        RetrofitFactory.createWeatherApi()
    }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            api = lightingApi,
            tokenStorage = tokenStorage,
            networkChecker = networkChecker,
            errorLogger = errorLogger,
        )
    }

    val lightingRepository: LightingRepository by lazy {
        LightingRepositoryImpl(
            local = RoomLightingLocalDataSource(database.lightDeviceDao()),
            remote = RetrofitLightingRemoteDataSource(lightingApi),
            cacheMetadata = cacheMetadata,
            networkChecker = networkChecker,
            errorLogger = errorLogger,
        )
    }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepositoryImpl(
            remote = OpenMeteoWeatherDataSource(weatherApi),
            cacheMetadata = cacheMetadata,
            networkChecker = networkChecker,
            errorLogger = errorLogger,
        )
    }

    val locationDataSource: LocationDataSource by lazy {
        FusedLocationDataSource(appContext)
    }

    val powerSimulator: PowerSimulator by lazy {
        PowerSimulator(
            baseTotalsFlow = lightingRepository.observeDevices().map {
                LightingAdvisor.computeTotals(it)
            },
            scope = appScope,
        )
    }

    /** Живі сенсори телефону (ПЗ17). */
    val sensorRepository: SensorRepository by lazy {
        AndroidSensorRepository(appContext)
    }

    /** Пороги сенсорів, які користувач змінює на панелі (ПЗ17). */
    val sensorThresholdStore: SensorThresholdStore by lazy {
        SensorThresholdStore(appContext)
    }

    /** Журнал подій і налаштування сповіщень (ПЗ18). */
    val alertsRepository: AlertRepository by lazy {
        AlertRepositoryImpl(
            dao = database.alertEventDao(),
            settingsStore = AlertSettingsStore(appContext),
            notifier = AndroidAlertNotifier(appContext),
        )
    }

    /** Дані для графіків енергоспоживання (ПЗ19). */
    val energyRepository: EnergyRepository by lazy {
        EnergyRepositoryImpl(lightingRepository)
    }

    /** Вибір світлої або темної теми (ПЗ26). */
    val themeStore: ThemeStore by lazy {
        ThemeStore(appContext)
    }

    /** Експорт та імпорт CSV/JSON (ПЗ22). */
    val measurementFiles: MeasurementFileRepository by lazy {
        MeasurementFileRepositoryImpl(appContext)
    }

    /** Фото й документи світильників (ПЗ23). */
    val attachments: AttachmentRepository by lazy {
        AttachmentRepositoryImpl(
            context = appContext,
            dao = database.deviceAttachmentDao(),
        )
    }

    /** Генератор PDF-звітів (ПЗ24). */
    val reportGenerator: ReportGenerator by lazy {
        PdfReportBuilder(appContext)
    }

    /** Моніторинг ресурсів пристрою (ПЗ26). */
    val resources: ResourceRepository by lazy {
        AndroidResourceRepository(appContext)
    }
}
