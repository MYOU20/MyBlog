<template>
  <WysiwygMarkdownEditor
    v-bind="$attrs"
    :modelValue="modelValue"
    @update:modelValue="$emit('update:modelValue', $event)"
    @markdown-uploaded="$emit('markdown-uploaded', $event)"
  />
</template>

<script setup>
import WysiwygMarkdownEditor from './WysiwygMarkdownEditor.vue'

defineProps({
  modelValue: {
    type: String,
    default: ''
  }
})

defineEmits(['update:modelValue', 'markdown-uploaded'])
</script>
