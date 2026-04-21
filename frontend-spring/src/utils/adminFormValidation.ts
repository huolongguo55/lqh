export type AdminFieldKey =
  | 'student_id'
  | 'doctor_id'
  | 'username'
  | 'password'
  | 'email'
  | 'full_name'
  | 'major'
  | 'grade'
  | 'class_name'
  | 'phone'
  | 'title'
  | 'introduction'

type FieldRule = {
  help: string
  required?: string
  min?: number
  max?: number
  pattern?: RegExp
  error: string
}

export type StudentDraftForValidation = {
  id: number
  student_id: string
  username: string
  password: string
  email: string
  full_name: string
  major: string
  grade: string
  class_name: string
  phone: string
}

export type DoctorDraftForValidation = {
  id: number
  doctor_id: string
  username: string
  password: string
  email: string
  full_name: string
  department_id: number | ''
  title: string
  introduction: string
  phone: string
}

export const ADMIN_FIELD_RULES: Record<AdminFieldKey, FieldRule> = {
  student_id: {
    help: '最多 20 位',
    required: '请填写学号',
    max: 20,
    error: '学号不能超过 20 位'
  },
  doctor_id: {
    help: '最多 20 位',
    required: '请填写工号',
    max: 20,
    error: '工号不能超过 20 位'
  },
  username: {
    help: '3-50 位，建议使用字母或数字',
    required: '请填写用户名',
    min: 3,
    max: 50,
    error: '用户名长度需为 3-50 位'
  },
  password: {
    help: '8-100 位',
    required: '请填写初始密码',
    min: 8,
    max: 100,
    error: '初始密码长度需为 8-100 位'
  },
  email: {
    help: '请输入有效邮箱地址，最多 100 位',
    required: '请填写邮箱',
    max: 100,
    pattern: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
    error: '请输入有效邮箱地址'
  },
  full_name: {
    help: '最多 100 位',
    required: '请填写姓名',
    max: 100,
    error: '姓名不能超过 100 位'
  },
  major: {
    help: '最多 100 位',
    required: '请填写专业',
    max: 100,
    error: '专业不能超过 100 位'
  },
  grade: {
    help: '最多 20 位',
    required: '请填写年级',
    max: 20,
    error: '年级不能超过 20 位'
  },
  class_name: {
    help: '最多 50 位',
    max: 50,
    error: '班级不能超过 50 位'
  },
  phone: {
    help: '请输入 11 位手机号',
    required: '手机号必须为 11 位数字',
    pattern: /^\d{11}$/,
    error: '手机号必须为 11 位数字'
  },
  title: {
    help: '最多 50 位',
    required: '请填写职称',
    max: 50,
    error: '职称不能超过 50 位'
  },
  introduction: {
    help: '最多 500 字',
    required: '请填写简介',
    max: 500,
    error: '简介不能超过 500 字'
  }
}

export const validateAdminField = (field: AdminFieldKey, rawValue: string): string | null => {
  const rule = ADMIN_FIELD_RULES[field]
  const value = rawValue.trim()

  if (rule.required && !value) {
    return rule.required
  }

  if (!value && !rule.required) {
    return null
  }

  if (rule.min !== undefined && value.length < rule.min) {
    return rule.error
  }

  if (rule.max !== undefined && value.length > rule.max) {
    return rule.error
  }

  if (rule.pattern && !rule.pattern.test(value)) {
    return rule.error
  }

  return null
}

export const getAdminFieldFeedback = (field: AdminFieldKey, value: string, touched: boolean) => {
  const error = touched ? validateAdminField(field, value) : null
  return {
    message: error || ADMIN_FIELD_RULES[field].help,
    invalid: Boolean(error)
  }
}

export const validateStudentDraft = (draft: StudentDraftForValidation): string | null => {
  const fields: Array<keyof StudentDraftForValidation & AdminFieldKey> = [
    'student_id',
    'username',
    'full_name',
    'email',
    'major',
    'grade',
    'class_name',
    'phone'
  ]

  for (const field of fields) {
    const message = validateAdminField(field, String(draft[field]))
    if (message) {
      return message
    }
  }

  if (!draft.id) {
    return validateAdminField('password', draft.password)
  }

  return null
}

export const validateDoctorDraft = (draft: DoctorDraftForValidation): string | null => {
  const fields: Array<keyof DoctorDraftForValidation & AdminFieldKey> = [
    'doctor_id',
    'username',
    'email',
    'full_name',
    'title',
    'introduction',
    'phone'
  ]

  for (const field of fields) {
    const message = validateAdminField(field, String(draft[field]))
    if (message) {
      return message
    }
  }

  if (!draft.department_id) {
    return '请选择科室'
  }

  if (!draft.id) {
    return validateAdminField('password', draft.password)
  }

  return null
}
