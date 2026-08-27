"""FastAPI 依赖注入"""
from fastapi import Header
from app.utils.jwt_utils import get_user_id


def current_user_id(authorization: str = Header(None, description="Bearer JWT Token")) -> int:
    """从 Authorization 头解析 userId，FastAPI Depends 用"""
    return get_user_id(authorization)
