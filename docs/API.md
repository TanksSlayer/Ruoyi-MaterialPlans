# 接口说明

基础路径：`/api/purchase-plans`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/purchase-plans?page=1&size=10&keyword=&status=` | 分页查询 |
| GET | `/api/purchase-plans/{id}` | 查询详情 |
| POST | `/api/purchase-plans` | 新增草稿 |
| PUT | `/api/purchase-plans/{id}` | 编辑草稿/驳回计划 |
| DELETE | `/api/purchase-plans/{id}` | 删除草稿/驳回计划 |
| POST | `/api/purchase-plans/{id}/actions/submit` | 提交审核 |
| POST | `/api/purchase-plans/{id}/actions/approve?comment=` | 审核通过 |
| POST | `/api/purchase-plans/{id}/actions/reject?comment=` | 审核驳回 |
| GET | `/api/purchase-plans/export?status=APPROVED` | 导出 Excel |
| POST | `/api/uploads` | 上传附件（multipart 字段 `file`） |

状态值：`DRAFT` 草稿、`PENDING` 待审核、`APPROVED` 已通过、`REJECTED` 已驳回。

健康检查：`GET /actuator/health`。生产环境仅建议将该接口暴露给负载均衡器或内网监控。

请求体示例：

```json
{"title":"服务器采购","department":"信息中心","applicant":"张三","budget":12000,"detail":"服务器一台","attachmentUrl":"https://example.com/a.pdf"}
```
