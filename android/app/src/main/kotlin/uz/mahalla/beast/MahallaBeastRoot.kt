package uz.mahalla.beast

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import uz.mahalla.beast.core.designsystem.art.BackdropVariant
import uz.mahalla.beast.core.designsystem.art.MahallaBackdrop
import uz.mahalla.beast.core.designsystem.components.MBLoadingState
import uz.mahalla.beast.core.designsystem.theme.DisplayFont
import uz.mahalla.beast.core.designsystem.theme.EyebrowStyle
import uz.mahalla.beast.core.navigation.MBBottomBar
import uz.mahalla.beast.core.navigation.MainTab
import uz.mahalla.beast.core.navigation.Routes
import uz.mahalla.beast.domain.model.AuthSessionState
import uz.mahalla.beast.feature.auth.ForgotPasswordScreen
import uz.mahalla.beast.feature.auth.LoginScreen
import uz.mahalla.beast.feature.auth.ResetPasswordScreen
import uz.mahalla.beast.feature.auth.SignUpScreen
import uz.mahalla.beast.feature.auth.VerifyEmailScreen
import uz.mahalla.beast.feature.auth.WelcomeScreen
import uz.mahalla.beast.feature.beast.BeastScreen
import uz.mahalla.beast.feature.events.EventsScreen
import uz.mahalla.beast.feature.guest.GuestDistrictScreen
import uz.mahalla.beast.feature.home.HomeScreen
import uz.mahalla.beast.feature.inventory.ShopScreen
import uz.mahalla.beast.feature.onboarding.OnboardingScreen
import uz.mahalla.beast.feature.profile.ProfileScreen
import uz.mahalla.beast.feature.ranking.RankingScreen
import uz.mahalla.beast.feature.tasks.TasksScreen

@Composable
fun MahallaBeastRoot(viewModel: MainViewModel) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val inRecovery by viewModel.inRecovery.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when {
            inRecovery -> AuthNavHost(
                startDestination = Routes.RESET_PASSWORD,
                onRecoveryCompleted = viewModel::onRecoveryCompleted,
            )

            session is AuthSessionState.Loading -> BrandedLoading()

            session is AuthSessionState.Unauthenticated -> AuthNavHost()

            session is AuthSessionState.Authenticated -> when (accountState) {
                AccountState.READY -> MainNavHost()
                AccountState.ONBOARDING -> OnboardingScreen(onFinished = viewModel::onOnboardingFinished)
                AccountState.UNKNOWN, AccountState.CHECKING -> BrandedLoading()
            }
        }
    }
}

@Composable
private fun BrandedLoading() {
    MahallaBackdrop(variant = BackdropVariant.DAWN, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(120.dp))
            Text(
                text = "MAHALLA BEAST",
                style = EyebrowStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplayFont),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(24.dp))
            MBLoadingState(modifier = Modifier.height(180.dp))
        }
    }
}

@Composable
private fun AuthNavHost(
    startDestination: String = Routes.WELCOME,
    onRecoveryCompleted: () -> Unit = {},
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onSignIn = { navController.navigate(Routes.LOGIN) },
                onSignUp = { navController.navigate(Routes.SIGN_UP) },
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                onBack = { navController.popBackStack() },
                onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onSignUp = { navController.navigate(Routes.SIGN_UP) { launchSingleTop = true } },
            )
        }
        composable(Routes.SIGN_UP) {
            SignUpScreen(
                onBack = { navController.popBackStack() },
                onLogin = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.WELCOME)
                        launchSingleTop = true
                    }
                },
                onVerifyEmail = { email -> navController.navigate(Routes.verifyEmail(email)) },
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Routes.VERIFY_EMAIL,
            arguments = listOf(navArgument("email") { type = NavType.StringType; defaultValue = "" }),
        ) { entry ->
            VerifyEmailScreen(
                email = entry.arguments?.getString("email").orEmpty(),
                onBack = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.WELCOME)
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.RESET_PASSWORD) {
            ResetPasswordScreen(onCompleted = onRecoveryCompleted)
        }
    }
}

@Composable
private fun MainNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTab = MainTab.fromRoute(currentRoute)

    NotificationPermissionEffect()

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
        ) {
            mainTabs(navController)
        }
        AnimatedVisibility(
            visible = selectedTab != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            MBBottomBar(
                selected = selectedTab,
                onSelect = { tab -> navController.navigateToTab(tab.route) },
            )
        }
    }
}

private fun NavGraphBuilder.mainTabs(navController: NavHostController) {
    composable(Routes.HOME) {
        HomeScreen(
            onOpenTasks = { navController.navigateToTab(Routes.TASKS) },
            onOpenBeast = { navController.navigateToTab(Routes.BEAST) },
            onOpenEvents = { navController.navigate(Routes.EVENTS) },
            onOpenShop = { navController.navigate(Routes.SHOP) },
            onNeedsOnboarding = { navController.navigate(Routes.ONBOARDING) },
        )
    }
    composable(Routes.BEAST) { BeastScreen() }
    composable(Routes.TASKS) { TasksScreen() }
    composable(Routes.RANKING) {
        RankingScreen(
            onOpenDistrict = { districtId -> navController.navigate(Routes.guestDistrict(districtId)) },
        )
    }
    composable(Routes.PROFILE) { ProfileScreen() }
    composable(Routes.EVENTS) { EventsScreen(onBack = { navController.popBackStack() }) }
    composable(Routes.SHOP) { ShopScreen(onBack = { navController.popBackStack() }) }
    composable(
        route = "${Routes.GUEST_DISTRICT}/{districtId}",
        arguments = listOf(navArgument("districtId") { type = NavType.StringType }),
    ) {
        GuestDistrictScreen(onBack = { navController.popBackStack() })
    }
    composable(Routes.ONBOARDING) {
        OnboardingScreen(
            onFinished = {
                navController.navigate(Routes.HOME) {
                    popUpTo(Routes.HOME) { inclusive = true }
                    launchSingleTop = true
                }
            },
        )
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun NotificationPermissionEffect() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (!requested && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requested = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
