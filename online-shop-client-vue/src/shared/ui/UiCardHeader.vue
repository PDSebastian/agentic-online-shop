<script setup lang="ts">
withDefaults(defineProps<{ as?: string }>(), { as: 'div' });
</script>

<template>
  <component :is="as" class="flex flex-col gap-1 p-4"><slot /></component>
</template>
