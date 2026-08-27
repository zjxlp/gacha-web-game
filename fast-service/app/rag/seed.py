"""
RAG 知识库构建：
  - 结构化：MySQL extract 库 -> item_def / character_def / gold_shop_items 逐行 chunk 化 + embed + 入库
  - 非结构化：RAG_DOCS_DIR 下的 *.md / *.txt 文件 -> 300/50 切分 + embed + 入库

对外暴露三个函数（main.py 路由直接调）：
  - build_knowledge_base(category=None)  build 默认全部分类；category='item' 可只重建单类（热更新）
  - purge_knowledge_base()              全清
  - get_knowledge_status()              看各分类 chunk 数 + 最后 build 时间
"""
from __future__ import annotations

import glob
import os
import time
from typing import Any

from app.rag.chunker import chunk_structured_row, chunk_unstructured_doc
from app.rag.config import DOCS_DIR, get_mysql_conn
from app.rag.embeddings import embed_texts
from app.rag.vector_store import vector_store


# ===== 结构化表 -> chunk 化 =====
_STRUCTURED_TABLES: dict[str, tuple[str, str]] = {
    # category: (table_name, SELECT *)
    "item": ("item_def", "SELECT * FROM item_def"),
    "character": ("character_def", "SELECT * FROM character_def"),
    "shop": ("gold_shop_items", "SELECT * FROM gold_shop_items"),
}


def _mysql_rows(category: str) -> list[dict[str, Any]]:
    if category not in _STRUCTURED_TABLES:
        return []
    _, sql = _STRUCTURED_TABLES[category]
    try:
        conn = get_mysql_conn()
    except Exception as e:
        raise RuntimeError(f"MySQL 连接失败（item/character/shop 在 extract 库里）：{e}") from e
    try:
        cur = conn.cursor(dictionary=True)
        cur.execute(sql)
        return list(cur.fetchall())
    finally:
        conn.close()


def _build_structured(category: str) -> tuple[int, int]:
    """先删旧 chunk，再从 MySQL 重刷。返回 (读取行数, 写入 chunk 数)"""
    rows = _mysql_rows(category)
    # 先清：按 category 删
    vector_store.delete_chunks_by_category([category])
    if not rows:
        return 0, 0

    # 把所有 row -> chunk，收集 text 列表一起 batch embed（比逐条快 N 倍）
    all_texts: list[str] = []
    all_metas: list[dict[str, Any]] = []
    for r in rows:
        for piece in chunk_structured_row(category, r):
            all_texts.append(piece["text"])
            all_metas.append(piece["meta"])

    if not all_texts:
        return len(rows), 0

    vectors = embed_texts(all_texts)  # DeepSeek 批量，64 条一次
    for text, meta, vec in zip(all_texts, all_metas, vectors):
        vector_store.upsert_chunk(text, meta, vec)
    return len(rows), len(all_texts)


# ===== 非结构化文档（docs/*.md / docs/*.txt）=====
def _iter_docs() -> list[str]:
    if not DOCS_DIR or not os.path.isdir(DOCS_DIR):
        return []
    files: list[str] = []
    for ext in ("*.md", "*.txt"):
        files.extend(glob.glob(os.path.join(DOCS_DIR, "**", ext), recursive=True))
    return sorted(files)


def _build_docs() -> tuple[int, int]:
    """清 category=doc 再重刷所有 md/txt"""
    vector_store.delete_chunks_by_category(["doc"])
    files = _iter_docs()
    if not files:
        return 0, 0

    all_texts: list[str] = []
    all_metas: list[dict[str, Any]] = []
    for fp in files:
        try:
            with open(fp, "r", encoding="utf-8") as f:
                content = f.read()
        except UnicodeDecodeError:
            with open(fp, "r", encoding="gbk", errors="ignore") as f:
                content = f.read()
        source = os.path.basename(fp)
        for piece in chunk_unstructured_doc(source, content):
            all_texts.append(piece["text"])
            all_metas.append(piece["meta"])

    if not all_texts:
        return len(files), 0

    vectors = embed_texts(all_texts)
    for text, meta, vec in zip(all_texts, all_metas, vectors):
        vector_store.upsert_chunk(text, meta, vec)
    return len(files), len(all_texts)


# ===== 对外 API =====
DEFAULT_CATEGORIES = ("item", "character", "shop", "doc")


def build_knowledge_base(categories: list[str] | None = None) -> dict[str, Any]:
    """
    重建知识库。categories=None 时重建 4 类；传列表可局部重建（比如商城商品价格改了只重 build shop）
    """
    start = time.time()
    if not categories:
        categories = list(DEFAULT_CATEGORIES)

    stats: dict[str, Any] = {"categories": list(categories)}
    totals = {"rows_or_files": 0, "chunks": 0}
    for cat in categories:
        t0 = time.time()
        if cat == "doc":
            n_src, n_chunk = _build_docs()
        else:
            n_src, n_chunk = _build_structured(cat)
        dt = round(time.time() - t0, 3)
        stats[cat] = {"sources": n_src, "chunks": n_chunk, "seconds": dt}
        totals["rows_or_files"] += n_src
        totals["chunks"] += n_chunk

    stats["totals"] = totals
    stats["seconds"] = round(time.time() - start, 3)
    vector_store.set_build_meta(stats)
    return stats


def purge_knowledge_base() -> dict[str, Any]:
    deleted = vector_store.delete_all_chunks()
    return {"deleted_chunks": deleted}


def get_knowledge_status() -> dict[str, Any]:
    return {
        "counts_by_category": vector_store.count_by_category(),
        "last_build": vector_store.get_build_meta(),
        "docs_dir": {
            "path": DOCS_DIR,
            "exists": bool(DOCS_DIR and os.path.isdir(DOCS_DIR)),
            "files": len(_iter_docs()),
        },
    }
