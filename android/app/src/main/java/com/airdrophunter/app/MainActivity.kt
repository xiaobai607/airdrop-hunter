package com.airdrophunter.app

import android.content.Context
import android.content.Intent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.airdrophunter.app.data.ProjectDto
import com.airdrophunter.app.data.officialIdentifier
import com.airdrophunter.app.data.TokenStore
import com.airdrophunter.app.data.GlobalSyncScheduler
import com.airdrophunter.app.data.CacheStore
import com.airdrophunter.app.ui.components.AppBottomBar
import com.airdrophunter.app.ui.components.AppNavigationItem
import com.airdrophunter.app.ui.theme.AirdropHunterTheme
import com.airdrophunter.app.ui.theme.AppDesignTokens
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    @Volatile private var startupReady = false
    private val startupTokenState = mutableStateOf<String?>(null)

    override fun onStart() {
        super.onStart()
        val shouldSchedule = synchronized(startupSyncLock) {
            if (startupSyncScheduled) false else {
                startupSyncScheduled = true
                true
            }
        }
        if (!shouldSchedule) return
        // Schedule background work once per process, off the UI thread; Home renders Room cache first.
        lifecycleScope.launch(Dispatchers.IO) {
            GlobalSyncScheduler.ensurePeriodic(applicationContext)
            GlobalSyncScheduler.enqueueNow(applicationContext)
            GlobalSyncScheduler.enqueueDynamicCatalogWarmup(applicationContext)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWeb3TransactionCallback(intent)
    }

    private fun handleWeb3TransactionCallback(source: Intent?) {
        val uri = source?.data ?: return
        if (uri.scheme != "airdrophunter" || uri.host != "tx_callback") return

        val draftId = uri.getQueryParameter("draftId") ?: return
        val state = uri.getQueryParameter("state") ?: return
        val txHash = uri.getQueryParameter("txHash") ?: return
        val chainId = uri.getQueryParameter("chainId")?.toLongOrNull() ?: return
        if (!com.airdrophunter.app.data.Web3TransactionRepository.isValidTxHash(txHash)) return

        lifecycleScope.launch(Dispatchers.IO) {
            val app = application as? AirdropHunterApplication ?: return@launch
            val accepted = runCatching {
                app.appContainer.web3TransactionRepository.attachCallbackHash(
                    draftId = draftId,
                    callbackState = state,
                    chainId = chainId,
                    hash = txHash
                )
            }.getOrDefault(false)
            if (accepted) {
                com.airdrophunter.app.data.Web3ReceiptScheduler.enqueue(
                    applicationContext, draftId
                )
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        applicationContext,
                        getString(R.string.main_wallet_callback_invalid),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !startupReady }
        super.onCreate(savedInstanceState)
        handleWeb3TransactionCallback(intent)
        lifecycleScope.launch {
            val token = try {
                withContext(Dispatchers.IO) { TokenStore.readTokenBlocking() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            startupTokenState.value = token
            startupReady = true
        }
        setContent {
            AirdropHunterTheme {
                val darkSystem = isSystemInDarkTheme()
                val barColor = MaterialTheme.colorScheme.background.toArgb()
                SideEffect {
                    window.statusBarColor = barColor
                    window.navigationBarColor = barColor
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = if (darkSystem) 0 else
                        android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                        android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                }
                val initialToken by remember { startupTokenState }
                val token by TokenStore.observeToken(applicationContext).collectAsStateWithLifecycle(initialValue = initialToken)
                // Keep a legacy local namespace stable without treating it as a login session.
                val localScopeKey = remember(token) { CacheStore.accountScopeKey(token) }
                AirdropHunterApp(
                    isGuest = true,
                    sessionScopeKey = localScopeKey,
                    onRequireAuth = {
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.main_auth_unavailable),
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onLogout = {},
                    onOpenAuth = {
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.main_auth_unavailable),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                )
            }
        }
    }
}
private val startupSyncLock = Any()
@Volatile private var startupSyncScheduled = false

private data class Destination(val label: Int, val icon: ImageVector)

private enum class AppOverlay { NONE, SOURCES, AIRDROP_HUB, AIRDROP_CAMPAIGNS, WALLET_MANAGER, PROJECT_LIBRARY, GLOBAL_SEARCH, MARKET_DETAIL, TRON_ENERGY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AirdropHunterApp(
    isGuest: Boolean,
    sessionScopeKey: String,
    onRequireAuth: () -> Unit,
    onLogout: () -> Unit,
    onOpenAuth: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabStateHolder = rememberSaveableStateHolder()
    var activeOverlay by rememberSaveable { mutableStateOf(AppOverlay.NONE) }
    var selectedMarketSymbol by rememberSaveable { mutableStateOf("BTC") }
    var selectedProject by remember { mutableStateOf<ProjectDto?>(null) }
    var selectedCommunityProject by remember { mutableStateOf<ProjectDto?>(null) }
    var reopenAccountingAfterWalletManager by rememberSaveable { mutableStateOf(false) }
    var launchWalletConnectOnOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(activeOverlay, reopenAccountingAfterWalletManager) {
        if (activeOverlay == AppOverlay.NONE && reopenAccountingAfterWalletManager) {
            reopenAccountingAfterWalletManager = false
            tab = 3
        }
    }

    // Never leave a previous account's secondary screen or editor alive after a session switch.
    LaunchedEffect(sessionScopeKey) {
        activeOverlay = AppOverlay.NONE
        selectedProject = null
        selectedCommunityProject = null
    }

    val hasSecondaryDestination = activeOverlay != AppOverlay.NONE || selectedProject != null || selectedCommunityProject != null
    val showTopBar = activeOverlay in setOf(AppOverlay.SOURCES, AppOverlay.AIRDROP_HUB, AppOverlay.AIRDROP_CAMPAIGNS, AppOverlay.WALLET_MANAGER, AppOverlay.PROJECT_LIBRARY, AppOverlay.MARKET_DETAIL, AppOverlay.TRON_ENERGY) || selectedProject != null || selectedCommunityProject != null

    val navigateBack: () -> Unit = {
        when {
            selectedCommunityProject != null -> selectedCommunityProject = null
            selectedProject != null -> selectedProject = null
            else -> activeOverlay = AppOverlay.NONE
        }
    }
    BackHandler(hasSecondaryDestination) { navigateBack() }

    // Canonical bottom navigation: Home, Airdrop Hub, Wallet, Accounting, Profile.
    val destinations = listOf(
        Destination(R.string.tab_home, Icons.Default.Home),
        Destination(R.string.tab_community, Icons.Default.Public),
        Destination(R.string.tab_wallet, Icons.Default.AccountBalanceWallet),
        Destination(R.string.tab_accounting, Icons.Default.ReceiptLong),
        Destination(R.string.tab_profile, Icons.Default.Person)
    )
    val projectTransitionSnapshots = remember { mutableStateMapOf<String, ProjectDto>() }
    val communityTransitionSnapshots = remember { mutableStateMapOf<String, ProjectDto>() }
    LaunchedEffect(selectedProject) {
        selectedProject?.let { projectTransitionSnapshots[it.id] = it }
    }
    LaunchedEffect(selectedCommunityProject) {
        selectedCommunityProject?.let { communityTransitionSnapshots[it.id] = it }
    }
    val currentRouteKey = when {
        activeOverlay == AppOverlay.SOURCES -> "sources"
        activeOverlay == AppOverlay.AIRDROP_HUB -> "airdrop-hub"
        activeOverlay == AppOverlay.AIRDROP_CAMPAIGNS -> "airdrop-campaigns"
        activeOverlay == AppOverlay.TRON_ENERGY -> "tron-energy"
        activeOverlay == AppOverlay.GLOBAL_SEARCH -> "global-search"
        activeOverlay == AppOverlay.MARKET_DETAIL -> "market-detail"
        activeOverlay == AppOverlay.WALLET_MANAGER -> "wallet-manager"
        selectedCommunityProject != null -> "community:${selectedCommunityProject!!.id}"
        selectedProject != null -> "project:${selectedProject!!.id}"
        activeOverlay == AppOverlay.PROJECT_LIBRARY -> "project-library"
        else -> "tab:$tab"
    }
    val secondaryTitle = when {
        activeOverlay == AppOverlay.SOURCES -> stringResource(R.string.sources_title)
        activeOverlay == AppOverlay.AIRDROP_HUB -> stringResource(R.string.main_overlay_airdrop_discovery)
        activeOverlay == AppOverlay.AIRDROP_CAMPAIGNS -> stringResource(R.string.main_overlay_airdrop_events)
        activeOverlay == AppOverlay.WALLET_MANAGER -> stringResource(R.string.main_overlay_wallet_manager)
        activeOverlay == AppOverlay.GLOBAL_SEARCH -> stringResource(R.string.main_overlay_global_search)
        activeOverlay == AppOverlay.MARKET_DETAIL -> stringResource(R.string.main_market_detail_title, selectedMarketSymbol)
        activeOverlay == AppOverlay.TRON_ENERGY -> stringResource(R.string.main_overlay_tron_energy)
        selectedCommunityProject != null -> stringResource(R.string.main_overlay_project_community)
        selectedProject != null -> stringResource(R.string.project_detail)
        activeOverlay == AppOverlay.PROJECT_LIBRARY -> stringResource(R.string.wallet_project_library)
        else -> stringResource(R.string.project_detail)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) {
                CenterAlignedTopAppBar(
                    modifier = Modifier.height(56.dp),
                    title = {
                        Text(
                            secondaryTitle,
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            modifier = Modifier.semantics { heading() }
                        )
                    },
                    navigationIcon = {
                        com.airdrophunter.app.ui.components.AppIconButton(
                            icon = Icons.Default.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            onClick = navigateBack
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        bottomBar = {
            if (!hasSecondaryDestination) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    )
                    AppBottomBar(
                        items = destinations.map { AppNavigationItem(stringResource(it.label), it.icon) },
                        selectedIndex = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding)) {
            AnimatedContent(
                targetState = currentRouteKey,
                transitionSpec = {
                    val initialIsTab = initialState.startsWith("tab:")
                    val targetIsTab = targetState.startsWith("tab:")
                    when {
                        initialIsTab && !targetIsTab -> (
                            slideInHorizontally(tween(AppDesignTokens.Motion.PageMs)) { it } +
                                fadeIn(tween(AppDesignTokens.Motion.PageMs))
                        ) togetherWith (
                            slideOutHorizontally(tween(AppDesignTokens.Motion.PageMs)) { -it } +
                                fadeOut(tween(AppDesignTokens.Motion.PageMs), targetAlpha = 0f)
                        )
                        !initialIsTab && targetIsTab -> (
                            slideInHorizontally(tween(AppDesignTokens.Motion.PageMs)) { -it } +
                                fadeIn(tween(AppDesignTokens.Motion.PageMs))
                        ) togetherWith (
                            slideOutHorizontally(tween(AppDesignTokens.Motion.PageMs)) { it } +
                                fadeOut(tween(AppDesignTokens.Motion.PageMs), targetAlpha = 0f)
                        )
                        initialIsTab && targetIsTab -> fadeIn(tween(AppDesignTokens.Motion.TabMs)) togetherWith
                            fadeOut(tween(AppDesignTokens.Motion.TabMs))
                        else -> fadeIn(tween(AppDesignTokens.Motion.StandardMs)) togetherWith
                            fadeOut(tween(AppDesignTokens.Motion.StandardMs))
                    }
                },
                label = "app-page-transition"
            ) { route ->
                when {
                    route == "sources" -> SourcesScreen(Modifier.fillMaxSize())
                    route == "airdrop-hub" -> AirdropHubScreen(Modifier.fillMaxSize())
                    route == "airdrop-campaigns" -> AirdropCampaignsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onOpenBinanceOfficial = { activeOverlay = AppOverlay.AIRDROP_HUB }
                    )
                    route == "tron-energy" -> TronEnergyAssistantScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { activeOverlay = AppOverlay.NONE },
                        onOpenBrowser = { address ->
                            activeOverlay = AppOverlay.NONE
                            context.startActivity(Intent(context, BrowserActivity::class.java)
                                .putExtra(BrowserActivity.EXTRA_URL, "https://feee.io/")
                                .putExtra(BrowserActivity.EXTRA_TITLE, context.getString(R.string.main_tron_energy_browser_title))
                                .putExtra(BrowserActivity.EXTRA_QUICK_COPY_ADDRESS, address))
                        }
                    )
                    route == "global-search" -> GlobalSearchScreen(
                        modifier = Modifier.fillMaxSize(),
                        onCancel = { activeOverlay = AppOverlay.NONE },
                        onCoinSelected = { symbol ->
                            selectedMarketSymbol = symbol
                            activeOverlay = AppOverlay.MARKET_DETAIL
                        },
                        onDappSelected = { name, url ->
                            activeOverlay = AppOverlay.NONE
                            context.startActivity(
                                Intent(context, BrowserActivity::class.java)
                                    .putExtra(BrowserActivity.EXTRA_URL, url)
                                    .putExtra(BrowserActivity.EXTRA_TITLE, name)
                            )
                        }
                    )
                    route == "market-detail" -> CoinMarketDetailScreen(
                        symbol = selectedMarketSymbol,
                        modifier = Modifier.fillMaxSize()
                    )
                    route == "project-library" -> ProjectsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onProjectSelected = { selectedProject = it },
                        isGuest = isGuest,
                        onRequireAuth = onRequireAuth,
                        onOpenCommunity = { selectedCommunityProject = it },
                        sessionScopeKey = sessionScopeKey
                    )
                    route == "wallet-manager" -> WalletManagerScreen(
                        modifier = Modifier.fillMaxSize(),
                        isGuest = isGuest,
                        sessionScopeKey = sessionScopeKey,
                        launchConnectOnStart = launchWalletConnectOnOpen,
                        onConnectLaunchHandled = { launchWalletConnectOnOpen = false },
                        onOpenBrowser = { url, selectedWallet, wallets, title ->
                            val walletJson = JSONArray().apply {
                                wallets.forEach { wallet ->
                                    put(JSONObject()
                                        .put("id", wallet.id)
                                        .put("chain", wallet.chain)
                                        .put("network_icon", wallet.network_icon)
                                        .put("wallet_name", wallet.wallet_name)
                                        .put("address", wallet.address))
                                }
                            }.toString()
                            context.startActivity(Intent(context, BrowserActivity::class.java)
                                .putExtra(BrowserActivity.EXTRA_URL, url)
                                .putExtra(BrowserActivity.EXTRA_TITLE, title)
                                .putExtra(BrowserActivity.EXTRA_WALLETS_JSON, walletJson)
                                .putExtra(BrowserActivity.EXTRA_SELECTED_WALLET_ID, selectedWallet.id))
                        }
                    )
                    route.startsWith("community:") -> {
                        val projectId = route.substringAfter("community:")
                        val project = communityTransitionSnapshots[projectId] ?: selectedCommunityProject
                        if (project != null) {
                            MicroCommunityScreen(
                                projectOfficialId = project.officialIdentifier(),
                                projectName = project.name,
                                modifier = Modifier.fillMaxSize(),
                                isGuest = isGuest,
                                sessionScopeKey = sessionScopeKey
                            )
                        } else Box(Modifier.fillMaxSize())
                    }
                    route.startsWith("project:") -> {
                        val projectId = route.substringAfter("project:")
                        val project = projectTransitionSnapshots[projectId] ?: selectedProject
                        if (project != null) {
                            ProjectDetailScreen(
                                project,
                                Modifier.fillMaxSize(),
                                isGuest,
                                onOpenCommunity = { selectedCommunityProject = it },
                                sessionScopeKey = sessionScopeKey
                            )
                        } else Box(Modifier.fillMaxSize())
                    }
                    route == "tab:0" -> tabStateHolder.SaveableStateProvider("bottom-tab-0") {
                        HomeScreen(
                            modifier = Modifier.fillMaxSize(),
                            onOpenSources = { activeOverlay = AppOverlay.SOURCES },
                            onOpenWallet = { tab = 2 },
                            onOpenGlobalSearch = { activeOverlay = AppOverlay.GLOBAL_SEARCH },
                            onOpenMarketDetail = { symbol ->
                                selectedMarketSymbol = symbol
                                activeOverlay = AppOverlay.MARKET_DETAIL
                            },
                            onOpenProjects = { tab = 2; activeOverlay = AppOverlay.PROJECT_LIBRARY },
                            onOpenAirdropCampaigns = { activeOverlay = AppOverlay.AIRDROP_CAMPAIGNS },
                            onOpenTronEnergy = { activeOverlay = AppOverlay.TRON_ENERGY },
                            onOpenAccounting = { tab = 3 },
                            isGuest = isGuest,
                            onRequireAuth = onRequireAuth,
                            sessionScopeKey = sessionScopeKey
                        )
                    }
                    route == "tab:1" -> tabStateHolder.SaveableStateProvider("bottom-tab-1") {
                        AirdropLibraryTab(
                            onOpenBinanceOfficial = { activeOverlay = AppOverlay.AIRDROP_HUB },
                            onProjectSelected = { id, name, description ->
                                selectedCommunityProject = ProjectDto("community:$id", name, description, "tracking", communityOfficialId = id)
                            }
                        )
                    }
                    route == "tab:2" -> tabStateHolder.SaveableStateProvider("bottom-tab-2") {
                        WalletManagerScreen(
                            onOpenProjectLibrary = { activeOverlay = AppOverlay.PROJECT_LIBRARY },
                            modifier = Modifier.fillMaxSize(),
                            isGuest = isGuest,
                            sessionScopeKey = sessionScopeKey,
                            launchConnectOnStart = launchWalletConnectOnOpen,
                            onConnectLaunchHandled = { launchWalletConnectOnOpen = false },
                            onOpenBrowser = { url, selectedWallet, wallets, title ->
                                val walletJson = JSONArray().apply {
                                    wallets.forEach { wallet ->
                                        put(JSONObject()
                                            .put("id", wallet.id)
                                            .put("chain", wallet.chain)
                                            .put("network_icon", wallet.network_icon)
                                            .put("wallet_name", wallet.wallet_name)
                                            .put("address", wallet.address))
                                    }
                                }.toString()
                                context.startActivity(Intent(context, BrowserActivity::class.java)
                                    .putExtra(BrowserActivity.EXTRA_URL, url)
                                    .putExtra(BrowserActivity.EXTRA_TITLE, title)
                                    .putExtra(BrowserActivity.EXTRA_WALLETS_JSON, walletJson)
                                    .putExtra(BrowserActivity.EXTRA_SELECTED_WALLET_ID, selectedWallet.id))
                            }
                        )
                    }
                    route == "tab:3" -> tabStateHolder.SaveableStateProvider("bottom-tab-3") {
                        AccountingCenterScreen(
                            modifier = Modifier.fillMaxSize(),
                            isGuest = isGuest,
                            onClose = { tab = 0 },
                            showClose = false,
                            onConnectWallet = {
                                reopenAccountingAfterWalletManager = true
                                launchWalletConnectOnOpen = true
                                activeOverlay = AppOverlay.WALLET_MANAGER
                            }
                        )
                    }
                    else -> tabStateHolder.SaveableStateProvider("bottom-tab-4") {
                        ProfileScreen(
                            Modifier.fillMaxSize(),
                            onLogout,
                            isGuest,
                            onRequireAuth,
                            onManageWallets = { tab = 2 },
                            sessionScopeKey = sessionScopeKey
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom "Airdrop Hub" tab: platform airdrop campaigns are the default
 * segment so listed projects are reachable in one tap; the community
 * square stays available as the second segment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AirdropLibraryTab(
    onOpenBinanceOfficial: () -> Unit,
    onProjectSelected: (String, String, String) -> Unit
) {
    var showCommunity by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.tab_community),
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Row(
                Modifier.background(MaterialTheme.colorScheme.surfaceVariant,
                    androidx.compose.foundation.shape.RoundedCornerShape(AppDesignTokens.Radius.Full.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to R.string.main_overlay_airdrop_events, true to R.string.community_square_title)
                    .forEach { (community, labelRes) ->
                        val selected = showCommunity == community
                        Surface(
                            modifier = Modifier.height(36.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface
                                else androidx.compose.ui.graphics.Color.Transparent,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(AppDesignTokens.Radius.Full.dp),
                            shadowElevation = if (selected) 1.dp else 0.dp,
                            onClick = { showCommunity = community }
                        ) {
                            Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text(stringResource(labelRes),
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold
                                        else androidx.compose.ui.text.font.FontWeight.Medium)
                            }
                        }
                    }
            }
        }
        Box(Modifier.weight(1f)) {
            if (showCommunity) {
                CommunitySquareScreen(
                    modifier = Modifier.fillMaxSize(),
                    onProjectSelected = onProjectSelected
                )
            } else {
                AirdropCampaignsScreen(
                    modifier = Modifier.fillMaxSize(),
                    onOpenBinanceOfficial = onOpenBinanceOfficial
                )
            }
        }
    }
}
