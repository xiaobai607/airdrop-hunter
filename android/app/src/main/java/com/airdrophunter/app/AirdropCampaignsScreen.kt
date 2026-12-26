package com.airdrophunter.app

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airdrophunter.app.data.AirdropCampaignDto
import com.airdrophunter.app.ui.theme.AppColors
import com.airdrophunter.app.ui.theme.AppDesignTokens
import com.airdrophunter.app.ui.components.appPressFeedback
import com.airdrophunter.app.ui.components.AppTextButton
import com.airdrophunter.app.ui.components.AppButton
import com.airdrophunter.app.ui.components.StaggeredListItem
import com.airdrophunter.app.ui.components.AppChip
import com.airdrophunter.app.ui.components.AirdropSourceHealthPanel

@Composable
fun AirdropCampaignsScreen(
    modifier: Modifier = Modifier,
    onOpenBinanceOfficial: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as AirdropHunterApplication
    val vm: AirdropCampaignsViewModel = viewModel(
        factory = AirdropCampaignsViewModelFactory(app.appContainer.airdropCampaignRepository)
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showSourceDetails by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(context.getString(R.string.campaigns_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                AppTextButton(onClick = vm::refresh, enabled = !state.isRefreshing) {
                    Text(if (state.isRefreshing) context.getString(R.string.common_refreshing) else context.getString(R.string.common_refresh), color = MaterialTheme.colorScheme.primary)
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(R.string.campaigns_all to null, R.string.campaigns_featured to "featured", R.string.campaigns_ordinary to "ordinary").forEach { (label, tier) ->
                    AppChip(text = context.getString(label), selected = state.selectedTier == tier, onClick = { vm.selectTier(tier) })
                }
            }
        }

        Column(Modifier.weight(1f)) {
        if (state.sourceStatuses.isNotEmpty() || state.sourceStatusError != null) {
            AirdropSourceHealthPanel(
                statuses = state.sourceStatuses,
                error = if (state.items.isNotEmpty()) state.error ?: state.sourceStatusError else state.sourceStatusError,
                expanded = showSourceDetails,
                onToggle = { showSourceDetails = !showSourceDetails },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        if (state.error != null && state.items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(context.getString(R.string.campaigns_unavailable), color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(context.getString(R.string.common_check_network), color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                        AppButton(context.getString(R.string.common_retry), onClick = vm::load, enabled = !state.isLoading, fullWidth = false)
                    }
                }
            }
        } else if (state.isLoading && state.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (state.items.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(context.getString(R.string.campaigns_empty), color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(context.getString(R.string.campaigns_empty_help),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        AppButton(context.getString(R.string.campaigns_refresh), onClick = vm::refresh, enabled = !state.isRefreshing, fullWidth = false)
                    }
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.error != null && state.sourceStatuses.isEmpty()) {
                    item {
                        Text(
                            localizedCampaignError(context, state.error.orEmpty()),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                item {
                    Text(
                        context.getString(R.string.campaigns_count, state.items.size),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                // The Binance entry occupies the first campaign-card slot; no public campaign is removed.
                item(key = "binance_official_entry") {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                            .appPressFeedback(onClick = onOpenBinanceOfficial, scale = 0.96f),
                        shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(AppDesignTokens.Radius.Md.dp)) {
                                Text(context.getString(R.string.campaigns_binance), Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(context.getString(R.string.campaigns_binance_official), color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(context.getString(R.string.campaigns_binance_help), color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                itemsIndexed(state.items, key = { _, item -> item.id }) { index, campaign ->
                    StaggeredListItem(campaign.id, index) {
                        CampaignCard(campaign, context) {
                        val url = campaign.official_url
                        if (url.isNullOrBlank()) {
                            Toast.makeText(context, context.getString(R.string.campaigns_unverified_link), Toast.LENGTH_SHORT).show()
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(context, BrowserActivity::class.java)
                                        .putExtra(BrowserActivity.EXTRA_URL, url)
                                        .putExtra(BrowserActivity.EXTRA_TITLE, campaign.name)
                                )
                            }.onFailure {
                                Toast.makeText(context, context.getString(R.string.campaigns_open_link_failed), Toast.LENGTH_SHORT).show()
                            }
                        }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun CampaignCard(campaign: AirdropCampaignDto, context: Context, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().appPressFeedback(onClick = onClick, scale = 0.96f),
        shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    campaign.name,
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = if (campaign.tier == "featured") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(AppDesignTokens.Radius.Full.dp)
                ) {
                    Text(
                        if (campaign.tier == "featured") context.getString(R.string.campaigns_featured) else context.getString(R.string.campaigns_ordinary),
                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = if (campaign.tier == "featured") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (campaign.description.isNotBlank()) {
                Text(
                    campaign.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CampaignTag(campaignSourceLabel(context, campaign), emphasized = true)
                if (isPlatformListed(campaign)) {
                    CampaignTag(context.getString(R.string.campaigns_unverified))
                }
                if (campaign.campaign_type == "potential_airdrop") {
                    CampaignTag(context.getString(R.string.campaigns_potential_lead))
                }
                CampaignTag(campaign.chain ?: context.getString(R.string.campaigns_chain_unknown))
                CampaignTag(campaignStatusText(context, campaign.campaign_status))
                CampaignTag(if (campaign.requires_kyc == true) context.getString(R.string.campaigns_kyc_required) else if (campaign.requires_kyc == false || campaign.is_kyc_free == true) context.getString(R.string.campaigns_kyc_free) else context.getString(R.string.campaigns_kyc_unknown))
            }
            Text(
                if (campaign.official_url.isNullOrBlank()) context.getString(R.string.campaigns_link_unverified)
                else if (isPlatformListed(campaign)) context.getString(R.string.campaigns_open_platform)
                else context.getString(R.string.campaigns_open_official),
                color = if (campaign.official_url.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f) else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CampaignTag(value: String, emphasized: Boolean = false) {
    Surface(
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(AppDesignTokens.Radius.Full.dp)
    ) {
        Text(value, Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal)
    }
}

// Platform projects are listed directly without verification; the card
// shows the source platform plus an unverified tag instead of claiming an
// official verified campaign.
private val platformListedSources = setOf(
    "binance-announcements", "okx-announcements", "kucoin-activities",
    "bybit-announcements", "defillama-tokenless"
)

private fun isPlatformListed(campaign: AirdropCampaignDto): Boolean =
    campaign.source_name in platformListedSources

private fun campaignSourceLabel(context: Context, campaign: AirdropCampaignDto): String =
    when (campaign.source_name) {
        "binance-announcements" -> "Binance"
        "okx-announcements" -> "OKX"
        "kucoin-activities" -> "KuCoin"
        "bybit-announcements" -> "Bybit"
        "defillama-tokenless" -> "DefiLlama"
        "binance-crypto-airdrop", null -> context.getString(R.string.campaigns_official)
        else -> campaign.source_name.orEmpty()
    }

private fun campaignStatusText(context: Context, status: String): String = when (status) {
    "upcoming" -> context.getString(R.string.campaign_status_upcoming)
    "ongoing" -> context.getString(R.string.campaign_status_ongoing)
    "snapshot" -> context.getString(R.string.campaign_status_snapshot)
    "claim_open" -> context.getString(R.string.campaign_status_claim)
    "ended" -> context.getString(R.string.campaign_status_ended)
    else -> context.getString(R.string.campaign_status_unknown)
}


private fun localizedCampaignError(context: Context, message: String): String = when (message) {
    "空投活动暂不可用" -> context.getString(R.string.campaigns_load_failed)
    "刷新失败" -> context.getString(R.string.campaigns_refresh_failed)
    else -> message
}

