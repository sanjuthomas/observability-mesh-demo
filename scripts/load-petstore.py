#!/usr/bin/env python3
"""Generate mixed Petstore HTTP traffic for SLO demos."""

from __future__ import annotations

import argparse
import json
import random
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import dataclass, field


STATUSES = ["AVAILABLE", "PENDING", "SOLD"]
CATEGORIES = [
    (1, "Dogs"),
    (2, "Cats"),
    (3, "Birds"),
    (4, "Fish"),
]
TAGS = ["friendly", "trained", "calm", "playful", "quiet"]


@dataclass
class Stats:
    ok: dict[str, int] = field(default_factory=lambda: {"POST": 0, "PUT": 0, "GET": 0, "DELETE": 0})
    err: dict[str, int] = field(default_factory=lambda: {"POST": 0, "PUT": 0, "GET": 0, "DELETE": 0})
    lock: threading.Lock = field(default_factory=threading.Lock)
    pet_ids: list[int] = field(default_factory=list)

    def record(self, method: str, success: bool, pet_id: int | None = None) -> None:
        with self.lock:
            (self.ok if success else self.err)[method] += 1
            if success and pet_id is not None and method == "POST":
                self.pet_ids.append(pet_id)
            if success and method == "DELETE" and pet_id in self.pet_ids:
                try:
                    self.pet_ids.remove(pet_id)
                except ValueError:
                    pass

    def random_pet_id(self) -> int | None:
        with self.lock:
            return random.choice(self.pet_ids) if self.pet_ids else None


def request_json(method: str, url: str, body: dict | None = None, timeout: float = 10.0) -> tuple[int, dict | None]:
    data = None
    headers = {"Accept": "application/json"}
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            raw = resp.read()
            payload = json.loads(raw.decode()) if raw else None
            return resp.status, payload
    except urllib.error.HTTPError as ex:
        return ex.code, None
    except Exception:
        return 0, None


def pet_body(pet_id: int | None = None) -> dict:
    cat_id, cat_name = random.choice(CATEGORIES)
    name = f"Pet-{random.randint(1, 1_000_000)}"
    return {
        "id": pet_id,
        "category": {"id": cat_id, "name": cat_name},
        "name": name,
        "photoUrls": [f"https://example.com/{name.lower()}.jpg"],
        "tags": [{"id": i + 1, "name": t} for i, t in enumerate(random.sample(TAGS, k=2))],
        "status": random.choice(STATUSES),
    }


def do_create(base: str, stats: Stats) -> None:
    status, payload = request_json("POST", f"{base}/api/v3/pet", pet_body())
    pet_id = payload.get("id") if isinstance(payload, dict) else None
    stats.record("POST", 200 <= status < 300 and pet_id is not None, pet_id)


def do_update(base: str, stats: Stats) -> None:
    pet_id = stats.random_pet_id()
    if pet_id is None:
        do_create(base, stats)
        return
    status, _ = request_json("PUT", f"{base}/api/v3/pet", pet_body(pet_id))
    stats.record("PUT", 200 <= status < 300, pet_id)


def do_get(base: str, stats: Stats) -> None:
    choice = random.random()
    if choice < 0.45:
        pet_id = stats.random_pet_id()
        if pet_id is None:
            status = request_json("GET", f"{base}/api/v3/pet/findByStatus?status=AVAILABLE")[0]
        else:
            status = request_json("GET", f"{base}/api/v3/pet/{pet_id}")[0]
    elif choice < 0.75:
        status_q = random.choice(STATUSES)
        status = request_json("GET", f"{base}/api/v3/pet/findByStatus?status={status_q}")[0]
    elif choice < 0.9:
        tag = random.choice(TAGS)
        status = request_json("GET", f"{base}/api/v3/pet/findByTags?tags={urllib.parse.quote(tag)}")[0]
    else:
        status = request_json("GET", f"{base}/api/v3/store/inventory")[0]
    stats.record("GET", 200 <= status < 300 or status == 404)


def do_delete(base: str, stats: Stats) -> None:
    pet_id = stats.random_pet_id()
    if pet_id is None:
        do_create(base, stats)
        return
    status, _ = request_json("DELETE", f"{base}/api/v3/pet/{pet_id}")
    # 204 success; 404 still a completed HTTP exchange for traffic
    stats.record("DELETE", status in (204, 404), pet_id if status == 204 else None)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://localhost:9099")
    parser.add_argument("--per-method", type=int, default=2500, help="Requests per method (POST/PUT/GET/DELETE)")
    parser.add_argument("--workers", type=int, default=32)
    args = parser.parse_args()

    stats = Stats()
    ops: list[tuple[str, callable]] = (
        [("POST", do_create)] * args.per_method
        + [("PUT", do_update)] * args.per_method
        + [("GET", do_get)] * args.per_method
        + [("DELETE", do_delete)] * args.per_method
    )
    random.shuffle(ops)

    # Warm pool with creates so updates/deletes have IDs
    warm = min(200, args.per_method)
    print(f"Warming with {warm} creates…")
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        list(pool.map(lambda _: do_create(args.base_url, stats), range(warm)))

    total = len(ops)
    print(f"Sending {total} requests ({args.per_method}/method) with {args.workers} workers…")
    started = time.time()
    done = 0
    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = [pool.submit(fn, args.base_url, stats) for _, fn in ops]
        for fut in as_completed(futures):
            fut.result()
            done += 1
            if done % 1000 == 0 or done == total:
                elapsed = time.time() - started
                print(f"  {done}/{total} ({done / elapsed:.0f} req/s)")

    elapsed = time.time() - started
    print("\nResults")
    print(f"  elapsed: {elapsed:.1f}s  rate: {total / elapsed:.0f} req/s")
    for method in ("POST", "PUT", "GET", "DELETE"):
        print(f"  {method:6} ok={stats.ok[method]:5}  err={stats.err[method]:5}")
    print(f"  pets remaining in tracker: {len(stats.pet_ids)}")


if __name__ == "__main__":
    main()
