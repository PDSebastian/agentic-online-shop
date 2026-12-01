<script setup lang="ts">
import { computed } from 'vue';

const props = withDefaults(defineProps<{ variant?: 'default' | 'destructive' }>(), {
  variant: 'default',
});

const variants = {
  default: 'border-border bg-muted',
  destructive: 'border-destructive/40 bg-red-50 text-destructive',
};

const classes = computed(() => `block rounded-md border px-4 py-3 text-sm ${variants[props.variant]}`);
</script>

<template>
  <div role="alert" :class="classes"><slot /></div>
</template>
