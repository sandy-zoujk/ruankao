"""从指定提交逐行核对源程序交存范围。直接运行只输出统计，不写文件。"""

import argparse
from collections import Counter
from dataclasses import dataclass
from hashlib import sha256
from pathlib import Path
import subprocess
import unicodedata

ROOT = Path(__file__).resolve().parents[1]
ROOTS = ("backend/src/main", "frontend/src")
SERVICE = "backend/src/main/java/com/sandy/ruankao/service/"
PAGE = 50
FULL = 60 * PAGE


@dataclass(frozen=True)
class Line:
    path: str
    number: int
    text: str

    def location(self):
        return f"{self.path}:{self.number}"


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT)


def snapshot(ref):
    commit = git("rev-parse", "--verify", "--end-of-options", ref + "^{commit}").decode().strip()
    tree = git("ls-tree", "-rz", commit, "--", *ROOTS)
    entries = {}
    for entry in tree.split(b"\0"):
        if not entry:
            continue
        meta, name = entry.split(b"\t", 1)
        mode, kind, oid = meta.split()
        path = name.decode()
        if kind != b"blob" or not mode.startswith(b"100"):
            raise ValueError(f"需核实非普通文件：{path}")
        if Path(path).suffix not in {".java", ".js", ".vue", ".css", ".xml", ".yml", ".sql"}:
            raise ValueError(f"需核实新文件类型：{path}")
        entries[path] = oid
    if not entries:
        raise ValueError("指定提交中没有生产源码")
    paths = sorted(entries)
    # 按对象长度读取，避免路径、空行或文件末尾换行影响下一文件的边界。
    blobs = subprocess.check_output(
        ["git", "cat-file", "--batch"], cwd=ROOT,
        input=b"".join(entries[path] + b"\n" for path in paths))
    offset = 0
    lines = []
    for path in paths:
        end = blobs.index(b"\n", offset)
        oid, kind, length = blobs[offset:end].split()
        if oid != entries[path] or kind != b"blob":
            raise ValueError(f"提交对象不匹配：{path}")
        start = end + 1
        offset = start + int(length) + 1
        content = blobs[start:offset-1].decode("utf-8")
        lines.extend(Line(path, i, text) for i, text in enumerate(content.splitlines(), 1)
                     if text.strip())
    return commit, lines


def segments(lines, mode, end_file=None):
    """索引区间左闭右开。只裁切连续区间，不按文件评分或拼接片段。"""
    total = len(lines)
    if not total:
        raise ValueError("没有可排版的源码行")
    if total <= FULL:
        return [(0, total)]
    if mode == "ordinary":
        return [(0, 30 * PAGE), (total - 30 * PAGE, total)]
    if mode != "exception":
        raise ValueError("未知交存方式")
    # 以服务目录末尾为默认锚点，向前取连续 50 页，保持全量路径顺序。
    for end in range(total, 0, -1):
        path = lines[end - 1].path
        matches = path == end_file if end_file else path.startswith(SERVICE)
        if matches:
            break
    else:
        raise ValueError("未找到指定的结束文件或服务目录")
    start = end - 50 * PAGE
    if start < 10 * PAGE:
        raise ValueError("连续区间不足或与前 10 页重复，请改用其他结束文件")
    return [(0, 10 * PAGE), (start, end)]


def paginate(lines, ranges):
    pages = []
    for start, end in ranges:
        for i in range(start, end, PAGE):
            pages.append(lines[i:min(i + PAGE, end)])
    return pages


def block(line):
    path = Path(line.path)
    if line.path.startswith("frontend/"):
        return "前端/" + path.parent.name
    return "后端/" + path.parent.name


def columns(text):
    return sum(2 if unicodedata.east_asian_width(c) in ("W", "F") else 1
               for c in text.expandtabs(4))


def describe(lines, mode, end_file=None, details=False):
    ranges = segments(lines, mode, end_file)
    pages = paginate(lines, ranges)
    chosen = [line for page in pages for line in page]
    signature = sha256()
    for line in chosen:
        signature.update(f"{line.location()}\0{line.text}\n".encode())
    print(f"\n{mode}  计划页数 {len(pages)}  非空原行 {len(chosen)}  文件 {len(set(x.path for x in chosen))}")
    print("选取指纹", signature.hexdigest())
    for start, end in ranges:
        print(f"  {end-start} 行  {lines[start].location()} → {lines[end-1].location()}")
    print("分布", dict(Counter(map(block, chosen))))
    included = Counter(x.path for x in chosen)
    totals = Counter(x.path for x in lines)
    services = [p for p in totals if p.startswith(SERVICE)]
    print("服务文件完整覆盖", sum(included[p] == totals[p] for p in services), "/", len(services))
    print("每页原行数", dict(Counter(map(len, pages))),
          "疑似纯注释行", sum(x.text.lstrip().startswith(("//", "/*", "*", "<!--", "-- ")) for x in chosen),
          "超过108显示列", sum(columns(x.text) > 108 for x in chosen))
    widths = [sum((columns(x.text) + 99) // 100 for x in page) for page in pages]
    print("按100显示列估算，单页最多", max(widths), "个视觉行；需另查实际排版。")
    if any(x.path.endswith((".yml", ".sql")) for x in chosen):
        print("提醒：选段含配置或 SQL，需另行核对敏感信息。")
    if details:
        for i, page in enumerate(pages, 1):
            print(f"  第{i}页 {page[0].location()} → {page[-1].location()}")
        for path, count in included.items():
            print(f"  {count}/{totals[path]} {path}")
    return pages


def parse_args(allow_generate=False):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ref", default="main", help="提交、分支或标签，默认 main")
    parser.add_argument("--mode", choices=["compare", "ordinary", "exception"], default="compare")
    parser.add_argument("--end-file", help="例外交存连续 50 页的末文件，使用仓库相对路径")
    parser.add_argument("--details", action="store_true", help="列出每页边界和文件覆盖，不输出源码")
    options = parser.add_mutually_exclusive_group()
    options.add_argument("--dry-run", action="store_true", help="只模拟（默认）")
    if allow_generate:
        options.add_argument("--generate", action="store_true", help="显式运行原有全套文档生成流程")
    args = parser.parse_args()
    if getattr(args, "generate", False) and args.mode == "compare":
        parser.error("生成时须指定 --mode ordinary 或 --mode exception")
    if args.mode == "ordinary" and args.end_file:
        parser.error("--end-file 仅适用于例外交存")
    return args


def simulate(args):
    commit, lines = snapshot(args.ref)
    print(f"提交 {commit}  文件 {len(set(x.path for x in lines))}  非空原行 {len(lines)}")
    print("范围：backend/src/main、frontend/src，按仓库相对路径排序，保留注释，空行和折行不计。")
    modes = ["ordinary", "exception"] if args.mode == "compare" else [args.mode]
    for mode in modes:
        pages = describe(lines, mode, args.end_file, args.details)
    return pages if len(modes) == 1 else None


if __name__ == "__main__":
    simulate(parse_args())
