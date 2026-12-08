package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.adhan.AdhanItem
import com.example.data.audio.AppAudioManager
import com.example.data.download.SurahDownloadManager
import com.example.data.local.KhatmaEntity
import com.example.data.local.TarteeliDatabase
import com.example.data.local.UserStatsEntity
import com.example.data.model.*
import com.example.data.mushaf.MushafPdfManager
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.NotificationPrefs
import com.example.data.quran.QuranDataProvider
import com.example.data.repository.*
import com.example.ui.theme.QuranReadingMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppNavTab(val title: String, val icon: String) {
    HOME("الرئيسية", "home"),
    QURAN("المصحف", "book"),
    HADITH("الحديث والسيرة", "auto_stories"),
    AUDIO("القراء والتلاوات", "radio"),
    ADHAN("الأذان", "campaign"),
    AZKAR("الأذكار والتسبيح", "favorite"),
    COMMUNITY("الأسئلة الدينية", "forum"),
    STATS("الإحصائيات", "analytics"),
    MORE("المزيد", "apps")
}

enum class QuranViewMode {
    BOOK_PAGE, SURAH_FLOW, VERSE_CARDS
}

class TarteeliViewModel(application: Application) : AndroidViewModel(application) {

    private val db = TarteeliDatabase.getDatabase(application)
    private val dao = db.tarteeliDao()

    val quranRepo = QuranRepository(dao)
    val prayerRepo = PrayerRepository(dao)
    val audioRepo = AudioRepository(dao)
    val azkarRepo = AzkarRepository(dao)
    val communityRepo = CommunityRepository(dao)
    val hadithRepo = HadithRepository(dao)
    val audioManager = AppAudioManager(application)
    val mushafManager = MushafPdfManager(application)
    val downloadManager = SurahDownloadManager(application)

    // Navigation state
    private val _currentTab = MutableStateFlow(AppNavTab.HOME)
    val currentTab: StateFlow<AppNavTab> = _currentTab.asStateFlow()

    private val _isPrayerSettingsOpen = MutableStateFlow(false)
    val isPrayerSettingsOpen: StateFlow<Boolean> = _isPrayerSettingsOpen.asStateFlow()

    private val _isQiblaOpen = MutableStateFlow(false)
    val isQiblaOpen: StateFlow<Boolean> = _isQiblaOpen.asStateFlow()

    private val _isAsmaOpen = MutableStateFlow(false)
    val isAsmaOpen: StateFlow<Boolean> = _isAsmaOpen.asStateFlow()

    fun openQibla() { _isQiblaOpen.value = true }

    // ---- Update check (public distribution build only) ----
    private val _updateInfo = MutableStateFlow<com.example.data.update.UpdateInfo?>(null)
    val updateInfo: StateFlow<com.example.data.update.UpdateInfo?> = _updateInfo.asStateFlow()

    private val _updateStatus = MutableStateFlow<String?>(null)
    val updateStatus: StateFlow<String?> = _updateStatus.asStateFlow()
    private var updateCheckRunning = false

    /** force = زرار "تحقق من التحديث": يتجاهل الفاصل الزمني ويقول النتيجة */
    fun checkForUpdate(force: Boolean = false) {
        if (!com.example.BuildConfig.PUBLIC_BUILD) {
            if (force) _updateStatus.value = "النسخة دي خاصة للتجربة ومفيهاش تحديث تلقائي. نزّل النسخة العامة من المتجر."
            return
        }
        val app = getApplication<Application>()
        if (!com.example.data.update.UpdateChecker.shouldCheck(app, force)) return
        if (updateCheckRunning) return
        updateCheckRunning = true
        if (force) _updateStatus.value = "بنتحقق..."
        viewModelScope.launch {
            try {
                val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.data.update.UpdateChecker.check(com.example.BuildConfig.VERSION_CODE)
                }
                // الفحص بيتسجل بس لو وصلنا للسيرفر فعلًا، عشان الفشل يتعاد بدري
                if (r.ok) com.example.data.update.UpdateChecker.markChecked(app)
                if (r.info != null) {
                    _updateInfo.value = r.info
                    if (force) _updateStatus.value = "فيه نسخة جديدة (${r.info.versionCode})"
                } else if (force) {
                    _updateStatus.value = if (r.ok) "أنت على آخر نسخة" else "مقدرناش نوصل للإنترنت، جرّب تاني"
                }
            } finally {
                updateCheckRunning = false
            }
        }
    }

    fun dismissUpdate() {
        com.example.data.update.UpdateChecker.snooze(getApplication())
        _updateInfo.value = null
    }
    fun closeQibla() { _isQiblaOpen.value = false }
    fun openAsma() { _isAsmaOpen.value = true }
    fun closeAsma() { _isAsmaOpen.value = false }

    private val _azkarRemindersEnabled = MutableStateFlow(NotificationPrefs.isAzkarRemindersEnabled(application))
    val azkarRemindersEnabled: StateFlow<Boolean> = _azkarRemindersEnabled.asStateFlow()

    val surahDownloadStates = downloadManager.statuses

    private val _moreDestination = MutableStateFlow<String?>(null)
    val moreDestination: StateFlow<String?> = _moreDestination.asStateFlow()
    fun openMore(name: String?) { _moreDestination.value = name; _currentTab.value = AppNavTab.MORE }

    // فتح المصحف على صفحة معينة (من الختمة أو الورد)
    private val _mushafJumpPage = MutableStateFlow<Int?>(null)
    val mushafJumpPage: StateFlow<Int?> = _mushafJumpPage.asStateFlow()

    fun openMushafAtPage(page: Int) {
        _mushafJumpPage.value = page.coerceIn(1, 604)
        _currentTab.value = AppNavTab.QURAN
    }

    fun consumeMushafJump() { _mushafJumpPage.value = null }
    private var sleepJob: kotlinx.coroutines.Job? = null
    private val _sleepMinutes = MutableStateFlow(0)
    val sleepMinutes: StateFlow<Int> = _sleepMinutes.asStateFlow()
    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        _sleepMinutes.value = minutes
        if (minutes > 0) sleepJob = viewModelScope.launch {
            var left = minutes
            while (left > 0) { delay(60_000); left--; _sleepMinutes.value = left }
            stopAudio()
        }
    }

    fun setTab(tab: AppNavTab) {
        _currentTab.value = tab
    }

    fun openPrayerSettings() {
        _isPrayerSettingsOpen.value = true
    }

    fun closePrayerSettings() {
        _isPrayerSettingsOpen.value = false
    }

    // Prayer & Settings state
    val prayerSettings: StateFlow<PrayerSettings> = prayerRepo.prayerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PrayerSettings())

    private val _prayerTimes = MutableStateFlow(prayerRepo.getInitialPrayerTimes())
    val prayerTimes: StateFlow<PrayerTimesData> = _prayerTimes.asStateFlow()

    private val _isPrayerLoading = MutableStateFlow(false)
    val isPrayerLoading: StateFlow<Boolean> = _isPrayerLoading.asStateFlow()

    private val _prayerStatusMessage = MutableStateFlow<String?>(null)
    val prayerStatusMessage: StateFlow<String?> = _prayerStatusMessage.asStateFlow()

    val todayDua = MutableStateFlow(QuranDataProvider.getTodayDua())
    val userStats: StateFlow<UserStatsEntity?> = quranRepo.userStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Quran State
    private val _currentPage = MutableStateFlow(1)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _currentSurahNumber = MutableStateFlow(1)
    val currentSurahNumber: StateFlow<Int> = _currentSurahNumber.asStateFlow()

    private val appPrefs = application.getSharedPreferences("tarteeli_app", Context.MODE_PRIVATE)
    private val _appDarkMode = MutableStateFlow<Boolean?>(
        if (appPrefs.contains("dark_mode")) appPrefs.getBoolean("dark_mode", false) else null
    )
    val appDarkMode: StateFlow<Boolean?> = _appDarkMode.asStateFlow()

    private val _appTheme = MutableStateFlow(appPrefs.getString("app_theme", "emerald") ?: "emerald")
    val appTheme: StateFlow<String> = _appTheme.asStateFlow()
    fun setAppTheme(id: String) {
        _appTheme.value = id
        appPrefs.edit().putString("app_theme", id).apply()
    }

    private val _quranReadingMode = MutableStateFlow(QuranReadingMode.LIGHT)
    val quranReadingMode: StateFlow<QuranReadingMode> = _quranReadingMode.asStateFlow()

    private val _quranViewMode = MutableStateFlow(QuranViewMode.BOOK_PAGE)
    val quranViewMode: StateFlow<QuranViewMode> = _quranViewMode.asStateFlow()

    private val _quranFontSize = MutableStateFlow(application.getSharedPreferences("tarteeli_mushaf", Context.MODE_PRIVATE).getFloat("font_size", 24f))
    val quranFontSize: StateFlow<Float> = _quranFontSize.asStateFlow()

    private val _selectedAyahForTafsir = MutableStateFlow<Ayah?>(null)
    val selectedAyahForTafsir: StateFlow<Ayah?> = _selectedAyahForTafsir.asStateFlow()

    private val _shareAyahItem = MutableStateFlow<Ayah?>(null)
    val shareAyahItem: StateFlow<Ayah?> = _shareAyahItem.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Ayah>>(emptyList())
    val searchResults: StateFlow<List<Ayah>> = _searchResults.asStateFlow()

    val bookmarks: StateFlow<List<Bookmark>> = quranRepo.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Audio & Radio State
    val playbackState: StateFlow<CurrentPlayback> = audioManager.playbackState

    private val _selectedReciter = MutableStateFlow(audioRepo.recitersList.first())
    val selectedReciter: StateFlow<Reciter> = _selectedReciter.asStateFlow()

    val favoriteTracks = audioRepo.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Azkar State
    private val _azkarCategories = MutableStateFlow(azkarRepo.getAzkarCategories())
    val azkarCategories: StateFlow<List<AzkarCategory>> = _azkarCategories.asStateFlow()

    private val _activeAzkarCategoryIndex = MutableStateFlow(0)
    val activeAzkarCategoryIndex: StateFlow<Int> = _activeAzkarCategoryIndex.asStateFlow()

    // Tasbeeh State
    private val _activeTasbeehPreset = MutableStateFlow(azkarRepo.tasbeehPresets.first())
    val activeTasbeehPreset: StateFlow<TasbeehPreset> = _activeTasbeehPreset.asStateFlow()

    private val _currentTasbeehCount = MutableStateFlow(0)
    val currentTasbeehCount: StateFlow<Int> = _currentTasbeehCount.asStateFlow()

    // Community State
    private val _communitySortByMostActive = MutableStateFlow(false)
    val communitySortByMostActive: StateFlow<Boolean> = _communitySortByMostActive.asStateFlow()

    val communityQuestions: StateFlow<List<CommunityQuestion>> = _communitySortByMostActive
        .flatMapLatest { mostActive ->
            if (mostActive) communityRepo.getQuestionsMostActive() else communityRepo.getQuestionsNewest()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCommunityQuestion = MutableStateFlow<CommunityQuestion?>(null)
    val selectedCommunityQuestion: StateFlow<CommunityQuestion?> = _selectedCommunityQuestion.asStateFlow()

    val questionAnswers: StateFlow<List<CommunityAnswer>> = _selectedCommunityQuestion
        .flatMapLatest { question ->
            if (question != null) communityRepo.getAnswersForQuestion(question.id)
            else flowOf(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Stats
    val khatmat: StateFlow<List<KhatmaEntity>> = quranRepo.khatmat
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        downloadManager.refresh()
        // Observe settings changes and load prayer times
        viewModelScope.launch {
            prayerRepo.prayerSettings.collect { settings ->
                fetchPrayerTimes(settings)
            }
        }

        // Periodic prayer countdown update every 60 seconds
        viewModelScope.launch {
            while (true) {
                delay(60000)
                val currentSettings = prayerRepo.getSettingsOnce()
                fetchPrayerTimes(currentSettings, silent = true)
            }
        }
    }

    private fun fetchPrayerTimes(settings: PrayerSettings, silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _isPrayerLoading.value = true
            try {
                val data = prayerRepo.loadPrayerTimes(settings)
                _prayerTimes.value = data
                if (!silent) {
                    _prayerStatusMessage.value = if (data.isLiveApi) "تم تحديث مواقيت الصلاة بنجاح عبر الإنترنت" else "تم حساب المواقيت بدقة فلكية"
                    AdhanNotificationScheduler.scheduleAll(
                        getApplication(),
                        data,
                        settings.notificationsEnabled,
                        NotificationPrefs.isAzkarRemindersEnabled(getApplication())
                    )
                }
            } catch (e: Exception) {
                if (!silent) _prayerStatusMessage.value = "تعذر الاتصال بالخادم، تم تفعيل الحساب الفلكي الدقيق"
            } finally {
                if (!silent) _isPrayerLoading.value = false
            }
        }
    }

    fun refreshPrayerTimes() {
        viewModelScope.launch {
            val settings = prayerRepo.getSettingsOnce()
            fetchPrayerTimes(settings, silent = false)
        }
    }

    fun savePrayerSettings(settings: PrayerSettings) {
        viewModelScope.launch {
            prayerRepo.savePrayerSettings(settings)
            fetchPrayerTimes(settings)
        }
    }

    fun selectCountryAndCity(country: CountryInfo, city: CityInfo) {
        viewModelScope.launch {
            val current = prayerRepo.getSettingsOnce()
            val updated = current.copy(
                isAutoLocation = false,
                country = country.nameEnglish,
                countryArabic = country.nameArabic,
                city = city.nameEnglish,
                cityArabic = city.nameArabic,
                latitude = city.latitude,
                longitude = city.longitude,
                calculationMethodId = country.defaultMethodId
            )
            prayerRepo.savePrayerSettings(updated)
            fetchPrayerTimes(updated)
        }
    }

    fun setCalculationMethod(methodId: Int) {
        viewModelScope.launch {
            val current = prayerRepo.getSettingsOnce()
            val updated = current.copy(calculationMethodId = methodId)
            prayerRepo.savePrayerSettings(updated)
            fetchPrayerTimes(updated)
        }
    }

    fun setJuristicMethod(schoolId: Int) {
        viewModelScope.launch {
            val current = prayerRepo.getSettingsOnce()
            val updated = current.copy(juristicMethodId = schoolId)
            prayerRepo.savePrayerSettings(updated)
            fetchPrayerTimes(updated)
        }
    }

    fun updateManualAdjustment(prayer: String, delta: Int) {
        viewModelScope.launch {
            val current = prayerRepo.getSettingsOnce()
            val updated = when (prayer) {
                "fajr" -> current.copy(fajrAdjustmentMinutes = (current.fajrAdjustmentMinutes + delta).coerceIn(-30, 30))
                "dhuhr" -> current.copy(dhuhrAdjustmentMinutes = (current.dhuhrAdjustmentMinutes + delta).coerceIn(-30, 30))
                "asr" -> current.copy(asrAdjustmentMinutes = (current.asrAdjustmentMinutes + delta).coerceIn(-30, 30))
                "maghrib" -> current.copy(maghribAdjustmentMinutes = (current.maghribAdjustmentMinutes + delta).coerceIn(-30, 30))
                "isha" -> current.copy(ishaAdjustmentMinutes = (current.ishaAdjustmentMinutes + delta).coerceIn(-30, 30))
                else -> current
            }
            prayerRepo.savePrayerSettings(updated)
            fetchPrayerTimes(updated)
        }
    }

    fun togglePrayerNotifications(enabled: Boolean) {
        viewModelScope.launch {
            val current = prayerRepo.getSettingsOnce()
            val updated = current.copy(notificationsEnabled = enabled)
            prayerRepo.savePrayerSettings(updated)
            AdhanNotificationScheduler.scheduleAll(
                getApplication(),
                _prayerTimes.value,
                enabled,
                NotificationPrefs.isAzkarRemindersEnabled(getApplication())
            )
        }
    }

    fun setAzkarRemindersEnabled(enabled: Boolean) {
        NotificationPrefs.setAzkarRemindersEnabled(getApplication(), enabled)
        _azkarRemindersEnabled.value = enabled
        viewModelScope.launch {
            val settings = prayerRepo.getSettingsOnce()
            AdhanNotificationScheduler.scheduleAll(
                getApplication(),
                _prayerTimes.value,
                settings.notificationsEnabled,
                enabled
            )
        }
    }

    fun detectAndApplyLocation(context: Context) {
        viewModelScope.launch {
            _isPrayerLoading.value = true
            val loc = prayerRepo.detectCurrentLocation(context)
            if (loc != null) {
                val (lat, lng, names) = loc
                val current = prayerRepo.getSettingsOnce()
                val updated = current.copy(
                    isAutoLocation = true,
                    latitude = lat,
                    longitude = lng,
                    cityArabic = names.first,
                    countryArabic = names.second
                )
                prayerRepo.savePrayerSettings(updated)
                fetchPrayerTimes(updated)
                _prayerStatusMessage.value = "تم تحديد موقعك بنجاح (${names.first})"
            } else {
                _prayerStatusMessage.value = "تعذر الحصول على إحداثيات الموقع الحالي، يرجى تفعيل الـ GPS والتأكد من إذن الموقع"
                _isPrayerLoading.value = false
            }
        }
    }

    fun clearPrayerStatusMessage() {
        _prayerStatusMessage.value = null
    }

    // Quran Actions
    fun goToSurah(surahNumber: Int) {
        val surah = quranRepo.getSurah(surahNumber) ?: return
        _currentSurahNumber.value = surahNumber
        _currentPage.value = surah.startPage
        viewModelScope.launch {
            quranRepo.updateLastRead(surah.number, surah.name, 1, surah.startPage)
        }
    }

    fun goToPage(page: Int) {
        val clamped = page.coerceIn(1, 604)
        _currentPage.value = clamped
        val pageData = quranRepo.getPage(clamped)
        val surah = QuranDataProvider.surahList.find { it.name == pageData.surahName }
        if (surah != null) {
            _currentSurahNumber.value = surah.number
            viewModelScope.launch {
                quranRepo.updateLastRead(surah.number, surah.name, 1, clamped)
            }
        }
    }

    fun setQuranReadingMode(mode: QuranReadingMode) {
        _quranReadingMode.value = mode
    }

    fun setAppDarkMode(enabled: Boolean) {
        _appDarkMode.value = enabled
        appPrefs.edit().putBoolean("dark_mode", enabled).apply()
    }

    fun setQuranViewMode(mode: QuranViewMode) {
        _quranViewMode.value = mode
    }

    fun changeQuranFontSize(delta: Float) {
        _quranFontSize.value = (_quranFontSize.value + delta).coerceIn(18f, 40f)
        getApplication<Application>().getSharedPreferences("tarteeli_mushaf", Context.MODE_PRIVATE).edit().putFloat("font_size", _quranFontSize.value).apply()
    }

    fun selectAyahForTafsir(ayah: Ayah?) {
        _selectedAyahForTafsir.value = ayah
    }

    fun setShareAyah(ayah: Ayah?) {
        _shareAyahItem.value = ayah
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        _searchResults.value = quranRepo.searchQuran(query)
    }

    fun addBookmark(ayah: Ayah, note: String = "") {
        viewModelScope.launch {
            quranRepo.addBookmark(
                surahNumber = ayah.surahNumber,
                surahName = ayah.surahName,
                ayahNumber = ayah.numberInSurah,
                pageNumber = ayah.page,
                note = note
            )
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            quranRepo.deleteBookmark(bookmarkId)
        }
    }

    fun incrementWirdPage() {
        viewModelScope.launch {
            quranRepo.incrementWirdPage(1)
        }
    }

    // Audio & Radio Actions
    fun selectReciter(reciter: Reciter) {
        _selectedReciter.value = reciter
        com.example.data.audio.AyahReciters.FROM_APP_ID[reciter.id]?.let { folder ->
            try {
                getApplication<Application>().getSharedPreferences("tarteeli_mushaf", android.content.Context.MODE_PRIVATE)
                    .edit().putString("ayah_reciter", folder).apply()
            } catch (_: Exception) {}
        }
    }

    fun playRadioStation(station: RadioStation) {
        audioManager.playStream(
            url = station.streamUrl,
            title = station.name,
            subtitle = station.subtitle,
            isLiveRadio = true
        )
        viewModelScope.launch {
            quranRepo.addRadioListeningMinutes(1)
        }
    }

    fun playCairoRadio() {
        val cairo = audioRepo.radioStations.first()
        playRadioStation(cairo)
    }

    fun playSurahRecitation(reciter: Reciter, surah: Surah) {
        val formattedNumber = String.format("%03d", surah.number)
        val local = downloadManager.localFile(reciter.id, surah.number)
        val audioUrl = if (local.exists() && local.length() > 0) {
            local.absolutePath
        } else {
            "${reciter.serverUrl}$formattedNumber.mp3"
        }
        audioManager.playStream(
            url = audioUrl,
            title = "سورة ${surah.name}",
            subtitle = reciter.name,
            isLiveRadio = false,
            reciterId = reciter.id,
            surahNumber = surah.number
        )
    }

    fun togglePlayPause() {
        audioManager.togglePlayPause()
    }

    fun stopAudio() {
        audioManager.stop()
    }

    fun seekAudio(pos: Long) {
        audioManager.seekTo(pos)
    }

    val adhanVoiceManager = com.example.data.adhan.AdhanVoiceManager(getApplication())
    val customAdhanVoices = adhanVoiceManager.customVoices
    val adhanDownloadStatuses = adhanVoiceManager.statuses

    fun previewAdhanVoice(voiceId: String) {
        val custom = com.example.data.notifications.NotificationPrefs.customVoice(getApplication(), voiceId)
        if (custom != null) {
            audioManager.playStream(
                url = custom.path,
                title = custom.title,
                subtitle = "معاينة صوت الأذان",
                isLiveRadio = false
            )
        } else {
            audioManager.playResource(
                resId = com.example.data.notifications.NotificationPrefs.rawForVoice(getApplication(), voiceId),
                title = com.example.data.notifications.NotificationPrefs.voiceTitle(getApplication(), voiceId),
                subtitle = "معاينة صوت الأذان"
            )
        }
    }

    fun previewAdhanUrl(audioUrl: String, title: String) {
        audioManager.playStream(url = audioUrl, title = title, subtitle = "معاينة صوت الأذان", isLiveRadio = false)
    }

    fun addAdhanVoiceFromUri(uri: android.net.Uri, displayName: String?): Boolean {
        val v = adhanVoiceManager.addFromUri(uri, displayName) ?: return false
        com.example.data.notifications.NotificationPrefs.setVoice(getApplication(), v.id)
        com.example.data.notifications.AdhanNotificationScheduler.ensureChannels(getApplication())
        return true
    }

    fun removeCustomAdhanVoice(voiceId: String) {
        adhanVoiceManager.remove(voiceId)
        if (com.example.data.notifications.NotificationPrefs.voice(getApplication()) == voiceId) {
            com.example.data.notifications.NotificationPrefs.setVoice(getApplication(), "egypt")
            com.example.data.notifications.AdhanNotificationScheduler.ensureChannels(getApplication())
        }
    }

    fun downloadAdhan(item: com.example.data.adhan.AdhanItem) = adhanVoiceManager.download(item)

    fun playAdhan(adhan: AdhanItem) {
        audioManager.playStream(
            url = adhan.audioUrl,
            title = adhan.title,
            subtitle = adhan.muezzin,
            isLiveRadio = false
        )
    }

    fun downloadSurah(reciter: Reciter, surah: Surah) {
        downloadManager.download(reciter, surah.number)
    }

    fun downloadedSurahs(): List<com.example.data.download.DownloadedSurah> =
        downloadManager.listDownloaded { id -> audioRepo.recitersList.firstOrNull { it.id == id }?.name }

    // ---- الأوديو المحمّل من شاشة المصحف: نفس ملفات التنزيل، تشتغل بدون نت ----

    /** القارئ اللي بيقرأ آية بآية في المصحف -> قارئ التطبيق اللي عنده تنزيل سورة كاملة */
    fun reciterIdForAyahFolder(folder: String): String? =
        audioRepo.recitersList.firstOrNull {
            com.example.data.audio.AyahReciters.FROM_APP_ID[it.id] == folder
        }?.id

    /** ملف السورة المحمّل على الجهاز (لو موجود) */
    fun downloadedSurahPath(folder: String, surahNumber: Int): String? {
        val id = reciterIdForAyahFolder(folder) ?: return null
        val f = downloadManager.localFile(id, surahNumber)
        return if (f.exists() && f.length() > 0) f.absolutePath else null
    }

    /** نسبة التنزيل الجارية، أو null لو مش بيتنزّل دلوقتي */
    fun surahDownloadProgress(folder: String, surahNumber: Int): Float? {
        val id = reciterIdForAyahFolder(folder) ?: return null
        val st = downloadManager.status(id, surahNumber)
        return (st as? com.example.data.download.SurahDownloadStatus.Downloading)?.progress
    }

    /** تنزيل السورة من نفس مدير التنزيل اللي بيستخدمه قسم القرآن */
    fun downloadSurahForAyahFolder(folder: String, surahNumber: Int) {
        val reciter = audioRepo.recitersList.firstOrNull {
            com.example.data.audio.AyahReciters.FROM_APP_ID[it.id] == folder
        } ?: return
        downloadManager.download(reciter, surahNumber)
    }

    fun playDownloaded(d: com.example.data.download.DownloadedSurah) {
        val name = QuranDataProvider.surahList.firstOrNull { it.number == d.surahNumber }?.name ?: d.surahNumber.toString()
        audioManager.playStream(
            url = d.path,
            title = "سورة $name",
            subtitle = d.reciterName,
            isLiveRadio = false,
            reciterId = d.reciterId,
            surahNumber = d.surahNumber
        )
    }

    fun deleteSurahDownload(reciterId: String, surahNumber: Int) {
        downloadManager.delete(reciterId, surahNumber)
    }

    fun toggleFavoriteTrack(reciter: Reciter, surah: Surah) {
        val formattedNumber = String.format("%03d", surah.number)
        val audioUrl = "${reciter.serverUrl}$formattedNumber.mp3"
        viewModelScope.launch {
            audioRepo.toggleFavorite(reciter.id, reciter.name, surah.number, surah.name, audioUrl)
        }
    }

    // Azkar & Tasbeeh Actions
    fun incrementZikrCount(categoryId: String, itemId: Int) {
        val categories = _azkarCategories.value.toMutableList()
        val catIdx = categories.indexOfFirst { it.id == categoryId }
        if (catIdx != -1) {
            val cat = categories[catIdx]
            val items = cat.items.toMutableList()
            val itemIdx = items.indexOfFirst { it.id == itemId }
            if (itemIdx != -1) {
                val item = items[itemIdx]
                val newCount = (item.currentCount + 1).coerceAtMost(item.targetCount)
                items[itemIdx] = item.copy(currentCount = newCount)
                categories[catIdx] = cat.copy(items = items)
                _azkarCategories.value = categories
                incrementTasbeehQuick(1)
            }
        }
    }

    fun resetCategoryAzkar(categoryId: String) {
        val categories = _azkarCategories.value.toMutableList()
        val catIdx = categories.indexOfFirst { it.id == categoryId }
        if (catIdx != -1) {
            val cat = categories[catIdx]
            val items = cat.items.map { it.copy(currentCount = 0) }
            categories[catIdx] = cat.copy(items = items)
            _azkarCategories.value = categories
        }
    }

    fun setActiveAzkarCategoryIndex(index: Int) {
        _activeAzkarCategoryIndex.value = index
    }

    fun selectTasbeehPreset(preset: TasbeehPreset) {
        _activeTasbeehPreset.value = preset
        _currentTasbeehCount.value = 0
    }

    fun tapTasbeeh() {
        _currentTasbeehCount.value = _currentTasbeehCount.value + 1
        incrementTasbeehQuick(1)
    }

    fun resetTasbeeh() {
        if (_currentTasbeehCount.value > 0) {
            viewModelScope.launch {
                azkarRepo.logTasbeeh(_activeTasbeehPreset.value.text, _currentTasbeehCount.value)
            }
        }
        _currentTasbeehCount.value = 0
    }

    private fun incrementTasbeehQuick(amount: Int = 1) {
        viewModelScope.launch {
            quranRepo.incrementTasbeeh(amount)
        }
    }

    // Community Actions
    fun setCommunitySort(byMostActive: Boolean) {
        _communitySortByMostActive.value = byMostActive
    }

    private val islamQaService = com.example.data.network.IslamQaService()
    private val _islamQaResult = MutableStateFlow<com.example.data.network.IslamQaResult?>(null)
    val islamQaResult: StateFlow<com.example.data.network.IslamQaResult?> = _islamQaResult.asStateFlow()
    private val _islamQaLoading = MutableStateFlow(false)
    val islamQaLoading: StateFlow<Boolean> = _islamQaLoading.asStateFlow()

    fun selectCommunityQuestion(question: CommunityQuestion?) {
        _selectedCommunityQuestion.value = question
        _islamQaResult.value = null
        if (question != null) {
            fetchIslamQaAnswer(question.title)
        }
    }

    fun retryIslamQa() {
        _selectedCommunityQuestion.value?.let { fetchIslamQaAnswer(it.title) }
    }

    private fun fetchIslamQaAnswer(query: String) {
        if (query.isBlank()) return
        _islamQaLoading.value = true
        viewModelScope.launch {
            try {
                _islamQaResult.value = islamQaService.searchAnswer(query.trim())
            } catch (_: Exception) {
                _islamQaResult.value = com.example.data.network.IslamQaResult.NetworkError
            } finally {
                _islamQaLoading.value = false
            }
        }
    }

    fun askQuestion(title: String, content: String, category: String, authorName: String) {
        viewModelScope.launch {
            val id = communityRepo.askQuestion(title, content, category, authorName)
            val inserted = dao.getQuestionById(id)
            if (inserted != null) {
                _selectedCommunityQuestion.value = CommunityQuestion(
                    id = inserted.id,
                    authorName = inserted.authorName,
                    authorAvatarSeed = inserted.authorAvatarSeed,
                    title = inserted.title,
                    content = inserted.content,
                    category = inserted.category,
                    timestamp = inserted.timestamp,
                    likesCount = inserted.likesCount,
                    isLikedByMe = inserted.isLikedByMe,
                    isSolved = inserted.isSolved
                )
            }
        }
    }

    fun postAnswer(questionId: Long, content: String, authorName: String, authorTitle: String) {
        viewModelScope.launch {
            communityRepo.postAnswer(questionId, content, authorName, authorTitle)
        }
    }

    fun toggleQuestionLike(questionId: Long) {
        viewModelScope.launch {
            communityRepo.toggleQuestionLike(questionId)
        }
    }

    fun toggleAnswerLike(answer: CommunityAnswer) {
        viewModelScope.launch {
            communityRepo.toggleAnswerLike(answer)
        }
    }

    fun markBestAnswer(questionId: Long, answerId: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            communityRepo.markBestAnswer(questionId, answerId, currentStatus)
        }
    }

    // Stats & Khatmat Actions
    fun createKhatma(title: String, days: Int) {
        viewModelScope.launch {
            quranRepo.createKhatma(title, days)
        }
    }

    /** خلص ورد يوم معيّن: بيتحفظ كمكتمل، والختمة بتتقفل لو كل الأيام خلصت. */
    fun completeKhatmaDay(khatma: KhatmaEntity, dayIndex: Int) {
        val ctx: Context = getApplication()
        val done = com.example.data.more.MoreStore.khatmaDoneDays(ctx, khatma.id) + dayIndex
        com.example.data.more.MoreStore.setKhatmaDoneDays(ctx, khatma.id, done)
        val lastPage = com.example.data.more.KhatmaPlan.dayPages(khatma.targetDays, dayIndex).last
        viewModelScope.launch {
            when {
                done.size >= khatma.targetDays -> quranRepo.updateKhatmaProgress(khatma, khatma.totalPages)
                lastPage > khatma.currentPagesRead -> quranRepo.updateKhatmaProgress(khatma, lastPage)
            }
        }
    }

    fun deleteKhatma(khatma: KhatmaEntity) {
        com.example.data.more.MoreStore.clearKhatmaDays(getApplication(), khatma.id)
        viewModelScope.launch { quranRepo.deleteKhatma(khatma) }
    }

    fun updateKhatmaPages(khatma: KhatmaEntity, pagesRead: Int) {
        viewModelScope.launch {
            quranRepo.updateKhatmaProgress(khatma, pagesRead)
        }
    }

    // Hadith & Seerah States & Actions
    val hadithBooks = hadithRepo.books
    val allHadiths = hadithRepo.getAllHadiths()
    val seerahList = hadithRepo.seerahList
    val hadithOfTheDay = hadithRepo.getHadithOfTheDay()

    val favoriteHadiths = hadithRepo.favoriteHadiths
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedHadithBookId = MutableStateFlow<String?>(null)
    val selectedHadithBookId: StateFlow<String?> = _selectedHadithBookId.asStateFlow()

    private val _selectedHadithChapterId = MutableStateFlow<String?>(null)
    val selectedHadithChapterId: StateFlow<String?> = _selectedHadithChapterId.asStateFlow()

    private val _hadithSearchQuery = MutableStateFlow("")
    val hadithSearchQuery: StateFlow<String> = _hadithSearchQuery.asStateFlow()

    private val _selectedSeerahEra = MutableStateFlow<SeerahEra?>(null)
    val selectedSeerahEra: StateFlow<SeerahEra?> = _selectedSeerahEra.asStateFlow()

    private val _seerahSearchQuery = MutableStateFlow("")
    val seerahSearchQuery: StateFlow<String> = _seerahSearchQuery.asStateFlow()

    fun selectHadithBook(bookId: String?) {
        _selectedHadithBookId.value = bookId
        _selectedHadithChapterId.value = null
    }

    fun selectHadithChapter(chapterId: String?) {
        _selectedHadithChapterId.value = chapterId
    }

    fun setHadithSearchQuery(query: String) {
        _hadithSearchQuery.value = query
    }

    fun selectSeerahEra(era: SeerahEra?) {
        _selectedSeerahEra.value = era
    }

    fun setSeerahSearchQuery(query: String) {
        _seerahSearchQuery.value = query
    }

    fun toggleHadithFavorite(hadith: HadithItem) {
        viewModelScope.launch {
            hadithRepo.toggleFavorite(hadith)
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}

class TarteeliViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TarteeliViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TarteeliViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
