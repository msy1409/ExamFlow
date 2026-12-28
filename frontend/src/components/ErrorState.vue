<script setup lang="ts">
import { RefreshRight, WarningFilled } from '@element-plus/icons-vue'

withDefaults(
  defineProps<{
    title?: string
    description?: string
    retryText?: string
  }>(),
  {
    title: '内容加载失败',
    description: '暂时无法获取最新数据，请检查网络或稍后重试。',
    retryText: '重新加载',
  },
)

defineEmits<{
  retry: []
}>()
</script>

<template>
  <div class="error-state" role="alert">
    <span class="error-icon"
      ><el-icon><WarningFilled /></el-icon
    ></span>
    <div>
      <h3>{{ title }}</h3>
      <p>{{ description }}</p>
    </div>
    <el-button :icon="RefreshRight" @click="$emit('retry')">{{ retryText }}</el-button>
  </div>
</template>

<style scoped>
.error-state {
  display: flex;
  min-height: 210px;
  align-items: center;
  justify-content: center;
  gap: 15px;
  padding: 34px 22px;
  color: var(--ink);
  text-align: left;
}

.error-icon {
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 13px;
  background: var(--danger-soft);
  color: var(--danger);
  font-size: 20px;
}

.error-state h3 {
  margin: 0;
  color: var(--ink-strong);
  font-size: 15px;
  font-weight: 720;
}

.error-state p {
  max-width: 420px;
  margin: 5px 0 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
}

.error-state .el-button {
  margin-left: 8px;
}

@media (max-width: 600px) {
  .error-state {
    align-items: center;
    flex-direction: column;
    text-align: center;
  }

  .error-state .el-button {
    margin-left: 0;
  }
}
</style>
