<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    variant?: 'table' | 'cards'
    columns?: number
    rows?: number
  }>(),
  {
    variant: 'table',
    columns: 6,
    rows: 7,
  },
)

const gridTemplate = computed(
  () => `minmax(220px, 2.5fr) repeat(${Math.max(props.columns - 1, 1)}, minmax(72px, 0.8fr))`,
)
const widths = ['72%', '48%', '64%', '42%', '56%', '38%', '50%', '44%']
</script>

<template>
  <div v-if="variant === 'table'" class="table-skeleton" aria-busy="true" aria-label="正在加载列表">
    <div class="skeleton-header" :style="{ gridTemplateColumns: gridTemplate }">
      <span v-for="column in columns" :key="column" />
    </div>
    <div
      v-for="row in rows"
      :key="row"
      class="skeleton-row"
      :style="{ gridTemplateColumns: gridTemplate }"
    >
      <span
        v-for="column in columns"
        :key="column"
        :style="{ width: widths[(row + column) % 8] }"
      />
    </div>
  </div>

  <div v-else class="card-skeleton-grid" aria-busy="true" aria-label="正在加载内容">
    <div v-for="row in rows" :key="row" class="card-skeleton">
      <span class="short" />
      <span class="title" />
      <span class="line" />
      <span class="panel" />
      <span class="action" />
    </div>
  </div>
</template>

<style scoped>
.table-skeleton,
.card-skeleton-grid {
  width: 100%;
}

.skeleton-header,
.skeleton-row {
  display: grid;
  align-items: center;
  gap: 20px;
  padding: 0 14px;
}

.skeleton-header {
  height: 48px;
  border-bottom: 1px solid var(--line);
  background: #f8fafc;
}

.skeleton-header span,
.skeleton-row span,
.card-skeleton span {
  position: relative;
  overflow: hidden;
  border-radius: 7px;
  background: #e8eef4;
}

.skeleton-header span::after,
.skeleton-row span::after,
.card-skeleton span::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(
    100deg,
    transparent 18%,
    rgba(255, 255, 255, 0.66) 50%,
    transparent 82%
  );
  animation: skeleton-shimmer 1.35s infinite;
  transform: translateX(-100%);
}

.skeleton-header span {
  width: 54%;
  height: 9px;
}

.skeleton-row {
  min-height: 70px;
  border-bottom: 1px solid var(--line-soft);
}

.skeleton-row:last-child {
  border-bottom: 0;
}

.skeleton-row span {
  height: 11px;
}

.card-skeleton-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(315px, 1fr));
  gap: 18px;
  padding: 8px 18px 18px;
}

.card-skeleton {
  display: flex;
  min-height: 408px;
  flex-direction: column;
  padding: 24px;
  border: 1px solid var(--line);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: var(--shadow-sm);
}

.card-skeleton .short {
  width: 74px;
  height: 22px;
  border-radius: 999px;
}

.card-skeleton .title {
  width: 68%;
  height: 20px;
  margin-top: 23px;
}

.card-skeleton .line {
  width: 88%;
  height: 11px;
  margin-top: 13px;
}

.card-skeleton .panel {
  width: 100%;
  height: 136px;
  margin-top: 23px;
  border-radius: 13px;
}

.card-skeleton .action {
  width: 100%;
  height: 44px;
  margin-top: auto;
  border-radius: 11px;
}

@keyframes skeleton-shimmer {
  to {
    transform: translateX(100%);
  }
}

@media (max-width: 680px) {
  .card-skeleton-grid {
    grid-template-columns: 1fr;
  }
}
</style>
