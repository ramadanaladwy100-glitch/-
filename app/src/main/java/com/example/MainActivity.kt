package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.*
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import com.example.ui.viewmodel.TarteeliViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: TarteeliViewModel by viewModels {
        TarteeliViewModelFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                // Ensure natural RTL layout direction for Arabic Quran App
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TarteeliMainApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun TarteeliMainApp(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val isPrayerSettingsOpen by viewModel.isPrayerSettingsOpen.collectAsState()

    if (isPrayerSettingsOpen) {
        BackHandler {
            viewModel.closePrayerSettings()
        }
        PrayerSettingsScreen(
            viewModel = viewModel,
            onNavigateBack = { viewModel.closePrayerSettings() }
        )
    } else {
        Scaffold(
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                ) {
                    // Persistent Floating Mini-Player
                    MiniPlayerBar(
                        playback = playbackState,
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onStop = { viewModel.stopAudio() },
                        onOpenFullPlayer = { viewModel.setTab(AppNavTab.AUDIO) }
                    )

                    // Material 3 Navigation Bar
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        modifier = Modifier.testTag("main_navigation_bar")
                    ) {
                        AppNavTab.entries.forEach { tab ->
                            val isSelected = currentTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { viewModel.setTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = when (tab) {
                                            AppNavTab.HOME -> if (isSelected) Icons.Default.Home else Icons.Default.Home
                                            AppNavTab.QURAN -> if (isSelected) Icons.Default.MenuBook else Icons.Default.Book
                                            AppNavTab.HADITH -> if (isSelected) Icons.Default.AutoStories else Icons.Default.HistoryEdu
                                            AppNavTab.AUDIO -> if (isSelected) Icons.Default.Radio else Icons.Default.Headphones
                                            AppNavTab.AZKAR -> if (isSelected) Icons.Default.Favorite else Icons.Default.FavoriteBorder
                                            AppNavTab.COMMUNITY -> if (isSelected) Icons.Default.Forum else Icons.Default.ChatBubbleOutline
                                            AppNavTab.STATS -> if (isSelected) Icons.Default.Analytics else Icons.Default.BarChart
                                        },
                                        contentDescription = tab.title,
                                        tint = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = GoldAccent.copy(alpha = 0.2f),
                                    selectedIconColor = EmeraldPrimary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tabTransition"
                ) { tab ->
                    when (tab) {
                        AppNavTab.HOME -> HomeScreen(viewModel = viewModel)
                        AppNavTab.QURAN -> QuranScreen(viewModel = viewModel)
                        AppNavTab.HADITH -> HadithScreen(viewModel = viewModel)
                        AppNavTab.AUDIO -> AudioScreen(viewModel = viewModel)
                        AppNavTab.AZKAR -> AzkarScreen(viewModel = viewModel)
                        AppNavTab.COMMUNITY -> CommunityScreen(viewModel = viewModel)
                        AppNavTab.STATS -> StatsScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
