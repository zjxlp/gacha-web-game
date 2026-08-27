"""
混合检索 Retriever：向量 Top20 + BM25 Top20 → RRF(k=60) 融合 → 阈值过滤 → TopK

输入：用户问句 str
输出：list[dict] len<=RAG_TOP_K，每项：
{
  "chunk_id": str,
  "score": float,        # RRF 融合后的归一化分数 (0~1)
  "cos_score": float,    # 原始向量余弦相似度（用于阈值过滤）
  "bm25_rank": int | None,
  "text": str,
  "meta": dict,
}
"""
from __future__ import annotations

from typing import Any

from rank_bm25 import BM25Okapi

from app.rag.config import RAG_MIN_SCORE, RAG_TOP_K
from app.rag.embeddings import embed_text
from app.rag.vector_store import vector_store

_RRF_K = 60    # Cohere 论文推荐经验值
_HYBRID_TOP = max(20, RAG_TOP_K * 4)


def _bm25_index(all_chunks: list[dict[str, Any]]):
    """
    基于「全部 chunk 文本」构建 BM25。为了让 BM25 在中文上别崩，做中文"字 4-gram" tokenize：
    比 jieba 分词简单、无外部词典依赖，也能对角色名/物品名这种实体词抓得很准。
    """
    def tokenizer(s: str) -> list[str]:
        s = (s or "").lower()
        toks: list[str] = []
        # 1) 中文 4-gram
        for i in range(0, len(s) - 3):
            toks.append(s[i:i + 4])
        # 2) 英文/数字 token（按空白+标点）；补一点英文关键词兜底
        import re
        for piece in re.findall(r"[A-Za-z0-9_\u4e00-\u9fa5]+", s):
            if len(piece) >= 2:
                toks.append(piece)
        return toks

    corpus = [tokenizer(c["text"]) for c in all_chunks]
    return BM25Okapi(corpus), tokenizer


def _rrf_merge(
    vector_ranking: list[tuple[str, float]],   # [(id, cos_sim)] 已降序
    bm25_ranking: list[tuple[str, float]],       # [(id, bm25_score)] 已降序
    k: int = _RRF_K,
) -> list[tuple[str, float]]:
    score: dict[str, float] = {}
    for rank, (cid, _) in enumerate(vector_ranking):
        score[cid] = score.get(cid, 0.0) + 1.0 / (k + rank + 1)
    for rank, (cid, _) in enumerate(bm25_ranking):
        score[cid] = score.get(cid, 0.0) + 1.0 / (k + rank + 1)
    items = sorted(score.items(), key=lambda x: x[1], reverse=True)
    return items


def rag_retrieve(query: str, top_k: int = RAG_TOP_K, min_score: float = RAG_MIN_SCORE) -> list[dict[str, Any]]:
    """对外唯一入口：混合检索 + 过滤 + 打平成带 text/meta 的列表"""
    if not query or not query.strip():
        return []

    # 1) 向量 Top20
    qvec = embed_text(query)
    vector_hits = vector_store.vector_search(qvec, _HYBRID_TOP)  # [(id, cos)]

    # 2) BM25 Top20（懒：全量 chunk 读出来做一次；几千条 20ms）
    all_chunks = vector_store.load_all_chunks()
    if not all_chunks:
        return []
    id_to_chunk = {c["chunk_id"]: c for c in all_chunks}

    bm25, tok = _bm25_index(all_chunks)
    scores = bm25.get_scores(tok(query))
    order = sorted(range(len(all_chunks)), key=lambda i: -scores[i])[:_HYBRID_TOP]
    bm25_hits: list[tuple[str, float]] = [(all_chunks[i]["chunk_id"], float(scores[i])) for i in order]

    # 3) RRF 融合
    merged = _rrf_merge(vector_hits, bm25_hits)  # [(id, rrf_score)]

    # 4) 用原始向量 cos 做阈值过滤（BM25 分没上限，不好做统一阈值）
    vec_cos = {cid: cos for cid, cos in vector_hits}
    bm25_rank = {cid: i + 1 for i, (cid, _) in enumerate(bm25_hits)}

    results: list[dict[str, Any]] = []
    for cid, rrf_s in merged:
        cos = vec_cos.get(cid, 0.0)
        if cos < min_score:
            continue
        c = id_to_chunk.get(cid)
        if c is None:
            continue
        results.append({
            "chunk_id": cid,
            "score": float(rrf_s),
            "cos_score": float(cos),
            "bm25_rank": bm25_rank.get(cid),
            "text": c["text"],
            "meta": c["meta"],
        })
        if len(results) >= top_k:
            break
    return results
