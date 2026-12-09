"""UNI-91 TEST.md U33, U40 to U44: reading and checking an uploaded choices CSV, and the queries it gives back."""

import pytest
from helpers import make_candidate_sets

from application import journey_datasets as datasets
from application.journey_dataset import csv_text, build_samples, parse_choices_csv, samples_to_queries

HEADER = "query_id,searched_at,entitlements,priority,has_period_ticket,wallet_low,candidate_id,in_vehicle_min,wait_min,walk_min,transfers,fare_vnd,chosen"
GOOD = "\n".join(
    [
        HEADER,
        "Q1,2026-12-01T01:00:00Z,FREE_POOR|FREE_ELDERLY,BALANCED,0,0,J1,30,5,2,1,8595,1",
        "Q1,2026-12-01T01:00:00Z,FREE_POOR|FREE_ELDERLY,BALANCED,0,0,J2,25,9,4,2,18625,0",
    ]
)


def test_u33_a_good_csv_gives_one_query_with_its_entitlements_and_chosen_row():
    samples = parse_choices_csv(GOOD)
    assert len(samples) == 1
    assert samples[0].profile.entitlements == ("FREE_POOR", "FREE_ELDERLY")
    assert samples[0].chosen == 0 and len(samples[0].candidates) == 2
    assert samples[0].candidates[0].fare_vnd == 8595


def test_the_csv_the_service_writes_is_read_back_to_the_same_queries():
    samples = build_samples(make_candidate_sets(10), 1)
    again = parse_choices_csv(csv_text(samples))
    assert samples_to_queries(again) == samples_to_queries(samples)


@pytest.mark.parametrize(
    ("text", "fragment"),
    [
        (GOOD.replace("fare_vnd,chosen", "fare,chosen"), "thiếu cột"),
        (GOOD.replace("8595", "-1"), "không được âm"),
        (GOOD.replace("BALANCED", "SLOW"), "priority"),
        (GOOD.replace("FREE_POOR|FREE_ELDERLY", "NOPE", 1), "entitlements"),
        (GOOD.replace("2026-12-01T01:00:00Z", "yesterday", 1), "searched_at"),
        (GOOD.replace(",1\nQ1", ",0\nQ1", 1), "đúng một dòng chosen=1"),
        (HEADER, "không có dòng dữ liệu"),
        ("\n".join(GOOD.splitlines()[:2]), "từ 2 ứng viên"),
    ],
    ids=["missing-column", "negative", "priority", "entitlement-code", "date", "no-chosen", "empty", "one-candidate"],
)
def test_u40_a_bad_csv_is_refused_with_a_message_naming_the_problem(text, fragment):
    with pytest.raises(ValueError, match=fragment):
        parse_choices_csv(text)


def test_u41_the_upload_gives_a_card_and_the_queries_and_refuses_what_is_too_big():
    parsed = datasets.parse_uploaded(GOOD.encode("utf-8"))
    assert parsed["card"]["source"] == "UPLOADED" and parsed["card"]["nQueries"] == 1
    assert parsed["queries"][0]["queryId"] == "Q1"
    with pytest.raises(ValueError, match="5 MB"):
        datasets.parse_uploaded(b"x" * (datasets.MAX_UPLOAD_BYTES + 1))
    with pytest.raises(ValueError, match="UTF-8"):
        datasets.parse_uploaded(b"\xff\xfe\x00")
