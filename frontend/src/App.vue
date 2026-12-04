<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const rows = ref([]), total = ref(0), loading = ref(false)
const filters = ref({ keyword: '', status: '' }), page = ref(1), size = ref(10)
const dialog = ref(false), editing = ref(false)
const form = ref({ title: '', department: '', applicant: '', budget: 0, detail: '', attachmentUrl: '' })
const currentId = ref(null)
const labels = { DRAFT: '草稿', PENDING: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }
const load = async () => { loading.value = true; try { const r = await axios.get('/purchase-plans', { params: { ...filters.value, page: page.value, size: size.value } }); rows.value = r.data.records; total.value = r.data.total } finally { loading.value = false } }
const open = (row) => { editing.value = !!row; currentId.value = row?.id; form.value = row ? { title: row.title, department: row.department, applicant: row.applicant, budget: row.budget, detail: row.detail, attachmentUrl: row.attachmentUrl } : { title: '', department: '', applicant: '', budget: 0, detail: '', attachmentUrl: '' }; dialog.value = true }
const save = async () => { try { editing.value ? await axios.put(`/purchase-plans/${currentId.value}`, form.value) : await axios.post('/purchase-plans', form.value); ElMessage.success('保存成功'); dialog.value = false; load() } catch (e) { ElMessage.error(e.response?.data?.message || '保存失败') } }
const action = async (row, name) => { const comment = name === 'reject' ? await ElMessageBox.prompt('请输入驳回意见', '审核') .then(r => r.value).catch(() => null) : ''; if (name === 'reject' && comment === null) return; await axios.post(`/purchase-plans/${row.id}/actions/${name}`, null, { params: { comment } }); ElMessage.success('操作成功'); load() }
const remove = async (row) => { await ElMessageBox.confirm('确认删除该计划？'); await axios.delete(`/purchase-plans/${row.id}`); load() }
const exportExcel = () => { window.location.href = `${axios.defaults.baseURL}/purchase-plans/export` }
onMounted(load)
</script>
<template>
  <div class="page">
    <h2>采购计划报备系统</h2>
    <el-card>
      <el-form inline><el-form-item label="关键词"><el-input v-model="filters.keyword" placeholder="编号/标题/申请人" clearable /></el-form-item><el-form-item label="状态"><el-select v-model="filters.status" placeholder="全部" clearable><el-option v-for="(v,k) in labels" :key="k" :label="v" :value="k" /></el-select></el-form-item><el-button type="primary" @click="load">查询</el-button><el-button @click="open()">新建计划</el-button><el-button @click="exportExcel">导出 Excel</el-button></el-form>
      <el-table :data="rows" v-loading="loading" stripe><el-table-column prop="planNo" label="计划编号" width="160"/><el-table-column prop="title" label="标题" min-width="180"/><el-table-column prop="department" label="部门"/><el-table-column prop="applicant" label="申请人"/><el-table-column prop="budget" label="预算"/><el-table-column label="状态"><template #default="{row}"><el-tag>{{ labels[row.status] }}</el-tag></template></el-table-column><el-table-column label="操作" width="320"><template #default="{row}"><el-button link @click="open(row)" :disabled="!['DRAFT','REJECTED'].includes(row.status)">编辑</el-button><el-button link @click="action(row,'submit')" v-if="['DRAFT','REJECTED'].includes(row.status)">提交</el-button><el-button link type="success" @click="action(row,'approve')" v-if="row.status==='PENDING'">通过</el-button><el-button link type="warning" @click="action(row,'reject')" v-if="row.status==='PENDING'">驳回</el-button><el-button link type="danger" @click="remove(row)" v-if="['DRAFT','REJECTED'].includes(row.status)">删除</el-button></template></el-table-column></el-table>
      <el-pagination v-model:current-page="page" v-model:page-size="size" layout="total, prev, pager, next" :total="total" @current-change="load" />
    </el-card>
    <el-dialog v-model="dialog" :title="editing ? '编辑采购计划' : '新建采购计划'" width="620px"><el-form :model="form" label-width="90px"><el-form-item label="标题"><el-input v-model="form.title"/></el-form-item><el-form-item label="部门"><el-input v-model="form.department"/></el-form-item><el-form-item label="申请人"><el-input v-model="form.applicant"/></el-form-item><el-form-item label="预算"><el-input-number v-model="form.budget" :min="0"/></el-form-item><el-form-item label="采购明细"><el-input v-model="form.detail" type="textarea" :rows="4"/></el-form-item><el-form-item label="附件地址"><el-input v-model="form.attachmentUrl" placeholder="可填写文件 URL 或对象存储地址"/></el-form-item></el-form><template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></template></el-dialog>
  </div>
</template>
<style>body{margin:0;background:#f5f7fa;font-family:Arial,"Microsoft YaHei",sans-serif}.page{max-width:1280px;margin:0 auto;padding:24px}.page h2{color:#303133}.el-pagination{margin-top:16px;justify-content:flex-end}</style>
