#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
PRD 9.2 并发预约测试的数据准备脚本。

用途：注册（或复用）N 个客户账号并登录，把 JWT 写进 tokens.csv，
供 scripts/jmeter/booking-concurrency.jmx 的 CSV Data Set 读取。

用法：
    python prepare-tokens.py --base http://127.0.0.1:8080 --count 100
    python prepare-tokens.py --base http://127.0.0.1:8080 --count 100 --out tokens.csv

生成后：
    jmeter -n -t booking-concurrency.jmx -l result.jtl \
          -Jbase=http://127.0.0.1:8080 -JslotId=1219 -JpackageId=1 -Jtokens=tokens.csv
"""
import argparse
import csv
import json
import sys
import urllib.error
import urllib.request


def call(base, method, path, body=None, token=None):
    req = urllib.request.Request(
        base + path,
        data=json.dumps(body).encode("utf-8") if body is not None else None,
        method=method,
    )
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return json.loads(e.read().decode("utf-8", "replace"))
    except Exception as e:  # noqa: BLE001
        return {"code": -1, "msg": repr(e)}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--base", default="http://127.0.0.1:8080")
    ap.add_argument("--count", type=int, default=100)
    ap.add_argument("--prefix", default="139", help="手机号前三位，其余补 0")
    ap.add_argument("--password", default="Client2027")
    ap.add_argument("--out", default="tokens.csv")
    args = ap.parse_args()

    rows = []
    for i in range(1, args.count + 1):
        phone = "%s%08d" % (args.prefix, i)
        name = "并发客%03d" % i
        r = call(args.base, "POST", "/api/auth/register",
                 {"phone": phone, "name": name,
                  "password": args.password, "confirmPassword": args.password})
        token = (r.get("data") or {}).get("token")
        if not token:
            r = call(args.base, "POST", "/api/auth/login",
                     {"account": phone, "password": args.password})
            token = (r.get("data") or {}).get("token")
        if not token:
            print("账号 %s 准备失败：%s" % (phone, r.get("msg")), file=sys.stderr)
            continue
        rows.append({"phone": phone, "name": name, "token": token})

    with open(args.out, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=["phone", "name", "token"])
        w.writeheader()
        w.writerows(rows)

    print("已写入 %s，共 %d 个 Token" % (args.out, len(rows)))
    if len(rows) < args.count:
        print("警告：Token 数量少于预期，并发测试结果不可用。", file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
