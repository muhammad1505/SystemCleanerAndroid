package com.example.systemcleaner

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.screens.AppsScreen
import com.example.systemcleaner.ui.screens.BatteryScreen
import com.example.systemcleaner.ui.screens.DeviceScreen
import com.example.systemcleaner.ui.screens.EmptyFoldersScreen
import com.example.systemcleaner.ui.screens.HomeScreen
import com.example.systemcleaner.ui.screens.NetworkScreen
import com.example.systemcleaner.ui.screens.RamScreen
import com.example.systemcleaner.ui.screens.SettingsScreen
import com.example.systemcleaner.ui.screens.StorageScreen
import com.example.systemcleaner.ui.screens.ToolsScreen
import com.example.systemcleaner.ui.screens.WhatsAppScreen
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.Bg
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.SystemCleanerTheme
import com.example.systemcleaner.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            SystemCleanerTheme {
                SystemCleanerApp()
            }
        }
    }
}

private enum class Screen {
    HOME, STORAGE, WHATSAPP, EMPTY_FOLDERS, RAM, NETWORK, DEVICE, APPS, BATTERY, TOOLS, SETTINGS
}

private enum class Tab(val label: String, val icon: ImageVector, val root: Screen) {
    HOME("Beranda", Icons.Rounded.Home, Screen.HOME),
    CLEAN("Bersihkan", Icons.Rounded.CleaningServices, Screen.STORAGE),
    TOOLS("Perkakas", Icons.Rounded.GridView, Screen.TOOLS),
    DEVICE("Perangkat", Icons.Rounded.PhoneAndroid, Screen.DEVICE),
}

private fun tabFor(screen: Screen): Tab = when (screen) {
    Screen.HOME -> Tab.HOME
    Screen.STORAGE, Screen.WHATSAPP, Screen.EMPTY_FOLDERS -> Tab.CLEAN
    Screen.TOOLS, Screen.RAM, Screen.NETWORK, Screen.APPS, Screen.SETTINGS -> Tab.TOOLS
    Screen.DEVICE, Screen.BATTERY -> Tab.DEVICE
}

@Composable
fun SystemCleanerApp() {
    var currentName by rememberSaveable { mutableStateOf(Screen.HOME.name) }
    val current = Screen.valueOf(currentName)
    val backStack = remember { mutableStateListOf<Screen>() }

    fun navigate(target: Screen) {
        if (target == current) return
        backStack.add(current)
        currentName = target.name
    }

    fun goBack() {
        if (backStack.isNotEmpty()) {
            currentName = backStack.removeAt(backStack.lastIndex).name
        } else {
            currentName = Screen.HOME.name
        }
    }

    fun selectTab(tab: Tab) {
        backStack.clear()
        currentName = tab.root.name
    }

    BackHandler(enabled = current !in setOf(Screen.HOME, Screen.STORAGE, Screen.TOOLS, Screen.DEVICE)) {
        goBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0C161A), Bg, Bg))),
    ) {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            when (current) {
                Screen.HOME -> HomeScreen(
                    onOpenStorage = { navigate(Screen.STORAGE) },
                    onOpenWhatsApp = { navigate(Screen.WHATSAPP) },
                    onOpenRam = { navigate(Screen.RAM) },
                    onOpenNetwork = { navigate(Screen.NETWORK) },
                    onOpenDevice = { navigate(Screen.DEVICE) },
                    onOpenBattery = { navigate(Screen.BATTERY) },
                    onOpenApps = { navigate(Screen.APPS) },
                    onOpenSettings = { navigate(Screen.SETTINGS) },
                )
                Screen.STORAGE -> StorageScreen(
                    onOpenWhatsApp = { navigate(Screen.WHATSAPP) },
                    onOpenEmptyFolders = { navigate(Screen.EMPTY_FOLDERS) },
                )
                Screen.WHATSAPP -> WhatsAppScreen(onBack = { goBack() })
                Screen.EMPTY_FOLDERS -> EmptyFoldersScreen(onBack = { goBack() })
                Screen.RAM -> RamScreen(onBack = { goBack() })
                Screen.NETWORK -> NetworkScreen(onBack = { goBack() })
                Screen.DEVICE -> DeviceScreen(
                    onOpenBattery = { navigate(Screen.BATTERY) },
                    onOpenApps = { navigate(Screen.APPS) },
                )
                Screen.APPS -> AppsScreen(onBack = { goBack() })
                Screen.BATTERY -> BatteryScreen(onBack = { goBack() })
                Screen.TOOLS -> ToolsScreen(
                    onOpenWhatsApp = { navigate(Screen.WHATSAPP) },
                    onOpenRam = { navigate(Screen.RAM) },
                    onOpenNetwork = { navigate(Screen.NETWORK) },
                    onOpenDevice = { navigate(Screen.DEVICE) },
                    onOpenBattery = { navigate(Screen.BATTERY) },
                    onOpenApps = { navigate(Screen.APPS) },
                    onOpenSettings = { navigate(Screen.SETTINGS) },
                )
                Screen.SETTINGS -> SettingsScreen(onBack = { goBack() })
            }
        }

        AppBottomBar(
            selected = tabFor(current),
            onSelect = ::selectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun AppBottomBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Card,
            border = BorderStroke(1.dp, Stroke),
            shadowElevation = 14.dp,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp)) {
                Tab.entries.forEach { tab ->
                    val active = tab == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (active) Accent.copy(alpha = 0.13f) else Color.Transparent)
                            .clickable { onSelect(tab) }
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) Accent else TextSecondary,
                            modifier = Modifier.width(21.dp).height(21.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Accent else TextSecondary,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 10.sp,
                        )
                    }
                }
            }
        }
    }
}
