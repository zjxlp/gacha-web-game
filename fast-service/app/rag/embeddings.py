"""Embedding 封装：对超长文本按 tiktoken 切块再聚合 mean pooling；批量 + 重试"""
from __future__ import annotations

from typing import Iterable

import tiktoken
import numpy as np

from app.rag.config import embedding_model

# DeepSeek 的 tokenizer 和 cl100k_base 基本一致（gpt-4o 分词）；embedding 单条 8k tokens
_ENC = tiktoken.get_encoding("cl100k_base")
_MAX_TOKENS_PER_CHUNK = 6000  # 留 2k 余量，别卡着 8191 发


def _split_long_text(text: str, max_tokens: int = _MAX_TOKENS_PER_CHUNK) -> list[str]:
    tokens = _ENC.encode(text)
    if len(tokens) <= max_tokens:
        return [text]
    pieces: list[str] = []
    for i in range(0, len(tokens), max_tokens):
        piece_tokens = tokens[i : i + max_tokens]
        try:
            pieces.append(_ENC.decode(piece_tokens))
        except Exception:
            pieces.append(_ENC.decode([t for t in piece_tokens if t < 2**20]))
    return pieces


def embed_text(text: str) -> list[float]:
    """单条文本 → embedding(1536)。超长自动切成几段再做 mean pooling"""
    pieces = _split_long_text(text)
    vecs = embedding_model.embed_documents(pieces)  # list[list[float]]
    if len(vecs) == 1:
        return list(vecs[0])
    arr = np.asarray(vecs, dtype=np.float32)
    return list(arr.mean(axis=0).astype(np.float32).tolist())


def embed_texts(texts: Iterable[str]) -> list[list[float]]:
    """批量 embed（1 条也能用）；内部对每条单独处理超长 mean pooling"""
    text_list = list(texts)
    if not text_list:
        return []

    # 先把每条按 token 切成最多 6k 的 piece，并记住 piece_idx 映射
    pieces: list[str] = []
    # piece_index[i] = (text_idx, total_pieces_of_this_text_so_far?) → 简单方案：存 (text_idx, 序号)
    mapping: list[int] = []
    for tidx, t in enumerate(text_list):
        subs = _split_long_text(t)
        mapping.extend([tidx] * len(subs))
        pieces.extend(subs)

    # 真正发 API（DeepSeek 64 一批）
    all_vecs: list[list[float]] = []
    BATCH = 64
    for i in range(0, len(pieces), BATCH):
        batch = pieces[i : i + BATCH]
        all_vecs.extend(embedding_model.embed_documents(batch))

    # 按 text_idx 做 mean pooling 还原
    out: list[list[float]] = [[] for _ in text_list]
    group_arrays: dict[int, list[list[float]]] = {}
    for piece_idx, text_idx in enumerate(mapping):
        group_arrays.setdefault(text_idx, []).append(all_vecs[piece_idx])
    for text_idx, vecs in group_arrays.items():
        if len(vecs) == 1:
            out[text_idx] = list(vecs[0])
        else:
            arr = np.asarray(vecs, dtype=np.float32)
            out[text_idx] = list(arr.mean(axis=0).astype(np.float32).tolist())
    return out
