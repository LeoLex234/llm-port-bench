"""Example of ordering (name, count) inventory rows by name."""


def rows_by_name(items):
    return sorted(items.items(), key=lambda row: row[0])
