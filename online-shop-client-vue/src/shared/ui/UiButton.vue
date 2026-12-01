<script setup lang="ts">
import { computed } from 'vue';
import { buttonClasses, type ButtonSize, type ButtonVariant } from './button';

const props = withDefaults(defineProps<{ variant?: ButtonVariant; size?: ButtonSize }>(), {
  variant: 'default',
  size: 'default',
});

const classes = computed(() => buttonClasses(props.variant, props.size));
</script>

<template>
  <button :class="classes"><slot /></button>
</template>
