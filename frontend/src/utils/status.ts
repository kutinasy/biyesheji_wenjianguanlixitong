export const fileStatusText = (status?: string): string => {
  switch (String(status || '').toUpperCase()) {
    case 'ACTIVE':
      return '正常'
    case 'LOCKED':
      return '已锁定'
    case 'ARCHIVED':
      return '已归档'
    case 'DELETED':
      return '已删除'
    default:
      return status || '-'
  }
}

export const approvalStatusText = (status?: string): string => {
  switch (String(status || '').toUpperCase()) {
    case 'PENDING':
      return '待审批'
    case 'APPROVED':
      return '已通过'
    case 'REJECTED':
      return '已驳回'
    default:
      return status || '-'
  }
}

export const shareStatusText = (status?: string): string => {
  switch (String(status || '').toUpperCase()) {
    case 'PENDING':
      return '待审批'
    case 'APPROVED':
      return '已通过'
    case 'REJECTED':
      return '已驳回'
    default:
      return status || '-'
  }
}

export const processStatusText = (status?: string): string => {
  switch (String(status || '').toUpperCase()) {
    case 'PENDING':
      return '待处理'
    case 'DONE':
      return '已处理'
    case 'REJECTED':
      return '已驳回'
    case 'PROCESSING':
      return '处理中'
    default:
      return status || '-'
  }
}

export const accountStatusText = (status?: string): string => {
  switch (String(status || '').toUpperCase()) {
    case 'ENABLED':
      return '启用'
    case 'DISABLED':
      return '禁用'
    case 'LOCKED':
      return '锁定'
    default:
      return status || '-'
  }
}

export const backupStatusText = (status?: string): string => {
  switch (String(status || '').toUpperCase()) {
    case 'PENDING':
      return '待执行'
    case 'RUNNING':
      return '执行中'
    case 'SUCCESS':
      return '成功'
    case 'FAILED':
      return '失败'
    default:
      return status || '-'
  }
}

export const statusTagType = (
  status?: string,
): 'success' | 'warning' | 'danger' | 'info' => {
  switch (String(status || '').toUpperCase()) {
    case 'APPROVED':
    case 'DONE':
    case 'SUCCESS':
    case 'ENABLED':
    case 'ACTIVE':
      return 'success'
    case 'PENDING':
    case 'RUNNING':
    case 'PROCESSING':
      return 'warning'
    case 'REJECTED':
    case 'FAILED':
    case 'DISABLED':
    case 'LOCKED':
      return 'danger'
    default:
      return 'info'
  }
}
