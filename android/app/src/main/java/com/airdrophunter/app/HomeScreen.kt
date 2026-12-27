package com.airdrophunter.app

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import com.airdrophunter.app.data.AirdropSite
import com.airdrophunter.app.data.AirdropSiteStore
import com.airdrophunter.app.data.CacheStore
import com.airdrophunter.app.data.GlobalSyncScheduler
import com.airdrophunter.app.data.WalletDto
import com.airdrophunter.app.data.summarizePersonalLedgerRows
import com.airdrophunter.app.ui.components.AppIconButton
import com.airdrophunter.app.ui.components.AppTextButton
import com.airdrophunter.app.ui.components.Hairline
import com.airdrophunter.app.ui.components.OverviewBand
import com.airdrophunter.app.ui.components.SectionHeader
import com.airdrophunter.app.ui.components.appPressFeedback
import com.airdrophunter.app.ui.theme.AppDesignTokens
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

/**
 * Home is a dashboard, not a card feed: overview band, airdrop site grid,
 * a plain tool row and compact market rows, organised by spacing + hairlines.
 * The app bar and bottom tabs live in MainActivity.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onOpenSources: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenMarketDetail: (String) -> Unit = {},
    onOpenProjects: () -> Unit,
    onOpenTronEnergy: () -> Unit = {},
    onOpenAccounting: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    isGuest: Boolean = true,
    onRequireAuth: () -> Unit = {},
    sessionScopeKey: String = "guest",
    vm: HomeViewModel? = null
) {
    val context = LocalContext.current
    val application = context.applicationContext as AirdropHunterApplication
    val homeViewModel: HomeViewModel = vm ?: viewModel(
        factory = HomeViewModelFactory(application.appContainer)
    )
    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.marketError) {
        if (state.marketError?.startsWith("刚刚刷新过") == true) {
            android.widget.Toast.makeText(context, context.getString(R.string.home_market_rate_limit), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val scope = rememberCoroutineScope()
    val defaultMarketSymbols = remember { listOf("BTC", "ETH", "SOL", "BNB", "TRX") }
    var marketSymbols by remember { mutableStateOf(defaultMarketSymbols) }
    var marketSymbolDraft by remember { mutableStateOf(defaultMarketSymbols.toSet()) }
    var showMarketEditor by remember { mutableStateOf(false) }
    var sites by remember { mutableStateOf(AirdropSiteStore.defaults) }

    // Overview numbers come from the real local repositories, never placeholders.
    val accountingRepository = remember(application) { application.appContainer.accountingRepository }
    val pendingBills by accountingRepository.observePendingBills()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var savedWalletCount by remember { mutableStateOf<Int?>(null) }
    var totalGasUsd by remember { mutableStateOf<Double?>(null) }
    var hasLedger by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        marketSymbols = runCatching { CacheStore.readMarketDashboardSymbols() }
            .getOrDefault(defaultMarketSymbols)
            .filter { it in setOf("BTC", "ETH", "SOL", "BNB", "TRX", "XRP") }
            .ifEmpty { defaultMarketSymbols }
    }

    LaunchedEffect(isGuest, sessionScopeKey) {
        GlobalSyncScheduler.enqueueDynamicCatalogWarmup(context)
        sites = withContext(Dispatchers.IO) { AirdropSiteStore.load() }
        homeViewModel.load(isGuest)
        savedWalletCount = runCatching {
            application.appContainer.walletRepository.load(isGuest).size
        }.getOrNull()
        runCatching { accountingRepository.loadPersonalLedger() }.getOrNull()?.let { rows ->
            hasLedger = rows.isNotEmpty()
            totalGasUsd = summarizePersonalLedgerRows(rows).actualGasUsd
        }
    }

    fun openSite(site: AirdropSite) {
        scope.launch {
            val updated = withContext(Dispatchers.IO) { AirdropSiteStore.recordClick(site) }
            sites = updated
            val walletRows = withContext(Dispatchers.IO) {
                val raw = if (isGuest) CacheStore.readLocal("wallets") else CacheStore.read("wallets")
                val type = object : TypeToken<List<WalletDto>>() {}.type
                raw?.let { runCatching { Gson().fromJson<List<WalletDto>>(it, type) }.getOrNull() }.orEmpty()
            }
            val intent = Intent(context, BrowserActivity::class.java)
                .putExtra(BrowserActivity.EXTRA_URL, site.url)
                .putExtra(BrowserActivity.EXTRA_TITLE, site.name)
                .putExtra(BrowserActivity.EXTRA_WALLETS_JSON, Gson().toJson(walletRows))
            walletRows.firstOrNull()?.let {
                intent.putExtra(BrowserActivity.EXTRA_SELECTED_WALLET_ID, it.id)
            }
            context.startActivity(intent)
        }
    }

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Overview band
        OverviewBand(
            columns = listOf(
                stringResource(R.string.home_overview_wallets) to
                    (savedWalletCount?.toString() ?: "—"),
                stringResource(R.string.home_overview_pending) to
                    pendingBills.count { !it.txHash.startsWith("MOCK-") }.toString(),
                stringResource(R.string.home_overview_gas) to
                    if (hasLedger && totalGasUsd != null) {
                        "$" + String.format(Locale.US, "%.2f", totalGasUsd)
                    } else {
                        stringResource(R.string.common_none_short)
                    }
            )
        )

        // 2. Airdrop site grid (3 columns, no card backgrounds)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(
                title = stringResource(R.string.home_airdrop_directory),
                actionLabel = stringResource(R.string.common_all_arrow),
                onAction = onOpenSources
            )
            sites.chunked(3).forEach { rowSites ->
                Row(Modifier.fillMaxWidth()) {
                    rowSites.forEach { site ->
                        Column(
                            Modifier.weight(1f)
                                .appPressFeedback(onClick = { openSite(site) }, scale = 0.96f)
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FaviconTile(site, Modifier.size(40.dp))
                            Text(
                                site.name,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    repeat(3 - rowSites.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Hairline()

        // 3. Tool row: outline icon + label, no containers
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader(title = stringResource(R.string.home_tools))
            Row(Modifier.fillMaxWidth()) {
                ToolItem(Icons.Outlined.ReceiptLong, stringResource(R.string.tool_bills), Modifier.weight(1f), onOpenAccounting)
                ToolItem(Icons.Outlined.Bolt, stringResource(R.string.tool_tron), Modifier.weight(1f), onOpenTronEnergy)
                ToolItem(Icons.Outlined.FolderOpen, stringResource(R.string.tool_projects), Modifier.weight(1f), onOpenProjects)
                ToolItem(Icons.Outlined.Public, stringResource(R.string.tool_community), Modifier.weight(1f), onOpenCommunity)
            }
        }

        Hairline()

        // 4. Compact market rows
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.home_market_board),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                AppIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.home_search_assets),
                    onClick = onOpenGlobalSearch
                )
                AppIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.common_edit),
                    onClick = {
                        marketSymbolDraft = marketSymbols.toSet()
                        showMarketEditor = true
                    }
                )
                AppIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.common_refresh),
                    onClick = { homeViewModel.refresh(isGuest) },
                    enabled = !state.isRefreshing
                )
            }
            when {
                state.isLoading && state.market.isEmpty() -> Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        stringResource(R.string.home_market_waiting),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
                state.market.isEmpty() -> Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        stringResource(R.string.home_market_unavailable),
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    AppTextButton(
                        onClick = { homeViewModel.refresh(isGuest) },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Text(stringResource(R.string.common_retry), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    }
                }
                else -> {
                    val visibleMarket = state.market.filter { ticker ->
                        ticker.symbol.substringBefore("-").uppercase(Locale.US) in marketSymbols
                    }
                    if (visibleMarket.isEmpty()) {
                        Text(
                            stringResource(R.string.home_no_market_data),
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    } else {
                        visibleMarket.forEachIndexed { index, ticker ->
                            MarketRow(ticker) { symbol -> onOpenMarketDetail(symbol) }
                            if (index != visibleMarket.lastIndex) Hairline()
                        }
                    }
                }
            }
            Text(
                when {
                    state.isRefreshing && state.lastSuccessfulUpdateAt != null -> context.getString(R.string.home_market_refreshing)
                    state.marketError?.startsWith("刚刚刷新过") == true -> context.getString(R.string.home_market_rate_limit)
                    state.marketError != null && state.lastSuccessfulUpdateAt != null -> context.getString(R.string.home_market_error_cached)
                    state.marketCacheStatus == com.airdrophunter.app.data.CacheDisplayStatus.STALE && state.lastSuccessfulUpdateAt != null ->
                        context.getString(R.string.home_market_cached_at, java.text.SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(java.util.Date(state.lastSuccessfulUpdateAt ?: 0L)))
                    state.marketCacheStatus == com.airdrophunter.app.data.CacheDisplayStatus.REFRESHING && state.lastSuccessfulUpdateAt != null ->
                        context.getString(R.string.home_market_refreshing)
                    state.lastSuccessfulUpdateAt != null -> context.getString(R.string.home_market_updated_at, java.text.SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(java.util.Date(state.lastSuccessfulUpdateAt ?: 0L)))
                    state.marketError != null -> context.getString(R.string.home_market_unavailable)
                    else -> context.getString(R.string.home_market_waiting)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showMarketEditor) {
        AlertDialog(
            onDismissRequest = { showMarketEditor = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(context.getString(R.string.home_custom_market), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(context.getString(R.string.home_market_select_help), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                    listOf("BTC", "ETH", "SOL", "BNB", "TRX", "XRP").forEach { symbol ->
                        Row(Modifier.fillMaxWidth().appPressFeedback(onClick = {
                            marketSymbolDraft = if (symbol in marketSymbolDraft) marketSymbolDraft - symbol
                                else marketSymbolDraft + symbol
                        }, scale = 1f).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = symbol in marketSymbolDraft, onCheckedChange = { checked ->
                                marketSymbolDraft = if (checked) marketSymbolDraft + symbol else marketSymbolDraft - symbol
                            })
                            Text(symbol, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                AppTextButton(enabled = marketSymbolDraft.isNotEmpty(), onClick = {
                    val saved = listOf("BTC", "ETH", "SOL", "BNB", "TRX", "XRP").filter { it in marketSymbolDraft }
                    marketSymbols = saved
                    showMarketEditor = false
                    scope.launch { runCatching { CacheStore.saveMarketDashboardSymbols(saved) } }
                }) { Text(context.getString(R.string.common_save)) }
            },
            dismissButton = {
                AppTextButton(onClick = {
                    marketSymbolDraft = defaultMarketSymbols.toSet()
                    marketSymbols = defaultMarketSymbols
                    showMarketEditor = false
                    scope.launch { runCatching { CacheStore.saveMarketDashboardSymbols(defaultMarketSymbols) } }
                }) { Text(context.getString(R.string.common_reset)) }
            }
        )
    }
}

@Composable
private fun ToolItem(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.appPressFeedback(onClick = onClick, scale = 0.96f).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            icon, contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SiteFavicon(site: AirdropSite, modifier: Modifier = Modifier) {
    val primaryUrl = "https://www.google.com/s2/favicons?domain=${site.domain}&sz=128"
    val fallbackUrl = "https://icons.duckduckgo.com/ip3/${site.domain}.ico"
    var useFallback by remember(site.id) { mutableStateOf(false) }
    SubcomposeAsyncImage(
        model = if (useFallback) fallbackUrl else primaryUrl,
        contentDescription = site.name,
        modifier = modifier.clip(RoundedCornerShape(10.dp)),
        contentScale = ContentScale.Fit,
        loading = { FaviconLetter(site) },
        error = {
            if (!useFallback) {
                LaunchedEffect(site.id) { useFallback = true }
                FaviconLetter(site)
            } else FaviconLetter(site)
        }
    )
}

@Composable
private fun FaviconTile(site: AirdropSite, modifier: Modifier = Modifier) {
    SiteFavicon(site, modifier)
}

@Composable
private fun FaviconLetter(site: AirdropSite) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(site.name.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MarketRow(ticker: com.airdrophunter.app.data.OkxTicker, onClick: (String) -> Unit) {
    // Keep small-priced assets readable; two decimals can otherwise render as $ 0.00.
    val price = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 8
    }.format(ticker.lastPrice)
    val change = String.format(Locale.US, "%+.2f%%", ticker.change24hPercent)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .appPressFeedback(onClick = { onClick(ticker.symbol.substringBefore("-").uppercase(Locale.US)) }, scale = 1f)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                ticker.symbol.substringBefore("-").uppercase(Locale.US).take(1),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                ticker.symbol,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                ticker.displayName,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                "$ $price",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
            Text(
                change,
                color = if (ticker.change24hPercent >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                fontSize = 11.sp
            )
        }
    }
}
