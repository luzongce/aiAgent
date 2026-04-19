<template>
  <div class="home-container">
    <router-view />
  </div>
</template>

<script setup>
// 根组件，用于承载路由视图
</script>

<style>
.home-container {
  width: 100%;
  height: 100vh;
}

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}
</style>
