// src/utils/websocket.js

class WebSocketService {
    constructor() {
        this.ws = null
        this.reconnectAttempts = 0
        this.maxReconnectAttempts = 10
        this.reconnectInterval = 3000 // 3秒
        this.heartbeatInterval = 30000 // 30秒
        this.heartbeatTimer = null
        this.reconnectTimer = null
        this.messageHandlers = new Map()
        this.statusHandlers = new Set()
        this.typingHandlers = new Set()
        this.userId = null
        this.token = null
        this.isConnecting = false
    }

    // 初始化连接
    connect(userId, token) {
        if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
            console.log('WebSocket 已连接或正在连接中')
            return
        }

        this.userId = userId
        this.token = token
        this.isConnecting = true
        this.maxReconnectAttempts = 10  // 重置（封禁踢出后会置0）

        // 构建 WebSocket URL - 自动适配当前域名和协议（ws/wss）
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
        const host = window.location.host
        const wsUrl = `${protocol}//${host}/ws/chat?userId=${userId}&token=${token}`
        
        try {
            this.ws = new WebSocket(wsUrl)
            this.initEventHandlers()
        } catch (error) {
            console.error('WebSocket 连接失败:', error)
            this.handleReconnect()
        }
    }

    // 初始化事件处理器
    initEventHandlers() {
        this.ws.onopen = () => {
            console.log('WebSocket 连接成功')
            this.reconnectAttempts = 0
            this.isConnecting = false
            this.startHeartbeat()
            this.notifyStatusChange('connected')
        }

        this.ws.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data)
                this.handleMessage(data)
            } catch (error) {
                console.error('解析消息失败:', error)
            }
        }

        this.ws.onclose = (event) => {
            console.log('WebSocket 连接关闭:', event.code, event.reason)
            this.stopHeartbeat()
            this.notifyStatusChange('disconnected')
            
            // 非正常关闭时尝试重连
            if (event.code !== 1000) {
                this.handleReconnect()
            }
        }

        this.ws.onerror = (error) => {
            console.error('WebSocket 错误:', error)
            this.notifyStatusChange('error')
        }
    }

    // 处理接收到的消息
    handleMessage(data) {
        const { type, content, senderId, receiverId, timestamp, messageId } = data

        switch (type) {
            case 'message':
                // 新消息 - 传递所有字段，避免丢失 contentType / senderName / avatar / extraData 等
                this.notifyMessageHandlers('newMessage', {
                    ...data,
                    createTime: timestamp || data.createTime,
                    status: 'sent'
                })
                break

            case 'typing':
                // 输入状态
                this.notifyTypingHandlers(senderId, content.isTyping)
                break

            case 'read':
                // 消息已读
                this.notifyMessageHandlers('messageRead', {
                    senderId,
                    receiverId,
                    messageId: content.messageId
                })
                break

            case 'user_status':
                // 用户在线/离线状态变更
                this.notifyMessageHandlers('userOnline', {
                    userId: data.userId,
                    online: data.status === 'online'
                })
                break

            case 'online_count':
                // 在线人数变化
                this.notifyMessageHandlers('onlineCount', {
                    count: data.count,
                    timestamp: data.timestamp
                })
                break

            case 'group_message':
                this.notifyMessageHandlers('groupMessage', {
                    messageId: data.messageId,
                    groupId: data.groupId,
                    senderId: data.senderId,
                    senderName: data.senderName,
                    senderAvatar: data.senderAvatar,
                    senderAvatarFrame: data.senderAvatarFrame,
                    content: data.content,
                    contentType: data.contentType,
                    extraData: data.extraData,
                    createTime: data.timestamp
                })
                break

            case 'world_message':
                this.notifyMessageHandlers('worldMessage', {
                    messageId: data.messageId,
                    senderId: data.senderId,
                    senderName: data.senderName,
                    senderAvatar: data.senderAvatar,
                    senderAvatarFrame: data.senderAvatarFrame,
                    content: data.content,
                    contentType: data.contentType,
                    extraData: data.extraData,
                    status: data.status,
                    createTime: data.timestamp
                })
                break

            case 'group_event':
                this.notifyMessageHandlers('groupEvent', {
                    groupId: data.groupId,
                    eventType: data.eventType,
                    operatorId: data.operatorId,
                    targetUserId: data.targetUserId,
                    content: data.content,
                    createTime: data.timestamp
                })
                break

            case 'group_read':
                this.notifyMessageHandlers('groupRead', {
                    groupId: data.groupId,
                    messageId: data.messageId,
                    readerId: data.readerId,
                    timestamp: data.timestamp
                })
                break

            case 'kicked':
                // 被管理员踢出（封禁导致强制下线）
                console.warn('已被强制下线:', data.reason)
                this.notifyMessageHandlers('kicked', {
                    reason: data.reason || '您的账号已被限制'
                })
                // 断开连接并不再重连
                this.maxReconnectAttempts = 0
                this.disconnect()
                break

            case 'error':
                // 服务端错误消息（如禁言提示）
                this.notifyMessageHandlers('serverError', {
                    message: data.message || '操作失败'
                })
                break

            case 'pong':
                // 心跳响应
                break

            default:
                console.log('未知消息类型:', type, data)
        }
    }

    // 发送消息
    sendMessage(messageData) {
        if (!this.isConnected()) {
            console.error('WebSocket 未连接')
            return false
        }

        try {
            const data = {
                type: 'message',
                ...messageData,
                timestamp: new Date().toISOString()
            }
            this.ws.send(JSON.stringify(data))
            return true
        } catch (error) {
            console.error('发送消息失败:', error)
            return false
        }
    }

    // 发送输入状态
    sendTypingStatus(receiverId, isTyping) {
        if (!this.isConnected()) return

        try {
            const data = {
                type: 'typing',
                receiverId,
                content: { isTyping },
                timestamp: new Date().toISOString()
            }
            this.ws.send(JSON.stringify(data))
        } catch (error) {
            console.error('发送输入状态失败:', error)
        }
    }

    // 标记消息已读
    sendReadReceipt(senderId, messageId) {
        if (!this.isConnected()) return

        try {
            const data = {
                type: 'read',
                receiverId: senderId,
                content: { messageId },
                timestamp: new Date().toISOString()
            }
            this.ws.send(JSON.stringify(data))
        } catch (error) {
            console.error('发送已读回执失败:', error)
        }
    }

    // 发送群消息
    sendGroupMessage(groupId, messageData) {
        if (!this.isConnected()) return false

        try {
            const data = {
                type: 'group_message',
                groupId,
                ...messageData,
                timestamp: new Date().toISOString()
            }
            this.ws.send(JSON.stringify(data))
            return true
        } catch (error) {
            console.error('发送群消息失败:', error)
            return false
        }
    }

    // 发送世界聊天消息
    sendWorldMessage(messageData) {
        if (!this.isConnected()) return false

        try {
            const data = {
                type: 'world_message',
                ...messageData,
                timestamp: new Date().toISOString()
            }
            this.ws.send(JSON.stringify(data))
            return true
        } catch (error) {
            console.error('发送世界消息失败:', error)
            return false
        }
    }

    // 发送群消息已读回执
    sendGroupReadReceipt(groupId, messageId) {
        if (!this.isConnected()) return

        try {
            const data = {
                type: 'group_read',
                groupId,
                messageId,
                timestamp: new Date().toISOString()
            }
            this.ws.send(JSON.stringify(data))
        } catch (error) {
            console.error('发送群已读回执失败:', error)
        }
    }

    // 开始心跳
    startHeartbeat() {
        this.stopHeartbeat()
        this.heartbeatTimer = setInterval(() => {
            if (this.isConnected()) {
                this.ws.send(JSON.stringify({ type: 'ping' }))
            }
        }, this.heartbeatInterval)
    }

    // 停止心跳
    stopHeartbeat() {
        if (this.heartbeatTimer) {
            clearInterval(this.heartbeatTimer)
            this.heartbeatTimer = null
        }
    }

    // 处理重连
    handleReconnect() {
        if (this.reconnectAttempts >= this.maxReconnectAttempts) {
            console.error('WebSocket 重连次数已达上限')
            return
        }

        if (this.reconnectTimer) {
            clearTimeout(this.reconnectTimer)
        }

        this.reconnectAttempts++
        console.log(`尝试重连 (${this.reconnectAttempts}/${this.maxReconnectAttempts})...`)

        this.reconnectTimer = setTimeout(() => {
            if (this.userId && this.token) {
                this.connect(this.userId, this.token)
            }
        }, this.reconnectInterval * this.reconnectAttempts)
    }

    // 外部更新 token（token 刷新后调用）
    updateToken(newToken) {
        if (newToken) this.token = newToken
    }

    // 检查连接状态
    isConnected() {
        return this.ws && this.ws.readyState === WebSocket.OPEN
    }

    // 注册消息处理器
    on(event, handler) {
        if (!this.messageHandlers.has(event)) {
            this.messageHandlers.set(event, new Set())
        }
        this.messageHandlers.get(event).add(handler)
    }

    // 移除消息处理器
    off(event, handler) {
        if (this.messageHandlers.has(event)) {
            this.messageHandlers.get(event).delete(handler)
        }
    }

    // 通知消息处理器
    notifyMessageHandlers(event, data) {
        if (this.messageHandlers.has(event)) {
            this.messageHandlers.get(event).forEach(handler => {
                try {
                    handler(data)
                } catch (error) {
                    console.error(`执行消息处理器失败 (${event}):`, error)
                }
            })
        }
    }

    // 注册输入状态处理器
    onTyping(handler) {
        this.typingHandlers.add(handler)
    }

    // 移除输入状态处理器
    offTyping(handler) {
        this.typingHandlers.delete(handler)
    }

    // 通知输入状态处理器
    notifyTypingHandlers(userId, isTyping) {
        this.typingHandlers.forEach(handler => {
            try {
                handler(userId, isTyping)
            } catch (error) {
                console.error('执行输入状态处理器失败:', error)
            }
        })
    }

    // 注册连接状态处理器
    onStatusChange(handler) {
        this.statusHandlers.add(handler)
    }

    // 移除连接状态处理器
    offStatusChange(handler) {
        this.statusHandlers.delete(handler)
    }

    // 通知连接状态处理器
    notifyStatusChange(status) {
        this.statusHandlers.forEach(handler => {
            try {
                handler(status)
            } catch (error) {
                console.error('执行状态处理器失败:', error)
            }
        })
    }

    // 手动断开连接
    disconnect() {
        this.stopHeartbeat()
        if (this.reconnectTimer) {
            clearTimeout(this.reconnectTimer)
            this.reconnectTimer = null
        }
        
        if (this.ws) {
            this.ws.close(1000, '正常关闭')
            this.ws = null
        }
        
        this.reconnectAttempts = 0
        this.isConnecting = false
        this.notifyStatusChange('disconnected')
    }
}

// 创建单例
const websocketService = new WebSocketService()
export default websocketService