package io.github.agaruppa.minislauncher.ui.settings

import android.os.Process
import io.github.agaruppa.minislauncher.data.backup.LauncherBackupRepository
import io.github.agaruppa.minislauncher.data.db.FavoriteDao
import io.github.agaruppa.minislauncher.data.db.FolderDao
import io.github.agaruppa.minislauncher.data.model.AppInfo
import io.github.agaruppa.minislauncher.data.model.FavoriteApp
import io.github.agaruppa.minislauncher.data.model.FolderApp
import io.github.agaruppa.minislauncher.data.model.HomeFolder
import io.github.agaruppa.minislauncher.data.model.HomeShortcut
import io.github.agaruppa.minislauncher.data.model.QuickChip
import io.github.agaruppa.minislauncher.data.model.QuickChipAction
import io.github.agaruppa.minislauncher.data.repository.AppRepository
import io.github.agaruppa.minislauncher.data.repository.HomeFolderRepository
import io.github.agaruppa.minislauncher.data.repository.HomePrefs
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.data.widget.HomeWidgetHostManager
import io.github.agaruppa.minislauncher.util.MainDispatcherRule
import io.github.agaruppa.minislauncher.util.ThemeMode
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userHandle = Process.myUserHandle()
    private lateinit var appListFlow: MutableStateFlow<List<AppInfo>>
    private lateinit var hiddenKeysFlow: MutableStateFlow<Set<String>>
    private lateinit var prefsRepository: PrefsRepository
    private lateinit var viewModel: SettingsViewModel

    private fun app(
        label: String,
        pkg: String,
        serial: Long = 0L,
        isPrivate: Boolean = false,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.MainActivity",
        userHandle = userHandle,
        userSerialNumber = serial,
        isPrivateSpace = isPrivate,
    )

    @Before
    fun setUp() {
        appListFlow = MutableStateFlow(emptyList())
        hiddenKeysFlow = MutableStateFlow(emptySet())
        val appRepository = mockk<AppRepository>(relaxed = true) {
            every { appList } returns appListFlow
        }
        prefsRepository = mockk(relaxed = true) {
            every { homePrefs } returns MutableStateFlow(HomePrefs())
            every { themeMode } returns MutableStateFlow(ThemeMode.SYSTEM)
            every { customAppLabels } returns MutableStateFlow(emptyMap())
            every { customAppIcons } returns MutableStateFlow(emptyMap())
            every { hiddenAppKeys } returns hiddenKeysFlow
        }
        val favoriteDao = mockk<FavoriteDao>(relaxed = true) {
            every { getAllFavorites() } returns MutableStateFlow(emptyList<FavoriteApp>())
        }
        val folderDao = mockk<FolderDao>(relaxed = true) {
            every { observeAllFolders() } returns MutableStateFlow(emptyList<HomeFolder>())
            every { observeAllFolderApps() } returns MutableStateFlow(emptyList<FolderApp>())
        }
        val homeFolderRepository = mockk<HomeFolderRepository>(relaxed = true) {
            every { observeHomeShortcuts() } returns MutableStateFlow(emptyList<HomeShortcut>())
        }
        viewModel = SettingsViewModel(
            prefsRepository = prefsRepository,
            favoriteDao = favoriteDao,
            folderDao = folderDao,
            homeFolderRepository = homeFolderRepository,
            appRepository = appRepository,
            widgetHostManager = mockk<HomeWidgetHostManager>(relaxed = true),
            backupRepository = mockk<LauncherBackupRepository>(relaxed = true),
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
    }

    @Test
    fun `hiddenApps excludes Private Space and keeps only hidden installed apps`() = runTest {
        val visible = app("Notes", "com.notes")
        val hiddenPersonal = app("Browser", "com.browser")
        val hiddenPrivate = app("Vault", "com.vault", serial = 15L, isPrivate = true)
        appListFlow.value = listOf(visible, hiddenPersonal, hiddenPrivate)
        hiddenKeysFlow.value = setOf(hiddenPersonal.appKey, hiddenPrivate.appKey, "com.removed|0")

        val job = backgroundScope.launch { viewModel.hiddenApps.collect {} }
        val result = viewModel.hiddenApps.first { it.isNotEmpty() }
        assertEquals(listOf(hiddenPersonal), result)
        job.cancel()
    }

    @Test
    fun `saveQuickChips strips Private Space app chips before persisting`() = runTest {
        val personal = app("Camera", "com.camera")
        val privateApp = app("Secret", "com.secret", serial = 15L, isPrivate = true)
        appListFlow.value = listOf(personal, privateApp)
        val job = backgroundScope.launch { viewModel.appList.collect {} }
        viewModel.appList.first { it.size == 2 }

        val chips = listOf(
            QuickChip.Action(QuickChipAction.SEARCH),
            QuickChip.App(personal.appKey),
            QuickChip.App(privateApp.appKey),
        )
        viewModel.saveQuickChips(chips)

        coVerify(exactly = 1) {
            prefsRepository.setQuickChips(
                listOf(
                    QuickChip.Action(QuickChipAction.SEARCH),
                    QuickChip.App(personal.appKey),
                )
            )
        }
        job.cancel()
    }
}
