package com.agentwatch.app.ui.navigation

import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agentwatch.app.data.firewall.LocalVpnService
import com.agentwatch.app.ui.alert.AlertDetailScreen
import com.agentwatch.app.ui.home.HomeScreen
import com.agentwatch.app.ui.home.MainViewModel
import com.agentwatch.app.ui.onboarding.OnboardingScreen

private const val HOME = "home"
private const val ALERT = "alert/{pkg}"
private const val ONBOARDING = "onboarding"

@Composable
fun AppNav(vm: MainViewModel) {
    val nav = rememberNavController()
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    NavHost(navController = nav, startDestination = HOME) {
        composable(HOME) {
            HomeScreen(
                state = state,
                onScan = vm::runHealthCheck,
                onElderModeChange = vm::setElderMode,
                onAppClick = { pkg -> nav.navigate("alert/$pkg") },
                onOpenOnboarding = { nav.navigate(ONBOARDING) }
            )
        }
        composable(ALERT, arguments = listOf(navArgument("pkg") { type = NavType.StringType })) { entry ->
            val pkg = entry.arguments?.getString("pkg")
            AlertDetailScreen(
                app = state.result.apps.firstOrNull { it.packageName == pkg },
                elder = state.elderMode,
                onBack = { nav.popBackStack() },
                onToggleBlock = { blocked -> pkg?.let { vm.setBlocked(it, blocked) } }
            )
        }
        composable(ONBOARDING) {
            OnboardingScreen(
                elderMode = state.elderMode,
                onGrantNotificationAccess = {
                    try {
                        val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        val intent = Intent(Settings.ACTION_SETTINGS)
                        context.startActivity(intent)
                    }
                },
                onGrantUsageStatsAccess = {
                    try {
                        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        val intent = Intent(Settings.ACTION_SETTINGS)
                        context.startActivity(intent)
                    }
                },
                onGrantVpnPermission = {
                    val vpnIntent = VpnService.prepare(context)
                    if (vpnIntent != null) {
                        context.startActivity(vpnIntent)
                    } else {
                        LocalVpnService.start(context)
                    }
                },
                onComplete = { nav.popBackStack() }
            )
        }
    }
}
