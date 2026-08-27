"""RAG 知识库检索工具：供 Agent 先搜资料再作答，避免直接编造游戏数值"""
from langchain_core.tools import tool

from app.rag.retriever import rag_retrieve
from app.rag.config import RAG_TOP_K


@tool
def search_game_kb(query: str, top_k: int = RAG_TOP_K) -> str:
    """
    搜索本游戏的内部知识库（物品、角色、商城商品、世界观、抽卡规则、玩法介绍）。
    当用户的问题与游戏内容有关时（例如：
    「无相级是几星？」「抽卡多少抽保底？」「天穹之刃有什么属性？」
    「XX 角色技能是什么？」「今天秒杀商品多少钱？」「怎么强化？」），
    **请务必先调用此工具获取真实资料再回答，绝不可以直接编造数值或规则**。

    参数：
      query  - 要检索的自然语言问句（就是用户原话，别再改写）
      top_k  - 最多返回多少条相关资料（默认 5）
    返回：
      格式化的多行文本「来源：XXX｜内容：...」，直接塞给大模型作为回答依据
    """
    docs = rag_retrieve(query, top_k=top_k)
    if not docs:
        return (
            "知识库暂未检索到相关资料。你必须诚实告诉用户："
            "「暂时没有找到这方面的官方资料哦，你可以换个问法（或者告诉我更完整的物品/角色名），"
            "也可以去游戏内直接查看详情页。」"
        )

    lines: list[str] = [f"## 知识库检索结果（共 {len(docs)} 条）："]
    for i, d in enumerate(docs, 1):
        meta = d.get("meta", {}) or {}
        src = (
            meta.get("name")
            or meta.get("source")
            or f"chunk-{d.get('chunk_id')}"
        )
        lines.append(
            f"[{i}] 来源：{src}｜cos_sim={d.get('cos_score', 0):.3f}｜\n{d.get('text', '').strip()}"
        )
    lines.append(
        "\n请严格依据上面检索到的资料回答用户问题；如果资料为空、或者问题超出上面内容，"
        "就说「未找到相关资料，建议去游戏内查看」，不要编造角色名、数值、规则。"
    )
    return "\n\n".join(lines)
