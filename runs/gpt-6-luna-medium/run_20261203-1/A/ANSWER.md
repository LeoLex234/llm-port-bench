# Inventory fix

Updated `inventory.py` to match the original inventory contract and `check.py`:

- `add` now accepts a total exactly equal to capacity and adds to an existing stack instead of replacing it (rules 1 and 2).
- `remove` removes at most the amount on hand and deletes the stack when its remaining count reaches zero (rules 3 and 4).
- `most_common` sorts by count descending, then name ascending (rule 5).

## Checks

- Read `check.py`, `original_inventory_rules.txt`, and `example_inventory.py` to derive the required behavior.
- Did not run `python check.py` or any other command, as instructed by the task. Therefore `ALL PASS` has not been runtime-verified.

## Files changed

- `inventory.py` — corrected the capacity boundary, stack accumulation, zero-count cleanup, and ranking order.
- `ANSWER.md` — recorded the changes and verification status.

## Remaining uncertainty

- The task says commands cannot be run, so the checker result remains unconfirmed.
