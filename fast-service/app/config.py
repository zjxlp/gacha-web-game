"""全局配置：LLM 初始化 + 环境变量 + Redis 连接"""
import os
from dotenv import load_dotenv
from langchain_openai import ChatOpenAI
import redis as redis_lib

load_dotenv()

# DeepSeek LLM
llm = ChatOpenAI(
    model="deepseek-chat",
    api_key=os.getenv("DEEPSEEK_API_KEY"),
    base_url="https://api.deepseek.com/v1",
    temperature=0.7,
    streaming=True,
)

# JWT 密钥（和 Java 端共用）
# 注意：算法必须与 auth-service (Java JwtService) 签发时保持一致。
# auth-service 用 Keys.hmacShaKeyFor(secretKey.getBytes(UTF_8))，当密钥字节数>=64时
# JJWT 自动选择 HS512（可从登录返回 JWT 的 header {"alg":"HS512"} 验证：前缀 eyJhbGciOiJIUzUxMiJ9）
# 这里硬钉 HS512，否则 PyJWT decode 算法白名单 HS256 与 header 不匹配 → InvalidTokenError ("Token 无效" 401)
JWT_SECRET = os.getenv("APP_JWT_SECRET", "")
JWT_ALGORITHM = "HS512"

# Redis（对话历史持久化 + 其他缓存用途）
REDIS_HOST = os.getenv("REDIS_HOST", "redis")
REDIS_PORT = int(os.getenv("REDIS_PORT", "6379"))
REDIS_PASSWORD = os.getenv("REDIS_PASSWORD", "")


def get_redis_client():
    """获取 Redis 客户端；连接失败抛出运行时异常"""
    try:
        client = redis_lib.Redis(
            host=REDIS_HOST,
            port=REDIS_PORT,
            password=REDIS_PASSWORD or None,
            decode_responses=True,
            socket_connect_timeout=5,
            socket_timeout=5,
        )
        client.ping()
        return client
    except redis_lib.exceptions.AuthenticationError as e:
        raise RuntimeError(f"Redis 认证失败（检查 REDIS_PASSWORD）: {e}") from e
    except Exception as e:
        raise RuntimeError(f"Redis 连接失败 {REDIS_HOST}:{REDIS_PORT}: {e}") from e


# 全局共享的 Redis 实例（调用方在模块 import 时完成初始化）
redis_client = get_redis_client()

