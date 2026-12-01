<script setup lang="ts">
const model = defineModel<string | number>();
</script>

<template>
  <input
    v-model="model"
    class="h-9 rounded-md border border-border bg-background px-3 text-sm focus-visible:outline-2 focus-visible:outline-primary disabled:opacity-50"
  >
</template>
