"""SSE 流式聊天服务：RAG 检索注入 + 幻觉拒答兜底"""
from fastapi.responses import StreamingResponse
from langchain_core.messages import HumanMessage, AIMessage, SystemMessage
from langchain_core.prompts import ChatPromptTemplate, MessagesPlaceholder

from app.config import llm
from app.prompts import RAG_SYSTEM_TEMPLATE
from app.rag.retriever import rag_retrieve
from app.utils.memory import save_message, to_langchain_messages
from app.utils.sensitive_words import detect_sensitive


def _build_rag_prompt(user_message: str, rag_docs: list[dict]) -> str:
    if not rag_docs:
        # 空知识库 → 让 System Prompt 里的 "未覆盖则拒答" 机制生效
        refs_block = "（本次知识库检索未命中任何有效资料，请务必按照 RAG_SYSTEM_TEMPLATE 第 2 条规则拒答）"
    else:
        pieces: list[str] = []
        for i, d in enumerate(rag_docs, 1):
            meta = d.get("meta", {}) or {}
            name = meta.get("name") or meta.get("source") or f"chunk-{i}"
            cat = meta.get("category", "")
            src_title = f"{cat}/{name}" if cat else name
            pieces.append(f"[{i}] 来源：{src_title}\n{d.get('text', '').strip()}")
        refs_block = "\n\n".join(pieces)
    return RAG_SYSTEM_TEMPLATE.format(参考资料块=refs_block, user_question=user_message)


def sse_chat(user_id: int, message: str) -> StreamingResponse:
    """
    SSE 流式聊天：
    1. 敏感词预检（命中直接拒绝，不进模型、不存历史）
    2. 调 RAG 混合检索（向量+BM25 RRF）取 TopK
    3. 若检索全低于阈值（rag_docs=[]）且用户问题像"游戏类"，直接输出拒答提示（幻觉兜底）
    4. 构建 prompt：[SystemMessage(RAG 模板+参考资料)] + Redis 历史 + 当前用户输入
    5. llm.stream() 逐字输出
    6. 结束发送 [DONE]
    7. 保存 AI 回复到历史
    """

    # 入口敏感词过滤——命中直接拒绝（此条不写入历史，也不调 LLM）
    has_sensitive, sensitive_words, _ = detect_sensitive(message)
    if has_sensitive:
        tips = f"⚠️ 检测到敏感词（{', '.join(sensitive_words)}），请文明对话。"

        def gen_blocked():
            yield f"data: {tips}\n\n"
            yield "data: [DONE]\n\n"

        return StreamingResponse(
            gen_blocked(),
            media_type="text/event-stream",
            headers={
                "Cache-Control": "no-cache",
                "X-Accel-Buffering": "no",
            },
        )

    # ===== 新增：RAG 检索（每次对话先拉知识库 Top-5）=====
    try:
        rag_docs = rag_retrieve(message)
    except Exception as e:
        # 检索炸了（Redis/Embedding API 挂）不影响基础对话，走降级空
        rag_docs = []
        # 同时在首条 yield 里提示一下"知识库暂时不可用"，防止用户问游戏问题时模型瞎编
        _rag_degraded_tip = (
            "⚠️ 知识库检索暂时出了点小问题，现在的回答可能不包含最新游戏数据，"
            "关键决策请以游戏内实际数值为准哦～\n\n"
        )
    else:
        _rag_degraded_tip = ""

    # 幻觉兜底：如果没检索到资料 + 问句包含"游戏关键词特征"（角色/物品/规则）→
    #           直接吐拒答 + [DONE]，别给模型瞎编机会
    _game_kws = ("抽卡", "保底", "角色", "物品", "装备", "多少钱", "商城", "秒杀",
                 "强化", "附魔", "稀有度", "无相", "孽缘", "妄念", "邪蕴", "玩法",
                 "公会", "背包", "几星", "概率", "技能", "元素", "价格", "金币")
    looks_like_game_question = (
        not rag_docs
        and any(kw in message for kw in _game_kws)
    )
    if looks_like_game_question:
        tips = (
            "暂时没有找到这方面的官方资料哦～\n"
            "你可以换个更具体的问法（比如说完整的物品/角色名，例如「天穹之刃多少钱」「天穹守望者是几星」），\n"
            "也可以直接去游戏内的对应详情页查看实际数值 ✨。"
        )

        def gen_no_ref():
            yield f"data: {tips}\n\n"
            yield "data: [DONE]\n\n"

        # 还是把用户消息存历史（不然下一轮上下文断了）
        save_message(user_id, "user", message)
        save_message(user_id, "ai", tips)
        return StreamingResponse(
            gen_no_ref(),
            media_type="text/event-stream",
            headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
        )

    # ===== 构造 LangChain 消息：System(RAG 模板) + 历史 + 当前 =====
    rag_system_content = _build_rag_prompt(message, rag_docs)
    history = to_langchain_messages(user_id, message)  # 最后一条是 HumanMessage(message)
    # 把原来的 messages 替换成：System prompt + 历史
    messages = [SystemMessage(content=rag_system_content)] + history
    save_message(user_id, "user", message)

    def generate():
        full_reply = ""
        # 只有当检索报错降级时，才先吐一条提示
        if _rag_degraded_tip:
            yield f"data: {_rag_degraded_tip}\n\n"
            full_reply += _rag_degraded_tip
        try:
            for chunk in llm.stream(messages):
                text = chunk.content
                if text:
                    full_reply += text
                    yield f"data: {text}\n\n"
            save_message(user_id, "ai", full_reply)
        except Exception as e:
            err = f"⚠️ AI 回复出错：{e}"
            full_reply += err
            yield f"data: {err}\n\n"
        yield "data: [DONE]\n\n"

    return StreamingResponse(
        generate(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "X-Accel-Buffering": "no",  # Nginx 不缓冲，立即转发
        },
    )
