"""RAG 全局配置 & 客户端初始化（Embedding / MySQL / Redis）"""
import os
import json
import time
import socket
import urllib.request
import urllib.error
from dotenv import load_dotenv

import mysql.connector
from mysql.connector import pooling

# 这里必须再调一次 load_dotenv：FastAPI 主进程 config.py 已调过，但单独跑 seed 时会需要
load_dotenv()

# ===== Embedding（与 chat 解耦：聊天用 DeepSeek，向量化用独立提供商 DashScope）=====
# 背景：2026-08 多方验证 DeepSeek 官方未开放 /embeddings 端点（调用一律 404）。
#       Jina 在国内云服务器 Net Unreachable（海外不通）。
#       DashScope OpenAI 兼容模式 + LangChain OpenAIEmbeddings 有参数坑：
#         LangChain 会偷偷塞 encoding_format/dimensions，DashScope 把 `input` 转成内部
#         `contents` 时类型不对 → 报 `InvalidParameter contents is neither str nor list`。
#       → 最终方案：直接写 DashScope 原生 HTTP wrapper（标准库 urllib，零新依赖），
#         100% 控制请求体，绕开所有兼容坑，服务器实测 HTTP 200 dim=1024。
EMBEDDING_MODEL = os.getenv("EMBEDDING_MODEL", "text-embedding-v4")
EMBEDDING_DIM = int(os.getenv("EMBEDDING_DIM", "1024"))
EMBEDDING_API_KEY = os.getenv("EMBEDDING_API_KEY", "")
# 注：切换到原生 HTTP 后，EMBEDDING_BASE_URL 仅作保留字段（不再实际使用），
# 默认固定打 https://dashscope.aliyuncs.com/api/v1/services/embeddings/text-embedding/text-embedding
_ = os.getenv("EMBEDDING_BASE_URL", "")

# ===== RAG 检索参数 =====
RAG_TOP_K = int(os.getenv("RAG_TOP_K", "5"))
RAG_MIN_SCORE = float(os.getenv("RAG_MIN_SCORE", "0.72"))
REDIS_PREFIX = os.getenv("RAG_REDIS_PREFIX", "rag:chunks")

# ===== MySQL（和 bag-service 对齐：host=mysql / db=extract / user=root / password 来自 MYSQL_PASSWORD）=====
MYSQL_HOST = os.getenv("RAG_MYSQL_HOST", "mysql")
MYSQL_PORT = int(os.getenv("RAG_MYSQL_PORT", "3306"))
MYSQL_USER = os.getenv("RAG_MYSQL_USER", "root")
MYSQL_PASSWORD = os.getenv("MYSQL_PASSWORD", "")
MYSQL_DB = os.getenv("RAG_MYSQL_DB", "extract")

# ===== 非结构化文档目录（compose 会挂 ./docs 到这个容器路径）=====
DOCS_DIR = os.getenv("RAG_DOCS_DIR", os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(__file__))), "..", "docs"))

# ==================== 客户端初始化 ====================

class DashScopeNativeEmbeddings:
    """
    阿里云 DashScope 文本向量化原生 HTTP 封装（不用 OpenAI 兼容接口，避开 LangChain 参数坑）。
    遵循 LangChain Embeddings 鸭子类型接口：embed_documents(texts) / embed_query(text)。
    零额外依赖：只用 Python 标准库 urllib.request + json。
    参考：DashScope 官方 Text Embedding v4 文档，原生 endpoint 非 compatible-mode。
    """

    _ENDPOINT = (
        "https://dashscope.aliyuncs.com"
        "/api/v1/services/embeddings/text-embedding/text-embedding"
    )
    # DashScope text-embedding-v4 原生 API 单批上限 = 10 条（兼容模式是 25，不要搞混！）
    # 官方文档：批量 input.texts 长度不得 > 10，超出报 batch size is invalid, it should not be larger than 10
    _BATCH_SIZE = 10
    _REQUEST_TIMEOUT_SEC = 30
    _MAX_RETRIES = 3
    _RETRY_BACKOFF_SEC = 1.5

    def __init__(self, api_key: str, model: str, dimension: int):
        if not api_key:
            raise RuntimeError(
                "EMBEDDING_API_KEY 未配置：DashScopeNativeEmbeddings 不能初始化。请检查 .env"
            )
        self.api_key = api_key
        self.model = model
        self.dimension = dimension
        socket.setdefaulttimeout(self._REQUEST_TIMEOUT_SEC)

    # ------------------------ 私有：单次 HTTP 请求 ------------------------
    def _post(self, texts: list[str]) -> list[list[float]]:
        body = {
            "model": self.model,
            "input": {"texts": texts},
            "parameters": {
                "dimension": self.dimension,
                "output_type": "dense",
            },
        }
        data_bytes = json.dumps(body, ensure_ascii=False).encode("utf-8")
        req = urllib.request.Request(
            self._ENDPOINT,
            data=data_bytes,
            headers={
                "Content-Type": "application/json; charset=utf-8",
                "Authorization": f"Bearer {self.api_key}",
                "X-DashScope-Async": "disable",
            },
            method="POST",
        )
        last_err: Exception | None = None
        for attempt in range(1, self._MAX_RETRIES + 1):
            try:
                with urllib.request.urlopen(req, timeout=self._REQUEST_TIMEOUT_SEC) as r:
                    resp_bytes = r.read()
            except urllib.error.HTTPError as e:
                body_snippet = e.read().decode("utf-8", errors="replace")[:400]
                last_err = RuntimeError(
                    f"Error code: {e.code} - {body_snippet}"
                )
            except (urllib.error.URLError, TimeoutError, socket.timeout, OSError) as e:
                last_err = e
            else:
                try:
                    j = json.loads(resp_bytes.decode("utf-8"))
                except Exception as e:
                    raise RuntimeError(f"DashScope 返回非 JSON：{resp_bytes[:300]}") from e
                embeddings = j.get("output", {}).get("embeddings", [])
                if not embeddings:
                    raise RuntimeError(f"DashScope 返回为空：{json.dumps(j, ensure_ascii=False)[:400]}")
                # DashScope 返回按 index 升序排列（和 texts 顺序一致），直接取 vector 就行
                result: list[list[float]] = [[] for _ in range(len(embeddings))]
                for item in embeddings:
                    idx = int(item.get("text_index", 0))
                    vec = item.get("embedding", [])
                    if len(vec) != self.dimension:
                        raise RuntimeError(
                            f"维度不匹配：期望 {self.dimension}，实际 {len(vec)}。"
                            f" 请检查 .env EMBEDDING_DIM 是否和模型输出一致。"
                        )
                    # 边界防护：当 DashScope 返回条目多于/少于发送时避免越界
                    if 0 <= idx < len(result):
                        result[idx] = [float(x) for x in vec]
                # 兜底：如果有任何 result[i] 为空，替换成零向量（极少发生，但避免下游崩）
                for i in range(len(result)):
                    if not result[i]:
                        result[i] = [0.0] * self.dimension
                return result
            # 重试间隔：指数退避
            time.sleep(self._RETRY_BACKOFF_SEC * attempt)
        # 所有重试耗尽
        raise RuntimeError(
            f"DashScope Embedding 失败：{self._MAX_RETRIES} 次重试耗尽。"
            f" 最后一次错误：{last_err!r}"
        )

    # ------------------------ 公有：LangChain 兼容接口 ------------------------
    def embed_documents(self, texts: list[str]) -> list[list[float]]:
        """
        输入：list[str]（长文本 chunk 列表）
        输出：list[list[float]]（每个文本对应一个 embedding）
        功能：
          1. 清洗：去空串、强制 str、strip 空白；完全空的文本直接返回零向量占位
          2. 分批：每批 _BATCH_SIZE 条，避免 DashScope 单批 25 上限
          3. 顺序返回，与输入 texts 一一对应
        """
        total = len(texts)
        if total == 0:
            return []
        # 清洗 + 记录哪些是无效文本（直接填零向量，不发请求）
        cleaned: list[tuple[int, str]] = []
        result: list[list[float]] = [[0.0] * self.dimension for _ in range(total)]
        for i, raw in enumerate(texts):
            if raw is None:
                continue
            s = str(raw).strip()
            if not s:
                continue
            cleaned.append((i, s))
        if not cleaned:
            return result
        # 分批提交
        for start in range(0, len(cleaned), self._BATCH_SIZE):
            batch = cleaned[start : start + self._BATCH_SIZE]
            batch_original_indices = [orig_i for orig_i, _ in batch]
            batch_texts = [t for _, t in batch]
            batch_vectors = self._post(batch_texts)
            for j, orig_i in enumerate(batch_original_indices):
                if j < len(batch_vectors):
                    result[orig_i] = batch_vectors[j]
        return result

    def embed_query(self, text: str) -> list[float]:
        """输入：单个问题 query；输出：1 个 embedding 向量"""
        if text is None:
            return [0.0] * self.dimension
        vecs = self.embed_documents([str(text).strip() or "占位文本"])
        return vecs[0]


def _build_embedding_model():
    """
    构造 DashScope 原生 HTTP Embedding 客户端。
    不用 LangChain OpenAIEmbeddings（兼容模式参数坑），零新 pip 依赖。
    """
    return DashScopeNativeEmbeddings(
        api_key=EMBEDDING_API_KEY,
        model=EMBEDDING_MODEL,
        dimension=EMBEDDING_DIM,
    )


embedding_model = _build_embedding_model()


_mysql_pool: pooling.MySQLConnectionPool | None = None


def get_mysql_conn():
    """从连接池拿一个 MySQL 连接；不存在则建池（连接失败直接抛，让上层感知 MySQL 还没 ready）"""
    global _mysql_pool
    if _mysql_pool is None:
        if not MYSQL_PASSWORD:
            raise RuntimeError("MYSQL_PASSWORD 未配置：RAG seed 不能连 MySQL。请检查 .env / docker-compose env_file")
        _mysql_pool = pooling.MySQLConnectionPool(
            pool_name="rag-mysql-pool",
            pool_size=3,
            host=MYSQL_HOST,
            port=MYSQL_PORT,
            user=MYSQL_USER,
            password=MYSQL_PASSWORD,
            database=MYSQL_DB,
            charset="utf8mb4",
            autocommit=True,
        )
    return _mysql_pool.get_connection()
