"""JWT 校验工具——复用 Java 端签发的 Token"""
import jwt as pyjwt
from fastapi import HTTPException, status
from app.config import JWT_SECRET, JWT_ALGORITHM


def verify_token(token: str) -> dict:
    """校验 JWT，返回 payload 字典；失败抛 401"""
    if not JWT_SECRET:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="APP_JWT_SECRET 未配置",
        )
    try:
        payload = pyjwt.decode(token, JWT_SECRET, algorithms=[JWT_ALGORITHM])
        return payload
    except pyjwt.ExpiredSignatureError:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token 已过期",
        )
    except pyjwt.InvalidTokenError:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token 无效",
        )


def extract_token(authorization: str) -> str:
    """从 'Bearer xxx' 提取纯 token"""
    if not authorization:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="缺少 Authorization 头",
        )
    if not authorization.startswith("Bearer "):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Authorization 格式错误",
        )
    return authorization.split(" ", 1)[1]


def get_user_id(authorization: str) -> int:
    """从 Authorization 头解析 userId"""
    token = extract_token(authorization)
    payload = verify_token(token)
    uid = payload.get("userId") or payload.get("user_id") or payload.get("sub")
    if uid is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token 中无用户信息",
        )
    return int(uid)
