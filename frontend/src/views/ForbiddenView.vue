<template>
  <div class="page-card">
    <h2 class="page-title">403 - 无权限访问</h2>
    <p>当前账号缺少访问此页面所需的权限。</p>
    <el-button type="primary" @click="$router.push('/dashboard')">返回仪表盘</el-button>
  </div>
</template>
