#!/usr/bin/env python3
"""Writes the demo transactions of every user to the assets of :core:data.

The seed and the dates are fixed, so running it again gives the same files.
Run it from any folder: python3 scripts/generate_transactions.py
"""

import json
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path

OUTPUT = Path(__file__).resolve().parent.parent / "core/data/src/main/assets/bank/transactions"
COUNT = 500
SEED = 20261221
LAST_DATE = datetime(2026, 12, 20, 23, 59, 59, tzinfo=timezone.utc)
PERIOD = timedelta(days=365)

# Description, type, minimum and maximum amount in cents, and how often it appears.
USERS = {
    "user-1": [
        ("Pago de nómina", "INCOME", 1_800_000, 1_800_000, 5),
        ("Transferencia recibida", "INCOME", 20_000, 500_000, 6),
        ("Reembolso", "INCOME", 5_000, 150_000, 2),
        ("Supermercado", "EXPENSE", 15_000, 280_000, 20),
        ("Restaurante", "EXPENSE", 12_000, 120_000, 16),
        ("Cafetería", "EXPENSE", 4_500, 18_000, 18),
        ("Transporte", "EXPENSE", 3_500, 35_000, 16),
        ("Farmacia", "EXPENSE", 6_000, 90_000, 7),
        ("Cine", "EXPENSE", 8_000, 45_000, 4),
        ("Pago de luz", "EXPENSE", 25_000, 95_000, 3),
        ("Pago de internet", "EXPENSE", 49_900, 49_900, 3),
    ],
    "user-2": [
        ("Pago de cliente", "INCOME", 150_000, 2_500_000, 14),
        ("Venta en línea", "INCOME", 20_000, 450_000, 16),
        ("Transferencia recibida", "INCOME", 30_000, 800_000, 5),
        ("Compra a proveedor", "EXPENSE", 80_000, 1_200_000, 14),
        ("Papelería", "EXPENSE", 5_000, 85_000, 10),
        ("Gasolina", "EXPENSE", 30_000, 120_000, 14),
        ("Paquetería", "EXPENSE", 9_000, 60_000, 12),
        ("Comida", "EXPENSE", 8_000, 70_000, 11),
        ("Renta del local", "EXPENSE", 1_200_000, 1_200_000, 2),
        ("Pago de teléfono", "EXPENSE", 39_900, 39_900, 2),
    ],
}


def pick(rng, low, high):
    """An integer from low to high. It uses only random(), which gives the same values in every Python version."""
    return low + int(rng.random() * (high - low + 1))


def pick_concept(rng, concepts):
    position = pick(rng, 1, sum(concept[4] for concept in concepts))
    for concept in concepts:
        position -= concept[4]
        if position <= 0:
            return concept
    raise AssertionError("The position is always inside the total weight")


def generate(rng, owner_id, concepts, first_id):
    transactions = []
    for index in range(COUNT):
        description, kind, low, high, _ = pick_concept(rng, concepts)
        date = LAST_DATE - timedelta(seconds=pick(rng, 0, int(PERIOD.total_seconds())))
        transactions.append(
            {
                "id": f"tx-{first_id + index:06d}",
                "ownerId": owner_id,
                "description": description,
                "amountCents": pick(rng, low, high),
                "type": kind,
                "date": date.strftime("%Y-%m-%dT%H:%M:%SZ"),
            }
        )
    return transactions


def main():
    rng = random.Random(SEED)
    OUTPUT.mkdir(parents=True, exist_ok=True)
    for position, (owner_id, concepts) in enumerate(USERS.items()):
        transactions = generate(rng, owner_id, concepts, first_id=position * COUNT + 1)
        # One transaction per line keeps the file small and the diffs readable.
        lines = ",\n".join("  " + json.dumps(transaction, ensure_ascii=False) for transaction in transactions)
        (OUTPUT / f"{owner_id}.json").write_text(f"[\n{lines}\n]\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
