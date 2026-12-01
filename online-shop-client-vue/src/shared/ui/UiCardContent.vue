<script setup lang="ts">
withDefaults(defineProps<{ as?: string }>(), { as: 'div' });
</script>

<template>
  <component :is="as" class="block p-4 pt-0"><slot /></component>
</template>
