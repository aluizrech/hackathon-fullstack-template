<script setup>
import { computed } from 'vue'
import { presenceStore } from '../store/presence'

const props = defineProps({
  userId: { type: [Number, String], default: null },
  status: { type: String, default: null }, // override: 'ONLINE'|'AFK'|'OFFLINE'
})

const cssClass = computed(() => {
  if (props.status) {
    const s = props.status.toUpperCase()
    if (s === 'ONLINE') return 'online'
    if (s === 'AFK') return 'afk'
    return 'offline'
  }
  return presenceStore.getCss(props.userId)
})

const title = computed(() => {
  const c = cssClass.value
  if (c === 'online') return 'Online'
  if (c === 'afk') return 'AFK'
  return 'Offline'
})
</script>

<template>
  <span class="presence-dot" :class="cssClass" :title="title"></span>
</template>

<style scoped>
.presence-dot {
  display: inline-block;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  flex-shrink: 0;
}
.presence-dot.online  { background: #a6e3a1; }
.presence-dot.afk     { background: #f9e2af; }
.presence-dot.offline { background: #585b70; }
</style>
