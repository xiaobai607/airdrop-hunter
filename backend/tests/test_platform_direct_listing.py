"""Platform direct listing: unverified platform projects publish as-is.

Only a basic safety filter applies (allowlisted HTTPS platform links, no
phishing signals, exchange activities no older than 90 days). These tests
use canned payloads; live provider availability is checked separately.
"""
import asyncio
from datetime import datetime, timedelta, timezone

from app.models import AirdropCampaign
from app.services.airdrop_campaign_scoring import recalculate_campaign_scores
from app.services.airdrop_hub_sync import (
    _normalize_bybit_announcements,
    _normalize_defillama_tokenless,
    _normalize_kucoin_activities,
    _normalize_okx_announcements,
    _platform_listing_rejection,
    _platform_record,
    _upsert_platform_campaign,
    _archive_missing_platform_campaigns,
)
from app.services.airdrop_scoring import evaluate_campaign

NOW = datetime(2026, 12, 26, 12, 0, tzinfo=timezone.utc)
RECENT_MS = int((NOW - timedelta(days=2)).timestamp() * 1000)
OLD_MS = int((NOW - timedelta(days=120)).timestamp() * 1000)


def test_okx_normalizer_keeps_activities_and_drops_delistings():
    payload = {"data": [{"details": [
        {"annType": "announcements-new-listings",
         "title": "Trade XYZ to share 100,000 USDT rewards",
         "url": "https://www.okx.com/en-us/help/xyz-campaign", "pTime": RECENT_MS},
        {"annType": "announcements-delistings",
         "title": "OKX to delist ABC spot trading pairs",
         "url": "https://www.okx.com/en-us/help/delist-abc", "pTime": RECENT_MS},
        {"annType": "announcements-new-listings",
         "title": "DEF/USD is now available on OKX",
         "url": "https://www.okx.com/en-us/help/def-listing", "pTime": RECENT_MS},
    ]}]}
    rows = _normalize_okx_announcements(payload)
    assert len(rows) == 1
    assert rows[0]["source_name"] == "okx-announcements"
    assert rows[0]["description"].startswith("未核实：来自 OKX 平台公开项目/活动")
    assert _platform_listing_rejection(rows[0], now=NOW) is None


def test_kucoin_normalizer_keeps_activity_campaigns():
    payload = {"data": {"items": [
        {"annId": 123, "annTitle": "NewEra (NEA) Listing Campaign — Giveaway",
         "annDesc": "<p>Join to <b>share</b> rewards</p>",
         "annUrl": "https://www.kucoin.com/announcement/nea-campaign",
         "cTime": RECENT_MS},
        {"annId": 124, "annTitle": "System maintenance notice",
         "annDesc": "", "annUrl": "https://www.kucoin.com/announcement/maintenance",
         "cTime": RECENT_MS},
    ]}}
    rows = _normalize_kucoin_activities(payload)
    assert len(rows) == 1
    assert rows[0]["source_key"] == "kucoin:123"
    assert "<p>" not in rows[0]["description"]
    assert _platform_listing_rejection(rows[0], now=NOW) is None


def test_bybit_normalizer_is_defensive_and_keeps_dates():
    payload = {"result": {"list": [
        {"title": "Bybit Alpha Points Campaign", "type": "latest_activities",
         "tags": ["campaign"],
         "url": "https://announcements.bybit.com/en/article/alpha-points/",
         "publishTime": RECENT_MS, "startDate": RECENT_MS,
         "endDate": int((NOW + timedelta(days=10)).timestamp() * 1000)},
        {"title": "Delisting of XYZ perpetual contract", "type": "delistings",
         "tags": [], "url": "https://announcements.bybit.com/en/article/delist/",
         "publishTime": RECENT_MS},
        {"title": "Missing URL campaign", "type": "latest_activities"},
        "not-a-dict",
    ]}}
    rows = _normalize_bybit_announcements(payload)
    assert len(rows) == 1
    assert rows[0]["_platform_listing"]["ends_at"] is not None
    assert _platform_listing_rejection(rows[0], now=NOW) is None
    assert _normalize_bybit_announcements({"result": {}}) == []
    assert _normalize_bybit_announcements(None) == []


def test_defillama_normalizer_keeps_only_tokenless_leads_top_by_tvl():
    payload = [
        {"name": "Big Tokenless", "slug": "big", "symbol": "-", "gecko_id": None,
         "tvl": 500_000_000, "category": "Dexs", "chain": "Ethereum",
         "url": "https://big.example/"},
        {"name": "Small Tokenless", "slug": "small", "symbol": None,
         "tvl": 2_000_000, "category": "Lending", "url": "https://small.example/"},
        {"name": "Has Token", "slug": "token", "symbol": "TOK",
         "tvl": 900_000_000, "category": "Dexs", "url": "https://token.example/"},
        {"name": "Has Gecko", "slug": "gecko", "symbol": "-", "gecko_id": "gecko",
         "tvl": 900_000_000, "category": "Dexs", "url": "https://gecko.example/"},
        {"name": "A Bridge", "slug": "bridge", "symbol": "-",
         "tvl": 900_000_000, "category": "Bridge", "url": "https://bridge.example/"},
        {"name": "Tiny TVL", "slug": "tiny", "symbol": "-",
         "tvl": 10, "category": "Dexs", "url": "https://tiny.example/"},
        {"name": "IP Host", "slug": "ip", "symbol": "-",
         "tvl": 900_000_000, "category": "Dexs", "url": "https://203.0.113.7/"},
    ]
    rows = _normalize_defillama_tokenless(payload)
    assert [row["source_key"] for row in rows] == ["defillama:big", "defillama:small"]
    assert rows[0]["name"].endswith("（潜在空投线索）")
    assert rows[0]["_platform_listing"]["campaign_type"] == "potential_airdrop"
    assert rows[0]["_platform_listing"]["campaign_status"] == "unknown"
    assert "不保证任何奖励" in rows[0]["description"]
    assert _platform_listing_rejection(rows[0], now=NOW) is None
    decision = evaluate_campaign({
        "trust_status": "platform_listed",
        "official_url": rows[0]["link"],
        "campaign_type": "potential_airdrop",
        "campaign_status": "unknown",
    })
    assert decision["tier"] == "archived"
    assert decision["is_published"] is False
    assert "没有官方空投活动证据" in decision["listing_reason"]


def test_safety_filter_rejects_phishing_old_and_non_allowlisted():
    phishing = _platform_record(
        "okx-announcements", "okx:phish", "Claim rewards: enter your seed phrase",
        "https://www.okx.com/en-us/help/claim", published_at=NOW,
    )
    assert _platform_listing_rejection(phishing, now=NOW) == "phishing_signal"

    chinese_phishing = _platform_record(
        "kucoin-activities", "kucoin:phish", "输入助记词领取奖励",
        "https://www.kucoin.com/announcement/claim", published_at=NOW,
    )
    assert _platform_listing_rejection(chinese_phishing, now=NOW) == "phishing_signal"

    old = _platform_record(
        "binance-announcements", "binance:old", "Old Airdrop Campaign",
        "https://www.binance.com/en/support/announcement/old",
        published_at=NOW - timedelta(days=91),
    )
    assert _platform_listing_rejection(old, now=NOW) == "activity_older_than_90_days"

    off_domain = _platform_record(
        "okx-announcements", "okx:evil", "Share rewards campaign",
        "https://okx-rewards.example/claim", published_at=NOW,
    )
    assert _platform_listing_rejection(off_domain, now=NOW) == "unsafe_or_non_allowlisted_url"

    http_link = _platform_record(
        "bybit-announcements", "bybit:http", "Points campaign",
        "http://www.bybit.com/campaign", published_at=NOW,
    )
    assert _platform_listing_rejection(http_link, now=NOW) == "unsafe_or_non_allowlisted_url"


def test_platform_listed_scoring_publishes_ordinary_without_verification():
    decision = evaluate_campaign({
        "trust_status": "platform_listed",
        "official_url": "https://www.kucoin.com/announcement/nea-campaign",
        "campaign_status": "ongoing",
        "campaign_type": "platform_activity",
    })
    assert decision["tier"] == "ordinary"
    assert decision["is_published"] is True
    assert "未核实平台直上" in decision["listing_reason"]

    ended = evaluate_campaign({
        "trust_status": "platform_listed",
        "official_url": "https://www.kucoin.com/announcement/nea-campaign",
        "campaign_status": "ended",
    })
    assert ended["is_published"] is False

    unsafe = evaluate_campaign({
        "trust_status": "platform_listed",
        "official_url": "http://www.kucoin.com/announcement/nea-campaign",
        "campaign_status": "ongoing",
    })
    assert unsafe["tier"] == "observation"
    assert unsafe["is_published"] is False

    risky = evaluate_campaign({
        "trust_status": "platform_listed",
        "official_url": "https://www.kucoin.com/announcement/nea-campaign",
        "campaign_status": "ongoing",
        "corroborated_risk": True,
    })
    assert risky["is_published"] is False

    # Generic unverified records keep the old observation semantics.
    unverified = evaluate_campaign({
        "trust_status": "unverified",
        "official_url": "https://project.example/airdrop",
        "campaign_status": "ongoing",
    })
    assert unverified["tier"] == "observation"
    assert unverified["is_published"] is False


class _FakeDb:
    def __init__(self, existing=None):
        self.existing = existing
        self.added = []

    async def scalar(self, statement):
        return self.existing

    def add(self, value):
        self.added.append(value)
        self.existing = value

    async def flush(self):
        pass


def test_upsert_platform_campaign_publishes_unverified_listing():
    record = _normalize_kucoin_activities({"data": {"items": [
        {"annId": 999, "annTitle": "XYZ Listing Campaign — Giveaway",
         "annDesc": "Share the prize pool",
         "annUrl": "https://www.kucoin.com/announcement/xyz-campaign",
         "cTime": RECENT_MS},
    ]}})[0]
    db = _FakeDb()
    created = asyncio.run(_upsert_platform_campaign(db, record=record, now=NOW))
    assert created is True
    campaign = db.added[0]
    assert isinstance(campaign, AirdropCampaign)
    assert campaign.is_published is True
    assert campaign.tier == "ordinary"
    assert campaign.trust_status == "platform_listed"
    assert campaign.campaign_type == "platform_activity"
    assert campaign.campaign_status == "ongoing"
    assert campaign.source_name == "kucoin-activities"
    assert campaign.official_url == "https://www.kucoin.com/announcement/xyz-campaign"
    assert campaign.source_url == campaign.official_url
    assert campaign.description.startswith("未核实：来自 KuCoin 平台公开项目/活动")
    assert campaign.requires_kyc is None
    assert campaign.chain is None
    assert campaign.last_verified_at is None

    # A second sync updates the same row instead of duplicating it.
    created_again = asyncio.run(_upsert_platform_campaign(db, record=record, now=NOW))
    assert created_again is False
    assert len(db.added) == 1
    assert campaign.is_published is True



def test_missing_publication_date_stays_unknown_and_is_not_rejected():
    record = _platform_record(
        "okx-announcements", "okx:unknown-date", "Points campaign",
        "https://www.okx.com/en-us/help/points-campaign",
        published_at=None,
    )
    assert record["published_at"] is None
    assert _platform_listing_rejection(record, now=NOW) is None


def test_expired_platform_end_date_unpublishes_immediately():
    record = _platform_record(
        "bybit-announcements", "bybit:ended", "Bybit points campaign",
        "https://announcements.bybit.com/en/article/points/",
        published_at=NOW - timedelta(days=2),
        ends_at=NOW - timedelta(minutes=1),
    )
    db = _FakeDb()
    assert asyncio.run(_upsert_platform_campaign(db, record=record, now=NOW)) is True
    campaign = db.added[0]
    assert campaign.campaign_status == "ended"
    assert campaign.tier == "archived"
    assert campaign.is_published is False
    assert "立即" in campaign.listing_reason


def test_upsert_defillama_lead_is_archived_not_published():
    record = _normalize_defillama_tokenless([{
        "name": "Tokenless Protocol",
        "slug": "tokenless-protocol",
        "symbol": "-",
        "tvl": 5_000_000,
        "category": "Lending",
        "url": "https://protocol.example/",
    }])[0]
    db = _FakeDb()
    assert asyncio.run(_upsert_platform_campaign(db, record=record, now=NOW)) is True
    campaign = db.added[0]
    assert campaign.campaign_type == "potential_airdrop"
    assert campaign.tier == "archived"
    assert campaign.is_published is False
    assert "没有官方空投活动证据" in campaign.listing_reason


def test_upsert_platform_campaign_rejects_old_activity():
    record = _platform_record(
        "binance-announcements", "binance:ancient", "Ancient Airdrop",
        "https://www.binance.com/en/support/announcement/ancient",
        published_at=datetime.fromtimestamp(OLD_MS / 1000, tz=timezone.utc),
    )
    db = _FakeDb()
    assert asyncio.run(_upsert_platform_campaign(db, record=record, now=NOW)) is False
    assert db.added == []


class _Scalars:
    def __init__(self, values):
        self.values = values

    def __iter__(self):
        return iter(self.values)


class _ScoringDb:
    def __init__(self, campaigns):
        self.campaigns = campaigns
        self.added = []

    async def scalars(self, statement):
        return _Scalars(self.campaigns)

    def add(self, value):
        self.added.append(value)

    async def commit(self):
        pass


class _ArchiveDb:
    def __init__(self, campaigns):
        self.campaigns = campaigns

    async def scalars(self, statement):
        return _Scalars(self.campaigns)


def test_missing_platform_campaign_archives_only_after_successful_source_window():
    stale = AirdropCampaign(
        source_key="okx:stale",
        source_name="okx-announcements",
        source_url="https://www.okx.com/en-us/help/stale",
        name="Stale campaign",
        description="",
        official_url="https://www.okx.com/en-us/help/stale",
        campaign_type="platform_activity",
        campaign_status="ongoing",
        trust_status="platform_listed",
        tier="ordinary",
        is_published=True,
        last_seen_at=NOW - timedelta(days=8),
    )
    fresh = AirdropCampaign(
        source_key="okx:fresh",
        source_name="okx-announcements",
        source_url="https://www.okx.com/en-us/help/fresh",
        name="Fresh campaign",
        description="",
        official_url="https://www.okx.com/en-us/help/fresh",
        campaign_type="platform_activity",
        campaign_status="ongoing",
        trust_status="platform_listed",
        tier="ordinary",
        is_published=True,
        last_seen_at=NOW - timedelta(days=1),
    )
    db = _ArchiveDb([stale, fresh])
    archived = asyncio.run(_archive_missing_platform_campaigns(
        db,
        source_name="okx-announcements",
        active_source_keys=set(),
        rejected_source_keys=set(),
        now=NOW,
    ))
    assert archived == 1
    assert stale.is_published is False
    assert stale.tier == "archived"
    assert fresh.is_published is True


def test_recalculation_keeps_platform_listed_campaign_published():
    campaign = AirdropCampaign(
        source_key="kucoin:999",
        source_name="kucoin-activities",
        source_url="https://www.kucoin.com/announcement/xyz-campaign",
        name="XYZ Listing Campaign",
        description="未核实：来自 KuCoin 平台公开项目/活动",
        official_url="https://www.kucoin.com/announcement/xyz-campaign",
        campaign_type="platform_activity",
        campaign_status="ongoing",
        trust_status="platform_listed",
        tier="observation",
        is_published=False,
        score_breakdown={},
        risk_flags=[],
        source_conflict=False,
        corroborated_risk=False,
        low_heat_success_count=0,
        created_at=NOW,
    )
    result = asyncio.run(recalculate_campaign_scores(_ScoringDb([campaign])))
    assert result["publishable"] == 1
    assert campaign.tier == "ordinary"
    assert campaign.is_published is True
    assert "未核实平台直上" in campaign.listing_reason
