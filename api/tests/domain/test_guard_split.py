"""70/15/15 split by card (UNI-97 SPECS Q46, Q47; TEST.md U15 as changed by Q46)."""

from domain import guard_split


def _labels(normal: int, fraud: int) -> list[int]:
    return [0] * normal + [1] * fraud


def test_three_parts_cover_every_card_once_and_never_overlap():
    labels = _labels(6800, 200)
    train, validation, test = guard_split.stratified_three_way_split(labels, 15, 15, 42)
    assert set(train).isdisjoint(validation) and set(train).isdisjoint(test) and set(validation).isdisjoint(test)
    assert sorted(train + validation + test) == list(range(len(labels)))


def test_each_label_keeps_its_share_in_validation_and_test():
    labels = _labels(6800, 200)
    train, validation, test = guard_split.stratified_three_way_split(labels, 15, 15, 42)
    # Integer round-half-up of 15% (api/domain/guard_split.py): 200 fraud -> 30 and 30; 6,800 normal -> 1,020 and 1,020.
    assert sum(labels[i] for i in validation) == 30
    assert sum(labels[i] for i in test) == 30
    assert sum(labels[i] for i in train) == 140
    assert len(validation) == 1050 and len(test) == 1050 and len(train) == 4900


def test_same_seed_gives_the_same_split():
    labels = _labels(500, 20)
    assert guard_split.stratified_three_way_split(labels, 15, 15, 7) == guard_split.stratified_three_way_split(labels, 15, 15, 7)


def test_folds_are_disjoint_cover_all_and_spread_the_rare_label():
    labels = _labels(95, 25)
    folds = guard_split.stratified_folds(labels, 5, 42)
    flat = [i for fold in folds for i in fold]
    assert sorted(flat) == list(range(120))
    assert all(sum(labels[i] for i in fold) == 5 for fold in folds)


def test_u15b_three_way_split_of_10000_cards_with_200_fraud():
    """UNI-97 TEST.md U15b (SPECS Q57, Q78): 10,000 cards with 200 fraud split 70/15/15 by label; no card is in two parts."""
    labels = [1] * 200 + [0] * 9800
    train, validation, test = guard_split.stratified_three_way_split(labels, 15, 15, 42)

    assert (len(train), len(validation), len(test)) == (7000, 1500, 1500)
    assert (sum(labels[i] for i in train), sum(labels[i] for i in validation), sum(labels[i] for i in test)) == (140, 30, 30)
    assert len(set(train) | set(validation) | set(test)) == 10000
