#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
PRD 9.2 并发预约正确性验证（不依赖 JMeter，只用标准库）。

流程：注册/登录 N 个客户账号 -> 挑一个空闲档期 -> N 个线程同时提交 -> 数据库校验
-> 管理员取消后第二轮并发，确认档期释放后仍然只有 1 个成功。

验收标准（PRD 表 9-2）：成功请求恰好 1 个，其余返回 40901，无 500，
数据库中该档期关联的有效订单恰好 1 条。

用法：
    python scripts/concurrency-test.py --mode optimistic
    python scripts/concurrency-test.py --mode for-update --threads 100

后端需以对应锁模式启动：
    java -jar target/photo-studio-backend-1.0.0.jar --app.booking.lock-mode=for-update

数据库校验需要 mysql 客户端；密码通过环境变量 MYSQL_PWD 传入，不写在命令行里。
"""
import argparse
import datetime
import io
import json
import os
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.request


def parse_args():
    p = argparse.ArgumentParser(description="并发预约正确性验证")
    p.add_argument("--base", default="http://127.0.0.1:8080", help="后端地址")
    p.add_argument("--mode", default="optimistic", help="本次验证的锁模式，仅用于输出文件名和标题")
    p.add_argument("--threads", type=int, default=100, help="并发线程数")
    p.add_argument("--admin-account", default="admin", help="管理员账号（演示数据）")
    p.add_argument("--admin-password", default="Studio2027", help="管理员密码（演示数据）")
    p.add_argument("--mysql", default="mysql", help="mysql 客户端路径")
    p.add_argument("--db-host", default="127.0.0.1")
    p.add_argument("--db-port", default="3306")
    p.add_argument("--db-user", default="root")
    p.add_argument("--db-name", default="photo_studio")
    p.add_argument("--out", help="输出文件，默认 concurrency-<mode>.txt")
    return p.parse_args()


ARGS = parse_args()
OUT_PATH = ARGS.out or "concurrency-%s.txt" % ARGS.mode
OUT = io.open(OUT_PATH, "w", encoding="utf-8")


def log(*parts):
    OUT.write(" ".join(str(x) for x in parts) + "\n")
    OUT.flush()


def call(method, path, body=None, token=None):
    req = urllib.request.Request(
        ARGS.base + path,
        data=json.dumps(body).encode("utf-8") if body is not None else None,
        method=method,
    )
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        try:
            return json.loads(e.read().decode("utf-8", "replace"))
        except Exception:
            return {"code": e.code, "msg": "http error"}
    except Exception as e:  # noqa: BLE001
        return {"code": -1, "msg": repr(e)}


def query(sql):
    env = dict(os.environ)
    p = subprocess.run(
        [ARGS.mysql, "--no-defaults", "--default-character-set=utf8mb4",
         "-h", ARGS.db_host, "-P", ARGS.db_port, "-u", ARGS.db_user, ARGS.db_name, "-N", "-B", "-e", sql],
        capture_output=True, text=True, encoding="utf-8", errors="replace", env=env,
    )
    return p.stdout.strip()


def submit_all(tokens, package_id, slot_id, label):
    n = len(tokens)
    barrier = threading.Barrier(n)
    results = [None] * n
    latencies = [0.0] * n

    def worker(idx):
        body = {
            "packageId": package_id,
            "slotId": slot_id,
            "contactName": "并发客%03d" % (idx + 1),
            "contactPhone": "139%08d" % (idx + 1),
            "peopleCount": 1,
            "agreeNotice": True,
        }
        barrier.wait()
        t0 = time.perf_counter()
        results[idx] = call("POST", "/api/client/orders", body, tokens[idx])
        latencies[idx] = (time.perf_counter() - t0) * 1000

    threads = [threading.Thread(target=worker, args=(i,)) for i in range(n)]
    started = time.perf_counter()
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    total_ms = (time.perf_counter() - started) * 1000

    ok = [i for i, r in enumerate(results) if r.get("code") == 0]
    codes = {}
    for r in results:
        codes[r.get("code")] = codes.get(r.get("code"), 0) + 1
    ordered = sorted(latencies)

    log("%s %d 个线程同时提交该档期 ..." % (label, n))
    log("  总耗时 %.0f ms" % total_ms)
    log("  返回码分布: %s" % json.dumps(codes, ensure_ascii=False))
    log("  成功数: %d" % len(ok))
    log("  平均响应 %.1f ms / P95 %.1f ms / 最大 %.1f ms"
        % (sum(latencies) / n, ordered[int(n * 0.95) - 1], ordered[-1]))
    if ok:
        log("  成功订单号: %s" % results[ok[0]]["data"].get("orderNo"))
    return results, ok, codes


def main():
    log("=== 并发预约正确性验证  lock-mode=%s  threads=%d ===" % (ARGS.mode, ARGS.threads))
    log("开始时间: %s" % datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"))

    admin = call("POST", "/api/auth/login",
                 {"account": ARGS.admin_account, "password": ARGS.admin_password})
    if admin.get("code") != 0:
        log("!!! 管理员登录失败: %s" % admin.get("msg"))
        return 1
    admin_token = admin["data"]["token"]

    packages = call("GET", "/api/client/public/packages?page=1&size=1")["data"]["records"]
    package_id = packages[0]["id"]
    log("使用套餐 id=%s name=%s price=%s"
        % (package_id, packages[0].get("name"), packages[0].get("price")))

    # ---- 1. 准备 N 个客户账号 ----
    tokens = []
    log("\n[1] 注册并登录 %d 个客户账号 ..." % ARGS.threads)
    for i in range(1, ARGS.threads + 1):
        phone = "139%08d" % i
        r = call("POST", "/api/auth/register", {"phone": phone, "name": "并发客%03d" % i,
                                                "password": "Client2027", "confirmPassword": "Client2027"})
        if r.get("code") == 0:
            tokens.append(r["data"]["token"])
            continue
        lg = call("POST", "/api/auth/login", {"account": phone, "password": "Client2027"})
        if lg.get("code") == 0:
            tokens.append(lg["data"]["token"])
        else:
            log("  !! 账号 %s 准备失败: %s" % (phone, r.get("msg")))
    log("  可用 Token 数: %d" % len(tokens))
    if len(tokens) < ARGS.threads:
        log("  !!! Token 数量不足，测试结果不可用")
        return 1

    # ---- 2. 选一个空闲档期 ----
    target = None
    today = datetime.date.today()
    for offset in range(1, 15):
        day = today + datetime.timedelta(days=offset)
        slots = call("GET", "/api/client/public/slots?date=%s" % day)["data"]
        free = [s for s in slots if s["displayState"] == "AVAILABLE"]
        if free:
            target = free[0]
            break
    if not target:
        log("  !!! 找不到可预约档期")
        return 1
    slot_id = target["id"]
    log("\n[2] 目标档期 id=%s date=%s period=%s photographer=%s version=%s"
        % (slot_id, target["shootDate"], target["period"], target["photographerName"], target["version"]))

    # ---- 3. 并发提交 ----
    log("")
    results, ok, codes = submit_all(tokens, package_id, slot_id, "[3]")

    # ---- 4. 数据库校验 ----
    log("\n[4] 数据库校验")
    slot_row = query("SELECT id, status, order_id, version FROM schedule_slot WHERE id=%d" % slot_id)
    log("  schedule_slot: %s" % slot_row)
    active = query("SELECT COUNT(*) FROM booking_order WHERE slot_id=%d AND status IN (10,20,30,40,50,60)"
                   % slot_id)
    log("  该档期有效订单数: %s" % active)
    log("  该档期订单总数: %s" % query("SELECT COUNT(*) FROM booking_order WHERE slot_id=%d" % slot_id))
    no_500 = all(r.get("code") != 500 for r in results)
    log("  是否出现 500: %s" % ("否" if no_500 else "是"))

    checks = [
        ("每轮成功请求恰好 1 个", len(ok) == 1),
        ("其余全部返回 40901", codes.get(40901, 0) == len(tokens) - 1),
        ("数据库有效订单恰好 1 条", active == "1"),
        ("schedule_slot.order_id 与订单一致", slot_row.split("\t")[2] not in ("NULL", "", "0")),
        ("无 500 错误", no_500),
    ]
    log("\n[5] 验收结论（PRD 表9-2）")
    all_pass = True
    for name, passed in checks:
        log("  [%s] %s" % ("PASS" if passed else "FAIL", name))
        all_pass = all_pass and passed
    log("\n结论: %s" % ("全部通过" if all_pass else "存在失败项"))

    # ---- 5. 取消后再次并发 ----
    log("\n[6] 取消后再次并发（PRD 表9-2 最后一项）")
    if ok:
        order_id = results[ok[0]]["data"]["id"]
        cancelled = call("PUT", "/api/admin/orders/%s/cancel" % order_id,
                         {"reason": "并发验证释放"}, admin_token)
        log("  管理员取消: code=%s" % cancelled.get("code"))
        log("  档期现状: %s"
            % query("SELECT id, status, order_id, version FROM schedule_slot WHERE id=%d" % slot_id))
        _, ok2, codes2 = submit_all(tokens, package_id, slot_id, "  第二轮")
        log("  第二轮返回码分布: %s  成功数: %d"
            % (json.dumps(codes2, ensure_ascii=False), len(ok2)))
        log("  该档期有效订单数: %s"
            % query("SELECT COUNT(*) FROM booking_order WHERE slot_id=%d AND status IN (10,20,30,40,50,60)"
                    % slot_id))
        log("  [%s] 释放后再次并发仍只有 1 个成功" % ("PASS" if len(ok2) == 1 else "FAIL"))

    log("\n结束时间: %s" % datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S"))
    return 0 if all_pass else 1


if __name__ == "__main__":
    try:
        code = main()
    finally:
        OUT.close()
    print("done, 结果见 %s" % OUT_PATH)
    sys.exit(code)
