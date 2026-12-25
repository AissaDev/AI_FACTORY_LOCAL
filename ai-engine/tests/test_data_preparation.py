from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_profiles_and_masks_direct_identifiers() -> None:
    payload = (
        "nom;email;telephone;notes\n"
        "Alice Martin;alice@example.com;0612345678;Contact alice@example.com\n"
        "Alice Martin;alice@example.com;0612345678;Second row\n"
    ).encode("utf-8")

    response = client.post(
        "/api/v1/data/prepare",
        content=payload,
        headers={"Content-Type": "text/csv", "X-Filename": "customers.csv"},
    )

    assert response.status_code == 200
    result = response.json()
    assert result["row_count"] == 2
    assert result["column_count"] == 4
    assert result["masked_cell_count"] >= 6
    assert "alice@example.com" not in result["anonymized_csv"]
    assert "0612345678" not in result["anonymized_csv"]
    assert "Alice Martin" not in result["anonymized_csv"]
    assert "[EMAIL_1]" in result["anonymized_csv"]
    assert "[PHONE_1]" in result["anonymized_csv"]
    assert result["columns"][1]["detected_pii_types"] == ["EMAIL"]
    assert result["columns"][2]["detected_pii_types"] == ["PHONE"]
    assert "sample_values" not in result["columns"][0]
    assert any("does not certify GDPR" in warning for warning in result["warnings"])


def test_detects_iban_and_ip_addresses_in_unclassified_columns() -> None:
    payload = (
        "reference;details\n"
        "A-1;IBAN FR1420041010050500013M02606 from 192.168.1.25\n"
    ).encode("utf-8")

    response = client.post(
        "/api/v1/data/prepare",
        content=payload,
        headers={"Content-Type": "text/csv", "X-Filename": "details.csv"},
    )

    assert response.status_code == 200
    result = response.json()
    assert "FR1420041010050500013M02606" not in result["anonymized_csv"]
    assert "192.168.1.25" not in result["anonymized_csv"]
    assert "IBAN" in result["columns"][1]["detected_pii_types"]
    assert "IP_ADDRESS" in result["columns"][1]["detected_pii_types"]


def test_rejects_non_csv_filename() -> None:
    response = client.post(
        "/api/v1/data/prepare",
        content=b"name,email\nAlice,alice@example.com\n",
        headers={"Content-Type": "text/csv", "X-Filename": "customers.xlsx"},
    )

    assert response.status_code == 422


def test_rejects_invalid_utf8() -> None:
    response = client.post(
        "/api/v1/data/prepare",
        content=b"name,email\nAlice,\xff\n",
        headers={"Content-Type": "text/csv", "X-Filename": "invalid.csv"},
    )

    assert response.status_code == 422


def test_rejects_duplicate_or_empty_headers() -> None:
    duplicate = client.post(
        "/api/v1/data/prepare",
        content=b"name,name\nAlice,Bob\n",
        headers={"Content-Type": "text/csv", "X-Filename": "duplicate.csv"},
    )
    empty = client.post(
        "/api/v1/data/prepare",
        content=b"name,\nAlice,Bob\n",
        headers={"Content-Type": "text/csv", "X-Filename": "empty-header.csv"},
    )

    assert duplicate.status_code == 422
    assert empty.status_code == 422
