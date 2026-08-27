"""对话历史管理——Redis List 存储（生产可用，多实例共享）"""
import json
from langchain_core.messages import HumanMessage, AIMessage
from app.config import redis_client

# 最多保留多少条消息（user+ai 算 2 条，约 10 轮对话；防止上下文过长 / Token 溢出）
MAX_HISTORY = 20
HISTORY_KEY_PREFIX = "chat:history:"
HISTORY_TTL_SECONDS = 7 * 24 * 3600  # 7 天自动过期


def _key(user_id: int) -> str:
    return f"{HISTORY_KEY_PREFIX}{user_id}"


def get_history(user_id: int) -> list[dict]:
    """获取用户的对话历史，按时间顺序返回 list[dict]"""
    key = _key(user_id)
    raw_list = redis_client.lrange(key, 0, -1)
    if not raw_list:
        return []
    history = []
    for raw in raw_list:
        try:
            history.append(json.loads(raw))
        except (json.JSONDecodeError, TypeError):
            continue
    return history


def save_message(user_id: int, role: str, content: str):
    """保存一条消息到历史，超出上限自动丢弃旧消息；刷新 TTL"""
    key = _key(user_id)
    payload = json.dumps({"role": role, "content": content}, ensure_ascii=False)
    # 先追加
    redis_client.rpush(key, payload)
    # 再截断（保留最近 MAX_HISTORY 条）
    current_len = redis_client.llen(key)
    if current_len > MAX_HISTORY:
        redis_client.ltrim(key, current_len - MAX_HISTORY, -1)
    # 每次写入刷新 TTL
    redis_client.expire(key, HISTORY_TTL_SECONDS)


def clear_history(user_id: int):
    """清空用户对话历史"""
    redis_client.delete(_key(user_id))


def to_langchain_messages(user_id: int, current_message: str):
    """把历史 + 当前消息转成 LangChain 消息列表"""
    messages = []
    for h in get_history(user_id):
        if h.get("role") == "user":
            messages.append(HumanMessage(content=h.get("content", "")))
        else:
            messages.append(AIMessage(content=h.get("content", "")))
    messages.append(HumanMessage(content=current_message))
    return messages
