"""切片（Chunk）生成器：结构化实体一行一个 chunk，非结构化 md/txt 按 300/50 重叠切"""
from __future__ import annotations

import re
from typing import Any

from langchain_text_splitters import RecursiveCharacterTextSplitter

_RARITY_CN_ITEM = {1: "凡俗(1★)", 2: "异兆(2★)", 3: "邪蕴(3★)", 4: "妄念(4★)", 5: "孽缘(5★)", 6: "无相(6★)"}
_ITEM_TYPE_CN = {1: "承载物(武器/防具)", 3: "消耗品", 4: "材料", 5: "道具"}
_BIND_CN = {0: "非绑定（可交易）", 1: "绑定（不可交易）"}
_OBTAINED_CN = {0: "已绝版（当前无法通过抽卡获得）", 1: "可获得"}


def _clean(v: Any) -> str:
    """把 MySQL 读出来的 None/JSON/数字 统一成可读字符串"""
    if v is None:
        return ""
    if isinstance(v, (dict, list)):
        # JSON 字段（如 extra_data）展开成 k=v; 格式
        if isinstance(v, dict):
            return "；".join(f"{k}={v}" for k, v in v.items() if v not in (None, "", {}))
        return "，".join(str(x) for x in v)
    return str(v).strip()


def chunk_structured_row(category: str, row: dict[str, Any]) -> list[dict[str, Any]]:
    """
    把一行结构化数据渲染成 1 个 chunk（1:1，不切）
    category: item | character | shop
    返回 [{"text": str, "meta": {...}}]
    """
    meta: dict[str, Any] = {"category": category}

    if category == "item":
        # item_def(id,name,description,item_type,rarity,icon_url,max_stack,is_bound,price,extra_data)
        rarity_cn = _RARITY_CN_ITEM.get(int(row.get("rarity") or 0), str(row.get("rarity")))
        type_cn = _ITEM_TYPE_CN.get(int(row.get("item_type") or 0), str(row.get("item_type")))
        bind_cn = _BIND_CN.get(int(row.get("is_bound") or 0), str(row.get("is_bound")))
        price = row.get("price")
        price_cn = "不可出售" if price in (None, 0) else f"出售价格：{price} 金币"
        text = (
            f"【游戏物品】ID={row.get('id')}｜名称：{_clean(row.get('name'))}｜"
            f"稀有度：{rarity_cn}｜类型：{type_cn}｜{bind_cn}｜"
            f"最大堆叠：{row.get('max_stack', '1')}｜{price_cn}\n"
            f"描述：{_clean(row.get('description'))}\n"
        )
        extra = _clean(row.get("extra_data"))
        if extra:
            text += f"属性：{extra}\n"
        meta.update(row_id=row.get("id"), name=_clean(row.get("name")), rarity=int(row.get("rarity") or 0))

    elif category == "character":
        # character_def(character_id,name,rarity(1-5),element,attack,defense,hp,skill_desc,extra_data,obtained)
        star = int(row.get("rarity") or 1)
        obtained = int(row.get("obtained") if row.get("obtained") is not None else 1)
        text = (
            f"【游戏角色】ID={row.get('character_id')}｜角色名：{_clean(row.get('name'))}｜"
            f"星级：{star}★｜元素属性：{_clean(row.get('element') or '通用')}｜"
            f"基础面板：攻击 {row.get('attack', 1)} / 防御 {row.get('defense', 1)} / 生命 {row.get('hp', 1)}\n"
            f"技能描述：{_clean(row.get('skill_desc'))}\n"
            f"获得状态：{_OBTAINED_CN.get(obtained, '未知')}\n"
        )
        extra = _clean(row.get("extra_data"))
        if extra:
            text += f"背景故事/人设：{extra}\n"
        meta.update(row_id=row.get("character_id"), name=_clean(row.get("name")), star=star)

    elif category == "shop":
        # gold_shop_items(id, item_id, seckill_price, quantity, is_bound)
        bind_cn = _BIND_CN.get(int(row.get("is_bound") or 0), str(row.get("is_bound")))
        text = (
            f"【金币商城商品】商品ID={row.get('id')}｜关联物品ID={row.get('item_id')}｜"
            f"秒杀实付价：{row.get('seckill_price')} 金币｜限量 {row.get('quantity')} 件｜{bind_cn}\n"
        )
        meta.update(row_id=row.get("id"), item_id=row.get("item_id"), price=int(row.get("seckill_price") or 0))
    else:
        raise ValueError(f"未知结构化分类：{category}")

    source = f"{category}:{meta.get('row_id')}"
    meta.setdefault("source", source)
    meta.setdefault("structured", True)
    return [{"text": text, "meta": meta}]


# 非结构化文档切分器（中文句子边界优先：\n / 。 / ？ / ！）
_doc_splitter = RecursiveCharacterTextSplitter(
    chunk_size=300,
    chunk_overlap=50,
    separators=["\n## ", "\n### ", "\n", "。", "？", "！", ".", "?", "!", " ", ""],
    keep_separator=True,
    strip_whitespace=True,
)


def chunk_unstructured_doc(source: str, text: str) -> list[dict[str, Any]]:
    """
    非结构化 md/txt：300 字一块 + 50 字重叠，返回 list[{text, meta}]
    source: "01_世界观.md" 这类文件名
    """
    text = text.replace("\r\n", "\n").strip()
    if not text:
        return []

    # 抓一级标题作为 fallback name
    title_match = re.search(r"^#\s*(.+)$", text, re.M)
    title = title_match.group(1).strip() if title_match else source

    chunks: list[dict[str, Any]] = []
    for idx, piece in enumerate(_doc_splitter.split_text(text)):
        if len(piece.strip()) < 20:
            continue  # 太短的块丢（比如只有一个标题）
        chunks.append({
            "text": piece.strip(),
            "meta": {
                "category": "doc",
                "source": source,
                "name": title,
                "chunk_idx": idx,
                "structured": False,
            },
        })
    return chunks
