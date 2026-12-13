<template>
  <router-view v-slot="{ Component }">
    <transition name="fade-slide" mode="out-in" appear>
      <component :is="Component" />
    </transition>
  </router-view>
</template>

<script setup>
// 根组件：仅承载路由出口与页面切换动画
</script>