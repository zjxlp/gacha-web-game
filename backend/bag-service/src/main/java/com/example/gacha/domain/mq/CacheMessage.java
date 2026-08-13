package com.example.gacha.domain.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data // 自动生成getter和setter方法
@NoArgsConstructor // 自动生成无参构造方法
@AllArgsConstructor // 自动生成全参构造方法
public class CacheMessage implements Serializable {
    /**
     * 序列化版本号
     */
    private static final long serialVersionUID = 1L;
    //缓存键
    private String key;
    //缓存值
    private Object value;
    //过期时间（秒），0表示不过期
    private int expireSeconds;
    //操作类型，SET表示设置，GET表示获取，DELETE表示删除
    private String operation;

    public CacheMessage(String key, Object value, int expireSeconds) {
        this.key = key;
        this.value = value;
        this.expireSeconds = expireSeconds;
        this.operation = "SET";
    }

    public static CacheMessage delete(String key) {
        CacheMessage message = new CacheMessage();
        message.setKey(key);
        message.setOperation("DELETE");
        return message;
    }
}
