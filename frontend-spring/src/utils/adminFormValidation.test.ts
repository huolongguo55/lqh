import { describe, expect, it } from 'vitest'
import {
  ADMIN_FIELD_RULES,
  getAdminFieldFeedback,
  validateAdminField,
  validateDoctorDraft,
  validateStudentDraft
} from './adminFormValidation'

describe('admin form validation', () => {
  it('requires phone fields to be exactly 11 digits', () => {
    expect(validateAdminField('phone', '')).toBe('手机号必须为 11 位数字')
    expect(validateAdminField('phone', '1380013800')).toBe('手机号必须为 11 位数字')
    expect(validateAdminField('phone', '138001380000')).toBe('手机号必须为 11 位数字')
    expect(validateAdminField('phone', '138-0013-8000')).toBe('手机号必须为 11 位数字')
    expect(validateAdminField('phone', '13800138000')).toBeNull()
  })

  it('shows help before a field is touched and error after it is invalid', () => {
    expect(getAdminFieldFeedback('phone', '', false)).toEqual({
      message: ADMIN_FIELD_RULES.phone.help,
      invalid: false
    })
    expect(getAdminFieldFeedback('phone', '', true)).toEqual({
      message: '手机号必须为 11 位数字',
      invalid: true
    })
  })

  it('validates student drafts with phone and password rules', () => {
    const validStudent = {
      id: 0,
      student_id: 'S001',
      username: 'student01',
      password: 'password123',
      email: 'student@example.com',
      full_name: '学生一',
      major: '计算机',
      grade: '2024',
      class_name: '1班',
      phone: '13800138000',
      gender: '男'
    }

    expect(validateStudentDraft(validStudent)).toBeNull()
    expect(validateStudentDraft({ ...validStudent, phone: '1380013800' })).toBe('手机号必须为 11 位数字')
    expect(validateStudentDraft({ ...validStudent, password: '1234567' })).toBe('初始密码长度需为 8-100 位')
  })

  it('validates doctor drafts with phone and introduction rules', () => {
    const validDoctor = {
      id: 0,
      doctor_id: 'D001',
      username: 'doctor01',
      password: 'password123',
      email: 'doctor@example.com',
      full_name: '医生一',
      department_id: 1,
      title: '主任医师',
      introduction: '擅长常见病诊疗',
      phone: '13800138000'
    }

    expect(validateDoctorDraft(validDoctor)).toBeNull()
    expect(validateDoctorDraft({ ...validDoctor, phone: 'abc' })).toBe('手机号必须为 11 位数字')
    expect(validateDoctorDraft({ ...validDoctor, introduction: 'x'.repeat(501) })).toBe('简介不能超过 500 字')
  })
})
