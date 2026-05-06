<template>
  <router-view />
</template>

<script setup>
</script>

<style>
/* 语雀风格 token 必须先于旧主题导入，让 fallback 生效 */
@import './styles/yuque-tokens.css';
@import './styles/theme.css';
@import './styles/aurora-theme.css';

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

#app {
  min-height: 100vh;
  background: var(--yq-bg-canvas);
  color: var(--yq-text-primary);
  font-family: var(--yq-font-sans);
  font-size: var(--yq-fs-base);
  line-height: var(--yq-lh-normal);
  letter-spacing: var(--yq-tracking-cn);
}
</style>
