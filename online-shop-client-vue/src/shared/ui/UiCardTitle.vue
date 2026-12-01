<script setup lang="ts">
withDefaults(defineProps<{ as?: string }>(), { as: 'h3' });
</script>

<template>
  <component :is="as" class="font-semibold leading-tight"><slot /></component>
</template>
