import csv
import io
import ipaddress
import re
import unicodedata
from collections import defaultdict

from pydantic import BaseModel

MAX_CSV_BYTES = 10 * 1024 * 1024
MAX_ROWS = 100_000
MAX_COLUMNS = 200

_EMAIL_RE = re.compile(
    r"(?<![\w.+-])[\w.!#$%&'*+/=?^_\u0060{|}~-]+@[\w-]+(?:\.[\w-]+)+",
    re.IGNORECASE,
)
_IBAN_RE = re.compile(
    r"(?<![A-Z0-9])[A-Z]{2}\d{2}(?:[ -]?[A-Z0-9]{4}){2,7}(?:[ -]?[A-Z0-9]{1,3})?(?![A-Z0-9])",
    re.IGNORECASE,
)
_FRENCH_PHONE_RE = re.compile(
    r"(?<!\w)(?:\+33|0033|0)[1-9](?:[ .-]?\d{2}){4}(?!\w)"
)
_IPV4_RE = re.compile(r"(?<![\d.])(?:\d{1,3}\.){3}\d{1,3}(?![\d.])")

_HEADER_CATEGORIES: dict[str, set[str]] = {
    "EMAIL": {"email", "mail", "courriel"},
    "PHONE": {"phone", "telephone", "tel", "mobile", "gsm"},
    "IBAN": {"iban", "bankaccount"},
    "IP_ADDRESS": {"ip", "ipaddress"},
    "NAME": {"name", "nom", "prenom", "firstname", "lastname", "surname", "givenname", "familyname"},
    "ADDRESS": {"address", "adresse", "street"},
}
_VALUE_PATTERNS = (
    ("EMAIL", _EMAIL_RE),
    ("IBAN", _IBAN_RE),
    ("PHONE", _FRENCH_PHONE_RE),
)


def _is_valid_iban(candidate: str) -> bool:
    compact = re.sub(r"[ -]", "", candidate).upper()
    if not 15 <= len(compact) <= 34:
        return False
    if not compact[:2].isalpha() or not compact[2:4].isdigit():
        return False

    rearranged = compact[4:] + compact[:4]
    remainder = 0
    for character in rearranged:
        if character.isdigit():
            digits = character
        elif "A" <= character <= "Z":
            digits = str(ord(character) - ord("A") + 10)
        else:
            return False
        for digit in digits:
            remainder = (remainder * 10 + int(digit)) % 97
    return remainder == 1


class InvalidDatasetError(ValueError):
    """Raised when an uploaded CSV cannot be safely processed."""


class DataColumnProfile(BaseModel):
    name: str
    inferred_type: str
    null_count: int
    distinct_count: int
    detected_pii_types: list[str]
    masked_values_count: int


class DataPreparationResponse(BaseModel):
    file_name: str
    row_count: int
    column_count: int
    masked_cell_count: int
    columns: list[DataColumnProfile]
    warnings: list[str]
    anonymized_csv: str


def _normalized_header(value: str) -> set[str]:
    without_accents = "".join(
        char
        for char in unicodedata.normalize("NFKD", value.casefold())
        if not unicodedata.combining(char)
    )
    return set(re.findall(r"[a-z0-9]+", without_accents))


def _header_category(header: str) -> str | None:
    tokens = _normalized_header(header)
    for category, known_names in _HEADER_CATEGORIES.items():
        if tokens.intersection(known_names):
            return category
    return None


def _infer_type(values: list[str]) -> str:
    present = [value.strip() for value in values if value and value.strip()]
    if not present:
        return "empty"

    numeric = 0
    sample = present[:1000]
    for value in sample:
        try:
            float(value.replace(",", "."))
            numeric += 1
        except ValueError:
            pass
    if numeric / len(sample) >= 0.9:
        return "number"

    date_like = sum(
        1
        for value in sample
        if re.fullmatch(r"\d{4}-\d{2}-\d{2}(?:[T ].*)?", value)
        or re.fullmatch(r"\d{2}/\d{2}/\d{4}", value)
    )
    if date_like / len(sample) >= 0.8:
        return "date"
    return "string"


def prepare_csv_content(content: bytes, filename: str) -> DataPreparationResponse:
    safe_filename = (filename or "dataset.csv").replace("\\", "/").rsplit("/", 1)[-1]
    if not safe_filename.casefold().endswith(".csv"):
        raise InvalidDatasetError("Only .csv files are supported.")
    if not content:
        raise InvalidDatasetError("The uploaded CSV is empty.")
    if len(content) > MAX_CSV_BYTES:
        raise InvalidDatasetError("The CSV exceeds the 10 MB processing limit.")

    try:
        text = content.decode("utf-8-sig")
    except UnicodeDecodeError as exception:
        raise InvalidDatasetError("The CSV must be encoded as UTF-8.") from exception

    if "\x00" in text:
        raise InvalidDatasetError("The CSV contains a null byte and cannot be processed.")

    try:
        dialect = csv.Sniffer().sniff(text[:8192], delimiters=",;\t|")
    except csv.Error:
        dialect = csv.excel

    reader = csv.reader(io.StringIO(text, newline=""), dialect=dialect)
    headers = next(reader, None)
    if not headers:
        raise InvalidDatasetError("The CSV must contain a header row.")

    headers = [header.strip() for header in headers]
    if any(not header for header in headers):
        raise InvalidDatasetError("CSV column names cannot be empty.")
    if len(headers) > MAX_COLUMNS:
        raise InvalidDatasetError("The CSV exceeds the 200-column processing limit.")
    if len(set(headers)) != len(headers):
        raise InvalidDatasetError("CSV column names must be unique.")

    rows: list[list[str]] = []
    for row_number, raw_row in enumerate(reader, start=2):
        if not raw_row or (len(raw_row) == 1 and not raw_row[0].strip()):
            continue
        if len(rows) >= MAX_ROWS:
            raise InvalidDatasetError("The CSV exceeds the 100,000-row processing limit.")
        if len(raw_row) > len(headers):
            raise InvalidDatasetError(f"CSV row {row_number} has more values than the header.")
        rows.append(raw_row + [""] * (len(headers) - len(raw_row)))

    token_map: dict[tuple[str, str], str] = {}
    token_counters: defaultdict[str, int] = defaultdict(int)

    def replacement_token(category: str, original: str) -> str:
        key = (category, original.casefold())
        if key not in token_map:
            token_counters[category] += 1
            token_map[key] = f"[{category}_{token_counters[category]}]"
        return token_map[key]

    masked_rows: list[list[str]] = []
    column_pii: list[set[str]] = [set() for _ in headers]
    column_mask_counts = [0 for _ in headers]
    masked_cell_count = 0

    for row in rows:
        masked_row: list[str] = []
        for column_index, original in enumerate(row):
            category = _header_category(headers[column_index])
            detected: set[str] = set()

            if original.strip() and category:
                detected.add(category)
                masked = replacement_token(category, original.strip())
            else:
                masked = original
                for pattern_category, pattern in _VALUE_PATTERNS:
                    def replace_match(
                        match: re.Match[str],
                        current_category: str = pattern_category,
                    ) -> str:
                        matched_value = match.group(0)
                        if current_category == "IBAN" and not _is_valid_iban(matched_value):
                            return matched_value
                        detected.add(current_category)
                        return replacement_token(current_category, matched_value)

                    masked = pattern.sub(replace_match, masked)

                def replace_ip(match: re.Match[str]) -> str:
                    matched_value = match.group(0)
                    try:
                        ipaddress.ip_address(matched_value)
                    except ValueError:
                        return matched_value
                    detected.add("IP_ADDRESS")
                    return replacement_token("IP_ADDRESS", matched_value)

                masked = _IPV4_RE.sub(replace_ip, masked)

            if detected:
                column_pii[column_index].update(detected)
            if masked != original:
                column_mask_counts[column_index] += 1
                masked_cell_count += 1
            masked_row.append(masked)
        masked_rows.append(masked_row)

    profiles: list[DataColumnProfile] = []
    for column_index, header in enumerate(headers):
        values = [row[column_index] for row in rows]
        present_values = [value for value in values if value.strip()]
        header_category = _header_category(header)
        detected_types = set(column_pii[column_index])
        if header_category and present_values:
            detected_types.add(header_category)
        profiles.append(
            DataColumnProfile(
                name=header,
                inferred_type=_infer_type(values),
                null_count=len(values) - len(present_values),
                distinct_count=len(set(present_values)),
                detected_pii_types=sorted(detected_types),
                masked_values_count=column_mask_counts[column_index],
            )
        )

    output = io.StringIO(newline="")
    writer = csv.writer(output, delimiter=dialect.delimiter, lineterminator="\n")
    writer.writerow(headers)
    writer.writerows(masked_rows)

    return DataPreparationResponse(
        file_name=safe_filename,
        row_count=len(rows),
        column_count=len(headers),
        masked_cell_count=masked_cell_count,
        columns=profiles,
        warnings=[
            "Detection is heuristic and covers recognized column names plus common email, French phone, IBAN and IPv4 patterns.",
            "Free-text context, indirect identifiers and uncommon formats may still contain personal data. Review the output before using it.",
            "This tool does not certify GDPR compliance or guarantee irreversible anonymization.",
        ],
        anonymized_csv=output.getvalue(),
    )
