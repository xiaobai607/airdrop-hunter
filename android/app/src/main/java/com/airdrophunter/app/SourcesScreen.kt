package com.airdrophunter.app

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Explore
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdrophunter.app.data.AirdropSite
import com.airdrophunter.app.data.AirdropSiteStore
import com.airdrophunter.app.data.CacheStore
import com.airdrophunter.app.data.WalletDto
import com.airdrophunter.app.ui.components.AppChip
import com.airdrophunter.app.ui.components.AppTextField
import com.airdrophunter.app.ui.components.EmptyRow
import com.airdrophunter.app.ui.components.Hairline
import com.airdrophunter.app.ui.components.appPressFeedback
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SiteCategory { ALL, TASKS, DIRECTORY, DATA }

private fun siteCategory(site: AirdropSite): SiteCategory = when (site.id) {
    "galxe", "layer3", "zealy", "taskon" -> SiteCategory.TASKS
    "airdrops-io", "coinmarketcap" -> SiteCategory.DIRECTORY
    else -> SiteCategory.DATA
}

@Composable
private fun siteDescription(site: AirdropSite): String = stringResource(
    when (site.id) {
        "galxe" -> R.string.nav_desc_galxe
        "layer3" -> R.string.nav_desc_layer3
        "zealy" -> R.string.nav_desc_zealy
        "taskon" -> R.string.nav_desc_taskon
        "airdrops-io" -> R.string.nav_desc_airdrops
        "defillama" -> R.string.nav_desc_defillama
        "dropstab" -> R.string.nav_desc_dropstab
        "coinmarketcap" -> R.string.nav_desc_cmc
        else -> R.string.nav_desc_rootdata
    }
)

/**
 * Airdrop navigation as its own tab page: search, category chips and plain
 * site rows. Tapping a row opens the in-app browser with saved wallets.
 */
@Composable
fun SourcesScreen(modifier: Modifier = Modifier, isGuest: Boolean = true) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sites by remember { mutableStateOf(AirdropSiteStore.defaults) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SiteCategory.ALL) }

    LaunchedEffect(Unit) {
        sites = withContext(Dispatchers.IO) { AirdropSiteStore.load() }
    }

    val filtered = remember(sites, query, category) {
        sites.filter { site ->
            (category == SiteCategory.ALL || siteCategory(site) == category) &&
                (query.isBlank() ||
                    site.name.contains(query, ignoreCase = true) ||
                    site.domain.contains(query, ignoreCase = true))
        }
    }

    fun openSite(site: AirdropSite) {
        scope.launch {
            sites = withContext(Dispatchers.IO) { AirdropSiteStore.recordClick(site) }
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

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.nav_search_hint),
                    heightDp = 42,
                    trailingClear = true
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppChip(stringResource(R.string.nav_cat_all), category == SiteCategory.ALL, onClick = { category = SiteCategory.ALL })
                    AppChip(stringResource(R.string.nav_cat_tasks), category == SiteCategory.TASKS, onClick = { category = SiteCategory.TASKS })
                    AppChip(stringResource(R.string.nav_cat_directory), category == SiteCategory.DIRECTORY, onClick = { category = SiteCategory.DIRECTORY })
                    AppChip(stringResource(R.string.nav_cat_data), category == SiteCategory.DATA, onClick = { category = SiteCategory.DATA })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyRow(Icons.Outlined.Explore, stringResource(R.string.home_no_site_match))
            }
        }
        itemsIndexed(filtered, key = { _, site -> site.id }) { index, site ->
            Column {
                Row(
                    Modifier.fillMaxWidth()
                        .appPressFeedback(onClick = { openSite(site) }, scale = 1f)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SiteFavicon(site, Modifier.size(40.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            site.name,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            siteDescription(site),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            site.domain,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (index != filtered.lastIndex) Hairline()
            }
        }
    }
}
