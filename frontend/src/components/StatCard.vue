<script setup lang="ts">
import type { Component } from 'vue'

withDefaults(
  defineProps<{
    label: string
    value: string | number
    hint: string
    icon: Component
    tone?: 'navy' | 'teal' | 'amber' | 'sky' | 'rose'
  }>(),
  {
    tone: 'teal',
  },
)
</script>

<template>
  <article class="stat-card" :class="tone">
    <div class="stat-head">
      <span class="stat-label">{{ label }}</span>
      <span class="stat-icon"><component :is="icon" /></span>
    </div>
    <strong class="stat-value">{{ value }}</strong>
    <div class="stat-foot">
      <span>{{ hint }}</span>
      <slot />
    </div>
  </article>
</template>

<style scoped>
.stat-card {
  position: relative;
  display: flex;
  min-height: 154px;
  flex-direction: column;
  padding: 20px 21px 18px;
  overflow: hidden;
  border: 1px solid rgba(219, 228, 237, 0.94);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.97);
  box-shadow:
    var(--shadow-xs),
    0 10px 28px rgba(20, 44, 72, 0.055);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.stat-card::after {
  content: '';
  position: absolute;
  right: -32px;
  bottom: -46px;
  width: 116px;
  height: 116px;
  border: 22px solid rgba(22, 132, 160, 0.055);
  border-radius: 50%;
  pointer-events: none;
}

.stat-card:hover {
  border-color: rgba(180, 198, 214, 0.95);
  box-shadow: 0 16px 38px rgba(20, 44, 72, 0.09);
  transform: translateY(-2px);
}

.stat-head {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.stat-label {
  color: var(--muted);
  font-size: 12px;
  font-weight: 650;
}

.stat-icon {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 11px;
  background: var(--teal-soft);
  color: var(--teal);
  font-size: 17px;
}

.stat-value {
  position: relative;
  z-index: 1;
  margin: 12px 0 8px;
  color: var(--ink-strong);
  font-family: var(--font-display);
  font-size: 38px;
  font-weight: 760;
  letter-spacing: -0.055em;
  line-height: 1;
}

.stat-foot {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: auto;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.4;
}

.stat-foot::before {
  content: '';
  width: 5px;
  height: 5px;
  flex: 0 0 auto;
  border-radius: 50%;
  background: var(--teal);
  box-shadow: 0 0 0 3px rgba(15, 138, 131, 0.1);
}

.stat-card.navy {
  border-color: transparent;
  background:
    radial-gradient(circle at 92% 14%, rgba(69, 212, 196, 0.24), transparent 10rem),
    linear-gradient(145deg, #0b2b43, #0b4f65);
  box-shadow: 0 18px 42px rgba(7, 59, 82, 0.24);
}

.stat-card.navy::after {
  border-color: rgba(109, 225, 212, 0.1);
}

.stat-card.navy .stat-label,
.stat-card.navy .stat-foot {
  color: #b8d2de;
}

.stat-card.navy .stat-value {
  color: #fff;
}

.stat-card.navy .stat-icon {
  background: rgba(255, 255, 255, 0.1);
  color: #7de2d7;
}

.stat-card.navy .stat-foot::before {
  background: #6fe0d4;
  box-shadow: 0 0 0 3px rgba(111, 224, 212, 0.14);
}

.stat-card.amber .stat-icon {
  background: var(--amber-soft);
  color: var(--amber);
}

.stat-card.amber .stat-foot::before {
  background: var(--amber);
  box-shadow: 0 0 0 3px rgba(223, 155, 47, 0.12);
}

.stat-card.sky .stat-icon {
  background: var(--sky-soft);
  color: var(--sky);
}

.stat-card.sky .stat-foot::before {
  background: var(--sky);
  box-shadow: 0 0 0 3px rgba(54, 121, 214, 0.12);
}

.stat-card.rose .stat-icon {
  background: var(--danger-soft);
  color: var(--danger);
}

.stat-card.rose .stat-foot::before {
  background: var(--danger);
  box-shadow: 0 0 0 3px rgba(216, 76, 101, 0.11);
}

@media (max-width: 700px) {
  .stat-card {
    min-height: 140px;
    padding: 18px;
  }

  .stat-value {
    font-size: 34px;
  }
}
</style>
