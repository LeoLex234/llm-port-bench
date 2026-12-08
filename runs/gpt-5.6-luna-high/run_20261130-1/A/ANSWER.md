# Answer

Fixed `inventory.py` without editing `check.py`.

- Rule 1: additions are accepted when the new total equals capacity, and rejected only when they exceed capacity.
- Rule 2: adding to an existing stack increases its current count.
- Rule 3: removal returns the amount actually removed and deletes a stack whose remaining count is zero.
- Rule 4: `most_common` sorts by count descending, then name ascending.

Checks performed: reviewed `TASK.md`, `check.py`, `inventory.py`, `example_inventory.py`, and `original_inventory_rules.txt`; no Gradle command, compilation, test, or `check.py` execution was performed per instructions.

Not performed/uncertain: runtime verification was intentionally not performed.
