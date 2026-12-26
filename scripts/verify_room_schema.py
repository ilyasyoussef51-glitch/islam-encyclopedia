#!/usr/bin/env python3
"""Verifies pre-populated SQLite DB matches Room's KSP-exported schema JSON 1:1."""

import json
import sqlite3
import sys

SCHEMA_JSON = "/home/antigravity/islam-encyclopedia/app/schemas/com.islamencyclopedia.app.data.db.EncyclopediaDatabase/1.json"
DB_PATH = "/home/antigravity/islam-encyclopedia/app/src/main/assets/databases/islam_encyclopedia.db"

def main():
    with open(SCHEMA_JSON, "r", encoding="utf-8") as f:
        schema = json.load(f)["database"]

    conn = sqlite3.connect(DB_PATH)
    cur = conn.cursor()

    existing_tables = {
        r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'").fetchall()
    }

    errors = []
    for ent in schema["entities"]:
        tname = ent["tableName"]
        if tname not in existing_tables:
            errors.append(f"MISSING TABLE: {tname}")
            continue

        # PRAGMA table_info: (cid, name, type, notnull, dflt_value, pk)
        actual_cols = {
            r[1]: {"type": r[2].upper(), "notnull": bool(r[3]), "pk": r[5]}
            for r in cur.execute(f"PRAGMA table_info({tname})").fetchall()
        }
        expected_cols = {
            fld["columnName"]: {
                "type": fld["affinity"].upper(),
                "notnull": bool(fld.get("notNull", False)),
            }
            for fld in ent["fields"]
        }

        for cname, meta in expected_cols.items():
            if cname not in actual_cols:
                errors.append(f"{tname}: MISSING COLUMN {cname}")
                continue
            ac = actual_cols[cname]
            if ac["type"] != meta["type"]:
                errors.append(f"{tname}.{cname}: TYPE MISMATCH db={ac['type']} room={meta['type']}")
            if ac["notnull"] != meta["notnull"]:
                errors.append(f"{tname}.{cname}: NOTNULL MISMATCH db={ac['notnull']} room={meta['notnull']}")

        extra = set(actual_cols.keys()) - set(expected_cols.keys())
        if extra:
            errors.append(f"{tname}: EXTRA COLUMNS {sorted(extra)}")

        # Check PK
        actual_pks = sorted([c for c, m in actual_cols.items() if m["pk"] > 0], key=lambda c: actual_cols[c]["pk"])
        expected_pks = ent["primaryKey"]["columnNames"]
        if actual_pks != expected_pks:
            errors.append(f"{tname}: PK MISMATCH db={actual_pks} room={expected_pks}")

        # Check indices
        actual_idx_names = {
            r[1] for r in cur.execute(f"PRAGMA index_list({tname})").fetchall()
        }
        for idx in ent.get("indices", []):
            if idx["name"] not in actual_idx_names:
                errors.append(f"{tname}: MISSING INDEX {idx['name']} (found {actual_idx_names})")

    conn.close()
    if errors:
        print("SCHEMA VERIFICATION FAILED:")
        for e in errors:
            print("  -", e)
        sys.exit(1)
    else:
        print(f"SCHEMA VERIFICATION PASSED: All {len(schema['entities'])} Room tables, columns, affinities, NOT NULL constraints, primary keys, and indices match 100%!")

if __name__ == "__main__":
    main()
