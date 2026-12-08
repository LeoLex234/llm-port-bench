# Answer

Updated `inventory.py` to match the required inventory behavior:

- Addition is accepted when the resulting total equals capacity, and rejected only when it exceeds capacity (original rule 1).
- Adding to an existing stack increments its current count (original rule 2).
- Removal returns the smaller of the requested count and the on-hand count (original rule 3), and removes the key when the remainder is zero (original rule 4).
- `most_common` sorts by count descending, then name ascending (original rule 5).

I did not run `python check.py`, Gradle, a build, or tests, as instructed. The expected `ALL PASS` result is therefore unverified.
