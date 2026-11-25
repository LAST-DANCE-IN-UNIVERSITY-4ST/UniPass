"""UNI-91 TEST.md T90 to T93, T97, T111, T112, T115, T116, U33, U39 to U41, U49, U50: the journey-choice datasets."""

import os

import pytest
from helpers import make_candidate_sets, seed_builtin

from application import journey_datasets as ds
from application.journey_dataset import CSV_COLUMNS, build_samples, csv_text, parse_choices_csv, read_choices
from application.journey_errors import DatasetNotFoundError, DatasetProtectedError, DuplicateNameError, LimitReachedError

SHARES = {"STUDENT": 40, "OFFICE": 20, "PASS": 20, "SENIOR": 20}


@pytest.fixture
def data_dir(tmp_path):
    path = str(tmp_path / "data")
    seed_builtin(path, 320)
    return path


def test_u33_a_choices_file_reads_back_with_one_chosen_row_per_query():
    samples = build_samples(make_candidate_sets(3), 1)
    back = parse_choices_csv(csv_text(samples))
    assert len(back) == 3
    assert [s.chosen for s in back] == [s.chosen for s in samples]
    assert all(len(s.candidates) >= 2 for s in back)


def test_t90_rows_are_paged_twenty_at_a_time_up_to_the_last_remainder(data_dir):
    card = ds.get_card(data_dir, "builtin")
    first = ds.dataset_rows(data_dir, "builtin", 0, 20)
    assert len(first["items"]) == 20 and first["total"] == card["nRows"]
    last_page = (card["nRows"] - 1) // 20
    last = ds.dataset_rows(data_dir, "builtin", last_page, 20)
    assert len(last["items"]) == card["nRows"] - last_page * 20
    assert ds.dataset_rows(data_dir, "builtin", last_page + 1, 20)["items"] == []


def test_t90_an_unknown_or_unsafe_id_is_not_found(data_dir):
    for bad in ("nope", "../x", "..%2Fx", ""):
        with pytest.raises(DatasetNotFoundError):
            ds.dataset_rows(data_dir, bad, 0, 20)


def test_u41_the_group_shares_are_followed_within_five_points():
    samples = build_samples(make_candidate_sets(1000), 3, SHARES)
    counts = {g: sum(1 for s in samples if s.group == g) for g in SHARES}
    for group, percent in SHARES.items():
        assert abs(counts[group] / 1000 - percent / 100) <= 0.05


def test_t91_the_same_seed_gives_the_same_dataset_and_the_size_asked(data_dir):
    a = ds.create_simulated(data_dir, "A", 200, SHARES, 1)
    b = ds.create_simulated(data_dir, "B", 200, SHARES, 1)
    assert a["nQueries"] == b["nQueries"] == 200 and a["source"] == "SIMULATED"
    read = lambda card: open(os.path.join(data_dir, "datasets", card["datasetId"], "journey_choices.csv"), encoding="utf-8").read()
    assert read(a) == read(b)


def test_t92_too_many_queries_or_shares_that_do_not_add_up_are_refused(data_dir):
    with pytest.raises(ValueError):
        ds.create_simulated(data_dir, "x", 99999, SHARES, 1)
    with pytest.raises(ValueError):
        ds.create_simulated(data_dir, "y", 50, {"STUDENT": 40, "OFFICE": 20, "PASS": 20, "SENIOR": 10}, 1)


def test_t93_an_upload_names_the_first_bad_line(data_dir):
    good = csv_text(build_samples(make_candidate_sets(5), 1))
    lines = good.splitlines()
    assert ds.save_uploaded(data_dir, "ok", good.encode())["source"] == "UPLOADED"
    with pytest.raises(ValueError, match="thiếu cột"):
        ds.save_uploaded(data_dir, "m", good.replace("fare_vnd", "fare", 1).encode())
    with pytest.raises(ValueError, match="2 ứng viên"):
        ds.save_uploaded(data_dir, "o", "\n".join(lines[:2]).encode())
    two_chosen = "\n".join([lines[0]] + [row[:-1] + "1" for row in lines[1:3]]).encode()
    with pytest.raises(ValueError, match="đúng một dòng"):
        ds.save_uploaded(data_dir, "t", two_chosen)
    with pytest.raises(ValueError, match="5 MB"):
        ds.save_uploaded(data_dir, "big", b"x" * (ds.MAX_UPLOAD_BYTES + 1))


def test_u39_a_negative_or_decimal_number_is_an_error_naming_the_line():
    columns = ",".join(CSV_COLUMNS)
    row = "Q1,STUDENT,BALANCED,0,0,J1,10,3,2,0,{fare},{chosen}"
    text = lambda fare: f"{columns}\n" + row.format(fare=fare, chosen=1) + "\n" + row.format(fare=1000, chosen=0).replace("J1", "J2") + "\n"
    with pytest.raises(ValueError, match="dòng 2.*không được âm"):
        parse_choices_csv(text("-5"))
    with pytest.raises(ValueError, match="dòng 2.*số nguyên"):
        parse_choices_csv(text("12.5"))


def test_u40_an_upload_cannot_choose_where_it_is_written(data_dir, tmp_path):
    card = ds.save_uploaded(data_dir, "../../escape", csv_text(build_samples(make_candidate_sets(4), 1)).encode())
    assert card["datasetId"].startswith("up-") and "/" not in card["datasetId"] and ".." not in card["datasetId"]
    assert not (tmp_path / "escape").exists()
    assert os.path.isdir(os.path.join(data_dir, "datasets", card["datasetId"]))


def test_u49_names_are_the_same_ignoring_case_and_extra_spaces():
    assert ds.same_name("Thử A", " thử   a ")
    assert not ds.same_name("Thử A", "Thử B")


def test_t111_a_taken_name_is_refused_even_with_other_case_or_spaces(data_dir):
    ds.create_simulated(data_dir, "Thử A", 50, SHARES, 1)
    with pytest.raises(DuplicateNameError):
        ds.create_simulated(data_dir, "  thử   a ", 50, SHARES, 1)
    ds.create_simulated(data_dir, "Thử B", 50, SHARES, 1)


def test_t112_empty_names_get_their_own_name_each(data_dir):
    names = [ds.create_simulated(data_dir, "", 50, SHARES, 1)["name"] for _ in range(2)]
    names += [ds.save_uploaded(data_dir, "", csv_text(build_samples(make_candidate_sets(4), 1)).encode())["name"] for _ in range(2)]
    assert len(set(names)) == 4 and names[1].endswith("(2)") and names[3].endswith("(2)")


def test_u50_the_built_in_dataset_cannot_be_deleted_another_can(data_dir):
    other = ds.create_simulated(data_dir, "x", 50, SHARES, 1)
    with pytest.raises(DatasetProtectedError):
        ds.delete_dataset(data_dir, "builtin")
    assert ds.get_card(data_dir, "builtin")["datasetId"] == "builtin"
    ds.delete_dataset(data_dir, other["datasetId"])
    assert not os.path.exists(os.path.join(data_dir, "datasets", other["datasetId"]))
    with pytest.raises(DatasetNotFoundError):
        ds.delete_dataset(data_dir, other["datasetId"])


def test_t97_the_twenty_first_extra_dataset_is_refused_and_nothing_is_deleted(data_dir):
    for i in range(ds.MAX_EXTRA_DATASETS):
        ds.create_simulated(data_dir, f"d{i}", 20, SHARES, i)
    with pytest.raises(LimitReachedError):
        ds.create_simulated(data_dir, "one more", 20, SHARES, 99)
    assert len(ds.list_datasets(data_dir)) == ds.MAX_EXTRA_DATASETS + 1


def test_the_list_has_the_built_in_dataset_first(data_dir):
    ds.create_simulated(data_dir, "later", 20, SHARES, 1)
    cards = ds.list_datasets(data_dir)
    assert cards[0]["datasetId"] == "builtin" and cards[0]["source"] == "BUILT_IN"
    assert read_choices(os.path.join(data_dir, "datasets", "builtin", "journey_choices.csv"))
