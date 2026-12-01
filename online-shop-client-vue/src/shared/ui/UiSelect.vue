<script setup lang="ts">
const model = defineModel<string>();
</script>

<template>
  <select
    v-model="model"
    class="h-9 rounded-md border border-border bg-background px-3 text-sm focus-visible:outline-2 focus-visible:outline-primary"
  >
    <slot />
  </select>
</template>
