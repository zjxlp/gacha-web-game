"""RAG 模块：知识库切片 / 嵌入 / 向量存储 / 混合检索 / 种子构建"""
from app.rag.config import (
    EMBEDDING_MODEL,
    EMBEDDING_DIM,
    RAG_TOP_K,
    RAG_MIN_SCORE,
    REDIS_PREFIX,
    DOCS_DIR,
    embedding_model,
    get_mysql_conn,
)
from app.rag.chunker import chunk_structured_row, chunk_unstructured_doc
from app.rag.embeddings import embed_text, embed_texts
from app.rag.vector_store import vector_store
from app.rag.retriever import rag_retrieve
from app.rag.seed import build_knowledge_base, purge_knowledge_base, get_knowledge_status

__all__ = [
    "EMBEDDING_MODEL",
    "EMBEDDING_DIM",
    "RAG_TOP_K",
    "RAG_MIN_SCORE",
    "REDIS_PREFIX",
    "DOCS_DIR",
    "embedding_model",
    "get_mysql_conn",
    "chunk_structured_row",
    "chunk_unstructured_doc",
    "embed_text",
    "embed_texts",
    "vector_store",
    "rag_retrieve",
    "build_knowledge_base",
    "purge_knowledge_base",
    "get_knowledge_status",
]
