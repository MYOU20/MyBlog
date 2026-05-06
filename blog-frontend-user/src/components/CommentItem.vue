<template>
  <div class="comment-item" :class="`level-${comment.level || 1}`">
    <div class="comment-header">
      <div class="comment-author">
        <strong>{{ comment.nickname }}</strong>
        <span v-if="comment.parentNickname" class="reply-to">
          回复 @{{ comment.parentNickname }}
        </span>
      </div>
      <span class="comment-time">{{ formatDate(comment.createTime) }}</span>
    </div>
    <div class="comment-content">{{ comment.content }}</div>
    <div class="comment-actions">
      <el-button 
        type="text" 
        size="small" 
        @click="handleReply"
        v-if="comment.level < 3"
      >
        回复
      </el-button>
    </div>
    
    <!-- 子评论（递归显示） -->
    <div class="comment-children" v-if="comment.children && comment.children.length > 0">
      <CommentItem
        v-for="child in comment.children"
        :key="child.id"
        :comment="child"
        :article-id="articleId"
        @reply="handleChildReply"
        @refresh="$emit('refresh')"
      />
    </div>
  </div>
</template>

<script>
import { defineComponent } from 'vue'

export default defineComponent({
  name: 'CommentItem',
  props: {
    comment: {
      type: Object,
      required: true
    },
    articleId: {
      type: [Number, String],
      required: true
    }
  },
  emits: ['reply', 'refresh'],
  methods: {
    handleReply() {
      this.$emit('reply', this.comment)
    },
    handleChildReply(comment) {
      this.$emit('reply', comment)
    },
    formatDate(date) {
      if (!date) return ''
      return new Date(date).toLocaleString('zh-CN')
    }
  }
})
</script>

<style scoped>
.comment-item {
  padding: 15px;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 10px;
  background: white;
  border-radius: 4px;
}

.comment-item.level-2 {
  margin-left: 40px;
  background: #fafafa;
  border-left: 3px solid #409eff;
}

.comment-item.level-3 {
  margin-left: 80px;
  background: #f5f5f5;
  border-left: 3px solid #67c23a;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.comment-author {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-author strong {
  color: #303133;
  font-size: 14px;
}

.reply-to {
  color: #409eff;
  font-size: 12px;
}

.comment-time {
  color: #909399;
  font-size: 12px;
}

.comment-content {
  color: #606266;
  line-height: 1.6;
  margin-bottom: 10px;
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-actions {
  margin-top: 10px;
}

.comment-children {
  margin-top: 15px;
  padding-left: 0;
}
</style>










































