from uuid import uuid4
from decimal import Decimal
import hashlib

import pytest
from fastapi.testclient import TestClient

from app.database import get_db
from fastapi import HTTPException
from app.main import app
from app.api.community_stats import CommunityAssetAmount, CommunityContributionRequest, normalize_public_asset_breakdown
from app.models import CommunityProjectStats, User
from app.routers.auth import get_optional_current_user
from app.services.transaction_verification import VerificationResult
from app.services.community_privacy import anonymous_contributor_fingerprint


@pytest.fixture(autouse=True)
def stub_chain_verification(monkeypatch):
    async def fake_verify(network, wallet_address, tx_hash, expected_gas_usd):
        fingerprint = hashlib.sha256(f"{network.lower()}:{tx_hash.lower()}".encode()).hexdigest()
        return VerificationResult(
            tier="amount_verified",
            gas_cost_usd=Decimal(str(expected_gas_usd)),
            tx_fingerprint=fingerprint,
            metadata={
                "network": network.lower(), "block_timestamp": 1794258505,
                "price_updated_at": 1794258400, "native_fee": "0.001", "native_symbol": "ETH",
                "price_source": "chainlink:ethereum", "fee_components_complete": True
            },
        )
    monkeypatch.setattr("app.api.community_stats.verify_community_transaction", fake_verify)


def _headers(client, prefix: str):
    username = f"{prefix}{uuid4().hex[:12]}"
    response = client.post("/api/auth/register", json={
        "username": username, "password": "strong-password-123"
    })
    assert response.status_code == 201
    return {"Authorization": f"Bearer {response.json()['access_token']}"}




def test_reward_confirmation_defaults_to_unconfirmed():
    payload = CommunityContributionRequest(
        event_id=uuid4(),
        network="ethereum",
        wallet_address="0x1234567890abcdef1234567890abcdef12345678",
        tx_hash="0x" + "a" * 64,
        public_contribution_opt_in=True,
        gas_cost_usd=Decimal("1.00"),
    )
    assert payload.actual_reward_confirmed is False


def test_contributor_id_is_hmac_fingerprinted_and_never_returned_raw(monkeypatch):
    contributor_id = uuid4()
    monkeypatch.setenv("COMMUNITY_CONTRIBUTOR_HMAC_SECRET", "test-secret-that-is-long-enough-123456")
    first = anonymous_contributor_fingerprint(contributor_id)
    second = anonymous_contributor_fingerprint(contributor_id)
    other = anonymous_contributor_fingerprint(uuid4())
    assert first == second
    assert first != other
    assert len(first) == 64
    assert str(contributor_id) not in first


def test_public_valuation_source_is_allowlisted_and_cannot_embed_private_identifiers():
    address = "0x1234567890abcdef1234567890abcdef12345678"
    tx_hash = "0x" + "a" * 62

    def asset(source):
        return CommunityAssetAmount(
            kind="reward", amount_native=Decimal("1"), symbol="TOKEN",
            usd_valuation=Decimal("1"), valuation_source=source,
        )

    assert asset("CoinPaprika").valuation_source == "coinpaprika"
    assert asset("chainlink:ethereum").valuation_source == "chainlink:ethereum"
    assert asset("manual_usd_entry").valuation_source == "manual_usd_entry"
    assert asset(address).valuation_source == "user_reported"
    assert asset(tx_hash).valuation_source == "user_reported"


def test_reward_asset_breakdown_must_be_complete_and_match_actual_usd_total():
    verification = VerificationResult(
        tier="transaction_linked",
        gas_cost_usd=Decimal("1.00"),
        tx_fingerprint="fingerprint",
        metadata={},
    )
    incomplete = [
        CommunityAssetAmount(
            kind="reward", amount_native=Decimal("100"), symbol="TOKEN",
            decimals=18, usd_valuation=None,
        )
    ]
    with pytest.raises(HTTPException) as missing_quote:
        normalize_public_asset_breakdown(incomplete, Decimal("0"), verification)
    assert missing_quote.value.status_code == 422

    mismatched = [
        CommunityAssetAmount(
            kind="reward", amount_native=Decimal("100"), symbol="TOKEN",
            decimals=18, usd_valuation=Decimal("1000"),
        )
    ]
    with pytest.raises(HTTPException) as wrong_total:
        normalize_public_asset_breakdown(mismatched, Decimal("1"), verification)
    assert wrong_total.value.status_code == 422


def test_amount_verified_gas_breakdown_is_replaced_by_one_server_derived_row():
    verification = VerificationResult(
        tier="amount_verified",
        gas_cost_usd=Decimal("0.063"),
        tx_fingerprint="fingerprint",
        metadata={
            "price_updated_at": 1794258400,
            "native_fee": "0.000021",
            "native_symbol": "ETH",
            "price_source": "chainlink:ethereum",
        },
    )
    assets = [
        CommunityAssetAmount(
            kind="gas", amount_native=Decimal("99"), symbol="FAKE",
            decimals=18, usd_valuation=Decimal("999"),
        ),
        CommunityAssetAmount(
            kind="gas", amount_native=Decimal("88"), symbol="DUP",
            decimals=18, usd_valuation=Decimal("888"),
        ),
        CommunityAssetAmount(
            kind="reward", amount_native=Decimal("10"), symbol="LINEA",
            decimals=18, usd_valuation=Decimal("4.50"),
        ),
    ]
    normalized = normalize_public_asset_breakdown(assets, Decimal("4.50"), verification)
    gas_rows = [row for row in normalized if row["kind"] == "gas"]
    assert len(gas_rows) == 1
    assert gas_rows[0]["symbol"] == "ETH"
    assert gas_rows[0]["amount_native"] == "0.000021"
    assert gas_rows[0]["usd_valuation"] == "0.063"
    assert gas_rows[0]["valuation_source"] == "chainlink:ethereum"
    assert [row["symbol"] for row in normalized if row["kind"] == "reward"] == ["LINEA"]


def test_community_contribution_is_idempotent_and_public_stats_are_aggregated():
    with TestClient(app) as client:
        headers = _headers(client, "contrib")
        event_id = str(uuid4())
        payload = {
            "event_id": event_id,
            "network": "ethereum",
            "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
            "tx_hash": "0x" + "a" * 64,
            "public_contribution_opt_in": True,
            "actual_reward_confirmed": True,
            "gas_cost_usd": "2.50",
            "actual_reward_usd": "12.00",
            "asset_breakdown": [
                {"kind": "gas", "amount_native": "0.001", "symbol": "ETH", "decimals": 18,
                 "usd_valuation": "2.50", "valuation_timestamp": "2026-11-09T08:00:00+00:00", "valuation_source": "coinpaprika"},
                {"kind": "reward", "amount_native": "100", "symbol": "LINEA", "decimals": 18,
                 "usd_valuation": "12.00", "valuation_timestamp": "2026-11-09T08:00:00+00:00", "valuation_source": "user_input"},
            ],
        }
        first = client.post(
            "/api/community/projects/linea/contributions",
            headers=headers,
            json=payload,
        )
        assert first.status_code == 200
        assert first.json()["total_gas_cost_usd"] == 2.5
        assert first.json()["total_actual_reward_usd"] == 12.0
        assert first.json()["total_reward_usd"] == 12.0
        assert first.json()["total_estimated_reward_usd"] == 0.0
        assert first.json()["data_quality"] == "approximate_actual_and_estimated"
        assert first.json()["verification_tier"] == "amount_verified"
        assert first.json()["gas_by_verification_tier"]["amount_verified"] == 2.5
        assert "total_interactions" not in first.json()
        assert "contribution_count" not in first.json()

        second = client.post(
            "/api/community/projects/linea/contributions",
            headers=headers,
            json=payload,
        )
        assert second.status_code == 200
        assert second.json()["total_gas_cost_usd"] == 2.5
        assert second.json()["total_actual_reward_usd"] == 12.0

        conflicting_payload = {**payload, "actual_reward_usd": "1200.00"}
        conflict = client.post(
            "/api/community/projects/linea/contributions",
            headers=headers,
            json=conflicting_payload,
        )
        assert conflict.status_code == 422
        assert conflict.json()["detail"] == "奖励代币明细估值合计与本笔实际收益不一致"

        public = client.get("/api/community/projects/linea/stats")
        assert public.status_code == 200
        assert "total_interactions" not in public.json()
        assert "contribution_count" not in public.json()


def test_estimated_reward_contributes_to_approximate_public_income_without_becoming_actual():
    with TestClient(app) as client:
        payload = {
            "event_id": str(uuid4()),
            "network": "base",
            "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
            "tx_hash": "0x" + "e" * 64,
            "public_contribution_opt_in": True,
            "gas_cost_usd": "1.25",
            "actual_reward_usd": "0",
            "estimated_reward_usd": "18.75",
            "actual_reward_confirmed": False,
            "contributor_id": str(uuid4()),
        }
        response = client.post("/api/community/projects/base/contributions", json=payload)
        assert response.status_code == 200
        body = response.json()
        assert body["total_gas_cost_usd"] == 1.25
        assert body["total_actual_reward_usd"] == 0.0
        assert body["total_estimated_reward_usd"] == 18.75
        assert body["total_reward_usd"] == 18.75
        assert body["data_quality"] == "approximate_actual_and_estimated"


def test_hashless_official_project_contribution_is_user_reported_and_idempotent(monkeypatch):
    async def unexpected_verification(*args, **kwargs):
        raise AssertionError("hashless user-reported contributions must not call chain verification")

    monkeypatch.setattr("app.api.community_stats.verify_community_transaction", unexpected_verification)
    with TestClient(app) as client:
        payload = {
            "event_id": str(uuid4()),
            "network": "ethereum",
            "public_contribution_opt_in": True,
            "gas_cost_usd": "1.25",
            "actual_reward_usd": "0",
            "estimated_reward_usd": "4.50",
            "actual_reward_confirmed": False,
        }
        baseline = client.get("/api/community/projects/linea/stats").json()
        baseline_gas = baseline["total_gas_cost_usd"]
        baseline_actual = baseline["total_actual_reward_usd"]
        baseline_estimated = baseline["total_estimated_reward_usd"]
        baseline_user_reported_gas = baseline["gas_by_verification_tier"].get("user_reported", 0.0)

        first = client.post("/api/community/projects/linea/contributions", json=payload)
        assert first.status_code == 200
        body = first.json()
        assert body["verification_tier"] == "user_reported"
        assert body["total_gas_cost_usd"] == baseline_gas + 1.25
        assert body["total_actual_reward_usd"] == baseline_actual
        assert body["total_estimated_reward_usd"] == baseline_estimated + 4.5
        assert body["gas_by_verification_tier"]["user_reported"] == baseline_user_reported_gas + 1.25

        retry = client.post("/api/community/projects/linea/contributions", json=payload)
        assert retry.status_code == 200
        assert retry.json()["verification_tier"] == "user_reported"
        assert retry.json()["total_gas_cost_usd"] == baseline_gas + 1.25
        assert retry.json()["total_estimated_reward_usd"] == baseline_estimated + 4.5

        another = {
            **payload,
            "event_id": str(uuid4()),
            "gas_cost_usd": "0.50",
            "estimated_reward_usd": "2.50",
        }
        second_event = client.post("/api/community/projects/linea/contributions", json=another)
        assert second_event.status_code == 200
        assert second_event.json()["total_gas_cost_usd"] == baseline_gas + 1.75
        assert second_event.json()["total_estimated_reward_usd"] == baseline_estimated + 7.0

        gas_only = {
            **payload,
            "event_id": str(uuid4()),
            "gas_cost_usd": "0.25",
            "actual_reward_usd": "0",
            "estimated_reward_usd": None,
        }
        third_event = client.post("/api/community/projects/linea/contributions", json=gas_only)
        assert third_event.status_code == 200
        assert third_event.json()["total_gas_cost_usd"] == baseline_gas + 2.0
        assert third_event.json()["total_actual_reward_usd"] == baseline_actual
        assert third_event.json()["total_estimated_reward_usd"] == baseline_estimated + 7.0


def test_guest_can_contribute_to_public_stats_idempotently():
    with TestClient(app) as client:
        payload = {
            "event_id": str(uuid4()),
            "network": "ethereum",
            "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
            "tx_hash": "0x" + "b" * 64,
            "public_contribution_opt_in": True,
            "actual_reward_confirmed": True,
            "gas_cost_usd": "0.75",
            "actual_reward_usd": "3.25",
        }
        response = client.post("/api/community/projects/scroll/contributions", json=payload)
        assert response.status_code == 200
        assert response.json()["total_gas_cost_usd"] == 0.75
        assert response.json()["total_actual_reward_usd"] == 3.25

        retry = client.post("/api/community/projects/scroll/contributions", json=payload)
        assert retry.status_code == 200
        assert retry.json()["total_gas_cost_usd"] == 0.75
        assert retry.json()["total_actual_reward_usd"] == 3.25

        public = client.get("/api/community/projects/scroll/stats")
        assert public.status_code == 200
        assert "total_interactions" not in public.json()
        assert "contribution_count" not in public.json()


def test_authenticated_public_contribution_does_not_persist_account_identity():
    event_id = uuid4()
    captured = {}

    class FakeResult:
        def scalar_one_or_none(self):
            return event_id

        def all(self):
            return []

        def one(self):
            return type("RatingStats", (), {"average": None, "count": 0})()

    class FakeDatabase:
        async def scalar(self, statement):
            return type("ActiveCatalogEntry", (), {"is_active": True})()

        async def execute(self, statement):
            if not captured:
                captured.update(statement.compile().params)
            return FakeResult()

        async def commit(self):
            return None

        async def get(self, model, key):
            assert model is CommunityProjectStats
            return None

    fake_db = FakeDatabase()
    fake_user = User(
        id=uuid4(),
        username="testuser",
        uid="123456",
        email=None,
        password_hash=None,
        display_name="Test User",
    )

    async def override_db():
        yield fake_db

    async def override_user():
        return fake_user

    app.dependency_overrides[get_db] = override_db
    app.dependency_overrides[get_optional_current_user] = override_user
    try:
        with TestClient(app) as client:
            response = client.post(
                "/api/community/projects/linea/contributions",
                json={
                    "event_id": str(event_id),
                    "network": "ethereum",
                    "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
                    "tx_hash": "0x" + "c" * 64,
                    "public_contribution_opt_in": True,
                    "gas_cost_usd": "1.00",
                    "actual_reward_usd": "4.00",
                },
            )
        assert response.status_code == 200
        assert captured["user_id"] is None
        assert "tx_hash" not in captured
        assert "wallet_address" not in captured
        assert "tx_fingerprint" in captured
    finally:
        app.dependency_overrides.pop(get_db, None)
        app.dependency_overrides.pop(get_optional_current_user, None)


def test_global_rating_requires_verified_participation_and_upserts_per_account():
    with TestClient(app) as client:
        headers = _headers(client, "rating")
        rejected = client.post(
            "/api/community/projects/linea/ratings",
            headers=headers,
            json={"score": 5},
        )
        assert rejected.status_code == 403

        ledger_payload = {
            "client_record_id": "rating-participation",
            "project_id": "community:linea",
            "project_name": "Linea",
            "chain": "ethereum",
            "wallet_address": "0x1234567890abcdef",
            "tx_hash": "0xconfirmed",
            "interaction_method": "web",
            "expected_gas_cost_usd": "1.00",
            "expected_reward_usd": None,
            "actual_gas_cost_usd": "1.00",
            "actual_reward_usd": "2.00",
            "occurred_at": "2026-11-09T01:00:00+00:00",
            "extra": {"project_official_id": "linea", "is_demo": "false"},
        }
        saved = client.put(
            "/api/personal-ledger/rating-participation",
            headers=headers,
            json=ledger_payload,
        )
        assert saved.status_code == 200

        first = client.post(
            "/api/community/projects/linea/ratings",
            headers=headers,
            json={"score": 5},
        )
        assert first.status_code == 200
        assert first.json()["average_rating"] == 5.0
        assert first.json()["rating_count"] == 1

        updated = client.post(
            "/api/community/projects/linea/ratings",
            headers=headers,
            json={"score": 4},
        )
        assert updated.status_code == 200
        assert updated.json()["average_rating"] == 4.0
        assert updated.json()["rating_count"] == 1

        public = client.get("/api/community/projects/linea/stats")
        assert public.status_code == 200
        assert public.json()["average_rating"] == 4.0
        assert public.json()["rating_count"] == 1
        assert "user_id" not in public.json()



def test_same_transaction_hash_cannot_be_reused_for_another_event():
    with TestClient(app) as client:
        first_payload = {
            "event_id": str(uuid4()),
            "network": "ethereum",
            "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
            "tx_hash": "0x" + "d" * 64,
            "public_contribution_opt_in": True,
            "gas_cost_usd": "1.00",
            "actual_reward_usd": "2.00",
        }
        first = client.post("/api/community/projects/zksync/contributions", json=first_payload)
        assert first.status_code == 200
        second_payload = {**first_payload, "event_id": str(uuid4())}
        second = client.post("/api/community/projects/base/contributions", json=second_payload)
        assert second.status_code == 409


def test_inactive_or_unknown_catalog_project_cannot_receive_new_contributions(monkeypatch):
    monkeypatch.setenv("COMMUNITY_CATALOG_ADMIN_TOKEN", "catalog-test-secret")
    headers = {"X-Catalog-Admin-Token": "catalog-test-secret"}
    catalog_payload = {
        "project_official_id": "inactive-contribution-test",
        "name": "Inactive Contribution Test",
        "chain": "Ethereum L2",
        "logo": "I",
        "description": "Test only",
        "tags": ["test"],
        "website_url": "https://example.org",
        "is_active": True,
        "sort_order": 999,
    }
    with TestClient(app) as client:
        created = client.post("/api/community/catalog", headers=headers, json=catalog_payload)
        assert created.status_code == 201
        deactivated = client.put(
            "/api/community/catalog/inactive-contribution-test",
            headers=headers,
            json={**catalog_payload, "is_active": False},
        )
        assert deactivated.status_code == 200

        payload = {
            "event_id": str(uuid4()),
            "network": "ethereum",
            "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
            "tx_hash": "0x" + "f" * 64,
            "public_contribution_opt_in": True,
            "gas_cost_usd": "1.00",
            "actual_reward_usd": "2.00",
        }
        inactive = client.post(
            "/api/community/projects/inactive-contribution-test/contributions",
            json=payload,
        )
        assert inactive.status_code == 404
        assert inactive.json()["detail"] == "该项目不在当前有效社区目录中，不能新增公共贡献"

        unknown = client.post("/api/community/projects/not-in-catalog/contributions", json=payload)
        assert unknown.status_code == 404


def test_community_contribution_requires_transaction_link_fields():
    with TestClient(app) as client:
        response = client.post(
            "/api/community/projects/missing-proof/contributions",
            json={"event_id": str(uuid4()), "gas_cost_usd": "1.00", "actual_reward_usd": "2.00"},
        )
        assert response.status_code == 422



def test_public_contribution_requires_explicit_opt_in():
    with TestClient(app) as client:
        response = client.post(
            "/api/community/projects/linea/contributions",
            json={
                "event_id": str(uuid4()),
                "network": "ethereum",
                "wallet_address": "0x1234567890abcdef1234567890abcdef12345678",
                "tx_hash": "0x" + "9" * 64,
                "public_contribution_opt_in": False,
                "gas_cost_usd": "1.00",
                "actual_reward_usd": "2.00",
            },
        )
        assert response.status_code == 403
