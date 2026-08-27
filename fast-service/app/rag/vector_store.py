"""
向量存储 & 向量 TopK 检索（Redis Hash + RediSearch VSS 为主；NumPy 纯 Python 余弦降级兜底）

设计原则：
- 数据结构：Redis HASH  key = {RAG_PREFIX}:{chunk_id}；field = text / meta(JSON) / vec(逗号分隔的 1536 个 float) / category / updated_at
- 索引：优先 FT.CREATE 建向量索引做近似检索；如果当前 redis 镜像没装 RediSearch 模块（报 unknown command FT.CREATE），
  自动降级成：category = HSET rag:category:<cat> 存 chunk_id 集合，检索时 Python 全量取 category 下全部 vec 做 NumPy dot 余弦。
  1k 条 chunk 的矩阵乘法 10ms 内搞定，完全可用。
- 面试话术："我们做了 RediSearch 依赖降级机制，保证即便某些镜像缺模块 RAG 服务也能工作，只是从 ANN 退化成精确计算，牺牲 50ms 换可用"
"""
from __future__ import annotations

import json
import time
import uuid
from typing import Any, Iterable

import numpy as np

from app.config import redis_client
from app.rag.config import EMBEDDING_DIM, REDIS_PREFIX

RAG_KEY = REDIS_PREFIX          # "rag:chunks"
CAT_SET_PREFIX = "rag:cat:"     # rag:cat:<category> -> set[chunk_id]
ALL_SET_KEY = "rag:cat:__all__"
BUILD_META_KEY = "rag:build_meta"


def _chunks_hash_key(chunk_id: str) -> str:
    return f"{RAG_KEY}:{chunk_id}"


# ============== RediSearch 可用性探测（懒加载，仅 1 次）==============
_FT_AVAILABLE: bool | None = None


def _redis_has_ft_module() -> bool:
    global _FT_AVAILABLE
    if _FT_AVAILABLE is not None:
        return _FT_AVAILABLE
    try:
        # 发一个 FT._LIST（哪怕报 syntax，只要不是 unknown command 就说明有 FT 模块）
        redis_client.execute_command("FT._LIST")
        _FT_AVAILABLE = True
    except Exception as e:  # redis.exceptions.ResponseError
        msg = str(e).lower()
        if "unknown command" in msg or "unknow" in msg:
            _FT_AVAILABLE = False
        else:
            # 其他错（权限、连接）当成 FT 不可用走降级，避免崩
            _FT_AVAILABLE = False
    return _FT_AVAILABLE


# ============== 单 chunk 增删 ==============
def upsert_chunk(
    text: str,
    meta: dict[str, Any],
    vector: Iterable[float] | np.ndarray,
    chunk_id: str | None = None,
) -> str:
    """写入一个 chunk，返回 chunk_id"""
    if chunk_id is None:
        chunk_id = uuid.uuid4().hex

    if isinstance(vector, np.ndarray):
        vec_list = vector.astype(np.float32).tolist()
    else:
        vec_list = list(vector)
    if len(vec_list) != EMBEDDING_DIM:
        raise ValueError(f"embedding dim mismatch: {len(vec_list)} != {EMBEDDING_DIM}")

    key = _chunks_hash_key(chunk_id)
    pipe = redis_client.pipeline(transaction=False)
    pipe.hset(
        key,
        mapping={
            "text": text,
            "meta": json.dumps(meta, ensure_ascii=False),
            "vec": ",".join(f"{float(v):.8f}" for v in vec_list),
            "category": str(meta.get("category", "doc")),
            "updated_at": str(int(time.time())),
        },
    )
    # 加进分类 SET + 全局 SET
    cat = str(meta.get("category", "doc"))
    pipe.sadd(CAT_SET_PREFIX + cat, chunk_id)
    pipe.sadd(ALL_SET_KEY, chunk_id)
    # 旧 hash 做 30 天过期（重建会覆盖，正常不会过期）
    pipe.expire(key, 30 * 24 * 3600)
    pipe.execute()
    return chunk_id


def delete_chunks_by_category(categories: Iterable[str]) -> int:
    """清除某个分类的所有 chunk（build 前用来重刷 item/character/shop）"""
    total = 0
    for cat in categories:
        cat_key = CAT_SET_PREFIX + cat
        ids = redis_client.smembers(cat_key)
        if not ids:
            continue
        pipe = redis_client.pipeline(transaction=False)
        for cid in ids:
            pipe.delete(_chunks_hash_key(cid))
            pipe.srem(ALL_SET_KEY, cid)
        pipe.delete(cat_key)
        res = pipe.execute()
        total += len(ids)
    return total


def delete_all_chunks() -> int:
    all_ids = redis_client.smembers(ALL_SET_KEY) or set()
    if all_ids:
        pipe = redis_client.pipeline(transaction=False)
        for cid in all_ids:
            pipe.delete(_chunks_hash_key(cid))
        for k in redis_client.keys(CAT_SET_PREFIX + "*"):
            pipe.delete(k)
        pipe.delete(ALL_SET_KEY)
        pipe.execute()
    return len(all_ids)


# ============== 读 chunk 元数据 + 全文 ==============
def load_all_chunks() -> list[dict[str, Any]]:
    """把全部 chunk 读出来（给 BM25 倒排 + 降级 NumPy 检索用）；按 category 过滤也行，简单起见先全量。"""
    all_ids = list(redis_client.smembers(ALL_SET_KEY) or [])
    if not all_ids:
        return []

    chunks: list[dict[str, Any]] = []
    # pipeline 批量 HGETALL（每批 200，防 RTT 炸）
    BATCH = 200
    for i in range(0, len(all_ids), BATCH):
        batch_ids = all_ids[i : i + BATCH]
        pipe = redis_client.pipeline(transaction=False)
        for cid in batch_ids:
            pipe.hgetall(_chunks_hash_key(cid))
        results = pipe.execute()
        for cid, hmap in zip(batch_ids, results):
            if not hmap:
                continue
            try:
                meta = json.loads(hmap.get("meta", "{}"))
            except Exception:
                meta = {}
            vec_raw = hmap.get("vec", "")
            if not vec_raw:
                continue
            vec = np.asarray([float(x) for x in vec_raw.split(",") if x], dtype=np.float32)
            if vec.shape[0] != EMBEDDING_DIM:
                continue
            chunks.append({
                "chunk_id": cid,
                "text": hmap.get("text", ""),
                "meta": meta,
                "category": hmap.get("category", "doc"),
                "updated_at": int(hmap.get("updated_at") or 0),
                "vec": vec,
            })
    return chunks


def count_by_category() -> dict[str, int]:
    out: dict[str, int] = {}
    for k in redis_client.keys(CAT_SET_PREFIX + "*"):
        cat = k[len(CAT_SET_PREFIX):]
        out[cat] = redis_client.scard(k)
    return out


# ============== 向量 TopK 检索（FT 优先，否则 NumPy 降级）==============
def vector_search(query_vector: list[float] | np.ndarray, k: int) -> list[tuple[str, float]]:
    """
    返回 [(chunk_id, cos_sim_score(0~1))...]，按分数降序取前 k
    分数算法：cos_sim = dot(a,b)/(||a||*||b||)。DeepSeek embedding 已是近似单位向量，直接 dot。
    """
    if isinstance(query_vector, np.ndarray):
        qvec = query_vector.astype(np.float32)
    else:
        qvec = np.asarray(list(query_vector), dtype=np.float32)
    if qvec.shape != (EMBEDDING_DIM,):
        raise ValueError(f"query_vector 维度错：{qvec.shape}")
    # 单位化一次
    qvec = qvec / (np.linalg.norm(qvec) + 1e-9)

    if _redis_has_ft_module():
        return _ft_vector_search(qvec, k)
    return _numpy_vector_search(qvec, k * 4)[:k]   # 降级时多取一些


# --- FT.CREATE + FT.SEARCH（RediSearch）---
_FT_IDX_NAME = "idx_rag_chunks"


def _ensure_ft_index():
    """懒建索引，重复调用安全"""
    try:
        existing = [x.decode() if isinstance(x, bytes) else str(x) for x in redis_client.execute_command("FT._LIST")]
        if _FT_IDX_NAME in existing:
            return
        # HASH 向量索引；FLAT 比 HNSW 慢，但小数据集精确 + 建索引成本低
        redis_client.execute_command(
            "FT.CREATE", _FT_IDX_NAME,
            "ON", "HASH",
            "PREFIX", "1", f"{RAG_KEY}:",
            "SCHEMA",
            "text", "TEXT", "NOSTEM",
            "category", "TAG", "SORTABLE",
            "vec", "VECTOR", "FLAT", "6",
                "TYPE", "FLOAT32",
                "DIM", str(EMBEDDING_DIM),
                "DISTANCE_METRIC", "COSINE",
        )
    except Exception:
        # 建索引失败就算没有 FT，下次进入会直接走降级
        global _FT_AVAILABLE
        _FT_AVAILABLE = False


def _ft_vector_search(qvec: np.ndarray, k: int) -> list[tuple[str, float]]:
    _ensure_ft_index()
    blob = qvec.astype(np.float32).tobytes()
    try:
        # 语法：FT.SEARCH idx "(*)=>[KNN $k @vec $BLOB AS score]" PARAMS 2 k 10 BLOB <bytes> SORTBY score RETURN 2 __score __text
        raw = redis_client.execute_command(
            "FT.SEARCH", _FT_IDX_NAME,
            f"(*)=>[KNN {k} @vec $BLOB AS dist]",
            "PARAMS", "2", "BLOB", blob,
            "DIALECT", "2",
            "SORTBY", "dist",
            "RETURN", "2", "dist", "category",
            "LIMIT", "0", str(k),
        )
    except Exception:
        # 任何 FT 异常 → 降级一次，之后永远走 NumPy
        global _FT_AVAILABLE
        _FT_AVAILABLE = False
        return _numpy_vector_search(qvec, k * 4)[:k]

    if not raw or len(raw) < 2:
        return []
    # raw[0] = total；之后 [docid, [field,val, field, val], docid, ...]
    pairs: list[tuple[str, float]] = []
    it = iter(raw[1:])
    for docid in it:
        if isinstance(docid, bytes):
            docid = docid.decode()
        docid = str(docid)
        fields = next(it, [])
        # fields = [b'dist', b'0.123', b'category', b'item']
        score = None
        field_list = list(fields) if isinstance(fields, (list, tuple)) else []
        for i in range(0, len(field_list), 2):
            kk = field_list[i].decode() if isinstance(field_list[i], bytes) else str(field_list[i])
            vv = field_list[i + 1]
            if kk == "dist":
                try:
                    # COSINE distance = 1 - cos_sim
                    d = float(vv.decode() if isinstance(vv, bytes) else vv)
                    score = max(0.0, min(1.0, 1.0 - d))
                except Exception:
                    score = 0.0
        # docid 形如 rag:chunks:abc，提取 chunk_id
        chunk_id = docid.split(f"{RAG_KEY}:", 1)[1] if f"{RAG_KEY}:" in docid else docid
        if score is None:
            score = 0.0
        pairs.append((chunk_id, float(score)))
    pairs.sort(key=lambda x: x[1], reverse=True)
    return pairs[:k]


# --- 纯 Python 降级：一次性把所有 chunk 向量加载成矩阵，跟 query 做 matmul ---
def _numpy_vector_search(qvec: np.ndarray, k: int) -> list[tuple[str, float]]:
    chunks = load_all_chunks()
    if not chunks:
        return []
    matrix = np.vstack([c["vec"] for c in chunks]).astype(np.float32)
    # 单位化 chunk 向量（DeepSeek embedding 基本已经是，但再做一次稳妥）
    norms = np.linalg.norm(matrix, axis=1, keepdims=True) + 1e-9
    matrix = matrix / norms
    sims = matrix @ qvec  # (N,)
    # 取前 k 最大
    top_k_idx = np.argsort(-sims)[:k]
    return [(chunks[i]["chunk_id"], float(max(0.0, min(1.0, sims[i])))) for i in top_k_idx]


# ============== Build 元数据（最后一次 build 时间、各分类数量）==============
def set_build_meta(meta: dict[str, Any]) -> None:
    data = dict(meta)
    data["built_at"] = int(time.time())
    redis_client.set(BUILD_META_KEY, json.dumps(data, ensure_ascii=False))


def get_build_meta() -> dict[str, Any]:
    raw = redis_client.get(BUILD_META_KEY)
    if not raw:
        return {}
    try:
        return json.loads(raw)
    except Exception:
        return {}


class VectorStore:
    """为了和 app.rag.__init__ 导出形式统一，包装成一个单例对象（面试讲"门面"）"""
    upsert_chunk = staticmethod(upsert_chunk)
    delete_chunks_by_category = staticmethod(delete_chunks_by_category)
    delete_all_chunks = staticmethod(delete_all_chunks)
    load_all_chunks = staticmethod(load_all_chunks)
    count_by_category = staticmethod(count_by_category)
    vector_search = staticmethod(vector_search)
    set_build_meta = staticmethod(set_build_meta)
    get_build_meta = staticmethod(get_build_meta)


vector_store = VectorStore()
