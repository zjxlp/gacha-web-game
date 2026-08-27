"""FastAPI 入口——只放路由注册，业务逻辑在 services/"""
from fastapi import FastAPI, Depends, HTTPException, status
from fastapi.responses import JSONResponse
from langchain_core.prompts import ChatPromptTemplate

from app.config import llm
from app.models import (
    ChatRequest, ChatResponse,
    TranslateRequest, TranslateResponse,
    KeywordsRequest, KeywordsResponse,
    SummaryRequest, SummaryResponse,
    SensitiveRequest, SensitiveResponse,
    AgentRequest, AgentResponse,
)
from app.dependencies import current_user_id
from app.services.chat_service import sse_chat
from app.services.agent_service import run_agent
from app.utils.sensitive_words import detect_sensitive
from app.utils.memory import clear_history as clear_chat_history
from app.tools.translate import translate_text
from app.tools.keywords import extract_keywords
from app.tools.summarize import summarize_text
from app.tools.sensitive import check_sensitive_words
from app.tools import all_tools
from app.prompts import TRANSLATE_TEMPLATE, KEYWORDS_TEMPLATE, SUMMARY_TEMPLATE

# RAG 三个管理函数（build/status/purge）
from app.rag.seed import build_knowledge_base, purge_knowledge_base, get_knowledge_status
from app.rag.retriever import rag_retrieve
from pydantic import BaseModel, Field


app = FastAPI(title="Fast-Service", version="2.1.0")


@app.get("/health")
def health():
    return {"status": "ok", "version": "2.1.0 (with RAG)"}


@app.post("/api/chat", response_model=ChatResponse)
def chat(req: ChatRequest):
    """对话问答（非流式）"""
    resp = llm.invoke(req.message)
    return ChatResponse(reply=resp.content)


# ==================== SSE 流式聊天（前端 AIChatBall 调这个） ====================

@app.post("/api/ai/sse-chat")
def ai_sse_chat(req: ChatRequest, user_id: int = Depends(current_user_id)):
    """
    SSE 流式聊天接口
    - 前端 POST { message: "你好" }
    - 后端流式返回 data: 文本片段\\n\\n ... data: [DONE]\\n\\n
    - 带 JWT 鉴权，维护多轮对话上下文
    - 新版：走 RAG 检索 + 幻觉拒答兜底
    """
    return sse_chat(user_id, req.message)


@app.delete("/api/ai/history")
def clear_user_history(user_id: int = Depends(current_user_id)):
    """清空当前用户的对话历史"""
    clear_chat_history(user_id)
    return {"status": "ok"}


# ==================== 工具接口（手动调用） ====================

_translate_prompt = ChatPromptTemplate.from_template(TRANSLATE_TEMPLATE)
_keywords_prompt = ChatPromptTemplate.from_template(KEYWORDS_TEMPLATE)
_summary_prompt = ChatPromptTemplate.from_template(SUMMARY_TEMPLATE)

_translate_chain = _translate_prompt | llm
_keywords_chain = _keywords_prompt | llm
_summary_chain = _summary_prompt | llm


@app.post("/api/translate", response_model=TranslateResponse)
def translate(req: TranslateRequest):
    """文本翻译"""
    resp = _translate_chain.invoke({"target_lang": req.target_lang, "text": req.text})
    return TranslateResponse(
        original=req.text,
        translated=resp.content.strip(),
        target_lang=req.target_lang,
    )


@app.post("/api/keywords", response_model=KeywordsResponse)
def extract_keywords_api(req: KeywordsRequest):
    """关键词提取"""
    resp = _keywords_chain.invoke({"top_n": req.top_n, "text": req.text})
    import re
    raw = resp.content.strip()
    keywords = [k.strip() for k in re.split(r"[，,、\n]", raw) if k.strip()]
    return KeywordsResponse(keywords=keywords[:req.top_n])


@app.post("/api/summary", response_model=SummaryResponse)
def summarize(req: SummaryRequest):
    """内容摘要"""
    resp = _summary_chain.invoke({"max_words": req.max_words, "text": req.text})
    return SummaryResponse(summary=resp.content.strip())


@app.post("/api/check-sensitive", response_model=SensitiveResponse)
def check_sensitive(req: SensitiveRequest):
    """敏感词检测"""
    has, words, filtered = detect_sensitive(req.text)
    return SensitiveResponse(
        has_sensitive=has,
        words=words,
        filtered=filtered,
    )


# ==================== Agent 接口（自主决策） ====================

@app.post("/api/agent", response_model=AgentResponse)
def agent_endpoint(req: AgentRequest):
    """Agent 智能助手：LLM 自主判断需要调用哪些工具（新版：包含 search_game_kb RAG 工具）"""
    answer, tools_used = run_agent(req.message)
    return AgentResponse(answer=answer, tools_used=tools_used)


# ==================== RAG 知识库管理接口 ====================

class RagBuildRequest(BaseModel):
    categories: list[str] | None = Field(
        default=None,
        description="要重建的分类列表，可选：item/character/shop/doc；留空=全部 4 类。例：{\"categories\": [\"shop\"]}",
    )

class RagRetrieveRequest(BaseModel):
    query: str = Field(..., min_length=1, description="自然语言问句，用于调 RAG 检索（不经过 LLM 生成，直接看 chunk 命中情况）")
    top_k: int = Field(default=5, ge=1, le=20)


@app.post("/api/rag/build", tags=["RAG"])
def rag_build(req: RagBuildRequest | None = None, user_id: int = Depends(current_user_id)):
    """
    构建（或增量重建）RAG 知识库：
      - item:     MySQL extract.item_def（物品表，逐行一个 chunk，rarity/描述/价格都会编进去）
      - character:MySQL extract.character_def（角色表，星级/元素/技能描述）
      - shop:     MySQL extract.gold_shop_items（金币商城秒杀商品表，价格/限量）
      - doc:      ./docs/*.md 和 ./docs/*.txt（抽卡规则、世界观、玩法介绍非结构化文档）

    调用后会先按分类删旧 chunk → 读 MySQL 或 md → 切片 → DeepSeek Embedding → Redis 向量索引。
    建议每日凌晨 1 点定时 curl 一下（或者商城改价/新角色上线后手动调一次）。
    """
    req_data: RagBuildRequest = req or RagBuildRequest()
    try:
        stats = build_knowledge_base(req_data.categories)
        return {"ok": True, "stats": stats}
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"RAG build 失败：{e}",
        )


@app.get("/api/rag/status", tags=["RAG"])
def rag_status(user_id: int = Depends(current_user_id)):
    """查看当前知识库：各分类 chunk 数量、最后 build 时间、docs 目录文件数量"""
    return get_knowledge_status()


@app.delete("/api/rag", tags=["RAG"])
def rag_purge(user_id: int = Depends(current_user_id)):
    """清空全部 RAG 向量索引（危险操作，一般不用）"""
    return purge_knowledge_base()


@app.post("/api/rag/retrieve", tags=["RAG"])
def rag_retrieve_direct(req: RagRetrieveRequest, user_id: int = Depends(current_user_id)):
    """
    直接跑 RAG 混合检索（不进 LLM 生成，用来**调试召回效果**特别好用）：
      - 看某个问句能不能命中目标 chunk（物品 / 角色 / 文档）
      - 看 cos_sim 是否 >= 0.72
    """
    docs = rag_retrieve(req.query, top_k=req.top_k)
    plain = []
    for d in docs:
        meta = d.get("meta", {}) or {}
        plain.append({
            "chunk_id": d.get("chunk_id"),
            "cos_sim": round(float(d.get("cos_score", 0.0)), 4),
            "rrf_score": round(float(d.get("score", 0.0)), 4),
            "bm25_rank": d.get("bm25_rank"),
            "category": meta.get("category"),
            "name": meta.get("name") or meta.get("source"),
            "row_id": meta.get("row_id"),
            "text": d.get("text", "")[:300],
        })
    return {"query": req.query, "hits": plain}
